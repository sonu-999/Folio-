package com.example.data

object MarkdownExporter {

    fun exportPage(page: FolioPage, blocks: List<PageBlock>): String = buildString {
        val heading = if (page.icon.isNotBlank()) "${page.icon} ${page.title.ifBlank { "Untitled" }}" else page.title.ifBlank { "Untitled" }
        appendLine("# $heading")
        if (page.tags.isNotEmpty()) {
            appendLine()
            appendLine("Tags: ${page.tags.joinToString(", ") { "`#$it`" }}")
        }
        appendLine()
        var numberedIndex = 1
        blocks.sortedBy { it.position }.forEach { block ->
            val type = block.resolvedType
            if (type != BlockType.NUMBERED) numberedIndex = 1
            when (type) {
                BlockType.PARAGRAPH -> appendLine(block.content)
                BlockType.HEADING_1 -> appendLine("# ${block.content}")
                BlockType.HEADING_2 -> appendLine("## ${block.content}")
                BlockType.HEADING_3 -> appendLine("### ${block.content}")
                BlockType.TODO -> {
                    val mark = if (block.checked) "x" else " "
                    appendLine("- [$mark] ${block.content}")
                }
                BlockType.BULLET -> appendLine("- ${block.content}")
                BlockType.NUMBERED -> {
                    appendLine("${numberedIndex}. ${block.content}")
                    numberedIndex++
                }
                BlockType.TOGGLE -> {
                    appendLine("<details>")
                    appendLine("<summary>${block.content}</summary>")
                    if (block.secondaryContent.isNotBlank()) {
                        appendLine()
                        appendLine(block.secondaryContent)
                    }
                    appendLine("</details>")
                }
                BlockType.QUOTE -> appendLine("> ${block.content}")
                BlockType.CALLOUT -> {
                    val emoji = block.secondaryContent.ifBlank { "💡" }
                    appendLine("> $emoji ${block.content}")
                }
                BlockType.CODE -> {
                    val lang = block.secondaryContent.ifBlank { "" }
                    appendLine("```$lang")
                    appendLine(block.content)
                    appendLine("```")
                }
                BlockType.DIVIDER -> appendLine("---")
                BlockType.SUBPAGE -> appendLine("- 📄 **${block.content.ifBlank { "Sub-page" }}**")
            }
            appendLine()
        }
    }.trimEnd()

    fun exportWorkspaceSummary(
        pages: List<FolioPage>,
        databases: List<FolioDatabase>
    ): String = buildString {
        appendLine("# Folio Workspace Export")
        appendLine()
        appendLine("Exported from Folio — Free & Open-Source Workspace")
        appendLine()
        appendLine("## Pages (${pages.count { !it.trashed }})")
        pages.filter { !it.trashed }.forEach { page ->
            val indent = if (page.parentPageId.isNotBlank()) "  " else ""
            appendLine("$indent- ${page.icon} **${page.title.ifBlank { "Untitled" }}**")
            if (page.snippet.isNotBlank()) {
                appendLine("$indent  ${page.snippet}")
            }
        }
        appendLine()
        appendLine("## Databases (${databases.count { !it.trashed }})")
        databases.filter { !it.trashed }.forEach { db ->
            appendLine("- ${db.icon} **${db.title}** (${db.resolvedView.label} view)")
            if (db.description.isNotBlank()) {
                appendLine("  ${db.description}")
            }
        }
    }.trimEnd()
}
