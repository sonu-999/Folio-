package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class PageFontStyle(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono");

    companion object {
        fun fromRaw(raw: String?): PageFontStyle =
            entries.firstOrNull { it.name == raw } ?: SANS
    }
}

enum class BlockType(val label: String, val subtitle: String, val slashKey: String) {
    PARAGRAPH("Text", "Plain paragraph text", "text"),
    HEADING_1("Heading 1", "Large section heading", "h1"),
    HEADING_2("Heading 2", "Medium section heading", "h2"),
    HEADING_3("Heading 3", "Small section heading", "h3"),
    TODO("To-do List", "Interactive task checkbox", "todo"),
    BULLET("Bulleted List", "Simple bullet item", "bullet"),
    NUMBERED("Numbered List", "Sequential numbered item", "number"),
    TOGGLE("Toggle List", "Collapsible section block", "toggle"),
    QUOTE("Quote", "Highlighted quotation", "quote"),
    CALLOUT("Callout", "Tinted note with icon", "callout"),
    CODE("Code Block", "Monospace snippet with copy", "code"),
    DIVIDER("Divider", "Subtle horizontal rule", "divider"),
    SUBPAGE("Sub-page", "Nested page inside this page", "page");

    companion object {
        fun fromRaw(raw: String?): BlockType =
            entries.firstOrNull { it.name == raw } ?: PARAGRAPH
    }
}

enum class DatabaseViewType(val label: String) {
    TABLE("Table"),
    BOARD("Board"),
    LIST("List");

    companion object {
        fun fromRaw(raw: String?): DatabaseViewType =
            entries.firstOrNull { it.name == raw } ?: BOARD
    }
}

enum class RecordStatus(val label: String) {
    TO_DO("To Do"),
    IN_PROGRESS("In Progress"),
    REVIEW("Review"),
    DONE("Done");

    companion object {
        fun fromRaw(raw: String?): RecordStatus =
            entries.firstOrNull { it.name == raw } ?: TO_DO
    }
}

enum class RecordPriority(val label: String, val rank: Int) {
    LOW("Low", 0),
    MEDIUM("Medium", 1),
    HIGH("High", 2),
    URGENT("Urgent", 3);

    companion object {
        fun fromRaw(raw: String?): RecordPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seeded: Boolean = false,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val workspaceName: String = "My Folio",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FolioPage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val icon: String = "📄",
    val coverKey: String = "",
    val coverUri: String = "",
    val parentPageId: String = "",
    val fontStyle: String = PageFontStyle.SANS.name,
    val fullWidth: Boolean = false,
    val smallText: Boolean = false,
    val favorite: Boolean = false,
    val trashed: Boolean = false,
    val tags: List<String> = emptyList(),
    val snippet: String = "",
    val position: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedFontStyle: PageFontStyle
        get() = PageFontStyle.fromRaw(fontStyle)
}

@Keep
@IgnoreExtraProperties
data class PageBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pageId: String = "",
    val blockType: String = BlockType.PARAGRAPH.name,
    val content: String = "",
    val secondaryContent: String = "",
    val checked: Boolean = false,
    val expanded: Boolean = false,
    val colorTag: String = "",
    val linkedPageId: String = "",
    val position: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedType: BlockType
        get() = BlockType.fromRaw(blockType)
}

@Keep
@IgnoreExtraProperties
data class FolioDatabase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val icon: String = "🗂️",
    val description: String = "",
    val defaultView: String = DatabaseViewType.BOARD.name,
    val favorite: Boolean = false,
    val trashed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedView: DatabaseViewType
        get() = DatabaseViewType.fromRaw(defaultView)
}

@Keep
@IgnoreExtraProperties
data class DatabaseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val databaseId: String = "",
    val title: String = "",
    val notes: String = "",
    val status: String = RecordStatus.TO_DO.name,
    val priority: String = RecordPriority.MEDIUM.name,
    val dueDate: String = "",
    val tags: List<String> = emptyList(),
    val position: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: RecordStatus
        get() = RecordStatus.fromRaw(status)

    val resolvedPriority: RecordPriority
        get() = RecordPriority.fromRaw(priority)
}
