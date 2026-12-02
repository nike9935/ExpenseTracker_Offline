package com.example.expensetracker.data

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.Instant

class LocalBackupManager(private val context:Context,private val database:ExpenseDatabase) {
    private val gson=Gson()
    suspend fun exportJson():String=withContext(Dispatchers.IO) {
        val transactions=database.transactions().allForBackup().map{it.copy(serverId=null,serverVersion=null,conflictServerJson=null,syncState="pending")}
        val categories=database.categories().allForSync().map{it.copy(serverId=null,needsSync=true)}
        val accounts=database.accounts().allForSync().map{it.copy(serverId=null,needsSync=true)}
        val bundle=BackupBundle(1,Instant.now().toString(),"INR",4,transactions,categories,accounts)
        gson.toJson(bundle)
    }
    suspend fun restoreJson(json:String):Int=withContext(Dispatchers.IO) {
        require(json.toByteArray().size<=20*1024*1024){"Backup exceeds 20 MB"}
        val root=JSONObject(json);require(root.optInt("schema_version",-1)==1){"Unsupported backup version"}
        val bundle=gson.fromJson(json,BackupBundle::class.java);require(bundle.transactions.size<=100_000){"Backup has too many transaction records"}
        require(bundle.categories.size<=5_000&&bundle.accounts.size<=500){"Backup has too many reference records"}
        bundle.categories.forEach { require(it.id.isNotBlank()&&it.name.isNotBlank()&&it.kind in setOf("income","expense")){"Invalid category in backup"} }
        bundle.accounts.forEach { require(it.id.isNotBlank()&&it.name.isNotBlank()&&it.currency.length==3){"Invalid account in backup"} }
        bundle.transactions.forEach { require(it.id.isNotBlank()&&it.kind in setOf("income","expense","transfer")&&it.amountMinor>0&&it.currency.length==3){"Invalid transaction in backup"} }
        val categoryIds=bundle.categories.map{it.id}.toSet()+database.categories().all().map{it.id}
        val accountIds=bundle.accounts.map{it.id}.toSet()+database.accounts().all().map{it.id}
        bundle.transactions.forEach { tx ->
            require(tx.categoryId==null||tx.categoryId in categoryIds){"A transaction references a missing category"}
            require(tx.accountId==null||tx.accountId in accountIds){"A transaction references a missing account"}
            require(tx.toAccountId==null||tx.toAccountId in accountIds){"A transfer references a missing account"}
        }
        var imported=0
        database.withTransaction {
            bundle.categories.forEach { val existing=database.categories().get(it.id);database.categories().put(it.copy(serverId=existing?.serverId,needsSync=existing?.serverId==null)) }
            bundle.accounts.forEach { val existing=database.accounts().get(it.id);database.accounts().put(it.copy(serverId=existing?.serverId,needsSync=existing?.serverId==null)) }
            bundle.transactions.forEach { tx ->
                val existing=database.transactions().get(tx.id)
                if(existing?.syncState=="pending")return@forEach
                if(tx.deleted&&existing==null)return@forEach
                database.transactions().put(tx.copy(serverId=existing?.serverId,serverVersion=existing?.serverVersion,conflictServerJson=null,syncState="pending",updatedAt=System.currentTimeMillis()))
                imported++
            }
        }
        imported
    }
    suspend fun saveScheduledCopy():File=withContext(Dispatchers.IO) {
        val directory=File(context.filesDir,"scheduled-backups").apply{mkdirs()}
        val file=File(directory,"expense-${System.currentTimeMillis()}.json");file.writeText(exportJson())
        directory.listFiles()?.sortedByDescending{it.lastModified()}?.drop(10)?.forEach{it.delete()}
        context.getSharedPreferences("backup_history",Context.MODE_PRIVATE).edit().putString("last_file",file.name).putLong("last_at",file.lastModified()).putString("last_status","success").putString("last_error","").apply()
        file
    }
}
data class BackupBundle(val schema_version:Int,val exported_at:String,val currency:String,val financial_year_start_month:Int,val transactions:List<TransactionEntity>,val categories:List<CategoryEntity>,val accounts:List<AccountEntity>)
