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
        assertEquals(MissionRunnerState.Completed, runner.advance())
    }

    @Test
    fun mathGenerator_answersMatchEvaluatedExpressions() {
        val rng = Random(99)
        for (diff in Difficulty.entries) {
            repeat(200) {
                val problem = MathGenerator.generate(diff, rng)
                assertEquals(
                    "Mismatch for '${problem.expression}'",
                    evaluateExpression(problem.expression),
                    problem.answer
                )
            }
        }
    }

    @Test
    fun missionRunner_handlesEmptyInitialIndexAndParsing() {
        val emptyRunner = MissionRunner(emptyList())
        assertEquals(MissionRunnerState.Empty, emptyRunner.state.value)
        assertEquals(MissionRunnerState.Empty, emptyRunner.advance())

        val missions = listOf(
            MissionConfig.StepCount(targetSteps = 10),
            MissionConfig.Math(difficulty = Difficulty.EASY, problemCount = 2)
        )
        val negativeStart = MissionRunner(missions, initialIndex = -1)
        val active0 = negativeStart.state.value as MissionRunnerState.Active
        assertEquals(0, active0.index)

        val pastEndStart = MissionRunner(missions, initialIndex = 5)
        assertEquals(MissionRunnerState.Completed, pastEndStart.state.value)

        val encoded = MissionRunner.encodeMissions(missions)
        assertEquals(missions, MissionRunner.parseMissions(encoded))
        assertEquals(emptyList<MissionConfig>(), MissionRunner.parseMissions("not-valid-json"))
    }

    private fun evaluateExpression(expr: String): Int {
        // Supports single-level parentheses like "(12 × 5) + 17" or "(120 ÷ 6) + 14" and left-to-right + / - / ×
        val parenMatch = Regex("""^\(([^)]+)\)\s*([+\-])\s*(\d+)$""").matchEntire(expr.trim())
        if (parenMatch != null) {
            val inner = evaluateFlat(parenMatch.groupValues[1])
            val op = parenMatch.groupValues[2]
            val rhs = parenMatch.groupValues[3].toInt()
            return if (op == "+") inner + rhs else inner - rhs
        }
        return evaluateFlat(expr)
    }

    private fun evaluateFlat(expr: String): Int {
        val tokens = expr.trim().split(Regex("""\s+"""))
        var acc = tokens[0].toInt()
        var i = 1
        while (i < tokens.size) {
            val op = tokens[i]
            val rhs = tokens[i + 1].toInt()
            acc = when (op) {
                "+" -> acc + rhs
                "-" -> acc - rhs
                "×" -> acc * rhs
                "÷" -> acc / rhs
                else -> error("Unexpected operator: $op in $expr")
            }
            i += 2
        }
        return acc
    }
}
