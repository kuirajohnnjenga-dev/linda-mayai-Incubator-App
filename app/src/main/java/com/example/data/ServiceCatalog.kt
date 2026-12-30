package com.example.data

enum class ServiceCategory(val code: String, val labelEn: String, val labelSw: String) {
    INCUBATOR("INCUBATOR", "Incubators", "Mashine"),
    SPARE_PART("SPARE_PART", "Spare Parts", "Vipuri"),
    DRINKERS_FEEDERS("DRINKERS_FEEDERS", "Drinkers & Feeders", "Maji & Chakula"),
    FEEDS("FEEDS", "Feeds", "Chakula cha Kuku"),
    POULTRY_EQUIPMENT("POULTRY_EQUIPMENT", "Poultry Gear", "Vifaa vya Kuku"),
    BACKUP_POWER("BACKUP_POWER", "Power & Solar", "Umeme & Sola"),
    EGGS("EGGS", "Eggs", "Mayai"),
    TECHNICIAN("TECHNICIAN", "Technician", "Fundi"),
    ;

    companion object {
        /**
         * Flexibly maps Django `hatch` app product categories/tags into UI categories.
         */
        fun fromCode(code: String): ServiceCategory {
            val normalized = code.trim().uppercase()
            entries.firstOrNull { it.code.equals(normalized, ignoreCase = true) }?.let { return it }
            return when {
                normalized.contains("SOLAR") || normalized.contains("POWER") ||
                    normalized.contains("BACKUP") || normalized.contains("INVERTER") ||
                    normalized.contains("BATTERY") || normalized.contains("STABILIZER") ||
                    normalized.contains("GENERATOR") -> BACKUP_POWER
                normalized.contains("INCUBATOR") || normalized.contains("MACHINE") ||
                    normalized.contains("HATCHER") -> INCUBATOR
                normalized.contains("DRINKER") || normalized.contains("FEEDER") ||
                    normalized.contains("NIPPLE") || normalized.contains("TROUGH") -> DRINKERS_FEEDERS
                normalized.contains("FEED") || normalized.contains("MASH") ||
                    normalized.contains("PELLET") || normalized.contains("CONCENTRATE") -> FEEDS
                normalized.contains("BROODER") || normalized.contains("POULTRY") ||
                    normalized.contains("EQUIP") || normalized.contains("CRATE") ||
                    normalized.contains("GEAR") -> POULTRY_EQUIPMENT
                normalized.contains("EGG") || normalized.contains("YAI") -> EGGS
                normalized.contains("TECH") || normalized.contains("FUNDI") ||
                    normalized.contains("SERVICE") || normalized.contains("CALIBR") -> TECHNICIAN
                else -> SPARE_PART
            }
        }
    }
}

/**
 * Thin-node domain model for products & services fetched dynamically
 * from the Django `hatch` shop backend (`GET /api/v1/products`), mirrored in Firestore
 * and cached in Room. No product names or prices are hardcoded inside the APK.
 */
data class ServiceCatalogItem(
    val id: String,
    val category: ServiceCategory,
    val name: String,
    val swName: String,
    val description: String,
    val unitLabel: String,
    val priceKsh: Int,
    val stockQty: Int = 0,
    val isActive: Boolean = true,
    val imageUrl: String = "",
)

object AdminAccess {
    const val PRIMARY_ADMIN_EMAIL = "kuirajohnnjenga@gmail.com"

    fun isAdminEmail(email: String?): Boolean {
        return email?.trim()?.lowercase() == PRIMARY_ADMIN_EMAIL
    }
}
