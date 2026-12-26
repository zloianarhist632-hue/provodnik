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
     * Столбцы для документов: те же стандартные колонки MediaStore,
     * что и для остальных разделов (никаких специфичных констант).
     */
    private fun documentColumns() = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )

    /**
     * Расширения файлов, которые считаем документами (плюс архивы и APK —
     * на время, пока для них нет отдельных разделов).
     */
    private val DOCUMENT_EXTENSIONS = listOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "txt", "rtf", "csv", "odt", "ods", "odp",
        "zip", "rar", "7z", "apk"
    )

    /**
     * Фильтр для документов через стандартные колонки MediaStore.Files.FileColumns:
     *  - MIME_TYPE задан и это «application/…» или «text/…» (документы, архивы, APK);
     *  - ИЛИ имя файла заканчивается на известное расширение документа.
     * Так отсеиваются папки, .nomedia и прочий системный «мусор» без IS_DOCUMENT.
     */
    fun documentsSelection(): String {
        val mime = MediaStore.Files.FileColumns.MIME_TYPE
        val name = MediaStore.Files.FileColumns.DISPLAY_NAME

        // Условия по расширениям: DISPLAY_NAME LIKE '%.pdf' OR ...
        val extConditions = DOCUMENT_EXTENSIONS.joinToString(" OR ") {
            "$name LIKE '%.$it'"
        }

        return "($mime IS NOT NULL AND ($mime LIKE 'application/%' OR $mime LIKE 'text/%'))" +
            " OR ($extConditions)"
    }

    /**
     * Фильтр для аудио: убираем системные звуки и пустые записи (длительность 0).
     */
    fun audioSelection(): String? =
        "${MediaStore.Audio.Media.IS_MUSIC} != 0"
}