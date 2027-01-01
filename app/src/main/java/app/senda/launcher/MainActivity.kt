package app.senda.launcher

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.ui.AutoBackground
import app.senda.launcher.ui.LauncherScreen
import app.senda.launcher.ui.LauncherViewModel
import app.senda.launcher.ui.SendaTheme
import app.senda.launcher.ui.SimpleLauncher
import app.senda.launcher.ui.rememberCurrentTime

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        applyRotation(viewModel.settings.value.rotate)
        viewModel.followDayAndNight()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.rotate) { applyRotation(settings.rotate) }
            val simple by viewModel.simple.collectAsStateWithLifecycle()
            if (simple.enabled) {
                SimpleLauncher(viewModel, settings)
            } else {
                SendaTheme(settings) {
                    if (settings.autoTheme) {
                        val now by rememberCurrentTime()
                        LaunchedEffect(now) { viewModel.followDayAndNight() }
                        AutoBackground(settings.autoDark)
                    }
                    LauncherScreen(viewModel)
                }
            }
        }
    }

    /** Upright unless the user lets it turn; then the phone's own auto-rotate setting decides. */
    private fun applyRotation(rotate: Boolean) {
        requestedOrientation =
            if (rotate) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.followDayAndNight()
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgets.start()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgets.stop()
    }

    // Widget settings are opened by the system with a request code, so the newer result API cannot be used.
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        viewModel.widgets.onActivityResult(this, requestCode, resultCode)
    }

    override fun onResume() {
        super.onResume()
        viewModel.followDayAndNight()
        viewModel.refreshSystemState()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home while Senda is already in front brings it back to the favorites.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.onHomePressed()
    }
}
