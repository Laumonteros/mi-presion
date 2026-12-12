package com.mipresion.app.domain.model

enum class BloodPressureCategory(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NORMAL(
        label = "Normal",
        shortLabel = "Normal",
        description = "Dentro del rango habitual configurado."
    ),
    HIGH(
        label = "Alta / Precaución",
        shortLabel = "Precaución",
        description = "Por encima de lo normal. Conviene controlar y comentar con su médico."
    ),
    DANGER(
        label = "Peligrosa / Alerta",
        shortLabel = "Alerta",
        description = "Valor muy elevado. Repose unos minutos, repita la toma y consulte atención médica."
    )
}
