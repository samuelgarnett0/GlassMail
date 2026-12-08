package com.leumas.glassmail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leumas.glassmail.ui.GlassMailApp
import com.leumas.glassmail.ui.theme.GlassMailTheme
import com.leumas.glassmail.viewmodel.MailViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val vm: MailViewModel = viewModel()
            GlassMailTheme(
                accentColor = Color(vm.customization.accentHex),
                backgroundColor = Color(vm.customization.backgroundHex)
            ) {
                GlassMailApp(vm = vm)
            }
        }
    }
}
