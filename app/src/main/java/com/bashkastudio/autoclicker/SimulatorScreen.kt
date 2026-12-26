package com.bashkastudio.autoclicker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class SimulatorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0D12)) {
                    SimulatorScreen(onBack = { finish() })
                }
            }
        }
    }
}

private data class MockGift(val name: String, val demoPoints: Int, val accent: Color)

@Composable
fun SimulatorScreen(onBack: () -> Unit = {}) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var isLiveMock by remember { mutableStateOf(true) }
    var pkEnabled by remember { mutableStateOf(true) }
    var fanClubJoined by remember { mutableStateOf(false) }

    var username by remember { mutableStateOf("bashka_demo") }
    var gifterLevel by remember { mutableIntStateOf(18) }
    var demoBalance by remember { mutableIntStateOf(1250) }
    var leftScore by remember { mutableIntStateOf(420) }
    var rightScore by remember { mutableIntStateOf(385) }

    val comments = remember {
        mutableStateListOf(
            "demo_viewer1: Nabad! Mock stream test",
            "studio_fan: Neon overlay looks clean",
            "tester_99: Local UI simulation only"
        )
    }

    val gifts = remember {
        listOf(
            MockGift("Spark", 10, Color(0xFF00F0FF)),
            MockGift("Pulse", 25, Color(0xFFFFD700)),
            MockGift("Crown", 100, Color(0xFF00FF88)),
            MockGift("Nova", 250, Color(0xFFFF5E7E))
        )
    }

    val tabs = listOf("LIVE", "Profile", "Gifts", "PK & Club")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D12))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "MOCK LIVE SIMULATOR",
                    color = Color(0xFF00F0FF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "SIMULATOR / MOCK UI — NOT AFFILIATED WITH TIKTOK",
                    color = Color(0xFFFFD700),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            OutlinedButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Back", color = Color.White, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs.size) { index ->
                val active = selectedTab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF00F0FF) else Color(0xFF161B22))
                        .clickable { selectedTab = index }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tabs[index],
                        color = if (active) Color(0xFF0A0D12) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF141C2B), Color(0xFF0D1017))
                            )
                        )
                        .border(1.dp, Color(0xFF00F0FF).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD700)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("B", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = if (isLiveMock) "MOCK LIVE • Lv.$gifterLevel" else "PAUSED",
                                        color = if (isLiveMock) Color(0xFF00FF88) else Color(0xFF8B949E),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            FilterChip(
                                selected = isLiveMock,
                                onClick = { isLiveMock = !isLiveMock },
                                label = { Text(if (isLiveMock) "LIVE" else "OFF", fontSize = 11.sp) }
                            )
                        }

                        if (pkEnabled) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("LEFT $leftScore", color = Color(0xFF00F0FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("PK DEMO", color = Color.White, fontSize = 11.sp)
                                    Text("$rightScore RIGHT", color = Color(0xFFFF5E7E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                val total = (leftScore + rightScore).coerceAtLeast(1)
                                LinearProgressIndicator(
                                    progress = { leftScore.toFloat() / total.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = Color(0xFF00F0FF),
                                    trackColor = Color(0xFFFF5E7E)
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(comments) { msg ->
                                Box(
                                    modifier = Modifier
                                        .background(Color(0x88000000), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(msg, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(gifts) { gift ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF161B22))
                                        .border(1.dp, gift.accent, RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (demoBalance >= gift.demoPoints) {
                                                demoBalance -= gift.demoPoints
                                                leftScore += gift.demoPoints
                                                if (demoBalance % 100 == 0) gifterLevel += 1
                                                comments.add(0, "$username sent local ${gift.name} (+${gift.demoPoints})")
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("${gift.name} • ${gift.demoPoints}", color = gift.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Profile (Local Demo Only)", color = Color.White, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Display Name") },
                            singleLine = true
                        )
                        Text("Demo Balance: $demoBalance pts", color = Color(0xFFFFD700))
                        Text("Demo Level: $gifterLevel", color = Color(0xFF00F0FF))
                        Button(onClick = { demoBalance += 500 }) {
                            Text("Reset / Add +500 Local Demo Pts")
                        }
                    }
                }
            }

            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    gifts.forEach { gift ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(gift.name, color = gift.accent, fontWeight = FontWeight.Bold)
                                Button(onClick = {
                                    leftScore += gift.demoPoints
                                    comments.add(0, "$username previewed ${gift.name}")
                                    selectedTab = 0
                                }) {
                                    Text("Preview (+${gift.demoPoints})")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PK Match Overlay", color = Color.White, fontWeight = FontWeight.Bold)
                            Switch(checked = pkEnabled, onCheckedChange = { pkEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (fanClubJoined) "Fan Club: Joined (Demo)" else "Fan Club: Not Joined",
                                color = Color(0xFF00FF88)
                            )
                            Button(onClick = { fanClubJoined = !fanClubJoined }) {
                                Text(if (fanClubJoined) "Leave" else "Join")
                            }
                        }
                        Button(onClick = {
                            leftScore = 420
                            rightScore = 385
                        }) {
                            Text("Reset PK Scores")
                        }
                    }
                }
            }
        }
    }
}
