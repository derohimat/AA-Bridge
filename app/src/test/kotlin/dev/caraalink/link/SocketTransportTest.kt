package dev.caraalink.link

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SocketTransportTest {
    @Test
    fun acceptsOnlyTheWifiDirectInterface() {
        assertTrue(SocketTransport.acceptsInterface("p2p-wlan0-0"))
        assertFalse(SocketTransport.acceptsInterface("wlan0"))
        assertFalse(SocketTransport.acceptsInterface("lo"))
        assertFalse(SocketTransport.acceptsInterface(null))
    }

    @Test
    fun acceptsThePhonesHotspotButNotItsOtherNetworks() {
        val hotspots = setOf("swlan0")
        assertTrue(SocketTransport.acceptsInterface("swlan0", hotspots))
        assertTrue(SocketTransport.acceptsInterface("p2p-wlan0-0", hotspots))
        assertFalse(SocketTransport.acceptsInterface("wlan0", hotspots))
        assertFalse(SocketTransport.acceptsInterface("rmnet_data0", hotspots))
    }
}
