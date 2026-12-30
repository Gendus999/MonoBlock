package com.example.blockblast.update

import java.io.File

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String = ""
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState

    data object Checking : UpdateUiState

    data object UpToDate : UpdateUiState

    data class UpdateAvailable(
        val info: AppUpdateInfo
    ) : UpdateUiState

    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int
    ) : UpdateUiState

    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFile: File
    ) : UpdateUiState

    data class PermissionNeeded(
        val info: AppUpdateInfo,
        val apkFile: File
    ) : UpdateUiState

    data class Error(
        val message: String,
        val retryInfo: AppUpdateInfo? = null
    ) : UpdateUiState
}
