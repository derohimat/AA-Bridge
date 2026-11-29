package dev.caraalink.wireless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

class HotspotNetworkTest {

    private fun iface(name: String, ip: String, prefix: Int = 24) =
        LocalIface(name, InetAddress.getByName(ip) as Inet4Address, prefix)

    @Test
    fun `picks the tethering interface, not the phone's own networks`() {
        val all = listOf(
            iface("wlan0", "192.168.1.23"),       // home Wi-Fi the phone is on
            iface("wlan1", "192.168.43.1"),       // hotspot (Pixel-style name)
            iface("swlan0", "10.12.7.1"),         // hotspot (Samsung-style name)
            iface("p2p-wlan0-0", "192.168.49.1"), // Wi-Fi Direct, handled separately
            iface("rmnet_data0", "10.0.0.5"),     // mobile data
            iface("tun0", "10.8.0.2"),            // VPN
        )
        val picked = HotspotNetwork.pick(all, phoneNetworks = setOf("wlan0", "rmnet_data0", "tun0")).map { it.name }
        assertEquals(listOf("wlan1", "swlan0"), picked)
    }

    @Test
    fun `a hotspot on wlan0 counts when the phone isn't on Wi-Fi itself`() {
        val picked = HotspotNetwork.pick(listOf(iface("wlan0", "192.168.43.1")), phoneNetworks = setOf("rmnet_data0"))
        assertEquals(listOf("wlan0"), picked.map { it.name })
    }

    @Test
    fun `public addresses are never a hotspot`() {
        assertTrue(HotspotNetwork.pick(listOf(iface("wlan1", "8.8.8.8")), emptySet()).isEmpty())
    }

    @Test
    fun `probes every other host in a 24-bit subnet`() {
        val hosts = HotspotNetwork.hostsToProbe(iface("swlan0", "192.168.43.1"))
        assertEquals(253, hosts.size)
        assertEquals("192.168.43.2", hosts.first())
        assertEquals("192.168.43.254", hosts.last())
        assertFalse("192.168.43.1" in hosts)
    }

    @Test
    fun `wide subnets are capped to the 24 bits around the phone`() {
        val hosts = HotspotNetwork.hostsToProbe(iface("wlan1", "10.12.7.1", prefix = 16))
        assertEquals(253, hosts.size)
        assertTrue(hosts.all { it.startsWith("10.12.7.") })
    }

    @Test
    fun `small subnets stay small`() {
        assertEquals(listOf("192.168.43.2"), HotspotNetwork.hostsToProbe(iface("wlan1", "192.168.43.1", prefix = 30)))
    }
}
