package dev.caraalink.debug

import android.content.Context
import android.content.Intent
import dev.caraalink.diagnostics.DeveloperToolsActivity

/** Debug builds: the Debug section of Advanced settings, and Developer tools behind it. */
object DebugMenu {
    const val available = true

    fun openDeveloperTools(context: Context) {
        context.startActivity(Intent(context, DeveloperToolsActivity::class.java))
    }
}
