package br.com.obddiagnostico.obd

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

/**
 * ELM327 over Bluetooth Classic SPP.
 * All commands are read-only; no actuator tests, clearing DTCs or coding.
 */
class Elm327Client {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null
    private var reader: BufferedReader? = null

    suspend fun connect(device: BluetoothDevice): String = withContext(Dispatchers.IO) {
        close()
        val candidate = device.createRfcommSocketToServiceRecord(SPP_UUID)
        candidate.connect()
        socket = candidate
        output = candidate.outputStream
        reader = BufferedReader(InputStreamReader(candidate.inputStream, Charsets.US_ASCII))
        initialize()
    }

    private suspend fun initialize(): String = withContext(Dispatchers.IO) {
        val setup = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")
        val responses = setup.map { command -> command to commandInternal(command) }
        responses.joinToString("\n") { "${it.first}: ${it.second}" }
    }

    suspend fun command(command: String): String = withContext(Dispatchers.IO) {
        require(command.matches(Regex("[0-9A-Fa-f ]{2,16}|AT[A-Za-z0-9 ]{1,12}"))) { "Comando inválido" }
        commandInternal(command)
    }

    private fun commandInternal(command: String): String {
        val out = output ?: error("Adaptador desconectado")
        val input = reader ?: error("Adaptador desconectado")
        out.write((command.trim() + "\r").toByteArray(Charsets.US_ASCII))
        out.flush()
        val result = StringBuilder()
        val deadline = System.currentTimeMillis() + 2500
        while (System.currentTimeMillis() < deadline) {
            if (input.ready()) {
                val ch = input.read()
                if (ch == -1 || ch == '> '.trim()[0].code) break
                result.append(ch.toChar())
            } else {
                Thread.sleep(15)
            }
        }
        result.toString().replace("\r", " ").replace("\n", " ").trim()
    }

    fun isConnected(): Boolean = socket?.isConnected == true

    fun close() {
        try { socket?.close() } catch (_: Exception) { }
        socket = null
        output = null
        reader = null
    }
}
