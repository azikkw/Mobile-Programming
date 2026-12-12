package com.pickup.mobile.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pickup.mobile.PickUpApp
import com.pickup.mobile.data.repository.PublishResult

/**
 * Background job that publishes one game draft (POST /games).
 * Runs only with a network connection; temporary failures are retried with exponential backoff,
 * and the user gets a notification with the final result.
 */
class PublishDraftWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val localId = inputData.getLong(KEY_DRAFT_ID, NO_ID)
        if (localId == NO_ID) {
            return Result.failure()
        }

        val container = (applicationContext as PickUpApp).container
        val drafts = container.draftRepository
        val notifier = container.notifier

        return when (val result = drafts.publish(localId)) {
            is PublishResult.Published -> {
                notifier.showGamePublished(result.gameId, result.title)
                Result.success()
            }
            is PublishResult.Rejected -> {
                notifier.showPublishFailed(localId, result.title, result.reason)
                Result.failure()
            }
            is PublishResult.Retry -> {
                if (runAttemptCount + 1 >= MAX_ATTEMPTS) {
                    val reason = "Could not reach the server after $MAX_ATTEMPTS attempts. ${result.reason}"
                    drafts.markFailed(localId, reason)
                    notifier.showPublishFailed(localId, result.title, reason)
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
            PublishResult.Missing -> Result.success()
        }
    }

    companion object {
        const val KEY_DRAFT_ID = "draft_id"
        private const val NO_ID = -1L
        private const val MAX_ATTEMPTS = 5
    }
}
