package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.certification.ActionState
import com.example.certification.ConsentToken
import com.example.database.AppDatabase
import com.example.network.AssistantResponse
import com.example.reminder.ReminderScheduler
import com.example.viewmodel.AssistantViewModel
import com.example.viewmodel.ProposedAction
import com.example.viewmodel.RiskLevel
import com.example.viewmodel.StepStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderSchedulingTest {

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var viewModel: AssistantViewModel
    private lateinit var alarmManager: AlarmManager
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() = runBlocking {
        application = ApplicationProvider.getApplicationContext()
        database = AppDatabase.getDatabase(application)
        database.reminderDao().clearAllReminders()
        alarmManager = application.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        viewModel = AssistantViewModel(application)
        viewModel.resetEmergencyStop()
    }

    @After
    fun tearDown() = runBlocking {
        viewModel.resetEmergencyStop()
        database.reminderDao().clearAllReminders()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun confirmedReminderAction(params: Map<String, String>): ProposedAction {
        val actionId = java.util.UUID.randomUUID().toString()
        val token = ConsentToken.generate(
            actionId = actionId,
            actionName = "create_reminder",
            params = params
        )
        return ProposedAction(
            id = actionId,
            action = "create_reminder",
            description = "Create reminder: ${params["title"] ?: "task"}",
            originalParams = params,
            editedParams = params,
            riskLevel = RiskLevel.MEDIUM,
            state = ActionState.AUTHORIZED,
            consentToken = token
        )
    }

    @Test
    fun validFutureTimestamp_persistsReminderAndSchedulesExactAlarm() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val futureMillis = System.currentTimeMillis() + 600_000L
        val params = mapOf(
            "title" to "Take evening medicine",
            "category" to "Health",
            "dueTimeMillis" to futureMillis.toString()
        )
        val action = confirmedReminderAction(params)

        viewModel.executeAgentWorkflow(
            confirmedList = listOf(action),
            response = AssistantResponse(reply = "Reminder set", speak = "Reminder set"),
            assistantMsgId = 1
        )

        val steps = viewModel.agentSteps.value
        assertEquals(1, steps.size)
        assertEquals(StepStatus.COMPLETED, steps[0].status)

        val savedReminders = database.reminderDao().getAllReminders().first()
        assertEquals(1, savedReminders.size)
        assertEquals("Take evening medicine", savedReminders[0].title)
        assertEquals("Health", savedReminders[0].category)
        assertEquals(futureMillis, savedReminders[0].dueTimeMillis)

        val scheduledAlarms = shadowOf(alarmManager).scheduledAlarms
        assertEquals(1, scheduledAlarms.size)
        val alarm = scheduledAlarms[0]
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertEquals(futureMillis, alarm.getTriggerAtMs())
        assertTrue(alarm.isAllowWhileIdle())
        assertEquals(0L, alarm.getWindowLengthMs())

        val savedIntent = shadowOf(alarm.operation).savedIntent
        assertEquals(savedReminders[0].id.toLong(), savedIntent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L))
        assertEquals("Take evening medicine", savedIntent.getStringExtra(ReminderScheduler.EXTRA_TITLE))
    }

    @Test
    fun pastTimestamp_isRejectedNotSavedAndNotScheduled() = runBlocking {
        val now = System.currentTimeMillis()
        val pastMillis = now - 60_000L

        assertFalse(
            ReminderScheduler.schedule(
                context = application,
                reminderId = 7L,
                title = "Past direct call",
                dueTimeMillis = pastMillis,
                nowMillis = now
            )
        )
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())

        val action = confirmedReminderAction(
            mapOf(
                "title" to "Expired reminder",
                "category" to "Work",
                "dueTimeMillis" to pastMillis.toString()
            )
        )
        viewModel.executeAgentWorkflow(
            confirmedList = listOf(action),
            response = AssistantResponse(reply = "Checking", speak = "Checking"),
            assistantMsgId = 2
        )

        val steps = viewModel.agentSteps.value
        assertEquals(1, steps.size)
        assertEquals(StepStatus.FAILED, steps[0].status)
        assertEquals("Reminder time is already in the past", steps[0].errorMessage)
        assertTrue(database.reminderDao().getAllReminders().first().isEmpty())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun invalidTimestamp_isNotSavedInDatabaseAndNotScheduled() = runBlocking {
        val action = confirmedReminderAction(
            mapOf(
                "title" to "Invalid time reminder",
                "category" to "General",
                "dueTimeMillis" to "not-a-timestamp"
            )
        )

        viewModel.executeAgentWorkflow(
            confirmedList = listOf(action),
            response = AssistantResponse(reply = "Checking", speak = "Checking"),
            assistantMsgId = 3
        )

        val steps = viewModel.agentSteps.value
        assertEquals(1, steps.size)
        assertEquals(StepStatus.FAILED, steps[0].status)
        assertEquals("Reminder time is invalid", steps[0].errorMessage)
        assertTrue(database.reminderDao().getAllReminders().first().isEmpty())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun missingExactAlarmPermission_fallsBackToInexactAllowWhileIdleAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val now = 1_800_000_000_000L
        val futureMillis = now + 300_000L

        val scheduled = ReminderScheduler.schedule(
            context = application,
            reminderId = 99L,
            title = "Fallback alarm reminder",
            dueTimeMillis = futureMillis,
            nowMillis = now
        )

        assertTrue(scheduled)
        val scheduledAlarms = shadowOf(alarmManager).scheduledAlarms
        assertEquals(1, scheduledAlarms.size)
        val alarm = scheduledAlarms[0]
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertEquals(futureMillis, alarm.getTriggerAtMs())
        assertTrue(alarm.isAllowWhileIdle())
        assertEquals(-1L, alarm.getWindowLengthMs())
    }

    @Test
    fun missingNotificationPermission_doesNotCrashOrShowNotification() {
        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        ReminderScheduler.showNotification(
            context = application,
            reminderId = 42L,
            title = "Protected notification"
        )

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun emergencyStop_preventsReminderPersistenceAndScheduling() = runBlocking {
        val futureMillis = System.currentTimeMillis() + 600_000L
        val action = confirmedReminderAction(
            mapOf(
                "title" to "Blocked by emergency stop",
                "category" to "Work",
                "dueTimeMillis" to futureMillis.toString()
            )
        )

        viewModel.triggerEmergencyStop()
        viewModel.executeAgentWorkflow(
            confirmedList = listOf(action),
            response = AssistantResponse(reply = "Should abort", speak = "Should abort"),
            assistantMsgId = 4
        )

        val steps = viewModel.agentSteps.value
        assertEquals(1, steps.size)
        assertEquals(StepStatus.FAILED, steps[0].status)
        assertEquals("EMERGENCY ABORT TRIGGERED!", steps[0].errorMessage)
        assertTrue(database.reminderDao().getAllReminders().first().isEmpty())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }
}
