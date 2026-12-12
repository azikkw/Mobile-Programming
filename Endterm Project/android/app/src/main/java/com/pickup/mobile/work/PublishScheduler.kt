package com.pickup.mobile.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** Puts draft publishing into WorkManager: it survives app restarts and waits for a network connection. */
class PublishScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context)

    fun enqueue(localId: Long) {
        val request = OneTimeWorkRequestBuilder<PublishDraftWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .setInputData(workDataOf(PublishDraftWorker.KEY_DRAFT_ID to localId))
            .addTag(TAG)
            .build()

        // One job per draft: publishing the same draft twice replaces the waiting job instead of creating a duplicate.
        workManager.enqueueUniqueWork(uniqueName(localId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(localId: Long) {
        workManager.cancelUniqueWork(uniqueName(localId))
    }

    private fun uniqueName(localId: Long): String = "publish-draft-$localId"

    private companion object {
        const val TAG = "publish-draft"
        const val BACKOFF_SECONDS = 30L
    }
}
