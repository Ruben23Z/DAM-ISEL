package A51388.spinnet.ui.ai

import A51388.spinnet.data.model.GeneratedRoutine
import A51388.spinnet.data.model.GeneratedShot
import A51388.spinnet.data.model.PlanRoutineItem
import A51388.spinnet.data.model.Shot
import A51388.spinnet.ui.components.GlassCard
import A51388.spinnet.ui.components.NeonButton
import A51388.spinnet.ui.navigation.SpinNetDestination
import A51388.spinnet.ui.planner.RoutineViewModel
import A51388.spinnet.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.ListAlt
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiRoutineScreen(
    onNavigate: (SpinNetDestination) -> Unit,
    routineViewModel: RoutineViewModel,
    aiViewModel: AiRoutineViewModel = viewModel()
) {
    val state by aiViewModel.state.collectAsStateWithLifecycle()
    var promptText by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    var mode by remember { mutableStateOf(0) } // 0: Exercício, 1: Plano
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = Surface,
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = { onNavigate(SpinNetDestination.RoutinePlanner) }) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Voltar", tint = OnSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(Color(0xFF1E0B36), Surface), radius = 900f))
                .verticalScroll(scrollState)
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text("AI COACH", color = Secondary, style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Gerador Inteligente", color = OnSurface, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            if (state is AiState.Idle || state is AiState.Loading || state is AiState.Error) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(title = "EXERCÍCIO", icon = Icons.Outlined.FitnessCenter, selected = mode == 0, onClick = { mode = 0 }, modifier = Modifier.weight(1f))
                    ModeCard(title = "PLANO", icon = Icons.Outlined.ListAlt, selected = mode == 1, onClick = { mode = 1 }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(20.dp))
            }

            when (state) {
                is AiState.SuccessRoutine -> {
                    val routine = (state as AiState.SuccessRoutine).routine
                    RoutineSuccessView(routine, routineViewModel, aiViewModel, onNavigate)
                }
                is AiState.SuccessPlan -> {
                    val plan = (state as AiState.SuccessPlan).plan
                    PlanSuccessView(plan, routineViewModel, aiViewModel, onNavigate)
                }
                else -> {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("O que queres treinar?", style = MaterialTheme.typography.bodySmall) },
                        placeholder = { Text(if (mode == 0) "Ex: foco em backhand..." else "Ex: plano para ganhar agilidade...", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen, unfocusedBorderColor = OutlineVariant, focusedTextColor = OnSurface, unfocusedTextColor = OnSurface)
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chips = if (mode == 0) listOf("Backhand", "Topspin", "Serviço", "Defesa") else listOf("Iniciante", "Competição", "Cardio", "Técnico")
                        chips.forEach { chip ->
                            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(SurfaceContainerLow).border(1.dp, OutlineVariant, RoundedCornerShape(20.dp)).clickable { promptText = chip }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(chip, color = OnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    NeonButton(
                        onClick = { if (mode == 0) aiViewModel.generateRoutine(promptText) else aiViewModel.generatePlan(promptText) },
                        enabled = promptText.isNotBlank() && state !is AiState.Loading
                    ) { Text("GERAR COM IA", fontWeight = FontWeight.Bold) }

                    if (state is AiState.Loading) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Secondary)
                            Spacer(Modifier.height(12.dp))
                            Text("A IA está a criar o teu plano...", color = OnSurfaceVariant)
                        }
                    }
                    if (state is AiState.Error) {
                        Text(text = (state as AiState.Error).message, color = Color.Red, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ModeCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) Secondary.copy(alpha = 0.15f) else SurfaceContainerLow).border(2.dp, if (selected) Secondary else Color.Transparent, RoundedCornerShape(16.dp)).clickable { onClick() }.padding(16.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (selected) Secondary else OnSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(title, color = if (selected) Color.White else OnSurfaceVariant, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RoutineSuccessView(routine: GeneratedRoutine, routineViewModel: RoutineViewModel, aiViewModel: AiRoutineViewModel, onNavigate: (SpinNetDestination) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(routine.title, color = OnSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            routine.shots.forEach { shot ->
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SurfaceContainerLowest).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Shot ${shot.index}: Zona ${shot.zone}", color = OnSurface, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("Vel: ${shot.velocity} • ${shot.spinName}", color = OnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(shot.racketSide, color = Tertiary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Button(onClick = {
                val modelShots = routine.shots.map { s -> Shot(s.index, s.zone, s.spinName, s.velocity, s.freq, s.racketSide) }
                routineViewModel.loadGeneratedSequence(modelShots, routine.title)
                aiViewModel.reset()
                onNavigate(SpinNetDestination.RoutinePlanner)
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Secondary)) { Text("CONFIGURAR NO PLANNER", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = { aiViewModel.reset() }, modifier = Modifier.fillMaxWidth()) { Text("GERAR OUTRO") }
        }
    }
}

@Composable
private fun PlanSuccessView(plan: A51388.spinnet.data.model.GeneratedPlan, routineViewModel: RoutineViewModel, aiViewModel: AiRoutineViewModel, onNavigate: (SpinNetDestination) -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(plan.title, color = OnSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(plan.description, color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)

            plan.routines.forEach { r ->
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SurfaceContainerLow).padding(10.dp)) {
                    Column {
                        Text(r.title, color = OnSurface, fontWeight = FontWeight.Bold)
                        Text("${r.shots.size} disparos intercalados", color = Tertiary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = Secondary)
            } else {
                Button(
                    onClick = {
                        isSaving = true
                        coroutineScope.launch {
                            val items = plan.routines.map { gr ->
                                val id = routineViewModel.saveRoutine(gr.title, gr.shots.map { s -> Shot(s.index, s.zone, s.spinName, s.velocity, s.freq, s.racketSide) })
                                PlanRoutineItem(routineId = id, routineTitle = gr.title, durationSeconds = 60, restSeconds = 15, shotsCount = gr.shots.size)
                            }
                            routineViewModel.saveTrainingPlan(title = plan.title, description = plan.description, items = items, workTimeSeconds = 60, restTimeSeconds = 15)
                            aiViewModel.reset()
                            onNavigate(SpinNetDestination.MyRoutines)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Secondary)
                ) { Text("GUARDAR PLANO COMPLETO", fontWeight = FontWeight.Bold) }
            }
            OutlinedButton(onClick = { aiViewModel.reset() }, modifier = Modifier.fillMaxWidth(), enabled = !isSaving) { Text("GERAR OUTRO") }
        }
    }
}
