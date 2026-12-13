package com.foss.clock.domain.mission

import kotlin.random.Random

data class MathProblem(
    val expression: String,
    val answer: Int
)

/**
 * Generates arithmetic problems for Easy, Medium, and Hard Math missions
 * and for the 15-problem Hard Escape Hatch.
 */
object MathGenerator {

    fun generate(difficulty: Difficulty, random: Random = Random.Default): MathProblem =
        when (difficulty) {
            Difficulty.EASY -> generateEasy(random)
            Difficulty.MEDIUM -> generateMedium(random)
            Difficulty.HARD -> generateHard(random)
        }

    private fun generateEasy(random: Random): MathProblem {
        val isAdd = random.nextBoolean()
        val a = random.nextInt(10, 100)
        val b = random.nextInt(10, 100)
        return if (isAdd) {
            MathProblem("$a + $b", a + b)
        } else {
            val high = maxOf(a, b)
            val low = minOf(a, b)
            MathProblem("$high - $low", high - low)
        }
    }

    private fun generateMedium(random: Random): MathProblem {
        return when (random.nextInt(3)) {
            0 -> { // 3-digit addition
                val a = random.nextInt(100, 1000)
                val b = random.nextInt(100, 1000)
                MathProblem("$a + $b", a + b)
            }
            1 -> { // 3-digit subtraction (non-negative)
                val a = random.nextInt(100, 1000)
                val b = random.nextInt(100, 1000)
                val high = maxOf(a, b)
                val low = minOf(a, b)
                MathProblem("$high - $low", high - low)
            }
            else -> { // 2-digit × 1-digit
                val a = random.nextInt(12, 100)
                val b = random.nextInt(3, 10)
                MathProblem("$a × $b", a * b)
            }
        }
    }

    private fun generateHard(random: Random): MathProblem {
        return when (random.nextInt(4)) {
            0 -> { // 2-digit × 2-digit
                val a = random.nextInt(12, 50)
                val b = random.nextInt(12, 40)
                MathProblem("$a × $b", a * b)
            }
            1 -> { // Compound (a × b) ± c
                val a = random.nextInt(12, 40)
                val b = random.nextInt(4, 10)
                val product = a * b
                val isAdd = random.nextBoolean()
                if (isAdd) {
                    val c = random.nextInt(15, 100)
                    MathProblem("($a × $b) + $c", product + c)
                } else {
                    val maxC = (product - 1).coerceAtLeast(15)
                    val c = if (maxC <= 15) 15 else random.nextInt(15, minOf(100, maxC + 1))
                    MathProblem("($a × $b) - $c", product - c)
                }
            }
            2 -> { // 3-term 2-digit arithmetic
                val a = random.nextInt(25, 100)
                val b = random.nextInt(25, 100)
                val sum = a + b
                if (random.nextBoolean()) {
                    val c = random.nextInt(25, 100)
                    MathProblem("$a + $b + $c", sum + c)
                } else {
                    val c = random.nextInt(15, minOf(100, sum))
                    MathProblem("$a + $b - $c", sum - c)
                }
            }
            else -> { // Clean integer division + offset
                val divisor = random.nextInt(4, 16)
                val quotient = random.nextInt(12, 50)
                val dividend = divisor * quotient
                val offset = random.nextInt(10, 60)
                MathProblem("($dividend ÷ $divisor) + $offset", quotient + offset)
            }
        }
    }
}
