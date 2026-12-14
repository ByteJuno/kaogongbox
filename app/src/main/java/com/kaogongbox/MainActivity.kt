package com.kaogongbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kaogongbox.core.AppUpdater
import com.kaogongbox.core.BoxStorage
import com.kaogongbox.core.FeedbackEngine
import com.kaogongbox.games.baihuafen.BaihuafenStatsStore
import com.kaogongbox.games.formulas.FormulaStatsStore
import com.kaogongbox.games.idioms.IdiomStatsStore
import com.kaogongbox.games.powers.PowersStatsStore
import com.kaogongbox.games.speedcalc.SpeedCalcStatsStore
import com.kaogongbox.ui.KaoGongBoxApp
import com.kaogongbox.ui.KaoGongBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BoxStorage.init(this)
        AppUpdater.init(this)
        FeedbackEngine.init(this)
        BaihuafenStatsStore.init()
        PowersStatsStore.init()
        FormulaStatsStore.init()
        IdiomStatsStore.init()
        SpeedCalcStatsStore.init()
        AppUpdater.checkOnceOnStartup(this)
        setContent {
            KaoGongBoxTheme {
                KaoGongBoxApp()
            }
        }
    }
}
