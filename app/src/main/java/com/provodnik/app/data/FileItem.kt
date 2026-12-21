package com.provodnik.app.data

/**
 * Разделы «Проводника»: как файлы группируются на главном экране.
 * title — подпись, которую видит пользователь.
 */
enum class Section(val title: String) {
    PHOTOS("Фото"),
    AUDIO("Аудио"),
    VIDEO("Видео"),
    DOCUMENTS("Документы")
}

/**
 * Один файл в списке раздела.
 *
 * @param id          числовой ID файла в MediaStore (системном каталоге медиа).
 * @param section      раздел, куда файл попал (Фото/Аудио/Видео/Документы).
 * @param displayName  имя файла с расширением — то, что показываем в списке.
 * @param mimeType     тип файла, например "image/jpeg" или "application/pdf".
 * @param sizeBytes    размер в байтах; -1 если неизвестен.
 * @param dateModifiedMs дата изменения в миллисекундах (Unix-время); 0 если неизвестна.
 * @param contentUri   полный адрес файла в MediaStore, вида
 *                     content://media/external/images/media/42 — по нему файл открывается.
 */
data class FileItem(
    val id: Long,
    val section: Section,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val dateModifiedMs: Long,
    val contentUri: String
) {
    /** Размер для показа: «12.4 МБ», «856 КБ» и т.п. */
    fun readableSize(): String = when {
        sizeBytes < 0 -> "—"
        sizeBytes < 1024 -> "$sizeBytes Б"
        sizeBytes < 1024 * 1024 -> "%.1f КБ".format(sizeBytes / 1024.0)
        else -> "%.1f МБ".format(sizeBytes / (1024.0 * 1024.0))
    }

    /** Дата для показа: «дд.мм.гггг» или «—», если дата неизвестна. */
    fun readableDate(): String {
        if (dateModifiedMs <= 0L) return "—"
        val fmt = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
        return fmt.format(java.util.Date(dateModifiedMs))
    }
}