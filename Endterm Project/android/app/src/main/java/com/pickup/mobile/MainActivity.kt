package com.pickup.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pickup.mobile.ui.app.PickUpRoot
import com.pickup.mobile.ui.theme.PickUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PickUpTheme {
                PickUpRoot()
            }
        }
    }
}
