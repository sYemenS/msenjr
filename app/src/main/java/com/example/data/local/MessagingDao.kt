package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessagingDao {

    @Query("SELECT * FROM conversations WHERE visitorUid = :visitorUid ORDER BY lastMessageAt DESC")
    fun getConversationsForVisitor(visitorUid: String): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversations " +
            "WHERE visitorUid = :uid OR matchmakerUsername = :uid OR id LIKE '%' || :uid || '%' " +
            "ORDER BY lastMessageAt DESC"
    )
    fun getConversationsForParticipant(uid: String): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversations " +
            "WHERE matchmakerId = :matchmakerId " +
            "OR (matchmakerUsername != '' AND matchmakerUsername = :matchmakerUsername) " +
            "OR visitorUid = :participantUid " +
            "OR id LIKE '%' || :participantUid || '%' " +
            "ORDER BY lastMessageAt DESC"
    )
    fun getConversationsForMatchmaker(
        matchmakerId: Long,
        matchmakerUsername: String,
        participantUid: String = ""
    ): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun getAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversationById(conversationId: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    fun observeConversationById(conversationId: String): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<ConversationEntity>)

    @Query("UPDATE conversations SET unreadByVisitor = 0 WHERE id = :conversationId")
    suspend fun clearUnreadForVisitor(conversationId: String)

    @Query("UPDATE conversations SET unreadByMatchmaker = 0 WHERE id = :conversationId")
    suspend fun clearUnreadForMatchmaker(conversationId: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun getMessagesForConversation(conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET status = 'read' WHERE conversationId = :conversationId AND senderRole != :readerRole AND status != 'read'")
    suspend fun markIncomingMessagesAsRead(conversationId: String, readerRole: String)

    @Query("UPDATE chat_messages SET status = 'read' WHERE conversationId = :conversationId AND senderId != :readerUid AND status != 'read'")
    suspend fun markIncomingMessagesAsReadByUid(conversationId: String, readerUid: String)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)
}
