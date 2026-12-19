package io.github.cyf112233.rdcafe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import io.github.cyf112233.rdcafe.ui.App
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RdCafeApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                App()
            }
        }
    }
}
