package com.crushdroid

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.crushdroid.state.CrushStore
import com.crushdroid.ui.CrushApp
import kotlinx.browser.document

@JsFun("() => document.hidden === true")
private external fun jsIsDocumentHidden(): Boolean

@JsFun("() => { const el = document.getElementById('crush-boot-loader'); if (el) el.remove(); }")
private external fun jsRemoveBootLoader()

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val store = CrushStore()

    document.addEventListener("visibilitychange", {
        if (jsIsDocumentHidden()) {
            store.onAppBackground()
        } else {
            store.onAppForeground()
        }
    })

    jsRemoveBootLoader()

    ComposeViewport(document.body!!) {
        CrushApp(store = store)
    }
}
