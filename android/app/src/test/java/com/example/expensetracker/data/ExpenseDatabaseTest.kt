package com.example.expensetracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.math.BigDecimal
import java.util.UUID
import org.junit.Assert.assertTrue

@RunWith(RobolectricTestRunner::class)
class ExpenseDatabaseTest {
    private lateinit var db:ExpenseDatabase
    @Before fun create(){db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),ExpenseDatabase::class.java).allowMainThreadQueries().build()}
    @After fun close(){db.close()}
    @Test fun localTransactionSurvivesDaoReopenAndSummaryUsesMinorUnits()= runBlocking {
        db.transactions().put(TransactionEntity(id=UUID.randomUUID().toString(),kind="expense",amountMinor=1234,occurredAt=1L))
        val saved=db.transactions().observeAll().first().single()
        assertEquals(1234L,saved.amountMinor)
        assertEquals(BigDecimal("12.34"),BigDecimal.valueOf(saved.amountMinor,2))
        db.transactions().markDeleted(saved.id,2L)
        assertEquals(0,db.transactions().observeAll().first().size)
    }
    @Test fun versionedBackupRestoresValidatedRecords()= runBlocking {
        val id=UUID.randomUUID().toString();db.categories().put(CategoryEntity("cat-food","Food","expense"));db.accounts().put(AccountEntity("cash","Cash","cash"))
        db.transactions().put(TransactionEntity(id=id,kind="expense",amountMinor=950,occurredAt=1000,categoryId="cat-food",accountId="cash",notes="lunch"))
        val json=LocalBackupManager(ApplicationProvider.getApplicationContext(),db).exportJson()
        val other=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),ExpenseDatabase::class.java).allowMainThreadQueries().build()
        try {val restored=LocalBackupManager(ApplicationProvider.getApplicationContext(),other).restoreJson(json);assertEquals(1,restored);val row=other.transactions().observeAll().first().single();assertEquals(950L,row.amountMinor);assertEquals("lunch",row.notes);assertTrue(row.syncState=="pending")
            assertTrue(runCatching{runBlocking{LocalBackupManager(ApplicationProvider.getApplicationContext(),other).restoreJson("{\"schema_version\":99}")}}.exceptionOrNull() is IllegalArgumentException)
        } finally {other.close()}
    }
    @Test fun transactionKeepsSelectedAccountCurrencyAndChosenDate()= runBlocking {
        db.accounts().put(AccountEntity("account-usd","Travel card","credit_card","USD"))
        val repository=ExpenseRepository(db);val selectedDate=1_700_000_000_000L
        assertTrue(repository.save(null,"expense","12.50","train","account-usd",null,null,selectedDate))
        val saved=db.transactions().observeAll().first().single()
        assertEquals("USD",saved.currency);assertEquals(selectedDate,saved.occurredAt);assertEquals(1250L,saved.amountMinor)
    }
}
