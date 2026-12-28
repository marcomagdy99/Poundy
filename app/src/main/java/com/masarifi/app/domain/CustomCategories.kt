package com.masarifi.app.domain

import com.masarifi.app.data.model.EgyptianPresets
import org.json.JSONArray
import org.json.JSONObject

data class CustomCategory(
    val name: String,
    val group: String,
    val emoji: String = "",
    val income: Boolean = false
)

data class CustomCategoriesState(
    val categories: List<CustomCategory> = emptyList(),
    val groups: List<String> = emptyList()
) {
    fun emojiFor(category: String): String =
        categories.firstOrNull { it.name.equals(category, ignoreCase = true) }?.emoji.orEmpty()

    fun isCustom(category: String): Boolean =
        categories.any { it.name.equals(category, ignoreCase = true) }
}

fun encodeCustomCategories(state: CustomCategoriesState): String {
    val root = JSONObject()
    root.put("groups", JSONArray(state.groups))
    root.put("categories", JSONArray().apply {
        state.categories.forEach { c ->
            put(JSONObject().apply {
                put("name", c.name); put("group", c.group)
                put("emoji", c.emoji); put("income", c.income)
            })
        }
    })
    return root.toString()
}

fun decodeCustomCategories(json: String): CustomCategoriesState {
    if (json.isBlank()) return CustomCategoriesState()
    return runCatching {
        val root = JSONObject(json)
        val groups = root.optJSONArray("groups")?.let { arr ->
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        } ?: emptyList()
        val cats = root.optJSONArray("categories")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.optJSONObject(i)
                CustomCategory(
                    name = o?.optString("name").orEmpty(),
                    group = o?.optString("group").orEmpty().ifBlank { "Other" },
                    emoji = o?.optString("emoji").orEmpty(),
                    income = o?.optBoolean("income", false) ?: false
                )
            }.filter { it.name.isNotBlank() }
        } ?: emptyList()
        CustomCategoriesState(cats, groups)
    }.getOrDefault(CustomCategoriesState())
}

/** Built-in groups with custom groups/categories merged in; built-ins always stay. */
fun mergedCategoryGroups(state: CustomCategoriesState): Map<String, List<String>> {
    val merged = linkedMapOf<String, MutableList<String>>()
    EgyptianPresets.categoryGroups.forEach { (group, cats) -> merged[group] = cats.toMutableList() }
    state.groups.forEach { group -> if (group !in merged) merged[group] = mutableListOf() }
    state.categories.filter { !it.income }.forEach { c ->
        val group = c.group.ifBlank { "Other" }
        val list = merged.getOrPut(group) { mutableListOf() }
        if (list.none { it.equals(c.name, ignoreCase = true) }) list.add(c.name)
    }
    return merged
}

fun mergedIncomeCategories(state: CustomCategoriesState): List<String> {
    val merged = EgyptianPresets.incomeCategories.toMutableList()
    state.categories.filter { it.income }.forEach { c ->
        if (merged.none { it.equals(c.name, ignoreCase = true) }) merged.add(c.name)
    }
    return merged
}

fun mergedExpenseCategories(state: CustomCategoriesState): List<String> =
    mergedCategoryGroups(state).values.flatten().distinct()

fun addCustomCategory(state: CustomCategoriesState, category: CustomCategory): CustomCategoriesState {
    val name = category.name.trim()
    if (name.isBlank()) return state
    val exists = (EgyptianPresets.expenseCategories + EgyptianPresets.incomeCategories +
        state.categories.map { it.name }).any { it.equals(name, ignoreCase = true) }
    if (exists) return state
    val group = category.group.trim().ifBlank { "Other" }
    val groups = if (group in EgyptianPresets.categoryGroups || group in state.groups) state.groups
        else state.groups + group
    return state.copy(
        categories = state.categories + category.copy(name = name, group = group, emoji = category.emoji.trim()),
        groups = groups
    )
}

fun addCustomGroup(state: CustomCategoriesState, group: String): CustomCategoriesState {
    val name = group.trim()
    if (name.isBlank() || name in EgyptianPresets.categoryGroups || name in state.groups) return state
    return state.copy(groups = state.groups + name)
}

fun removeCustomCategory(state: CustomCategoriesState, name: String): CustomCategoriesState =
    state.copy(categories = state.categories.filter { !it.name.equals(name, ignoreCase = true) })
