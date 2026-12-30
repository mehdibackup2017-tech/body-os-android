package com.bodyos.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.DpSize
import androidx.glance.*
import androidx.glance.text.*
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.actionParametersOf
import android.content.Intent
import androidx.glance.layout.*
import androidx.glance.unit.ColorProvider
import androidx.compose.runtime.Composable
import androidx.glance.action.ActionParameters
import androidx.glance.LocalSize
import com.bodyos.MainActivity
import com.bodyos.data.BodyRepository
import com.bodyos.data.BodyState
import kotlinx.coroutines.flow.first

private val lime = ColorProvider(android.graphics.Color.rgb(180,248,42))
private val white = ColorProvider(android.graphics.Color.WHITE)
private val muted = ColorProvider(android.graphics.Color.LTGRAY)
private val orange = ColorProvider(android.graphics.Color.rgb(255,159,10))
private val black = ColorProvider(android.graphics.Color.BLACK)
private val actionKey = ActionParameters.Key<String>("action")

open class BodyOsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 90.dp), DpSize(250.dp, 180.dp), DpSize(250.dp, 360.dp)))
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val s = BodyRepository(context).state.first()
        provideContent {
            val size = LocalSize.current
            if (size.height < 130.dp || size.width < 150.dp) SmallContent(s)
            else if (size.height < 280.dp) MediumContent(s)
            else LargeContent(s)
        }
    }
}

@Composable
private fun SmallContent(s: BodyState) {
    Column(GlanceModifier.fillMaxSize().background(black).padding(12.dp), verticalAlignment=Alignment.Vertical.CenterVertically) {
        Text("BODY OS", style=TextStyle(color=muted, fontSize=10.sp, fontWeight=FontWeight.Bold))
        Row(verticalAlignment=Alignment.Vertical.CenterVertically) {
            Text("${s.water}/12", style=TextStyle(color=white, fontSize=24.sp, fontWeight=FontWeight.Bold))
            Spacer(GlanceModifier.width(4.dp)); Text("cups", style=TextStyle(color=muted, fontSize=10.sp))
        }
        Row(horizontalAlignment=Alignment.Horizontal.Start) {
            repeat(12) { i -> Box(GlanceModifier.defaultWeight().height(5.dp).background(if(i<s.water) lime else ColorProvider(android.graphics.Color.rgb(51, 51, 51)))) {} }
        }
        Row {
            Text("−", GlanceModifier.clickable(actionRunCallback<WidgetAction>(actionParametersOf(actionKey to "water-"))).padding(5.dp), TextStyle(color=white, fontSize=18.sp))
            Text("+", GlanceModifier.clickable(actionRunCallback<WidgetAction>(actionParametersOf(actionKey to "water+"))).padding(5.dp), TextStyle(color=white, fontSize=18.sp))
        }
    }
}
@Composable
private fun MediumContent(s: BodyState) {
    Column(GlanceModifier.fillMaxSize().background(black).padding(12.dp), verticalAlignment=Alignment.Vertical.Top) {
        Row(verticalAlignment=Alignment.Vertical.CenterVertically) {
            Text("${s.completedCount}/${s.dueCount}", style=TextStyle(color=lime, fontSize=22.sp, fontWeight=FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text("BODY OS", style=TextStyle(color=muted, fontSize=10.sp))
        }
        Row(verticalAlignment=Alignment.Vertical.CenterVertically) {
            Text("WATER  ${s.water}/12", style=TextStyle(color=white, fontSize=16.sp, fontWeight=FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text("−", GlanceModifier.clickable(actionRunCallback<WidgetAction>(actionParametersOf(actionKey to "water-"))).padding(5.dp), TextStyle(color=white, fontSize=18.sp))
            Text("+", GlanceModifier.clickable(actionRunCallback<WidgetAction>(actionParametersOf(actionKey to "water+"))).padding(5.dp), TextStyle(color=white, fontSize=18.sp))
        }
        Row(horizontalAlignment=Alignment.Horizontal.Start) { repeat(12) { i -> Box(GlanceModifier.defaultWeight().height(5.dp).background(if(i<s.water) lime else ColorProvider(android.graphics.Color.rgb(51, 51, 51)))) {} } }
        Spacer(GlanceModifier.height(6.dp))
        Row {
            HabitButton("PROTEIN", s.proteinDone, "protein")
            HabitButton("SHAKE", s.shake, "shake", enabled=s.liftingDay)
            HabitButton("CREATINE", s.creatine, "creatine")
        }
        Row {
            HabitButton("STEPS", s.steps, "steps")
            HabitButton("SLEEP", s.sleepDone, "sleep")
            HabitButton("EXERCISE", s.exercise, "exercise")
        }
        Text("WEIGHT  ${s.weight?.let { "%.1f".format(it) } ?: "LOG"}  →", GlanceModifier.clickable(actionRunCallback<OpenAppAction>()).padding(top=6.dp), TextStyle(color=white, fontSize=12.sp))
    }
}
@Composable
private fun LargeContent(s: BodyState) {
    Column(GlanceModifier.fillMaxSize().background(black).padding(14.dp)) {
        Row(verticalAlignment=Alignment.Vertical.CenterVertically) {
            Text("BODY OS", style=TextStyle(color=white, fontSize=15.sp, fontWeight=FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text("${s.completedCount}/${s.dueCount}", style=TextStyle(color=lime, fontSize=22.sp, fontWeight=FontWeight.Bold))
        }
        Text(if(s.perfectDay) "PERFECT DAY" else "TODAY", style=TextStyle(color=muted, fontSize=10.sp))
        Spacer(GlanceModifier.height(8.dp))
        Row(horizontalAlignment=Alignment.Horizontal.Start) {
            repeat(7) { i ->
                Column(GlanceModifier.defaultWeight(), horizontalAlignment=Alignment.Horizontal.CenterHorizontally) {
                    Box(GlanceModifier.width(12.dp).height((8 + if(i < s.completedCount) 22 else 3).dp).background(if(i < s.completedCount) lime else ColorProvider(android.graphics.Color.rgb(51, 51, 51)))) {}
                }
            }
        }
        Spacer(GlanceModifier.height(10.dp))
        Row {
            HabitButton("WATER ${s.water}/12", s.water>=12, "water")
            HabitButton("PROTEIN", s.proteinDone, "protein")
            if(s.liftingDay) HabitButton("SHAKE", s.shake, "shake")
        }
        Row {
            HabitButton("CREATINE", s.creatine, "creatine")
            HabitButton("STEPS", s.steps, "steps")
        }
        Row {
            HabitButton("SLEEP ${s.sleep}h", s.sleepDone, "sleep")
            HabitButton(s.workout.uppercase(), s.exercise, "exercise")
        }
        Text(if(s.weightPage) "WEIGHT GRAPH" else "WEIGHT  ${s.weight?.let { "%.1f".format(it) } ?: "—"} lb",
            GlanceModifier.clickable(actionRunCallback<WidgetAction>(actionParametersOf(actionKey to "weightPage"))).padding(top=10.dp),
            TextStyle(color=lime, fontSize=12.sp))
        if(s.weightPage) {
            Text(s.weights.takeLast(7).joinToString("   ") { "%.1f".format(it.pounds) }, style=TextStyle(color=white, fontSize=11.sp))
        }
    }
}
@Composable
private fun RowScope.HabitButton(label: String, done: Boolean, id: String, enabled: Boolean = true) {
    Column(GlanceModifier.defaultWeight().padding(3.dp).clickable(if(enabled) actionRunCallback<WidgetAction>(actionParametersOf(actionKey to id)) else actionRunCallback<OpenAppAction>())) {
        Text(if(done) "●" else "○", style=TextStyle(color=if(done) lime else muted, fontSize=17.sp))
        Text(label, style=TextStyle(color=if(enabled) white else muted, fontSize=9.sp))
    }
}
class WidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val action = parameters[actionKey] ?: return
        val repo = BodyRepository(context)
        when(action) {
            "water+" -> repo.adjustWater(1)
            "water-" -> repo.adjustWater(-1)
            "weightPage" -> repo.toggleWeightPage()
            "protein" -> { val s=repo.state.first(); repo.toggleProtein(if(!s.proteinOne) 1 else 2) }
            else -> repo.toggle(action)
        }
        BodyOsWidget().updateAll(context)
        BodyOsMediumWidget().updateAll(context)
        BodyOsLargeWidget().updateAll(context)
    }
}
class BodyOsMediumWidget : BodyOsWidget()
class BodyOsLargeWidget : BodyOsWidget()

class BodyOsWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = BodyOsWidget() }
class BodyOsMediumWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = BodyOsWidget() }
class BodyOsLargeWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = BodyOsWidget() }


class OpenAppAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }
}
