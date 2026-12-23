package com.example.beanlog

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.*
import android.companion.AssociationRequest
import android.companion.AssociationInfo
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DOT_SERVICE = ScaleProtocols.TIMEMORE_SERVICE
private val DOT_NOTIFY = ScaleProtocols.TIMEMORE_NOTIFY
private val DOT_WRITE = ScaleProtocols.TIMEMORE_WRITE
private val DOT_CCCD = ScaleProtocols.CCCD
private val WEIGHT_SERVICE = ScaleProtocols.STANDARD_WEIGHT_SERVICE
private val WEIGHT_MEASUREMENT = ScaleProtocols.STANDARD_WEIGHT_MEASUREMENT

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun ScaleScreen(onBack: () -> Unit, visible: Boolean = true) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("beanlog_scale", Context.MODE_PRIVATE) }
    val adapter = remember { context.getSystemService(BluetoothManager::class.java)?.adapter }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var connected by remember { mutableStateOf(false) }
    var hasMeasurement by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var pendingBondDevice by remember { mutableStateOf<BluetoothDevice?>(null) }
    var reconnectRequested by remember { mutableStateOf(false) }
    var autoReconnectActive by remember { mutableStateOf(false) }
    var autoReconnectAttempts by remember { mutableIntStateOf(0) }
    var userRequestedDisconnect by remember { mutableStateOf(false) }
    var standardScale by remember { mutableStateOf(false) }
    val dotDecoder = remember { ScaleProtocols.TimemoreDecoder() }
    var scanning by remember { mutableStateOf(false) }
    var weight by remember { mutableDoubleStateOf(0.0) }
    var overloaded by remember { mutableStateOf(false) }
    var flowRate by remember { mutableDoubleStateOf(0.0) }
    var previousSample by remember { mutableStateOf<Pair<Long, Double>?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var autoTimerSuppressed by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Connect your Bluetooth scale.") }
    var name by remember { mutableStateOf(prefs.getString("last_name", "Bluetooth scale") ?: "Bluetooth scale") }
    var battery by remember { mutableIntStateOf(-1) }
    var found by remember { mutableStateOf<List<ScanResult>>(emptyList()) }
    var scanCallbackCount by remember { mutableIntStateOf(0) }
    var lastScanRssi by remember { mutableIntStateOf(0) }
    var scanDiagnostic by remember { mutableStateOf("Not scanned yet") }
    var gatt by remember { mutableStateOf<BluetoothGatt?>(null) }
    var writer by remember { mutableStateOf<BluetoothGattCharacteristic?>(null) }
    data class PendingScaleWrite(val bytes: ByteArray, val writeType: Int, val expectsCallback: Boolean)
    val pendingScaleWrites = remember { mutableStateListOf<PendingScaleWrite>() }
    var scaleWriteInFlight by remember { mutableStateOf(false) }
    var scaleWriteAwaitingCallback by remember { mutableStateOf(false) }
    var scaleWriteGeneration by remember { mutableIntStateOf(0) }
    val scaleCoroutineScope = rememberCoroutineScope()
    var dose by remember { mutableStateOf<Double?>(prefs.getFloat("captured_dose", Float.NaN).takeIf { it.isFinite() }?.toDouble()) }
    var yieldWeight by remember { mutableStateOf<Double?>(prefs.getFloat("captured_yield", Float.NaN).takeIf { it.isFinite() }?.toDouble()) }
    // Scale preferences are persisted independently from BeanLog brew records.
    var displayFlow by remember { mutableStateOf(prefs.getBoolean("display_flow", false)) }
    var displayTarget by remember { mutableStateOf(prefs.getBoolean("display_target", false)) }
    var displayGraph by remember { mutableStateOf(prefs.getBoolean("display_graph", false)) }
    var keepScreenAwake by remember { mutableStateOf(prefs.getBoolean("keep_screen_awake", false)) }
    var brewType by remember { mutableStateOf(prefs.getString("brew_type", "Standard") ?: "Standard") }
    var pourGraphStartTrigger by remember { mutableStateOf(prefs.getString("pour_graph_start_trigger", "start") ?: "start") }
    var targetWeight by remember { mutableFloatStateOf(prefs.getFloat("target_weight", 0f)) }
    var defaultDose by remember { mutableFloatStateOf(prefs.getFloat("default_dose", 18f)) }
    var autoTimer by remember { mutableStateOf(prefs.getBoolean("auto_timer", false)) }
    var flowAlerts by remember { mutableStateOf(prefs.getBoolean("flow_alerts", false)) }
    var flowAlertSound by remember { mutableStateOf(prefs.getBoolean("flow_alert_sound", false)) }
    var lastFlowAlertAt by remember { mutableLongStateOf(0L) }
    var flowMin by remember { mutableFloatStateOf(prefs.getFloat("flow_min", 1f)) }
    var flowMax by remember { mutableFloatStateOf(prefs.getFloat("flow_max", 3f)) }
    var preTargetSound by remember { mutableStateOf(prefs.getBoolean("pre_target_sound", false)) }
    var targetSound by remember { mutableStateOf(prefs.getBoolean("target_sound", true)) }
    var autoReconnect by remember { mutableStateOf(prefs.getBoolean("auto_reconnect", true)) }
    var scaleModel by remember { mutableStateOf(prefs.getString("scale_model", "Automatic") ?: "Automatic") }
    var weightUnit by remember { mutableStateOf(prefs.getString("weight_unit", "g") ?: "g") }
    var cupWeightInput by remember {
        val legacyWeight = prefs.getStringSet("cup_profiles", emptySet())?.firstOrNull()?.substringAfter("|")?.toFloatOrNull() ?: 0f
        mutableStateOf(prefs.getFloat("cup_weight", legacyWeight).toString())
    }
    var cupCompensationEnabled by remember { mutableStateOf(prefs.getBoolean("cup_compensation_enabled", false)) }
    var savedScales by remember { mutableStateOf(prefs.getStringSet("saved_scales", emptySet())?.toSet() ?: emptySet()) }
    data class FlowSample(val timeMs: Long, val rate: Float)
    val flowHistory = remember { mutableStateListOf<FlowSample>() }
    var chartStartedAtMs by remember { mutableLongStateOf(0L) }
    var graphRecording by remember { mutableStateOf(false) }
    var graphAwaitingWeight by remember { mutableStateOf(false) }
    var graphBaselineWeight by remember { mutableDoubleStateOf(0.0) }
    var targetAlerted by remember { mutableStateOf(false) }
    var preTargetAlerted by remember { mutableStateOf(false) }
    val cupWeightGrams = cupWeightInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val netWeight = ScaleBehaviour.netWeight(weight, cupWeightGrams, cupCompensationEnabled)
    val displayWeight = if (weightUnit == "oz") netWeight / 28.349523125 else netWeight
    val displayTargetWeight = if (weightUnit == "oz") targetWeight / 28.349523125f else targetWeight
    fun saveScalePreference(key: String, value: Any) {
        val edit = prefs.edit()
        when (value) {
            is Boolean -> edit.putBoolean(key, value)
            is Float -> edit.putFloat(key, value)
            is String -> edit.putString(key, value)
        }
        edit.apply()
    }

    fun permitted(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= 31 ->
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            Build.VERSION.SDK_INT >= 26 -> true
            else -> ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        status = if (it.values.all { ok -> ok }) "Permission granted. Tap Connect again." else "Bluetooth permission is required."
    }
    fun processScaleWriteQueue() {
        if (scaleWriteInFlight || pendingScaleWrites.isEmpty()) return
        val g = gatt ?: return
        val ch = writer ?: return
        val next = pendingScaleWrites.removeAt(0)
        val accepted = if (Build.VERSION.SDK_INT >= 33) {
            g.writeCharacteristic(ch, next.bytes, next.writeType) == BluetoothStatusCodes.SUCCESS
        } else {
            ch.value = next.bytes
            ch.writeType = next.writeType
            g.writeCharacteristic(ch)
        }
        if (!accepted) {
            status = "Android rejected a queued scale operation. Retrying the next operation."
            processScaleWriteQueue()
            return
        }
        scaleWriteInFlight = true
        scaleWriteAwaitingCallback = next.expectsCallback
        if (!next.expectsCallback) {
            val generation = ++scaleWriteGeneration
            scaleCoroutineScope.launch {
                delay(120)
                if (generation == scaleWriteGeneration && scaleWriteInFlight && !scaleWriteAwaitingCallback) {
                    scaleWriteInFlight = false
                    processScaleWriteQueue()
                }
            }
        }
    }
    fun enqueueScaleWrite(bytes: ByteArray): Boolean {
        val ch = writer ?: run { status = "Scale control channel is not ready."; return false }
        val supportsResponse = (ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0
        val supportsNoResponse = (ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
        if (!supportsResponse && !supportsNoResponse) {
            status = "This scale does not support Bluetooth writes."
            return false
        }
        val writeType = if (supportsResponse) BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        pendingScaleWrites.add(PendingScaleWrite(bytes, writeType, supportsResponse))
        processScaleWriteQueue()
        return true
    }
    fun makeFrame(cmd: Int, payload: ByteArray = byteArrayOf()): ByteArray =
        ScaleProtocols.encodeTimemoreCommand(cmd, payload)
    fun send(cmd: Int, payload: ByteArray = byteArrayOf()): Boolean {
        if (gatt == null) { status = "Scale is not connected."; return false }
        return enqueueScaleWrite(makeFrame(cmd, payload))
    }
    fun sendRead(cmd: Int): Boolean {
        if (gatt == null) { status = "Scale is not connected."; return false }
        return enqueueScaleWrite(ScaleProtocols.encodeTimemoreRead(cmd))
    }
    fun startGattConnection(device: BluetoothDevice) {
        connecting = true
        connected = false
        hasMeasurement = false
        writer = null
        pendingScaleWrites.clear()
        scaleWriteInFlight = false
        scaleWriteAwaitingCallback = false
        scaleWriteGeneration++
        previousSample = null
        flowRate = 0.0
        weight = 0.0
        overloaded = false
        battery = -1
        val savedName = device.name ?: name
        val scaleEntry = device.address + "|" + savedName
        savedScales = savedScales + scaleEntry
        prefs.edit().putString("last_address",device.address).putString("last_name",savedName)
            .putStringSet("saved_scales", savedScales).apply()
        name = device.name ?: "Bluetooth scale"
        status = "Connecting to $name…"
        gatt?.disconnect()
        gatt?.close()
        gatt = null

        dotDecoder.reset()
        standardScale = false
        gatt = try {
            device.connectGatt(context,false,object:BluetoothGattCallback() {
            private fun discoverScaleServices(g: BluetoothGatt) {
                val started = runCatching { g.discoverServices() }.getOrDefault(false)
                if (!started) {
                    status = "Android could not start scale service discovery."
                    connecting = false
                    g.disconnect()
                }
            }
            override fun onConnectionStateChange(g:BluetoothGatt, s:Int, state:Int) {
                mainHandler.post {
                    if (gatt !== g) { g.close(); return@post }
                    if (state == BluetoothProfile.STATE_CONNECTED && s == BluetoothGatt.GATT_SUCCESS) {
                        status = "Connected to device. Preparing Bluetooth link…"
                        val requested = runCatching { g.requestMtu(247) }.getOrDefault(false)
                        if (!requested) discoverScaleServices(g)
                    } else {
                        val shouldReconnect = connected && !userRequestedDisconnect && autoReconnect && adapter?.isEnabled == true
                        connected = false
                        hasMeasurement = false
                        connecting = false
                        writer = null
                        previousSample = null
                        flowRate = 0.0
                        status = if (s == 133 || s == 5 || s == 8)
                            "Bluetooth link failed (GATT $s). Wake the scale and retry pairing."
                        else "Disconnected (GATT $s). Tap Connect to retry."
                        dotDecoder.reset()
                        g.close()
                        if (shouldReconnect) {
                            autoReconnectActive = true
                            autoReconnectAttempts = 0
                            reconnectRequested = true
                        } else if (autoReconnectActive && !userRequestedDisconnect && adapter?.isEnabled == true) {
                            if (autoReconnectAttempts < 3) reconnectRequested = true
                            else {
                                autoReconnectActive = false
                                status = "Automatic reconnect failed after three attempts. Tap Connect to retry."
                            }
                        }
                    }
                }
            }
            override fun onMtuChanged(g:BluetoothGatt, mtu:Int, statusCode:Int) {
                mainHandler.post {
                    if (gatt === g) {
                        status = if (statusCode == BluetoothGatt.GATT_SUCCESS)
                            "Bluetooth link ready (MTU $mtu). Discovering scale services…"
                        else "Using default Bluetooth packet size. Discovering scale services…"
                        discoverScaleServices(g)
                    }
                }
            }
            private fun subscribe(g:BluetoothGatt, characteristic:BluetoothGattCharacteristic) {
                val enabled = g.setCharacteristicNotification(characteristic,true)
                val canNotify = (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
                val canIndicate = (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                if (!canNotify && !canIndicate) {
                    status = "Scale measurement characteristic does not support notifications."
                    connecting = false
                    g.disconnect()
                    return
                }
                if (!enabled) {
                    status = "Could not enable scale notifications. Disconnect and retry."
                    connecting = false
                    g.disconnect()
                    return
                }
                val descriptor = characteristic.getDescriptor(DOT_CCCD)
                if (descriptor == null) {
                    status = "Scale is missing its notification descriptor."
                    connecting = false
                    g.disconnect()
                    return
                } else {
                    val enableValue = if ((characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0 &&
                        (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0)
                        BluetoothGattDescriptor.ENABLE_INDICATION_VALUE else BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    if (Build.VERSION.SDK_INT >= 33) {
                        val result = g.writeDescriptor(descriptor,enableValue)
                        if (result != BluetoothStatusCodes.SUCCESS) {
                            status = "Could not subscribe to scale updates (code $result)."
                            connecting = false
                            g.disconnect()
                        }
                    } else {
                        descriptor.value = enableValue
                        if (!g.writeDescriptor(descriptor)) {
                            status = "Could not subscribe to scale updates."
                            connecting = false
                            g.disconnect()
                        }
                    }
                }
            }
            override fun onServicesDiscovered(g:BluetoothGatt,s:Int) {
                mainHandler.post {
                if (gatt !== g) return@post
                if (s != BluetoothGatt.GATT_SUCCESS) {
                    status = "Service discovery failed (GATT $s)."
                    connecting = false
                    g.disconnect()
                    return@post
                }
                val service = g.getService(DOT_SERVICE)
                val notify = service?.getCharacteristic(DOT_NOTIFY)
                val write = service?.getCharacteristic(DOT_WRITE)
                if (notify != null && write != null && scaleModel != "Standard BLE") {
                    val canWrite = (write.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                    if (!canWrite) {
                        status = "Timemore control characteristic is not writable."
                        connecting = false
                        g.disconnect()
                        return@post
                    }
                    standardScale = false
                    writer = write
                    subscribe(g,notify)
                    return@post
                }
                val standardService = g.getService(WEIGHT_SERVICE)
                val measurement = standardService?.getCharacteristic(WEIGHT_MEASUREMENT)
                if (measurement != null && scaleModel != "Timemore") {
                    standardScale = true
                    writer = null
                    status = "Found a standard Bluetooth weight scale. Enabling live readings…"
                    subscribe(g,measurement)
                    return@post
                }
                status = "Connected, but this scale uses an unsupported Bluetooth protocol."
                connecting = false
                g.disconnect()
                }
            }
            override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, statusCode: Int) {
                mainHandler.post {
                    if (gatt !== g || !scaleWriteAwaitingCallback) return@post
                    if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                        status = "Scale did not accept the command (GATT $statusCode)."
                    }
                    scaleWriteAwaitingCallback = false
                    scaleWriteInFlight = false
                    processScaleWriteQueue()
                }
            }
            override fun onDescriptorWrite(g:BluetoothGatt, descriptor:BluetoothGattDescriptor, statusCode:Int) {
                mainHandler.post {
                    if (gatt !== g) return@post
                    if (statusCode == BluetoothGatt.GATT_SUCCESS) {
                        connected = true
                        connecting = false
                        reconnectRequested = false
                        autoReconnectActive = false
                        autoReconnectAttempts = 0
                        status = if (standardScale) "Connected to standard Bluetooth scale. Waiting for first measurement…"
                            else "Connected to $name. Setting grams mode…"
                        if (!standardScale) {
                            if (!send(0x06, byteArrayOf(0))) {
                                status = "Connected, but BeanLog could not set the scale to grams."
                            } else {
                                sendRead(0x05)
                                sendRead(0x02)
                            }
                        }
                    } else {
                        connected = false
                        connecting = false
                        status = "Scale found, but enabling live updates failed (GATT $statusCode)."
                        g.disconnect()
                    }
                }
            }
            private fun handleNotification(characteristic:BluetoothGattCharacteristic, value:ByteArray) {
                if (characteristic.uuid == DOT_NOTIFY) {
                    dotDecoder.accept(value).forEach { event ->
                        when (event) {
                            is ScaleProtocols.TimemoreEvent.Weight -> {
                                weight = event.grams
                                overloaded = event.overloaded
                                hasMeasurement = true
                                flowRate = if (event.overloaded) 0.0 else event.flowGramsPerSecond.coerceIn(0.0,99.9)
                                val now = SystemClock.elapsedRealtime()
                                val currentNet = ScaleBehaviour.netWeight(event.grams, cupWeightGrams, cupCompensationEnabled)
                                if (brewType == "Pour-over" && pourGraphStartTrigger == "tare" && graphAwaitingWeight && currentNet >= graphBaselineWeight + 0.5) {
                                    flowHistory.clear()
                                    chartStartedAtMs = now
                                    graphRecording = true
                                    graphAwaitingWeight = false
                                }
                                if (graphRecording) {
                                    flowHistory.add(FlowSample(now, flowRate.toFloat()))
                                    if (flowHistory.size > 1800) flowHistory.removeAt(0)
                                }
                                seconds = event.seconds
                            }
                            is ScaleProtocols.TimemoreEvent.Battery -> battery = event.percent
                            is ScaleProtocols.TimemoreEvent.TimerState -> {
                                running = event.state == 1
                                if (event.state == 3) seconds = 0
                            }
                            is ScaleProtocols.TimemoreEvent.CommandResult -> {
                                if (!event.succeeded) {
                                    status = "Timemore rejected command 0x${event.command.toString(16).uppercase()}."
                                } else if (event.command == 0x06) {
                                    status = "Connected to $name. Scale is set to grams."
                                }
                            }
                        }
                    }
                } else if (characteristic.uuid == WEIGHT_MEASUREMENT) {
                    val measured = ScaleProtocols.decodeStandardWeight(value)
                    if (measured != null && measured.isFinite()) {
                        val now = SystemClock.elapsedRealtime()
                        val previous = previousSample
                        if (previous != null) {
                            val elapsed = now - previous.first
                            val change = measured - previous.second
                            flowRate = if (elapsed in 100..2500 && change >= 0.0)
                                (change / (elapsed / 1000.0)).coerceIn(0.0,99.9) else 0.0
                            val currentNet = ScaleBehaviour.netWeight(measured, cupWeightGrams, cupCompensationEnabled)
                            if (brewType == "Pour-over" && pourGraphStartTrigger == "tare" && graphAwaitingWeight && currentNet >= graphBaselineWeight + 0.5) {
                                flowHistory.clear()
                                chartStartedAtMs = now
                                graphRecording = true
                                graphAwaitingWeight = false
                            }
                            if (graphRecording) {
                                flowHistory.add(FlowSample(now, flowRate.toFloat()))
                                if (flowHistory.size > 1800) flowHistory.removeAt(0)
                            }
                        }
                        previousSample = now to measured
                        weight = measured
                        overloaded = false
                        hasMeasurement = true
                    }
                }
            }
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic) {
                val value = c.value?.copyOf() ?: return
                mainHandler.post { if (gatt === g) handleNotification(c,value) }
            }
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic,value:ByteArray) {
                val copy = value.copyOf()
                mainHandler.post { if (gatt === g) handleNotification(c,copy) }
            }
            },BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            status = "Bluetooth connection permission is missing. Allow Nearby devices and retry."
            null
        } catch (e: Exception) {
            status = "Android could not start the Bluetooth connection: ${e.message ?: "Bluetooth error"}."
            null
        }
        if (gatt == null) {
            connecting = false
            if (status.startsWith("Connecting to")) status = "Android could not create the Bluetooth connection. Try again."
            if (autoReconnectActive && autoReconnectAttempts < 3) reconnectRequested = true
        }
    }
    fun connect(device: BluetoothDevice, automatic: Boolean = false) {
        if (connecting || connected) return
        if (!automatic) {
            autoReconnectActive = false
            autoReconnectAttempts = 0
        }
        userRequestedDisconnect = false
        name = device.name ?: "Bluetooth scale"
        if (device.bondState == BluetoothDevice.BOND_BONDED) {
            startGattConnection(device)
        } else {
            pendingBondDevice = device
            connecting = true
            status = "Pairing with scale… Accept Android’s pairing prompt."
            val started = runCatching { device.createBond() }.getOrDefault(false)
            if (!started && device.bondState != BluetoothDevice.BOND_BONDING) {
                pendingBondDevice = null
                status = "Pairing is unavailable; trying a direct Bluetooth connection…"
                startGattConnection(device)
            }
        }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                    val adapterState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (adapterState == BluetoothAdapter.STATE_OFF) {
                        pendingBondDevice = null
                        userRequestedDisconnect = true
                        autoReconnectActive = false
                        autoReconnectAttempts = 0
                        reconnectRequested = false
                        runCatching { gatt?.disconnect(); gatt?.close() }
                        gatt = null; writer = null; connected = false; hasMeasurement = false; connecting = false
                        previousSample = null; flowRate = 0.0
                        status = "Bluetooth was turned off. Turn it back on and reconnect."
                    }
                    return
                }
                if (intent?.action != BluetoothDevice.ACTION_BOND_STATE_CHANGED) return
                val bonded = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    else @Suppress("DEPRECATION") intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                if (bonded == null || bonded.address != pendingBondDevice?.address) return
                when (intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)) {
                    BluetoothDevice.BOND_BONDED -> { pendingBondDevice = null; startGattConnection(bonded) }
                    BluetoothDevice.BOND_NONE -> {
                        pendingBondDevice = null
                        connecting = false
                        status = "Pairing was cancelled or rejected. Try again with the scale awake."
                        if (autoReconnectActive && autoReconnectAttempts < 3) reconnectRequested = true
                    }
                }
            }
        }
        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED).apply { addAction(BluetoothAdapter.ACTION_STATE_CHANGED) }
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") context.registerReceiver(receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    // Companion Device Manager is optional on emulators and some Android builds.
    // Never force-cast a missing system service while composing the Scale screen.
    val companionManager: CompanionDeviceManager? = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.getSystemService(CompanionDeviceManager::class.java) else null
    }
    var associationHandoffAddress by remember { mutableStateOf<String?>(null) }
    fun connectAssociatedDevice(info: AssociationInfo) {
        // Normalize Android's MacAddress string to BluetoothAdapter's canonical format.
        val address = info.deviceMacAddress?.toString()?.trim()?.uppercase(java.util.Locale.ROOT)
        val validAddress = address != null &&
            Regex("^[0-9A-F]{2}(:[0-9A-F]{2}){5}$").matches(address)
        if (!validAddress) {
            status = "Android returned an invalid Bluetooth address: ${address ?: "missing"}."
            return
        }
        val oldAddress = prefs.getString("last_address", null)
        val oldAssociationId = prefs.getInt("last_association_id", -1)
        if (Build.VERSION.SDK_INT >= 33) {
            if (oldAssociationId >= 0 && oldAssociationId != info.id) {
                runCatching { companionManager?.disassociate(oldAssociationId) }
            } else if (oldAssociationId < 0 && oldAddress != null && oldAddress != address) {
                runCatching { companionManager?.disassociate(oldAddress) }
            }
        } else if (oldAddress != null && oldAddress != address) {
            runCatching { companionManager?.disassociate(oldAddress) }
        }
        prefs.edit().putInt("last_association_id", info.id).apply()
        if (associationHandoffAddress == address) return
        associationHandoffAddress = address
        runCatching { adapter?.getRemoteDevice(address) }
            .onSuccess { device ->
                if (device != null) {
                    status = "Android selected the scale. Connecting…"
                    connect(device)
                } else {
                    status = "Android selected the scale, but BeanLog could not access it."
                }
            }
            .onFailure { error ->
                status = "Selected device address could not be opened: " + (error.message ?: "Bluetooth error")
            }
    }
    val devicePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT >= 33) {
                val association = result.data?.getParcelableExtra(
                    CompanionDeviceManager.EXTRA_ASSOCIATION,
                    AssociationInfo::class.java
                )
                if (association?.deviceMacAddress != null) {
                    connectAssociatedDevice(association)
                } else {
                    @Suppress("DEPRECATION")
                    val rawDevice = result.data?.getParcelableExtra<android.os.Parcelable>(CompanionDeviceManager.EXTRA_DEVICE)
                    val selectedDevice = when (rawDevice) {
                        is BluetoothDevice -> rawDevice
                        is ScanResult -> rawDevice.device
                        else -> null
                    }
                    if (selectedDevice != null) {
                        status = "Android selected ${selectedDevice.name ?: "Bluetooth device"}. Connecting…"
                        connect(selectedDevice)
                    } else {
                        status = "Android approved the device but returned no usable Bluetooth details. Waiting briefly for Android's device callback…"
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val rawDevice = result.data?.getParcelableExtra<android.os.Parcelable>(CompanionDeviceManager.EXTRA_DEVICE)
                val selectedDevice = when (rawDevice) {
                    is BluetoothDevice -> rawDevice
                    is ScanResult -> rawDevice.device
                    else -> null
                }
                if (selectedDevice != null) {
                    status = "Android selected ${selectedDevice.name ?: "Bluetooth device"}. Connecting…"
                    connect(selectedDevice)
                } else {
                    status = "Android's picker closed without returning a device. Please select the scale again."
                }
            }
        } else {
            status = "Bluetooth device selection cancelled. Tap Connect when you're ready."
        }
    }
    fun openAndroidDevicePicker() {
        val manager = companionManager ?: run {
            status = "Android's device picker is unavailable. Use Bluetooth scan instead."
            return
        }
        associationHandoffAddress = null
        status = "Opening Android Bluetooth device picker…"
        val request = AssociationRequest.Builder()
            .addDeviceFilter(BluetoothLeDeviceFilter.Builder().build())
            .setSingleDevice(false)
            .build()
        try {
            val callback = object : CompanionDeviceManager.Callback() {
                override fun onAssociationPending(chooserLauncher: android.content.IntentSender) {
                    mainHandler.post {
                        status = "Choose your scale in the Android device picker."
                        devicePicker.launch(IntentSenderRequest.Builder(chooserLauncher).build())
                    }
                }
                override fun onAssociationCreated(associationInfo: AssociationInfo) {
                    mainHandler.post { connectAssociatedDevice(associationInfo) }
                }
                override fun onDeviceFound(chooserLauncher: android.content.IntentSender) {
                    mainHandler.post {
                        status = "Choose your scale in the Android device picker."
                        devicePicker.launch(IntentSenderRequest.Builder(chooserLauncher).build())
                    }
                }
                override fun onFailure(error: CharSequence?) {
                    mainHandler.post {
                        status = "Android could not complete Bluetooth device selection. " + (error?.toString() ?: "Try again.")
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 33) {
                manager.associate(request, java.util.concurrent.Executor { command -> mainHandler.post(command) }, callback)
            } else {
                manager.associate(request, callback, mainHandler)
            }
        } catch (e: SecurityException) {
            status = "Android Bluetooth permission is missing. Allow Nearby devices and try again."
        } catch (e: Exception) {
            status = "Could not open Android Bluetooth device selection. " + (e.message ?: "Try again.")
        }
    }
    val scanCb = remember {
        object:ScanCallback() {
            override fun onScanResult(type:Int,result:ScanResult) {
                mainHandler.post {
                    val d=result.device
                    scanCallbackCount++
                    lastScanRssi = result.rssi
                    found=(found.filterNot { it.device.address==d.address }+result).takeLast(40)
                    status = "Found ${found.size} Bluetooth LE device(s)."
                }
            }
            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                mainHandler.post {
                    results.forEach { result ->
                        scanCallbackCount++
                        lastScanRssi = result.rssi
                        val d = result.device
                        found = (found.filterNot { it.device.address == d.address } + result).takeLast(40)
                    }
                    if (found.isNotEmpty()) status = "Found ${found.size} Bluetooth LE device(s)."
                }
            }
            override fun onScanFailed(code:Int) {
                mainHandler.post {
                scanning=false
                status=when(code) {
                    ScanCallback.SCAN_FAILED_ALREADY_STARTED -> "A Bluetooth scan is already running. Wait a moment and try again."
                    ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "Android could not start the Bluetooth scan. Toggle Bluetooth off and on, then retry."
                    ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> "Android reported a Bluetooth scanning error. Toggle Bluetooth off and on, then retry."
                    ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> "This phone does not support Bluetooth LE scanning."
                    ScanCallback.SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES -> "Bluetooth is busy. Close other scanning apps and try again."
                    ScanCallback.SCAN_FAILED_SCANNING_TOO_FREQUENTLY -> "Bluetooth scans are being started too quickly. Wait a few seconds and retry."
                    else -> "Bluetooth scan failed (error $code). Check Bluetooth and permissions, then retry."
                }
                }
            }
        }
    }
    fun startDirectBleScan() {
        if (Build.VERSION.SDK_INT >= 31) {
            val missing = buildList {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.BLUETOOTH_SCAN)
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (missing.isNotEmpty()) { permission.launch(missing.toTypedArray()); return }
        } else if (!permitted()) {
            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)); return
        }
        val bluetoothAdapter = adapter
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            status = "Turn Bluetooth on, then tap Connect again."; return
        }
        val scanner = bluetoothAdapter.bluetoothLeScanner
        if (scanner == null) { status = "Bluetooth scanning is unavailable on this device or emulator."; return }
        runCatching { scanner.stopScan(scanCb) }
        found = emptyList(); scanCallbackCount = 0; lastScanRssi = 0
        scanning = true; status = "Searching for Bluetooth devices…"
        try { scanner.startScan(scanCb) }
        catch (e: SecurityException) { scanning = false; status = "Bluetooth scan permission was denied. Allow Nearby devices and try again." }
        catch (e: Exception) { scanning = false; status = "Could not start Bluetooth scanning. " + (e.message ?: "Check Bluetooth and retry.") }
    }

    fun scan() {
        if (Build.VERSION.SDK_INT >= 26) {
            if (Build.VERSION.SDK_INT >= 31 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permission.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                return
            }
            if (adapter == null || !adapter.isEnabled) {
                status = "Turn Bluetooth on, then tap Connect again."
                return
            }
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val locationEnabled = runCatching {
                if (Build.VERSION.SDK_INT >= 28) locationManager.isLocationEnabled
                else locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
            if (!locationEnabled) {
                status = "Turn on Location services in Android Settings so Android can discover nearby Bluetooth devices."
                return
            }
            if (companionManager != null) openAndroidDevicePicker() else startDirectBleScan()
            return
        }

        if (!permitted()) {
            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
            return
        }
        if (adapter == null || !adapter.isEnabled) {
            status = "Turn Bluetooth on, then tap Connect again."
            return
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val locationEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
        if (!locationEnabled) {
            status = "Turn on Location services in Android Settings to scan for Bluetooth devices, then try again."
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            status = "Bluetooth scanning is unavailable on this phone."
            return
        }
        runCatching { scanner.stopScan(scanCb) }
        found = emptyList()
        scanCallbackCount = 0
        lastScanRssi = 0
        scanning = true
        status = "Searching for Bluetooth devices…"
        try {
            scanner.startScan(scanCb)
        } catch (e: SecurityException) {
            scanning = false
            status = "Bluetooth permission was denied. Allow Location and try again."
        } catch (e: Exception) {
            scanning = false
            status = "Could not start Bluetooth scanning. Toggle Bluetooth off and retry."
        }
    }
    val latestGatt by rememberUpdatedState(gatt)
    DisposableEffect(Unit) {
        val address=prefs.getString("last_address",null)
        if(address!=null && autoReconnect && permitted() && adapter?.isEnabled==true) runCatching { connect(adapter.getRemoteDevice(address)) }
            .onFailure { status="Could not reconnect. Tap Connect to find your scale." }
        onDispose {
            runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCb) }
            latestGatt?.let { runCatching { it.disconnect(); it.close() } }
        }
    }
    LaunchedEffect(running) {
        if (running) {
            if (!graphRecording) {
                flowHistory.clear()
                chartStartedAtMs = SystemClock.elapsedRealtime()
            }
            graphRecording = true
            graphAwaitingWeight = false
        } else {
            graphRecording = false
        }
    }
    LaunchedEffect(running, connected, standardScale) { while(running) { delay(1000); if (!connected || standardScale) seconds++ } }
    DisposableEffect(keepScreenAwake, connected) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake && connected) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LaunchedEffect(autoTimer, brewType, netWeight, hasMeasurement, running, connected, standardScale, autoTimerSuppressed) {
        if (netWeight <= 0.2) autoTimerSuppressed = false
        else if (brewType != "Standard" && ScaleBehaviour.shouldAutoStartTimer(autoTimer, hasMeasurement, netWeight, running, autoTimerSuppressed)) {
            if (!connected || standardScale || send(0x02, byteArrayOf(1))) running = true
        }
    }
    LaunchedEffect(flowRate, flowAlerts, flowAlertSound, brewType, connected, hasMeasurement, flowMin, flowMax) {
        val outsidePreferredRange = brewType == "Pour-over" &&
            ScaleBehaviour.isFlowOutsideRange(flowAlerts, connected, hasMeasurement, flowRate, flowMin, flowMax)
        val now = SystemClock.elapsedRealtime()
        if (outsidePreferredRange && flowAlertSound && connected && now - lastFlowAlertAt > 3000L) {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60).apply {
                startTone(ToneGenerator.TONE_PROP_BEEP, 80)
                release()
            }
            lastFlowAlertAt = now
        }
    }
    LaunchedEffect(netWeight, targetWeight, preTargetSound, targetSound) {
        if (targetWeight > 0f) {
            if (preTargetSound && !preTargetAlerted && netWeight >= targetWeight - 3.0 && netWeight < targetWeight) {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65).apply {
                    startTone(ToneGenerator.TONE_PROP_BEEP, 100)
                    release()
                }
                preTargetAlerted = true
            }
            if (netWeight >= targetWeight && !targetAlerted) {
                if (targetSound) ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).apply {
                    startTone(ToneGenerator.TONE_PROP_ACK, 250)
                    release()
                }
                targetAlerted = true
            }
            if (netWeight < targetWeight - 3.0) preTargetAlerted = false
            if (netWeight < targetWeight - 0.5) targetAlerted = false
        }
    }
    LaunchedEffect(gatt, connecting) {
        val activeGatt = gatt
        if (activeGatt != null && connecting) {
            delay(20_000)
            if (gatt === activeGatt && connecting) {
                connected = false
                connecting = false
                writer = null
                status = "Bluetooth connection setup timed out. Wake the scale and try again."
                runCatching { activeGatt.disconnect(); activeGatt.close() }
                gatt = null
                if (autoReconnectActive && autoReconnectAttempts < 3) reconnectRequested = true
            }
        }
    }
    LaunchedEffect(reconnectRequested) {
        if (reconnectRequested) {
            val nextAttempt = autoReconnectAttempts + 1
            delay(1200L * nextAttempt)
            reconnectRequested = false
            val address = prefs.getString("last_address", null)
            if (autoReconnect && autoReconnectActive && !userRequestedDisconnect && !connected && !connecting &&
                adapter?.isEnabled == true && address != null && nextAttempt <= 3) {
                autoReconnectAttempts = nextAttempt
                status = "Scale disconnected. Reconnecting to the last-used device (attempt $nextAttempt of 3)…"
                runCatching { connect(adapter.getRemoteDevice(address), automatic = true) }
                    .onFailure {
                        if (autoReconnectAttempts < 3) reconnectRequested = true
                        else { autoReconnectActive = false; status = "Automatic reconnect failed. Tap Connect to retry." }
                    }
            }
        }
    }
    LaunchedEffect(pendingBondDevice) {
        val waitingForBond = pendingBondDevice
        if (waitingForBond != null) {
            delay(60_000)
            if (pendingBondDevice?.address == waitingForBond.address) {
                pendingBondDevice = null
                connecting = false
                status = "Bluetooth pairing timed out. Keep the scale awake and try again."
                if (autoReconnectActive && autoReconnectAttempts < 3) reconnectRequested = true
            }
        }
    }
    LaunchedEffect(scanning) {
        if (scanning) {
            delay(15000)
            if (scanning) {
                runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCb) }
                scanning = false
                scanDiagnostic = "Callbacks received: $scanCallbackCount; scanner available: ${adapter?.bluetoothLeScanner != null}; Bluetooth enabled: ${adapter?.isEnabled == true}; permission granted: ${permitted()}; last RSSI: ${if (scanCallbackCount > 0) "$lastScanRssi dBm" else "none"}."
                status = if (found.isEmpty()) "No BLE scan callbacks received in 15 seconds. $scanDiagnostic" 
                    else "Select the scale from the Bluetooth LE devices below."
            }
        }
    }
    var showSettings by remember { mutableStateOf(false) }
    if (visible) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Scale") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
            actions = { IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Scale settings") } }
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (connected) "CONNECTED" else if (connecting) "CONNECTING" else "NOT CONNECTED",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (battery >= 0) Text("Battery $battery%", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp)) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text(if (overloaded) "OVERLOAD" else "%.1f".format(displayWeight),
                        style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Light,
                        color = if (overloaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1)
                    if (!overloaded) Text(weightUnit, style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (displayFlow) {
                    Column(Modifier.align(Alignment.CenterEnd).widthIn(max = 104.dp),
                        horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("FLOW", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%.1f".format(if (weightUnit == "oz") flowRate / 28.349523125 else flowRate),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("$weightUnit/s", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (standardScale) Text("Est.", style = MaterialTheme.typography.labelSmall)
                        if (brewType == "Pour-over" &&
                            ScaleBehaviour.isFlowOutsideRange(flowAlerts, connected, hasMeasurement, flowRate, flowMin, flowMax)) {
                            Text("Outside range", color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (displayTarget && targetWeight > 0f) {
                val progress = (netWeight / targetWeight).toFloat().coerceIn(0f, 1f)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TARGET", style = MaterialTheme.typography.labelSmall)
                        Text("%.1f / %.1f %s".format(displayWeight, displayTargetWeight, weightUnit), style = MaterialTheme.typography.labelSmall)
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(9.dp),
                        color = Color(0xFF2E7D32))
                }
            }
            if (displayGraph) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FLOW RATE", style = MaterialTheme.typography.labelSmall)
                        val graphColor = MaterialTheme.colorScheme.primary
                        val gridColor = MaterialTheme.colorScheme.outlineVariant
                        val graphValues = flowHistory.map {
                            it to ScaleBehaviour.flowRateForUnit(it.rate.toDouble(), weightUnit).toFloat()
                        }
                        val observedMax = (graphValues.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(0f)
                        val axisMax = (kotlin.math.ceil((observedMax * 1.2f).toDouble()).toInt()).coerceAtLeast(1).toFloat()
                        val elapsedSeconds = if (chartStartedAtMs > 0L && flowHistory.isNotEmpty())
                            ((flowHistory.last().timeMs - chartStartedAtMs).coerceAtLeast(0L) / 1000f)
                        else 0f
                        val timeWindowSeconds = maxOf(30, (kotlin.math.ceil(elapsedSeconds / 10f).toInt() * 10))
                        val middleTimeSeconds = timeWindowSeconds / 2
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.height(104.dp), verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.End) {
                                Text("%.1f".format(axisMax), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("%.1f".format(axisMax / 2f), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("0", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Canvas(Modifier.weight(1f).height(104.dp)) {
                                val yTop = 0f
                                val yMiddle = size.height / 2f
                                val yBottom = size.height
                                listOf(yTop, yMiddle, yBottom).forEach { y ->
                                    drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, y),
                                        androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                }
                                val xMiddle = size.width * 0.5f
                                drawLine(gridColor, androidx.compose.ui.geometry.Offset(xMiddle, 0f),
                                    androidx.compose.ui.geometry.Offset(xMiddle, size.height), strokeWidth = 1.dp.toPx())
                                if (graphValues.size > 1) {
                                    val origin = chartStartedAtMs.takeIf { it > 0L } ?: flowHistory.first().timeMs
                                    for (i in 0 until graphValues.lastIndex) {
                                        val first = graphValues[i]
                                        val second = graphValues[i + 1]
                                        val x1 = (((first.first.timeMs - origin) / 1000f) / timeWindowSeconds) * size.width
                                        val x2 = (((second.first.timeMs - origin) / 1000f) / timeWindowSeconds) * size.width
                                        val v1 = first.second.coerceIn(0f, axisMax)
                                        val v2 = second.second.coerceIn(0f, axisMax)
                                        val y1 = size.height - (v1 / axisMax) * size.height
                                        val y2 = size.height - (v2 / axisMax) * size.height
                                        drawLine(graphColor, androidx.compose.ui.geometry.Offset(x1, y1),
                                            androidx.compose.ui.geometry.Offset(x2, y2), strokeWidth = 2.dp.toPx())
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0s", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${middleTimeSeconds}s", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${timeWindowSeconds}s", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Flow rate · $weightUnit/s", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("TIME", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%02d:%02d".format(seconds / 60, seconds % 60),
                    style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Light)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    val accepted = !connected || standardScale || send(0x02, byteArrayOf(if (running) 2 else 1))
                    if (accepted) {
                        val starting = !running
                        if (!starting) {
                            graphRecording = false
                            graphAwaitingWeight = false
                        } else if (!graphRecording) {
                            flowHistory.clear()
                            chartStartedAtMs = SystemClock.elapsedRealtime()
                            graphRecording = true
                            graphAwaitingWeight = false
                        }
                        running = starting
                        autoTimerSuppressed = !starting
                    }
                }, modifier = Modifier.weight(1f).height(66.dp), enabled = connected || !connecting) {
                    Text(if (running) "STOP TIMER" else "START TIMER", style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = {
                    if (send(0x0D)) {
                        flowRate = 0.0
                        previousSample = null
                        flowHistory.clear()
                        chartStartedAtMs = if (running) SystemClock.elapsedRealtime() else 0L
                        graphRecording = running
                        graphAwaitingWeight = !running && brewType == "Pour-over" && pourGraphStartTrigger == "tare"
                        graphBaselineWeight = netWeight
                    }
                },
                    enabled = connected && !standardScale, modifier = Modifier.weight(1f).height(66.dp),
                    shape = MaterialTheme.shapes.large) {
                    Icon(Icons.Default.Scale, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("TARE", style = MaterialTheme.typography.titleLarge)
                }
            }
            TextButton(onClick = {
                val accepted = !connected || standardScale || send(0x02, byteArrayOf(3))
                if (accepted) {
                    seconds = 0
                    running = false
                    chartStartedAtMs = 0L
                    graphRecording = false
                    graphAwaitingWeight = false
                    autoTimerSuppressed = false
                    flowRate = 0.0
                    previousSample = null
                    flowHistory.clear()
                    targetAlerted = false
                    preTargetAlerted = false
                }
            }) { Text("Reset timer") }
            if (!connected) {
                when {
                    connecting -> Text("Connecting to scale…", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    scanning -> Text("Searching for scales…", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> OutlinedButton(onClick = { scan() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.BluetoothSearching, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Connect scale")
                    }
                }
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!scanning && scanDiagnostic != "Not scanned yet" && found.isEmpty()) {
                    Text(scanDiagnostic, style = MaterialTheme.typography.labelSmall)
                }
                if (!connecting) found.forEach { result ->
                    val device = result.device
                    val deviceName = device.name ?: result.scanRecord?.deviceName ?: "Bluetooth device"
                    OutlinedButton(onClick = {
                        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCb) }
                        scanning = false
                        connect(device)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(deviceName)
                            Text("Signal " + result.rssi + " dBm", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (connected || connecting) {
                OutlinedButton(onClick = {
                    pendingBondDevice = null
                    userRequestedDisconnect = true
                    autoReconnectActive = false
                    autoReconnectAttempts = 0
                    reconnectRequested = false
                    runCatching { gatt?.disconnect(); gatt?.close() }
                    gatt = null; writer = null; connected = false; connecting = false
                    status = "Disconnected from scale."
                }, modifier = Modifier.fillMaxWidth()) { Text("Disconnect") }
            }
        }
    }
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Scale settings") },
            text = {
                Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("DISPLAY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Standard is the default: weight, timer, tare and battery. Turn on extra readouts when you want them.")
                    TextButton(onClick = {
                        displayFlow = false; displayTarget = false; displayGraph = false
                        saveScalePreference("display_flow", false)
                        saveScalePreference("display_target", false)
                        saveScalePreference("display_graph", false)
                    }) { Text("Restore Standard display") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show flow rate", Modifier.weight(1f))
                        Switch(displayFlow, { displayFlow = it; saveScalePreference("display_flow", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show target progress", Modifier.weight(1f))
                        Switch(displayTarget, { displayTarget = it; saveScalePreference("display_target", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show flow-rate graph", Modifier.weight(1f))
                        Switch(displayGraph, { displayGraph = it; saveScalePreference("display_graph", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Keep screen awake while connected", Modifier.weight(1f))
                        Switch(keepScreenAwake, { keepScreenAwake = it; saveScalePreference("keep_screen_awake", it) })
                    }
                    HorizontalDivider()
                    Text("BREW PREFERENCES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Brewing mode")
                    Text("Standard keeps the scale simple. Espresso and Pour-over reveal their dedicated brewing options.")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Standard", "Espresso", "Pour-over").forEach { mode ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = brewType == mode,
                                    onClick = {
                                        brewType = mode
                                        saveScalePreference("brew_type", mode)
                                    }
                                )
                                Text(mode)
                                if (mode == "Standard") {
                                    Spacer(Modifier.width(6.dp))
                                    Text("Default", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = if (targetWeight > 0f) targetWeight.toString() else "",
                        onValueChange = { value -> value.toFloatOrNull()?.let { targetWeight = it.coerceIn(0f, 5000f); saveScalePreference("target_weight", targetWeight); targetAlerted = false; preTargetAlerted = false }; if (value.isBlank()) { targetWeight = 0f; saveScalePreference("target_weight", 0f) } },
                        label = { Text(if (brewType == "Espresso") "Target espresso yield (g)" else if (brewType == "Pour-over") "Total water target (g)" else "Optional target weight (g)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    if (brewType != "Standard") OutlinedTextField(
                        value = defaultDose.toString(),
                        onValueChange = { it.toFloatOrNull()?.let { v -> defaultDose = v.coerceIn(0f, 500f); saveScalePreference("default_dose", defaultDose) } },
                        label = { Text("Default dose (g)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    if (brewType != "Standard") Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (brewType == "Espresso") "Start shot timer automatically" else "Start brew timer automatically", Modifier.weight(1f))
                        Switch(autoTimer, { autoTimer = it; saveScalePreference("auto_timer", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Weight unit", Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(weightUnit == "g", { weightUnit = "g"; saveScalePreference("weight_unit", "g") }); Text("g")
                            RadioButton(weightUnit == "oz", { weightUnit = "oz"; saveScalePreference("weight_unit", "oz") }); Text("oz")
                        }
                    }
                    HorizontalDivider()
                    if (brewType == "Pour-over") {
                        Text("FLOW GRAPH", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Choose when the flow graph begins collecting readings.")
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = pourGraphStartTrigger == "tare", onClick = {
                                    pourGraphStartTrigger = "tare"
                                    saveScalePreference("pour_graph_start_trigger", "tare")
                                })
                                Text("When weight changes after Tare")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = pourGraphStartTrigger == "start", onClick = {
                                    pourGraphStartTrigger = "start"
                                    saveScalePreference("pour_graph_start_trigger", "start")
                                })
                                Text("When I press Start")
                            }
                        }
                        HorizontalDivider()
                        Text("POUR-OVER FLOW ALERTS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Highlight flow outside preferred range", Modifier.weight(1f))
                            Switch(flowAlerts, { flowAlerts = it; saveScalePreference("flow_alerts", it) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Play a sound when flow is outside range", Modifier.weight(1f))
                            Switch(flowAlertSound, { flowAlertSound = it; saveScalePreference("flow_alert_sound", it) })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(flowMin.toString(), { it.toFloatOrNull()?.let { v -> flowMin = v.coerceIn(0f, 30f); saveScalePreference("flow_min", flowMin) } },
                                label = { Text("Min g/s") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(flowMax.toString(), { it.toFloatOrNull()?.let { v -> flowMax = v.coerceIn(0f, 30f); saveScalePreference("flow_max", flowMax) } },
                                label = { Text("Max g/s") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sound warning 3 g before target", Modifier.weight(1f))
                            Switch(preTargetSound, { preTargetSound = it; saveScalePreference("pre_target_sound", it) })
                        }
                    }
                    Text("TARGET ALERT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Play sound when target is reached", Modifier.weight(1f))
                        Switch(targetSound, { targetSound = it; saveScalePreference("target_sound", it) })
                    }
                    HorizontalDivider()
                    Text("CONNECTED SCALES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Current: $name · " + if (connected) "Connected" else if (connecting) "Connecting" else "Not connected")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reconnect to last-used scale automatically", Modifier.weight(1f))
                        Switch(autoReconnect, { autoReconnect = it; saveScalePreference("auto_reconnect", it) })
                    }
                    Text("Preferred scale protocol")
                    listOf("Automatic", "Timemore", "Standard BLE").forEach { model ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(scaleModel == model, { scaleModel = model; saveScalePreference("scale_model", model) })
                            Text(model)
                        }
                    }
                    if (savedScales.isNotEmpty()) {
                        Text("Remembered scales")
                        savedScales.forEach { entry ->
                            val address = entry.substringBefore("|")
                            val label = entry.substringAfter("|", "Bluetooth scale")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(label); Text(address, style = MaterialTheme.typography.labelSmall) }
                                Row {
                                    TextButton(onClick = {
                                        runCatching {
                                            val bluetoothAdapter = adapter ?: error("Bluetooth is unavailable.")
                                            connect(bluetoothAdapter.getRemoteDevice(address))
                                        }.onFailure { status = "Could not reconnect to $label: ${it.message ?: "Bluetooth error"}." }
                                        showSettings = false
                                    }) { Text("Connect") }
                                    TextButton(onClick = {
                                        savedScales = savedScales.filterNot { it.substringBefore("|") == address }.toSet()
                                        prefs.edit().putStringSet("saved_scales", savedScales).apply()
                                    }) { Text("Remove") }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("DOSING CUP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Save one dosing cup weight. When compensation is enabled, the scale shows the negative cup weight before the cup is placed, zero with the cup on the scale, and net coffee weight after dosing.")
                    OutlinedTextField(
                        value = cupWeightInput,
                        onValueChange = { value ->
                            cupWeightInput = value
                            value.toFloatOrNull()?.takeIf { it >= 0f }?.let {
                                prefs.edit().putFloat("cup_weight", it).apply()
                            }
                            if (value.isBlank()) prefs.edit().putFloat("cup_weight", 0f).apply()
                        },
                        label = { Text("Dosing cup weight (g)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            cupWeightInput = "%.1f".format(weight)
                            prefs.edit().putFloat("cup_weight", weight.toFloat()).apply()
                        },
                        enabled = connected && hasMeasurement && !overloaded,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Capture cup weight from scale") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Automatically compensate for this cup", Modifier.weight(1f))
                        Switch(cupCompensationEnabled, {
                            cupCompensationEnabled = it
                            saveScalePreference("cup_compensation_enabled", it)
                        })
                    }
                    Text(
                        "Saved cup: %.1f g".format(cupWeightGrams) +
                            if (cupCompensationEnabled) " · compensation on" else " · compensation off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } },
            dismissButton = {
                if (prefs.contains("last_address")) TextButton(onClick = {
                    pendingBondDevice = null
                    userRequestedDisconnect = true
                    autoReconnectActive = false
                    autoReconnectAttempts = 0
                    reconnectRequested = false
                    runCatching { gatt?.disconnect(); gatt?.close() }
                    gatt = null; writer = null; connected = false; connecting = false
                    val associationId = prefs.getInt("last_association_id", -1)
                    if (associationId >= 0 && Build.VERSION.SDK_INT >= 33) runCatching { companionManager?.disassociate(associationId) }
                    else prefs.getString("last_address", null)?.let { oldAddress -> runCatching { companionManager?.disassociate(oldAddress) } }
                    val forgottenAddress = prefs.getString("last_address", null)
                    savedScales = savedScales.filterNot { it.substringBefore("|") == forgottenAddress }.toSet()
                    prefs.edit().putStringSet("saved_scales", savedScales)
                        .remove("last_address").remove("last_name").remove("last_association_id").apply()
                    name = "Bluetooth scale"
                    status = "Saved scale forgotten."
                    showSettings = false
                }) { Text("Forget last scale") }
            }
        )
    }
    }
}
