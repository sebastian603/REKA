package com.example.reka

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.reka.data.ApiClient
import com.example.reka.ui.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeScreen() }
    }
}

@Composable
fun ApiTestScreen() {
    var result by remember { mutableStateOf("Loading...") }

    LaunchedEffect(Unit) {
        result = try {
            ApiClient.api.getTestItems().joinToString("\n") { it.title }
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }

    Text(result, modifier = Modifier.safeDrawingPadding())
}