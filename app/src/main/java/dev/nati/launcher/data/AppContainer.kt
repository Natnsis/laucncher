package dev.nati.launcher.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI: one instance of every long-lived repository, owned by the Application. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(appContext, scope)
    val apps = AppRepository(appContext, scope)
    val icons = IconProvider(appContext)
    val media = MediaRepository(appContext, scope)
    val battery = BatteryMonitor(appContext, scope)
    val clock = ClockTicker(appContext, scope)
    val weather = WeatherRepository(appContext, scope, settings)
    val images = ImageStore(appContext)
    val calendar = CalendarRepository(appContext)
    val contacts = ContactsRepository(appContext)
    val notifications = NotificationRepository(appContext)
    val lockScreen = dev.nati.launcher.system.LockScreenController(appContext)
}
