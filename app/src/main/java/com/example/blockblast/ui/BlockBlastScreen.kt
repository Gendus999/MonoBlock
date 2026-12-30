package com.example.blockblast.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.blockblast.logic.BlockBlastViewModel
import com.example.blockblast.ui.components.BlockBlastBoard
import com.example.blockblast.ui.components.DraggingPieceOverlay
import com.example.blockblast.ui.components.GameOverOverlay
import com.example.blockblast.ui.components.PieceTrayView
import com.example.blockblast.ui.components.ScoreHeader
import com.example.blockblast.ui.components.SettingsDialog

@Composable
fun BlockBlastScreen(
    viewModel: BlockBlastViewModel = viewModel()
) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val dragState by viewModel.dragState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.tryAutoInstallAfterPermissionGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val density = LocalDensity.current
    val liftOffsetPx = with(density) { 88.dp.toPx() }

    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    var boardCellSizePx by remember { mutableFloatStateOf(0f) }
    var isSettingsOpen by remember { mutableStateOf(false) }

    // Slow 2-second gray-out transition for puzzle blocks when game ends
    val gameOverGrayAnim = remember { Animatable(0f) }
    var isEndingScreenVisible by remember { mutableStateOf(false) }

    LaunchedEffect(gameState.isGameOver) {
        if (gameState.isGameOver) {
            isEndingScreenVisible = false
            gameOverGrayAnim.snapTo(0f)
            // Pomalé 2-sekundové zošednutie kociek
            gameOverGrayAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2000, easing = LinearOutSlowInEasing)
            )
            // Následne zobrazenie ending screenu
            isEndingScreenVisible = true
        } else {
            gameOverGrayAnim.snapTo(0f)
            isEndingScreenVisible = false
        }
    }

    var rootOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { coordinates ->
                rootOffset = coordinates.positionInRoot()
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 480.dp)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header with Settings Gear and Centered Score
            ScoreHeader(
                score = gameState.score,
                highScore = gameState.highScore,
                assistantMode = gameState.assistantMode,
                showBestScore = gameState.showBestScore,
                onOpenSettings = { isSettingsOpen = true }
            )

            // 2. Play Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                BlockBlastBoard(
                    gameState = gameState,
                    dragState = dragState,
                    grayFactor = gameOverGrayAnim.value,
                    onBoardPositioned = { bounds, cellSize ->
                        boardBounds = bounds
                        boardCellSizePx = cellSize
                    },
                    onCellClicked = { r, c ->
                        viewModel.onBoardCellClicked(r, c)
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Candidate Pieces Tray
            PieceTrayView(
                gameState = gameState,
                dragState = dragState,
                grayFactor = gameOverGrayAnim.value,
                canPieceFit = { piece ->
                    viewModel.canPieceFitAnywhere(piece, gameState.grid)
                },
                onStartDrag = { index, touchPos ->
                    viewModel.startDrag(index, touchPos)
                },
                onUpdateDrag = { touchPos ->
                    viewModel.updateDrag(touchPos, boardBounds, boardCellSizePx, liftOffsetPx)
                },
                onEndDrag = {
                    viewModel.endDrag()
                },
                onCancelDrag = {
                    viewModel.cancelDrag()
                },
                onSelectPiece = { index ->
                    viewModel.selectPieceForTap(index)
                }
            )
        }

        // 4. Dragging Piece Overlay
        if (dragState.piece != null && dragState.pieceIndex != null) {
            DraggingPieceOverlay(
                dragState = dragState,
                boardCellSizePx = boardCellSizePx,
                liftOffsetPx = liftOffsetPx,
                rootOffset = rootOffset
            )
        }

        // 5. Settings Modal
        val isGameInProgress = gameState.score > 0 ||
            gameState.grid.any { row -> row.any { it > 0 } }

        SettingsDialog(
            isOpen = isSettingsOpen,
            coins = gameState.coins,
            currentAssistantMode = gameState.assistantMode,
            highScoresByMode = gameState.highScoresByMode,
            isGameInProgress = isGameInProgress,
            onSelectAssistantMode = { mode ->
                isEndingScreenVisible = false
                viewModel.setAssistantMode(mode, resetGame = true)
            },
            isHapticsEnabled = gameState.isHapticsEnabled,
            onToggleHaptics = { viewModel.toggleHaptics() },
            isExtraordinaryEnabled = gameState.isExtraordinaryEnabled,
            onToggleExtraordinary = { viewModel.toggleExtraordinaryBlocks() },
            isWhiteBorderEnabled = gameState.isWhiteBorderEnabled,
            onToggleWhiteBorder = { viewModel.toggleWhiteBorder() },
            gridBorderOpacity = gameState.gridBorderOpacity,
            onGridBorderOpacityChange = { viewModel.setGridBorderOpacity(it) },
            isPuzzleBorderEnabled = gameState.isPuzzleBorderEnabled,
            onTogglePuzzleBorder = { viewModel.togglePuzzleBorder() },
            showBestScore = gameState.showBestScore,
            onToggleShowBestScore = { viewModel.toggleShowBestScore() },
            updateState = updateState,
            onCheckForUpdates = { viewModel.checkForUpdates() },
            onDownloadUpdate = { viewModel.downloadAndInstallUpdate(it) },
            onCancelDownload = { viewModel.cancelUpdateDownload() },
            onOpenInstallPermissionSettings = { viewModel.openInstallPermissionSettings() },
            onInstallUpdate = { viewModel.installDownloadedUpdate() },
            onRestartGame = {
                isEndingScreenVisible = false
                viewModel.restartGame()
            },
            onDismiss = { isSettingsOpen = false }
        )

        // 6. Game Over Modal (appears after 2-second gray-out puzzle animation finishes)
        GameOverOverlay(
            isVisible = isEndingScreenVisible,
            score = gameState.score,
            highScore = gameState.highScore,
            coins = gameState.coins,
            onReviveClicked = {
                if (viewModel.reviveGame()) {
                    isEndingScreenVisible = false
                }
            },
            onRestartClicked = {
                isEndingScreenVisible = false
                viewModel.restartGame()
            }
        )
    }
}

