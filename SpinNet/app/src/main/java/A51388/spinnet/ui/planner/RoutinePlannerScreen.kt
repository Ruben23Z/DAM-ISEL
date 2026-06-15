package A51388.spinnet.ui.planner

import A51388.spinnet.data.model.Routine
import A51388.spinnet.data.model.Shot
import A51388.spinnet.notification.NotificationScheduler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import A51388.spinnet.ui.components.GlassCard
import A51388.spinnet.ui.components.GlassTextField
import A51388.spinnet.ui.components.SpinNetBottomBar
import A51388.spinnet.ui.components.NeonButton
import A51388.spinnet.ui.navigation.SpinNetDestination
import A51388.spinnet.ui.theme.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private enum class SpinDir(
    val label: String, val spinName: String, val icon: ImageVector
) {
    NW("NW", "Left Topspin", Icons.Outlined.NorthWest), N(
        "N", "Top Spin", Icons.Outlined.North
    ),
    NE("NE", "Right Topspin", Icons.Outlined.NorthEast), W(
        "W", "Left Side-Spin", Icons.Outlined.West
    ),
    E("E", "Right Side-Spin", Icons.Outlined.East), SW(
        "SW", "Left Backspin", Icons.Outlined.SouthWest
    ),
    S("S", "Back Spin", Icons.Outlined.South), SE("SE", "Right Backspin", Icons.Outlined.SouthEast),
}

private data class SeqShot(
    val index: Int,
    val zone: Int,
    val spin: SpinDir,
    val velocity: Int,
    val freq: String,
    val racketSide: String = "Forehand"
)

@Composable
fun RoutinePlannerScreen(
    currentDestination: SpinNetDestination,
    onNavigate: (SpinNetDestination) -> Unit,
    routineViewModel: RoutineViewModel = viewModel()
) {
    val cloneMessage by routineViewModel.cloneSuccess.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(cloneMessage) {
        cloneMessage?.let {
            snackbarHostState.showSnackbar(it)
            routineViewModel.clearCloneMessage()
        }
    }

    var routineToShare by remember { mutableStateOf<Routine?>(null) }

    if (routineToShare != null) {
        ShareRoutineDialog(
            routine = routineToShare!!,
            onDismiss = { routineToShare = null },
            onConfirm = { customTitle, description ->
                routineViewModel.shareRoutine(routineToShare!!, customTitle, description)
                routineToShare = null
            })
    }

    val savedRoutines by routineViewModel.routines.collectAsStateWithLifecycle()
    var routineTitle by remember { mutableStateOf("") }
    var selectedZone by remember { mutableStateOf<Int?>(3) }
    var selectedSpin by remember { mutableStateOf(SpinDir.E) }
    var selectedRacketSide by remember { mutableStateOf("Forehand") }
    var sequence by remember { mutableStateOf(emptyList<SeqShot>()) }
    val scrollState = rememberScrollState()

    val generatedSequence by routineViewModel.generatedSequenceToLoad.collectAsStateWithLifecycle()
    LaunchedEffect(generatedSequence) {
        generatedSequence?.let { (title, shots) ->
            routineTitle = title
            sequence = shots.map { s ->
                SeqShot(
                    index = s.index,
                    zone = s.zone,
                    spin = SpinDir.entries.find { it.spinName == s.spinName } ?: SpinDir.N,
                    velocity = s.velocity,
                    freq = s.freq,
                    racketSide = s.racketSide)
            }
            routineViewModel.clearGeneratedSequence()
        }
    }

    Scaffold(
        containerColor = Surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { SpinNetBottomBar(currentDestination, onNavigate) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(Color(0xFF1A0A2E), Surface), radius = 900f))
                .verticalScroll(scrollState)
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(24.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TRAINING MODULE",
                            color = Secondary,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Routine Planner",
                            color = OnSurface,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { onNavigate(SpinNetDestination.AiRoutine) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Tertiary.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, "AI Coach", tint = Tertiary)
                        }
                        IconButton(
                            onClick = { onNavigate(SpinNetDestination.MyRoutines) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(OnSurface.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Outlined.History, "My Routines", tint = OnSurface)
                        }
                    }
                }
                Text(
                    "Map zones and spin vectors for your session",
                    color = OnSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(24.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        "Target Grid",
                        color = OnSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 2f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .border(3.dp, Color.White, RoundedCornerShape(12.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxHeight()
                                    .width(6.dp)
                                    .background(Color.White)
                            )
                            Column(modifier = Modifier.fillMaxSize()) {
                                for (row in 0 until 4) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) {
                                        for (col in 0 until 4) {
                                            val zone =
                                                if (col < 2) row * 2 + col + 1 else row * 2 + (col - 2) + 9
                                            val isPlayerSide = col < 2
                                            val sel = zone == selectedZone
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .border(
                                                        0.5.dp,
                                                        if (isPlayerSide) Secondary.copy(alpha = 0.12f) else Tertiary.copy(
                                                            alpha = 0.12f
                                                        )
                                                    )
                                                    .background(
                                                        if (sel) (if (isPlayerSide) Secondary else Tertiary).copy(
                                                            alpha = 0.55f
                                                        ) else if (isPlayerSide) Secondary.copy(
                                                            alpha = 0.04f
                                                        ) else Tertiary.copy(
                                                            alpha = 0.04f
                                                        )
                                                    )
                                                    .then(
                                                        if (sel) Modifier.border(
                                                            2.dp,
                                                            if (isPlayerSide) Secondary else Tertiary
                                                        ) else Modifier
                                                    )
                                                    .clickable { selectedZone = zone },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "$zone",
                                                    color = if (sel) Color.White else if (isPlayerSide) Secondary.copy(
                                                        alpha = 0.75f
                                                    ) else Tertiary.copy(alpha = 0.75f),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                    if (row == 1) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Secondary)
                            )
                            Text(
                                "MY SIDE (1-8)",
                                color = Secondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Tertiary)
                            )
                            Text(
                                "OPPONENT (9-16)",
                                color = Tertiary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            AccentCard(accentColor = Secondary, side = AccentSide.LEFT) {
                Column {
                    Text(
                        "Spin Dynamics",
                        color = OnSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpinWheel(
                            selected = selectedSpin,
                            onSelect = { selectedSpin = it },
                            modifier = Modifier.size(160.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp)
                        ) {
                            Text(
                                "SELECTED SPIN",
                                color = Secondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                selectedSpin.spinName,
                                color = OnSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "RACKET SIDE",
                        color = OnSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf("Forehand", "Backhand", "Both")
                        options.forEach { value ->
                            val active = selectedRacketSide == value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) Secondary else SurfaceContainerLow)
                                    .border(
                                        1.dp,
                                        if (active) Secondary else OutlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedRacketSide = value }
                                    .padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    value,
                                    color = if (active) Color.White else OnSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedZone?.let { z ->
                                    sequence = sequence + SeqShot(
                                        sequence.size + 1,
                                        z,
                                        selectedSpin,
                                        (20..70).random(),
                                        listOf("Low", "Med", "High").random(),
                                        selectedRacketSide
                                    )
                                }
                            },
                            enabled = selectedZone != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Secondary)
                        ) { Text("ADD", fontWeight = FontWeight.Bold) }

                        OutlinedButton(
                            onClick = {
                                val playerZones = (1..8).toList()
                                val opponentZones = (9..16).toList()
                                val currentZone = selectedZone ?: playerZones.random()
                                selectedZone =
                                    if (currentZone in playerZones) opponentZones.random() else playerZones.random()
                                selectedSpin = SpinDir.entries.random()
                                selectedRacketSide = listOf("Forehand", "Backhand", "Both").random()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OnSurface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant)
                        ) { Text("MIX UP", fontWeight = FontWeight.Bold, maxLines = 1) }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            AccentCard(accentColor = Tertiary, side = AccentSide.TOP) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Current Sequence",
                            color = OnSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = {
                            val playerZones = (1..8).toList()
                            val opponentZones = (9..16).toList()
                            sequence = (1..6).map { i ->
                                val zone =
                                    if (i % 2 != 0) playerZones.random() else opponentZones.random()
                                SeqShot(
                                    i,
                                    zone,
                                    SpinDir.entries.random(),
                                    (30..60).random(),
                                    listOf("Low", "Med", "High").random(),
                                    listOf("Forehand", "Backhand", "Both").random()
                                )
                            }
                        }) {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("RANDOM SEQUENCE", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    sequence.forEach { shot ->
                        ShotCard(
                            shot = shot, onRemove = {
                                sequence = sequence.filter { it != shot }
                                    .mapIndexed { i, s -> s.copy(index = i + 1) }
                            })
                        Spacer(Modifier.height(8.dp))
                    }

                    var showReviewDialog by remember { mutableStateOf(false) }
                    if (showReviewDialog) {
                        AlertDialog(
                            onDismissRequest = { showReviewDialog = false },
                            containerColor = Color(0xFF10172A),
                            shape = RoundedCornerShape(20.dp),
                            title = {
                                Text(
                                    "Review Sequence",
                                    color = OnSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 300.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sequence.forEach { s ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(SurfaceContainerLow)
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Shot ${s.index}: Zone ${s.zone}",
                                                color = OnSurface,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val sideAbbrev = when (s.racketSide) {
                                                "Forehand" -> "FH"
                                                "Backhand" -> "BH"
                                                "Both" -> "FH+BH"
                                                else -> s.racketSide
                                            }
                                            Text(
                                                "${s.spin.spinName} ($sideAbbrev)",
                                                color = Tertiary,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showReviewDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Secondary)
                                ) { Text("Close", color = Color.White) }
                            })
                    }

                    if (sequence.isNotEmpty()) {
                        Button(
                            onClick = { showReviewDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant)
                        ) {
                            Icon(
                                Icons.Outlined.Visibility,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = OnSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("REVIEW SEQUENCE", color = OnSurface, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    Spacer(Modifier.height(16.dp))
                    GlassTextField(
                        value = routineTitle,
                        onValueChange = { routineTitle = it },
                        label = "Exercise name",
                        leadingIcon = Icons.Outlined.Edit
                    )
                    Spacer(Modifier.height(12.dp))
                    val coroutineScope = rememberCoroutineScope()
                    NeonButton(
                        onClick = {
                            if (routineTitle.isNotBlank() && sequence.isNotEmpty()) {
                                coroutineScope.launch {
                                    routineViewModel.saveRoutine(
                                        routineTitle, sequence.map {
                                            Shot(
                                                it.index,
                                                it.zone,
                                                it.spin.spinName,
                                                it.velocity,
                                                it.freq,
                                                it.racketSide
                                            )
                                        })
                                    sequence = emptyList()
                                    routineTitle = ""
                                }
                            }
                        }, enabled = routineTitle.isNotBlank() && sequence.isNotEmpty()
                    ) { Text("SAVE EXERCISE") }

                    if (savedRoutines.isNotEmpty()) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            "SAVED ROUTINES",
                            color = OnSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        savedRoutines.forEach { routine ->
                            var showTimePicker by remember { mutableStateOf(false) }
                            val context = LocalContext.current

                            if (showTimePicker) {
                                val now = java.util.Calendar.getInstance()
                                android.app.TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        val cal = java.util.Calendar.getInstance().apply {
                                            set(java.util.Calendar.HOUR_OF_DAY, hour)
                                            set(java.util.Calendar.MINUTE, minute)
                                            set(java.util.Calendar.SECOND, 0)
                                            if (timeInMillis < System.currentTimeMillis()) add(
                                                java.util.Calendar.DAY_OF_YEAR, 1
                                            )
                                        }
                                        NotificationScheduler.schedule(
                                            context = context,
                                            routineId = routine.id,
                                            title = routine.title,
                                            shots = routine.shots.size,
                                            scheduledAt = cal.timeInMillis
                                        )
                                        showTimePicker = false
                                    },
                                    now.get(java.util.Calendar.HOUR_OF_DAY),
                                    now.get(java.util.Calendar.MINUTE),
                                    true
                                ).apply {
                                    setOnDismissListener { showTimePicker = false }
                                }.show()
                            }

                            GlassCard(modifier = Modifier.fillMaxWidth(), innerPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            routine.title,
                                            color = OnSurface,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "${routine.shots.size} shots",
                                            color = OnSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = { showTimePicker = true },
                                            modifier = Modifier.size(25.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Notifications,
                                                "Schedule",
                                                tint = Secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                sequence = routine.shots.mapIndexed { i, s ->
                                                    SeqShot(
                                                        i + 1,
                                                        s.zone,
                                                        SpinDir.entries.find { it.spinName == s.spinName }
                                                            ?: SpinDir.N,
                                                        s.velocity,
                                                        s.freq,
                                                        s.racketSide)
                                                }
                                                routineTitle = routine.title
                                            }, modifier = Modifier.size(25.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.FileDownload,
                                                "Load",
                                                tint = Tertiary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { routineToShare = routine },
                                            modifier = Modifier.size(25.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Share,
                                                "Share",
                                                tint = OnSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                NotificationScheduler.cancel(context, routine.id)
                                                routineViewModel.deleteRoutine(routine.id)
                                            }, modifier = Modifier.size(25.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                "Delete",
                                                tint = Error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private enum class AccentSide { LEFT, TOP }

@Composable
private fun AccentCard(accentColor: Color, side: AccentSide, content: @Composable () -> Unit) {
    val mod = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
    if (side == AccentSide.LEFT) {
        Row(modifier = mod.height(IntrinsicSize.Max)) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF282A2E).copy(0.85f), Color(0xFF0D1C2D).copy(0.9f)
                            )
                        )
                    )
                    .border(1.dp, GlassBorder)
                    .padding(16.dp)
            ) { content() }
        }
    } else {
        Column(modifier = mod) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accentColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF282A2E).copy(0.85f), Color(0xFF0D1C2D).copy(0.9f)
                            )
                        )
                    )
                    .border(1.dp, GlassBorder)
                    .padding(16.dp)
            ) { content() }
        }
    }
}

@Composable
private fun SpinWheel(selected: SpinDir, onSelect: (SpinDir) -> Unit, modifier: Modifier) {
    val cells = listOf(
        SpinDir.NW,
        SpinDir.N,
        SpinDir.NE,
        SpinDir.W,
        null,
        SpinDir.E,
        SpinDir.SW,
        SpinDir.S,
        SpinDir.SE
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until 3) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (col in 0 until 3) {
                    val dir = cells[row * 3 + col]
                    if (dir == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color.White.copy(0.25f), CircleShape)
                            )
                        }
                    } else {
                        val isSel = dir == selected
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Secondary else SurfaceContainerLow)
                                .border(
                                    1.dp,
                                    if (isSel) Secondary else Color.White.copy(0.05f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelect(dir) }, contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                dir.icon,
                                null,
                                tint = if (isSel) Color.White else OnSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShotCard(shot: SeqShot, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerLow)
            .border(1.dp, Color.White.copy(0.05f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Secondary.copy(0.1f)), contentAlignment = Alignment.Center
            ) {
                Text("${shot.index}", color = Secondary, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Zone ${shot.zone} • ${shot.spin.spinName}",
                    color = OnSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${shot.velocity}m/s • ${shot.freq} • ${shot.racketSide}",
                    color = Tertiary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Outlined.Close,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ShareRoutineDialog(
    routine: Routine, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(routine.title) }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1F2E),
        title = { Text("Share Routine", color = OnSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, desc) }, enabled = title.isNotBlank()
            ) { Text("Share") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
