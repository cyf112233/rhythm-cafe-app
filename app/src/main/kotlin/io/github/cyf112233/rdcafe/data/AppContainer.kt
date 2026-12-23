package io.github.cyf112233.rdcafe.data

import android.content.Context
import cafe.rdcafe.core.RhythmCafeClient
import cafe.rdcafe.core.auth.AuthStore
import cafe.rdcafe.core.auth.PersistentAuthStore
import io.github.cyf112233.rdcafe.ui.MyLevelsRefreshBus
import io.github.cyf112233.rdcafe.ui.SearchRequestBus

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val authStore: AuthStore = PersistentAuthStore(
        SharedPrefsKeyValueStore(appContext.getSharedPreferences("rdcafe_auth", Context.MODE_PRIVATE)),
    )

    val preferences = AppPreferences(
        appContext.getSharedPreferences("rdcafe_app", Context.MODE_PRIVATE),
    )

    val client: RhythmCafeClient = RhythmCafeClient.create(authStore = authStore)

    val searchRequests = SearchRequestBus()

    val myLevelsRefresh = MyLevelsRefreshBus()
}
