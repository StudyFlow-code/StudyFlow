package com.studyflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.studyflow.app.ui.home.HomeRoute
import com.studyflow.app.ui.theme.StudyFlowTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as StudyFlowApplication).container
        setContent {
            StudyFlowTheme {
                HomeRoute(repository = container.appInfoRepository)
            }
        }
    }
}
