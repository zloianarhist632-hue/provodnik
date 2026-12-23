package com.provodnik.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.provodnik.app.data.FileScanner
import com.provodnik.app.data.Section

/**
 * Главный экран «Проводника»: четыре раздела (Фото, Аудио, Видео, Документы).
 *
 * При открытии экрана в фоне считаются файлы каждого раздела (через FileScanner),
 * поэтому под названием раздела сначала показывается маленький индикатор,
 * а потом — точное число файлов. Клик по разделу вызывает onSectionClick.
 */
// TopAppBar пока помечен как экспериментальный API Material 3 —
// без этой пометки компилятор считает предупреждение ошибкой.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionsScreen(
    context: Context,
    onSectionClick: (Section) -> Unit
) {
    // Счётчики: раздел → число файлов. Раздела нет в карте = ещё считается.
    var counts by remember { mutableStateOf<Map<Section, Int>>(emptyMap()) }

    // Считаем по очереди: скан каждого раздела уже уходит в IO-поток внутри FileScanner.
    LaunchedEffect(Unit) {
        for (section in Section.values()) {
            val items = FileScanner.scan(context, section)
            counts = counts + (section to items.size)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Проводник") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Section.values().forEach { section ->
                SectionCard(
                    section = section,
                    count = counts[section],   // null → ещё считается
                    onClick = { onSectionClick(section) }
                )
            }
        }
    }
}

/**
 * Карточка одного раздела: иконка + название + число файлов (или индикатор загрузки).
 */
@Composable
private fun SectionCard(
    section: Section,
    count: Int?,
    onClick: () -> Unit
) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = sectionIcon(section),
                contentDescription = null,          // подпись уже есть в Text рядом
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(section.title, style = MaterialTheme.typography.titleMedium)
                if (count == null) {
                    // Пока файлы считаются — маленький крутящийся индикатор.
                    CircularProgressIndicator(
                        modifier = Modifier.padding(top = 6.dp).size(12.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "$count ${pluralFiles(count)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Иконка раздела (из расширенного набора material-icons-extended). */
private fun sectionIcon(section: Section): ImageVector = when (section) {
    Section.PHOTOS -> Icons.Outlined.Image
    Section.AUDIO -> Icons.Outlined.MusicNote
    Section.VIDEO -> Icons.Outlined.VideoLibrary
    Section.DOCUMENTS -> Icons.Outlined.Description
}

/**
 * Склонение существительного «файл»: 1 файл, 2 файла, 5 файлов.
 */
private fun pluralFiles(n: Int): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> "файл"
        mod10 in 2..4 && (mod100 < 10 || mod100 >= 20) -> "файла"
        else -> "файлов"
    }
}