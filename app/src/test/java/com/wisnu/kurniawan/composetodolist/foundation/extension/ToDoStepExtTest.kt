package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.mapper.toStepDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoStepDb
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep
import org.junit.Assert
import org.junit.Test

class ToDoStepExtTest {

    @Test
    fun toStepDb() {
        Assert.assertEquals(
            listOf(
                ToDoStepDb(
                    id = "id",
                    name = "name",
                    status = ToDoStatus.IN_PROGRESS,
                    taskId = "taskId",
                    createdAt = DateFactory.constantDate,
                    updatedAt = DateFactory.constantDate,
                )
            ),
            listOf(
                ToDoStep(
                    id = "id",
                    name = "name",
                    status = ToDoStatus.IN_PROGRESS,
                    createdAt = DateFactory.constantDate,
                    updatedAt = DateFactory.constantDate,
                )
            ).toStepDb("taskId")
        )
    }

    @Test
    fun toChecklistProgressEmptyReturnsNull() {
        Assert.assertNull(emptyList<ToDoStep>().toChecklistProgress())
    }

    @Test
    fun toChecklistProgressZeroCompleted() {
        val steps = listOf(
            step("s1", ToDoStatus.IN_PROGRESS),
            step("s2", ToDoStatus.IN_PROGRESS),
        )

        val progress = steps.toChecklistProgress()

        Assert.assertEquals(
            StepChecklistProgress(
                completedCount = 0,
                totalCount = 2,
                bulkAction = StepBulkStatusAction.COMPLETE_ALL,
            ),
            progress
        )
        Assert.assertEquals("0/2", progress?.countLabel)
        Assert.assertEquals(0f, progress?.progress ?: -1f, 0.0001f)
    }

    @Test
    fun toChecklistProgressPartialCompleted() {
        val steps = listOf(
            step("s1", ToDoStatus.COMPLETE),
            step("s2", ToDoStatus.IN_PROGRESS),
            step("s3", ToDoStatus.COMPLETE),
            step("s4", ToDoStatus.IN_PROGRESS),
        )

        val progress = steps.toChecklistProgress()

        Assert.assertEquals(
            StepChecklistProgress(
                completedCount = 2,
                totalCount = 4,
                bulkAction = StepBulkStatusAction.COMPLETE_ALL,
            ),
            progress
        )
        Assert.assertEquals("2/4", progress?.countLabel)
        Assert.assertEquals(0.5f, progress?.progress ?: -1f, 0.0001f)
    }

    @Test
    fun toChecklistProgressAllCompletedSwitchesToResetAll() {
        val steps = listOf(
            step("s1", ToDoStatus.COMPLETE),
            step("s2", ToDoStatus.COMPLETE),
            step("s3", ToDoStatus.COMPLETE),
        )

        val progress = steps.toChecklistProgress()

        Assert.assertEquals(
            StepChecklistProgress(
                completedCount = 3,
                totalCount = 3,
                bulkAction = StepBulkStatusAction.RESET_ALL,
            ),
            progress
        )
        Assert.assertEquals("3/3", progress?.countLabel)
        Assert.assertEquals(1f, progress?.progress ?: -1f, 0.0001f)
    }

    @Test
    fun stepIdsRequiringStatusReturnsOnlyDiffIds() {
        val steps = listOf(
            step("s1", ToDoStatus.COMPLETE),
            step("s2", ToDoStatus.IN_PROGRESS),
            step("s3", ToDoStatus.COMPLETE),
            step("s4", ToDoStatus.IN_PROGRESS),
        )

        Assert.assertEquals(
            listOf("s2", "s4"),
            steps.stepIdsRequiringStatus(ToDoStatus.COMPLETE)
        )
        Assert.assertEquals(
            listOf("s1", "s3"),
            steps.stepIdsRequiringStatus(ToDoStatus.IN_PROGRESS)
        )
        Assert.assertEquals(
            emptyList<String>(),
            listOf(step("s1", ToDoStatus.COMPLETE)).stepIdsRequiringStatus(ToDoStatus.COMPLETE)
        )
    }

    private fun step(id: String, status: ToDoStatus) = ToDoStep(
        id = id,
        name = id,
        status = status,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )
}
