package com.provodnik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.provodnik.app.data.Section
import com.provodnik.app.ui.FileListScreen
import com.provodnik.app.ui.SectionsScreen

/**
 * Точка входа приложения.
 *
 * Навигация — через состояние (без navigation-compose):
 * null    → главный экран «Разделы» (SectionsScreen);
 * Section → список файлов выбранного раздела (FileListScreen).
 * rememberSaveable сохраняет выбранный раздел при повороте экрана.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Растягиваем контент под статус-бар и навигацию (edge-to-edge)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    AppRoot()
                }
            }
        }
    }
}

/**
 * Корневой экран: переключает главный экран и список раздела.
 */
@Composable
private fun AppRoot() {
    val context = LocalContext.current
    // null → показываем разделы; иначе — файлы выбранного раздела.
    var openSection by rememberSaveable { mutableStateOf<Section?>(null) }

    val section = openSection
    if (section == null) {
        SectionsScreen(
            context = context,
            onSectionClick = { openSection = it }
        )
    } else {
        FileListScreen(
            context = context,
            section = section,
            onBack = { openSection = null }
        )
    }
}