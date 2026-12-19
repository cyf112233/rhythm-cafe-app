package io.github.cyf112233.rdcafe

import android.app.Application
import io.github.cyf112233.rdcafe.data.AppContainer

class RdCafeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
