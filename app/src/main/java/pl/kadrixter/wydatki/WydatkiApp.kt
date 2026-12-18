package pl.kadrixter.wydatki

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pl.kadrixter.wydatki.data.Prefs
import pl.kadrixter.wydatki.data.db.AppDatabase
import pl.kadrixter.wydatki.data.repo.LocalNotificationRepository
import pl.kadrixter.wydatki.data.repo.NotificationRepository
import pl.kadrixter.wydatki.parsing.ParserRegistry

/** Ręczne DI: jedno miejsce, które składa zależności całej apki. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val prefs = Prefs(context)
    val db: AppDatabase = AppDatabase.build(context)
    val parsers = ParserRegistry.default()
    val notifications: NotificationRepository = LocalNotificationRepository(db, parsers)
}

class WydatkiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.container: AppContainer get() = (applicationContext as WydatkiApp).container
