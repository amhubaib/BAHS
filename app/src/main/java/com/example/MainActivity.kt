package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.SchoolConstants
import com.example.ui.BahsApp
import com.example.ui.theme.BahsTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val host = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data?.host?.lowercase().orEmpty()
    val openWebPortal = host == SchoolConstants.WEBSITE_HOST || host.endsWith(".${SchoolConstants.WEBSITE_HOST}")
    setContent {
      BahsTheme {
        BahsApp(startOnWebPortal = openWebPortal)
      }
    }
  }
}
