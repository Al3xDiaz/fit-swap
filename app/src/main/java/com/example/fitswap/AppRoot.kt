package com.example.fitswap

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.fitswap.ui.components.RestBubbleHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.navigation.AppNavHost
import com.example.fitswap.ui.theme.FitSwapTheme
import com.example.fitswap.ui.theme.ThemeViewModel

@Composable
fun AppRoot(themeViewModel: ThemeViewModel = hiltViewModel()) {
    val appTheme by themeViewModel.appTheme.collectAsStateWithLifecycle()
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> systemDarkTheme
    }

    FitSwapTheme(darkTheme = darkTheme, palette = colorPalette) {
        Box(Modifier.fillMaxSize()) {
            AppNavHost()
            // Globo de descanso a nivel de app: visible en todas las pantallas de la sesión.
            RestBubbleHost()
        }
    }
}
