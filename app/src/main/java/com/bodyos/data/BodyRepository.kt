package com.bodyos.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val Context.bodyStore by preferencesDataStore(name = "body_os")
private val STATE_KEY = stringPreferencesKey("state_json")

class BodyRepository(private val context: Context) {
    val state: Flow<BodyState> = context.bodyStore.data.map { prefs ->
        decode(prefs[STATE_KEY]).let { rollForward(it, LocalDate.now()) }
    }


    suspend fun update(transform: (BodyState) -> BodyState): BodyState {
        var result = BodyState()
        context.bodyStore.edit { prefs ->
            val old = rollForward(decode(prefs[STATE_KEY]), LocalDate.now())
            result = transform(old)
            prefs[STATE_KEY] = encode(result)
        }
        return result
    }

    suspend fun adjustWater(delta: Int) = update { s ->
        val nextWater = (s.water + delta).coerceIn(0, 12)
        val was = s.water >= 12
        val done = nextWater >= 12
        val old = s.streaks["water"] ?: 0
        val previous = s.streakBeforeToday["water"] ?: old
        val streak = when { !was && done -> old + 1; was && !done -> previous; else -> old }
        val before = if (!was && done) s.streakBeforeToday + ("water" to old) else s.streakBeforeToday
        s.copy(water = nextWater, streaks = s.streaks + ("water" to streak),
            completedToday = if (done) s.completedToday + "water" else s.completedToday - "water",
            streakBeforeToday = before)
    }

    suspend fun toggle(id: String): BodyState = update { s ->
        if (id == "shake" && !s.liftingDay) return@update s
        val wasDone = s.isDone(id)
        val nowDone = !wasDone
        val oldStreak = s.streaks[id] ?: 0
        val previous = s.streakBeforeToday[id] ?: oldStreak
        val nextStreak = if (nowDone) oldStreak + 1 else previous
        val completed = if (nowDone) s.completedToday + id else s.completedToday - id
        val streaks = s.streaks + (id to nextStreak)
        val before = if (nowDone) s.streakBeforeToday + (id to oldStreak) else s.streakBeforeToday
        when (id) {
            "water" -> s.copy(water = if (nowDone) 12 else 0, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            "protein" -> s.copy(proteinOne = nowDone, proteinTwo = nowDone, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            "shake" -> s.copy(shake = nowDone, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            "creatine" -> s.copy(creatine = nowDone, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            "steps" -> s.copy(steps = nowDone, streaks = streaks, completedToday = completed, streaks = streaks, streakBeforeToday = before)
            "sleep" -> s.copy(sleep = if (nowDone) 7.0 else 0.0, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            "exercise" -> s.copy(exercise = nowDone, streaks = streaks, completedToday = completed, streakBeforeToday = before)
            else -> s
        }
    }

    suspend fun toggleProtein(meal: Int): BodyState = update { s ->
        val one = if (meal == 1) !s.proteinOne else s.proteinOne
        val two = if (meal == 2) !s.proteinTwo else s.proteinTwo
        val was = s.proteinDone
        val done = one && two
        val old = s.streaks["protein"] ?: 0
        val prev = s.streakBeforeToday["protein"] ?: old
        val streak = when { !was && done -> old + 1; was && !done -> prev; else -> old }
        val before = if (!was && done) s.streakBeforeToday + ("protein" to old) else s.streakBeforeToday
        s.copy(proteinOne = one, proteinTwo = two,
            streaks = s.streaks + ("protein" to streak),
            completedToday = if (done) s.completedToday + "protein" else s.completedToday - "protein",
            streakBeforeToday = before)
    }

    suspend fun setSleep(value: Double): BodyState = update { s ->
        val was = s.sleepDone
        val done = value >= 7.0
        val old = s.streaks["sleep"] ?: 0
        val prev = s.streakBeforeToday["sleep"] ?: old
        val streak = when { !was && done -> old + 1; was && !done -> prev; else -> old }
        val before = if (!was && done) s.streakBeforeToday + ("sleep" to old) else s.streakBeforeToday
        s.copy(sleep = value.coerceIn(0.0, 16.0), streaks = s.streaks + ("sleep" to streak),
            completedToday = if (done) s.completedToday + "sleep" else s.completedToday - "sleep",
            streakBeforeToday = before)
    }

    suspend fun saveWeight(pounds: Double): BodyState = update { s ->
        val today = s.date
        val list = s.weights.filterNot { it.date == today } + WeightEntry(today, pounds)
        s.copy(weight = pounds, weights = list.sortedBy { it.date })
    }

    suspend fun toggleWeightPage() = update { it.copy(weightPage = !it.weightPage) }

    private fun rollForward(s: BodyState, today: LocalDate): BodyState {
        val oldDate = runCatching { LocalDate.parse(s.date) }.getOrElse { today }
        if (oldDate == today) return s
        val gap = ChronoUnit.DAYS.between(oldDate, today)
        val streaks = s.streaks.toMutableMap()
        if (gap > 1) {
            habitIds.forEach { streaks[it] = 0 }
        } else {
            val oldWasLifting = oldDate.dayOfWeek.value in listOf(1, 2, 4, 5)
            val doneYesterday = mapOf(
                "water" to (s.water >= 12), "protein" to s.proteinDone,
                "shake" to s.shake, "creatine" to s.creatine, "steps" to s.steps,
                "sleep" to s.sleepDone, "exercise" to s.exercise
            )
            habitIds.forEach { id ->
                val due = id != "shake" || oldWasLifting
                if (due && doneYesterday[id] != true) streaks[id] = 0
            }
        }
        return BodyState(date = today.toString(), weights = s.weights, streaks = streaks)
    }

    private fun encode(s: BodyState): String {
        val root = JSONObject()
        root.put("date", s.date).put("water", s.water).put("p1", s.proteinOne).put("p2", s.proteinTwo)
            .put("shake", s.shake).put("creatine", s.creatine).put("steps", s.steps)
            .put("sleep", s.sleep).put("exercise", s.exercise)
            .put("weight", s.weight ?: JSONObject.NULL).put("weightPage", s.weightPage)
        val streak = JSONObject(); s.streaks.forEach { (k,v) -> streak.put(k,v) }; root.put("streaks", streak)
        val completed = JSONArray(); s.completedToday.forEach { completed.put(it) }; root.put("completed", completed)
        val before = JSONObject(); s.streakBeforeToday.forEach { (k,v) -> before.put(k,v) }; root.put("before", before)
        val weights = JSONArray(); s.weights.forEach { weights.put(JSONObject().put("date",it.date).put("pounds",it.pounds)) }; root.put("weights",weights)
        return root.toString()
    }

    private fun decode(raw: String?): BodyState {
        if (raw.isNullOrBlank()) return BodyState()
        return runCatching {
            val o = JSONObject(raw)
            val st = o.optJSONObject("streaks") ?: JSONObject()
            val streaks = habitIds.associateWith { st.optInt(it, 0) }
            val completedJson = o.optJSONArray("completed") ?: JSONArray()
            val completed = (0 until completedJson.length()).map { completedJson.optString(it) }.toSet()
            val b = o.optJSONObject("before") ?: JSONObject()
            val before = habitIds.filter { b.has(it) }.associateWith { b.optInt(it) }
            val wa = o.optJSONArray("weights") ?: JSONArray()
            val weights = (0 until wa.length()).map {
                val w = wa.getJSONObject(it); WeightEntry(w.getString("date"), w.getDouble("pounds"))
            }
            val weight = if (o.isNull("weight")) null else o.optDouble("weight")
            BodyState(date=o.optString("date", LocalDate.now().toString()), water=o.optInt("water"),
                proteinOne=o.optBoolean("p1"), proteinTwo=o.optBoolean("p2"), shake=o.optBoolean("shake"),
                creatine=o.optBoolean("creatine"), steps=o.optBoolean("steps"), sleep=o.optDouble("sleep"),
                exercise=o.optBoolean("exercise"), weight=weight, weights=weights, streaks=streaks,
                completedToday=completed, streakBeforeToday=before, weightPage=o.optBoolean("weightPage"))
        }.getOrElse { BodyState() }
    }
}
