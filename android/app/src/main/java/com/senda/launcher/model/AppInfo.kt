package com.senda.launcher.model

enum class AppCategory(val labelEs: String) {
    COMUNICACION("Comunicación"),
    PRODUCTIVIDAD("Productividad"),
    FINANZAS("Finanzas"),
    MULTIMEDIA("Multimedia"),
    VIAJES("Viajes"),
    SALUD("Salud"),
    SOCIAL("Social"),
    COMPRAS("Compras"),
    UTILIDADES("Utilidades"),
    JUEGOS("Juegos"),
    SISTEMA("Sistema")
}

data class InstalledApp(
    val label: String,
    val packageName: String,
    val category: AppCategory,
    val matchReason: String,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false
)
