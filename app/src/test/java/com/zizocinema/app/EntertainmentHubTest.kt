package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntertainmentHubTest {
    @Test
    fun quizQuestionsAreCompleteAndHaveFourChoices() {
        assertEquals(10, entertainmentQuizQuestions.size)
        entertainmentQuizQuestions.forEach { question ->
            assertEquals(4, question.answers.size)
            assertTrue(question.correctAnswer in question.answers.indices)
            assertTrue(question.question.isNotBlank())
            assertTrue(question.explanation.isNotBlank())
        }
    }

    @Test
    fun quizAnswerCheckerAcceptsOnlyTheCorrectChoice() {
        entertainmentQuizQuestions.forEachIndexed { index, question ->
            assertTrue(isEntertainmentQuizAnswerCorrect(index, question.correctAnswer))
            question.answers.indices.filter { it != question.correctAnswer }.forEach { wrong ->
                assertFalse(isEntertainmentQuizAnswerCorrect(index, wrong))
            }
        }
    }

    @Test
    fun quizAnswerCheckerRejectsInvalidIndexes() {
        assertFalse(isEntertainmentQuizAnswerCorrect(-1, 0))
        assertFalse(isEntertainmentQuizAnswerCorrect(0, -1))
        assertFalse(isEntertainmentQuizAnswerCorrect(entertainmentQuizQuestions.size, 0))
    }
}
