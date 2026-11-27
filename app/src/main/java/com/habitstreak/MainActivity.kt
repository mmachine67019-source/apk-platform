package com.habitstreak

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Habit(
    val name: String, val why: String, val streak: Int = 0,
    val lastDone: Long = -10, val restDay: Long = -10, val shieldWeek: Long = -10
)

fun today() = LocalDate.now().toEpochDay()
fun Habit.alive() = if (lastDone >= today() - 1) streak else 0
fun Habit.doneToday() = lastDone == today()
fun Habit.shieldReady() = shieldWeek != today() / 7 && !doneToday()

fun Habit.flame() = when {
    alive() >= 30 -> "🌟"
    alive() >= 7 -> "⚡"
    alive() >= 1 -> "🔥"
    else -> "🌱"
}

fun load(c: Context): List<Habit> {
    val a = JSONArray(c.getSharedPreferences("h", 0).getString("d", "[]")!!)
    return (0 until a.length()).map {
        val o = a.getJSONObject(it)
        Habit(
            o.getString("n"), o.getString("w"), o.getInt("s"),
            o.getLong("l"), o.getLong("r"), o.getLong("k")
        )
    }
}

fun save(c: Context, l: List<Habit>) {
    val a = JSONArray()
    l.forEach {
        a.put(
            JSONObject()
                .put("n", it.name)
                .put("w", it.why)
                .put("s", it.streak)
                .put("l", it.lastDone)
                .put("r", it.restDay)
                .put("k", it.shieldWeek)
        )
    }
    c.getSharedPreferences("h", 0).edit().putString("d", a.toString()).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                App()
            }
        }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val habits = remember {
        mutableStateListOf<Habit>().apply {
            addAll(load(ctx))
        }
    }

    var name by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    fun update(i: Int, h: Habit) {
        habits[i] = h
        save(ctx, habits)
    }

    Scaffold { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp)
        ) {
            Text(
                "Habit Streak 🔥",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )

            if (msg.isNotEmpty()) {
                Text(msg, color = MaterialTheme.colorScheme.primary)
            }

            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(habits) { i, h ->
                    Card(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${h.flame()} ${h.name}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text("${h.alive()} day streak")

                            if (!h.doneToday() && h.why.isNotEmpty()) {
                                Text("Your reason: ${h.why}")
                            }

                            if (h.doneToday()) {
                                Text(
                                    if (h.restDay == today())
                                        "Rest day used 🛡️"
                                    else
                                        "Done today ✅"
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(onClick = {
                                        val n = h.alive() + 1

                                        update(
                                            i,
                                            h.copy(
                                                streak = n,
                                                lastDone = today()
                                            )
                                        )

                                        msg = when (n) {
                                            7 -> "🎉 7 days in a row!"
                                            30 -> "🏆 30 days!"
                                            else -> "Nice! Day $n"
                                        }
                                    }) {
                                        Text("Done")
                                    }

                                    if (h.shieldReady()) {
                                        OutlinedButton(onClick = {
                                            update(
                                                i,
                                                h.copy(
                                                    streak = h.alive(),
                                                    lastDone = today(),
                                                    restDay = today(),
                                                    shieldWeek = today() / 7
                                                )
                                            )

                                            msg = "Streak protected 🛡️"
                                        }) {
                                            Text("Use shield 🛡️")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                name,
                { name = it },
                label = { Text("New habit") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                why,
                { why = it },
                label = { Text("Why does it matter to you?") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        habits.add(
                            0,
                            Habit(name.trim(), why.trim())
                        )

                        save(ctx, habits)
                        name = ""
                        why = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text("Add habit")
            }
        }
    }
}
