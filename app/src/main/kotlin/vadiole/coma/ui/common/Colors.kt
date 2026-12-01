package vadiole.coma.ui.common

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.annotation.SuppressLint
import android.annotation.TargetApi

class Colors(
    val dark: Boolean,
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val onSecondary: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val surface: Int,
    val surfaceContainerLow: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val surfaceContainerHighest: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val outlineVariant: Int,
    val error: Int,
    val onError: Int,
    val errorContainer: Int,
    val onErrorContainer: Int,
) {
    val scrim = 0x52000000

    companion object {
        fun of(context: Context): Colors {
            val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return scheme(context, mask == Configuration.UI_MODE_NIGHT_YES)
        }

        fun lock(context: Context): Colors = scheme(context, true)

        private fun scheme(context: Context, dark: Boolean): Colors = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> roles(context, dark)
            else -> tones(context, dark)
        }

        @SuppressLint("UseRequiresApi")
        @TargetApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        private fun roles(context: Context, dark: Boolean): Colors {
            fun c(light: Int, night: Int) = context.getColor(if (dark) night else light)
            return Colors(
                dark = dark,
                primary = c(android.R.color.system_primary_light, android.R.color.system_primary_dark),
                onPrimary = c(android.R.color.system_on_primary_light, android.R.color.system_on_primary_dark),
                primaryContainer = c(android.R.color.system_primary_container_light, android.R.color.system_primary_container_dark),
                onPrimaryContainer = c(android.R.color.system_on_primary_container_light, android.R.color.system_on_primary_container_dark),
                secondary = c(android.R.color.system_secondary_light, android.R.color.system_secondary_dark),
                onSecondary = c(android.R.color.system_on_secondary_light, android.R.color.system_on_secondary_dark),
                secondaryContainer = c(android.R.color.system_secondary_container_light, android.R.color.system_secondary_container_dark),
                onSecondaryContainer = c(android.R.color.system_on_secondary_container_light, android.R.color.system_on_secondary_container_dark),
                surface = c(android.R.color.system_surface_light, android.R.color.system_surface_dark),
                surfaceContainerLow = c(android.R.color.system_surface_container_low_light, android.R.color.system_surface_container_low_dark),
                surfaceContainer = c(android.R.color.system_surface_container_light, android.R.color.system_surface_container_dark),
                surfaceContainerHigh = c(android.R.color.system_surface_container_high_light, android.R.color.system_surface_container_high_dark),
                surfaceContainerHighest = c(android.R.color.system_surface_container_highest_light, android.R.color.system_surface_container_highest_dark),
                onSurface = c(android.R.color.system_on_surface_light, android.R.color.system_on_surface_dark),
                onSurfaceVariant = c(android.R.color.system_on_surface_variant_light, android.R.color.system_on_surface_variant_dark),
                outline = c(android.R.color.system_outline_light, android.R.color.system_outline_dark),
                outlineVariant = c(android.R.color.system_outline_variant_light, android.R.color.system_outline_variant_dark),
                error = c(android.R.color.system_error_light, android.R.color.system_error_dark),
                onError = c(android.R.color.system_on_error_light, android.R.color.system_on_error_dark),
                errorContainer = c(android.R.color.system_error_container_light, android.R.color.system_error_container_dark),
                onErrorContainer = c(android.R.color.system_on_error_container_light, android.R.color.system_on_error_container_dark),
            )
        }

        private fun tones(context: Context, dark: Boolean): Colors {
            fun c(id: Int) = context.getColor(id)
            fun mix(from: Int, to: Int, fraction: Float) = mixColor(from, to, fraction)
            val n0 = c(android.R.color.system_neutral1_1000)
            val n10 = c(android.R.color.system_neutral1_900)
            val n20 = c(android.R.color.system_neutral1_800)
            val n30 = c(android.R.color.system_neutral1_700)
            val n90 = c(android.R.color.system_neutral1_100)
            val n95 = c(android.R.color.system_neutral1_50)
            val n99 = c(android.R.color.system_neutral1_10)
            return if (dark) {
                Colors(
                    dark = true,
                    primary = c(android.R.color.system_accent1_200),
                    onPrimary = c(android.R.color.system_accent1_800),
                    primaryContainer = c(android.R.color.system_accent1_700),
                    onPrimaryContainer = c(android.R.color.system_accent1_100),
                    secondary = c(android.R.color.system_accent2_200),
                    onSecondary = c(android.R.color.system_accent2_800),
                    secondaryContainer = c(android.R.color.system_accent2_700),
                    onSecondaryContainer = c(android.R.color.system_accent2_100),
                    surface = mix(n0, n10, 0.6f),
                    surfaceContainerLow = n10,
                    surfaceContainer = mix(n10, n20, 0.2f),
                    surfaceContainerHigh = mix(n10, n20, 0.7f),
                    surfaceContainerHighest = mix(n20, n30, 0.2f),
                    onSurface = n90,
                    onSurfaceVariant = c(android.R.color.system_neutral2_200),
                    outline = c(android.R.color.system_neutral2_400),
                    outlineVariant = c(android.R.color.system_neutral2_700),
                    error = DARK.error,
                    onError = DARK.onError,
                    errorContainer = DARK.errorContainer,
                    onErrorContainer = DARK.onErrorContainer,
                )
            } else {
                Colors(
                    dark = false,
                    primary = c(android.R.color.system_accent1_600),
                    onPrimary = c(android.R.color.system_accent1_0),
                    primaryContainer = c(android.R.color.system_accent1_100),
                    onPrimaryContainer = c(android.R.color.system_accent1_700),
                    secondary = c(android.R.color.system_accent2_600),
                    onSecondary = c(android.R.color.system_accent2_0),
                    secondaryContainer = c(android.R.color.system_accent2_100),
                    onSecondaryContainer = c(android.R.color.system_accent2_700),
                    surface = mix(n95, n99, 0.75f),
                    surfaceContainerLow = mix(n95, n99, 0.25f),
                    surfaceContainer = mix(n90, n95, 0.8f),
                    surfaceContainerHigh = mix(n90, n95, 0.4f),
                    surfaceContainerHighest = n90,
                    onSurface = n10,
                    onSurfaceVariant = c(android.R.color.system_neutral2_700),
                    outline = c(android.R.color.system_neutral2_500),
                    outlineVariant = c(android.R.color.system_neutral2_200),
                    error = LIGHT.error,
                    onError = LIGHT.onError,
                    errorContainer = LIGHT.errorContainer,
                    onErrorContainer = LIGHT.onErrorContainer,
                )
            }
        }

        private val LIGHT = Colors(
            dark = false,
            primary = 0xFF2D6A4A.toInt(),
            onPrimary = 0xFFFFFFFF.toInt(),
            primaryContainer = 0xFFB0F1C8.toInt(),
            onPrimaryContainer = 0xFF0F5133.toInt(),
            secondary = 0xFF4F6354.toInt(),
            onSecondary = 0xFFFFFFFF.toInt(),
            secondaryContainer = 0xFFD1E8D6.toInt(),
            onSecondaryContainer = 0xFF374B3F.toInt(),
            surface = 0xFFF6FBF4.toInt(),
            surfaceContainerLow = 0xFFF0F5EE.toInt(),
            surfaceContainer = 0xFFEAEFE9.toInt(),
            surfaceContainerHigh = 0xFFE4EAE3.toInt(),
            surfaceContainerHighest = 0xFFDFE4DD.toInt(),
            onSurface = 0xFF171D19.toInt(),
            onSurfaceVariant = 0xFF404942.toInt(),
            outline = 0xFF707972.toInt(),
            outlineVariant = 0xFFC0C9C0.toInt(),
            error = 0xFFBA1A1A.toInt(),
            onError = 0xFFFFFFFF.toInt(),
            errorContainer = 0xFFFFDAD6.toInt(),
            onErrorContainer = 0xFF93000A.toInt(),
        )

        private val DARK = Colors(
            dark = true,
            primary = 0xFF94D5AD.toInt(),
            onPrimary = 0xFF00391F.toInt(),
            primaryContainer = 0xFF0F5133.toInt(),
            onPrimaryContainer = 0xFFB0F1C8.toInt(),
            secondary = 0xFFB5CCBA.toInt(),
            onSecondary = 0xFF213528.toInt(),
            secondaryContainer = 0xFF374B3F.toInt(),
            onSecondaryContainer = 0xFFD1E8D6.toInt(),
            surface = 0xFF0F1511.toInt(),
            surfaceContainerLow = 0xFF171D19.toInt(),
            surfaceContainer = 0xFF1B211D.toInt(),
            surfaceContainerHigh = 0xFF262B27.toInt(),
            surfaceContainerHighest = 0xFF303632.toInt(),
            onSurface = 0xFFDFE4DD.toInt(),
            onSurfaceVariant = 0xFFC0C9C0.toInt(),
            outline = 0xFF8A938B.toInt(),
            outlineVariant = 0xFF404942.toInt(),
            error = 0xFFFFB4AB.toInt(),
            onError = 0xFF690005.toInt(),
            errorContainer = 0xFF93000A.toInt(),
            onErrorContainer = 0xFFFFDAD6.toInt(),
        )
    }
}
