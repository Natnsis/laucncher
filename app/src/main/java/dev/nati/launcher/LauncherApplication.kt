package dev.nati.launcher

import android.app.Application
import dev.nati.launcher.data.AppContainer

class LauncherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val android.content.Context.container: AppContainer
    get() = (applicationContext as LauncherApplication).container
