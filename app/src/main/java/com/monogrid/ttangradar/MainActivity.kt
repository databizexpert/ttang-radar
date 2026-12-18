package com.monogrid.ttangradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.monogrid.ttangradar.ui.TtangRadarScreen
import com.monogrid.ttangradar.ui.theme.TtangRadarTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TtangRadarTheme {
                TtangRadarScreen(activity = this@MainActivity)
            }
        }
    }
}
