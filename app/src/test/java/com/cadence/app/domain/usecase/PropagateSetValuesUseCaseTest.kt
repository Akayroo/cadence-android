package com.cadence.app.domain.usecase

import com.cadence.app.core.model.SetType
import com.cadence.app.domain.model.SetLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PropagateSetValuesUseCaseTest {

    private val useCase = PropagateSetValuesUseCase()

    @Test
    fun `propagates weight and reps only to subsequent incomplete working sets`() {
        val s1 = SetLog(id = "1", exerciseLogId = "log", setNumber = 1, weightKg = 60.0, reps = 10.0, isCompleted = false)
        val s2 = SetLog(id = "2", exerciseLogId = "log", setNumber = 2, weightKg = 50.0, reps = 8.0, isCompleted = false)
        val s3 = SetLog(id = "3", exerciseLogId = "log", setNumber = 3, weightKg = 50.0, reps = 8.0, isCompleted = true)
        val s4 = SetLog(id = "4", exerciseLogId = "log", setNumber = 4, weightKg = 45.0, reps = 8.0, setType = SetType.WARMUP)
        val s5 = SetLog(id = "5", exerciseLogId = "log", setNumber = 5, weightKg = null, reps = null, isCompleted = false)

        val changed = useCase(
            allSets = listOf(s1, s2, s3, s4, s5),
            editedSet = s1,
            propagateWeight = true,
            propagateReps = true,
        )

        assertEquals(2, changed.size)
        assertEquals("2", changed[0].id)
        assertEquals(60.0, changed[0].weightKg!!, 0.001)
        assertEquals(10.0, changed[0].reps!!, 0.001)
        assertEquals("5", changed[1].id)
        assertEquals(60.0, changed[1].weightKg!!, 0.001)
        assertEquals(10.0, changed[1].reps!!, 0.001)
    }

    @Test
    fun `does not propagate from warmup sets`() {
        val warmup = SetLog(id = "w1", exerciseLogId = "log", setNumber = 1, setType = SetType.WARMUP, weightKg = 20.0, reps = 12.0)
        val working = SetLog(id = "s1", exerciseLogId = "log", setNumber = 2, weightKg = 60.0, reps = 8.0)

        val changed = useCase(
            allSets = listOf(warmup, working),
            editedSet = warmup,
            propagateWeight = true,
            propagateReps = true,
        )

        assertTrue(changed.isEmpty())
    }
}
