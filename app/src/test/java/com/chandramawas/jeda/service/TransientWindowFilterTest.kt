package com.chandramawas.jeda.service

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TransientWindowFilterTest {

    private val selfPackage = "com.chandramawas.jeda"
    private val imePackages = setOf("com.google.android.inputmethod.latin")

    @Test
    fun `ignores standard android systemui and android packages`() {
        assertTrue(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "com.android.systemui",
                eventClassName = "android.widget.FrameLayout",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
        assertTrue(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "android",
                eventClassName = "android.app.Dialog",
                selfPackage = selfPackage,
                hasActiveOverlay = false,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }

    @Test
    fun `ignores OEM systemui packages`() {
        listOf("com.miui.systemui", "com.oplus.systemui", "com.coloros.systemui").forEach { oemPkg ->
            assertTrue(
                TransientWindowFilter.shouldIgnoreWindowChange(
                    eventPackage = oemPkg,
                    eventClassName = "android.view.View",
                    selfPackage = selfPackage,
                    hasActiveOverlay = true,
                    isPreviewActive = false,
                    imePackages = imePackages,
                ),
                "Expected $oemPkg to be ignored",
            )
        }
    }

    @Test
    fun `ignores active IME packages`() {
        assertTrue(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "com.google.android.inputmethod.latin",
                eventClassName = "android.inputmethodservice.SoftInputWindow",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }

    @Test
    fun `ignores self overlay window when active overlay is shown`() {
        assertTrue(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = selfPackage,
                eventClassName = "android.widget.ScrollView",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }

    @Test
    fun `ignores self MainActivity only during preview mode`() {
        assertTrue(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = selfPackage,
                eventClassName = "com.chandramawas.jeda.MainActivity",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = true,
                imePackages = imePackages,
            ),
        )
        assertFalse(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = selfPackage,
                eventClassName = "com.chandramawas.jeda.MainActivity",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
        assertFalse(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = selfPackage,
                eventClassName = "com.chandramawas.jeda.MainActivity",
                selfPackage = selfPackage,
                hasActiveOverlay = false,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }

    @Test
    fun `does not ignore real non-target apps like WhatsApp or Launcher`() {
        assertFalse(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "com.whatsapp",
                eventClassName = "com.whatsapp.HomeActivity",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = true,
                imePackages = imePackages,
            ),
        )
        assertFalse(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "com.google.android.apps.nexuslauncher",
                eventClassName = "com.android.launcher3.uiovertouch.QuickstepLauncher",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }

    @Test
    fun `does not ignore target apps like YouTube`() {
        assertFalse(
            TransientWindowFilter.shouldIgnoreWindowChange(
                eventPackage = "com.google.android.youtube",
                eventClassName = "com.google.android.apps.youtube.app.watchwhile.MainActivity",
                selfPackage = selfPackage,
                hasActiveOverlay = true,
                isPreviewActive = false,
                imePackages = imePackages,
            ),
        )
    }
}
