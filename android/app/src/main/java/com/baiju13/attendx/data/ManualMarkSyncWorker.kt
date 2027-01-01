package com.baiju13.attendx.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.concurrent.TimeUnit

class ManualMarkSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.get(applicationContext).classDao()
        val pending = dao.pendingManualMarks()
        if (pending.isEmpty()) return Result.success()

        val tokenStore = TokenStore(applicationContext)
        tokenStore.accessToken.first()
        if (tokenStore.cachedAccessToken == null) return Result.failure()

        val api = ApiClient.create(tokenStore)
        var retry = false
        var synced = 0

        for (mark in pending) {
            try {
                val response = api.manualMark(
                    mark.sessionId,
                    ManualMarkRequest(mark.studentId, mark.status)
                )
                when {
                    response.isSuccessful -> { dao.deletePendingManualMark(mark.sessionId, mark.studentId); synced++ }
                    response.code() in listOf(400, 403, 404) ->
                        dao.deletePendingManualMark(mark.sessionId, mark.studentId)
                    else -> retry = true
                }
            } catch (e: IOException) {
                retry = true
            }
        }
        SyncNotifier.notifySynced(applicationContext, synced)
        return if (retry) Result.retry() else Result.success()
    }

    companion object {
        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<ManualMarkSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "manual_mark_sync",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}