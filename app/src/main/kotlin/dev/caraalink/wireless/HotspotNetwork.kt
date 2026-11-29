package dev.caraalink.wireless

import android.content.Context
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import dev.caraalink.diagnostics.DiagnosticLogger
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** One IPv4 address on a local interface, with its prefix length. */
data class LocalIface(val name: String, val address: Inet4Address, val prefix: Int)

/**
 * The phone's own hotspot, for cars whose head unit joins it as a Wi-Fi client. Android gives apps no
 * hotspot API, so it is found by elimination: a Wi-Fi interface with a private IPv4 address that is not
 * one of the phone's own networks (station Wi-Fi, mobile data, VPN all are; a tethering interface is not).
 */
object HotspotNetwork {
    /** The address the service and the Nearby list use for "the car on this phone's hotspot". */
    const val ADDRESS = "hotspot"

    /** Hotspot interface names seen by the last [current] call; [dev.caraalink.link.SocketTransport] accepts these. */
    @Volatile
    var interfaceNames: Set<String> = emptySet()
        private set

    private const val PROBE_TIMEOUT_MS = 500
    private const val PROBE_THREADS = 32
    private val WIFI_LIKE = Regex("^(wlan|swlan|ap|softap|wifi|wigig)\\d*.*")

    /** The hotspot interfaces right now; empty when the hotspot is off. */
    fun current(context: Context): List<LocalIface> {
        val all = runCatching {
            NetworkInterface.getNetworkInterfaces().toList().filter { runCatching { it.isUp && !it.isLoopback }.getOrDefault(false) }
                .flatMap { nif ->
                    nif.interfaceAddresses.mapNotNull { a ->
                        (a.address as? Inet4Address)?.let { LocalIface(nif.name, it, a.networkPrefixLength.toInt()) }
                    }
                }
        }.getOrDefault(emptyList())
        return pick(all, phoneNetworkInterfaces(context)).also { found -> interfaceNames = found.map { it.name }.toSet() }
    }

    /** Interfaces of networks the phone itself is on; a hotspot isn't one of them. */
    @Suppress("DEPRECATION")
    private fun phoneNetworkInterfaces(context: Context): Set<String> = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        cm.allNetworks.mapNotNull { cm.getLinkProperties(it)?.interfaceName }.toSet()
    }.getOrDefault(emptySet())

    /** Wi-Fi-like, private IPv4, not Wi-Fi Direct, and not a network the phone uses itself. */
    internal fun pick(all: List<LocalIface>, phoneNetworks: Set<String>): List<LocalIface> = all.filter {
        WIFI_LIKE.matches(it.name) && !it.name.startsWith("p2p") && it.name !in phoneNetworks &&
            it.address.isSiteLocalAddress && it.prefix in 16..30
    }

    /** Every other host in the interface's subnet, at most a /24 around the phone's own address. */
    internal fun hostsToProbe(iface: LocalIface): List<String> {
        val prefix = iface.prefix.coerceAtLeast(24)
        val own = iface.address.address.fold(0L) { acc, b -> (acc shl 8) or (b.toLong() and 0xFF) }
        val mask = (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val network = own and mask
        val broadcast = network or (mask.inv() and 0xFFFFFFFFL)
        return ((network + 1) until broadcast).filter { it != own }.map { ip ->
            "${(ip shr 24) and 0xFF}.${(ip shr 16) and 0xFF}.${(ip shr 8) and 0xFF}.${ip and 0xFF}"
        }
    }

    /** The first host on [iface] that accepts a connection on CarbitLink's hello port, or null. */
    fun findCar(iface: LocalIface, stop: AtomicBoolean): String? {
        val hosts = hostsToProbe(iface)
        val pool = Executors.newFixedThreadPool(PROBE_THREADS)
        val done = ExecutorCompletionService<String?>(pool)
        try {
            hosts.forEach { host ->
                done.submit(Callable { if (stop.get()) null else host.takeIf { answers(it, iface.address) } })
            }
            repeat(hosts.size) {
                if (stop.get()) return null
                done.poll(PROBE_TIMEOUT_MS * 4L, TimeUnit.MILLISECONDS)?.get()?.let { return it }
            }
            return null
        } finally {
            pool.shutdownNow()
        }
    }

    private fun answers(host: String, local: Inet4Address): Boolean = runCatching {
        Socket().use { s ->
            s.bind(InetSocketAddress(local, 0))
            s.connect(InetSocketAddress(host, CarHello.PORT), PROBE_TIMEOUT_MS)
            true
        }
    }.getOrDefault(false)
}

/**
 * Looks for the car on the phone's hotspot every few seconds until it is found or [stop] is called.
 * [onFound] runs on the main thread with the car's address and the phone's address on that hotspot.
 */
class HotspotSearch(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val onFound: (host: String, local: Inet4Address) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private val stopped = AtomicBoolean(true)
    private var thread: Thread? = null

    val running: Boolean get() = !stopped.get()

    fun start() {
        if (!stopped.compareAndSet(true, false)) return
        thread = Thread({ loop() }, "HotspotSearch").apply { isDaemon = true; start() }
    }

    fun stop() {
        stopped.set(true)
        thread?.interrupt()
        thread = null
    }

    private fun loop() {
        var lastSeen: List<String>? = null
        while (!stopped.get()) {
            val ifaces = HotspotNetwork.current(context)
            val names = ifaces.map { "${it.name} ${it.address.hostAddress}/${it.prefix}" }
            if (names != lastSeen) {
                logger.log(if (names.isEmpty()) "hotspot: off" else "hotspot: searching on $names")
                lastSeen = names
            }
            for (iface in ifaces) {
                val host = HotspotNetwork.findCar(iface, stopped) ?: continue
                if (stopped.compareAndSet(false, true)) {
                    logger.log("hotspot: car answers at $host on ${iface.name}")
                    main.post { onFound(host, iface.address) }
                }
                return
            }
            try {
                Thread.sleep(RETRY_MS)
            } catch (_: InterruptedException) {
                return
            }
        }
    }

    private companion object {
        const val RETRY_MS = 4_000L
    }
}
