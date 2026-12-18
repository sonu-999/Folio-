package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class TemplateBlockSpec(
    val blockType: BlockType,
    val content: String,
    val secondaryContent: String = "",
    val checked: Boolean = false,
    val expanded: Boolean = false,
    val colorTag: String = ""
)

@Immutable
data class WorkspaceTemplate(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val coverKey: String,
    val category: String,
    val fontStyle: PageFontStyle = PageFontStyle.SANS,
    val tags: List<String> = emptyList(),
    val blocks: List<TemplateBlockSpec>
)

@Immutable
data class CoverPreset(
    val key: String,
    val label: String,
    val isDrawable: Boolean
)

object WorkspaceTemplates {

    val coverPresets: List<CoverPreset> = listOf(
        CoverPreset("", "None", false),
        CoverPreset("architecture", "Studio", true),
        CoverPreset("botanical", "Botanical", true),
        CoverPreset("dusk", "Desert Dusk", true),
        CoverPreset("grad_warm", "Terracotta", false),
        CoverPreset("grad_sage", "Sage Mist", false),
        CoverPreset("grad_slate", "Slate Ink", false),
    )

    val curatedEmojis: List<String> = listOf(
        "📄", "📝", "📚", "🗂️", "💡", "🎯", "🚀", "📐",
        "🧠", "🌿", "☕", "📌", "🔬", "🎨", "⚡", "🛠️",
        "🧭", "🗓️", "📊", "🔖", "🏠", "✈️", "💬", "🐞",
        "🎧", "🌱", "🔑", "🏆", "🧩", "📖", "✍️", "🗂"
    )

    val allTemplates: List<WorkspaceTemplate> = listOf(
        WorkspaceTemplate(
            id = "meeting_notes",
            title = "Meeting Notes",
            description = "Structured agenda, decisions, and action items",
            icon = "💬",
            coverKey = "architecture",
            category = "Work",
            tags = listOf("meeting", "team"),
            blocks = listOf(
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Date: Today  •  Attendees: Team  •  Goal: Align on next milestone",
                    secondaryContent = "📌",
                    colorTag = "warm"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Agenda"),
                TemplateBlockSpec(BlockType.NUMBERED, "Quick status check across workstreams"),
                TemplateBlockSpec(BlockType.NUMBERED, "Review blockers and open questions"),
                TemplateBlockSpec(BlockType.NUMBERED, "Confirm owners and deadlines"),
                TemplateBlockSpec(BlockType.HEADING_2, "Key Notes"),
                TemplateBlockSpec(BlockType.BULLET, "Capture decisions concisely as they happen"),
                TemplateBlockSpec(BlockType.BULLET, "Link supporting docs or follow-up pages"),
                TemplateBlockSpec(BlockType.HEADING_2, "Action Items"),
                TemplateBlockSpec(BlockType.TODO, "Share recap and notes with stakeholders", checked = false),
                TemplateBlockSpec(BlockType.TODO, "Update task statuses in Project Board", checked = false),
            )
        ),
        WorkspaceTemplate(
            id = "project_spec",
            title = "Project Spec",
            description = "PRD with goals, architecture notes, and code block",
            icon = "📐",
            coverKey = "grad_slate",
            category = "Engineering",
            tags = listOf("spec", "product"),
            blocks = listOf(
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Status: Draft  •  License: MIT  •  Target: v1.0",
                    secondaryContent = "🧭",
                    colorTag = "slate"
                ),
                TemplateBlockSpec(BlockType.HEADING_1, "Overview"),
                TemplateBlockSpec(
                    BlockType.PARAGRAPH,
                    "Summarize the problem statement, intended users, and why this feature belongs in the roadmap."
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Goals & Non-Goals"),
                TemplateBlockSpec(BlockType.BULLET, "Keep core workflow fast, offline-resilient, and open source"),
                TemplateBlockSpec(BlockType.BULLET, "Avoid unnecessary complexity or locked-in formats"),
                TemplateBlockSpec(BlockType.HEADING_2, "Data Shape"),
                TemplateBlockSpec(
                    BlockType.CODE,
                    "data class NoteBlock(\n  val type: BlockType,\n  val content: String,\n  val position: Long\n)",
                    secondaryContent = "kotlin"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Launch Checklist"),
                TemplateBlockSpec(BlockType.TODO, "Design review complete", checked = true),
                TemplateBlockSpec(BlockType.TODO, "Security rules tested in emulator", checked = false),
                TemplateBlockSpec(BlockType.TODO, "Export docs updated to Markdown", checked = false),
            )
        ),
        WorkspaceTemplate(
            id = "weekly_planner",
            title = "Weekly Planner",
            description = "Focus theme, collapsible days, and habit tracker",
            icon = "🗓️",
            coverKey = "botanical",
            category = "Personal",
            fontStyle = PageFontStyle.SERIF,
            tags = listOf("planning", "habits"),
            blocks = listOf(
                TemplateBlockSpec(
                    BlockType.QUOTE,
                    "Simplicity is about subtracting the obvious and adding the meaningful."
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Top 3 Priorities"),
                TemplateBlockSpec(BlockType.TODO, "Finish deep-work writing draft", checked = false),
                TemplateBlockSpec(BlockType.TODO, "Clear inbox and review calendar", checked = false),
                TemplateBlockSpec(BlockType.TODO, "Ship weekly progress update", checked = false),
                TemplateBlockSpec(BlockType.DIVIDER, ""),
                TemplateBlockSpec(
                    BlockType.TOGGLE,
                    "Monday & Tuesday Focus",
                    secondaryContent = "• Morning: Deep architecture work\n• Afternoon: Reviews & syncs",
                    expanded = true
                ),
                TemplateBlockSpec(
                    BlockType.TOGGLE,
                    "Wednesday – Friday Focus",
                    secondaryContent = "• Polish deliverables\n• Retrospect & prepare next week",
                    expanded = false
                ),
            )
        ),
        WorkspaceTemplate(
            id = "book_notes",
            title = "Book Notes",
            description = "Editorial serif reading notes with quotes & lessons",
            icon = "📖",
            coverKey = "dusk",
            category = "Reading",
            fontStyle = PageFontStyle.SERIF,
            tags = listOf("reading", "notes"),
            blocks = listOf(
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Author: —  •  Finished: —  •  Rating: ★★★★☆",
                    secondaryContent = "📚",
                    colorTag = "amber"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Core Summary"),
                TemplateBlockSpec(
                    BlockType.PARAGRAPH,
                    "In three sentences, capture the central argument of this book and why it resonated."
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Favorite Quotes"),
                TemplateBlockSpec(BlockType.QUOTE, "Paste a memorable passage here to revisit later."),
                TemplateBlockSpec(BlockType.HEADING_2, "Key Takeaways"),
                TemplateBlockSpec(BlockType.BULLET, "Practical idea #1 to apply this week"),
                TemplateBlockSpec(BlockType.BULLET, "Mental model #2 worth keeping in mind"),
            )
        ),
        WorkspaceTemplate(
            id = "bug_report",
            title = "Bug Report",
            description = "Repro steps, severity callout, and log snippet",
            icon = "🐞",
            coverKey = "grad_warm",
            category = "Engineering",
            fontStyle = PageFontStyle.MONO,
            tags = listOf("bug", "qa"),
            blocks = listOf(
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Severity: High  •  Platform: Android  •  Reproducible: Always",
                    secondaryContent = "⚠️",
                    colorTag = "rose"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Steps to Reproduce"),
                TemplateBlockSpec(BlockType.NUMBERED, "Open the affected screen"),
                TemplateBlockSpec(BlockType.NUMBERED, "Perform the triggering action"),
                TemplateBlockSpec(BlockType.NUMBERED, "Observe unexpected behavior"),
                TemplateBlockSpec(BlockType.HEADING_2, "Logs"),
                TemplateBlockSpec(
                    BlockType.CODE,
                    "// Paste stack trace or debug log here",
                    secondaryContent = "log"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Expected vs Actual"),
                TemplateBlockSpec(BlockType.PARAGRAPH, "Describe what should happen instead."),
            )
        ),
        WorkspaceTemplate(
            id = "journal_entry",
            title = "Daily Journal",
            description = "Calm reflection prompt with gratitude & highlights",
            icon = "🌿",
            coverKey = "botanical",
            category = "Personal",
            fontStyle = PageFontStyle.SERIF,
            tags = listOf("journal", "daily"),
            blocks = listOf(
                TemplateBlockSpec(BlockType.HEADING_2, "Morning Intention"),
                TemplateBlockSpec(BlockType.PARAGRAPH, "What would make today feel calm and meaningful?"),
                TemplateBlockSpec(BlockType.HEADING_2, "Highlights"),
                TemplateBlockSpec(BlockType.BULLET, "One small win worth remembering"),
                TemplateBlockSpec(BlockType.BULLET, "Something new I learned today"),
                TemplateBlockSpec(BlockType.DIVIDER, ""),
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Grateful for quiet focus, clean tools, and good momentum.",
                    secondaryContent = "✨",
                    colorTag = "sage"
                ),
            )
        )
    )
}
