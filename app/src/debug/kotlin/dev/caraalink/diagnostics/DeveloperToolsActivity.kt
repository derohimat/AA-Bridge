package dev.caraalink.diagnostics

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.caraalink.aa.AaPreviewActivity
import dev.caraalink.ui.GlowButton
import dev.caraalink.ui.SubScreen
import dev.caraalink.ui.theme.AaBridgeTheme
import dev.caraalink.ui.theme.Dash

/** Debug builds only: log export and the on-phone Android Auto preview. English only, on purpose. */
class DeveloperToolsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            AaBridgeTheme {
                SubScreen("Developer tools", onBack = ::finish) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Tool("Share latest log", ::shareLatestLog)
                        Tool("Save log to Downloads", ::saveLogToDownloads)
                        Tool("Clear logs", ::clearLogs)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Car Preview starts (or attaches to) a real Android Auto session on this phone, " +
                                "with decoded video and touch, for testing without the car.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Dash.Muted,
                        )
                        Tool("Car Preview") { startActivity(Intent(this@DeveloperToolsActivity, AaPreviewActivity::class.java)) }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Tool(label: String, onClick: () -> Unit) {
        Spacer(Modifier.height(8.dp))
        GlowButton(label, onClick)
    }

    private fun latestLog() = DiagnosticLogger(this, "app").let { it to it.latestLogFile() }

    private fun shareLatestLog() {
        val (logger, file) = latestLog()
        if (!file.exists() || file.length() == 0L) return toast("No logs yet")
        startActivity(Intent.createChooser(logger.shareFileIntent(file), "Share AA Bridge logs"))
    }

    private fun saveLogToDownloads() {
        val (logger, file) = latestLog()
        if (!file.exists() || file.length() == 0L) return toast("No logs yet")
        toast(logger.saveToDownloads(file)?.let { "Saved $it to Downloads" } ?: "Save failed")
    }

    private fun clearLogs() {
        DiagnosticLogger.clearAll(this)
        toast("Logs cleared")
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
