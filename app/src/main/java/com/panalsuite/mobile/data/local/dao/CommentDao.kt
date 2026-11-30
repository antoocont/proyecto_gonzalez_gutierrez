package com.panalsuite.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.panalsuite.mobile.data.local.entity.CommentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommentDao {

    @Insert
    suspend fun insert(comment: CommentEntity): Long

    @Insert
    suspend fun insertAll(comments: List<CommentEntity>)

    @Upsert
    suspend fun upsert(comment: CommentEntity)

    @Upsert
    suspend fun upsertAll(comments: List<CommentEntity>)

    @Query("SELECT * FROM comments WHERE ticketId = :ticketId ORDER BY createdAt ASC")
    fun observeByTicket(ticketId: Long): Flow<List<CommentEntity>>

    @Query("DELETE FROM comments WHERE ticketId = :ticketId")
    suspend fun deleteByTicket(ticketId: Long)

    @Query("DELETE FROM comments WHERE id = :commentId")
    suspend fun deleteById(commentId: Long)
}