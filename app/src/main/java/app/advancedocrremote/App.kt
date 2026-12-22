package app.advancedocrremote

import android.app.Application

class App : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        Protocol.init(this)
        Notifications.createChannels(this)
        repo = Repository(this, Store(this))
        repo.trimCache()
    }
}
