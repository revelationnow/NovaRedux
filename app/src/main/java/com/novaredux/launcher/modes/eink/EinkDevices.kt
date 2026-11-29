package com.novaredux.launcher.modes.eink

import android.os.Build

// Makers whose Android devices have e-paper screens, as Build names them, so
// the first run can offer E-ink mode (#27). A guess, kept short: a match
// only brings the offer, never the mode itself.
object EinkDevices {

    private val MAKERS = listOf("onyx", "boox", "mudita", "bigme", "meebook", "boyue", "likebook")

    fun likely(maker: String? = Build.MANUFACTURER, brand: String? = Build.BRAND): Boolean {
        val names = "${maker.orEmpty()} ${brand.orEmpty()}".lowercase()
        return MAKERS.any { it in names }
    }
}
