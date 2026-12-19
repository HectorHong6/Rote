package com.rote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rote.app.ui.splash.SplashScreen
import com.rote.app.ui.theme.LocalRoteColors
import com.rote.app.ui.theme.RoteTheme
import com.rote.app.ui.theme.ThemeId
import com.rote.app.ui.theme.paletteFor
import com.rote.app.ui.today.TodayScreen
import com.rote.app.ui.today.TodayViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        setContent { RoteRoot() }
    }
}

@Composable
private fun RoteRoot(vm: TodayViewModel = viewModel()) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> vm.flushNow()
                Lifecycle.Event.ON_RESUME -> vm.checkRollover()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val theme = vm.theme
    val fontSize = vm.fontSize
    if (theme == null || fontSize == null) {
        // First frames before DataStore answers: just paper colour, no flash of wrong theme.
        Box(
            Modifier
                .fillMaxSize()
                .background(paletteFor(ThemeId.PINK).background)
        )
        return
    }

    RoteTheme(theme, fontSize.scale) {
        val colors = LocalRoteColors.current
        var splashDone by rememberSaveable { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            if (!splashDone) {
                SplashScreen(onFinished = { splashDone = true })
            } else {
                TodayScreen(vm)
            }
        }
    }
}
