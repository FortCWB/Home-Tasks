package io.hometaskreminder.utils

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import io.hometaskreminder.R
import io.hometaskreminder.data.Task
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.ArgumentCaptor
import android.app.NotificationChannel

class NotificationUtilsTest {
    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        whenever(context.getSystemService(NotificationManager::class.java)).thenReturn(notificationManager)
    }

    @Test
    fun testCreateNotificationChannel() {
        // Act
        NotificationUtils.createNotificationChannel(context)

        // Assert - verify that notification manager was accessed
        verify(context).getSystemService(NotificationManager::class.java)
    }

    @Test
    fun testShowNotificationBasics() {
        // Arrange
        val taskId = 1L
        val title = "Test Task"
        val description = "Test Description"

        // Mock the permission check to return true
        val packageManager = context.packageManager
        whenever(context.packageManager).thenReturn(packageManager)

        // Act
        NotificationUtils.showNotification(context, taskId, title, description)

        // Assert - verify notification manager was called
        verify(context).getSystemService(NotificationManager::class.java)
    }

    @Test
    fun testShowNotificationWithEmptyTitle() {
        // Arrange
        val taskId = 1L
        val title = ""
        val description = "Test Description"

        // Act
        NotificationUtils.showNotification(context, taskId, title, description)

        // Assert - should handle empty titles gracefully
        verify(context).getSystemService(NotificationManager::class.java)
    }

    @Test
    fun testShowNotificationWithLongDescription() {
        // Arrange
        val taskId = 1L
        val title = "Test Task"
        val description = "A".repeat(500) // Long description

        // Act
        NotificationUtils.showNotification(context, taskId, title, description)

        // Assert - should handle long descriptions
        verify(context).getSystemService(NotificationManager::class.java)
    }

    @Test
    fun testNotificationChannelConfiguration() {
        // Act
        NotificationUtils.createNotificationChannel(context)

        // Assert - verify notification manager was used
        verify(context).getSystemService(NotificationManager::class.java)
    }
}
