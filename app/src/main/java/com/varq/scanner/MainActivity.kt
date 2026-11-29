package com.varq.scanner

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.varq.scanner.ui.VarqApp
import com.varq.scanner.ui.theme.VarqTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = (application as VarqApplication).settings
        setContent {
            val settings by settingsStore.settings.collectAsStateWithLifecycle()
            VarqTheme(mode = settings.theme) {
                VarqApp()
            }
        }
    }
}
