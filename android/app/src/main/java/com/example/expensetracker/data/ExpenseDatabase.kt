package com.example.expensetracker.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transactions", indices = [Index("occurredAt"), Index("syncState")])
data class TransactionEntity(
    @PrimaryKey val id: String,
    val serverId: String? = null,
    val kind: String,
    val amountMinor: Long,
    val currency: String = "INR",
    val occurredAt: Long,
    val categoryId: String? = null,
    val accountId: String? = null,
    val toAccountId: String? = null,
    val notes: String = "",
    val serverVersion: Int? = null,
    val conflictServerJson: String? = null,
    val deleted: Boolean = false,
    val syncState: String = "pending",
    val updatedAt: Long = System.currentTimeMillis()
)
@Entity(tableName = "categories")
data class CategoryEntity(@PrimaryKey val id: String, val name: String, val kind: String, val color: String="#64748b", val archived: Boolean=false, val needsSync: Boolean=true, val serverId:String?=null)
@Entity(tableName = "accounts")
data class AccountEntity(@PrimaryKey val id: String, val name: String, val kind: String, val currency: String="INR", val openingBalanceMinor: Long=0, val archived: Boolean=false, val needsSync: Boolean=true, val serverId:String?=null)
@Dao interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE deleted=0 ORDER BY occurredAt DESC") fun observeAll(): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM transactions ORDER BY updatedAt DESC") suspend fun allForBackup():List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE deleted=0 AND kind=:kind ORDER BY occurredAt DESC") fun observeKind(kind: String): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM transactions WHERE syncState='pending' OR syncState='failed' ORDER BY updatedAt LIMIT 100") suspend fun pending(): List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE id=:id") suspend fun get(id: String): TransactionEntity?
    @Query("SELECT id FROM categories WHERE kind=:kind AND archived=0 ORDER BY name LIMIT 1") suspend fun categoryFor(kind:String):String?
    @Query("SELECT id FROM accounts WHERE archived=0 ORDER BY name LIMIT 1") suspend fun firstAccount():String?
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(item: TransactionEntity)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putAll(items: List<TransactionEntity>)
    @Query("UPDATE transactions SET deleted=1, syncState='pending', updatedAt=:now WHERE id=:id") suspend fun markDeleted(id: String, now: Long)
    @Query("UPDATE transactions SET serverId=:serverId, serverVersion=:version, syncState='synced', conflictServerJson=NULL WHERE id=:id") suspend fun markSynced(id: String, serverId: String, version: Int)
    @Query("DELETE FROM transactions WHERE id=:id") suspend fun remove(id:String)
    @Query("UPDATE transactions SET serverId=:serverId,serverVersion=:version,syncState='conflict', conflictServerJson=:server WHERE id=:id") suspend fun markConflict(id: String,serverId:String,version:Int,server:String)
    @Query("UPDATE transactions SET serverId=:serverId,serverVersion=:version,syncState='pending',conflictServerJson=NULL,updatedAt=:now WHERE id=:id") suspend fun resolveKeepLocal(id:String,serverId:String,version:Int,now:Long)
    @Query("UPDATE transactions SET serverId=:serverId,kind=:kind,amountMinor=:amount,currency=:currency,occurredAt=:occurredAt,categoryId=:categoryId,accountId=:accountId,toAccountId=:toAccountId,notes=:notes,serverVersion=:version,deleted=:deleted,syncState='synced',conflictServerJson=NULL,updatedAt=:now WHERE id=:id") suspend fun resolveUseServer(id:String,serverId:String,kind:String,amount:Long,currency:String,occurredAt:Long,categoryId:String?,accountId:String?,toAccountId:String?,notes:String,version:Int,deleted:Boolean,now:Long)
    @Query("SELECT SUM(amountMinor) FROM transactions WHERE deleted=0 AND kind='income' AND currency='INR'") fun incomeMinor(): Flow<Long?>
    @Query("SELECT SUM(amountMinor) FROM transactions WHERE deleted=0 AND kind='expense' AND currency='INR'") fun expenseMinor(): Flow<Long?>
    @Query("SELECT * FROM transactions WHERE deleted=0 AND (notes LIKE '%' || :query || '%' OR kind LIKE '%' || :query || '%') ORDER BY occurredAt DESC") fun search(query: String): Flow<List<TransactionEntity>>
}
@Dao interface CategoryDao {
    @Query("SELECT * FROM categories WHERE archived=0 ORDER BY name") fun observeAll(): Flow<List<CategoryEntity>>
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(item: CategoryEntity)
    @Query("SELECT * FROM categories WHERE id=:id") suspend fun get(id:String):CategoryEntity?
    @Query("SELECT * FROM categories WHERE name=:name COLLATE NOCASE AND kind=:kind LIMIT 1") suspend fun byName(name:String,kind:String):CategoryEntity?
    @Query("SELECT * FROM categories WHERE archived=0") suspend fun all():List<CategoryEntity>
    @Query("SELECT * FROM categories") suspend fun allForSync():List<CategoryEntity>
    @Query("UPDATE categories SET serverId=:serverId,needsSync=0 WHERE id=:id") suspend fun markSynced(id:String,serverId:String)
    @Query("UPDATE categories SET archived=1,needsSync=0 WHERE id=:id") suspend fun remoteArchived(id:String)
    @Query("UPDATE categories SET needsSync=0 WHERE id=:id") suspend fun clearPending(id:String)
    @Query("UPDATE categories SET archived=1, needsSync=1 WHERE id=:id") suspend fun archive(id: String)
}
@Dao interface AccountDao {
    @Query("SELECT * FROM accounts WHERE archived=0 ORDER BY name") fun observeAll(): Flow<List<AccountEntity>>
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(item: AccountEntity)
    @Query("SELECT * FROM accounts WHERE id=:id") suspend fun get(id:String):AccountEntity?
    @Query("SELECT * FROM accounts WHERE name=:name COLLATE NOCASE AND kind=:kind LIMIT 1") suspend fun byName(name:String,kind:String):AccountEntity?
    @Query("SELECT * FROM accounts WHERE archived=0") suspend fun all():List<AccountEntity>
    @Query("SELECT * FROM accounts") suspend fun allForSync():List<AccountEntity>
    @Query("UPDATE accounts SET serverId=:serverId,needsSync=0 WHERE id=:id") suspend fun markSynced(id:String,serverId:String)
    @Query("UPDATE accounts SET archived=1,needsSync=0 WHERE id=:id") suspend fun remoteArchived(id:String)
    @Query("UPDATE accounts SET needsSync=0 WHERE id=:id") suspend fun clearPending(id:String)
    @Query("UPDATE accounts SET archived=1, needsSync=1 WHERE id=:id") suspend fun archive(id: String)
}
@Database(entities=[TransactionEntity::class,CategoryEntity::class,AccountEntity::class], version=3, exportSchema=true)
abstract class ExpenseDatabase: RoomDatabase() {
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao
    abstract fun accounts(): AccountDao
    companion object {
        private val MIGRATION_1_2=object:Migration(1,2) { override fun migrate(db:SupportSQLiteDatabase) { db.execSQL("ALTER TABLE categories ADD COLUMN serverId TEXT");db.execSQL("ALTER TABLE accounts ADD COLUMN serverId TEXT") } }
        private val MIGRATION_2_3=object:Migration(2,3) { override fun migrate(db:SupportSQLiteDatabase) { db.execSQL("ALTER TABLE transactions ADD COLUMN conflictServerJson TEXT") } }
        @Volatile private var INSTANCE: ExpenseDatabase?=null
        fun get(context: android.content.Context): ExpenseDatabase = INSTANCE ?: synchronized(this) { INSTANCE ?: Room.databaseBuilder(context.applicationContext,ExpenseDatabase::class.java,"expense-tracker.db").addMigrations(MIGRATION_1_2,MIGRATION_2_3).build().also { INSTANCE=it } }
    }
}
