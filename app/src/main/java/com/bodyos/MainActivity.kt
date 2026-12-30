package com.bodyos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.bodyos.data.BodyRepository
import com.bodyos.data.BodyState
import com.bodyos.widget.BodyOsWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.time.LocalDate

private val Black = Color(0xFF000000)
private val White = Color(0xFFFFFFFF)
private val Muted = Color(0xFFB3B3B3)
private val Lime = Color(0xFFB4F82A)
private val Orange = Color(0xFFFF9F0A)

class MainActivity : ComponentActivity() {
    private lateinit var repo: BodyRepository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = BodyRepository(applicationContext)
        MidnightScheduler.schedule(applicationContext)
        setContent {
            val state by repo.state.collectAsState(initial = BodyState())
            MaterialTheme(colorScheme = darkColorScheme(background = Black, surface = Black, primary = Lime, onBackground = White, onSurface = White)) {
                BodyScreen(state, repo)
            }
        }
    }
}

@Composable
private fun BodyScreen(s: BodyState, repo: BodyRepository) {
    var showWeight by remember { mutableStateOf(false) }
    var weightInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(s) { BodyOsWidget().updateAll(context) }
    Column(Modifier.fillMaxSize().background(Black).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BODY OS", color=White, fontSize=22.sp, fontWeight=FontWeight.Bold, letterSpacing=2.sp)
                Text(LocalDate.now().toString(), color=Muted, fontSize=12.sp)
            }
            Text("${s.completedCount}/${s.dueCount}", color=Lime, fontSize=22.sp, fontWeight=FontWeight.Bold)
        }
        LinearProgressIndicator(progress = { s.completedCount.toFloat()/s.dueCount }, modifier=Modifier.fillMaxWidth().height(5.dp), color=Lime, trackColor=Color(0xFF292929))
        Text(if (s.perfectDay) "PERFECT DAY" else "TODAY'S SYSTEM", color=Muted, fontSize=11.sp, letterSpacing=1.5.sp)
        WaterCard(s, repo)
        ProteinCard(s, repo)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            if (s.liftingDay) HabitTile("Shake", "1 serving", s.shake, s.streaks["shake"] ?: 0, Modifier.weight(1f)) { scope.launch { repo.toggle("shake") } }
            HabitTile("Creatine", "5 g", s.creatine, s.streaks["creatine"] ?: 0, Modifier.weight(1f)) { scope.launch { repo.toggle("creatine") } }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            HabitTile("Steps", "10,000", s.steps, s.streaks["steps"] ?: 0, Modifier.weight(1f)) { scope.launch { repo.toggle("steps") } }
            Column(Modifier.weight(1f).background(Color(0xFF111111), RoundedCornerShape(14.dp)).padding(14.dp)) {
                Text("SLEEP", color=Muted, fontSize=10.sp, letterSpacing=1.sp)
                Text("${"%.1f".format(s.sleep)} h", color=White, fontSize=20.sp, fontWeight=FontWeight.Bold)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("−", color=White, modifier=Modifier.clickable { scope.launch { repo.setSleep(s.sleep - .5) } })
                    Text("+", color=Lime, modifier=Modifier.clickable { scope.launch { repo.setSleep(s.sleep + .5) } })
                    Text("LOG 7H", color=Lime, modifier=Modifier.clickable { scope.launch { repo.setSleep(7.0) } }, fontSize=10.sp)
                }
            }
        }
        HabitRow("Exercise", s.workout, s.exercise, s.streaks["exercise"] ?: 0) { scope.launch { repo.toggle("exercise") } }
        Row(Modifier.fillMaxWidth().background(Color(0xFF111111), RoundedCornerShape(14.dp)).clickable { showWeight = true }.padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("WEIGHT", color=Muted, fontSize=10.sp, letterSpacing=1.sp)
                Text(s.weight?.let { "%.1f lb".format(it) } ?: "Log today's weight", color=White, fontSize=20.sp)
                val first = s.weights.firstOrNull()?.pounds
                val diff = if (s.weight != null && first != null) s.weight-first else null
                if (diff != null) Text("${if (diff > 0) "↑" else if (diff < 0) "↓" else "→"} ${"%.1f".format(kotlin.math.abs(diff))} lb since first entry", color=if(diff < 0) Lime else Muted, fontSize=11.sp)
            }
            Text("+", color=Black, fontSize=22.sp, modifier=Modifier.background(White, CircleShape).padding(horizontal=13.dp, vertical=5.dp))
        }
        Text("WEIGHT HISTORY", color=Muted, fontSize=10.sp, letterSpacing=1.sp)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            items(s.weights.takeLast(7)) { entry ->
                Column(Modifier.background(Color(0xFF151515), RoundedCornerShape(8.dp)).padding(10.dp)) {
                    Text(entry.date.takeLast(5), color=Muted, fontSize=9.sp)
                    Text("%.1f".format(entry.pounds), color=Lime, fontSize=12.sp)
                }
            }
        }
    }
    if (showWeight) {
        AlertDialog(onDismissRequest={showWeight=false}, containerColor=Color(0xFF171717),
            title={Text("Log weight (lb)", color=White)},
            text={
                Column {
                    BasicTextField(value=weightInput, onValueChange={ weightInput=it.filter { c -> c.isDigit() || c=='.' }.take(6) },
                        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
                        textStyle=androidx.compose.ui.text.TextStyle(color=White, fontSize=24.sp),
                        decorationBox={ inner -> Box(Modifier.fillMaxWidth().background(Color(0xFF292929), RoundedCornerShape(8.dp)).padding(12.dp)) { if(weightInput.isEmpty()) Text("e.g. 182.4", color=Muted); inner() } })
                    Spacer(Modifier.height(8.dp))
                    Text("You can type 1824 to enter 182.4.", color=Muted, fontSize=11.sp)
                }
            },
            confirmButton={ TextButton(onClick={
                val n = if (weightInput.contains(".")) weightInput.toDoubleOrNull() else weightInput.toIntOrNull()?.let { it/10.0 }
                if (n != null && n > 0) scope.launch { repo.saveWeight(n); weightInput=""; showWeight=false }
            }) { Text("Save", color=Lime) } },
            dismissButton={ TextButton(onClick={showWeight=false}) { Text("Cancel", color=Muted) } })
    }
}

@Composable
private fun ProteinCard(s: BodyState, repo: BodyRepository) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().background(Color(0xFF111111), RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("PROTEIN", color=Muted, fontSize=10.sp, letterSpacing=1.5.sp)
        Text("${if(s.proteinOne) "✓" else "○"} MEAL 1       ${if(s.proteinTwo) "✓" else "○"} MEAL 2", color=White, fontSize=16.sp)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            TextButton(onClick={ scope.launch { repo.toggleProtein(1) } }) { Text("Meal 1", color=Lime) }
            TextButton(onClick={ scope.launch { repo.toggleProtein(2) } }) { Text("Meal 2", color=Lime) }
        }
        Streak(s.streaks["protein"] ?: 0, s.proteinDone)
    }
}
@Composable
private fun WaterCard(s: BodyState, repo: BodyRepository) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().background(Color(0xFF111111), RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("WATER", color=Muted, fontSize=10.sp, letterSpacing=1.5.sp)
                Text("${s.water}/12 cups", color=White, fontSize=24.sp, fontWeight=FontWeight.Bold)
                Text("${s.water*250} / 3,000 mL", color=Muted, fontSize=11.sp)
            }
            Text("−", color=White, fontSize=22.sp, modifier=Modifier.clickable { scope.launch { repo.adjustWater(-1) } }.padding(10.dp))
            Text("+", color=Black, fontSize=22.sp, modifier=Modifier.background(White, RoundedCornerShape(30.dp)).clickable { scope.launch { repo.adjustWater(1) } }.padding(horizontal=15.dp, vertical=7.dp))
        }
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            repeat(12) { i -> Box(Modifier.weight(1f).height(7.dp).background(if(i<s.water) Lime else Color(0xFF333333), RoundedCornerShape(4.dp))) }
        }
        Streak(s.streaks["water"] ?: 0, s.water >= 12)
    }
}

@Composable
private fun HabitRow(name: String, detail: String, done: Boolean, streak: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=10.dp), verticalAlignment=Alignment.CenterVertically) {
        CheckCircle(done)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(name, color=White, fontSize=15.sp); Text(detail, color=Muted, fontSize=11.sp) }
        Streak(streak, done)
    }
}
@Composable
private fun HabitTile(name: String, detail: String, done: Boolean, streak: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.background(Color(0xFF111111), RoundedCornerShape(14.dp)).clickable(onClick=onClick).padding(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) { CheckCircle(done); Spacer(Modifier.width(8.dp)); Text(name, color=White, fontSize=13.sp) }
        Text(detail, color=Muted, fontSize=10.sp, modifier=Modifier.padding(start=30.dp, top=4.dp))
        Streak(streak, done)
    }
}
@Composable
private fun CheckCircle(done: Boolean) {
    Box(Modifier.size(22.dp).background(if(done) Lime else Color.Transparent, CircleShape), contentAlignment=Alignment.Center) {
        if(done) Text("✓", color=Black, fontSize=14.sp, fontWeight=FontWeight.Bold)
        else Box(Modifier.fillMaxSize().padding(1.dp).background(Color.Transparent, CircleShape))
    }
}
@Composable
private fun Streak(count: Int, done: Boolean) {
    Text(if(count==0) "♧ 0" else if(done) "🔥 $count" else "♧ $count",
        color=when { count==0 -> Color(0xFF777777); done -> Orange; else -> Orange.copy(alpha=.75f) }, fontSize=10.sp)
}
