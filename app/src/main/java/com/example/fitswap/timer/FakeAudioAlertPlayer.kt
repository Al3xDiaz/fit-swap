package com.example.fitswap.timer

/** Fake para pruebas: solo registra los avisos pedidos. */
class FakeAudioAlertPlayer : AudioAlertPlayer {
    val played = mutableListOf<AlertKind>()
    override suspend fun play(kind: AlertKind) {
        played += kind
    }
}
