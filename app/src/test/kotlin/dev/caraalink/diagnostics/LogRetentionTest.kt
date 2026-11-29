package dev.caraalink.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogRetentionTest {

    private fun name(i: Int) = "caraalink-20261129-%06d.log".format(i)

    @Test
    fun `keeps the newest files and leaves one slot for the new one`() {
        val names = (1..15).map(::name)
        val pruned = DiagnosticLogger.filesToPrune(names, names.associateWith { 1_000L })
        assertEquals((1..6).map(::name), pruned.sorted())
    }

    @Test
    fun `drops the oldest once the size cap is reached`() {
        val names = (1..5).map(::name)
        val eightMb = 8L * 1024 * 1024
        val pruned = DiagnosticLogger.filesToPrune(names, names.associateWith { eightMb })
        // Two 8 MiB files fit in 20 MiB; the third would not.
        assertEquals((1..3).map(::name), pruned.sorted())
    }

    @Test
    fun `nothing to prune under both caps`() {
        val names = (1..3).map(::name)
        assertTrue(DiagnosticLogger.filesToPrune(names, names.associateWith { 10L }).isEmpty())
    }
}
