package br.com.obddiagnostico.obd

data class VehicleProfile(
    val id: String,
    val name: String,
    val idleAcOffMin: Double? = null,
    val idleAcOffMax: Double? = null,
    val idleAcOnMin: Double? = null,
    val idleAcOnMax: Double? = null,
    val source: String
)

data class ReferenceAssessment(
    val status: String,
    val detail: String,
    val isWithinRange: Boolean? = null
)

object VehicleProfiles {
    val all = listOf(
        VehicleProfile(
            id = "generic",
            name = "Outro veículo / não identificado",
            source = "Sem ficha técnica específica cadastrada. O aplicativo não deve presumir limites de outro motor."
        ),
        VehicleProfile(
            id = "fiat_grand_siena_14_2018",
            name = "Fiat Grand Siena 1.4 8V Flex (2018)",
            idleAcOffMin = 790.0,
            idleAcOffMax = 890.0,
            idleAcOnMin = 850.0,
            idleAcOnMax = 950.0,
            source = "Manual oficial Fiat Grand Siena 2019, seção MOTOR: marcha lenta 840 ± 50 rpm com ar-condicionado desligado e 900 ± 50 rpm com ar-condicionado ligado. Aplicado ao perfil 1.4 8V Flex."
        )
    )

    fun assess(
        pid: Int,
        value: Double?,
        profile: VehicleProfile,
        acOn: Boolean,
        engineWarm: Boolean,
        stationary: Boolean
    ): ReferenceAssessment? {
        if (pid != 0x0C) return null
        if (value == null) return ReferenceAssessment("Sem leitura válida", "A ECU não forneceu um valor numérico para comparação.")
        val min = if (acOn) profile.idleAcOnMin else profile.idleAcOffMin
        val max = if (acOn) profile.idleAcOnMax else profile.idleAcOffMax
        if (min == null || max == null) {
            return ReferenceAssessment("Referência não cadastrada", "Não há faixa específica validada para este veículo. O valor será exibido sem classificação para evitar um diagnóstico incorreto.")
        }
        if (!stationary) {
            return ReferenceAssessment("Condição inadequada para comparação", "A faixa de marcha lenta só pode ser avaliada com o veículo parado, em ponto morto (ou P, quando aplicável).")
        }
        if (!engineWarm) {
            return ReferenceAssessment("Aguardando motor aquecido", "A especificação de marcha lenta deve ser conferida com o motor em temperatura normal de funcionamento. Marque essa condição somente depois do aquecimento.")
        }
        val condition = if (acOn) "ar-condicionado ligado" else "ar-condicionado desligado"
        val band = "${min.toInt()}–${max.toInt()} rpm ($condition)"
        return when {
            value < min -> ReferenceAssessment("Abaixo da referência", "Leitura: ${value.toInt()} rpm. Referência: $band. Verifique novamente em condição estável; uma leitura isolada não identifica a causa.", false)
            value > max -> ReferenceAssessment("Acima da referência", "Leitura: ${value.toInt()} rpm. Referência: $band. Verifique novamente em condição estável; uma leitura isolada não identifica a causa.", false)
            else -> ReferenceAssessment("Dentro da referência", "Leitura: ${value.toInt()} rpm. Faixa documentada: $band.", true)
        }
    }
}
