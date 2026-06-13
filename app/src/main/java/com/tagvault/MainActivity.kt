package com.tagvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tagvault.ui.nav.NavGraph
import com.tagvault.ui.theme.TagVaultTheme
import com.tagvault.ui.theme.ThemePrefs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePrefs.init(this)
        enableEdgeToEdge()
        setContent {
            TagVaultTheme {
                NavGraph()
            }
        }
    }
}
