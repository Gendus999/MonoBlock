package com.example.blockblast.logic

import android.app.Application
import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blockblast.audio.GameHaptics
import com.example.blockblast.model.AssistantMode
import com.example.blockblast.model.BlockPiece
import com.example.blockblast.model.COIN_SCORE_INTERVAL
import com.example.blockblast.model.DEFAULT_GRID_BORDER_OPACITY
import com.example.blockblast.model.FloatingAlert
import com.example.blockblast.model.GRID_SIZE
import com.example.blockblast.model.GameState
import com.example.blockblast.model.REVIVE_COIN_COST
import com.example.blockblast.update.AppUpdateInfo
import com.example.blockblast.update.AppUpdateManager
import com.example.blockblast.update.UpdateUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DragState(
    val pieceIndex: Int? = null,
    val piece: BlockPiece? = null,
    val dragOffset: Offset = Offset.Zero,
    val targetCell: Pair<Int, Int>? = null,
    val isValidPlacement: Boolean = false
)

class BlockBlastViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("block_blast_prefs", Context.MODE_PRIVATE)
    val haptics = GameHaptics(application)
    private val updateManager = AppUpdateManager(application)

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _dragState = MutableStateFlow(DragState())
    val dragState: StateFlow<DragState> = _dragState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private var downloadJob: Job? = null

    init {
        val legacyHigh = prefs.getInt("HIGH_SCORE", 0)
        val scoreLot = prefs.getInt(AssistantMode.LOT.prefKey, 0)
        val scoreMedium = prefs.getInt(AssistantMode.MEDIUM.prefKey, 0)
        val scoreLow = prefs.getInt(AssistantMode.LOW.prefKey, 0)
        val scoreOff = prefs.getInt(AssistantMode.OFF.prefKey, legacyHigh)

        val scoresMap = mapOf(
            AssistantMode.LOT to scoreLot,
            AssistantMode.MEDIUM to scoreMedium,
            AssistantMode.LOW to scoreLow,
            AssistantMode.OFF to scoreOff
        )

        val savedModeStr = prefs.getString("ASSISTANT_MODE", AssistantMode.OFF.name)
        val savedAssistantMode = AssistantMode.fromString(savedModeStr)

        val savedCoins = prefs.getInt("COINS", 0).coerceAtLeast(0)
        val savedExtraordinary = prefs.getBoolean("EXTRAORDINARY_BLOCKS", false)
        val savedWhiteBorder = prefs.getBoolean("WHITE_BORDER", true)
        val savedPuzzleBorder = prefs.getBoolean("PUZZLE_BORDER", false)
        val savedGridBorder = prefs.getBoolean("GRID_BORDER", true)
        val savedGridBorderOpacity = if (prefs.contains("GRID_BORDER_OPACITY")) {
            prefs.getInt("GRID_BORDER_OPACITY", DEFAULT_GRID_BORDER_OPACITY).coerceIn(0, 100)
        } else {
            if (savedGridBorder) DEFAULT_GRID_BORDER_OPACITY else 0
        }
        val savedShowBestScore = prefs.getBoolean("SHOW_BEST_SCORE", true)
        val savedHaptics = prefs.getBoolean("HAPTICS_ENABLED", true)
        haptics.isHapticsEnabled = savedHaptics

        val currentHigh = scoresMap[savedAssistantMode] ?: 0

        _gameState.update {
            val emptyGrid = List(GRID_SIZE) { List(GRID_SIZE) { 0 } }
            it.copy(
                highScore = currentHigh,
                coins = savedCoins,
                lastCoinMilestone = 0,
                assistantMode = savedAssistantMode,
                highScoresByMode = scoresMap,
                isExtraordinaryEnabled = savedExtraordinary,
                isWhiteBorderEnabled = savedWhiteBorder,
                isPuzzleBorderEnabled = savedPuzzleBorder,
                isGridBorderEnabled = savedGridBorderOpacity > 0,
                gridBorderOpacity = savedGridBorderOpacity,
                showBestScore = savedShowBestScore,
                isHapticsEnabled = savedHaptics,
                candidatePieces = BlockPiece.generateAssistedPieceSet(
                    grid = emptyGrid,
                    assistantMode = savedAssistantMode,
                    allowExtraordinary = savedExtraordinary
                )
            )
        }
    }

    fun canPlace(piece: BlockPiece, atRow: Int, atCol: Int, grid: List<List<Int>>): Boolean {
        for (r in 0 until piece.height) {
            for (c in 0 until piece.width) {
                if (piece.matrix[r][c]) {
                    val targetR = atRow + r
                    val targetC = atCol + c
                    if (targetR !in 0 until GRID_SIZE || targetC !in 0 until GRID_SIZE) {
                        return false
                    }
                    if (grid[targetR][targetC] != 0) {
                        return false
                    }
                }
            }
        }
        return true
    }

    fun canPieceFitAnywhere(piece: BlockPiece, grid: List<List<Int>>): Boolean {
        for (r in 0..(GRID_SIZE - piece.height)) {
            for (c in 0..(GRID_SIZE - piece.width)) {
                if (canPlace(piece, r, c, grid)) {
                    return true
                }
            }
        }
        return false
    }

    private fun checkGameOver(pieces: List<BlockPiece?>, grid: List<List<Int>>): Boolean {
        val activePieces = pieces.filterNotNull()
        if (activePieces.isEmpty()) return false
        return activePieces.none { piece -> canPieceFitAnywhere(piece, grid) }
    }

    fun startDrag(index: Int, touchPos: Offset) {
        val state = _gameState.value
        if (state.isGameOver || state.blastingCells.isNotEmpty()) return
        val piece = state.candidatePieces.getOrNull(index) ?: return

        haptics.piecePickup()
        _dragState.value = DragState(
            pieceIndex = index,
            piece = piece,
            dragOffset = touchPos,
            targetCell = null,
            isValidPlacement = false
        )
        // clear selected piece if tap mode was active
        _gameState.update { it.copy(selectedPieceIndex = null) }
    }

    fun updateDrag(touchPos: Offset, boardBounds: Rect, cellSizePx: Float, liftOffsetPx: Float) {
        val currentDrag = _dragState.value
        val piece = currentDrag.piece ?: return
        val pieceIndex = currentDrag.pieceIndex ?: return

        val spacing = 3.5f
        val step = cellSizePx + spacing

        val pieceWidthPx = piece.width * cellSizePx + (piece.width - 1) * spacing
        val pieceHeightPx = piece.height * cellSizePx + (piece.height - 1) * spacing

        // Exact anchor matching DraggingPieceOverlay
        val pieceTopLeftX = touchPos.x - pieceWidthPx / 2f
        val pieceTopLeftY = touchPos.y - liftOffsetPx - pieceHeightPx / 2f

        val relX = pieceTopLeftX - boardBounds.left
        val relY = pieceTopLeftY - boardBounds.top

        val exactCol = if (step > 0) relX / step else 0f
        val exactRow = if (step > 0) relY / step else 0f

        val maxCol = (GRID_SIZE - piece.width).coerceAtLeast(0)
        val maxRow = (GRID_SIZE - piece.height).coerceAtLeast(0)

        // Strict board proximity check:
        // A piece is considered over the board ONLY if it's within 0.5 cells of the valid grid area.
        // It must NOT snap to the board when the user is touching near the tray or outside the board!
        val isOverBoard = exactCol >= -0.5f && exactCol <= (maxCol + 0.5f) &&
                          exactRow >= -0.5f && exactRow <= (maxRow + 0.5f)

        var resolvedTarget: Pair<Int, Int>? = null

        if (isOverBoard) {
            val grid = _gameState.value.grid

            val targetCol = Math.round(exactCol).coerceIn(0, maxCol)
            val targetRow = Math.round(exactRow).coerceIn(0, maxRow)

            val dCol = exactCol - targetCol
            val dRow = exactRow - targetRow
            val distSq = dCol * dCol + dRow * dRow

            // 1. Direct placement check at the cell the piece is hovered over
            if (distSq <= 0.50f && canPlace(piece, targetRow, targetCol, grid)) {
                resolvedTarget = Pair(targetRow, targetCol)
            } else {
                // 2. If direct cell is blocked or near a boundary, check the immediately adjacent neighbor
                // (strictly only 1 step away, never jumping across multiple cells)
                val prevTarget = currentDrag.targetCell
                if (prevTarget != null && canPlace(piece, prevTarget.first, prevTarget.second, grid)) {
                    val prevDCol = exactCol - prevTarget.second
                    val prevDRow = exactRow - prevTarget.first
                    val prevDistSq = prevDCol * prevDCol + prevDRow * prevDRow
                    // Apply slight hysteresis (stickiness) to current target to avoid flickering while holding
                    if (prevDistSq <= 0.60f) {
                        resolvedTarget = prevTarget
                    }
                }

                if (resolvedTarget == null) {
                    var minAltDist = Float.MAX_VALUE
                    val immediateDeltas = listOf(
                        Pair(0, 1), Pair(0, -1), Pair(1, 0), Pair(-1, 0)
                    )
                    for ((dr, dc) in immediateDeltas) {
                        val altR = targetRow + dr
                        val altC = targetCol + dc
                        if (altR in 0..maxRow && altC in 0..maxCol && canPlace(piece, altR, altC, grid)) {
                            val dR = exactRow - altR
                            val dC = exactCol - altC
                            val dSq = dR * dR + dC * dC
                            // Only consider if the piece is already at least 40% shifted towards that neighbor
                            if (dSq <= 0.38f && dSq < minAltDist) {
                                minAltDist = dSq
                                resolvedTarget = Pair(altR, altC)
                            }
                        }
                    }
                }
            }
        }

        _dragState.value = currentDrag.copy(
            dragOffset = touchPos,
            targetCell = resolvedTarget,
            isValidPlacement = resolvedTarget != null
        )
    }

    fun endDrag() {
        val currentDrag = _dragState.value
        val index = currentDrag.pieceIndex
        val target = currentDrag.targetCell

        if (index != null && target != null && currentDrag.isValidPlacement) {
            placePiece(index, target.first, target.second)
        }

        _dragState.value = DragState()
    }

    fun cancelDrag() {
        _dragState.value = DragState()
    }

    fun selectPieceForTap(index: Int) {
        val state = _gameState.value
        if (state.isGameOver || state.blastingCells.isNotEmpty()) return
        if (state.candidatePieces.getOrNull(index) == null) return

        haptics.piecePickup()
        _gameState.update {
            if (it.selectedPieceIndex == index) {
                it.copy(selectedPieceIndex = null)
            } else {
                it.copy(selectedPieceIndex = index)
            }
        }
    }

    fun onBoardCellClicked(row: Int, col: Int) {
        val state = _gameState.value
        if (state.isGameOver) return
        val selectedIdx = state.selectedPieceIndex ?: return
        val piece = state.candidatePieces.getOrNull(selectedIdx) ?: return

        val maxRow = (GRID_SIZE - piece.height).coerceAtLeast(0)
        val maxCol = (GRID_SIZE - piece.width).coerceAtLeast(0)

        // Try placing with tapped cell as center
        val centerRow = (row - piece.height / 2).coerceIn(0, maxRow)
        val centerCol = (col - piece.width / 2).coerceIn(0, maxCol)

        // Try placing with tapped cell as top-left
        val topLeftRow = row.coerceIn(0, maxRow)
        val topLeftCol = col.coerceIn(0, maxCol)

        val targetRow: Int
        val targetCol: Int

        if (canPlace(piece, centerRow, centerCol, state.grid)) {
            targetRow = centerRow
            targetCol = centerCol
        } else if (canPlace(piece, topLeftRow, topLeftCol, state.grid)) {
            targetRow = topLeftRow
            targetCol = topLeftCol
        } else {
            // Cannot place at the clicked position — do not jump to arbitrary locations!
            haptics.errorFeedback()
            return
        }

        placePiece(selectedIdx, targetRow, targetCol)
        _gameState.update { it.copy(selectedPieceIndex = null) }
    }

    fun placePiece(pieceIndex: Int, atRow: Int, atCol: Int) {
        val state = _gameState.value
        val piece = state.candidatePieces.getOrNull(pieceIndex) ?: return
        if (!canPlace(piece, atRow, atCol, state.grid)) return

        haptics.piecePlaced()

        // 1. Stamp piece onto the grid
        val updatedGrid = state.grid.map { it.toMutableList() }
        for (r in 0 until piece.height) {
            for (c in 0 until piece.width) {
                if (piece.matrix[r][c]) {
                    updatedGrid[atRow + r][atCol + c] = 1
                }
            }
        }

        val basePoints = piece.blockCount * 10
        var newScore = state.score + basePoints

        // 2. Identify full rows and columns
        val fullRows = mutableListOf<Int>()
        for (r in 0 until GRID_SIZE) {
            if (updatedGrid[r].all { it > 0 }) {
                fullRows.add(r)
            }
        }

        val fullCols = mutableListOf<Int>()
        for (c in 0 until GRID_SIZE) {
            if ((0 until GRID_SIZE).all { r -> updatedGrid[r][c] > 0 }) {
                fullCols.add(c)
            }
        }

        val totalLines = fullRows.size + fullCols.size

        // 3. Update candidate pieces (remove placed piece)
        val nextCandidates = state.candidatePieces.toMutableList()
        nextCandidates[pieceIndex] = null

        // Grid that new pieces will be generated against
        val effectiveGridForGeneration = if (totalLines > 0) {
            val cleared = updatedGrid.map { it.toMutableList() }
            for (r in fullRows) {
                for (c in 0 until GRID_SIZE) cleared[r][c] = 0
            }
            for (c in fullCols) {
                for (r in 0 until GRID_SIZE) cleared[r][c] = 0
            }
            cleared.map { it.toList() }
        } else {
            updatedGrid.map { it.toList() }
        }

        // If all 3 pieces are used, generate 3 new ones with assistant helper
        val allUsed = nextCandidates.all { it == null }
        val finalCandidates = if (allUsed) {
            BlockPiece.generateAssistedPieceSet(
                grid = effectiveGridForGeneration,
                assistantMode = state.assistantMode,
                allowExtraordinary = state.isExtraordinaryEnabled
            )
        } else {
            nextCandidates
        }

        val currentMode = state.assistantMode
        val currentModeHigh = state.highScoresByMode[currentMode] ?: 0
        val newHigh = maxOf(newScore, currentModeHigh)
        val updatedHighScores = if (newHigh > currentModeHigh) {
            prefs.edit().putInt(currentMode.prefKey, newHigh).apply()
            state.highScoresByMode + (currentMode to newHigh)
        } else {
            state.highScoresByMode
        }

        if (totalLines > 0) {
            // Lines completed!
            val newCombo = state.comboStreak + 1
            val linePoints = when (totalLines) {
                1 -> 100
                2 -> 300
                3 -> 600
                4 -> 1000
                else -> totalLines * 250
            }
            val comboBonus = if (newCombo > 1) (newCombo * 120) else 0
            val addedScore = linePoints + comboBonus
            newScore += addedScore

            val blastCoords = mutableSetOf<Pair<Int, Int>>()
            for (r in fullRows) {
                for (c in 0 until GRID_SIZE) {
                    blastCoords.add(Pair(r, c))
                }
            }
            for (c in fullCols) {
                for (r in 0 until GRID_SIZE) {
                    blastCoords.add(Pair(r, c))
                }
            }

            val alertText = when {
                totalLines >= 4 -> "SUPER BLAST!"
                totalLines >= 3 -> "TRIPLE BLAST!"
                totalLines == 2 -> "DOUBLE BLAST!"
                newCombo > 1 -> "COMBO x$newCombo!"
                else -> "BLAST!"
            }

            val postBlastHigh = maxOf(newScore, currentModeHigh)
            val finalHighScores = if (postBlastHigh > currentModeHigh) {
                prefs.edit().putInt(currentMode.prefKey, postBlastHigh).apply()
                updatedHighScores + (currentMode to postBlastHigh)
            } else {
                updatedHighScores
            }

            val newCoinMilestone = newScore / COIN_SCORE_INTERVAL
            val earnedCoins = (newCoinMilestone - state.lastCoinMilestone).coerceAtLeast(0)
            val updatedCoins = state.coins + earnedCoins
            if (earnedCoins > 0) {
                prefs.edit().putInt("COINS", updatedCoins).apply()
            }

            haptics.blastClear(totalLines)

            _gameState.value = state.copy(
                grid = updatedGrid.map { it.toList() },
                candidatePieces = finalCandidates,
                score = newScore,
                highScore = postBlastHigh,
                coins = updatedCoins,
                lastCoinMilestone = maxOf(state.lastCoinMilestone, newCoinMilestone),
                highScoresByMode = finalHighScores,
                comboStreak = newCombo,
                blastingCells = blastCoords,
                floatingAlert = null,
                selectedPieceIndex = null
            )

            // Snappy cell clearing for blast vanish animation
            viewModelScope.launch {
                delay(220)
                val clearedGrid = _gameState.value.grid.map { it.toMutableList() }
                for ((r, c) in blastCoords) {
                    clearedGrid[r][c] = 0
                }
                val finalGrid = clearedGrid.map { it.toList() }
                val gameOver = checkGameOver(finalCandidates, finalGrid)

                if (gameOver) {
                    haptics.gameOver()
                }

                _gameState.update {
                    it.copy(
                        grid = finalGrid,
                        blastingCells = emptySet(),
                        isGameOver = gameOver
                    )
                }

                // Clear floating alert after 1.2s
                delay(900)
                _gameState.update { it.copy(floatingAlert = null) }
            }
        } else {
            // No lines cleared
            val newCoinMilestone = newScore / COIN_SCORE_INTERVAL
            val earnedCoins = (newCoinMilestone - state.lastCoinMilestone).coerceAtLeast(0)
            val updatedCoins = state.coins + earnedCoins
            if (earnedCoins > 0) {
                prefs.edit().putInt("COINS", updatedCoins).apply()
            }

            val gameOver = checkGameOver(finalCandidates, updatedGrid.map { it.toList() })
            if (gameOver) {
                haptics.gameOver()
            }

            _gameState.value = state.copy(
                grid = updatedGrid.map { it.toList() },
                candidatePieces = finalCandidates,
                score = newScore,
                highScore = newHigh,
                coins = updatedCoins,
                lastCoinMilestone = maxOf(state.lastCoinMilestone, newCoinMilestone),
                highScoresByMode = updatedHighScores,
                comboStreak = 0,
                blastingCells = emptySet(),
                isGameOver = gameOver,
                selectedPieceIndex = null
            )
        }
    }

    fun reviveGame(): Boolean {
        val current = _gameState.value
        if (!current.isGameOver || current.coins < REVIVE_COIN_COST) return false

        val remainingCoins = current.coins - REVIVE_COIN_COST
        prefs.edit().putInt("COINS", remainingCoins).apply()
        haptics.blastClear(2)
        _dragState.value = DragState()

        val emptyGrid = List(GRID_SIZE) { List(GRID_SIZE) { 0 } }
        val keptCandidates = if (current.candidatePieces.all { it == null }) {
            BlockPiece.generateAssistedPieceSet(
                grid = emptyGrid,
                assistantMode = current.assistantMode,
                allowExtraordinary = current.isExtraordinaryEnabled
            )
        } else {
            current.candidatePieces
        }

        _gameState.update {
            it.copy(
                grid = emptyGrid,
                candidatePieces = keptCandidates,
                coins = remainingCoins,
                comboStreak = 0,
                isGameOver = false,
                blastingCells = emptySet(),
                floatingAlert = null,
                selectedPieceIndex = null
            )
        }
        return true
    }

    fun restartGame() {
        haptics.piecePickup()
        _dragState.value = DragState()
        val current = _gameState.value
        val emptyGrid = List(GRID_SIZE) { List(GRID_SIZE) { 0 } }
        val modeHigh = current.highScoresByMode[current.assistantMode] ?: 0
        _gameState.update {
            GameState(
                grid = emptyGrid,
                candidatePieces = BlockPiece.generateAssistedPieceSet(
                    grid = emptyGrid,
                    assistantMode = current.assistantMode,
                    allowExtraordinary = current.isExtraordinaryEnabled
                ),
                score = 0,
                highScore = modeHigh,
                coins = current.coins,
                lastCoinMilestone = 0,
                assistantMode = current.assistantMode,
                highScoresByMode = current.highScoresByMode,
                comboStreak = 0,
                isGameOver = false,
                blastingCells = emptySet(),
                floatingAlert = null,
                selectedPieceIndex = null,
                isExtraordinaryEnabled = current.isExtraordinaryEnabled,
                isWhiteBorderEnabled = current.isWhiteBorderEnabled,
                isPuzzleBorderEnabled = current.isPuzzleBorderEnabled,
                isGridBorderEnabled = current.isGridBorderEnabled,
                gridBorderOpacity = current.gridBorderOpacity,
                showBestScore = current.showBestScore,
                isHapticsEnabled = current.isHapticsEnabled
            )
        }
    }

    fun hasActiveGameProgress(state: GameState = _gameState.value): Boolean {
        return state.score > 0 || state.grid.any { row -> row.any { it > 0 } }
    }

    fun setAssistantMode(mode: AssistantMode, resetGame: Boolean = true) {
        val current = _gameState.value
        if (current.assistantMode == mode && !resetGame) return

        prefs.edit().putString("ASSISTANT_MODE", mode.name).apply()
        val modeHigh = current.highScoresByMode[mode] ?: 0

        if (resetGame) {
            _dragState.value = DragState()
            val emptyGrid = List(GRID_SIZE) { List(GRID_SIZE) { 0 } }
            _gameState.update {
                it.copy(
                    grid = emptyGrid,
                    candidatePieces = BlockPiece.generateAssistedPieceSet(
                        grid = emptyGrid,
                        assistantMode = mode,
                        allowExtraordinary = it.isExtraordinaryEnabled
                    ),
                    score = 0,
                    highScore = modeHigh,
                    lastCoinMilestone = 0,
                    assistantMode = mode,
                    comboStreak = 0,
                    isGameOver = false,
                    blastingCells = emptySet(),
                    floatingAlert = null,
                    selectedPieceIndex = null
                )
            }
        } else {
            _gameState.update {
                it.copy(
                    assistantMode = mode,
                    highScore = modeHigh
                )
            }
        }
    }

    fun toggleExtraordinaryBlocks() {
        val current = _gameState.value.isExtraordinaryEnabled
        val newMode = !current
        prefs.edit().putBoolean("EXTRAORDINARY_BLOCKS", newMode).apply()
        _gameState.update { it.copy(isExtraordinaryEnabled = newMode) }
    }

    fun toggleWhiteBorder() {
        val current = _gameState.value.isWhiteBorderEnabled
        val newMode = !current
        prefs.edit().putBoolean("WHITE_BORDER", newMode).apply()
        _gameState.update { it.copy(isWhiteBorderEnabled = newMode) }
    }

    fun togglePuzzleBorder() {
        val current = _gameState.value.isPuzzleBorderEnabled
        val newMode = !current
        prefs.edit().putBoolean("PUZZLE_BORDER", newMode).apply()
        _gameState.update { it.copy(isPuzzleBorderEnabled = newMode) }
    }

    fun toggleGridBorder() {
        val currentOpacity = _gameState.value.gridBorderOpacity
        val nextOpacity = if (currentOpacity > 0) 0 else DEFAULT_GRID_BORDER_OPACITY
        setGridBorderOpacity(nextOpacity)
    }

    fun setGridBorderOpacity(opacity: Int) {
        val clamped = opacity.coerceIn(0, 100)
        prefs.edit()
            .putInt("GRID_BORDER_OPACITY", clamped)
            .putBoolean("GRID_BORDER", clamped > 0)
            .apply()
        _gameState.update {
            it.copy(
                gridBorderOpacity = clamped,
                isGridBorderEnabled = clamped > 0
            )
        }
    }

    fun toggleShowBestScore() {
        val next = !_gameState.value.showBestScore
        prefs.edit().putBoolean("SHOW_BEST_SCORE", next).apply()
        _gameState.update { it.copy(showBestScore = next) }
    }

    fun toggleHaptics() {
        val newMode = !_gameState.value.isHapticsEnabled
        prefs.edit().putBoolean("HAPTICS_ENABLED", newMode).apply()
        haptics.isHapticsEnabled = newMode
        _gameState.update { it.copy(isHapticsEnabled = newMode) }
    }

    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking || _updateState.value is UpdateUiState.Downloading) {
            return
        }
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            val result = updateManager.checkForUpdate()
            result.fold(
                onSuccess = { info ->
                    if (info != null) {
                        haptics.piecePickup()
                        _updateState.value = UpdateUiState.UpdateAvailable(info)
                    } else {
                        _updateState.value = UpdateUiState.UpToDate
                    }
                },
                onFailure = { error ->
                    haptics.errorFeedback()
                    _updateState.value = UpdateUiState.Error(
                        message = error.message ?: "Could not check for updates."
                    )
                }
            )
        }
    }

    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        if (_updateState.value is UpdateUiState.Downloading) return
        downloadJob?.cancel()
        _updateState.value = UpdateUiState.Downloading(info = info, progressPercent = 0)

        downloadJob = viewModelScope.launch {
            val result = updateManager.downloadUpdate(info) { progress ->
                _updateState.value = UpdateUiState.Downloading(info = info, progressPercent = progress)
            }
            result.fold(
                onSuccess = { apkFile ->
                    if (!updateManager.canInstallPackages()) {
                        _updateState.value = UpdateUiState.PermissionNeeded(info, apkFile)
                    } else {
                        _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
                        if (!updateManager.launchApkInstaller(apkFile)) {
                            _updateState.value = UpdateUiState.Error(
                                message = "Could not open the Android installer.",
                                retryInfo = info
                            )
                        }
                    }
                },
                onFailure = { error ->
                    if (error.message == "Download cancelled.") {
                        _updateState.value = UpdateUiState.UpdateAvailable(info)
                    } else {
                        haptics.errorFeedback()
                        _updateState.value = UpdateUiState.Error(
                            message = error.message ?: "Download failed.",
                            retryInfo = info
                        )
                    }
                }
            )
        }
    }

    fun cancelUpdateDownload() {
        updateManager.cancelDownload()
        downloadJob?.cancel()
        downloadJob = null
        val current = _updateState.value
        if (current is UpdateUiState.Downloading) {
            _updateState.value = UpdateUiState.UpdateAvailable(current.info)
        }
    }

    fun openInstallPermissionSettings() {
        updateManager.openInstallPermissionSettings()
    }

    fun installDownloadedUpdate() {
        val current = _updateState.value
        val (info, apkFile) = when (current) {
            is UpdateUiState.ReadyToInstall -> current.info to current.apkFile
            is UpdateUiState.PermissionNeeded -> current.info to current.apkFile
            else -> return
        }
        if (!updateManager.canInstallPackages()) {
            _updateState.value = UpdateUiState.PermissionNeeded(info, apkFile)
            return
        }
        _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
        if (!updateManager.launchApkInstaller(apkFile)) {
            _updateState.value = UpdateUiState.Error(
                message = "Could not open the Android installer.",
                retryInfo = info
            )
        }
    }

    fun tryAutoInstallAfterPermissionGranted() {
        val current = _updateState.value
        if (current is UpdateUiState.PermissionNeeded && updateManager.canInstallPackages()) {
            installDownloadedUpdate()
        }
    }
}
