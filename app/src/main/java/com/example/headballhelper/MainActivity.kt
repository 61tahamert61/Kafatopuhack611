package com.example.headballhelper

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

data class CheatProfile(
    val id: String,
    val title: String,
    val oldValue: String,
    val newValue: String,
    val ggType: String, // "gg.TYPE_FLOAT" veya "gg.TYPE_DWORD"
    val freeze: Boolean,
    val enabled: Boolean = true
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HeadBallHelperScreen()
                }
            }
        }
    }
}

private fun buildLuaScript(profiles: List<CheatProfile>): String {
    val active = profiles.filter { it.enabled }
    if (active.isEmpty()) {
        return "-- Aktif profil secilmedi."
    }

    val sb = StringBuilder()
    sb.appendLine("local gg = gg")
    sb.appendLine("gg.toast(\"HeadBall Helper Script Baslatildi\")")
    sb.appendLine()

    active.forEachIndexed { idx, p ->
        val varPrefix = "r$idx"
        sb.appendLine("-- [${p.title}]")
        sb.appendLine("gg.clearResults()")
        sb.appendLine("gg.searchNumber(\"${p.oldValue.trim()}\", ${p.ggType})")
        sb.appendLine("local c$idx = gg.getResultsCount()")
        sb.appendLine("if c$idx > 0 then")
        sb.appendLine("  local $varPrefix = gg.getResults(c$idx)")
        sb.appendLine("  for _, item in ipairs($varPrefix) do")
        sb.appendLine("    item.value = \"${p.newValue.trim()}\"")
        sb.appendLine("    item.freeze = ${p.freeze}")
        sb.appendLine("  end")
        sb.appendLine("  gg.setValues($varPrefix)")
        if (p.freeze) {
            sb.appendLine("  gg.addListItems($varPrefix)")
        }
        sb.appendLine("  gg.toast(\"${p.title}: \" .. c$idx .. \" sonuc guncellendi\")")
        sb.appendLine("else")
        sb.appendLine("  gg.toast(\"${p.title}: deger bulunamadi\")")
        sb.appendLine("end")
        sb.appendLine()
    }

    sb.appendLine("gg.toast(\"Tum aktif profiller islendi\")")
    return sb.toString()
}

@Composable
fun HeadBallHelperScreen() {
    val context = LocalContext.current

    val profiles = remember {
        mutableStateListOf(
            CheatProfile("speed", "Hiz", "1.0", "1.5", "gg.TYPE_FLOAT", freeze = true, enabled = true),
            CheatProfile("jump", "Zipla / Yukseklik", "1.0", "1.6", "gg.TYPE_FLOAT", freeze = true, enabled = true),
            CheatProfile("power", "Guc / Sut", "1.0", "2.0", "gg.TYPE_FLOAT", freeze = false, enabled = false),
            CheatProfile("goal", "Gol / Skor", "0", "99", "gg.TYPE_DWORD", freeze = false, enabled = false)
        )
    }

    var generatedScript by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Kafa Topu 1 - Profil & Lua Üretici", style = MaterialTheme.typography.titleLarge)
        Text(
            "Aktif profilleri seç, GameGuardian'da test ettiğin değerleri gir ve Lua kodunu üret.",
            style = MaterialTheme.typography.bodySmall
        )

        profiles.forEachIndexed { index, item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = item.enabled,
                            onCheckedChange = { checked ->
                                profiles[index] = item.copy(enabled = checked)
                            }
                        )
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = item.oldValue,
                            onValueChange = { profiles[index] = item.copy(oldValue = it) },
                            label = { Text("Eski") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = item.newValue,
                            onValueChange = { profiles[index] = item.copy(newValue = it) },
                            label = { Text("Yeni") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = item.ggType == "gg.TYPE_FLOAT",
                                onClick = { profiles[index] = item.copy(ggType = "gg.TYPE_FLOAT") },
                                label = { Text("FLOAT") }
                            )
                            FilterChip(
                                selected = item.ggType == "gg.TYPE_DWORD",
                                onClick = { profiles[index] = item.copy(ggType = "gg.TYPE_DWORD") },
                                label = { Text("DWORD") }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = item.freeze,
                                onCheckedChange = { profiles[index] = item.copy(freeze = it) }
                            )
                            Text("Freeze")
                        }
                    }
                }
            }
        }

        Button(
            onClick = { generatedScript = buildLuaScript(profiles) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Lua Script Üret")
        }

        if (generatedScript.isNotEmpty()) {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("GG Lua Script", generatedScript))
                    Toast.makeText(context, "Script panoya kopyalandı", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kodu Panoya Kopyala")
            }

            OutlinedTextField(
                value = generatedScript,
                onValueChange = { generatedScript = it },
                label = { Text("Üretilen GameGuardian Lua Kodu") },
                modifier = Modifier.fillMaxWidth().height(240.dp)
            )
        }
    }
}
