package dev.caraalink.debug

import android.content.Context

/** Release builds ship no developer tools; Advanced settings hides its Debug section. */
object DebugMenu {
    const val available = false

    @Suppress("UNUSED_PARAMETER")
    fun openDeveloperTools(context: Context) = Unit
}
