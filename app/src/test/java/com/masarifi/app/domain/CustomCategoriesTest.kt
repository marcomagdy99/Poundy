package com.masarifi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomCategoriesTest {
    @Test fun mergeAddsCustomUnderGroup() {
        var state = CustomCategoriesState()
        state = addCustomGroup(state, "Pets")
        state = addCustomCategory(state, CustomCategory("Vet", "Pets", "🐾"))
        state = addCustomCategory(state, CustomCategory("Coffee Run", "Food & Drinks"))
        state = addCustomCategory(state, CustomCategory("Side Gig", "Income", income = true))
        val groups = mergedCategoryGroups(state)
        assertEquals(listOf("Vet"), groups["Pets"])
        assertTrue(groups["Food & Drinks"]!!.contains("Coffee Run"))
        assertTrue(groups["Food & Drinks"]!!.contains("Groceries"))
        assertTrue(mergedIncomeCategories(state).contains("Side Gig"))
        assertTrue(mergedExpenseCategories(state).contains("Vet"))
        assertEquals("🐾", state.emojiFor("Vet"))
    }

    @Test fun duplicatesAndBuiltinsRejected() {
        var state = addCustomCategory(CustomCategoriesState(), CustomCategory("Groceries", "Other"))
        assertTrue(state.categories.isEmpty())
        state = addCustomCategory(state, CustomCategory("Vet", "Other"))
        state = addCustomCategory(state, CustomCategory("vet", "Other"))
        assertEquals(1, state.categories.size)
        assertEquals(state, addCustomGroup(state, "Food & Drinks"))
    }

    @Test fun removeOnlyCustom() {
        var state = addCustomCategory(CustomCategoriesState(), CustomCategory("Vet", "Other"))
        assertTrue(state.isCustom("Vet"))
        assertFalse(state.isCustom("Groceries"))
        state = removeCustomCategory(state, "Vet")
        assertTrue(state.categories.isEmpty())
        assertTrue(mergedExpenseCategories(state).contains("Groceries"))
    }
}
