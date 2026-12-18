package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FolioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your workspace.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun metaDoc(uid: String) = userDoc(uid).collection("meta").document("workspace")
    private fun pagesCol(uid: String) = userDoc(uid).collection("pages")
    private fun blocksCol(uid: String, pageId: String) =
        pagesCol(uid).document(pageId).collection("blocks")
    private fun dbsCol(uid: String) = userDoc(uid).collection("databases")
    private fun recordsCol(uid: String, dbId: String) =
        dbsCol(uid).document(dbId).collection("records")

    // -------------------- Real-time Observers --------------------

    fun observeWorkspaceMeta(uid: String): Flow<WorkspaceMeta?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/meta/workspace"
        emitAll(
            metaDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            WorkspaceMeta::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePages(uid: String): Flow<List<FolioPage>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/pages"
        emitAll(
            pagesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        FolioPage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FolioPage> { it.position }.thenByDescending { it.updatedAt?.seconds ?: 0L })
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBlocks(uid: String, pageId: String): Flow<List<PageBlock>> = flow {
        require(uid.isNotBlank() && pageId.isNotBlank()) { "IDs must not be blank" }
        val path = "users/$uid/pages/$pageId/blocks"
        emitAll(
            blocksCol(uid, pageId)
                .orderBy("position", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PageBlock::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDatabases(uid: String): Flow<List<FolioDatabase>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/databases"
        emitAll(
            dbsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        FolioDatabase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecords(uid: String, dbId: String): Flow<List<DatabaseRecord>> = flow {
        require(uid.isNotBlank() && dbId.isNotBlank()) { "IDs must not be blank" }
        val path = "users/$uid/databases/$dbId/records"
        emitAll(
            recordsCol(uid, dbId)
                .orderBy("position", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatabaseRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // -------------------- Workspace Meta & Seed --------------------

    suspend fun ensureWorkspaceSeeded(displayName: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/meta/workspace"
        return try {
            val uid = requireUserId()
            val metaRef = metaDoc(uid)
            path = metaRef.path
            val metaSnap = metaRef.get().await()
            if (metaSnap.exists() && metaSnap.getBoolean("seeded") == true) {
                return Result.success(Unit)
            }
            val cleanName = (displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { "$it's Folio" } ?: "My Folio").take(60)

            val existingPages = pagesCol(uid).limit(1).get().await()
            if (!existingPages.isEmpty) {
                if (!metaSnap.exists()) {
                    metaRef.set(
                        mapOf(
                            "userId" to uid,
                            "seeded" to true,
                            "themeMode" to ThemeMode.SYSTEM.name,
                            "workspaceName" to cleanName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    metaRef.update(
                        mapOf(
                            "seeded" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                return Result.success(Unit)
            }

            // Seed starter welcome page + nested sub-page + reading list + sample database
            val welcomeId = "welcome_folio"
            val guideSubId = "keyboard_shortcuts"
            val readingId = "reading_list"
            val tasksDbId = "project_tasks"

            val batch = db.batch()
            batch.set(
                metaRef,
                mapOf(
                    "userId" to uid,
                    "seeded" to true,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "workspaceName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            batch.set(
                pagesCol(uid).document(welcomeId),
                createPageMap(
                    uid = uid,
                    title = "Welcome to Folio",
                    icon = "✨",
                    coverKey = "architecture",
                    parentPageId = "",
                    fontStyle = PageFontStyle.SANS,
                    favorite = true,
                    tags = listOf("guide", "open-source"),
                    snippet = "Your free, open-source block workspace for notes, docs, and databases.",
                    position = 0L
                )
            )

            val welcomeBlocks = listOf(
                TemplateBlockSpec(
                    BlockType.CALLOUT,
                    "Folio is free, open source (MIT), and ad-free. Every note syncs securely to your account with offline caching.",
                    secondaryContent = "🌿",
                    colorTag = "sage"
                ),
                TemplateBlockSpec(BlockType.HEADING_2, "Try these blocks"),
                TemplateBlockSpec(BlockType.TODO, "Tap a checkbox to complete a task", checked = true),
                TemplateBlockSpec(BlockType.TODO, "Type / or tap + Add Block to insert headings, callouts, code, or sub-pages", checked = false),
                TemplateBlockSpec(BlockType.TODO, "Switch this page font to Serif or Mono using the style menu", checked = false),
                TemplateBlockSpec(
                    BlockType.TOGGLE,
                    "What makes Folio different?",
                    secondaryContent = "• Zero paywalls or upsells\n• 13 interactive block types\n• Table, Kanban Board & List databases\n• Instant Markdown export & share sheet",
                    expanded = true
                ),
                TemplateBlockSpec(
                    BlockType.SUBPAGE,
                    "Tips & Markdown Guide",
                    secondaryContent = "📘"
                ),
                TemplateBlockSpec(
                    BlockType.QUOTE,
                    "Your mind is for having ideas, not holding them."
                ),
            )
            welcomeBlocks.forEachIndexed { idx, spec ->
                val blockRef = blocksCol(uid, welcomeId).document("w_blk_$idx")
                batch.set(
                    blockRef,
                    createBlockMap(
                        uid = uid,
                        pageId = welcomeId,
                        blockType = spec.blockType,
                        content = spec.content,
                        secondaryContent = spec.secondaryContent,
                        checked = spec.checked,
                        expanded = spec.expanded,
                        colorTag = spec.colorTag,
                        linkedPageId = if (spec.blockType == BlockType.SUBPAGE) guideSubId else "",
                        position = idx.toLong()
                    )
                )
            }

            // Nested sub-page
            batch.set(
                pagesCol(uid).document(guideSubId),
                createPageMap(
                    uid = uid,
                    title = "Tips & Markdown Guide",
                    icon = "📘",
                    coverKey = "botanical",
                    parentPageId = welcomeId,
                    fontStyle = PageFontStyle.SERIF,
                    favorite = false,
                    tags = listOf("markdown", "docs"),
                    snippet = "How to nest pages, export clean GitHub-flavored Markdown, and organize blocks.",
                    position = 1L
                )
            )
            listOf(
                TemplateBlockSpec(BlockType.HEADING_2, "Nested Pages"),
                TemplateBlockSpec(BlockType.PARAGRAPH, "Create sub-pages inside any document to build a clean wiki hierarchy. Breadcrumbs at the top let you jump right back."),
                TemplateBlockSpec(BlockType.HEADING_2, "Clean Markdown Export"),
                TemplateBlockSpec(
                    BlockType.CODE,
                    "# Weekly Sync\n- [x] Draft roadmap\n- [ ] Ship v1.0 release\n> Keep docs portable.",
                    secondaryContent = "markdown"
                ),
                TemplateBlockSpec(BlockType.BULLET, "Open the ⋮ page menu and tap Export Markdown to share anywhere."),
                TemplateBlockSpec(BlockType.BULLET, "Move pages to Trash anytime and restore them in Settings."),
            ).forEachIndexed { idx, spec ->
                batch.set(
                    blocksCol(uid, guideSubId).document("g_blk_$idx"),
                    createBlockMap(
                        uid = uid,
                        pageId = guideSubId,
                        blockType = spec.blockType,
                        content = spec.content,
                        secondaryContent = spec.secondaryContent,
                        position = idx.toLong()
                    )
                )
            }

            // Reading list page
            batch.set(
                pagesCol(uid).document(readingId),
                createPageMap(
                    uid = uid,
                    title = "Reading & Ideas",
                    icon = "📖",
                    coverKey = "dusk",
                    parentPageId = "",
                    fontStyle = PageFontStyle.SERIF,
                    favorite = true,
                    tags = listOf("reading", "ideas"),
                    snippet = "Quiet collection of favorite essays, books, and design notes.",
                    position = 2L
                )
            )
            listOf(
                TemplateBlockSpec(BlockType.CALLOUT, "Switch font styles per page for essays, technical specs, or journals.", secondaryContent = "✍️", colorTag = "amber"),
                TemplateBlockSpec(BlockType.HEADING_2, "Currently Reading"),
                TemplateBlockSpec(BlockType.TODO, "The Design of Everyday Things — Don Norman", checked = true),
                TemplateBlockSpec(BlockType.TODO, "Working in Public — Nadia Eghbal", checked = false),
                TemplateBlockSpec(BlockType.TODO, "A Pattern Language — Christopher Alexander", checked = false),
            ).forEachIndexed { idx, spec ->
                batch.set(
                    blocksCol(uid, readingId).document("r_blk_$idx"),
                    createBlockMap(
                        uid = uid,
                        pageId = readingId,
                        blockType = spec.blockType,
                        content = spec.content,
                        secondaryContent = spec.secondaryContent,
                        checked = spec.checked,
                        colorTag = spec.colorTag,
                        position = idx.toLong()
                    )
                )
            }

            // Starter Database
            batch.set(
                dbsCol(uid).document(tasksDbId),
                mapOf(
                    "userId" to uid,
                    "title" to "Project Board",
                    "icon" to "🗂️",
                    "description" to "Track tasks across Kanban board, Table, and List views.",
                    "defaultView" to DatabaseViewType.BOARD.name,
                    "favorite" to true,
                    "trashed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val starterRecords = listOf(
                Triple("Design open-source roadmap", RecordStatus.DONE, RecordPriority.HIGH) to "Outline v1 milestones and contributor guide.",
                Triple("Draft release changelog", RecordStatus.REVIEW, RecordPriority.MEDIUM) to "Summarize block editor, Kanban views, and Markdown export.",
                Triple("Organize weekly reading notes", RecordStatus.IN_PROGRESS, RecordPriority.MEDIUM) to "Migrate highlights into nested sub-pages.",
                Triple("Review mobile accessibility", RecordStatus.TO_DO, RecordPriority.URGENT) to "Double-check touch targets, contrast, and screen reader labels.",
                Triple("Plan backup export workflow", RecordStatus.TO_DO, RecordPriority.LOW) to "Test sharing complete workspace Markdown summary.",
            )
            starterRecords.forEachIndexed { idx, (meta, notes) ->
                batch.set(
                    recordsCol(uid, tasksDbId).document("seed_rec_$idx"),
                    mapOf(
                        "userId" to uid,
                        "databaseId" to tasksDbId,
                        "title" to meta.first,
                        "notes" to notes,
                        "status" to meta.second.name,
                        "priority" to meta.third.name,
                        "dueDate" to when (idx) {
                            0 -> "2026-12-15"
                            1 -> "2026-12-20"
                            2 -> "2026-12-22"
                            3 -> "2026-12-24"
                            else -> "2026-12-30"
                        },
                        "tags" to when (idx) {
                            0 -> listOf("roadmap", "oss")
                            1 -> listOf("docs")
                            2 -> listOf("personal")
                            3 -> listOf("a11y", "qa")
                            else -> listOf("backup")
                        },
                        "position" to idx.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/meta/workspace"
        return try {
            val uid = requireUserId()
            val ref = metaDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "themeMode" to mode.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "seeded" to false,
                        "themeMode" to mode.name,
                        "workspaceName" to "My Folio",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------- Pages CRUD --------------------

    suspend fun createPage(
        title: String = "Untitled",
        icon: String = "📄",
        coverKey: String = "",
        parentPageId: String = "",
        fontStyle: PageFontStyle = PageFontStyle.SANS,
        tags: List<String> = emptyList(),
        starterBlocks: List<TemplateBlockSpec> = listOf(
            TemplateBlockSpec(BlockType.PARAGRAPH, "")
        ),
        position: Long = System.currentTimeMillis() / 1000L % 900000L
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages"
        return try {
            val uid = requireUserId()
            val pageRef = pagesCol(uid).document()
            path = pageRef.path
            val snippet = starterBlocks.firstOrNull { it.content.isNotBlank() }?.content?.take(220) ?: ""
            val batch = db.batch()
            batch.set(
                pageRef,
                createPageMap(
                    uid = uid,
                    title = title.trim().take(200),
                    icon = icon.take(16),
                    coverKey = coverKey.take(40),
                    parentPageId = parentPageId.take(128),
                    fontStyle = fontStyle,
                    favorite = false,
                    tags = tags.take(10).map { it.trim().take(24) }.filter { it.isNotEmpty() },
                    snippet = snippet,
                    position = position.coerceIn(0L, 1_000_000L)
                )
            )
            starterBlocks.forEachIndexed { idx, spec ->
                val blkRef = blocksCol(uid, pageRef.id).document()
                batch.set(
                    blkRef,
                    createBlockMap(
                        uid = uid,
                        pageId = pageRef.id,
                        blockType = spec.blockType,
                        content = spec.content.take(10_000),
                        secondaryContent = spec.secondaryContent.take(4_000),
                        checked = spec.checked,
                        expanded = spec.expanded,
                        colorTag = spec.colorTag.take(32),
                        position = idx.toLong()
                    )
                )
            }
            batch.commit().await()
            Result.success(pageRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPageFromTemplate(template: WorkspaceTemplate, parentPageId: String = ""): Result<String> =
        createPage(
            title = template.title,
            icon = template.icon,
            coverKey = template.coverKey,
            parentPageId = parentPageId,
            fontStyle = template.fontStyle,
            tags = template.tags,
            starterBlocks = template.blocks
        )

    suspend fun updatePageFields(pageId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId"
        return try {
            val uid = requireUserId()
            require(pageId.isNotBlank()) { "Page ID must not be blank" }
            val ref = pagesCol(uid).document(pageId)
            path = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun duplicatePage(source: FolioPage, blocks: List<PageBlock>): Result<String> =
        createPage(
            title = if (source.title.isBlank()) "Untitled Copy" else "${source.title} (Copy)".take(200),
            icon = source.icon,
            coverKey = source.coverKey,
            parentPageId = source.parentPageId,
            fontStyle = source.resolvedFontStyle,
            tags = source.tags,
            starterBlocks = if (blocks.isEmpty()) {
                listOf(TemplateBlockSpec(BlockType.PARAGRAPH, ""))
            } else {
                blocks.map {
                    TemplateBlockSpec(
                        blockType = it.resolvedType,
                        content = it.content,
                        secondaryContent = it.secondaryContent,
                        checked = it.checked,
                        expanded = it.expanded,
                        colorTag = it.colorTag
                    )
                }
            }
        )

    suspend fun deletePagePermanently(pageId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId"
        return try {
            val uid = requireUserId()
            val ref = pagesCol(uid).document(pageId)
            path = ref.path
            val blocks = blocksCol(uid, pageId).get().await()
            val batch = db.batch()
            blocks.documents.forEach { batch.delete(it.reference) }
            batch.delete(ref)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun emptyTrash(trashedPageIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages"
        return try {
            val uid = requireUserId()
            for (pageId in trashedPageIds) {
                val res = deletePagePermanently(pageId)
                if (res.isFailure) return res
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- Blocks CRUD --------------------

    suspend fun addBlock(
        pageId: String,
        blockType: BlockType,
        content: String = "",
        secondaryContent: String = "",
        colorTag: String = "",
        linkedPageId: String = "",
        position: Long
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId/blocks"
        return try {
            val uid = requireUserId()
            val ref = blocksCol(uid, pageId).document()
            path = ref.path
            val defaultSecondary = when (blockType) {
                BlockType.CALLOUT -> if (secondaryContent.isBlank()) "💡" else secondaryContent
                BlockType.CODE -> if (secondaryContent.isBlank()) "kotlin" else secondaryContent
                else -> secondaryContent
            }
            val defaultColor = if (blockType == BlockType.CALLOUT && colorTag.isBlank()) "warm" else colorTag
            ref.set(
                createBlockMap(
                    uid = uid,
                    pageId = pageId,
                    blockType = blockType,
                    content = content.take(10_000),
                    secondaryContent = defaultSecondary.take(4_000),
                    checked = false,
                    expanded = blockType == BlockType.TOGGLE,
                    colorTag = defaultColor.take(32),
                    linkedPageId = linkedPageId.take(128),
                    position = position.coerceIn(0L, 1_000_000L)
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBlockFields(pageId: String, blockId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId/blocks/$blockId"
        return try {
            val uid = requireUserId()
            val ref = blocksCol(uid, pageId).document(blockId)
            path = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBlock(pageId: String, blockId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId/blocks/$blockId"
        return try {
            val uid = requireUserId()
            val ref = blocksCol(uid, pageId).document(blockId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun swapBlockPositions(
        pageId: String,
        firstId: String,
        firstNewPos: Long,
        secondId: String,
        secondNewPos: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/pages/$pageId/blocks"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                blocksCol(uid, pageId).document(firstId),
                mapOf("position" to firstNewPos.coerceIn(0L, 1_000_000L), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                blocksCol(uid, pageId).document(secondId),
                mapOf("position" to secondNewPos.coerceIn(0L, 1_000_000L), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun getBlocksOnce(uid: String, pageId: String): List<PageBlock> = try {
        blocksCol(uid, pageId)
            .orderBy("position", Query.Direction.ASCENDING)
            .get()
            .await()
            .toObjects(PageBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users/$uid/pages/$pageId/blocks")
        emptyList()
    }

    // -------------------- Databases & Records CRUD --------------------

    suspend fun createDatabase(
        title: String,
        icon: String = "🗂️",
        description: String = "",
        defaultView: DatabaseViewType = DatabaseViewType.BOARD
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifEmpty { "Untitled Database" }.take(120)
            val ref = dbsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "icon" to icon.take(16),
                    "description" to description.trim().take(500),
                    "defaultView" to defaultView.name,
                    "favorite" to false,
                    "trashed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDatabaseFields(dbId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases/$dbId"
        return try {
            val uid = requireUserId()
            val ref = dbsCol(uid).document(dbId)
            path = ref.path
            val safe = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDatabase(dbId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases/$dbId"
        return try {
            val uid = requireUserId()
            val records = recordsCol(uid, dbId).get().await()
            val batch = db.batch()
            records.documents.forEach { batch.delete(it.reference) }
            batch.delete(dbsCol(uid).document(dbId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createRecord(
        dbId: String,
        title: String,
        notes: String = "",
        status: RecordStatus = RecordStatus.TO_DO,
        priority: RecordPriority = RecordPriority.MEDIUM,
        dueDate: String = "",
        tags: List<String> = emptyList(),
        position: Long = System.currentTimeMillis() / 1000L % 900000L
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases/$dbId/records"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifEmpty { "Untitled Item" }.take(200)
            val ref = recordsCol(uid, dbId).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "databaseId" to dbId,
                    "title" to cleanTitle,
                    "notes" to notes.trim().take(4000),
                    "status" to status.name,
                    "priority" to priority.name,
                    "dueDate" to dueDate.trim().take(32),
                    "tags" to tags.take(8).map { it.trim().take(24) }.filter { it.isNotEmpty() },
                    "position" to position.coerceIn(0L, 1_000_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRecordFields(dbId: String, recordId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases/$dbId/records/$recordId"
        return try {
            val uid = requireUserId()
            val ref = recordsCol(uid, dbId).document(recordId)
            path = ref.path
            val safe = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecord(dbId: String, recordId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/databases/$dbId/records/$recordId"
        return try {
            val uid = requireUserId()
            val ref = recordsCol(uid, dbId).document(recordId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- Helpers --------------------

    private fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun createPageMap(
        uid: String,
        title: String,
        icon: String,
        coverKey: String,
        parentPageId: String,
        fontStyle: PageFontStyle,
        favorite: Boolean,
        tags: List<String>,
        snippet: String,
        position: Long
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title,
        "icon" to icon,
        "coverKey" to coverKey,
        "parentPageId" to parentPageId,
        "fontStyle" to fontStyle.name,
        "fullWidth" to false,
        "smallText" to false,
        "favorite" to favorite,
        "trashed" to false,
        "tags" to tags,
        "snippet" to snippet,
        "position" to position,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun createBlockMap(
        uid: String,
        pageId: String,
        blockType: BlockType,
        content: String,
        secondaryContent: String = "",
        checked: Boolean = false,
        expanded: Boolean = false,
        colorTag: String = "",
        linkedPageId: String = "",
        position: Long
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "pageId" to pageId,
        "blockType" to blockType.name,
        "content" to content,
        "secondaryContent" to secondaryContent,
        "checked" to checked,
        "expanded" to expanded,
        "colorTag" to colorTag,
        "linkedPageId" to linkedPageId,
        "position" to position,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
