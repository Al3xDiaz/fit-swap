package com.example.fitswap.ui.components

import java.math.BigDecimal

/**
 * Lógica pura (sin Compose) de los campos numéricos: filtro de lo que se teclea, parseo tolerante
 * a textos intermedios y decisión de cuándo un valor externo (Room/DataStore/ViewModel) debe
 * reemplazar el texto local.
 *
 * Por qué existe: un campo "controlado" por un flujo asíncrono pierde dígitos. Al teclear "1", "16",
 * "160" se publican tres valores y la base los reemite más tarde; cada reemisión pisaba el texto del
 * campo (y el cursor) en medio de la escritura. Aquí el texto vive en el campo y el valor externo
 * solo lo reemplaza si NO es el eco de algo que el propio usuario escribió.
 */
object NumericInput {

    /** Máximo de ecos pendientes que se recuerdan (los flujos reemiten en orden y con poco retraso). */
    private const val MAX_PENDING_ECHOES = 16

    /**
     * Valida y normaliza el texto que propone el teclado. Devuelve el texto aceptado (con ',' ya
     * convertida a '.') o `null` si se rechaza y debe conservarse el texto anterior. Se rechaza:
     * cualquier carácter que no sea dígito o separador (signos, espacios, letras), más de un
     * separador, separador cuando [maxDecimals] es 0, y exceder [maxIntDigits] / [maxDecimals].
     * Vacío, "16." y ".5" son textos intermedios válidos.
     */
    fun filterInput(raw: String, maxIntDigits: Int, maxDecimals: Int): String? {
        val text = raw.replace(',', '.')
        if (text.any { !it.isDigit() && it != '.' }) return null
        if (text.count { it == '.' } > 1) return null
        val intPart = text.substringBefore('.')
        if (intPart.length > maxIntDigits) return null
        if ('.' in text) {
            if (maxDecimals <= 0) return null
            if (text.substringAfter('.').length > maxDecimals) return null
        }
        return text
    }

    /** Valor del texto, o `null` si está vacío o es inválido (p. ej. solo "."). "16." vale 16.0. */
    fun parse(text: String): Double? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.none { it.isDigit() }) return null
        return normalized.toDoubleOrNull()
    }

    /** Entero del texto, o `null` si está vacío o no es entero. */
    fun parseInt(text: String): Int? = text.trim().toIntOrNull()

    /** Texto para un valor externo: sin ceros ni notación científica ("160.0" -> "160", 62.5 -> "62.5"). */
    fun format(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    /** Resultado de [reconcile]: si hay que adoptar el valor externo y los ecos que quedan pendientes. */
    data class Reconciliation(val adoptExternal: Boolean, val pendingEchoes: List<Double?>)

    /** Registra que el usuario acaba de publicar [value]; se espera que el origen lo reemita. */
    fun recordEmission(pendingEchoes: List<Double?>, value: Double?): List<Double?> =
        (pendingEchoes + value).takeLast(MAX_PENDING_ECHOES)

    /**
     * Decide qué hacer cuando el valor externo es [external] y el campo muestra [localText]:
     * - igual (numéricamente) al texto local: ya está al día, no se toca y se olvidan los ecos;
     * - es el eco de algo que el usuario publicó antes (reemisión tardía): se ignora, y se descartan
     *   los ecos hasta ese punto;
     * - cualquier otro: cambió por una causa externa (importar respaldo, restaurar valor al perder
     *   el foco, botones +/-): se adopta.
     */
    fun reconcile(localText: String, external: Double?, pendingEchoes: List<Double?>): Reconciliation {
        if (parse(localText) == external) return Reconciliation(false, emptyList())
        val index = pendingEchoes.indexOf(external)
        if (index >= 0) return Reconciliation(false, pendingEchoes.drop(index + 1))
        return Reconciliation(true, emptyList())
    }
}
