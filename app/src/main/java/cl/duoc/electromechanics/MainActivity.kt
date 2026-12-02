package cl.duoc.electromechanics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.electromechanics.ui.navigation.AppNavigation
import cl.duoc.electromechanics.ui.theme.ElectroTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ElectroApp
        setContent {
            ElectroTheme {
                AppNavigation(app = app)
            }
        }
    }
}
