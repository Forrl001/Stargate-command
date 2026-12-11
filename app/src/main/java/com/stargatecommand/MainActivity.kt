package com.stargatecommand

import android.graphics.Typeface
import android.util.Base64
import java.io.File
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.nativeCanvas
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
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

// Original synthesized SGC sound effects. Generated locally at runtime; no external audio files required.
private object SgcAudio {
    private const val RATE = 22050
    private fun play(durationMs: Int, sample: (Double, Double) -> Double) {
        Thread {
            try {
                val count = RATE * durationMs / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / RATE
                    val value = sample(t, i.toDouble() / count).coerceIn(-1.0, 1.0)
                    pcm[i] = (value * 26000.0).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_GAME)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 80L)
                track.stop()
                track.release()
            } catch (_: Exception) { }
        }.start()
    }
    fun dialStart() = play(1250) { t, p ->
        val sweep = 95.0 - 62.0 * p
        val rumble = sin(2.0 * PI * sweep * t) * 0.48 +
            sin(2.0 * PI * (sweep * 1.51) * t) * 0.20
        val pulse = (0.55 + 0.45 * sin(2.0 * PI * 7.0 * t))
        rumble * pulse * (1.0 - p) * 1.5
    }
    fun chevronLock() = play(560) { t, p ->
        val body = sin(2.0 * PI * (82.0 + 24.0 * kotlin.math.exp(-t * 8.0)) * t) *
            kotlin.math.exp(-t * 5.8) * 0.72
        val metalSnap = sin(2.0 * PI * 510.0 * t) * kotlin.math.exp(-t * 22.0) * 0.34
        val actuator = sin(2.0 * PI * (170.0 - 65.0 * p) * t) *
            (if (p in 0.12..0.72) 0.22 else 0.0)
        val clunk = if (p > 0.78) sin(2.0 * PI * 960.0 * t) * kotlin.math.exp(-(t - 0.44).coerceAtLeast(0.0) * 35.0) * 0.16 else 0.0
        body + metalSnap + actuator + clunk
    }
    fun horizon() = play(1900) { t, p ->
        val swell = kotlin.math.sin(PI * p).coerceAtLeast(0.0)
        val wash = sin(2.0 * PI * (48.0 + 24.0 * p) * t) * 0.35 +
            sin(2.0 * PI * (91.0 + 40.0 * p) * t) * 0.16
        val shimmer = sin(2.0 * PI * 430.0 * t) * (0.12 * kotlin.math.exp(-t * 1.7))
        (wash + shimmer) * swell
    }
    fun iris(opening: Boolean) = play(1050) { t, p ->
        val sweep = if (opening) 1.0 - p else p
        val motor = sin(2.0 * PI * (74.0 + 42.0 * sweep) * t) * 0.32
        val gear = sin(2.0 * PI * (24.0 + 13.0 * sweep) * t) * 0.42
        val ratchetPulse = if ((t * 13.0) % 1.0 < 0.34) 0.22 else -0.08
        val ratchet = sin(2.0 * PI * (185.0 + 40.0 * sweep) * t) *
            ratchetPulse * (1.0 - p * 0.55)
        val clack = if (p > 0.91) sin(2.0 * PI * 690.0 * t) * kotlin.math.exp(-(p - 0.91) * 45.0) * 0.38 else 0.0
        (motor + gear + ratchet + clack) * (0.82 + 0.18 * sin(PI * p))
    }
}

data class World(val name: String, val address: String, val galaxy: String, val note: String)

private val worlds = listOf(
    World("Abydos", "A a L F S e", "MILKY WAY", "Desert world // First contact"),
    World("Chulak", "A L S F e a", "MILKY WAY", "Former Jaffa stronghold"),
    World("Cimmeria", "A e F S L a", "MILKY WAY", "Protected planet"),
    World("P3X-888", "A S a L F e", "MILKY WAY", "Unas homeworld"),
    World("Dakara", "A a e F S L", "MILKY WAY", "Ancient device"),
    World("Atlantis", "B b M G T f", "PEGASUS", "Ancient city"),
    World("Lantea", "B G b T M f", "PEGASUS", "Ocean world"),
    World("M35-117", "B T M b G f", "PEGASUS", "Expedition region"),
    World("Icarus Base", "C c N H U g", "UNIVERSE", "Nine-chevron destination"),
    World("Destiny", "C U H c N g", "UNIVERSE", "Ancient ship")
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
    var lockedGlyphs by remember { mutableStateOf(emptyList<String>()) }
    var irisClosed by remember { mutableStateOf(true) }
    var inbound by remember { mutableStateOf(false) }
    var gdo by remember { mutableStateOf("") }
    var malpDeployed by remember { mutableStateOf(false) }
    var malpReading by remember { mutableStateOf("NO TELEMETRY") }
    var selectedWorld by remember { mutableStateOf(worlds.first()) }
    val log = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    val tone = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }
    val context = LocalContext.current
    val glyphTypeface = remember {
        val encoded = context.assets.open("milkyway_font.b64").bufferedReader().use { it.readText() }
        val fontBytes = Base64.decode(encoded, Base64.DEFAULT)
        val fontFile = File(context.cacheDir, "stargate-milkyway.ttf")
        fontFile.writeBytes(fontBytes)
        Typeface.createFromFile(fontFile)
    }
    val glyphFamily = remember(glyphTypeface) { FontFamily(glyphTypeface) }

    fun record(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.UK).format(Date())
        log.add(0, "[$time] $message")
        if (log.size > 80) log.removeAt(log.lastIndex)
    }

    fun chirp() { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 110) }

    fun startDialing(target: String, network: String) {
        if (dialing || target.isBlank()) return
        dialing = true
        chevrons = 0
        lockedGlyphs = emptyList()
        inbound = false
        irisClosed = true
        val symbols = target.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val count = if (network == "UNIVERSE") 9 else 7
        val dialOrder = if (network == "UNIVERSE") listOf(2, 3, 4, 7, 8, 9, 1, 5, 6) else listOf(2, 3, 4, 7, 8, 9, 1)
        scope.launch {
            gateState = "DIALING // $network"
            SgcAudio.dialStart()
            record("Automatic dial sequence started // $target // lock order ${dialOrder.joinToString("-")}")
            for (i in 0 until count) {
                delay(720)
                val symbol = symbols.getOrNull(i) ?: if (i == count - 1) "⌖" else "•"
                lockedGlyphs = lockedGlyphs + symbol
                chevrons = i + 1
                gateState = "CHEVRON ${dialOrder[i]} LOCKED"
                SgcAudio.chevronLock()
                chirp()
            }
            delay(350)
            SgcAudio.horizon()
            gateState = "WORMHOLE ESTABLISHED"
            record("Wormhole established // $target")
            dialing = false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Screen, surface = Panel, primary = Green,
        onBackground = Green, onSurface = Green
    )) {
        Column(Modifier.fillMaxSize().background(Screen).padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text("STARGATE COMMAND", color = Green, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("S.G.C. // OFFWORLD OPERATIONS NETWORK", color = Muted, fontSize = 8.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("●  SYSTEMS ONLINE", color = Green, fontSize = 9.sp)
                    Text("EARTH // CHEYENNE MOUNTAIN", color = Muted, fontSize = 8.sp)
                }
            }
            HorizontalDivider(color = Muted, thickness = 1.dp)
            Row(Modifier.fillMaxWidth().height(29.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                listOf("GATE CONTROL", "PLANET DATABASE", "M.A.L.P.", "EVENT LOG").forEach { item ->
                    val active = page == item
                    OutlinedButton(onClick = { page = item },
                        modifier = Modifier.height(27.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) Green else Muted),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) Green else Muted)) {
                        Text(item, fontSize = 8.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("CLASSIFIED // LEVEL 5", color = Amber, fontSize = 8.sp)
            }
            when (page) {
                "PLANET DATABASE" -> PlanetDatabase(galaxy, glyphFamily, { galaxy = it }, {
                    selectedWorld = it
                    address = it.address
                    page = "GATE CONTROL"
                    startDialing(it.address, it.galaxy)
                })
                "M.A.L.P." -> MalpPanel(malpDeployed, malpReading, onDeploy = {
                    malpDeployed = !malpDeployed
                    malpReading = if (malpDeployed) "LINK ESTABLISHED // P3X SURFACE" else "MALP RETURNED // BAY 3"
                    record(malpReading)
                })
                "EVENT LOG" -> EventLog(log)
                else -> {
                    val dialOrder = if (galaxy == "UNIVERSE") listOf(2, 3, 4, 7, 8, 9, 1, 5, 6) else listOf(2, 3, 4, 7, 8, 9, 1)
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        PanelCard(Modifier.weight(0.72f).fillMaxHeight()) {
                            Text("SGC // SYSTEMS", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("INCOMING DATA", color = Muted, fontSize = 7.sp)
                            repeat(10) { i ->
                                Text(if (i < chevrons) "101 110  OK" else "010 001  --",
                                    color = if (i < chevrons) Green else Muted, fontSize = 7.sp,
                                    maxLines = 1)
                            }
                            Spacer(Modifier.weight(1f))
                            Text("GATE STATUS", color = Muted, fontSize = 7.sp)
                            repeat(7) { i ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(width = 17.dp, height = 5.dp).background(if (i < chevrons) Green else Color(0xFF1B3328)))
                                    Text("${i + 1}", color = Green, fontSize = 8.sp)
                                    Text(if (i < chevrons) "OK" else "--", color = if (i < chevrons) Green else Muted, fontSize = 7.sp)
                                }
                            }
                        }
                        Column(Modifier.weight(3.65f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${galaxy} STARGATE // 01", color = Muted, fontSize = 8.sp)
                                Text(if (dialing) "DIALING" else if (gateState.contains("WORMHOLE")) "ACTIVE" else "IDLE",
                                    color = if (dialing || gateState.contains("WORMHOLE")) Green else Muted, fontSize = 8.sp)
                            }
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                StargateVisual(
                                    active = gateState == "WORMHOLE ESTABLISHED" || gateState == "GDO ACCEPTED // IRIS OPEN" || inbound,
                                    irisClosed = irisClosed,
                                    lockedPositions = dialOrder.take(chevrons),
                                    centerGlyph = if (dialing) lockedGlyphs.lastOrNull() ?: address.trim().split(Regex("\\s+")).firstOrNull() else null,
                                    glyphTypeface = glyphTypeface,
                                    dialing = dialing,
                                    modifier = Modifier.fillMaxHeight().fillMaxWidth()
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("LST CODE #1", color = Muted, fontSize = 7.sp)
                                Text(gateState, color = if (gateState.startsWith("ERROR")) Red else Green,
                                    fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("LST CODE #2", color = Muted, fontSize = 7.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("MILKY WAY", "PEGASUS", "UNIVERSE").forEach { item ->
                                    OutlinedButton(onClick = {
                                        galaxy = item; address = ""; selectedWorld = worlds.first { it.galaxy == item }
                                        chevrons = 0; lockedGlyphs = emptyList()
                                    }, modifier = Modifier.weight(1f).height(27.dp), contentPadding = PaddingValues(0.dp)) {
                                        Text(item, fontSize = 7.sp, color = if (galaxy == item) Green else Muted)
                                    }
                                }
                                OutlinedButton(onClick = { page = "PLANET DATABASE" },
                                    modifier = Modifier.weight(1f).height(27.dp), contentPadding = PaddingValues(0.dp)) {
                                    Text("DESTINATIONS", fontSize = 7.sp)
                                }
                            }
                        }
                        PanelCard(Modifier.weight(0.90f).fillMaxHeight()) {
                            Text("CHEVRON LOCKS", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            (0 until if (galaxy == "UNIVERSE") 9 else 7).forEach { index ->
                                val lit = index < chevrons
                                Column(Modifier.weight(1f).fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .border(1.dp, if (lit) Red else Muted, RoundedCornerShape(2.dp))
                                    .background(if (lit) Color(0xFF35100D) else Color(0xFF030907), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text(lockedGlyphs.getOrNull(index) ?: "＋",
                                            color = if (lit) Green else Muted, fontSize = 19.sp,
                                            lineHeight = 21.sp, maxLines = 1, softWrap = false,
                                            fontWeight = FontWeight.Bold, fontFamily = glyphFamily)
                                    }
                                    Text("CHEVRON ${dialOrder[index]}",
                                        color = if (lit) Green else Muted, fontSize = 6.sp,
                                        maxLines = 1, softWrap = false)
                                    Text(if (lit) "LOCKED" else "WAITING",
                                        color = if (lit) Green else Muted, fontSize = 6.sp,
                                        maxLines = 1, softWrap = false)
                                }
                            }
                            Text(if (irisClosed) "IRIS SEALED" else "IRIS OPEN", color = if (irisClosed) Green else Amber,
                                fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = {
                                SgcAudio.iris(irisClosed); irisClosed = !irisClosed
                                record(if (irisClosed) "Iris closed manually" else "SECURITY ALERT // Iris opened manually")
                            }, modifier = Modifier.fillMaxWidth().height(26.dp), contentPadding = PaddingValues(0.dp)) {
                                Text(if (irisClosed) "OPEN IRIS" else "CLOSE IRIS", fontSize = 7.sp)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(27.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("AUTH CODE", color = Muted, fontSize = 7.sp)
                        Text("10183523652-4354393", color = Green, fontSize = 9.sp)
                        Spacer(Modifier.weight(1f))
                        Text("DESTINATION //", color = Muted, fontSize = 7.sp)
                        Text(address.ifBlank { "NO ADDRESS SELECTED" }, color = Green, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, fontFamily = glyphFamily, maxLines = 1)
                        Button(onClick = { address = ""; gateState = "STANDBY"; chevrons = 0; lockedGlyphs = emptyList() },
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) { Text("RESET", fontSize = 7.sp) }
                        Button(onClick = {
                            if (!dialing && address.isNotBlank()) startDialing(address, galaxy)
                            else if (address.isBlank()) page = "PLANET DATABASE"
                        }, enabled = !dialing, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                            Text(if (dialing) "DIALING" else "INITIATE", fontSize = 7.sp)
                        }
                        OutlinedButton(onClick = {
                            if (gateState == "WORMHOLE ESTABLISHED") {
                                gateState = "WORMHOLE CLOSED"; chevrons = 0; lockedGlyphs = emptyList(); record("Wormhole shut down")
                            } else { gateState = "STANDBY"; chevrons = 0; lockedGlyphs = emptyList() }
                        }, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) { Text("CLOSE GATE", fontSize = 7.sp) }
                    }
                }
            }
            Text("SGC INTERNAL SYSTEM // SIMULATION BUILD 0.6.0", color = Muted, fontSize = 7.sp)
        }
    }
}


@Composable
private fun StargateVisual(active: Boolean, irisClosed: Boolean, lockedPositions: List<Int>,
    centerGlyph: String?, glyphTypeface: Typeface, dialing: Boolean, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "gateMotion")
    val shimmer by infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "horizon")
    val irisProgress by animateFloatAsState(if (irisClosed) 1f else 0f,
        animationSpec = tween(850, easing = FastOutSlowInEasing), label = "iris")
    val pulse by infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse")
    val rotation by animateFloatAsState(if (dialing) 360f else 0f,
        animationSpec = if (dialing) infiniteRepeatable(tween(1800, easing = LinearEasing)) else tween(500),
        label = "gateRotation")
    val chevronTravel = (0 until 9).map { index ->
        val physicalPosition = index + 1
        val engaged = physicalPosition in lockedPositions
        animateFloatAsState(if (engaged) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f),
            label = "chevronTravel$index").value
    }
    Canvas(modifier) {
        val s = minOf(size.width, size.height) / 540f
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun pt(r: Float, deg: Float): Offset {
            val a = (deg - 90f) * PI.toFloat() / 180f
            return Offset(cx + cos(a) * r * s, cy + sin(a) * r * s)
        }
        fun ring(r: Float, color: Color, stroke: Float) {
            drawCircle(color, r * s, Offset(cx, cy), style = Stroke(stroke * s))
        }
        // Deep shadow and the segmented metal body.
        drawCircle(Color(0xFF010302), 252f * s, Offset(cx, cy))
        ring(246f, Color(0xFF26342F), 31f)
        ring(231f, Color(0xFF718078), 5f)
        ring(219f, Color(0xFF101B17), 9f)
        ring(207f, Color(0xFF9AA69F), 2.5f)
        ring(194f, Color(0xFF293B34), 13f)
        ring(181f, Color(0xFF9AA69F), 2f)
        ring(170f, Color(0xFF07110D), 3f)
        // Inner glyph track rotates during the dial sequence.
        rotate(rotation, Offset(cx, cy)) {
        // Thirty-nine engraved constellation glyphs on the inner track.
        for (i in 0 until 39) {
            val angle = i * 360f / 39f
            val p = pt(194f, angle)
            val glyphChar = if (i == 0) 'A' else if (i < 26) ('A'.code + i).toChar()
                else ('a'.code + i - 26).toChar()
            val glyphPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i < lockedPositions.size) android.graphics.Color.rgb(255, 190, 92)
                    else android.graphics.Color.rgb(190, 205, 197)
                textSize = 16f * s
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = glyphTypeface
            }
            drawContext.canvas.nativeCanvas.drawText(glyphChar.toString(), p.x, p.y + 5f*s, glyphPaint)
        }
        }
        // Nine mechanical chevron housings. Each arm drives inward and the red lock lamp
        // flashes as the selected physical chevron engages.
        for (i in 0 until 9) {
            val angle = i * 40f
            val travel = chevronTravel[i]
            val p = pt(244f - 15f * travel, angle)
            val a = (angle - 90f) * PI.toFloat() / 180f
            val ux = cos(a); val uy = sin(a); val vx = -uy; val vy = ux
            fun local(radial: Float, tangent: Float) =
                Offset(p.x + (radial * ux + tangent * vx) * s,
                    p.y + (radial * uy + tangent * vy) * s)
            val housing = Path().apply {
                moveTo(local(-15f, -19f).x, local(-15f, -19f).y)
                lineTo(local(7f, -19f).x, local(7f, -19f).y)
                lineTo(local(22f, 0f).x, local(22f, 0f).y)
                lineTo(local(7f, 19f).x, local(7f, 19f).y)
                lineTo(local(-15f, 19f).x, local(-15f, 19f).y)
                lineTo(local(0f, 0f).x, local(0f, 0f).y)
                close()
            }
            drawPath(housing, if (travel > 0.85f) Color(0xFF8B2A25) else Color(0xFF26342E))
            drawPath(housing, if (travel > 0.85f) Color(0xFFFF4A3E) else Color(0xFF718078),
                style = Stroke(2.2f * s))
            val lamp = local(4f, 0f)
            drawCircle(if (travel > 0.85f) Color(0xFFFF3028) else Color(0xFF26342E),
                (3.5f + travel * 1.4f) * s, lamp)
            if (travel > 0.05f) {
                drawCircle(Color(0xFFFF5548).copy(alpha = pulse * travel),
                    (7f + pulse * 3f) * s, lamp, style = Stroke(2f * s))
            }
        }
        // During dialing, display the currently engaged destination glyph in the gate aperture.
        if (!active && dialing && centerGlyph != null) {
            val centerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(190, 255, 225)
                textSize = 150f * s
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = glyphTypeface
                setShadowLayer(16f * s, 0f, 0f, android.graphics.Color.rgb(45, 255, 155))
            }
            drawContext.canvas.nativeCanvas.drawText(centerGlyph, cx, cy + 52f * s, centerPaint)
        }
        // Open event horizon: liquid blue surface with moving ripples.
        if (active) {
            drawCircle(Brush.radialGradient(
                listOf(Color(0xFFB8F5FF), Color(0xFF268CC4), Color(0xFF07385F), Color(0xFF06131F)),
                center = Offset(cx, cy), radius = 174f*s), 166f*s, Offset(cx, cy))
            for (i in 0..3) {
                rotate(shimmer + i*90f, Offset(cx,cy)) {
                    drawArc(Color(0xFFB6F5FF).copy(alpha = 0.18f), 12f + i*70f, 105f,
                        false, Offset(cx-145f*s,cy-145f*s), Size(290f*s,290f*s), style=Stroke(3f*s))
                }
            }
            drawCircle(Color(0xFFB9F4FF).copy(alpha=0.45f*pulse), 145f*s, Offset(cx,cy), style=Stroke(2f*s))
        } else {
            drawCircle(Color(0xFF020806), 166f*s, Offset(cx,cy))
            ring(166f, Color(0xFF40564C), 2f)
        }
        // Twelve overlapping iris leaves slide inward to seal the event horizon.
        if (active && (irisClosed || irisProgress < 0.99f)) {
            for (i in 0 until 12) {
                val a = i * 30f
                rotate(a, Offset(cx,cy)) {
                    val outer = 163f*s
                    val inner = (163f - 158f*irisProgress)*s
                    val blade = Path().apply {
                        moveTo(cx, cy - inner)
                        lineTo(cx - 40f*s, cy - outer)
                        quadraticTo(cx, cy - 178f*s, cx + 40f*s, cy - outer)
                        close()
                    }
                    drawPath(blade, Brush.linearGradient(
                        listOf(Color(0xFF9BA9A1), Color(0xFF36433D), Color(0xFF111A16)),
                        Offset(cx-20f*s,cy-outer), Offset(cx+20f*s,cy-inner)))
                    drawPath(blade, Color(0xFFBAC5BE).copy(alpha=0.65f), style=Stroke(1f*s))
                }
            }
            if (irisProgress > 0.92f) drawCircle(Color(0xFF070D0A), 12f*s, Offset(cx,cy))
        }
        // Fine inner rim highlights.
        ring(169f, Color(0xFF8C9A92), 2f)
    }
}

@Composable
private fun PanelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().border(1.dp, Muted, RoundedCornerShape(7.dp))
        .background(Panel, RoundedCornerShape(7.dp)).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

@Composable
private fun PlanetDatabase(galaxy: String, glyphFamily: FontFamily, onGalaxy: (String) -> Unit, onSelect: (World) -> Unit) {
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
                            Text(world.address, color = Amber, fontSize = 18.sp, fontFamily = glyphFamily)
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
