package com.cadence.app.ui.components

import com.cadence.app.core.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MuscleMapHitTest {

    @Test
    fun `hitTestFrontMuscle maps key anatomical coordinates symmetrically`() {
        assertEquals(MuscleGroup.CHEST, hitTestFrontMuscle(0.42f, 0.25f))
        assertEquals(MuscleGroup.CHEST, hitTestFrontMuscle(0.58f, 0.25f))
        assertEquals(MuscleGroup.FRONT_DELTS, hitTestFrontMuscle(0.26f, 0.23f))
        assertEquals(MuscleGroup.BICEPS, hitTestFrontMuscle(0.24f, 0.35f))
        assertEquals(MuscleGroup.FOREARMS, hitTestFrontMuscle(0.20f, 0.50f))
        assertEquals(MuscleGroup.ABS, hitTestFrontMuscle(0.48f, 0.40f))
        assertEquals(MuscleGroup.OBLIQUES, hitTestFrontMuscle(0.38f, 0.40f))
        assertEquals(MuscleGroup.QUADS, hitTestFrontMuscle(0.38f, 0.63f))
        assertEquals(MuscleGroup.ADDUCTORS, hitTestFrontMuscle(0.46f, 0.60f))
        assertEquals(MuscleGroup.CALVES, hitTestFrontMuscle(0.38f, 0.85f))
        assertNull(hitTestFrontMuscle(0.50f, 0.05f)) // head
    }

    @Test
    fun `hitTestBackMuscle maps key anatomical coordinates symmetrically`() {
        assertEquals(MuscleGroup.UPPER_BACK, hitTestBackMuscle(0.50f, 0.23f))
        assertEquals(MuscleGroup.REAR_DELTS, hitTestBackMuscle(0.26f, 0.23f))
        assertEquals(MuscleGroup.LATS, hitTestBackMuscle(0.38f, 0.32f))
        assertEquals(MuscleGroup.LOWER_BACK, hitTestBackMuscle(0.50f, 0.45f))
        assertEquals(MuscleGroup.TRICEPS, hitTestBackMuscle(0.24f, 0.35f))
        assertEquals(MuscleGroup.FOREARMS, hitTestBackMuscle(0.80f, 0.50f))
        assertEquals(MuscleGroup.GLUTES, hitTestBackMuscle(0.42f, 0.55f))
        assertEquals(MuscleGroup.HAMSTRINGS, hitTestBackMuscle(0.40f, 0.68f))
        assertEquals(MuscleGroup.CALVES, hitTestBackMuscle(0.62f, 0.85f))
        assertNull(hitTestBackMuscle(0.10f, 0.10f)) // empty margin
    }
}
