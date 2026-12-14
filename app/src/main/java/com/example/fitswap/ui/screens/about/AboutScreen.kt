package com.example.fitswap.ui.screens.about

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.fitswap.R
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.MenuNavigationIcon

/** Versión legible (p. ej. "1.0") leída de PackageInfo; "desconocida" si no se puede obtener. */
internal fun appVersionLabel(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull() ?: "desconocida"

@Composable
fun AboutScreen(onMenuClick: () -> Unit) {
    val context = LocalContext.current
    val version = remember { appVersionLabel(context) }

    Scaffold(
        topBar = {
            AppTopBar(title = "Acerca de", navigationIcon = { MenuNavigationIcon(onMenuClick = onMenuClick) })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
                .testTag("aboutScreen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text("Versión $version", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("aboutVersion"))

            Text("Animaciones", style = MaterialTheme.typography.titleMedium)
            Text(
                "Animaciones de los ejercicios: obra original de FitSwap (figuras de palitos creadas " +
                    "para la app, sin material de terceros).",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text("Sonidos", style = MaterialTheme.typography.titleMedium)
            Text(
                "Los sonidos de aviso son obra original de FitSwap, generados por la propia app " +
                    "(sin material de terceros).",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("aboutSounds"),
            )
        }
    }
}
