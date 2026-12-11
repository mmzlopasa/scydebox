package scydebox.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import scydebox.app.nav.Destination
import scydebox.app.showcase.DemoFeed
import scydebox.core.designsystem.theme.ScydeSettings
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.diagnostics.Diagnostics
import scydebox.core.diagnostics.DiagnosticsSnapshot

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val diagnostics by lazy { Diagnostics(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        goImmersive()
        // PLAN.md §4.6: the panel stays on while the app is in front.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            var settings by remember { mutableStateOf(ScydeSettings()) }
            var destination by rememberSaveable { mutableStateOf(Destination.Home) }
            val feed = remember { DemoFeed() }
            val frame = remember { mutableStateOf(feed.next()) }
            var snapshot by remember { mutableStateOf<DiagnosticsSnapshot?>(null) }
            val context = LocalContext.current
            val view = LocalView.current

            // Demo data ticks only while visible (DESIGN.md §6: pause when not on screen).
            var resumed by remember { mutableStateOf(false) }
            LifecycleResumeEffect(Unit) {
                resumed = true
                diagnostics.setTracking(true)
                onPauseOrDispose {
                    resumed = false
                    diagnostics.setTracking(false)
                }
            }
            LaunchedEffect(resumed) {
                while (resumed && isActive) {
                    delay(DemoFeed.TICK_MS)
                    frame.value = feed.next()
                }
            }
            LaunchedEffect(resumed, destination) {
                while (resumed && destination == Destination.Diagnostics && isActive) {
                    snapshot = diagnostics.snapshot(context, view)
                    delay(1_000)
                }
            }

            ScydeTheme(settings) {
                ScydeboxRoot(
                    destination = destination,
                    frame = frame,
                    diagnostics = snapshot,
                    actions = RootActions(
                        onSelect = { destination = it },
                        onToggleLiteEffects = { settings = settings.copy(liteEffects = !settings.liteEffects) },
                        onToggleReduceMotion = { settings = settings.copy(reduceMotion = !settings.reduceMotion) },
                        onResetDiagnostics = diagnostics::reset,
                    ),
                )
            }
        }
        diagnostics.attach(this)
    }

    private fun goImmersive() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
