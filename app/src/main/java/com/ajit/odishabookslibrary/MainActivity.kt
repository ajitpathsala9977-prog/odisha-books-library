package com.ajit.odishabookslibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ajit.odishabookslibrary.ui.LibraryViewModel
import com.ajit.odishabookslibrary.ui.OdishaLibraryApp
import com.ajit.odishabookslibrary.ui.theme.OdishaReaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory)
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            OdishaReaderTheme(themeMode = themeMode) {
                OdishaLibraryApp(viewModel = viewModel)
            }
        }
    }
}
