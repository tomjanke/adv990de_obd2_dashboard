package de.adv990de.obd2.ui.welcome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.AppTopBar
import de.adv990de.obd2.ui.settings.DemoBlock
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Test-only selectors des Willkommensbildschirms. */
internal const val WELCOME_TEST_TAG = "welcome"
internal const val WELCOME_INTRO_TEST_TAG = "welcome_intro"
internal const val WELCOME_SKIP_TEST_TAG = "welcome_skip"
internal const val WELCOME_DEMO_BLOCKED_TEST_TAG = "welcome_demo_blocked"
internal fun welcomeChoiceTestTag(choice: WelcomeChoice) = "welcome_choice_${choice.name.lowercase()}"

/** Mindesthoehe eines Weges: ueber den 56 dp des Theme, weil jede Karte zwei Zeilen traegt (Titel und Satz). */
private val CHOICE_MIN_HEIGHT = 72.dp

/** Ab dieser Breite stehen Einleitung und Wege nebeneinander (Querformat: die Hoehe ist knapp). */
private val WIDE_BREAKPOINT = 600.dp

/**
 * Der Willkommensbildschirm: ein Bildschirm, eine Frage, drei grosse Wege und "Ueberspringen". Zustandslos — der Rahmen ([WelcomeScreen]) haelt ViewModel und Navigation.
 *
 * [demoBlock] sperrt den Weg "Demo ansehen" mit seinem Grund (die Demo ersetzt nie eine echte Verbindung); [busy] sperrt alle Wege, solange die Demo startet (kein doppelter Tipp).
 * [onBack] zeigt eine Kopfleiste mit Zurueck-Pfeil — nur dort, wo der Bildschirm als Seite geoeffnet wurde (Einstellungen → "Einfuehrung"); beim ersten Start gibt es sie nicht.
 */
@Composable
fun WelcomeContent(
    demoBlock: DemoBlock?,
    busy: Boolean,
    onChoose: (WelcomeChoice) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            if (onBack != null) {
                AppTopBar(
                    title = { Text(stringResource(R.string.settings_onboarding_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back_desc))
                        }
                    },
                )
            }
        },
        // Die Kopfleiste behandelt die Statusleiste selbst; ohne sie sorgt der Scaffold fuer alle System-Insets. Als Seite bleibt die Navigationsleiste des Systems: die Hauptmenue-Leiste, die sonst
        // ihren Abstand haelt (navigationBarsPadding), fehlt auf dieser Route (bottomNavVisible), und ohne diesen Rand laegen "Ueberspringen" und die Kartenkanten am Ende des Scrollens darunter.
        contentWindowInsets = if (onBack != null) WindowInsets.navigationBars else ScaffoldDefaults.contentWindowInsets,
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize().testTag(WELCOME_TEST_TAG)) {
            if (maxWidth >= WIDE_BREAKPOINT) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { Intro() }
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { Choices(demoBlock, busy, onChoose) }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Intro()
                    Choices(demoBlock, busy, onChoose)
                }
            }
        }
    }
}

/** Titel und der einleitende Satz (zwei Zeilen: was die App ist, und wofuer sie erprobt ist). */
@Composable
private fun Intro() {
    Text(
        stringResource(R.string.welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    Column(modifier = Modifier.testTag(WELCOME_INTRO_TEST_TAG), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.welcome_intro_1), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.welcome_intro_2),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Die Frage, die drei Wege und "Ueberspringen". */
@Composable
private fun Choices(demoBlock: DemoBlock?, busy: Boolean, onChoose: (WelcomeChoice) -> Unit) {
    Text(
        stringResource(R.string.welcome_question),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
    ChoiceCard(
        choice = WelcomeChoice.Adapter,
        title = stringResource(R.string.welcome_adapter_title),
        summary = stringResource(R.string.welcome_adapter_summary),
        enabled = !busy,
        onClick = { onChoose(WelcomeChoice.Adapter) },
    )
    ChoiceCard(
        choice = WelcomeChoice.Demo,
        title = stringResource(R.string.welcome_demo_title),
        // Ist die Demo gesperrt, steht der Grund an der Stelle des Satzes: "erst trennen" statt eines toten Knopfes ohne Erklaerung.
        summary = demoBlock?.let { stringResource(it.messageRes) } ?: stringResource(R.string.welcome_demo_summary),
        enabled = !busy && demoBlock == null,
        onClick = { onChoose(WelcomeChoice.Demo) },
        summaryTag = if (demoBlock != null) WELCOME_DEMO_BLOCKED_TEST_TAG else null,
    )
    ChoiceCard(
        choice = WelcomeChoice.LogbookOnly,
        title = stringResource(R.string.welcome_logbook_title),
        summary = stringResource(R.string.welcome_logbook_summary),
        enabled = !busy,
        onClick = { onChoose(WelcomeChoice.LogbookOnly) },
    )
    TextButton(
        onClick = { onChoose(WelcomeChoice.Skip) },
        enabled = !busy,
        modifier = Modifier.heightIn(min = 56.dp).testTag(WELCOME_SKIP_TEST_TAG),
    ) { Text(stringResource(R.string.welcome_skip)) }
}

/** Ein Weg: eckige Karte mit Titel und einem Satz, mindestens [CHOICE_MIN_HEIGHT] hoch, die ganze Flaeche ist die Trefferflaeche. */
@Composable
private fun ChoiceCard(
    choice: WelcomeChoice,
    title: String,
    summary: String,
    enabled: Boolean,
    onClick: () -> Unit,
    summaryTag: String? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.6f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(welcomeChoiceTestTag(choice))
                .heightIn(min = CHOICE_MIN_HEIGHT)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (summaryTag != null) Modifier.testTag(summaryTag) else Modifier,
            )
        }
    }
}

// region — Previews

@Preview(name = "Welcome · light, first start", showBackground = true, heightDp = 900)
@Composable
private fun PreviewWelcomeLight() {
    PreviewTheme(dark = false) { WelcomeContent(demoBlock = null, busy = false, onChoose = {}) }
}

@Preview(name = "Welcome · dark, demo blocked, with back arrow", showBackground = true, heightDp = 900)
@Composable
private fun PreviewWelcomeDarkBlocked() {
    PreviewTheme(dark = true) { WelcomeContent(demoBlock = DemoBlock.Connected, busy = false, onChoose = {}, onBack = {}) }
}

// endregion
