package com.leumas.glassmail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leumas.glassmail.ui.GlassMailApp
import com.leumas.glassmail.ui.theme.GlassMailTheme
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.viewmodel.MailViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MailViewModel = viewModel()
            GlassMailTheme(config = vm.themeConfig) {
                // Dark status-bar icons by day, light ones by night.
                val light = LocalGlassPalette.current.isLight
                LaunchedEffect(light) {
                    val transparent = android.graphics.Color.TRANSPARENT
                    val style = if (light) {
                        SystemBarStyle.light(transparent, transparent)
                    } else {
                        SystemBarStyle.dark(transparent)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GlassMailApp(vm = vm)
                }
            }
        }
    }
}
