package com.wereign.karteria.library

import java.text.Normalizer

private val accents = Regex("\\p{Mn}+")

internal actual fun String.withoutAccents(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(accents, "")
