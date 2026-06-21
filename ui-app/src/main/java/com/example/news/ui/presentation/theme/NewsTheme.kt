package com.example.news.ui.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun NewsTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Memoize: dynamicColorScheme allocates a full Material3 palette and
    // would otherwise be recomputed on every parent recomposition (every
    // StateFlow tick), starving the bottom-sheet animation of frames.
    val colors = remember(context, dark, supportsDynamic) {
        when {
            supportsDynamic && dark -> dynamicDarkColorScheme(context)
            supportsDynamic && !dark -> dynamicLightColorScheme(context)
            dark -> darkColorScheme()
            else -> lightColorScheme()
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}
