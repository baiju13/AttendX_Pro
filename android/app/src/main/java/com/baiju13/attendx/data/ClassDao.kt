package com.baiju13.attendx.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClassDao {

    @Query("SELECT * FROM cached_classes ORDER BY subjectCode")
    fun observeClasses(): Flow<List<CachedClassEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(classes: List<CachedClassEntity>)

    @Query("DELETE FROM cached_classes")
    suspend fun clearAll()

    @Query("SELECT * FROM cached_summaries")
    suspend fun summaries(): List<CachedSummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummaries(summaries: List<CachedSummaryEntity>)

    @Query("DELETE FROM cached_summaries")
    suspend fun clearSummaries()

    @Query("SELECT * FROM cached_history ORDER BY markedAt DESC")
    suspend fun history(): List<CachedHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(records: List<CachedHistoryEntity>)

    @Query("DELETE FROM cached_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM cached_teacher_classes ORDER BY subjectCode")
    suspend fun teacherClasses(): List<CachedTeacherClassEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherClasses(classes: List<CachedTeacherClassEntity>)

    @Query("DELETE FROM cached_teacher_classes")
    suspend fun clearTeacherClasses()

    @Query("SELECT * FROM pending_manual_marks ORDER BY createdAt")
    suspend fun pendingManualMarks(): List<PendingManualMarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingManualMark(mark: PendingManualMarkEntity)

    @Query("DELETE FROM pending_manual_marks WHERE sessionId = :sessionId AND studentId = :studentId")
    suspend fun deletePendingManualMark(sessionId: String, studentId: String)

    @Query("SELECT COUNT(*) FROM pending_manual_marks")
    fun observePendingCount(): Flow<Int>
}