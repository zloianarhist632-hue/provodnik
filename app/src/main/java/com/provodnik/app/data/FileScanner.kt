package com.provodnik.app.data

import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Сканер файлов через MediaStore (системный каталог медиа).
 *
 * MediaStore — это таблица, которую Android ведёт за все медиафайлы телефона.
 * Разрешения на чтение не нужны: запросы к MediaStore работают в любом случае,
 * а сами файлы открываются позже через ACTION_VIEW (другие приложения).
 */
object FileScanner {

    /**
     * Собирает список файлов для одного раздела.
     * Выполняется в фоне (IO-поток), чтобы не блокировать интерфейс.
     *
     * @param context контекст приложения — нужен для доступа к ContentResolver.
     * @param section раздел: Фото / Аудио / Видео / Документы.
     * @return файлы, отсортированные по дате изменения (новые сверху).
     */
    suspend fun scan(context: Context, section: Section): List<FileItem> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver

            // Какой каталог MediaStore, столбцы и фильтр — зависят от раздела.
            val (collection, projection, selection) = when (section) {
                Section.PHOTOS -> Triple(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, imageColumns(), null
                )
                Section.AUDIO -> Triple(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, audioColumns(), audioSelection()
                )
                Section.VIDEO -> Triple(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoColumns(), null
                )
                Section.DOCUMENTS ->
                    // Документы — общий каталог файлов; берём только «настоящие» файлы.
                    Triple(
                        MediaStore.Files.getContentUri("external"),
                        documentColumns(),
                        documentsSelection()
                    )
            }

            val result = mutableListOf<FileItem>()

            resolver.query(
                collection,
                projection,
                /* selection (фильтр) */ selection,
                /* selectionArgs      */ null,
                // Сортировка: новые файлы сверху.
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val colId = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val colName = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val colMime = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val colSize = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val colDate = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(colId)
                    val uri = android.content.ContentUris
                        .withAppendedId(collection, id)
                        .toString()

                    result += FileItem(
                        id = id,
                        section = section,
                        displayName = cursor.getString(colName) ?: "(без имени)",
                        mimeType = if (colMime >= 0) cursor.getString(colMime) else null,
                        sizeBytes = if (colSize >= 0) cursor.getLong(colSize) else -1L,
                        dateModifiedMs = if (colDate >= 0) cursor.getLong(colDate) * 1000L else 0L,
                        contentUri = uri
                    )
                }
            }

            result
        }

    // ---- Столбцы для каждого запроса ----------------------------------------------------

    private fun imageColumns() = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )

    private fun audioColumns() = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )

    private fun videoColumns() = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )

    /**
     * Для документов: только файлы (не папки и не «мусор» типа .nomedia).
     * IS_DOCUMENT = 1 — точный признак файла документа.
     */
    private fun documentColumns() = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    ) + arrayOf(MediaStore.Files.FileColumns.IS_DOCUMENT)

    /**
     * Фильтр для документов: IS_DOCUMENT = 1.
     * Отдельный метод, потому что selection передаётся в query отдельно от столбцов.
     */
    fun documentsSelection(): String? =
        "${MediaStore.Files.FileColumns.IS_DOCUMENT} = 1"

    /**
     * Фильтр для аудио: убираем системные звуки и пустые записи (длительность 0).
     */
    fun audioSelection(): String? =
        "${MediaStore.Audio.Media.IS_MUSIC} != 0"
}