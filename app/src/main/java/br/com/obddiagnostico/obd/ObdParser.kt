package br.com.obddiagnostico.obd

data class SensorReading(val label: String, val value: String, val raw: String)

object ObdParser {
    /**
     * ELM327 may return bytes separated by spaces or compact (ATS0).
     * Locate the exact 41 + PID response marker before parsing payload bytes,
     * so words such as SEARCHING or NO DATA cannot be mistaken for hex data.
     */
    private fun payloadFor(pid: Int, response: String): List<Int> {
        val hex = response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
        val marker = "41%02X".format(pid)
        val start = hex.indexOf(marker)
        if (start < 0) return emptyList()
        val payloadHex = hex.substring(start + marker.length)
        return payloadHex.chunked(2).takeWhile { it.length == 2 }
            .mapNotNull { it.toIntOrNull(16) }
    }

    fun parsePid(pid: Int, response: String): SensorReading {
        val payload = payloadFor(pid, response)
        val a = payload.getOrNull(0) ?: return SensorReading(name(pid), "Sem resposta", response)
        val b = payload.getOrNull(1) ?: 0
        val value = when (pid) {
            0x04 -> "${"%.1f".format(a * 100.0 / 255.0)} %"
            0x05, 0x0F -> "${a - 40} °C"
            0x0B -> "$a kPa"
            0x0C -> "${"%.0f".format((a * 256 + b) / 4.0)} rpm"
            0x0D -> "$a km/h"
            0x11 -> "${"%.1f".format(a * 100.0 / 255.0)} %"
            else -> "0x%02X".format(a)
        }
        return SensorReading(name(pid), value, response)
    }

    fun supportedPids(response: String, basePid: Int): Set<Int> {
        val data = payloadFor(0x00, response)
        if (data.size < 4) return emptySet()
        return buildSet {
            data.take(4).forEachIndexed { byteIndex, value ->
                for (bit in 0..7) {
                    if ((value and (1 shl (7 - bit))) != 0) add(basePid + byteIndex * 8 + bit + 1)
                }
            }
        }
    }

    fun parseDtcResponse(response: String): List<String> {
        val hex = response.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
        val marker = hex.indexOf("43")
        if (marker < 0) return emptyList()
        val bytes = hex.substring(marker + 2).chunked(2).takeWhile { it.length == 2 }
            .mapNotNull { it.toIntOrNull(16) }
        return bytes.chunked(2).filter { it.size == 2 && (it[0] != 0 || it[1] != 0) }.map { pair ->
            val a = pair[0]
            val b = pair[1]
            val type = listOf("P", "C", "B", "U")[(a shr 6) and 0x03]
            val digit1 = (a shr 4) and 0x03
            val digit2 = a and 0x0F
            val digit3 = (b shr 4) and 0x0F
            val digit4 = b and 0x0F
            "$type$digit1${digit2.toString(16).uppercase()}${digit3.toString(16).uppercase()}${digit4.toString(16).uppercase()}"
        }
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
}
