package ai.bayurizki.oplosan

import android.app.Application
import ai.bayurizki.oplosan.data.ChatRepository
import ai.bayurizki.oplosan.data.HealthStore
import ai.bayurizki.oplosan.data.OplosanDatabase
import ai.bayurizki.oplosan.data.SettingsStore
import ai.bayurizki.oplosan.network.ChatApiClient
import ai.bayurizki.oplosan.network.ConnectionTester
import ai.bayurizki.oplosan.network.WaterfallRouter
import ai.bayurizki.oplosan.update.UpdateManager

/** Manual dependency container; the app is small enough that a DI framework is unnecessary. */
class AppContainer(application: Application) {
    val settingsStore: SettingsStore = SettingsStore(application)
    val healthStore: HealthStore = HealthStore(application)
    private val database: OplosanDatabase = OplosanDatabase.create(application)
    val chatRepository: ChatRepository = ChatRepository(database)
    private val apiClient: ChatApiClient = ChatApiClient()
    val waterfallRouter: WaterfallRouter = WaterfallRouter(apiClient, healthStore)
    val connectionTester: ConnectionTester = ConnectionTester()
    val updateManager: UpdateManager = UpdateManager(application)
}

class OplosanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
