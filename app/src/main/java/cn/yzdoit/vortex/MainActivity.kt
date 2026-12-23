package cn.yzdoit.vortex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cn.yzdoit.vortex.map.AmapSdkInitializer
import cn.yzdoit.vortex.ui.MockLocationScreen
import cn.yzdoit.vortex.ui.theme.VortexTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AmapSdkInitializer.ensureInitialized(applicationContext)
        enableEdgeToEdge()
        setContent {
            VortexTheme {
                MockLocationScreen()
            }
        }
    }
}