package com.example.blockblast.model

const val GRID_SIZE = 8
const val COIN_SCORE_INTERVAL = 10_000
const val REVIVE_COIN_COST = 5
const val DEFAULT_GRID_BORDER_OPACITY = 93 // Matches existing 0xEEFFFFFF cell outline (~93%)

data class FloatingAlert(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val bonusPoints: Int
)

data class GameState(
    val grid: List<List<Int>> = List(GRID_SIZE) { List(GRID_SIZE) { 0 } },
    val candidatePieces: List<BlockPiece?> = BlockPiece.generatePieceSet(),
    val score: Int = 0,
    val highScore: Int = 0,
    val coins: Int = 0,
    val lastCoinMilestone: Int = 0,
    val assistantMode: AssistantMode = AssistantMode.OFF,
    val highScoresByMode: Map<AssistantMode, Int> = mapOf(
        AssistantMode.LOT to 0,
        AssistantMode.MEDIUM to 0,
        AssistantMode.LOW to 0,
        AssistantMode.OFF to 0
    ),
    val comboStreak: Int = 0,
    val isGameOver: Boolean = false,
    val blastingCells: Set<Pair<Int, Int>> = emptySet(),
    val floatingAlert: FloatingAlert? = null,
    val selectedPieceIndex: Int? = null,
    val isExtraordinaryEnabled: Boolean = false,
    val isWhiteBorderEnabled: Boolean = true,
    val isPuzzleBorderEnabled: Boolean = false,
    val isGridBorderEnabled: Boolean = true,
    val gridBorderOpacity: Int = DEFAULT_GRID_BORDER_OPACITY,
    val showBestScore: Boolean = true,
    val isHapticsEnabled: Boolean = true
)
