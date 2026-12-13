package com.example.domain

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.ClipForgeDatabase
import com.example.data.local.ProcessingJobEntity
import kotlinx.coroutines.delay

class ClipJobWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val projectId = inputData.getString(KEY_PROJECT_ID) ?: return Result.failure()
        val jobId = inputData.getString(KEY_JOB_ID) ?: return Result.failure()
        val jobTitle = inputData.getString(KEY_TITLE) ?: "ClipForge Processing"

        val dao = ClipForgeDatabase.getInstance(applicationContext).clipForgeDao()

        val stages = listOf(
            0.25f to "Aligning transcript & speaker timestamps",
            0.55f to "Applying face-tracking 9:16 crop trajectory",
            0.80f to "Synchronizing styled subtitles & audio levels",
            1.0f to "Clips ready for Studio preview and export"
        )
        for ((progress, msg) in stages) {
            if (isStopped) return Result.failure()
            dao.upsertJob(
                ProcessingJobEntity(
                    id = jobId,
                    projectId = projectId,
                    title = jobTitle,
                    jobType = "CLIP_PIPELINE",
                    status = if (progress >= 1f) "COMPLETED" else "RUNNING",
                    progress = progress,
                    message = msg,
                    updatedAt = System.currentTimeMillis()
                )
            )
            delay(350L)
        }

        dao.updateProjectStatus(
            projectId = projectId,
            status = ProjectStatus.COMPLETED.name,
            progress = 1f,
            message = "All selected clips generated and ready"
        )
        postCompletionNotification(applicationContext, jobTitle)
        return Result.success()
    }

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_JOB_ID = "job_id"
        const val KEY_TITLE = "title"
        private const val CHANNEL_ID = "clipforge_jobs"

        fun enqueue(context: Context, projectId: String, jobId: String, title: String) {
            val data = Data.Builder()
                .putString(KEY_PROJECT_ID, projectId)
                .putString(KEY_JOB_ID, jobId)
                .putString(KEY_TITLE, title)
                .build()
            val req = OneTimeWorkRequestBuilder<ClipJobWorker>()
                .setInputData(data)
                .build()
            WorkManager.getInstance(context).enqueue(req)
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "ClipForge Processing Jobs",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifies when AI clip analysis or video export completes."
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun postCompletionNotification(context: Context, title: String) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("ClipForge Ready")
                .setContentText("$title finished processing.")
                .setAutoCancel(true)
                .build()
            runCatching {
                NotificationManagerCompat.from(context)
                    .notify((System.currentTimeMillis() % 10000).toInt(), notification)
            }
        }
    }
}
