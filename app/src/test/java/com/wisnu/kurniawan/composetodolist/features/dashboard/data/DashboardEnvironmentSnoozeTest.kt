package com.wisnu.kurniawan.composetodolist.features.dashboard.data

import android.app.AlarmManager
import android.content.Context
import androidx.datastore.core.DataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.wisnu.foundation.coredatetime.toMillis
import com.wisnu.foundation.coreloggr.Loggr
import com.wisnu.kurniawan.composetodolist.features.todo.step.data.StepEnvironment
import com.wisnu.kurniawan.composetodolist.features.todo.taskreminder.data.TaskAlarmManager
import com.wisnu.kurniawan.composetodolist.features.todo.taskreminder.data.TaskNotificationManager
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.ToDoDatabase
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoGroupDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoListProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoStepProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoTaskProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.provider.UserProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.serializer.UserPreferenceSerializer
import com.wisnu.kurniawan.composetodolist.foundation.extension.DueDateSnoozePreset
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProvider
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.IdProvider
import com.wisnu.kurniawan.composetodolist.model.ToDoColor
import com.wisnu.kurniawan.composetodolist.model.ToDoList
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.time.LocalDateTime
import java.util.concurrent.Executor

@RunWith(RobolectricTestRunner::class)
class DashboardEnvironmentSnoozeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: ToDoDatabase
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var toDoListProvider: ToDoListProvider
    private lateinit var toDoTaskProvider: ToDoTaskProvider
    private lateinit var toDoStepProvider: ToDoStepProvider
    private lateinit var stepEnvironment: StepEnvironment
    private lateinit var taskAlarmManager: TaskAlarmManager
    private lateinit var dashboardEnvironment: DashboardEnvironment

    private var currentNow: LocalDateTime = LocalDateTime.of(2026, 4, 8, 10, 15)

    @Before
    fun setUp() {
        Loggr.initialize(emptyList())
        context = ApplicationProvider.getApplicationContext()
        val directExecutor = Executor { it.run() }
        db = Room.inMemoryDatabaseBuilder(context, ToDoDatabase::class.java)
            .setQueryExecutor(directExecutor)
            .setTransactionExecutor(directExecutor)
            .allowMainThreadQueries()
            .build()

        val dispatcher = Dispatchers.Unconfined
        dataStoreScope = CoroutineScope(SupervisorJob() + dispatcher)
        val userDataStore = DataStoreFactory.create(
            serializer = UserPreferenceSerializer,
            scope = dataStoreScope,
            produceFile = { tempFolder.newFile("test-user-preference.pb") }
        )

        val dateTimeProvider = object : DateTimeProvider {
            override fun now(): LocalDateTime = currentNow
        }
        val idProvider = object : IdProvider {
            override fun generate(): String = "generated-id"
        }

        toDoListProvider = ToDoListProvider(
            dispatcher = dispatcher,
            toDoListWriteDao = db.toDoListWriteDao(),
            toDoListReadDao = db.toDoListReadDao(),
        )
        toDoTaskProvider = ToDoTaskProvider(
            dispatcher = dispatcher,
            toDoTaskWriteDao = db.toDoTaskWriteDao(),
            toDoTaskReadDao = db.toDoTaskReadDao(),
        )
        toDoStepProvider = ToDoStepProvider(
            dispatcher = dispatcher,
            toDoStepWriteDao = db.toDoStepWriteDao(),
        )
        stepEnvironment = StepEnvironment(
            toDoListProvider = toDoListProvider,
            toDoTaskProvider = toDoTaskProvider,
            toDoStepProvider = toDoStepProvider,
            idProvider = idProvider,
            dateTimeProvider = dateTimeProvider,
        )
        taskAlarmManager = TaskAlarmManager(context)
        val notificationManager = TaskNotificationManager(context)
        val userProvider = UserProvider(
            dispatcher = dispatcher,
            userDataStore = userDataStore,
        )
        dashboardEnvironment = DashboardEnvironment(
            dateTimeProvider = dateTimeProvider,
            userProvider = userProvider,
            toDoTaskProvider = toDoTaskProvider,
            taskAlarmManager = taskAlarmManager,
            notificationManager = notificationManager,
        )
    }

    @After
    fun tearDown() {
        dataStoreScope.cancel()
        db.close()
    }

    @Test
    fun snoozingScheduledTaskEmitsModifiedDiffAndReschedulesSystemAlarm() = runBlocking {
        val createdAt = LocalDateTime.of(2026, 4, 7, 8, 0)
        val initialDueDate = LocalDateTime.of(2026, 4, 8, 23, 59)
        val groupId = "group-1"
        val listId = "list-1"
        val taskId = "task-1"

        db.toDoGroupWriteDao().insertGroup(
            listOf(
                ToDoGroupDb(
                    id = groupId,
                    name = "Work",
                    createdAt = createdAt,
                    updatedAt = createdAt,
                )
            )
        )
        toDoListProvider.insertList(
            data = listOf(
                ToDoList(
                    id = listId,
                    name = "Sprint",
                    color = ToDoColor.BLUE,
                    createdAt = createdAt,
                    updatedAt = createdAt,
                )
            ),
            groupId = groupId,
        )
        val initialTask = ToDoTask(
            id = taskId,
            name = "Ship release",
            status = ToDoStatus.IN_PROGRESS,
            dueDate = initialDueDate,
            isDueDateTimeSet = false,
            createdAt = createdAt,
            updatedAt = createdAt,
        )
        toDoTaskProvider.insertTask(listOf(initialTask), listId)
        taskAlarmManager.scheduleTaskAlarm(initialTask, initialDueDate)

        val shadowAlarmManager = Shadows.shadowOf(context.getSystemService(AlarmManager::class.java))
        assertEquals(listOf(initialDueDate.toMillis()), shadowAlarmManager.scheduledAlarms.map { it.triggerAtMs })

        val target = DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(initialTask, currentNow)
        assertNotNull(target)
        val expectedTarget = requireNotNull(target)

        dashboardEnvironment.listenToDoTaskDiff().test {
            expectNoEvents()

            stepEnvironment.updateTaskDueDate(expectedTarget, true, initialTask.id)

            val diff = awaitItem()
            assertTrue(diff.addedTask.isEmpty())
            assertTrue(diff.deletedTask.isEmpty())

            val modified = diff.modifiedTask[initialTask.id]
            assertNotNull(modified)
            assertEquals(expectedTarget, modified?.dueDate)
            assertEquals(true, modified?.isDueDateTimeSet)

            assertEquals(listOf(expectedTarget.toMillis()), shadowAlarmManager.scheduledAlarms.map { it.triggerAtMs })

            cancelAndIgnoreRemainingEvents()
        }
    }
}
