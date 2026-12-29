package com.junkfood.seal

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.util.Log
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.util.NotificationUtil
import com.junkfood.seal.util.UpdateUtil
import com.junkfood.seal.util.makeToast
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

class NotificationActionReceiver : BroadcastReceiver(), KoinComponent {

    companion object {
        private const val TAG = "CancelReceiver"
        private const val PACKAGE_NAME_PREFIX = "com.junkfood.seal."

        const val ACTION_CANCEL_TASK = 0
        const val ACTION_ERROR_REPORT = 1
        const val ACTION_DOWNLOAD_APP_UPDATE = 2

        const val ACTION_KEY = PACKAGE_NAME_PREFIX + "action"
        const val RELEASE_TAG_KEY = PACKAGE_NAME_PREFIX + "releaseTag"
        const val TASK_ID_KEY = PACKAGE_NAME_PREFIX + "taskId"

        const val NOTIFICATION_ID_KEY = PACKAGE_NAME_PREFIX + "notificationId"
        const val ERROR_REPORT_KEY = PACKAGE_NAME_PREFIX + "error_report"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        val notificationIntent = intent ?: return
        val appContext = context?.applicationContext ?: App.context
        val notificationId = notificationIntent.getIntExtra(NOTIFICATION_ID_KEY, 0)
        val action = notificationIntent.getIntExtra(ACTION_KEY, ACTION_CANCEL_TASK)
        Log.d(TAG, "onReceive: $action")

        when (action) {
            ACTION_CANCEL_TASK -> {
                // Resolve the media downloader only for media-task cancellation actions.
                val downloader = get<DownloaderV2>()
                val taskId = notificationIntent.getStringExtra(TASK_ID_KEY)
                cancelTask(taskId, notificationId, downloader)
            }

            ACTION_ERROR_REPORT -> {
                val errorReport = notificationIntent.getStringExtra(ERROR_REPORT_KEY)
                if (!errorReport.isNullOrEmpty()) copyErrorReport(errorReport, notificationId)
            }

            ACTION_DOWNLOAD_APP_UPDATE -> {
                val releaseTag = notificationIntent.getStringExtra(RELEASE_TAG_KEY)
                if (releaseTag.isNullOrBlank()) {
                    Log.w(TAG, "Update notification did not include a release tag")
                    return
                }

                UpdateUtil.enqueueBackgroundAppUpdateFromNotification(appContext, releaseTag)
                    .onSuccess {
                        NotificationUtil.cancelAppUpdateAvailableNotification(
                            clearRememberedVersion = false,
                        )
                    }
                    .onFailure { error ->
                        Log.e(TAG, "Could not start KirinDL app update download", error)
                    }
            }
        }
    }

    private fun cancelTask(taskId: String?, notificationId: Int, downloader: DownloaderV2) {
        if (taskId.isNullOrEmpty()) return
        NotificationUtil.cancelNotification(notificationId)
        val res = downloader.cancel(taskId)
        if (res) {
            Log.d(TAG, "Task (id:$taskId) was killed.")
        } else {
            // todo: reserved for custom commands
            YoutubeDL.destroyProcessById(taskId)
            Downloader.onProcessCanceled(taskId)
        }
    }

    private fun copyErrorReport(error: String, notificationId: Int) {
        runCatching {
            App.clipboard.setPrimaryClip(ClipData.newPlainText(null, error))
            App.applicationScope.launch(Dispatchers.Main) {
                context.makeToast(R.string.error_copied)
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to copy error report to clipboard: ${e.message}")
        }
        NotificationUtil.cancelNotification(notificationId)
    }
}
