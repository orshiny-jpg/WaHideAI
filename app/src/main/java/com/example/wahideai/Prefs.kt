package com.example.wahideai

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val MODE = "mode"          // 0 = auto (follow system), 1 = light, 2 = dark
    const val KEYWORDS = "keywords"  // extra comma separated descriptions to match
    const val COLOR = "color"        // optional custom hex colour, e.g. #0B141A
    const val DEBUG = "debug"        // record buttons seen in WhatsApp

    fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("wahide", Context.MODE_PRIVATE)

    // separate file so recording does not retrigger the settings listener
    fun dumpSp(c: Context): SharedPreferences =
        c.getSharedPreferences("wahide_dump", Context.MODE_PRIVATE)
}
