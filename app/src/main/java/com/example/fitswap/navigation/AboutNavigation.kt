package com.example.fitswap.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.fitswap.ui.screens.about.AboutScreen

fun NavGraphBuilder.aboutScreen(onMenuClick: () -> Unit) {
    composable(Destination.About.route) {
        AboutScreen(onMenuClick = onMenuClick)
    }
}
