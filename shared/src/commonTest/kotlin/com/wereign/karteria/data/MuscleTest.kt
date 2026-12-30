package com.wereign.karteria.data

import kotlin.test.Test
import kotlin.test.assertEquals

class MuscleTest {
    // Saved exercises contain these keys. Adding one is fine; changing or removing one loses data.
    @Test
    fun keysAndRegionsStayTheSame() {
        val expected = mapOf(
            BodyRegion.ChestAndBack to listOf("chest", "lats", "upper_back", "traps", "lower_back"),
            BodyRegion.Shoulders to listOf("front_delts", "side_delts", "rear_delts"),
            BodyRegion.Arms to listOf("biceps", "triceps", "forearms"),
            BodyRegion.Core to listOf("abs", "obliques"),
            BodyRegion.Legs to listOf(
                "glutes", "quads", "hamstrings", "adductors", "abductors", "calves", "tibialis",
            ),
        )
        assertEquals(expected, Muscle.entries.groupBy({ it.region }, { it.key }))
        for (muscle in Muscle.entries) assertEquals(muscle, Muscle.fromKey(muscle.key))
    }
}
