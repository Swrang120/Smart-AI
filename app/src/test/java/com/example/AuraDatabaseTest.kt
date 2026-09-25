package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AuraDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.MessageStatus
import com.example.data.model.UserMemoryInsight
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuraDatabaseTest {

    private lateinit var database: AuraDatabase

    @Before
    fun initDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AuraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun testChatDaoInsertAndClear() = runBlocking {
        val chatDao = database.chatDao()

        val msg1 = ChatMessage(
            sender = "user",
            text = "Feeling stressed about work",
            messageStatus = MessageStatus.SENT.name
        )
        val id1 = chatDao.insertMessage(msg1)
        assertTrue(id1 > 0)

        val count = chatDao.getMessageCount()
        assertEquals(1, count)

        val fetched = chatDao.getMessageById(id1)
        assertNotNull(fetched)
        assertEquals("Feeling stressed about work", fetched?.text)

        chatDao.deleteAllMessages()
        val afterClear = chatDao.getMessageCount()
        assertEquals(0, afterClear)
    }

    @Test
    fun testMemoryDaoApprovalWorkflow() = runBlocking {
        val memoryDao = database.memoryDao()

        val candidate = UserMemoryInsight(
            category = "Value",
            insightText = "Cherishes evening quiet walks for peace of mind",
            source = "ai_candidate",
            userApproved = false
        )
        val id = memoryDao.insertInsight(candidate)

        val pending = memoryDao.getPendingCandidates().first()
        assertEquals(1, pending.size)
        assertEquals(false, pending[0].userApproved)

        val approvedInitial = memoryDao.getApprovedInsights().first()
        assertEquals(0, approvedInitial.size)

        // Approve memory
        memoryDao.setApprovalStatus(id, true, System.currentTimeMillis())

        val pendingAfter = memoryDao.getPendingCandidates().first()
        assertEquals(0, pendingAfter.size)

        val approvedAfter = memoryDao.getApprovedInsights().first()
        assertEquals(1, approvedAfter.size)
        assertEquals(true, approvedAfter[0].userApproved)

        // Clear all
        memoryDao.deleteAllInsights()
        assertEquals(0, memoryDao.getInsightCount())
    }
}
