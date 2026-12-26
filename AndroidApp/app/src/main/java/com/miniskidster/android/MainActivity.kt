package com.miniskidster.android

import android.Manifest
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
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.miniskidster.android.ui.theme.MiniSkidsterTheme
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

private val BLE_SERVICE = UUID.fromString("7b2e0001-6d3a-4f8c-9b21-5a7d3c8e1000")
private val BLE_INFO = UUID.fromString("7b2e0002-6d3a-4f8c-9b21-5a7d3c8e1000")
private val BLE_SSID = UUID.fromString("7b2e0003-6d3a-4f8c-9b21-5a7d3c8e1000")
private val BLE_PASSWORD = UUID.fromString("7b2e0004-6d3a-4f8c-9b21-5a7d3c8e1000")
private val BLE_RX = UUID.fromString("7b2e0005-6d3a-4f8c-9b21-5a7d3c8e1000")
private val BLE_TX = UUID.fromString("7b2e0006-6d3a-4f8c-9b21-5a7d3c8e1000")
private val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

class MainActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private var bluetoothGatt: BluetoothGatt? = null
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var txCharacteristic: BluetoothGattCharacteristic? = null
    private var scanCallback: ScanCallback? = null
    private var scanRunning = false
    private var gattReady = false
    private val bleWriteQueue = ArrayDeque<ByteArray>()
    private var bleWriteBusy = false
    private val bleIncoming = StringBuilder()
    private var permissionAction: (() -> Unit)? = null

    private var devices by mutableStateOf(listOf<BluetoothDevice>())
    private var selectedDevice by mutableStateOf<BluetoothDevice?>(null)
    private var bleStatus by mutableStateOf("Not connected")
    private var wifiStatus by mutableStateOf("Not connected")
    private var wifiNetworks by mutableStateOf(listOf<Pair<String, Int>>())
    private var selectedSsid by mutableStateOf("")
    private var wifiPassword by mutableStateOf("")
    private var espIp by mutableStateOf("")
    private var vehicleStatus by mutableStateOf("Disconnected")
    private var communicationStatus by mutableStateOf("Inactive")
    private var infoText by mutableStateOf("Ready")
    private var appLog by mutableStateOf("")
    private var httpBusy by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        val action = permissionAction
        permissionAction = null
        if (granted) action?.invoke() else setInfo("Bluetooth permission denied. Enable Nearby devices permission in Android settings.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MiniSkidsterTheme {
                MiniSkidsterScreen(
                    devices = devices.map { deviceLabel(it) },
                    selectedDeviceIndex = devices.indexOf(selectedDevice),
                    bleStatus = bleStatus,
                    wifiStatus = wifiStatus,
                    wifiNetworks = wifiNetworks,
                    selectedSsid = selectedSsid,
                    password = wifiPassword,
                    espIp = espIp,
                    vehicleStatus = vehicleStatus,
                    communicationStatus = communicationStatus,
                    infoText = infoText,
                    logText = appLog,
                    httpBusy = httpBusy,
                    onScanBle = { withBluetoothPermissions { startBleScan() } },
                    onSelectDevice = { index -> selectedDevice = devices.getOrNull(index) },
                    onConnectBle = { withBluetoothPermissions { connectBle() } },
                    onScanWifi = { sendBleCommand("<SCAN_WIFI>") },
                    onSelectSsid = { selectedSsid = it },
                    onPasswordChange = { wifiPassword = it },
                    onConnectWifi = { connectWifi() },
                    onIpChange = { espIp = it },
                    onPing = { sendHttpCommand("PING") },
                    onStatus = { readHttpStatus() },
                    onDrive = { left, right -> startHeldCommand("DRIVE:$left,$right") },
                    onArm = { direction -> startHeldCommand("ARM_MOVE:$direction") },
                    onBucket = { direction -> startHeldCommand("BUCKET_MOVE:$direction") },
                    onReleaseDrive = { stopHeldCommand("STOP") },
                    onReleaseArm = { stopHeldCommand("ARM_STOP") },
                    onReleaseBucket = { stopHeldCommand("BUCKET_STOP") },
                    onUploadLog = { uploadDebugLog() },
                    onClearLog = { appLog = "" }
                )
            }
        }
    }

    private fun requiredBluetoothPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    private fun withBluetoothPermissions(action: () -> Unit) {
        val missing = requiredBluetoothPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) action() else {
            permissionAction = action
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun bluetoothAdapter(): BluetoothAdapter? {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        return manager.adapter
    }

    @Suppress("MissingPermission")
    private fun startBleScan() {
        val adapter = bluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            setInfo("Bluetooth is unavailable or switched off. Turn on Bluetooth and scan again.")
            return
        }
        if (scanRunning) adapter.bluetoothLeScanner?.stopScan(scanCallback)
        devices = emptyList()
        selectedDevice = null
        bleStatus = "Scanning for BLE devices..."
        setInfo("BLE scan started. All nearby BLE advertisements will be listed.")
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val name = try {
                    device.name ?: result.scanRecord?.deviceName
                } catch (_: SecurityException) {
                    result.scanRecord?.deviceName
                }
                if (devices.none { it.address == device.address }) {
                    devices = devices + device
                    if (name == "MiniSkidster" || selectedDevice == null) {
                        selectedDevice = device
                    }
                    val targetNote = if (name == "MiniSkidster") " MiniSkidster identified." else ""
                    bleStatus = "Scanning... ${devices.size} device(s) found"
                    setInfo("Discovered ${name ?: "unnamed BLE device"} (${device.address}).$targetNote")
                }
            }
            override fun onScanFailed(errorCode: Int) {
                scanRunning = false
                bleStatus = "Scan failed ($errorCode)"
                setInfo("BLE scan failed. Check Bluetooth is enabled and Nearby devices permission is allowed.")
            }
        }
        scanCallback = callback
        scanRunning = true
        adapter.bluetoothLeScanner?.startScan(callback)
        mainHandler.postDelayed({
            if (scanRunning) {
                adapter.bluetoothLeScanner?.stopScan(callback)
                scanRunning = false
                bleStatus = if (devices.isEmpty()) "No BLE devices found" else "Scan complete: ${devices.size} device(s)"
                setInfo(if (devices.isEmpty()) "No BLE devices were discovered. Check Bluetooth and scan again." else "BLE scan finished. Select a device; MiniSkidster is marked with a star.")
            }
        }, 12000)
    }

    @Suppress("MissingPermission")
    private fun connectBle() {
        val device = selectedDevice
        if (device == null) {
            setInfo("Select a device from the discovered BLE list first.")
            return
        }
        bluetoothGatt?.close()
        gattReady = false
        bleStatus = "Connecting..."
        setInfo("Connecting to ${deviceLabel(device).replace("\n", " ")}...")
        bluetoothGatt = device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @Suppress("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                runOnUiThread { bleStatus = "Connection error ($status)"; setInfo("BLE connection failed.") }
                gatt.close()
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                runOnUiThread { bleStatus = "Connected; discovering services..." }
                // Continue service discovery even if the MTU request is rejected.
                if (!gatt.requestMtu(100)) gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                gattReady = false
                runOnUiThread { bleStatus = "Disconnected"; wifiStatus = "Not connected"; setInfo("BLE disconnected.") }
                gatt.close()
            }
        }

        @Suppress("MissingPermission")
        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            // The dev.19 protocol works with the default MTU too.
            gatt.discoverServices()
        }

        @Suppress("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val service = gatt.getService(BLE_SERVICE)
            if (status != BluetoothGatt.GATT_SUCCESS || service == null) {
                runOnUiThread { bleStatus = "MiniSkidster service not found"; setInfo("The discovered device does not expose the expected dev.19 BLE service.") }
                return
            }
            rxCharacteristic = service.getCharacteristic(BLE_RX)
            txCharacteristic = service.getCharacteristic(BLE_TX)
            if (rxCharacteristic == null || txCharacteristic == null) {
                runOnUiThread { bleStatus = "BLE characteristics incomplete"; setInfo("One or more required dev.19 BLE characteristics are missing.") }
                return
            }
            gatt.setCharacteristicNotification(txCharacteristic, true)
            val descriptor = txCharacteristic?.getDescriptor(CCCD)
            if (descriptor != null) {
                if (Build.VERSION.SDK_INT >= 33) {
                    gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(descriptor)
                }
            } else {
                gattReady = true
                runOnUiThread { bleStatus = "Connected"; setInfo("BLE ready. You can scan Wi-Fi networks.") }
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid == CCCD) {
                gattReady = status == BluetoothGatt.GATT_SUCCESS
                runOnUiThread {
                    bleStatus = if (gattReady) "Connected" else "Connected; notifications unavailable"
                    setInfo(if (gattReady) "BLE ready. You can scan Wi-Fi networks." else "Could not enable BLE response notifications.")
                }
            }
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BLE_INFO) {
                val value = characteristic.value?.toString(Charsets.UTF_8).orEmpty()
                runOnUiThread { setInfo(value) }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val bytes = if (Build.VERSION.SDK_INT >= 33) characteristic.value else characteristic.value
            if (characteristic.uuid == BLE_TX && bytes != null) {
                synchronized(bleIncoming) {
                    bleIncoming.append(String(bytes, Charsets.UTF_8))
                    parseBleFrames()
                }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (characteristic.uuid == BLE_TX) {
                synchronized(bleIncoming) {
                    bleIncoming.append(String(value, Charsets.UTF_8))
                    parseBleFrames()
                }
            }
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            synchronized(bleWriteQueue) { bleWriteBusy = false }
            if (status != BluetoothGatt.GATT_SUCCESS) setInfo("BLE write failed ($status).")
            writeNextBleChunk()
        }
    }

    private fun parseBleFrames() {
        while (true) {
            val start = bleIncoming.indexOf("@B")
            if (start < 0) {
                if (bleIncoming.length > 200) bleIncoming.clear()
                return
            }
            if (start > 0) bleIncoming.delete(0, start)
            val end = bleIncoming.indexOf("@E", 2)
            if (end < 0) return
            val payload = bleIncoming.substring(2, end)
            bleIncoming.delete(0, end + 2)
            mainHandler.post { handleBlePayload(payload) }
        }
    }

    private fun handleBlePayload(payload: String) {
        val message = payload.removePrefix("<").removeSuffix(">")
        when {
            message == "WIFI_LIST_START" -> wifiNetworks = emptyList()
            message == "WIFI_LIST_END" -> {
                wifiStatus = "Scan complete: ${wifiNetworks.size} network(s)"
                setInfo("Wi-Fi scan complete.")
            }
            message.startsWith("WIFI:") -> {
                val data = message.removePrefix("WIFI:")
                val comma = data.lastIndexOf(',')
                if (comma > 0) {
                    val ssid = data.substring(0, comma)
                    val rssi = data.substring(comma + 1).toIntOrNull() ?: 0
                    wifiNetworks = wifiNetworks.filterNot { it.first == ssid } + (ssid to rssi)
                }
            }
            message.startsWith("WIFI_CONNECTED:") -> {
                espIp = message.substringAfter(':')
                wifiStatus = "Connected"
                vehicleStatus = "Ready"
                setInfo("Wi-Fi connected. ESP32 IP: $espIp")
            }
            message == "WIFI_CONNECTING" -> wifiStatus = "Connecting..."
            message == "WIFI_RETRYING" -> wifiStatus = "Retrying..."
            message == "WIFI_FAILED" -> wifiStatus = "Connection failed"
            message == "WIFI_DISCONNECTED" -> { wifiStatus = "Disconnected"; espIp = "" }
            else -> setInfo(message)
        }
        addLog("BLE RX: $payload")
    }

    @Suppress("MissingPermission")
    private fun sendBleCommand(frame: String) {
        if (!gattReady || bluetoothGatt == null || rxCharacteristic == null) {
            setInfo("Connect to MiniSkidster over BLE first.")
            return
        }
        val bytes = frame.toByteArray(Charsets.UTF_8)
        synchronized(bleWriteQueue) {
            bytes.asList().chunked(20).forEach { chunk -> bleWriteQueue.add(chunk.toByteArray()) }
        }
        writeNextBleChunk()
    }

    @Suppress("MissingPermission")
    private fun writeNextBleChunk() {
        synchronized(bleWriteQueue) {
            if (bleWriteBusy || bleWriteQueue.isEmpty()) return
            val chunk = bleWriteQueue.removeFirst()
            val gatt = bluetoothGatt ?: return
            val characteristic = rxCharacteristic ?: return
            bleWriteBusy = true
            val accepted = if (Build.VERSION.SDK_INT >= 33) {
                gatt.writeCharacteristic(characteristic, chunk, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = chunk
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
            if (!accepted) {
                bleWriteBusy = false
                setInfo("BLE command write could not be queued.")
            }
        }
    }

    @Suppress("MissingPermission")
    private fun connectWifi() {
        if (!gattReady) {
            setInfo("Connect to MiniSkidster over BLE first.")
            return
        }
        if (selectedSsid.isBlank()) {
            setInfo("Scan Wi-Fi networks and select your network first.")
            return
        }
        if (selectedSsid.contains(',')) {
            setInfo("The current firmware provisioning frame uses a comma separator, so an SSID containing a comma is not supported.")
            return
        }
        // dev.19 handles SSID/password in the framed WIFI_CONNECT provisioning command.
        sendBleCommand("<WIFI_CONNECT:$selectedSsid,$wifiPassword>")
        wifiStatus = "Credentials sent"
        setInfo("Wi-Fi connection request sent to ESP32.")
    }

    private fun sendHttpCommand(payload: String) {
        val ip = espIp.trim()
        if (ip.isBlank()) { setInfo("Connect the ESP32 to Wi-Fi first to receive its IP address."); return }
        httpBusy = true
        networkExecutor.execute {
            val result = httpRequest("POST", "http://$ip/command", "<$payload>")
            runOnUiThread {
                httpBusy = false
                communicationStatus = if (result.startsWith("ERROR")) "Error" else "Active"
                setInfo(result)
                addLog("HTTP $payload -> $result")
            }
        }
    }

    private fun readHttpStatus() {
        val ip = espIp.trim()
        if (ip.isBlank()) { setInfo("ESP32 IP address is not available."); return }
        httpBusy = true
        networkExecutor.execute {
            val result = httpRequest("GET", "http://$ip/status", null)
            runOnUiThread {
                httpBusy = false
                communicationStatus = if (result.startsWith("ERROR")) "Error" else "Active"
                if (!result.startsWith("ERROR")) vehicleStatus = "Connected"
                setInfo(result)
                addLog("HTTP STATUS -> $result")
            }
        }
    }

    private fun httpRequest(method: String, address: String, body: String?): String {
        return try {
            val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 2500
                readTimeout = 2500
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                }
            }
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: "HTTP $code"
            connection.disconnect()
            if (code in 200..299) text else "ERROR|HTTP_$code|$text"
        } catch (e: Exception) {
            "ERROR|${e.javaClass.simpleName}|${e.message ?: "Network request failed"}"
        }
    }

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var activeRepeatCommand: String? = null
    private val repeatRunnable = object : Runnable {
        override fun run() {
            val command = activeRepeatCommand ?: return
            enqueueHttpCommand(command)
            repeatHandler.postDelayed(this, 200)
        }
    }

    private fun startHeldCommand(command: String) {
        activeRepeatCommand = command
        repeatHandler.removeCallbacks(repeatRunnable)
        enqueueHttpCommand(command)
        repeatHandler.postDelayed(repeatRunnable, 200)
    }

    private fun stopHeldCommand(stopCommand: String) {
        activeRepeatCommand = null
        repeatHandler.removeCallbacks(repeatRunnable)
        enqueueHttpCommand(stopCommand)
    }

    private val pendingControlCommand = java.util.concurrent.atomic.AtomicReference<String?>(null)
    private val controlWorkerRunning = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun enqueueHttpCommand(payload: String) {
        if (espIp.trim().isBlank()) return
        // Coalesce held-control updates so delayed requests cannot build up ahead of STOP.
        pendingControlCommand.set(payload)
        if (!controlWorkerRunning.compareAndSet(false, true)) return
        networkExecutor.execute {
            try {
                while (true) {
                    val command = pendingControlCommand.getAndSet(null) ?: break
                    val ip = espIp.trim()
                    if (ip.isBlank()) continue
                    val result = httpRequest("POST", "http://$ip/command", "<$command>")
                    runOnUiThread {
                        communicationStatus = if (result.startsWith("ERROR")) "Error" else "Active"
                        if (result.startsWith("ERROR")) setInfo(result)
                        addLog("HTTP $command -> $result")
                    }
                }
            } finally {
                controlWorkerRunning.set(false)
                if (pendingControlCommand.get() != null) enqueueHttpCommand(pendingControlCommand.get()!!)
            }
        }
    }

    private fun uploadDebugLog() {
        val ip = espIp.trim()
        val snapshot = appLog
        if (ip.isBlank() || snapshot.isBlank()) {
            setInfo("An ESP32 IP address and a non-empty diagnostic log are required.")
            return
        }
        networkExecutor.execute {
            val result = httpRequest("POST", "http://$ip/debug-log", snapshot.take(16000))
            runOnUiThread { setInfo(result); addLog("DEBUG LOG UPLOAD -> $result") }
        }
    }

    @Suppress("MissingPermission")
    private fun deviceLabel(device: BluetoothDevice): String {
        val name = try {
            device.name ?: "Unnamed BLE device"
        } catch (_: SecurityException) {
            "BLE device"
        }
        val target = if (name == "MiniSkidster") "★ " else ""
        return "$target$name\n${device.address}"
    }

    private fun setInfo(message: String) {
        runOnUiThread { infoText = message }
    }

    private fun addLog(message: String) {
        appLog = (appLog + message + "\n").takeLast(16000)
    }

    override fun onPause() {
        super.onPause()
        val active = activeRepeatCommand
        if (active != null) {
            val stop = when {
                active.startsWith("ARM_MOVE:") -> "ARM_STOP"
                active.startsWith("BUCKET_MOVE:") -> "BUCKET_STOP"
                else -> "STOP"
            }
            stopHeldCommand(stop)
        }
    }

    @Suppress("MissingPermission")
    override fun onDestroy() {
        repeatHandler.removeCallbacksAndMessages(null)
        mainHandler.removeCallbacksAndMessages(null)
        try { bluetoothAdapter()?.bluetoothLeScanner?.let { scanner -> scanCallback?.let { scanner.stopScan(it) } } } catch (_: Exception) {}
        bluetoothGatt?.close()
        networkExecutor.shutdownNow()
        super.onDestroy()
    }
}

@Composable
private fun MiniSkidsterScreen(
    devices: List<String>,
    selectedDeviceIndex: Int,
    bleStatus: String,
    wifiStatus: String,
    wifiNetworks: List<Pair<String, Int>>,
    selectedSsid: String,
    password: String,
    espIp: String,
    vehicleStatus: String,
    communicationStatus: String,
    infoText: String,
    logText: String,
    httpBusy: Boolean,
    onScanBle: () -> Unit,
    onSelectDevice: (Int) -> Unit,
    onConnectBle: () -> Unit,
    onScanWifi: () -> Unit,
    onSelectSsid: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConnectWifi: () -> Unit,
    onIpChange: (String) -> Unit,
    onPing: () -> Unit,
    onStatus: () -> Unit,
    onDrive: (Int, Int) -> Unit,
    onArm: (String) -> Unit,
    onBucket: (String) -> Unit,
    onReleaseDrive: () -> Unit,
    onReleaseArm: () -> Unit,
    onReleaseBucket: () -> Unit,
    onUploadLog: () -> Unit,
    onClearLog: () -> Unit
) {
    var wifiMenu by remember { mutableStateOf(false) }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(10.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("MINI-SKIDSTER", style = MaterialTheme.typography.headlineSmall)
                    Text("Android Alpha 01 • ESP32 DevKit dev.19", style = MaterialTheme.typography.bodySmall)
                }
                Text(infoText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.widthIn(max = 360.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Card(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("1. BLUETOOTH", style = MaterialTheme.typography.titleMedium)
                        Text("Status: $bleStatus", style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (devices.isEmpty()) "Nearby BLE devices (none found yet)"
                            else "Nearby BLE devices (${devices.size})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 150.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            devices.forEachIndexed { index, label ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectDevice(index) },
                                    color = if (index == selectedDeviceIndex)
                                        MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        label,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (index == selectedDeviceIndex)
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Button(onClick = onScanBle, modifier = Modifier.fillMaxWidth()) { Text("BLE SCAN") }
                        Button(
                            onClick = onConnectBle,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = devices.isNotEmpty() && selectedDeviceIndex >= 0
                        ) { Text("BLE CONNECT") }
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("GENERAL INFORMATION", style = MaterialTheme.typography.titleMedium)
                        Text("Wi-Fi: $wifiStatus")
                        OutlinedTextField(value = espIp, onValueChange = onIpChange, label = { Text("ESP32 IP address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Vehicle: $vehicleStatus")
                        Text("Communication: $communicationStatus")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onPing, enabled = !httpBusy) { Text("PING") }
                            OutlinedButton(onClick = onStatus, enabled = !httpBusy) { Text("STATUS") }
                        }
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("2. WI-FI PROVISIONING", style = MaterialTheme.typography.titleMedium)
                        Text("Status: $wifiStatus", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { wifiMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = wifiNetworks.isNotEmpty()) {
                            Text(if (selectedSsid.isBlank()) "Select Wi-Fi network" else selectedSsid)
                        }
                        DropdownMenu(expanded = wifiMenu, onDismissRequest = { wifiMenu = false }) {
                            wifiNetworks.forEach { (ssid, rssi) ->
                                DropdownMenuItem(text = { Text("$ssid ($rssi dBm)") }, onClick = { onSelectSsid(ssid); wifiMenu = false })
                            }
                        }
                        OutlinedTextField(value = password, onValueChange = onPasswordChange, label = { Text("Wi-Fi password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = onScanWifi, modifier = Modifier.fillMaxWidth(), enabled = bleStatus == "Connected") { Text("WI-FI SCAN") }
                        Button(onClick = onConnectWifi, modifier = Modifier.fillMaxWidth(), enabled = selectedSsid.isNotBlank()) { Text("WI-FI CONNECT") }
                    }
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("3. VEHICLE CONTROLS — PRESS AND HOLD", style = MaterialTheme.typography.titleMedium)
                    Text("Drive controls send the existing dev.19 command values. Release sends STOP.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        HoldControl("FORWARD", { onDrive(70, 70) }, onReleaseDrive, Modifier.weight(1f))
                        HoldControl("REVERSE", { onDrive(-80, -80) }, onReleaseDrive, Modifier.weight(1f))
                        HoldControl("LEFT", { onDrive(80, 0) }, onReleaseDrive, Modifier.weight(1f))
                        HoldControl("RIGHT", { onDrive(0, 80) }, onReleaseDrive, Modifier.weight(1f))
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("ARM", modifier = Modifier.align(Alignment.CenterVertically))
                        HoldControl("UP", { onArm("UP") }, onReleaseArm, Modifier.weight(1f))
                        HoldControl("DOWN", { onArm("DOWN") }, onReleaseArm, Modifier.weight(1f))
                        Spacer(Modifier.width(20.dp))
                        Text("BUCKET", modifier = Modifier.align(Alignment.CenterVertically))
                        HoldControl("UP", { onBucket("UP") }, onReleaseBucket, Modifier.weight(1f))
                        HoldControl("DOWN", { onBucket("DOWN") }, onReleaseBucket, Modifier.weight(1f))
                    }
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("4. DIAGNOSTICS", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onUploadLog) { Text("UPLOAD LOG") }
                            OutlinedButton(onClick = onClearLog) { Text("CLEAR") }
                        }
                    }
                    Text(logText.ifBlank { "No diagnostic messages yet." }, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun HoldControl(label: String, onHold: () -> Unit, onRelease: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(48.dp).pointerInput(label) {
            detectTapGestures(onPress = {
                onHold()
                tryAwaitRelease()
                onRelease()
            })
        },
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
        }
    }
}
