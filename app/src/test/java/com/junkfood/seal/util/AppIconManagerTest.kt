package com.junkfood.seal.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.AdaptiveIconDrawable
import com.junkfood.seal.MainActivity
import com.junkfood.seal.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], application = android.app.Application::class)
class AppIconManagerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context
            .getSharedPreferences("kirindl_launcher_icon", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun exposesExactlyFiveStableVariants() {
        assertEquals(5, AppIconVariant.entries.size)
        assertEquals("ocean", AppIconVariant.OCEAN.id)
        assertEquals("emerald", AppIconVariant.EMERALD.id)
        assertEquals("violet", AppIconVariant.VIOLET.id)
        assertEquals("crimson", AppIconVariant.CRIMSON.id)
        assertEquals("amber", AppIconVariant.AMBER.id)
    }

    @Test
    fun selectingVariantLeavesExactlyOneLauncherAliasEnabled() {
        assertTrue(AppIconManager.select(context, AppIconVariant.EMERALD.id))

        AppIconVariant.entries.forEach { variant ->
            val component =
                ComponentName(
                    context,
                    "${MainActivity::class.java.name.substringBeforeLast(".")}.${variant.aliasClassName}",
                )
            val expectedState =
                when (variant) {
                    AppIconVariant.EMERALD -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    AppIconVariant.OCEAN -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    else -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                }
            assertEquals(
                "${variant.id} alias has an unexpected component state",
                expectedState,
                context.packageManager.getComponentEnabledSetting(component),
            )
        }

        val launchIntent =
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        val launchableActivities =
            context.packageManager.queryIntentActivities(
                launchIntent,
                0,
            )
        assertEquals(1, launchableActivities.size)
        assertEquals(
            "${MainActivity::class.java.name.substringBeforeLast(".")}.${AppIconVariant.EMERALD.aliasClassName}",
            launchableActivities.single().activityInfo.name,
        )
    }

    @Test
    fun invalidVariantDoesNotChangeTheSavedIcon() {
        assertTrue(AppIconManager.select(context, AppIconVariant.VIOLET.id))
        assertFalse(AppIconManager.select(context, "not-a-real-icon"))
        assertEquals(AppIconVariant.VIOLET, AppIconManager.selectedVariant(context))
    }

    @Test
    fun allFivePreviewBitmapsAreAvailableToCompose() {
        AppIconVariant.entries.forEach { variant ->
            val bitmap =
                requireNotNull(BitmapFactory.decodeResource(context.resources, variant.previewRes)) {
                    "${variant.id} preview bitmap is missing"
                }
            assertTrue("${variant.id} preview must have a usable width", bitmap.width >= 96)
            bitmap.recycle()
        }
    }

    @Test
    fun colourSelectionIsSupportedUntilAndroidTwelve() {
        assertFalse(AppIconManager.supportsColorVariants(24))
        assertTrue(AppIconManager.supportsColorVariants(29))
        assertTrue(AppIconManager.supportsColorVariants(32))
        assertFalse(AppIconManager.supportsColorVariants(33))
        assertFalse(AppIconManager.supportsColorVariants(34))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26], application = android.app.Application::class)
class AppIconMinimumSdkResourceTest {
    @Test
    fun everyLauncherVariantResolvesAsAdaptiveIconOnMinimumSdk() {
        val context = RuntimeEnvironment.getApplication()
        AppIconVariant.entries.forEach { variant ->
            val drawable = context.resources.getDrawable(variant.iconRes, context.theme)
            assertTrue(
                "${variant.id} must resolve to an adaptive launcher icon on API 26",
                drawable is AdaptiveIconDrawable,
            )
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class)
class AppIconThemedResourceTest {
    @Test
    fun everyAdaptiveVariantIncludesAMonochromeLayer() {
        val context = RuntimeEnvironment.getApplication()
        AppIconVariant.entries.forEach { variant ->
            val drawable =
                context.resources.getDrawable(variant.iconRes, context.theme)
            assertTrue(
                "${variant.id} must resolve to an adaptive launcher icon",
                drawable is AdaptiveIconDrawable,
            )
            assertNotNull(
                "${variant.id} must expose a monochrome layer on API 33+",
                (drawable as AdaptiveIconDrawable).monochrome,
            )
        }
    }

    @Test
    fun existingMonochromeMaskContainsVisibleAndTransparentPixels() {
        val context = RuntimeEnvironment.getApplication()
        val bitmap =
            requireNotNull(
                BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.ic_launcher_monochrome,
                )
            ) {
                "Existing KirinDL monochrome launcher mask is missing"
            }
        var visiblePixels = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if ((bitmap.getPixel(x, y) ushr 24) != 0) visiblePixels++
            }
        }
        assertTrue("Monochrome mask must contain the KirinDL artwork", visiblePixels > 100)
        assertTrue(
            "Monochrome mask must not fill the full square",
            visiblePixels < bitmap.width * bitmap.height,
        )
    }

    @Test
    fun AndroidThirteenUsesTheSystemThemedIconPathWithoutManualSelection() {
        assertFalse(AppIconManager.supportsColorVariants(33))
    }
}
