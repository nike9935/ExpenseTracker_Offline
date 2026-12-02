package com.example.expensetracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.Context
import java.io.File

data class BackupFileInfo(val name:String,val modifiedAt:Long,val bytes:Long)
data class UserSettingsDto(val currency:String="INR",val financialYearStartMonth:Int=4,val dateFormat:String="dd/MM/yyyy",val theme:String="system",val notifications:Boolean=true)

class ExpenseViewModel(app:Application):AndroidViewModel(app) {
    private val db=ExpenseDatabase.get(app)
    private val repo=ExpenseRepository(db)
    val state=repo.dashboard().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),DashboardState(emptyList(),0,0))
    private val _message=MutableStateFlow("");val message=_message.asStateFlow()
    private val _backupHistory=MutableStateFlow<List<BackupFileInfo>>(emptyList());val backupHistory=_backupHistory.asStateFlow()
    private val prefs=app.getSharedPreferences("user_settings",Context.MODE_PRIVATE)
    private val _settings=MutableStateFlow(UserSettingsDto(prefs.getString("currency","INR")?:"INR",prefs.getInt("fy_month",4),prefs.getString("date_format","dd/MM/yyyy")?:"dd/MM/yyyy",prefs.getString("theme","system")?:"system",prefs.getBoolean("notifications",true)));val settings=_settings.asStateFlow()
    init { viewModelScope.launch {
        if(db.categories().get("default-food")==null)db.categories().put(CategoryEntity("default-food","Food & dining","expense","#D78A55"))
        if(db.categories().get("default-salary")==null)db.categories().put(CategoryEntity("default-salary","Salary","income","#5B9279"))
        if(db.accounts().get("default-cash")==null)db.accounts().put(AccountEntity("default-cash","Cash","cash"))
        val b=app.getSharedPreferences("backup_history",Context.MODE_PRIVATE)
        if(b.getBoolean("scheduled",false))scheduleLocalBackup(app,true,b.getInt("period_hours",24),b.getLong("start_at",System.currentTimeMillis()),b.getInt("preferred_hour",9),b.getInt("preferred_minute",0))
    } }
    fun save(id:String?,kind:String,amount:String,notes:String,accountId:String?=null,categoryId:String?=null,toAccountId:String?=null,occurredAtMillis:Long?=null)=viewModelScope.launch { val valid=runCatching { BigDecimal(amount).signum()>0 }.getOrDefault(false);if(!valid){_message.value="Enter an amount greater than zero";return@launch};if(!repo.save(id,kind,amount,notes,accountId,categoryId,toAccountId,occurredAtMillis)){_message.value="Use a valid amount with up to two decimal places";return@launch};_message.value="Saved on this device" }
    fun delete(id:String)=viewModelScope.launch { repo.delete(id);_message.value="Transaction deleted" }
    fun resolveConflict(id:String,keepLocal:Boolean) { }
    fun saveCategory(id:String?,name:String,kind:String,color:String="#607d9b")=viewModelScope.launch { repo.addCategory(id,name,kind,color);_message.value="Category saved on this device" }
    fun saveAccount(id:String?,name:String,kind:String,currency:String,balance:String)=viewModelScope.launch { _message.value=if(repo.saveAccount(id,name,kind,currency,balance))"Account saved on this device" else "Enter a valid opening balance with up to two decimal places" }
    fun archiveCategory(id:String)=viewModelScope.launch { repo.archiveCategory(id) }
    fun archiveAccount(id:String)=viewModelScope.launch { repo.archiveAccount(id) }
    fun updateSettings(value:UserSettingsDto) { prefs.edit().putString("currency",value.currency).putInt("fy_month",value.financialYearStartMonth).putString("date_format",value.dateFormat).putString("theme",value.theme).putBoolean("notifications",value.notifications).apply();_settings.value=value;_message.value="Preferences saved on this device" }
    fun export(uri:Uri,format:String)=viewModelScope.launch { try { val bytes=when(format){"json"->LocalBackupManager(getApplication(),db).exportJson().toByteArray();"csv"->LocalExportManager.csv(db).toByteArray();else->LocalExportManager.pdf(db)};withContext(Dispatchers.IO){getApplication<Application>().contentResolver.openOutputStream(uri)?.use{it.write(bytes)}?:error("Unable to open the selected file")};_message.value=if(format=="json")"Backup saved" else "Export saved" }catch(e:Exception){_message.value=e.message?.take(120)?:"Could not save the export"} }
    fun restore(uri:Uri)=viewModelScope.launch { try {val raw=withContext(Dispatchers.IO){getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()}?:error("Unable to read the selected backup")};val count=LocalBackupManager(getApplication(),db).restoreJson(raw);_message.value="Restored $count records";refreshBackupHistory()}catch(e:Exception){_message.value=e.message?.take(140)?:"Backup could not be restored"} }
    fun scheduledBackup(enabled:Boolean,intervalHours:Int=24,startAt:Long=System.currentTimeMillis(),hour:Int=9,minute:Int=0){getApplication<Application>().getSharedPreferences("backup_history",Context.MODE_PRIVATE).edit().putBoolean("scheduled",enabled).putInt("period_hours",intervalHours).putLong("start_at",startAt).putInt("preferred_hour",hour).putInt("preferred_minute",minute).apply();scheduleLocalBackup(getApplication(),enabled,intervalHours,startAt,hour,minute);_message.value=if(enabled)"Automatic local backup schedule updated" else "Automatic backup turned off"}
    fun refreshBackupHistory(){val directory=File(getApplication<Application>().filesDir,"scheduled-backups");_backupHistory.value=directory.listFiles()?.filter{it.isFile&&it.name.startsWith("expense-")&&it.extension=="json"}?.sortedByDescending{it.lastModified()}?.map{BackupFileInfo(it.name,it.lastModified(),it.length())}?:emptyList()}
    private fun scheduledBackupFile(name:String):File {require(name.matches(Regex("expense-[0-9]+\\.json"))) { "Invalid backup file" };val root=File(getApplication<Application>().filesDir,"scheduled-backups").canonicalFile;val file=File(root,name).canonicalFile;require(file.parentFile==root) { "Invalid backup location" };return file}
    fun restoreScheduledBackup(name:String)=viewModelScope.launch { runCatching{LocalBackupManager(getApplication(),db).restoreJson(withContext(Dispatchers.IO){scheduledBackupFile(name).readText()})}.onSuccess{_message.value="Restored $it records from the local backup"}.onFailure{_message.value=it.message?:"Could not restore this backup"} }
    fun deleteScheduledBackup(name:String){runCatching{scheduledBackupFile(name).delete()}.onSuccess{refreshBackupHistory();_message.value=if(it)"Scheduled backup deleted" else "Backup could not be deleted"}.onFailure{_message.value="Backup could not be deleted"}}
    fun clearMessage(){_message.value=""}
}
