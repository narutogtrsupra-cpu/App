package com.auria.music.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Finds the hosting Activity of a Compose [Context], which may be wrapped. */
fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
