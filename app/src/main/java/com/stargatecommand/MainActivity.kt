package com.stargatecommand

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF050B0A)
private val Panel = Color(0xFF0B1714)
private val Green = Color(0xFF75E6A3)
private val Dim = Color(0xFF4B9B70)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContent { StargateApp() }
    }
}

@Composable
fun StargateApp() {
    var status by remember { mutableStateOf("STARGATE NETWORK ONLINE") }
    var address by remember { mutableStateOf("⟡  ⟡  ⟡  ⟡  ⟡  ⟡  ⟡") }
    var iris by remember { mutableStateOf(true) }
    var malp by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("MILKY WAY") }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Green,
        onBackground = Green, onSurface = Green
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("STARGATE COMMAND", color = Green, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("S.G.C. // OFFWORLD OPERATIONS TERMINAL", color = Dim, fontSize = 10.sp)
                }
                Text("●  SYSTEMS NOMINAL", color = Green, fontSize = 11.sp)
            }
            HorizontalDivider(color = Dim)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1.35f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelBox(Modifier.weight(1f)) {
                        Text("GATE CONTROL", color = Dim, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("DESTINATION NETWORK", color = Green, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("MILKY WAY", "PEGASUS", "UNIVERSE").forEach { network ->
                                OutlinedButton(onClick = { selected = network },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (selected == network) Green else Dim)
                                ) { Text(network, fontSize = 9.sp) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("ACTIVE ADDRESS", color = Dim, fontSize = 10.sp)
                        Text(address, color = Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text("MANUAL GLYPH INPUT", color = Dim, fontSize = 10.sp)
                        val glyphs = listOf("⌖","△","◇","○","⌂","☆","⬡","✦","▽","⊙","⌘","✧")
                        glyphs.chunked(6).forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                line.forEach { glyph ->
                                    OutlinedButton(onClick = { address = if (address.contains("⟡")) glyph else "$address  $glyph" },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) { Text(glyph, fontSize = 17.sp) }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { status = "DIAL SEQUENCE INITIATED // $selected" }, modifier = Modifier.weight(1f)) { Text("INITIATE DIAL") }
                            OutlinedButton(onClick = { address = "⟡  ⟡  ⟡  ⟡  ⟡  ⟡  ⟡"; status = "DIALING CLEARED" }) { Text("CLEAR") }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelBox(Modifier.weight(1f)) {
                        Text("GATE STATUS", color = Dim, fontSize = 11.sp)
                        Box(Modifier.fillMaxWidth().weight(1f).border(1.dp, Dim, RoundedCornerShape(8.dp))
                            .background(Color(0xFF07110E), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("◉", color = if (status.contains("WORMHOLE")) Green else Dim, fontSize = 64.sp)
                                Text("STARGATE // STANDBY", color = Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("EVENT HORIZON INACTIVE", color = Dim, fontSize = 9.sp)
                            }
                        }
                        Text(status, color = Green, fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("IRIS", if (iris) "CLOSED" else "OPEN", Modifier.weight(1f)) {
                            iris = !iris; status = if (iris) "IRIS CLOSED" else "WARNING // IRIS OPEN"
                        }
                        ControlTile("MALP", if (malp) "DEPLOYED" else "READY", Modifier.weight(1f)) {
                            malp = !malp; status = if (malp) "MALP TELEMETRY LINK ESTABLISHED" else "MALP RETURNED TO BAY"
                        }
                    }
                    PanelBox(Modifier.height(78.dp)) {
                        Text("INCOMING TRANSMISSIONS", color = Dim, fontSize = 10.sp)
                        Text("NO ACTIVE SIGNALS", color = Green, fontSize = 12.sp)
                    }
                }
            }
            Text("CLASSIFIED // SGC INTERNAL NETWORK                                      BUILD 0.1.0", color = Dim, fontSize = 9.sp)
        }
    }
}

@Composable
private fun PanelBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().border(1.dp, Dim, RoundedCornerShape(8.dp))
        .background(Panel, RoundedCornerShape(8.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

@Composable
private fun ControlTile(title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(66.dp),
        contentPadding = PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 10.sp)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
