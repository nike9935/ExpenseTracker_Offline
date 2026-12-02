package com.example.expensetracker.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.expensetracker.data.ExpenseDatabase
import com.example.expensetracker.data.LocalBackupManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class BackupWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params) {
    override suspend fun doWork():Result = try { val file=LocalBackupManager(applicationContext,ExpenseDatabase.get(applicationContext)).saveScheduledCopy();notify("Backup complete",file.name);Result.success() } catch(_:Exception) {
        applicationContext.getSharedPreferences("backup_history",Context.MODE_PRIVATE).edit().putString("last_status","failed").apply()
        notify("Backup failed","The scheduled backup will retry automatically")
        if(runAttemptCount<5)Result.retry() else Result.failure()
    }
    private fun notify(title:String,message:String){
        if(!applicationContext.getSharedPreferences("user_settings",Context.MODE_PRIVATE).getBoolean("notifications",true))return
        val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel("local_backups","Local backups",NotificationManager.IMPORTANCE_DEFAULT))
        runCatching{manager.notify(41,Notification.Builder(applicationContext,"local_backups").setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle(title).setContentText(message).setAutoCancel(true).build())}
    }
}
