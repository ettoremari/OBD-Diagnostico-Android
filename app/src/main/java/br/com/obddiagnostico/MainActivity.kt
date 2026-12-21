package br.com.obddiagnostico

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import br.com.obddiagnostico.obd.Elm327Client
import br.com.obddiagnostico.obd.ObdParser
import br.com.obddiagnostico.obd.SensorReading
import br.com.obddiagnostico.obd.VehicleProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OBDApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OBDApp(context: Context) {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val adapter: BluetoothAdapter? = manager.adapter
    val client = remember { Elm327Client() }
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf(emptyList<android.bluetooth.BluetoothDevice>()) }
    var selected by remember { mutableStateOf<android.bluetooth.BluetoothDevice?>(null) }
    var connected by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Desconectado") }
    var log by remember { mutableStateOf("Aguardando conexão com o ELM327.") }
    var readings by remember { mutableStateOf(emptyList<SensorReading>()) }
    var selectedProfileId by remember { mutableStateOf("generic") }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var engineWarm by remember { mutableStateOf(false) }
    var acOn by remember { mutableStateOf(false) }
    val selectedProfile = VehicleProfiles.all.first { it.id == selectedProfileId }
    var dtcs by remember { mutableStateOf(emptyList<String>()) }
    var permissionGranted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionGranted = result.values.all { it }
        if (permissionGranted) {
            try { devices = adapter?.bondedDevices?.toList()?.sortedBy { it.name ?: it.address } ?: emptyList() }
            catch (_: SecurityException) { status = "Permissão Bluetooth não concedida" }
        }
    }

    fun requestAndLoad() {
        val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
        else emptyArray()
        if (permissions.isEmpty() || permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
            permissionGranted = true
            try { devices = adapter?.bondedDevices?.toList()?.sortedBy { it.name ?: it.address } ?: emptyList() }
            catch (_: SecurityException) { status = "Sem permissão Bluetooth" }
        } else permissionLauncher.launch(permissions)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF65D6B0), secondary = Color(0xFF83A7FF),
        background = Color(0xFF0B1118), surface = Color(0xFF151F2B)
    )) {
        Scaffold(containerColor = Color(0xFF0B1118), topBar = {
            TopAppBar(title = { Column {
                Text("OBD DIAGNÓSTICO", style = MaterialTheme.typography.titleLarge)
                Text("PROFESSIONAL • v0.1.0", style = MaterialTheme.typography.labelSmall, color = Color(0xFF65D6B0))
            } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111A24), titleContentColor = Color.White))
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2B)), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("CONEXÃO BLUETOOTH", modifier = Modifier.weight(1f), color = Color(0xFF9FB0C3), style = MaterialTheme.typography.labelLarge)
                                Text(if (connected) "CONECTADO" else "OFFLINE", color = if (connected) Color(0xFF65D6B0) else Color(0xFFFFB86B), style = MaterialTheme.typography.labelMedium)
                            }
                            Button(onClick = { requestAndLoad() }, modifier = Modifier.fillMaxWidth()) { Text("Buscar dispositivos pareados") }
                            if (devices.isEmpty()) Text("Pareie o ELM327 nas configurações Bluetooth do Android e atualize a lista.", color = Color.LightGray)
                            devices.forEach { device ->
                                val label = try { "${device.name ?: "Dispositivo"} • ${device.address}" } catch (_: SecurityException) { "Dispositivo Bluetooth" }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected == device, onClick = { selected = device })
                                    Text(label, color = Color.White, modifier = Modifier.weight(1f))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(enabled = selected != null && !busy && !connected, onClick = {
                                    val device = selected ?: return@Button
                                    scope.launch {
                                        busy = true; status = "Conectando…"
                                        try {
                                            log = client.connect(device)
                                            connected = true; status = "ELM327 inicializado"
                                        } catch (e: Exception) {
                                            client.close(); connected = false
                                            status = "Falha na conexão: ${e.message ?: "erro desconhecido"}"
                                        } finally { busy = false }
                                    }
                                }, modifier = Modifier.weight(1f)) { Text(if (busy) "Conectando…" else "Conectar") }
                                OutlinedButton(enabled = connected && !busy, onClick = {
                                    client.close(); connected = false; readings = emptyList(); status = "Desconectado"
                                }) { Text("Desconectar") }
                            }
                            Text(status, color = Color(0xFFB9C7D6), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2B)), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("REFERÊNCIA DO VEÍCULO", color = Color(0xFF9FB0C3), style = MaterialTheme.typography.labelLarge)
                            Box {
                                OutlinedButton(onClick = { profileMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(selectedProfile.name, modifier = Modifier.weight(1f))
                                    Text("⌄")
                                }
                                DropdownMenu(expanded = profileMenuExpanded, onDismissRequest = { profileMenuExpanded = false }) {
                                    VehicleProfiles.all.forEach { profile ->
                                        DropdownMenuItem(
                                            text = { Text(profile.name) },
                                            onClick = {
                                                selectedProfileId = profile.id
                                                profileMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = engineWarm, onCheckedChange = { engineWarm = it })
                                Text("Motor aquecido", color = Color.White)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = acOn, onCheckedChange = { acOn = it })
                                Text("Ar-condicionado ligado", color = Color.White)
                            }
                            Text(selectedProfile.source, color = Color(0xFF9FB0C3), style = MaterialTheme.typography.bodySmall)
                            Text("A comparação de marcha lenta só é feita com velocidade igual a zero e motor aquecido.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("DADOS DO MOTOR", color = Color(0xFF9FB0C3), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text(if (connected) "AO VIVO" else "AGUARDANDO ECU", color = Color(0xFF65D6B0), style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (readings.isEmpty()) item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2B))) {
                        Text("Conecte o adaptador e inicie a leitura para visualizar os parâmetros disponíveis na ECU.", Modifier.padding(18.dp), color = Color.LightGray)
                    }
                }
                items(readings) { reading ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2B))) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(reading.label, color = Color(0xFFB9C7D6), modifier = Modifier.weight(1f))
                                Text(reading.value, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            }
                            HorizontalDivider(color = Color(0xFF2A3948))
                            Text(
                                reading.explanation,
                                color = Color(0xFF9FB0C3),
                                style = MaterialTheme.typography.bodySmall
                            )
                            val stationary = readings.firstOrNull { it.label == "Velocidade" }?.numericValue == 0.0
                            val assessment = VehicleProfiles.assess(
                                pid = when (reading.label) { "Rotação do motor" -> 0x0C; else -> -1 },
                                value = reading.numericValue,
                                profile = selectedProfile,
                                acOn = acOn,
                                engineWarm = engineWarm,
                                stationary = stationary
                            )
                            if (assessment != null) {
                                HorizontalDivider(color = Color(0xFF2A3948))
                                Text(
                                    assessment.status,
                                    color = when (assessment.isWithinRange) {
                                        true -> Color(0xFF65D6B0)
                                        false -> Color(0xFFFFB86B)
                                        null -> Color(0xFF83A7FF)
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(assessment.detail, color = Color(0xFFB9C7D6), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = connected && !busy, onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    val pids = listOf(0x0C, 0x0D, 0x05, 0x0F, 0x0B, 0x11, 0x04)
                                    val found = mutableListOf<SensorReading>()
                                    for (pid in pids) {
                                        val response = client.command("01%02X".format(pid))
                                        if (response.contains("41", ignoreCase = true)) found += ObdParser.parsePid(pid, response)
                                    }
                                    readings = found
                                    status = if (found.isEmpty()) "ECU não retornou os PIDs solicitados" else "${found.size} parâmetros lidos"
                                } catch (e: Exception) { status = "Erro de leitura: ${e.message}" }
                                finally { busy = false }
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Ler sensores") }
                        OutlinedButton(enabled = connected && !busy, onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    val response = client.command("03")
                                    dtcs = ObdParser.parseDtcResponse(response)
                                    status = if (dtcs.isEmpty()) "Nenhum DTC armazenado retornado pela ECU" else "${dtcs.size} código(s) encontrado(s)"
                                } catch (e: Exception) { status = "Falha ao consultar DTCs: ${e.message}" }
                                finally { busy = false }
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Ler falhas") }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2B))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CÓDIGOS DE FALHA (MODE 03)", color = Color(0xFF9FB0C3), style = MaterialTheme.typography.labelLarge)
                            if (dtcs.isEmpty()) Text("Nenhum código carregado nesta sessão.", color = Color.LightGray)
                            else dtcs.forEach { code -> Text(code, color = Color(0xFFFFB86B), style = MaterialTheme.typography.titleMedium) }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A24))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("LOG DO ADAPTADOR", color = Color(0xFF9FB0C3), style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(log, color = Color(0xFFB9C7D6), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Text("Modo inicial somente leitura. Leituras dependem dos PIDs suportados pela ECU e da qualidade do adaptador ELM327.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
