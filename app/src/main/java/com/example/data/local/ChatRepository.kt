package com.example.data.local

import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalLevel
import com.example.ui.state.VocationalProgressSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

open class ChatRepository(
    private val chatDao: ChatDao
) {
    fun observeConversations(): Flow<List<ConversationEntity>> = chatDao.observeConversations()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        chatDao.observeMessages(conversationId)

    fun observeFavorites(): Flow<List<FavoriteEntity>> = chatDao.observeFavorites()

    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> = chatDao.observeSearchHistory()

    fun observeVocationalProgress(): Flow<VocationalProgressSnapshot> =
        chatDao.observeVocationalProgress().map { rows ->
            val latest = rows.firstOrNull()
            VocationalProgressSnapshot(
                completedKeys = rows.mapTo(linkedSetOf()) { it.progressKey },
                lastDomainName = latest?.domainName,
                lastLevelName = latest?.levelName,
                lastUpdatedAtMs = latest?.completedAt ?: 0L
            )
        }

    suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
        chatDao.getMessagesSnapshot(conversationId)

    suspend fun getConversationById(id: Long): ConversationEntity? =
        chatDao.getConversationById(id)

    suspend fun createConversation(title: String, subjectMode: String): Long {
        val now = System.currentTimeMillis()
        return chatDao.insertConversation(
            ConversationEntity(
                title = title.trim().take(72).ifBlank { "Nouvelle conversation" },
                subjectMode = subjectMode,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateConversationHeader(id: Long, title: String) {
        chatDao.updateConversationHeader(
            id = id,
            title = title.trim().take(72).ifBlank { "Nouvelle conversation" },
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateConversationMode(id: Long, subjectMode: String) {
        chatDao.updateConversationMode(
            id = id,
            mode = subjectMode,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        imagePath: String? = null,
        attachmentLabel: String? = null,
        attachmentMime: String? = null,
        webGrounded: Boolean = false,
        sourcesSummary: String? = null,
        isError: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val id = chatDao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                imagePath = imagePath,
                attachmentLabel = attachmentLabel,
                attachmentMime = attachmentMime,
                webGrounded = webGrounded,
                sourcesSummary = sourcesSummary,
                isError = isError,
                createdAt = now
            )
        )
        chatDao.touchConversation(conversationId, now)
        return id
    }

    suspend fun deleteMessage(id: Long) = chatDao.deleteMessageById(id)

    suspend fun clearConversation(conversationId: Long) {
        val paths = chatDao.getImagePathsForConversation(conversationId)
        chatDao.clearMessagesForConversation(conversationId)
        chatDao.updateConversationHeader(
            id = conversationId,
            title = "Nouvelle conversation",
            updatedAt = System.currentTimeMillis()
        )
        deleteFilesQuietly(paths)
    }

    suspend fun deleteConversation(conversationId: Long) {
        val paths = chatDao.getImagePathsForConversation(conversationId)
        chatDao.deleteConversationById(conversationId)
        deleteFilesQuietly(paths)
    }

    suspend fun deleteAllConversations() {
        val paths = chatDao.getAllImagePaths()
        chatDao.deleteAllConversations()
        deleteFilesQuietly(paths)
    }

    suspend fun saveFavorite(title: String, content: String, space: String): Long {
        val cleanTitle = title.trim().take(90).ifBlank { "Note sauvegardée" }
        return chatDao.insertFavorite(
            FavoriteEntity(
                title = cleanTitle,
                content = content.trim(),
                space = space,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteFavorite(id: Long) = chatDao.deleteFavoriteById(id)

    suspend fun clearFavorites() = chatDao.deleteAllFavorites()

    suspend fun addSearchHistory(query: String, summary: String): Long {
        return chatDao.insertSearchHistory(
            SearchHistoryEntity(
                query = query.trim().take(160),
                summary = summary.trim().take(600),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSearchHistory(id: Long) = chatDao.deleteSearchHistoryById(id)

    suspend fun clearSearchHistory() = chatDao.deleteAllSearchHistory()

    suspend fun markVocationalCompleted(
        domain: VocationalDomain,
        level: VocationalLevel,
        activity: VocationalActivity
    ) {
        val key = VocationalProgressSnapshot.progressKey(domain, level, activity)
        chatDao.upsertVocationalProgress(
            VocationalProgressEntity(
                progressKey = key,
                domainName = domain.name,
                levelName = level.name,
                activityName = activity.name,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleVocationalCompleted(
        domain: VocationalDomain,
        level: VocationalLevel,
        activity: VocationalActivity,
        currentlyCompleted: Boolean
    ) {
        val key = VocationalProgressSnapshot.progressKey(domain, level, activity)
        if (currentlyCompleted) {
            chatDao.deleteVocationalProgress(key)
        } else {
            markVocationalCompleted(domain, level, activity)
        }
    }

    suspend fun resetVocationalProgress() = chatDao.resetVocationalProgress()

    private fun deleteFilesQuietly(paths: List<String>) {
        paths.forEach { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }
}
