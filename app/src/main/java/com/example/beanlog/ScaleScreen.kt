package com.example.beanlog

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.UUID

private val DOT_SERVICE = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
private val DOT_NOTIFY = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
private val DOT_WRITE = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb")
private val DOT_CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun ScaleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("beanlog_scale", Context.MODE_PRIVATE) }
    val adapter = remember { (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter }
    var connected by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var weight by remember { mutableDoubleStateOf(0.0) }
    var flowRate by remember { mutableDoubleStateOf(0.0) }
    var previousSample by remember { mutableStateOf<Pair<Long, Double>?>(null) }
    val flowReadings = remember { mutableStateListOf<Double>() }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Connect your Timemore Black Mirror Dot.") }
    var name by remember { mutableStateOf(prefs.getString("last_name", "Timemore Black Mirror Dot") ?: "Timemore Black Mirror Dot") }
    var battery by remember { mutableIntStateOf(-1) }
    var found by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var gatt by remember { mutableStateOf<BluetoothGatt?>(null) }
    var writer by remember { mutableStateOf<BluetoothGattCharacteristic?>(null) }
    var dose by remember { mutableStateOf<Double?>(null) }
    var yieldWeight by remember { mutableStateOf<Double?>(null) }

    fun permitted(): Boolean {
        val ps = if (Build.VERSION.SDK_INT >= 31) listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            else listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        return ps.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        status = if (it.values.all { ok -> ok }) "Permission granted. Tap Connect to scan." else "Bluetooth permission is required."
    }
    fun makeFrame(cmd: Int, payload: ByteArray = byteArrayOf()): ByteArray {
        val bytes = byteArrayOf(0xA5.toByte(),0x5A,0x03,cmd.toByte(),(payload.size shr 8).toByte(),payload.size.toByte()) + payload
        var crc = 0xFFFF
        bytes.forEach { b ->
            crc = crc xor (b.toInt() and 255)
            repeat(8) { crc = if ((crc and 1) != 0) (crc ushr 1) xor 0xA001 else crc ushr 1 }
        }
        return bytes + byteArrayOf(crc.toByte(),(crc shr 8).toByte())
    }
    fun send(cmd: Int, payload: ByteArray = byteArrayOf()) {
        val g = gatt ?: return
        val ch = writer ?: return
        val bytes = makeFrame(cmd,payload)
        if (Build.VERSION.SDK_INT >= 33) g.writeCharacteristic(ch,bytes,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
        else { ch.value=bytes; ch.writeType=BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE; g.writeCharacteristic(ch) }
    }
    fun connect(device: BluetoothDevice) {
        prefs.edit().putString("last_address",device.address).putString("last_name",device.name ?: "Timemore Black Mirror Dot").apply()
        name = device.name ?: "Timemore Black Mirror Dot"
        status = "Connecting to $name…"
        gatt?.close()
        gatt = device.connectGatt(context,false,object:BluetoothGattCallback() {
            override fun onConnectionStateChange(g:BluetoothGatt, s:Int, state:Int) {
                if(state==BluetoothProfile.STATE_CONNECTED) g.discoverServices()
                else { connected=false; writer=null; status="Disconnected. Tap Connect to retry."; g.close() }
            }
            override fun onServicesDiscovered(g:BluetoothGatt,s:Int) {
                val service=g.getService(DOT_SERVICE)
                val n=service?.getCharacteristic(DOT_NOTIFY)
                val w=service?.getCharacteristic(DOT_WRITE)
                if(n==null || w==null) { status="This device does not expose the Dot BLE service."; g.disconnect(); return }
                writer=w
                g.setCharacteristicNotification(n,true)
                val d=n.getDescriptor(DOT_CCCD)
                if(d!=null) {
                    if(Build.VERSION.SDK_INT>=33) g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    else { d.value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(d) }
                }
                connected=true
                status="Connected to $name"
            }
            private fun decode(v:ByteArray) {
                if(v.size>=17 && v[0]==0xA5.toByte() && v[1]==0x5A.toByte() && v[3]==0x01.toByte()) {
                    val raw=((v[6].toInt() and 255) shl 24) or ((v[7].toInt() and 255) shl 16) or ((v[8].toInt() and 255) shl 8) or (v[9].toInt() and 255)
                    val measuredWeight = raw / 10.0
                    val sampleTime = SystemClock.elapsedRealtime()
                    val previous = previousSample
                    if (previous != null) {
                        val elapsedMs = sampleTime - previous.first
                        val weightChange = measuredWeight - previous.second
                        if (elapsedMs in 100..2500 && weightChange >= 0.0) {
                            flowReadings.add(weightChange / (elapsedMs / 1000.0))
                            while (flowReadings.size > 5) flowReadings.removeAt(0)
                            flowRate = flowReadings.average()
                        } else {
                            flowReadings.clear()
                            flowRate = 0.0
                        }
                    }
                    previousSample = sampleTime to measuredWeight
                    weight = measuredWeight
                    seconds=((v[12].toInt() and 255) shl 8) or (v[13].toInt() and 255)
                }
                if(v.size>=8 && v[3]==0x05.toByte()) battery=v.last().toInt() and 255
            }
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic) { c.value?.let { decode(it) } }
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic,value:ByteArray) { decode(value) }
        },BluetoothDevice.TRANSPORT_LE)
    }
    val scanCb = remember {
        object:ScanCallback() {
            override fun onScanResult(type:Int,result:ScanResult) {
                val d=result.device
                found=(found.filterNot { it.address==d.address }+d).takeLast(20)
            }
            override fun onScanFailed(code:Int) {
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
    fun scan() {
        if(!permitted()) {
            val ps=if(Build.VERSION.SDK_INT>=31) arrayOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            permission.launch(ps); return
        }
        if (adapter == null || !adapter.isEnabled) { status="Turn Bluetooth on, then tap Connect again."; return }
        val scanner=adapter.bluetoothLeScanner
        if(scanner==null) { status="Bluetooth scanning is unavailable on this phone."; return }
        runCatching { scanner.stopScan(scanCb) }
        found=emptyList()
        scanning=true
        status="Searching for nearby Bluetooth devices…"
        try {
            // Do not filter by the Dot service UUID: some scale firmware does not
            // advertise that UUID in its scan packet even though it exposes it after connection.
            scanner.startScan(null,ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCb)
        } catch (e: SecurityException) {
            scanning=false
            status="Bluetooth permission was denied. Allow Nearby devices and try again."
        } catch (e: Exception) {
            scanning=false
            status="Could not start Bluetooth scanning. Toggle Bluetooth off and retry."
        }
    }
    DisposableEffect(Unit) {
        val address=prefs.getString("last_address",null)
        if(address!=null && permitted() && adapter?.isEnabled==true) runCatching { connect(adapter.getRemoteDevice(address)) }
            .onFailure { status="Could not reconnect. Tap Connect to find your scale." }
        onDispose { runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCb) }; gatt?.close() }
    }
    LaunchedEffect(running) { while(running) { delay(1000); if(!connected) seconds++ } }
    LaunchedEffect(scanning) {
        if (scanning) {
            delay(15000)
            if (scanning) {
                runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCb) }
                scanning = false
                status = if (found.isEmpty()) "No nearby Bluetooth devices found. Keep the scale awake and try again."
                    else "Select your Timemore scale from the devices below."
            }
        }
    }
    Scaffold(containerColor=androidx.compose.ui.graphics.Color.Transparent,topBar={
        TopAppBar(title={Text("Bluetooth Scale")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")}},
            actions={Icon(Icons.Default.Bluetooth,"Bluetooth",tint=if(connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)})
    }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text("TIMEMORE BLACK MIRROR DOT",style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold)
            Text(if(connected) "Connected" else if(scanning) "Searching…" else "Not connected",style=MaterialTheme.typography.titleMedium)
            Text(status,style=MaterialTheme.typography.bodySmall)
            Card(Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("LIVE WEIGHT",style=MaterialTheme.typography.labelMedium)
                Text("%.1f g".format(weight),style=MaterialTheme.typography.displayLarge,fontWeight=FontWeight.Light)
                Spacer(Modifier.height(8.dp))
                Text("FLOW RATE",style=MaterialTheme.typography.labelMedium)
                Text("%.1f g/s".format(flowRate),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Medium)
                if(battery>=0) Text("Battery $battery%")
            } }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(onClick={send(0x0D);flowReadings.clear();flowRate=0.0;previousSample=null},enabled=connected,modifier=Modifier.weight(1f)){Text("Tare")}
                OutlinedButton(onClick={scan()},modifier=Modifier.weight(1f)){Icon(Icons.Default.BluetoothSearching,null);Text("Connect")}
            }
            found.forEach { d -> OutlinedButton(onClick={adapter?.bluetoothLeScanner?.stopScan(scanCb);scanning=false;connect(d)},modifier=Modifier.fillMaxWidth()) { Text(d.name ?: "Timemore Dot • ${d.address.takeLast(5)}") } }
            Card(Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("BREW TIMER",style=MaterialTheme.typography.labelMedium)
                Text("%d:%02d".format(seconds/60,seconds%60),style=MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Button(onClick={if(connected) send(0x02,byteArrayOf(if(running) 2 else 1));running=!running}){Text(if(running)"Pause" else "Start")}
                    OutlinedButton(onClick={if(connected) send(0x02,byteArrayOf(3));seconds=0;running=false;flowReadings.clear();flowRate=0.0;previousSample=null}){Text("Reset")}
                }
            } }
            Text("Capture weight",style=MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick={dose=weight;prefs.edit().putFloat("captured_dose",weight.toFloat()).apply()},enabled=connected,modifier=Modifier.weight(1f)){Text("Capture dose")}
                OutlinedButton(onClick={yieldWeight=weight;prefs.edit().putFloat("captured_yield",weight.toFloat()).apply()},enabled=connected,modifier=Modifier.weight(1f)){Text("Capture yield")}
            }
            if(dose!=null || yieldWeight!=null) Text("Dose: ${dose?.let{"%.1f g".format(it)} ?: "—"}   Yield:  ${yieldWeight?.let{"%.1f g".format(it)} ?: "—"}")
        }
    }
}
