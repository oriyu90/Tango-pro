package com.example.tangopro.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.coroutines.MainScope

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    registerServiceWorker()
    acquireDatabaseLock { acquired ->
        // Mount inside #app, which index.html insets by the CSS safe-area
        // values, so the iOS standalone status bar / Dynamic Island and
        // home indicator never cover the top wordbook bar or the bottom
        // controls. Mounting on <body> would draw under them.
        ComposeViewport(viewportContainerId = "app") {
            if (acquired) {
                TangoWebApp(WebAppState(WebRepository.open(), MainScope()))
            } else {
                DatabaseLockedScreen()
            }
        }
        removeLoading()
    }
}
