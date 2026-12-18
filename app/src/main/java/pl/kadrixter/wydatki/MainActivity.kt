package pl.kadrixter.wydatki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.kadrixter.wydatki.notify.BankListenerService
import pl.kadrixter.wydatki.ui.AppRoot
import pl.kadrixter.wydatki.ui.theme.WydatkiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        BankListenerService.ensureBound(this)
        setContent {
            WydatkiTheme {
                AppRoot()
            }
        }
    }
}
