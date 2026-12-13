package com.example.fitswap.ui.screens.about

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.fitswap.R
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.MenuNavigationIcon
import com.example.fitswap.ui.screens.activeworkout.openHttps

const val WGER_URL = "https://wger.de"
const val CC_BY_SA_URL = "https://creativecommons.org/licenses/by-sa/3.0/"

/** Versión legible (p. ej. "1.0") leída de PackageInfo; "desconocida" si no se puede obtener. */
internal fun appVersionLabel(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull() ?: "desconocida"

@Composable
fun AboutScreen(onMenuClick: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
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

            Text("Imágenes y animaciones", style = MaterialTheme.typography.titleMedium)
            Text(
                "Animaciones de los ejercicios: obra original de FitSwap (figuras de palitos creadas " +
                    "para la app, sin material de terceros).",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Imágenes de demostración: proporcionadas por wger (Everkinetic y wger.de), " +
                    "bajo licencia Creative Commons Atribución-CompartirIgual 3.0 (CC BY-SA 3.0). " +
                    "Se enlazan desde su sitio original y no se incluyen en la app.",
                style = MaterialTheme.typography.bodyMedium,
            )
            LinkText("wger.de", WGER_URL, "aboutLinkWger") { openHttps(uriHandler, it) }
            LinkText("Licencia CC BY-SA 3.0", CC_BY_SA_URL, "aboutLinkLicense") { openHttps(uriHandler, it) }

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

@Composable
private fun LinkText(label: String, url: String, tag: String, onOpen: (String) -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .testTag(tag)
            .clickable(role = Role.Button) { onOpen(url) }
            .heightIn(min = 48.dp)
            .padding(vertical = 12.dp),
    )
}
