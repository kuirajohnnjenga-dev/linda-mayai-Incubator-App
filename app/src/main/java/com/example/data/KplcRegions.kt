package com.example.data

data class KplcRegionInfo(
    val id: String,
    val name: String,
    val majorTowns: String,
    val officialUrl: String,
    val trackerUrl: String,
)

object KplcRegions {
    val all: List<KplcRegionInfo> = listOf(
        KplcRegionInfo(
            id = "nairobi",
            name = "Nairobi",
            majorTowns = "Nairobi CBD, Kasarani, Embakasi, Westlands, Kikuyu, Ruiru, Thika, Kitengela",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "central_rift",
            name = "Central Rift",
            majorTowns = "Nakuru, Naivasha, Gilgil, Kericho, Bomet, Narok, Nyahururu, Kabarnet",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "mt_kenya",
            name = "Mt. Kenya",
            majorTowns = "Nyeri, Murang'a, Embu, Meru, Kirinyaga, Nanyuki, Isiolo, Chuka",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "coast",
            name = "Coast",
            majorTowns = "Mombasa, Kilifi, Malindi, Kwale, Diani, Voi, Lamu, Mariakani",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "western",
            name = "Western",
            majorTowns = "Kisumu, Kakamega, Bungoma, Busia, Siaya, Vihiga, Mumias, Webuye",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "north_rift",
            name = "North Rift",
            majorTowns = "Eldoret, Kitale, Kapsabet, Iten, Kapenguria, Lodwar, Turbo",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "south_nyanza",
            name = "South Nyanza",
            majorTowns = "Kisii, Homa Bay, Migori, Nyamira, Kendu Bay, Kehancha, Oyugis",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
        KplcRegionInfo(
            id = "north_eastern",
            name = "North Eastern",
            majorTowns = "Machakos, Makueni, Kitui, Garissa, Mwingi, Wote, Matuu",
            officialUrl = "https://www.kplc.co.ke/category/view/50/planned-power-interruptions",
            trackerUrl = "https://kplc.project.co.ke/",
        ),
    )

    fun byName(name: String): KplcRegionInfo =
        all.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: all.first()

    fun matchFromLocation(locationText: String): KplcRegionInfo? {
        val q = locationText.trim().lowercase()
        if (q.isBlank()) return null
        return all.firstOrNull { region ->
            region.name.lowercase().contains(q) || region.majorTowns.lowercase().contains(q)
        }
    }
}
