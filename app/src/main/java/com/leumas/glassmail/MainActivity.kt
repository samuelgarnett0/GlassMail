package com.leumas.glassmail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leumas.glassmail.ui.GlassMailApp
import com.leumas.glassmail.viewmodel.MailViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MailViewModel = viewModel()
            val accent = Color(vm.customization.accentColorHex)
            val bg = Color(0xFF071019)
            GlassMailTheme(
                accentColor = accent,
                backgroundColor = bg
            ) {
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

@Composable
private fun GlassMailTheme(
    accentColor: Color,
    backgroundColor: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            secondary = accentColor.copy(alpha = 0.8f),
            background = backgroundColor,
            surface = backgroundColor
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            secondary = accentColor.copy(alpha = 0.8f),
            background = Color(0xFFF6F8FB),
            surface = Color(0xFFFFFFFF)
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
