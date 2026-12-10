package app.daylo.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.daylo.shared.DayloApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val graph = (application as DayloApplication).graph
        setContent {
            DayloApp(graph, showDeveloperTools = BuildConfig.DEBUG)
        }
    }
}
