package com.example.expensetracker.data

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.work.*
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

object LocalExportManager {
    suspend fun csv(database:ExpenseDatabase):String {
        val rows=database.transactions().allForBackup().filter{!it.deleted}.sortedByDescending{it.occurredAt}
        fun quote(value:String)= "\""+value.replace("\"","\"\"")+"\""
        return buildString { appendLine("id,type,amount,currency,date,category_id,account_id,destination_account_id,notes");rows.forEach{appendLine(listOf(it.id,it.kind,BigDecimal.valueOf(it.amountMinor,2).toPlainString(),it.currency,DateFormat.getDateTimeInstance().format(Date(it.occurredAt)),it.categoryId.orEmpty(),it.accountId.orEmpty(),it.toAccountId.orEmpty(),it.notes).joinToString(","){quote(it)})} }
    }
    suspend fun pdf(database:ExpenseDatabase):ByteArray {
        val rows=database.transactions().allForBackup().filter{!it.deleted}.sortedByDescending{it.occurredAt}
        val doc=PdfDocument();val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(35,69,53);textSize=18f;typeface=android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.BOLD)}
        var pageNumber=0;var page:PdfDocument.Page?=null;var canvas:android.graphics.Canvas?=null;var y=0f
        fun begin(){pageNumber++;page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNumber).create());canvas=page!!.canvas;y=46f;paint.textSize=18f;paint.color=android.graphics.Color.rgb(35,69,53);canvas!!.drawText("Pocket Ledger · Transaction Export",36f,y,paint);y+=28f;paint.textSize=10f;paint.color=android.graphics.Color.DKGRAY;canvas!!.drawText("Date                         Type             Amount                 Notes",36f,y,paint);y+=18f}
        begin()
        rows.forEach { item ->
            if(y>800){doc.finishPage(page!!);begin()}
            val date=DateFormat.getDateInstance().format(Date(item.occurredAt));val amount=BigDecimal.valueOf(item.amountMinor,2).toPlainString();val title=item.notes.ifBlank{item.kind}.take(35)
            paint.color=android.graphics.Color.DKGRAY;canvas!!.drawText("${date.take(18).padEnd(18)}  ${item.kind.padEnd(12)}  ${item.currency} ${amount.padEnd(12)}  $title",36f,y,paint);y+=18f
        }
        doc.finishPage(page!!);val out=ByteArrayOutputStream();doc.writeTo(out);doc.close();return out.toByteArray()
    }
}
fun scheduleLocalBackup(context:Context,enabled:Boolean,intervalHours:Int=24,startAt:Long=System.currentTimeMillis(),preferredHour:Int=9,preferredMinute:Int=0) {
    val work=WorkManager.getInstance(context)
    if(!enabled){work.cancelUniqueWork("scheduled-local-backup");return}
    val hours=intervalHours.coerceIn(6,24*90)
    val firstRun=java.util.Calendar.getInstance().apply{timeInMillis=startAt;set(java.util.Calendar.HOUR_OF_DAY,preferredHour.coerceIn(0,23));set(java.util.Calendar.MINUTE,preferredMinute.coerceIn(0,59));set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0);if(timeInMillis<System.currentTimeMillis())add(java.util.Calendar.DAY_OF_YEAR,1)}.timeInMillis
    val delay=(firstRun-System.currentTimeMillis()).coerceAtLeast(0L)
    val request=PeriodicWorkRequestBuilder<com.example.expensetracker.sync.BackupWorker>(hours.toLong(),TimeUnit.HOURS).setInitialDelay(delay,TimeUnit.MILLISECONDS).setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.MINUTES).build()
    work.enqueueUniquePeriodicWork("scheduled-local-backup",ExistingPeriodicWorkPolicy.UPDATE,request)
}
