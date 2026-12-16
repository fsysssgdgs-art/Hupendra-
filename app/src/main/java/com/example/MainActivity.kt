package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GearUpApp
import com.example.ui.GearUpViewModel
import com.example.ui.theme.GearUpProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GearUpProTheme {
                val vm: GearUpViewModel = viewModel(
                    factory = GearUpViewModel.Factory(application)
                )
                GearUpApp(viewModel = vm)
            }
        }
    }
}
