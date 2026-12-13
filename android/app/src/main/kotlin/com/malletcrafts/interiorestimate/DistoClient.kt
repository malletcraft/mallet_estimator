package com.malletcrafts.interiorestimate

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import com.malletcrafts.interiorestimate.pano.Disto
import com.malletcrafts.interiorestimate.pano.LaserNote
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.util.ArrayDeque
import java.util.UUID

/**
 * The Leica DISTO D2 over Bluetooth LE.
 *
 * The interaction is ImageMeter's, because it is the one that works with a
 * laser in one hand: SELECT a measure, then press the button on the meter,
 * and the number lands on the selection. No dialog, nothing to confirm.
 *
 * Built from the published clients listed in [Disto]. The ways this fails
 * silently if done wrong:
 *  - the distance characteristic INDICATES (CaveSurvey, d2relay's GATT
 *    dump), so the CCCD takes ENABLE_INDICATION_VALUE; subscribe with the
 *    notify value and no reading ever arrives.
 *  - no bonding: every published client connects to the D2 without pairing.
 *  - GATT operations go one at a time — Android drops a descriptor write
 *    issued while another operation is outstanding.
 *  - the unit only indicates when it CHANGES, so it is also read once at
 *    subscribe time.
 *
 * [onEvent] reports every raw step (scan hits, bytes received, commands
 * sent) for the Laser test screen, which exists to settle on the real D2 what
 * the published sources disagree about.
 */
@SuppressLint("MissingPermission")
class DistoClient(private val context: Context) {

    enum class State { OFF, SCANNING, CONNECTING, READY }

    var state: State = State.OFF
        private set

    /** Set by the screen that wants readings. A state's note and a refusal travel as a [Msg],
     *  rendered where they are shown with the language on THEN (port 61c slice M6): survey prep
     *  says them live; the Laser test, Annotate and Face Prep screens render `Tx.EN` until M8. */
    var onState: (State, Msg?) -> Unit = { _, _ -> }
    var onReading: (Disto.Reading) -> Unit = {}
    var onRefused: (Msg) -> Unit = {}
    var onEvent: (String) -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private val pairing = Disto.Pairing()
    private var gatt: BluetoothGatt? = null
    private var scanning = false
    private var retries = 0
    private var scanToken = 0

    private val ops = ArrayDeque<(BluetoothGatt) -> Unit>()
    private var busy = false

    /** True from [stop] with beamOff until the link is let go ([LEAVE_MS] later): the screen that wanted readings
     *  has gone, so none is handed to it and a link that drops meanwhile is not tried again. */
    @Volatile private var leaving = false

    /** True from [stop] until the next [start]: a reconnect posted after a dropped link is not made for a screen that
     *  has closed meanwhile (the room-size laser review), so a closed screen cannot hold the meter's one link. */
    @Volatile private var stopped = false

    private fun uuid(s: String) = UUID.fromString(s)

    private fun adapter(): BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun moveTo(s: State, note: Msg? = null) {
        state = s
        main.post { onState(s, note) }
        // The LOG stays English (decision 4; the page's own demo log line): the note is rendered
        // Tx.EN here BY HAND, because a Msg in a string template compiles and prints the lambda
        // (the M3b salvage-log fault) — this line and the refused one below are the two sites.
        event("state ${s.name}${note?.let { " — " + it(Tx.EN) } ?: ""}") // text:value the laser log, a diagnostic other parties read
    }

    private fun event(line: String) = main.post { onEvent(line) }

    // ---- GATT queue: one operation in flight, next from its callback ----
    private fun enqueue(op: (BluetoothGatt) -> Unit) {
        ops.add(op)
        pump()
    }

    private fun pump() {
        if (busy) return
        val g = gatt ?: return
        val op = ops.poll() ?: return
        busy = true
        // Every GATT call can throw SecurityException if the person granted
        // SCAN but not CONNECT — they are separate permissions on Android
        // 12+, and these run on a binder callback thread where an escape
        // takes the whole app down. A dead laser is a nuisance; a crash in
        // the middle of measuring a room loses the visit.
        runCatching { op(g) }.onFailure {
            busy = false
            // the message goes NULLABLE: LaserNote renders a null as the word null, the 0.3.306
            // log bytes (decision 4; the M6 review) — orEmpty here would print an empty tail
            moveTo(State.OFF, LaserNote.bluetoothRefused(it.message))
        }
    }

    private fun done() {
        busy = false
        pump()
    }

    // ---- lifecycle ------------------------------------------------------

    fun start() {
        stopped = false
        val ad = adapter()
        if (ad == null || !ad.isEnabled) {
            moveTo(State.OFF, LaserNote.turnBluetoothOn)
            return
        }
        val scanner = ad.bluetoothLeScanner
        if (scanner == null) {
            moveTo(State.OFF, LaserNote.noBleScanner)
            return
        }
        // No ScanFilter: it is not established that every DISTO advertises
        // the service UUID, and a filter that misses looks exactly like a
        // flat battery. Each hit is checked below for the service OR the
        // "DISTO" name prefix, and what was seen is reported either way.
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        scanning = true
        val token = ++scanToken
        moveTo(State.SCANNING)
        runCatching { scanner.startScan(null, settings, scanCallback) }
            .onFailure { moveTo(State.OFF, LaserNote.scanRefused(it.message)) } // nullable on purpose: a null renders null, the 0.3.306 log bytes
        // Android throttles scanning; give up after 20 s rather than draining
        // the phone while the meter is asleep.
        main.postDelayed({
            if (scanning && token == scanToken) { stopScan(); moveTo(State.OFF, LaserNote.noDistoFound) }
        }, 20_000)
    }

    fun stop() {
        stopped = true
        stopScan()
        gatt?.let { runCatching { it.disconnect() }; runCatching { it.close() } }
        gatt = null
        ops.clear()
        busy = false
        moveTo(State.OFF)
    }

    /**
     * LEAVE, AND WITH [beamOff] PUT THE BEAM OUT FIRST (AIM on the survey screen was lit when it closed: AimFire.beamOn).
     * [stop] clears the queue and disconnects in the same breath, so a laser-off queued just before it never reaches
     * the meter and the beam stays on in an empty room. Here the laser-off is written FIRST -- through the queue, so it
     * goes out at once, or right behind the one operation already in flight; whatever else was waiting is dropped --
     * and the link is let go [LEAVE_MS] later by [stop] itself, posted on the main handler: nothing waits on this
     * thread. It is a write without response, so there is no answer to wait for; the pause is for the radio.
     * Meanwhile no reading is handed on and a dropped link is not retried ([leaving]).
     * Without [beamOff], or with no meter connected to tell, this IS [stop].
     */
    fun stop(beamOff: Boolean) {
        if (!beamOff || gatt == null || state != State.READY) { stop(); return }
        leaving = true
        ops.clear()
        write(Disto.CMD_LASER_OFF)
        main.postDelayed({ leaving = false; stop() }, LEAVE_MS)
    }

    private fun stopScan() {
        if (!scanning) return
        scanning = false
        runCatching { adapter()?.bluetoothLeScanner?.stopScan(scanCallback) }
    }

    /** Ask the meter to fire — the app-side equivalent of its own button. */
    fun measure() = write(Disto.CMD_MEASURE)

    fun laser(on: Boolean) = write(
        if (on) Disto.CMD_LASER_ON else Disto.CMD_LASER_OFF)

    private fun write(cmd: String) {
        val g = gatt ?: return
        val ch = g.getService(uuid(Disto.SERVICE))
            ?.getCharacteristic(uuid(Disto.CH_COMMAND))
        if (ch == null) { event("no command characteristic — cannot send '$cmd'"); return } // text:value the laser log (the GATT transcript)
        enqueue {
            @Suppress("DEPRECATION")
            ch.value = cmd.toByteArray(Charsets.US_ASCII)
            ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            @Suppress("DEPRECATION")
            val ok = it.writeCharacteristic(ch)
            event("sent '$cmd' (${if (ok) "accepted" else "refused by Android"})") // text:value the laser log (the GATT transcript)
            // Android still calls onCharacteristicWrite for a write-without-
            // response; only a refused write leaves the queue waiting.
            if (!ok) done()
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val dev = result.device ?: return
            val name = runCatching { result.scanRecord?.deviceName ?: dev.name }.getOrNull()
            val advertised = result.scanRecord?.serviceUuids
                ?.contains(ParcelUuid(uuid(Disto.SERVICE))) == true
            val byName = name?.startsWith(Disto.NAME_PREFIX) == true
            if (!advertised && !byName) return
            event("found '${name ?: "?"}' rssi ${result.rssi} — " + // text:value the laser log (the GATT transcript)
                if (advertised) "advertises the DISTO service" else "matched by name only") // text:value the laser log (the GATT transcript)
            stopScan()
            connect(dev)
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            moveTo(State.OFF, LaserNote.scanFailed(errorCode))
        }
    }

    private fun connect(device: BluetoothDevice) {
        // CONNECTING's note is the DEVICE NAME: data, never translated.
        val name = runCatching { device.name }.getOrNull() ?: "DISTO" // text:value the device's own name, the page's value list names it
        moveTo(State.CONNECTING, { _ -> name })
        gatt = runCatching {
            device.connectGatt(context, false, gattCallback,
                BluetoothDevice.TRANSPORT_LE)
        }.getOrElse {
            // BLUETOOTH_CONNECT can be refused even when BLUETOOTH_SCAN was
            // granted, and this is the first call that needs it.
            moveTo(State.OFF, LaserNote.connectPermissionRefused)
            null
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                retries = 0
                // A short pause before discovery: discovering the instant the
                // link comes up is a common cause of an empty service list.
                main.postDelayed({ runCatching { g.discoverServices() } }, 600)
                return
            }
            if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                runCatching { g.close() }
                gatt = null
                ops.clear(); busy = false
                // 133 is Android's notorious transient connect failure; the
                // remedy is close-and-retry. A DISTO also switches itself off
                // after a while, so a clean disconnect is normal, not an error.
                // (not while leaving: stop(beamOff) is letting the link go, and nobody is left to reconnect for)
                if (status != BluetoothGatt.GATT_SUCCESS && retries < 3 && !leaving) {
                    retries++
                    main.postDelayed({ if (!stopped) start() }, 800L * retries)
                    moveTo(State.SCANNING, LaserNote.reconnecting(status))
                } else {
                    moveTo(State.OFF, if (status == BluetoothGatt.GATT_SUCCESS)
                        LaserNote.meterDisconnected else LaserNote.disconnected(status))
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val svc = g.getService(uuid(Disto.SERVICE))
            if (svc == null) {
                moveTo(State.OFF, LaserNote.notADisto)
                return
            }
            event("characteristics: " + svc.characteristics.joinToString(", ") { // text:value the laser log (the GATT transcript)
                it.uuid.toString().substring(0, 8) + "/" + props(it.properties) // text:value the log's glyph join
            })
            val dist = svc.getCharacteristic(uuid(Disto.CH_DISTANCE))
            val unit = svc.getCharacteristic(uuid(Disto.CH_DISTANCE_UNIT))
            if (dist == null || unit == null) {
                moveTo(State.OFF, LaserNote.noDistanceCharacteristic)
                return
            }
            subscribe(dist)
            subscribe(unit)
            // The unit only indicates when it CHANGES, so read it once now
            // rather than holding a default that may be wrong.
            enqueue { @Suppress("DEPRECATION") it.readCharacteristic(unit) }
            moveTo(State.READY)
        }

        private fun subscribe(ch: BluetoothGattCharacteristic) {
            enqueue { g ->
                g.setCharacteristicNotification(ch, true)
                val cccd = ch.getDescriptor(uuid(Disto.CCCD))
                if (cccd == null) { done(); return@enqueue }
                // Indication unless the characteristic says it notifies.
                val value = if (ch.properties and
                    BluetoothGattCharacteristic.PROPERTY_INDICATE != 0)
                    BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                else BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                cccd.value = value
                @Suppress("DEPRECATION")
                g.writeDescriptor(cccd)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, s: Int) {
            event("subscribed ${d.characteristic.uuid.toString().substring(0, 8)} (status $s)") // text:value the laser log (the GATT transcript)
            done()
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, s: Int) = done()

        override fun onCharacteristicRead(
            g: BluetoothGatt, c: BluetoothGattCharacteristic, s: Int,
        ) {
            @Suppress("DEPRECATION")
            handle(c, c.value)
            done()
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            g: BluetoothGatt, c: BluetoothGattCharacteristic,
        ) = handle(c, c.value)

        override fun onCharacteristicChanged(
            g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray,
        ) = handle(c, value)
    }

    private companion object {
        /** From the laser-off written by [stop] with beamOff to the disconnect, ms: a few connection intervals, so the
         *  write has left the phone before the link is closed under it. */
        const val LEAVE_MS = 200L
    }

    private fun props(p: Int): String = buildString {
        if (p and BluetoothGattCharacteristic.PROPERTY_READ != 0) append('r')
        if (p and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) append('w')
        if (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) append('W')
        if (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) append('n')
        if (p and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) append('i')
    }

    private fun handle(c: BluetoothGattCharacteristic, value: ByteArray?) {
        if (leaving) return // stop(beamOff): the screen that wanted readings has gone
        val bytes = value ?: return
        val outcome = when (c.uuid) {
            uuid(Disto.CH_DISTANCE) -> {
                val m = Disto.readFloat32Le(bytes)
                event("distance [${Disto.hex(bytes)}] = %.4f m".format(java.util.Locale.ROOT, m)) // text:value the laser log (the GATT transcript)
                pairing.onDistance(m)
            }
            uuid(Disto.CH_DISTANCE_UNIT) -> {
                val u = Disto.readUint16Le(bytes)
                event("unit [${Disto.hex(bytes)}] = code $u") // text:value the laser log (the GATT transcript)
                pairing.onUnit(u)
            }
            else -> {
                event("${c.uuid.toString().substring(0, 8)} [${Disto.hex(bytes)}]") // text:value the laser log (the GATT transcript)
                null
            }
        } ?: return
        outcome.reading?.let { r -> main.post { onReading(r) } }
        // The second hand-rendered template site (see moveTo): the LOG keeps today's bytes at Tx.EN.
        outcome.refused?.let { r ->
            val why = LaserNote.refusal(r)
            event("refused: " + why(Tx.EN)) // text:value the laser log, a diagnostic other parties read
            main.post { onRefused(why) }
        }
    }
}
