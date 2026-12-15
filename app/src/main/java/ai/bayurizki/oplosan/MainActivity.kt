package ai.bayurizki.oplosan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ai.bayurizki.oplosan.ui.OplosanAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge baseline; OplosanAppRoot re-applies the correct light/dark system-bar
        // icon style whenever the in-app theme preference changes.
        enableEdgeToEdge()
        setContent {
            OplosanAppRoot()
        }
    }
}
