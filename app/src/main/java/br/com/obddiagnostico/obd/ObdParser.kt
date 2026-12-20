package br.com.obddiagnostico.obd

data class SensorReading(val label: String, val value: String, val raw: String)

object ObdParser {
    private fun bytes(response: String): List<Int> =
        Regex("(?i)(?<![A-Z0-9])[0-9A-F]{2}(?![A-Z0-9])")
            .findAll(response.uppercase())
            .mapNotNull { it.value.toIntOrNull(16) }.toList()

    fun parsePid(pid: Int, response: String): SensorReading {
        val data = bytes(response)
        val marker = data.indexOf(0x41)
        val payload = if (marker >= 0 && marker + 2 < data.size && data[marker + 1] == pid) data.drop(marker + 2) else emptyList()
        val a = payload.getOrNull(0) ?: return SensorReading(name(pid), "Sem resposta", response)
        val b = payload.getOrNull(1) ?: 0
        val value = when (pid) {
            0x0C -> "%.0f rpm".format(((a * 256 + b) / 4.0))
            0x0D -> "$a km/h"
            0x05 -> "${a - 40} °C"
            0x0F -> "${a - 40} °C"
            0x11 -> "${(a * 100.0 / 255.0).let { "%.1f".format(it) }} %"
            0x0B -> "$a kPa"
            0x04 -> "${(a * 100.0 / 255.0).let { "%.1f".format(it) }} %"
            else -> "0x%02X".format(a)
        }
        return SensorReading(name(pid), value, response)
    }

    fun name(pid: Int): String = when (pid) {
        0x04 -> "Carga calculada"
        0x05 -> "Temperatura do líquido"
        0x0B -> "Pressão do coletor (MAP)"
        0x0C -> "Rotação do motor"
        0x0D -> "Velocidade"
        0x0F -> "Temperatura do ar admitido"
        0x11 -> "Posição da borboleta"
        else -> "PID %02X".format(pid)
    }

    fun decodeDtc(code: String): String {
        val systems = listOf("P", "C", "B", "U")
        val first = code.firstOrNull()?.digitToIntOrNull() ?: return "Código inválido"
        return "${systems.getOrElse(first) { "?" }}: código de diagnóstico ${code.uppercase()}"
    }
}
