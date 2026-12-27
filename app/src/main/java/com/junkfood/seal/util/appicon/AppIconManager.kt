package com.junkfood.seal.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.junkfood.seal.MainActivity
import com.junkfood.seal.R

/** The five colour treatments generated from the original KirinDL dragon artwork. */
enum class AppIconVariant(
    val id: String,
    val aliasClassName: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val iconRes: Int,
    val previewRes: Int,
) {
    OCEAN(
        id = "ocean",
        aliasClassName = "MainActivityIconOcean",
        titleRes = R.string.app_icon_ocean,
        descriptionRes = R.string.app_icon_ocean_desc,
        iconRes = R.mipmap.ic_launcher_ocean,
        previewRes = R.drawable.ic_launcher_ocean_preview,
    ),
    EMERALD(
        id = "emerald",
        aliasClassName = "MainActivityIconEmerald",
        titleRes = R.string.app_icon_emerald,
        descriptionRes = R.string.app_icon_emerald_desc,
        iconRes = R.mipmap.ic_launcher_emerald,
        previewRes = R.drawable.ic_launcher_emerald_preview,
    ),
    VIOLET(
        id = "violet",
        aliasClassName = "MainActivityIconViolet",
        titleRes = R.string.app_icon_violet,
        descriptionRes = R.string.app_icon_violet_desc,
        iconRes = R.mipmap.ic_launcher_violet,
        previewRes = R.drawable.ic_launcher_violet_preview,
    ),
    CRIMSON(
        id = "crimson",
        aliasClassName = "MainActivityIconCrimson",
        titleRes = R.string.app_icon_crimson,
        descriptionRes = R.string.app_icon_crimson_desc,
        iconRes = R.mipmap.ic_launcher_crimson,
        previewRes = R.drawable.ic_launcher_crimson_preview,
    ),
    AMBER(
        id = "amber",
        aliasClassName = "MainActivityIconAmber",
        titleRes = R.string.app_icon_amber,
        descriptionRes = R.string.app_icon_amber_desc,
        iconRes = R.mipmap.ic_launcher_amber,
        previewRes = R.drawable.ic_launcher_amber_preview,
    );

    companion object {
        fun fromId(id: String?): AppIconVariant =
            entries.firstOrNull { it.id == id } ?: OCEAN
    }
}

/**
 * Handles Android 10–12 launcher icon selection.
 *
 * Android 13+ is intentionally left to the platform's themed-icon pipeline: the active
 * adaptive icon exposes a monochrome mask and Android/launcher decides whether to tint it.
 */
object AppIconManager {
    private const val TAG = "KirinDL.AppIcon"
    private const val PREFERENCES_NAME = "kirindl_launcher_icon"
    private const val KEY_SELECTED_VARIANT = "selected_variant"
    private const val DONT_KILL_APP = PackageManager.DONT_KILL_APP

    fun supportsColorVariants(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.Q && sdkInt < Build.VERSION_CODES.TIRAMISU

    fun selectedVariant(context: Context): AppIconVariant {
        val savedId =
            context
                .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_VARIANT, AppIconVariant.OCEAN.id)
        return AppIconVariant.fromId(savedId)
    }

    /**
     * Enables the new launcher entry before disabling the old one, so the package never
     * temporarily has zero enabled launcher aliases.
     */
    fun select(context: Context, variantId: String): Boolean {
        if (!supportsColorVariants()) return false
        val targetVariant = AppIconVariant.entries.firstOrNull { it.id == variantId } ?: return false
        val appContext = context.applicationContext
        val packageManager = appContext.packageManager
        val components = AppIconVariant.entries.associateWith { componentFor(appContext, it) }
        val targetComponent = components[targetVariant] ?: return false
        val previousVariant = selectedVariant(appContext)

        return try {
            // Validate all aliases before changing any enabled state.
            components.values.forEach { component ->
                packageManager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
            }

            if (!isEffectivelyEnabled(packageManager, targetComponent, targetVariant)) {
                packageManager.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    DONT_KILL_APP,
                )
            }

            components.forEach { (variant, component) ->
                if (variant != targetVariant &&
                    isEffectivelyEnabled(packageManager, component, variant)
                ) {
                    packageManager.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        DONT_KILL_APP,
                    )
                }
            }

            val persisted =
                appContext
                    .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SELECTED_VARIANT, targetVariant.id)
                    .commit()
            if (!persisted) {
                throw IllegalStateException("Could not persist the selected launcher icon")
            }
            true
        } catch (error: Exception) {
            Log.e(TAG, "Could not switch launcher icon to ${targetVariant.id}", error)
            restorePreviousSelection(packageManager, components, previousVariant)
            false
        }
    }

    /** Restores the saved selection after app-data restoration or an APK update. */
    fun restoreSavedVariant(context: Context) {
        if (!supportsColorVariants()) return
        val savedVariant = selectedVariant(context)
        if (!select(context, savedVariant.id)) {
            Log.w(TAG, "Saved launcher icon could not be restored; keeping the installed default")
        }
    }

    private fun componentFor(context: Context, variant: AppIconVariant): ComponentName =
        ComponentName(
            context.packageName,
            "${MainActivity::class.java.name.substringBeforeLast(".")}.${variant.aliasClassName}",
        )

    private fun isEffectivelyEnabled(
        packageManager: PackageManager,
        component: ComponentName,
        variant: AppIconVariant,
    ): Boolean =
        when (packageManager.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            // Only the Ocean alias is enabled by default in the manifest.
            else -> variant == AppIconVariant.OCEAN
        }

    private fun restorePreviousSelection(
        packageManager: PackageManager,
        components: Map<AppIconVariant, ComponentName>,
        previousVariant: AppIconVariant,
    ) {
        runCatching {
            components.forEach { (variant, component) ->
                packageManager.setComponentEnabledSetting(
                    component,
                    if (variant == previousVariant) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    },
                    DONT_KILL_APP,
                )
            }
        }.onFailure { rollbackError ->
            Log.e(TAG, "Could not roll back launcher icon component states", rollbackError)
        }
    }
}
