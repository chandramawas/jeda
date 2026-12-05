package com.chandramawas.jeda.service

object TransientWindowFilter {
    val SYSTEM_UI_PACKAGES: Set<String> = setOf(
        "com.android.systemui",
        "android",
        "com.miui.systemui",
        "com.oplus.systemui",
        "com.coloros.systemui",
    )

    fun shouldIgnoreWindowChange(
        eventPackage: String,
        eventClassName: String?,
        selfPackage: String,
        hasActiveOverlay: Boolean,
        isPreviewActive: Boolean,
        imePackages: Set<String> = emptySet(),
    ): Boolean {
        if (eventPackage in SYSTEM_UI_PACKAGES) return true
        if (eventPackage in imePackages) return true
        if (eventPackage == selfPackage) {
            if (isPreviewActive) return true
            if (hasActiveOverlay && eventClassName?.contains("MainActivity") != true) return true
        }
        return false
    }
}
