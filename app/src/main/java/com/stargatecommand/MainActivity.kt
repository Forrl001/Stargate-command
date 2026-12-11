package com.stargatecommand

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Screen = Color(0xFF030907)
private val Panel = Color(0xFF0A1712)
private val Green = Color(0xFF8BE6A8)
private val Muted = Color(0xFF4F9B70)
private val Amber = Color(0xFFE6B85C)
private val Red = Color(0xFFE56C63)

data class World(val name: String, val address: String, val galaxy: String, val note: String)

private val worlds = listOf(
    World("Abydos", "⟡ △ ◇ ○ ⌂ ☆", "MILKY WAY", "Desert world // First contact"),
    World("Chulak", "⟡ ◇ ☆ △ ○ ⌂", "MILKY WAY", "Former Jaffa stronghold"),
    World("Cimmeria", "⟡ ○ △ ☆ ◇ ⌂", "MILKY WAY", "Protected planet"),
    World("P3X-888", "⟡ ☆ ⌂ ◇ △ ○", "MILKY WAY", "Unas homeworld"),
    World("Dakara", "⟡ ⌂ ○ △ ☆ ◇", "MILKY WAY", "Ancient device"),
    World("Atlantis", "◇ ⌂ ☆ ○ △ ⟡", "PEGASUS", "Ancient city"),
    World("Lantea", "◇ △ ⌂ ☆ ○ ⟡", "PEGASUS", "Ocean world"),
    World("M35-117", "◇ ○ ☆ ⌂ △ ⟡", "PEGASUS", "Expedition region"),
    World("Icarus Base", "☆ ⌂ △ ◇ ○ ⟡", "UNIVERSE", "Nine-chevron destination"),
    World("Destiny", "☆ ○ ⌂ △ ◇ ⟡", "UNIVERSE", "Ancient ship")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContent { StargateApp() }
    }
}

@Composable
private fun StargateApp() {
    var galaxy by remember { mutableStateOf("MILKY WAY") }
    var page by remember { mutableStateOf("GATE CONTROL") }
    var address by remember { mutableStateOf("") }
    var gateState by remember { mutableStateOf("STANDBY") }
    var dialing by remember { mutableStateOf(false) }
    var chevrons by remember { mutableIntStateOf(0) }
    var irisClosed by remember { mutableStateOf(true) }
    var inbound by remember { mutableStateOf(false) }
    var gdo by remember { mutableStateOf("") }
    var malpDeployed by remember { mutableStateOf(false) }
    var malpReading by remember { mutableStateOf("NO TELEMETRY") }
    var selectedWorld by remember { mutableStateOf(worlds.first()) }
    val log = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    val tone = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }

    fun record(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.UK).format(Date())
        log.add(0, "[$time] $message")
        if (log.size > 80) log.removeAt(log.lastIndex)
    }

    fun chirp() { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 110) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Screen, surface = Panel, primary = Green,
        onBackground = Green, onSurface = Green
    )) {
        Column(Modifier.fillMaxSize().background(Screen).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("STARGATE COMMAND", color = Green, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("S.G.C. // OFFWORLD OPERATIONS NETWORK", color = Muted, fontSize = 9.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("●  SYSTEMS ONLINE", color = Green, fontSize = 10.sp)
                    Text("EARTH // CHEYENNE MOUNTAIN", color = Muted, fontSize = 9.sp)
                }
            }
            HorizontalDivider(color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("GATE CONTROL", "PLANET DATABASE", "M.A.L.P.", "EVENT LOG").forEach { item ->
                    val active = page == item
                    OutlinedButton(onClick = { page = item }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) Green else Muted),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) Green else Muted)) {
                        Text(item, fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("CLASSIFIED // LEVEL 5", color = Amber, fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }

            when (page) {
                "PLANET DATABASE" -> PlanetDatabase(galaxy, { galaxy = it }, { selectedWorld = it; address = it.address; page = "GATE CONTROL" })
                "M.A.L.P." -> MalpPanel(malpDeployed, malpReading, onDeploy = {
                    malpDeployed = !malpDeployed
                    malpReading = if (malpDeployed) "LINK ESTABLISHED // P3X SURFACE" else "MALP RETURNED // BAY 3"
                    record(malpReading)
                })
                "EVENT LOG" -> EventLog(log)
                else -> {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1.15f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            PanelCard(Modifier.weight(1f)) {
                                Text("DESTINATION NETWORK", color = Muted, fontSize = 10.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf("MILKY WAY", "PEGASUS", "UNIVERSE").forEach { item ->
                                        OutlinedButton(onClick = { galaxy = item; address = ""; selectedWorld = worlds.first { it.galaxy == item } },
                                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                                            Text(item, fontSize = 8.sp, color = if (galaxy == item) Green else Muted)
                                        }
                                    }
                                }
                                Text("ACTIVE ADDRESS // $galaxy", color = Muted, fontSize = 9.sp)
                                Text(if (address.isBlank()) "NO DESTINATION SELECTED" else address, color = Green, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("MANUAL GLYPH INPUT", color = Muted, fontSize = 9.sp)
                                val glyphs = listOf("⌖","△","◇","○","⌂","☆","⬡","✦","▽","⊙","⌘","✧")
                                glyphs.chunked(6).forEach { line ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        line.forEach { glyph ->
                                            OutlinedButton(onClick = { address = if (address.isBlank()) glyph else "$address $glyph" },
                                                modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(0.dp)) {
                                                Text(glyph, fontSize = 17.sp)
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = { address = ""; gateState = "ADDRESS CLEARED" }, modifier = Modifier.weight(1f)) { Text("CLEAR") }
                                    Button(onClick = {
                                        if (!dialing && address.isNotBlank()) {
                                            dialing = true
                                            val target = address
                                            val count = if (galaxy == "UNIVERSE") 9 else 7
                                            scope.launch {
                                                gateState = "ESTABLISHING CONNECTION"
                                                record("Dial sequence started // $target")
                                                for (i in 1..count) {
                                                    chevrons = i; chirp()
                                                    gateState = "CHEVRON $i LOCKED"
                                                    delay(650)
                                                }
                                                gateState = "WORMHOLE ESTABLISHED"
                                                inbound = false
                                                record("Wormhole established // $target")
                                                dialing = false
                                            }
                                        } else if (address.isBlank()) {
                                            gateState = "ERROR // SELECT DESTINATION"
                                        }
                                    }, modifier = Modifier.weight(1f), enabled = !dialing) { Text(if (dialing) "DIALING..." else "INITIATE DIAL") }
                                }
                            }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            PanelCard(Modifier.weight(1f)) {
                                Text("GATE STATUS", color = Muted, fontSize = 10.sp)
                                Box(Modifier.fillMaxWidth().weight(1f).border(1.dp, Muted, RoundedCornerShape(8.dp))
                                    .background(Color(0xFF06110C), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(if (gateState == "WORMHOLE ESTABLISHED") "◉" else "◎", color = if (gateState == "WORMHOLE ESTABLISHED") Green else Muted, fontSize = 58.sp)
                                        Text(gateState, color = if (gateState.startsWith("ERROR")) Red else Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("CHEVRONS LOCKED: $chevrons", color = Muted, fontSize = 9.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    (1..9).forEach { n ->
                                        Box(Modifier.weight(1f).height(8.dp).background(if (n <= chevrons) Green else Color(0xFF20352A), RoundedCornerShape(2.dp)))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = {
                                        if (gateState == "WORMHOLE ESTABLISHED") {
                                            gateState = "WORMHOLE CLOSED"; chevrons = 0; record("Wormhole shut down")
                                        } else { gateState = "STANDBY"; chevrons = 0 }
                                    }, modifier = Modifier.weight(1f)) { Text("CLOSE GATE", fontSize = 9.sp) }
                                    OutlinedButton(onClick = {
                                        inbound = true; gateState = "INCOMING WORMHOLE"
                                        record("WARNING // Incoming offworld activation")
                                        chirp()
                                    }, modifier = Modifier.weight(1f)) { Text("SIMULATE INBOUND", fontSize = 9.sp) }
                                }
                            }
                            PanelCard(Modifier.height(142.dp)) {
                                Text("IRIS SECURITY", color = Muted, fontSize = 10.sp)
                                Text(if (irisClosed) "TITANIUM IRIS // CLOSED" else "WARNING // IRIS OPEN", color = if (irisClosed) Green else Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = {
                                    irisClosed = !irisClosed
                                    record(if (irisClosed) "Iris closed manually" else "SECURITY ALERT // Iris opened manually")
                                }, modifier = Modifier.fillMaxWidth()) { Text(if (irisClosed) "OPEN IRIS" else "CLOSE IRIS") }
                                if (inbound) {
                                    Text("INBOUND // GDO AUTHENTICATION", color = Amber, fontSize = 9.sp)
                                    OutlinedTextField(value = gdo, onValueChange = { gdo = it },
                                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                                        placeholder = { Text("Enter SG team code") },
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
                                    Button(onClick = {
                                        if (gdo.trim().equals("SGC-ALPHA-1", true)) {
                                            irisClosed = false; gateState = "GDO ACCEPTED // IRIS OPEN"
                                            record("Valid GDO received // iris opened")
                                        } else {
                                            irisClosed = true; gateState = "INVALID GDO // IRIS SEALED"
                                            record("SECURITY // Invalid GDO // iris remains closed")
                                        }
                                        inbound = false; gdo = ""
                                    }, modifier = Modifier.fillMaxWidth()) { Text("AUTHENTICATE GDO") }
                                }
                            }
                        }
                    }
                }
            }
            Text("SGC INTERNAL SYSTEM // SIMULATION BUILD 0.2.0", color = Muted, fontSize = 8.sp)
        }
    }
}

@Composable
private fun PanelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().border(1.dp, Muted, RoundedCornerShape(7.dp))
        .background(Panel, RoundedCornerShape(7.dp)).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

@Composable
private fun PlanetDatabase(galaxy: String, onGalaxy: (String) -> Unit, onSelect: (World) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("KNOWN STARGATE DESTINATIONS", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("MILKY WAY", "PEGASUS", "UNIVERSE").forEach {
                FilterChip(selected = galaxy == it, onClick = { onGalaxy(it) }, label = { Text(it, fontSize = 10.sp) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(worlds.filter { it.galaxy == galaxy }) { world ->
                PanelCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(world.name, color = Green, fontWeight = FontWeight.Bold)
                            Text(world.note, color = Muted, fontSize = 9.sp)
                            Text(world.address, color = Amber, fontSize = 11.sp)
                        }
                        Button(onClick = { onSelect(world) }) { Text("SELECT") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MalpPanel(deployed: Boolean, reading: String, onDeploy: () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PanelCard(Modifier.weight(1f).fillMaxHeight()) {
            Text("M.A.L.P. REMOTE EXPLORATION", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().weight(1f).border(1.dp, Muted, RoundedCornerShape(6.dp))
                .background(Color(0xFF020503), RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("▰", color = if (deployed) Green else Muted, fontSize = 64.sp)
                    Text(if (deployed) "CAMERA FEED // LIVE SIMULATION" else "CAMERA FEED OFFLINE", color = Green, fontSize = 11.sp)
                    Text(if (deployed) "TERRAIN: ROCKY // VISIBILITY: 82%" else "AWAITING DEPLOYMENT", color = Muted, fontSize = 9.sp)
                }
            }
            Button(onClick = onDeploy, modifier = Modifier.fillMaxWidth()) { Text(if (deployed) "RECALL MALP" else "SEND MALP THROUGH GATE") }
        }
        PanelCard(Modifier.weight(1f).fillMaxHeight()) {
            Text("TELEMETRY", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            listOf("ATMOSPHERE" to if (deployed) "BREATHABLE" else "---",
                "TEMPERATURE" to if (deployed) "18.4 °C" else "---",
                "PRESSURE" to if (deployed) "101.2 kPa" else "---",
                "RADIATION" to if (deployed) "LOW" else "---",
                "LIFE SIGNS" to if (deployed) "2 WEAK RETURNS" else "---",
                "SIGNAL" to if (deployed) "96% // STABLE" else "---").forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = Muted, fontSize = 10.sp); Text(value, color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = Color(0xFF20352A))
            }
            Text(reading, color = Amber, fontSize = 9.sp)
        }
    }
}

@Composable
private fun EventLog(entries: List<String>) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("TACTICAL EVENT LOG", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (entries.isEmpty()) Text("NO EVENTS RECORDED", color = Muted, fontSize = 11.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(entries) { entry -> Text(entry, color = if (entry.contains("SECURITY") || entry.contains("WARNING")) Amber else Green, fontSize = 10.sp) }
        }
    }
}
