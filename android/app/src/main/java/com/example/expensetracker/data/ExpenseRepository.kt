package com.example.expensetracker.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.util.UUID

data class DashboardState(val transactions:List<TransactionEntity>,val incomeMinor:Long,val expenseMinor:Long,val categories:List<CategoryEntity> = emptyList(),val accounts:List<AccountEntity> = emptyList(),val isOfflineFirst:Boolean=true)
class ExpenseRepository(private val database:ExpenseDatabase) {
    private val dao=database.transactions()
    fun dashboard():Flow<DashboardState> = combine(dao.observeAll(),dao.incomeMinor(),dao.expenseMinor(),database.categories().observeAll(),database.accounts().observeAll()){items,income,expense,categories,accounts->DashboardState(items,income?:0L,expense?:0L,categories,accounts)}
    suspend fun save(id:String?,kind:String,amount:String,notes:String,accountId:String?=null,categoryId:String?=null,toAccountId:String?=null,occurredAtMillis:Long?=null):Boolean {
        val cents=try { BigDecimal(amount).movePointRight(2).longValueExact() } catch(_:Exception){ return false }
        if(cents<=0)return false
        val existing=id?.let{dao.get(it)}
        val category=categoryId?:existing?.categoryId?:dao.categoryFor(kind);val account=accountId?:existing?.accountId?:dao.firstAccount()
        val currency=account?.let{database.accounts().get(it)?.currency}?:existing?.currency?:"INR"
        dao.put(TransactionEntity(id=id?:UUID.randomUUID().toString(),kind=kind,amountMinor=cents,currency=currency,occurredAt=occurredAtMillis?:existing?.occurredAt?:System.currentTimeMillis(),categoryId=if(kind=="transfer")null else category,accountId=account,toAccountId=toAccountId?:existing?.toAccountId,notes=notes,deleted=false,syncState="local",updatedAt=System.currentTimeMillis()))
        return true
    }
    suspend fun delete(id:String)=dao.markDeleted(id,System.currentTimeMillis())
    suspend fun addCategory(id:String?,name:String,kind:String,color:String="#607d9b") { database.categories().put(CategoryEntity(id?:UUID.randomUUID().toString(),name,kind,color)) }
    suspend fun saveAccount(id:String?,name:String,kind:String,currency:String,openingBalance:String):Boolean {
        val minor=try{BigDecimal(openingBalance.ifBlank{"0"}).movePointRight(2).longValueExact()}catch(_:Exception){return false}
        database.accounts().put(AccountEntity(id?:UUID.randomUUID().toString(),name,kind,currency.uppercase(),minor));return true
    }
    suspend fun archiveCategory(id:String)=database.categories().archive(id)
    suspend fun archiveAccount(id:String)=database.accounts().archive(id)
}
