package com.gustavogamalielcamaroncuahutencos.vihuelatun

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.VihuelatunTheme
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner.TunerRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Tema claro de marca (estilo Duolingo / Chess.com)
            VihuelatunTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TunerRoute()
                }
            }
        }
    }
}
