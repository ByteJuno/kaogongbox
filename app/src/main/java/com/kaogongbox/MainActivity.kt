package com.kaogongbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.ui.KaoGongBoxApp
import com.kaogongbox.ui.KaoGongBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BoxStorage.init(this)
        FeedbackEngine.init(this)
        BaihuafenStatsStore.init()
        setContent {
            KaoGongBoxTheme {
                KaoGongBoxApp()
            }
        }
    }
}
