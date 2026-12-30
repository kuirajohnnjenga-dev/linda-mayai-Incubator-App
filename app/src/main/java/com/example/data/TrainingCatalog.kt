package com.example.data

import com.example.R

data class TrainingModule(
    val id: String,
    val stageTag: String,
    val title: String,
    val durationLabel: String,
    val summary: String,
    val thumbnailRes: Int,
    val videoUrl: String,
    val checklistSteps: List<String>,
)

object TrainingCatalog {
    val modules: List<TrainingModule> = listOf(
        TrainingModule(
            id = "mod_prep",
            stageTag = "STAGE 1 • DAY 0",
            title = "Egg Selection & Machine Setup",
            durationLabel = "4:20",
            summary = "Choose fertile clean eggs, calibrate temperature to 37.5°C, and stabilize humidity 6 hours before setting.",
            thumbnailRes = R.drawable.img_incubator_machine,
            videoUrl = "https://www.youtube.com/results?search_query=egg+incubator+setup+temperature+humidity",
            checklistSteps = listOf(
                "Pick medium-sized eggs under 7 days old with smooth, crack-free shells.",
                "Wipe loose dirt with a dry cloth — never soak fertile eggs in cold water.",
                "Disinfect incubator trays and warm the cabinet for 4–6 hours before loading.",
                "Place eggs narrow-end down so the air cell stays oriented upward.",
            ),
        ),
        TrainingModule(
            id = "mod_candle",
            stageTag = "STAGE 2 • DAY 7 & 14",
            title = "Egg Candling Mastery",
            durationLabel = "3:45",
            summary = "Spot strong blood vessels, remove clear infertile eggs early, and prevent rotten shell bacteria.",
            thumbnailRes = R.drawable.img_candling_training,
            videoUrl = "https://www.youtube.com/results?search_query=how+to+candle+chicken+eggs+day+7+day+14",
            checklistSteps = listOf(
                "Candle in a dark room using a bright LED egg candler held at the blunt end.",
                "Healthy Day 7 eggs show a dark spot with spider-web red blood vessels.",
                "Remove glowing clear eggs (infertile) and eggs with a static red blood ring.",
                "Work quickly so trays do not stay outside the incubator longer than 10 minutes.",
            ),
        ),
        TrainingModule(
            id = "mod_lockdown",
            stageTag = "STAGE 3 • DAY 18",
            title = "Lockdown & High-Humidity Prep",
            durationLabel = "5:10",
            summary = "Stop turning safely, boost humidity to 70%, and avoid shrink-wrapping chicks during pipping.",
            thumbnailRes = R.drawable.img_farm_hero,
            videoUrl = "https://www.youtube.com/results?search_query=incubator+lockdown+day+18+humidity+guide",
            checklistSteps = listOf(
                "Turn OFF the automatic egg turner motor and remove roller dividers.",
                "Fill both water channels with warm water to raise humidity to 68–72%.",
                "Lay eggs flat on clean hatching baskets with non-slip mesh.",
                "Keep the incubator door strictly closed once the first shell pip appears.",
            ),
        ),
        TrainingModule(
            id = "mod_hatch",
            stageTag = "STAGE 4 • DAY 21",
            title = "Hatching & Brooder Transition",
            durationLabel = "4:55",
            summary = "Care for wet chicks, pre-warm the brooder to 35°C, and give glucose water for strong first-week survival.",
            thumbnailRes = R.drawable.img_chicks_hatching,
            videoUrl = "https://www.youtube.com/results?search_query=newly+hatched+chicks+brooder+care+kenya",
            checklistSteps = listOf(
                "Wait until chicks are fluffy and dry before opening the door (12–24 hrs).",
                "Pre-heat the brooder ring to 35°C with clean dry wood shavings.",
                "Offer lukewarm clean water with glucose/electrolytes before starter mash.",
                "Check vent pasting and chick spacing under the brooder heat source.",
            ),
        ),
        TrainingModule(
            id = "mod_outage",
            stageTag = "EMERGENCY • POWER",
            title = "Surviving Power Outages",
            durationLabel = "3:30",
            summary = "Step-by-step thermal backup protocol using solar batteries, hot water bottles, and insulation blankets.",
            thumbnailRes = R.drawable.img_incubator_machine,
            videoUrl = "https://www.youtube.com/results?search_query=egg+incubator+power+outage+backup+tips",
            checklistSteps = listOf(
                "Keep the incubator door shut immediately — insulated boxes hold heat 2–3 hrs.",
                "Switch to your 12V solar/inverter battery backup before temp drops below 35°C.",
                "Wrap warm (not boiling) water bottles in towels beside trays if no battery is available.",
                "Log the outage duration so you can expect hatching 6–18 hours later than scheduled.",
            ),
        ),
    )
}
