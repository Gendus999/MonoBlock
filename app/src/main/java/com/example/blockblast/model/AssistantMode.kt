package com.example.blockblast.model

enum class AssistantMode(
    val title: String,
    val description: String,
    val prefKey: String
) {
    LOT(
        title = "Lot",
        description = "High assistance – actively picks pieces to complete lines and combos.",
        prefKey = "HIGH_SCORE_LOT"
    ),
    MEDIUM(
        title = "Medium",
        description = "Balanced assistance – often suggests pieces to help clear the board.",
        prefKey = "HIGH_SCORE_MEDIUM"
    ),
    LOW(
        title = "Low",
        description = "Light assistance – occasionally offers a helpful shape.",
        prefKey = "HIGH_SCORE_LOW"
    ),
    OFF(
        title = "Off",
        description = "Disabled – pure random piece generation with no assistance.",
        prefKey = "HIGH_SCORE_OFF"
    );

    companion object {
        val ALL_MODES_ORDERED: List<AssistantMode> = listOf(LOT, MEDIUM, LOW, OFF)

        fun fromString(value: String?): AssistantMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OFF
        }
    }
}
