package com.zenkit.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.zenkit.phone.ui.PhoneApp
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.theme.PhoneTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PhoneViewModel by viewModels {
        val container = (application as PhoneApplication).container
        PhoneViewModel.factory(container.repository, container.permissions, container.speedDialStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoneTheme {
                PhoneApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }
}
