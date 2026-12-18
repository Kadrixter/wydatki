package pl.kadrixter.wydatki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.map
import pl.kadrixter.wydatki.container
import pl.kadrixter.wydatki.data.Prefs
import pl.kadrixter.wydatki.ui.debug.DebugScreen
import pl.kadrixter.wydatki.ui.decor.DecorBackground
import pl.kadrixter.wydatki.ui.decor.DecorKind
import pl.kadrixter.wydatki.ui.decor.DecorSettings
import pl.kadrixter.wydatki.ui.home.HomeScreen
import pl.kadrixter.wydatki.ui.onboarding.OnboardingScreen
import pl.kadrixter.wydatki.ui.theme.LocalPalette

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val DEBUG = "debug"
}

fun Prefs.decorSettings() = DecorSettings(
    kind = runCatching { DecorKind.valueOf(decorKind) }.getOrDefault(DecorKind.AUTO),
    count = decorCount,
    size = decorSize,
    speed = decorSpeed,
    wind = decorWind,
)

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    val prefs = ctx.container.prefs
    val pal = LocalPalette.current
    val decor by remember { prefs.changes().map { prefs.decorSettings() } }.collectAsState(prefs.decorSettings())

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        DecorBackground(decor, pal.accent, Modifier.fillMaxSize())

        val nav = rememberNavController()
        val start = remember { if (prefs.onboardingDone) Routes.HOME else Routes.ONBOARDING }
        NavHost(nav, startDestination = start) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onDone = {
                    prefs.onboardingDone = true
                    if (nav.previousBackStackEntry != null) nav.popBackStack()
                    else nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                })
            }
            composable(Routes.HOME) {
                HomeScreen(
                    openDebug = { nav.navigate(Routes.DEBUG) },
                    openPermissions = { nav.navigate(Routes.ONBOARDING) },
                )
            }
            composable(Routes.DEBUG) {
                DebugScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}
