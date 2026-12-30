package com.example.data

/**
 * Canonical market categories shared across Android UI, Room cache, Firestore rules,
 * and Django indexing (`db_index=True`).
 *
 * Includes [INCUBATOR] so both farmers (used/upgrade units) and VoltGo Official
 * can post incubators directly to the Market tab.
 */
data class MarketCategoryDef(
    val code: String,
    val labelEn: String,
    val labelSw: String,
    val titleHintEn: String,
    val titleHintSw: String,
    val defaultUnit: String,
)

object MarketCategoryCatalog {
    const val INCUBATOR = "INCUBATOR"
    const val CHICKS = "CHICKS"
    const val EGGS = "EGGS"
    const val BIRDS = "BIRDS"
    const val DRINKERS_FEEDERS = "DRINKERS_FEEDERS"
    const val FEED = "FEED"
    const val EQUIPMENT = "EQUIPMENT"
    const val PRODUCE = "PRODUCE"

    val ALL: List<MarketCategoryDef> = listOf(
        MarketCategoryDef(
            code = INCUBATOR,
            labelEn = "Incubators",
            labelSw = "Mashine",
            titleHintEn = "e.g. 528 Egg Dual-Power Incubator",
            titleHintSw = "mf. Mashine ya Kutotolea mayai 528",
            defaultUnit = "unit",
        ),
        MarketCategoryDef(
            code = CHICKS,
            labelEn = "Chicks",
            labelSw = "Vifaranga",
            titleHintEn = "e.g. Day-old Kenbro chicks",
            titleHintSw = "mf. Vifaranga wa Kenbro siku 1",
            defaultUnit = "chick",
        ),
        MarketCategoryDef(
            code = EGGS,
            labelEn = "Fertile Eggs",
            labelSw = "Mayai ya Kutotolea",
            titleHintEn = "e.g. Kuroiler fertile eggs",
            titleHintSw = "mf. Mayai ya Kuroiler",
            defaultUnit = "tray",
        ),
        MarketCategoryDef(
            code = DRINKERS_FEEDERS,
            labelEn = "Drinkers & Feeders",
            labelSw = "Maji & Chakula",
            titleHintEn = "e.g. 5L Poultry Drinker / 3kg Feeder",
            titleHintSw = "mf. Chombo cha maji lita 5",
            defaultUnit = "piece",
        ),
        MarketCategoryDef(
            code = FEED,
            labelEn = "Feeds",
            labelSw = "Chakula cha Kuku",
            titleHintEn = "e.g. Chick mash 50kg bag",
            titleHintSw = "mf. Chakula cha vifaranga 50kg",
            defaultUnit = "bag",
        ),
        MarketCategoryDef(
            code = BIRDS,
            labelEn = "Birds",
            labelSw = "Kuku / Ndege",
            titleHintEn = "e.g. Mature Kienyeji hens",
            titleHintSw = "mf. Kuku wa Kienyeji wakubwa",
            defaultUnit = "bird",
        ),
        MarketCategoryDef(
            code = EQUIPMENT,
            labelEn = "Poultry Gear",
            labelSw = "Vifaa vya Ufugaji",
            titleHintEn = "e.g. Brooder lamp / crate",
            titleHintSw = "mf. Taa ya joto / kreti",
            defaultUnit = "piece",
        ),
        MarketCategoryDef(
            code = PRODUCE,
            labelEn = "Produce",
            labelSw = "Mazao",
            titleHintEn = "e.g. Fresh table eggs",
            titleHintSw = "mf. Mayai ya kula",
            defaultUnit = "tray",
        ),
    )

    val VALID_CODES: Set<String> = ALL.map { it.code }.toSet()

    fun byCode(code: String): MarketCategoryDef? {
        val normalized = code.trim().uppercase()
        return ALL.firstOrNull { it.code == normalized }
    }

    fun normalize(raw: String): String? {
        val upper = raw.trim().uppercase()
        return when {
            upper in VALID_CODES -> upper
            upper == "INCUBATORS" || upper.contains("INCUBAT") || upper.contains("HATCHER") -> INCUBATOR
            upper.contains("CHICK") -> CHICKS
            upper.contains("EGG") -> EGGS
            upper.contains("DRINKER") || upper.contains("FEEDER") ||
                upper.contains("NIPPLE") || upper.contains("TROUGH") -> DRINKERS_FEEDERS
            upper.contains("FEED") || upper.contains("MASH") || upper.contains("PELLET") -> FEED
            upper.contains("BIRD") || upper.contains("HEN") || upper.contains("POULTRY") -> BIRDS
            upper.contains("EQUIP") || upper.contains("GEAR") || upper.contains("BROODER") -> EQUIPMENT
            upper.contains("PRODUCE") -> PRODUCE
            else -> null
        }
    }

    fun label(code: String, isSw: Boolean): String {
        val match = byCode(code) ?: return code
        return if (isSw) match.labelSw else match.labelEn
    }
}
