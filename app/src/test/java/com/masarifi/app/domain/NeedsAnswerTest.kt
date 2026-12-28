package com.masarifi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NeedsAnswerTest {
    @Test fun unknownLast4sExcludesKnownAndIgnored() {
        val texts = listOf(
            "Purchase EGP 100 with card ****1111",
            "Purchase EGP 200 with card ****2222",
            "Purchase EGP 300 with card ****3333",
            "Again card ****2222"
        )
        assertEquals(listOf("2222"), unknownLast4s(texts, listOf("1111"), "3333"))
    }

    @Test fun unknownLast4sCapsAtThree() {
        val texts = (1..6).map { "card ****100$it" }
        assertEquals(3, unknownLast4s(texts, emptyList(), "").size)
    }

    @Test fun bareAmountIsNotACard() {
        assertEquals(emptyList<String>(), unknownLast4s(listOf("EGP 1234 paid"), emptyList(), ""))
    }

    @Test fun dismissedRoundTrip() {
        val csv = addDismissedNeedsAnswer(addDismissedNeedsAnswer("", "missed"), "unknown:2222")
        assertEquals(setOf("missed", "unknown:2222"), parseDismissedNeedsAnswer(csv))
    }
}
