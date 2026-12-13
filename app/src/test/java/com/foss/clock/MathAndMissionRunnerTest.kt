package com.foss.clock

import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.domain.mission.MathGenerator
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.domain.mission.MissionRunnerState
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathAndMissionRunnerTest {

    @Test
    fun mathGenerator_neverProducesNegativeResults() {
        val rng = Random(42)
        for (diff in Difficulty.entries) {
            repeat(100) {
                val problem = MathGenerator.generate(diff, rng)
                assertTrue("Negative answer for ${problem.expression}", problem.answer >= 0)
            }
        }
    }

    @Test
    fun mathGenerator_hardIncludesTwoDigitMultiplicationAndDivision() {
        val rng = Random(7)
        val problems = List(80) { MathGenerator.generate(Difficulty.HARD, rng) }
        assertTrue(
            "Expected 2-digit x 2-digit problem in HARD",
            problems.any { !it.expression.contains("(") && it.expression.contains("×") }
        )
        assertTrue(
            "Expected division problem in HARD",
            problems.any { it.expression.contains("÷") }
        )
    }

    @Test
    fun missionRunner_advancesThroughChainToCompletion() {
        val missions = listOf(
            MissionConfig.StepCount(targetSteps = 25),
            MissionConfig.Math(difficulty = Difficulty.MEDIUM, problemCount = 3)
        )
        val runner = MissionRunner(missions)

        val first = runner.state.value as MissionRunnerState.Active
        assertEquals(0, first.index)
        assertEquals(2, first.total)
        assertTrue(first.config is MissionConfig.StepCount)

        val second = runner.advance() as MissionRunnerState.Active
        assertEquals(1, second.index)
        assertTrue(second.config is MissionConfig.Math)

        val done = runner.advance()
        assertEquals(MissionRunnerState.Completed, done)
    }
}
