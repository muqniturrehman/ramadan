package com.ramadanrise.app.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** A screen a notification asked to open ("PRAYERS", "TASBEEH", "DUA:<id>"), consumed by [RiseRoot]. */
object DeepLink {
    val pending = MutableStateFlow<String?>(null)
}
