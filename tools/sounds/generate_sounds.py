#!/usr/bin/env python3
"""Genera los sonidos de aviso de FitSwap (obra original, sin material de terceros).

Solo usa la libreria estandar (wave, math, struct). Escribe WAV mono, 16 bit, 44.1 kHz en
app/src/main/res/raw/. Uso:  python3 -I tools/sounds/generate_sounds.py

Cada sonido es una secuencia de notas tipo campana suave: suma de parciales ligeramente
inarmonicos (como una campana de metal pequena) con ataque corto y decaimiento exponencial.
  - fitswap_phase:     dos notas ascendentes (E5 -> B5), "cambia de fase, ya".
  - fitswap_rest_done: tres notas ascendentes tipo arpegio (C5 -> E5 -> G5), "descanso terminado".
  - fitswap_milestone: tres notas (G5 -> E5 -> C6) para hitos de cardio.
  - fitswap_tick:      un golpe corto y agudo (A5) para la cuenta atras de 5 s antes de empezar el cardio.
"""
import math
import os
import struct
import wave

RATE = 44100
# (multiplo de frecuencia, amplitud relativa, decaimiento relativo): fundamental + parciales de campana.
PARTIALS = [(1.0, 1.0, 1.0), (2.01, 0.45, 1.6), (2.76, 0.22, 2.4), (4.07, 0.10, 3.4)]


def bell(freq, duration, decay_s, amp=1.0):
    n = int(RATE * duration)
    out = [0.0] * n
    attack = int(0.006 * RATE)
    for mult, a, d in PARTIALS:
        f = freq * mult
        if f > RATE / 2.2:
            continue
        tau = decay_s / d
        for i in range(n):
            t = i / RATE
            env = math.exp(-t / tau)
            if i < attack:
                env *= i / attack
            out[i] += amp * a * env * math.sin(2 * math.pi * f * t)
    return out


def mix(notes, total):
    n = int(RATE * total)
    buf = [0.0] * n
    for start, samples in notes:
        s0 = int(start * RATE)
        for i, v in enumerate(samples):
            if s0 + i < n:
                buf[s0 + i] += v
    peak = max(abs(v) for v in buf) or 1.0
    scale = 0.8 / peak
    fade = int(0.03 * RATE)
    for i in range(fade):  # fundido final para evitar clic
        buf[n - 1 - i] *= i / fade
    return [v * scale for v in buf]


def write(path, samples):
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))


def main():
    root = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
    out = os.path.join(root, "app", "src", "main", "res", "raw")
    os.makedirs(out, exist_ok=True)
    e5, b5, c5, g5, c6 = 659.25, 987.77, 523.25, 783.99, 1046.50
    sounds = {
        "fitswap_phase": mix([(0.0, bell(e5, 0.9, 0.35)), (0.22, bell(b5, 1.1, 0.45, 0.9))], 1.3),
        "fitswap_rest_done": mix(
            [(0.0, bell(c5, 0.8, 0.30)), (0.16, bell(e5 * 1.0, 0.9, 0.34)), (0.32, bell(g5, 1.2, 0.5, 0.95))], 1.5),
        "fitswap_milestone": mix(
            [(0.0, bell(g5, 0.8, 0.3)), (0.16, bell(e5, 0.8, 0.3)), (0.32, bell(c6, 1.2, 0.5, 0.9))], 1.5),
    }
    sounds["fitswap_tick"] = mix([(0.0, bell(880.0, 0.22, 0.06))], 0.22)
    for name, samples in sounds.items():
        path = os.path.join(out, name + ".wav")
        write(path, samples)
        print(path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    main()
