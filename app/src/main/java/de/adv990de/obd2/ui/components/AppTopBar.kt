package de.adv990de.obd2.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.tooling.preview.Preview
import de.adv990de.obd2.ui.theme.PreviewTheme

/**
 * Die Kopfleiste jeder Seite (Cockpit-Pro, Phase 2): [TopAppBar] mit einer 1-dp-Haarlinie in `outline` am unteren
 * Rand. Die Linie liegt **in** der Leiste (gezeichnet ueber dem Inhalt, kein zusaetzlicher dp), die Leiste bleibt
 * so hoch wie bisher. Nie `TopAppBar(` direkt aufrufen (`TopBarSourceTest`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val line = MaterialTheme.colorScheme.outline
    TopAppBar(
        title = title,
        modifier = modifier.drawWithContent {
            drawContent()
            val thickness = 1.dp.toPx()
            drawRect(line, topLeft = Offset(0f, size.height - thickness), size = Size(size.width, thickness))
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

// region — Previews

@Composable
private fun AppTopBarPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        AppTopBar(
            title = { Text("Einstellungen") },
            navigationIcon = { IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) } },
        )
    }
}

@Preview(name = "AppTopBar · light", showBackground = true, widthDp = 420)
@Composable
private fun PreviewAppTopBarLight() = PreviewTheme(dark = false) { AppTopBarPreviewContent() }

@Preview(name = "AppTopBar · dark (blue)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewAppTopBarDark() = PreviewTheme(dark = true) { AppTopBarPreviewContent() }

// endregion
