package com.kaogongbox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.GameRegistry

@Composable
fun KaoGongBoxApp() {
    var activeGameId by remember { mutableStateOf<String?>(null) }

    val activeGame = activeGameId?.let { GameRegistry.findById(it) }
    if (activeGame == null) {
        HomeHubScreen(
            onOpenGame = { gameId ->
                activeGameId = gameId
            }
        )
    } else {
        BackHandler {
            activeGameId = null
        }
        activeGame.screen {
            activeGameId = null
        }
    }

    if (AppUpdater.showUpdateDialog) {
        UpdateDialog()
    }
}
