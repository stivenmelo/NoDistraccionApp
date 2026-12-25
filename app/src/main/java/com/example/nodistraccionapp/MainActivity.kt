package com.example.nodistraccionapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.nodistraccionapp.ui.PantallaPrincipal
import com.example.nodistraccionapp.ui.theme.NoDistraccionAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoDistraccionAppTheme {
                PantallaPrincipal()
            }
        }
    }
}
