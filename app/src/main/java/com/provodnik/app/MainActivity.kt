package com.provodnik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Точка входа приложения. На этапе 0 показывает заглушку,
 * чтобы проверить: Gradle-каркас, Compose и сборку APK в CI.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Растягиваем контент под статус-бар и навигацию (edge-to-edge)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PlaceholderScreen()
                }
            }
        }
    }
}

/** Временная заглушка — заменим на экран «Разделы» на этапе 3. */
@Composable
private fun PlaceholderScreen() {
    // Box растягиваем на весь экран и центрируем содержимое:
    // телефон, планшет, обе ориентации
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Проводник — каркас проекта готов",
            style = MaterialTheme.typography.headlineSmall
        )
    }
}