package com.provodnik.app.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.provodnik.app.data.FileItem
import com.provodnik.app.data.FileScanner
import com.provodnik.app.data.Section

/**
 * Экран списка файлов одного раздела (Фото / Аудио / Видео / Документы).
 *
 * При открытии файлы сканируются в фоне (FileScanner → IO-поток),
 * пока показывается индикатор загрузки. Клик по строке открывает файл:
 * Android сам предложит приложения, умеющие работать с этим типом файла
 * (галерея, плеер, просмотрщик PDF и т.д.).
 */
// TopAppBar пока помечен как экспериментальный API Material 3 —
// без этой пометки компилятор считает предупреждение ошибкой.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListScreen(
    context: Context,
    section: Section,
    onBack: () -> Unit
) {
    // null = файлы ещё сканируются; список = загрузка завершена.
    var items by remember(section) { mutableStateOf<List<FileItem>?>(null) }

    LaunchedEffect(section) {
        items = FileScanner.scan(context, section)
    }

    // Кнопка «назад» в системе тоже возвращает на главный экран.
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(section.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val list = items
        if (list == null) {
            // Пока идёт сканирование — индикатор по центру экрана.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else if (list.isEmpty()) {
            // Раздел пуст — объясняем это словами.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "В разделе «${section.title}» пока нет файлов",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                items(count = list.size) { index ->
                    FileRow(item = list[index]) { openFile(context, it) }
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Строка одного файла: имя + размер и дата мелким шрифтом.
 */
@Composable
private fun FileRow(
    item: FileItem,
    onOpen: (FileItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(item) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(item.displayName, style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.padding(top = 2.dp)) {
            Text(
                text = item.readableSize(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "  •  ${item.readableDate()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Открывает файл сторонним приложением: ACTION_VIEW + адрес файла из MediaStore.
 * Chooser показывает пользователю список подходящих приложений.
 */
private fun openFile(context: Context, item: FileItem) {
    val uri = android.net.Uri.parse(item.contentUri)
    val view = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, item.mimeType ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(view, "Открыть ${item.displayName}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}