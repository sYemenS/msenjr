package com.example.data.model

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.runtime.compositionLocalOf

const val DEFAULT_DYNAMIC_APP_NAME = "خطابه مسيار"

val LocalAppName = compositionLocalOf { DEFAULT_DYNAMIC_APP_NAME }

/**
 * Pre-configured AndroidManifest <activity-alias> options for changing the
 * launcher label under the app icon on the phone's home screen dynamically via PackageManager.
 */
enum class LauncherAliasOption(
    val key: String,
    val labelArabic: String,
    val aliasClassName: String
) {
    KHATABA_MISYAR(
        key = "khataba_misyar",
        labelArabic = "خطابه مسيار",
        aliasClassName = "com.example.AliasKhatabaMisyar"
    ),
    ZAWAJ_MISYAR(
        key = "zawaj_misyar",
        labelArabic = "زواج مسيار",
        aliasClassName = "com.example.AliasZawajMisyar"
    ),
    KHATABA_ZAWAJ(
        key = "khataba_zawaj",
        labelArabic = "خطابة زواج",
        aliasClassName = "com.example.AliasKhatabaZawaj"
    ),
    KHATABAT_MISYAR(
        key = "khatabat_misyar",
        labelArabic = "خطابات مسيار",
        aliasClassName = "com.example.AliasKhatabatMisyar"
    ),
    KHATABAT_ARAB(
        key = "khatabat_arab",
        labelArabic = "خطابات الوطن العربي",
        aliasClassName = "com.example.AliasKhatabatArab"
    );

    companion object {
        fun fromKeyOrLabel(value: String?): LauncherAliasOption {
            if (value.isNullOrBlank()) return KHATABA_MISYAR
            return entries.firstOrNull {
                it.key.equals(value.trim(), ignoreCase = true) ||
                    it.labelArabic == value.trim() ||
                    it.aliasClassName == value.trim()
            } ?: KHATABA_MISYAR
        }
    }
}

object LauncherIconAliasManager {
    private const val TAG = "LauncherAliasManager"

    /**
     * Switches the active launcher <activity-alias> using PackageManager so the app icon label
     * on the phone's home screen changes to the chosen option without requiring code changes.
     */
    fun applyLauncherAlias(context: Context, targetOption: LauncherAliasOption): Boolean {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName

            // 1. Enable the target alias first so there is always an active launcher entry
            val targetComponent = ComponentName(pkg, targetOption.aliasClassName)
            val currentState = pm.getComponentEnabledSetting(targetComponent)
            if (currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // 2. Disable all other launcher aliases
            LauncherAliasOption.entries
                .filter { it != targetOption }
                .forEach { otherOption ->
                    val otherComponent = ComponentName(pkg, otherOption.aliasClassName)
                    val otherState = pm.getComponentEnabledSetting(otherComponent)
                    if (otherState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            otherComponent,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error switching launcher activity-alias: ${e.message}", e)
            false
        }
    }
}
