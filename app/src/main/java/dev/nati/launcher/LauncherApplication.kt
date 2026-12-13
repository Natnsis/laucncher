package dev.nati.launcher

import android.app.Application
import dev.nati.launcher.data.AppContainer
import dev.nati.launcher.ui.theme.DialTokens
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class LauncherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Every screen (and the screensaver) reads colours from DialTokens; follow the chosen palette.
        MainScope().launch { container.settings.settings.collect { DialTokens.palette = it.theme } }
    }
}

val android.content.Context.container: AppContainer
    get() = (applicationContext as LauncherApplication).container
