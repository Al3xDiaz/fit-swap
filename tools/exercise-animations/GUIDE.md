# Guía de animación de ejercicios (obligatoria)

Meta: que cada GIF se lea como **una persona real haciendo ese ejercicio con buena técnica** (aunque sea de
palitos): proporciones humanas, articulaciones que se doblan en el sentido correcto, pies apoyados, manos
agarrando el equipo, el movimiento **claro y completo** y sin objetos que sobren (nada de poleas/cables/palancas
que no existan en el ejercicio real).

## Cómo componer poses (usa IK, no ángulos sueltos)
Lee `engine.py` (docstring y `joints`). Lienzo 256x256, suelo y=214, tobillo apoyado = `E.FOOT_Y` (212).
La figura mira a la derecha (+x). Longitudes: torso 44, muslo 34, pierna 32, brazo 26, antebrazo 24, cabeza r=10.
Altura de pie con la cadera en y≈148.
- Pie apoyado: `ft=(x, 212)` (y `ft_f=(x2, 212)` para el pie lejano) + `kb=1` (rodilla hacia adelante).
  Mueve `root` (cadera) y `torso`; las rodillas salen solas. Así los pies NO patinan.
- Mano en el equipo: `hd=(x,y)` / `hd_f=(x,y)` con `eb=-1` (codo hacia atrás/abajo) o `+1`. Si el asa/barra se
  mueve, pon `hd` distinto en cada pose y ancla el prop a `"hand"`.
- Un pie/mano puede ir en ángulos (`thigh`, `shin`, `uarm`, `farm`...) si el miembro está libre (p. ej. la pierna
  que cuelga). Para el tobillo sobre un banco/plataforma usa `ft=(x, y_del_apoyo)` y `foot` (ángulo del pie).
- Receta sentadilla: pies fijos `ft=(120,212)`; baja `root` de (112,148) a (96,176) y pon `torso` 15–35° hacia
  adelante: la rodilla se dobla sola. La cadera va hacia atrás y abajo, el talón no se despega.
- Receta bisagra de cadera (peso muerto rumano): pies fijos, rodillas casi rectas (flexión <25°), la cadera viaja
  hacia ATRÁS (root.x disminuye) y el torso se inclina hasta ~60–70°, espalda recta; la barra roza los muslos.
- Receta prensa de máquina de pecho/hombros: sentado (supported), `hd` en las asas; las asas viajan en línea recta.
- Vista frontal (`"view": "front"`, `engine_front.py`): para movimientos laterales (elevaciones laterales,
  aperturas, abductores/aductores, encogimientos, face pull). Ver su docstring.
- Cada spec debe declarar `"supported": "motivo"` si el cuerpo no se apoya en el suelo con los pies (sentado,
  acostado, colgado, tumbado en banco, en máquina); si es de pie, apoya los pies con `ft`.

## Reglas duras (las comprueba `validate.py`; deben quedar en 0 errores)
E1 dentro del lienzo y nada bajo el suelo · E2 rodilla solo se dobla hacia atrás (flexión -6..152°) · E3 codo
natural (-6..165°) · E4 sin saltos >14 px entre fotogramas (usa 3 poses clave si el recorrido es largo) ·
E5 recorrido visible ≥22 px · E6 pies apoyados salvo `supported` · E7 pies no atraviesan el suelo · E8 sin líneas
ancladas al cuerpo (solo cables a la mano o estructura fija; `"ok": "motivo"` para excepciones justificadas).
Comando: `python3 -I validate.py specs/<tu_archivo>.py` (debe terminar con "0 con errores").

## Revisión visual obligatoria (no basta con que valide)
`python3 -I strips.py specs/<tu_archivo>.py <salida.png> [slug ...]` produce 6 fotogramas por ejercicio (el
recorrido completo). Míralos con Read (máx. 4 ejercicios por imagen para ver el detalle) y comprueba, ejercicio por
ejercicio: (1) ¿se parece a una persona? (2) ¿el movimiento es el de ese ejercicio y es natural en los fotogramas
INTERMEDIOS, no solo en los extremos? (3) ¿pies/manos conectados con el suelo/equipo y el peso en la mano o
sobre el cuerpo donde corresponde? (4) ¿el equipo es el correcto y no sobra nada? (5) ¿se distingue de los
ejercicios parecidos? Corrige y vuelve a mirar. No declares "ok" sin haber mirado los fotogramas intermedios.

## Referencias de técnica (úsalas)
- Sentadilla búlgara (Smith): pie trasero apoyado de empeine/punta sobre un banco ATRÁS (a la izquierda, rodilla
  trasera apunta al suelo), pie delantero fijo adelante en el suelo; al bajar la cadera cae casi en vertical
  ~25–30 px, la rodilla delantera llega a ~90° sin pasar mucho la punta del pie, torso ligeramente inclinado
  (10–15°), la barra sobre los hombros con las manos en la barra.
- Hip thrust en máquina/barra: espalda alta (omóplatos) apoyada en el borde del banco, pies planos en el suelo,
  rodillas ~90° arriba; la cadera sube hasta alinear hombro-cadera-rodilla; el peso (barra/disco o cinturón de
  la máquina) descansa sobre la cadera, SIN cables ni poleas.
- Hack squat: espalda y cadera pegadas al respaldo inclinado ~45°, pies en la plataforma inclinada delante;
  el carro y la espalda se deslizan juntos hacia abajo/atrás.
- Remo/jalón en polea: el cable va de la polea fija a las manos (asa) y se mantiene tenso; los codos van pegados
  (remo) o hacia abajo y atrás (jalón).
- Curl con barra: codos pegados a las costillas, solo se mueve el antebrazo; la barra se ve como un trazo
  horizontal corto delante/sobre la mano (usa `line` cerrado + disco de contorno) y NO se mece el torso.
