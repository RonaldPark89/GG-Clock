package com.ronald.syncclock.shared.core

import java.util.Locale

/** UI language: Korean when the device language is Korean, English otherwise. */
object Lang {
    fun isKorean(locale: Locale = Locale.getDefault()): Boolean = locale.language == "ko"
}
