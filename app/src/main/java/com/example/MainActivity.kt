package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.Bio3DVaultApp
import com.example.ui.Bio3DViewModel
import com.example.ui.theme.Bio3DVaultTheme

class MainActivity : ComponentActivity() {

    private val viewModel: Bio3DViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            Bio3DVaultTheme {
                Bio3DVaultApp(viewModel = viewModel)
            }
        }
    }
}
