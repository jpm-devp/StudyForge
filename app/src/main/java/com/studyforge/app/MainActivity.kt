package com.studyforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.studyforge.app.presentation.navigation.StudyForgeNavGraph
import com.studyforge.app.presentation.theme.StudyForgeTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main entry point for the StudyForge app.
 * Uses Hilt for dependency injection via @AndroidEntryPoint.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyForgeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StudyForgeNavGraph()
                }
            }
        }
    }
}
