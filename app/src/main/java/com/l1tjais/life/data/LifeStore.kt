package com.l1tjais.life.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** The life areas you can pick on first open. */
enum class LifeArea(val title: String, val hint: String) {
    FOCUS("Screen and focus", "Screen time goal, screen-free streaks"),
    HEALTH("Health and body", "Weight, sleep, movement, food"),
    MONEY("Money", "Spending, saving, goals"),
    PLANS("Plans and tasks", "Today, this week, someday"),
    PEOPLE("People", "Friends, family, who to reach out to"),
    HABITS("Habits", "Small things done daily"),
    MIND("Mind and mood", "How you feel, journal"),
    GROWTH("Growth", "Skills, reading, learning"),
}

data class FocusTask(val text: String, val area: String, val done: Boolean)

data class LogEntry(val date: String, val kind: String, val value: String, val note: String)

data class LifeState(
    val onboarded: Boolean = false,
    val name: String = "",
    val why: String = "",
    val areas: Set<LifeArea> = emptySet(),
    /** Daily phone screen time goal. */
    val screenLimitMinutes: Int = 180,
    val screenFree: Set<String> = emptySet(),
    val today: String = LocalDate.now().toString(),
    val tasks: List<FocusTask> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
)

/**
 * Everything stays on the phone, saved as one small JSON document.
 * Simple on purpose: easy to back up or move later.
 */
class LifeStore(context: Context) {
    private val prefs = context.getSharedPreferences("life", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(rollDay(load()))
    val state: StateFlow<LifeState> = _state

    fun update(change: (LifeState) -> LifeState) {
        val next = change(rollDay(_state.value))
        _state.value = next
        save(next)
    }

    /** Called when the app comes back to the front, so a new day starts fresh. */
    fun refreshDay() = update { it }

    private fun rollDay(s: LifeState): LifeState {
        val now = LocalDate.now().toString()
        if (s.today == now) return s
        return s.copy(
            today = now,
            tasks = s.tasks.filter { !it.done }.map { it.copy(done = false) },
        )
    }

    private fun load(): LifeState {
        val raw = prefs.getString("state", null) ?: return LifeState()
        return runCatching {
            val o = JSONObject(raw)
            LifeState(
                onboarded = o.optBoolean("onboarded"),
                name = o.optString("name"),
                why = o.optString("why"),
                areas = o.optJSONArray("areas").strings()
                    .mapNotNull { n -> LifeArea.entries.find { it.name == n } }.toSet(),
                screenLimitMinutes = o.optInt("screenLimitMinutes", 180),
                screenFree = o.optJSONArray("screenFree").strings().toSet(),
                today = o.optString("today", LocalDate.now().toString()),
                tasks = o.optJSONArray("tasks").objects().map {
                    FocusTask(it.optString("text"), it.optString("area"), it.optBoolean("done"))
                },
                logs = o.optJSONArray("logs").objects().map {
                    LogEntry(it.optString("date"), it.optString("kind"), it.optString("value"), it.optString("note"))
                },
            )
        }.getOrDefault(LifeState())
    }

    private fun save(s: LifeState) {
        val o = JSONObject()
            .put("onboarded", s.onboarded)
            .put("name", s.name)
            .put("why", s.why)
            .put("areas", JSONArray(s.areas.map { it.name }))
            .put("screenLimitMinutes", s.screenLimitMinutes)
            .put("screenFree", JSONArray(s.screenFree.toList()))
            .put("today", s.today)
            .put("tasks", JSONArray(s.tasks.map {
                JSONObject().put("text", it.text).put("area", it.area).put("done", it.done)
            }))
            .put("logs", JSONArray(s.logs.map {
                JSONObject().put("date", it.date).put("kind", it.kind).put("value", it.value).put("note", it.note)
            }))
        prefs.edit().putString("state", o.toString()).apply()
    }
}

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
