package com.streamshere.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.streamshere.app.ui.StreamShereApp
import com.streamshere.app.ui.theme.StreamShereTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StreamShereTheme {
                StreamShereApp()
            }
        }
    }
}
