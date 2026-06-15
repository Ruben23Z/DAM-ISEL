package A51388.spinnet.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import A51388.spinnet.data.model.Routine
import A51388.spinnet.data.model.TrainingPlan
import A51388.spinnet.data.model.PlanRoutineItem
import A51388.spinnet.ui.components.GlassCard
import A51388.spinnet.ui.components.SpinNetBottomBar
import A51388.spinnet.ui.navigation.SpinNetDestination
import A51388.spinnet.ui.theme.*

data class PlanItemSelector(
    val routineId: String,
    val routineTitle: String,
    val shotsCount: Int,
    val isSelected: Boolean,
    val durationSeconds: Int,
    val restSeconds: Int
)

@Composable
fun MyRoutinesScreen(
    currentDestination: SpinNetDestination,
    onNavigate: (SpinNetDestination) -> Unit,
    viewModel: RoutineViewModel = viewModel()
) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val plans by viewModel.trainingPlans.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    var routineToDelete by remember { mutableStateOf<Routine?>(null) }
    var planToDelete by remember { mutableStateOf<TrainingPlan?>(null) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }
    var planToShare by remember { mutableStateOf<TrainingPlan?>(null) }
    var routineToShare by remember { mutableStateOf<Routine?>(null) }

    if (routineToDelete != null) {
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Delete exercise?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("\"${routineToDelete!!.title}\" will be permanently deleted.", color = OnSurfaceVariant) },
            confirmButton = { Button(onClick = { viewModel.deleteRoutine(routineToDelete!!.id); routineToDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = Secondary)) { Text("DELETE") } },
            dismissButton = { OutlinedButton(onClick = { routineToDelete = null }) { Text("CANCEL") } })
    }

    if (planToDelete != null) {
        AlertDialog(
            onDismissRequest = { planToDelete = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Delete plan?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("\"${planToDelete!!.title}\" will be permanently deleted.", color = OnSurfaceVariant) },
            confirmButton = { Button(onClick = { viewModel.deleteTrainingPlan(planToDelete!!.id); planToDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = Secondary)) { Text("DELETE") } },
            dismissButton = { OutlinedButton(onClick = { planToDelete = null }) { Text("CANCEL") } })
    }

    if (planToShare != null) {
        var customTitle by remember { mutableStateOf(planToShare!!.title) }
        var description by remember { mutableStateOf(planToShare!!.description) }
        AlertDialog(
            onDismissRequest = { planToShare = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Share Plan", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = customTitle, onValueChange = { customTitle = it }, label = { Text("Plan Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { viewModel.shareTrainingPlan(planToShare!!, customTitle, description); planToShare = null }, enabled = customTitle.isNotBlank()) { Text("SHARE") } },
            dismissButton = { OutlinedButton(onClick = { planToShare = null }) { Text("CANCEL") } })
    }

    if (routineToShare != null) {
        var customTitle by remember { mutableStateOf(routineToShare!!.title) }
        var description by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { routineToShare = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Share Exercise", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = customTitle, onValueChange = { customTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { viewModel.shareRoutine(routineToShare!!, customTitle, description); routineToShare = null }, enabled = customTitle.isNotBlank()) { Text("SHARE") } },
            dismissButton = { OutlinedButton(onClick = { routineToShare = null }) { Text("CANCEL") } })
    }

    var planBeingEdited by remember { mutableStateOf<TrainingPlan?>(null) }

    if (showCreatePlanDialog) {
        val isEditing = planBeingEdited != null
        var planName by remember { mutableStateOf(planBeingEdited?.title ?: "") }
        var planDesc by remember { mutableStateOf(planBeingEdited?.description ?: "") }
        val planItemsList = remember(routines, planBeingEdited) {
            mutableStateListOf<PlanItemSelector>().apply {
                if (isEditing) {
                    planBeingEdited!!.routines.forEach { rItem ->
                        val routineFull = routines.find { it.id == rItem.routineId }
                        add(PlanItemSelector(rItem.routineId, rItem.routineTitle, routineFull?.shots?.size ?: rItem.shotsCount, true, rItem.durationSeconds, rItem.restSeconds))
                    }
                    routines.forEach { r -> if (none { it.routineId == r.id }) add(PlanItemSelector(r.id, r.title, r.shots.size, false, 60, 15)) }
                } else {
                    addAll(routines.map { r -> PlanItemSelector(r.id, r.title, r.shots.size, false, 60, 15) })
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showCreatePlanDialog = false; planBeingEdited = null },
            containerColor = SurfaceContainerHigh,
            title = { Text(if (isEditing) "Edit Training Plan" else "Create Training Plan", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = planName, onValueChange = { planName = it }, label = { Text("Plan Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = planDesc, onValueChange = { planDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Text("Choose and Order Exercises:", color = OnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (planItemsList.isEmpty()) { Text("No exercises created yet.", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                    planItemsList.forEachIndexed { index, item ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = item.isSelected, onCheckedChange = { planItemsList[index] = item.copy(isSelected = it) }, colors = CheckboxDefaults.colors(checkedColor = Secondary))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.routineTitle, color = OnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text("${item.shotsCount} shots", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row {
                                        IconButton(enabled = index > 0, onClick = { val temp = planItemsList[index]; planItemsList.removeAt(index); planItemsList.add(index - 1, temp) }) { Icon(Icons.Outlined.ArrowUpward, null) }
                                        IconButton(enabled = index < planItemsList.size - 1, onClick = { val temp = planItemsList[index]; planItemsList.removeAt(index); planItemsList.add(index + 1, temp) }) { Icon(Icons.Outlined.ArrowDownward, null) }
                                    }
                                }
                                if (item.isSelected) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = item.durationSeconds.toString(), onValueChange = { planItemsList[index] = item.copy(durationSeconds = it.filter { it.isDigit() }.toIntOrNull() ?: 0) }, label = { Text("Work (sec)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                        OutlinedTextField(value = item.restSeconds.toString(), onValueChange = { planItemsList[index] = item.copy(restSeconds = it.filter { it.isDigit() }.toIntOrNull() ?: 0) }, label = { Text("Rest (sec)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val items = planItemsList.filter { it.isSelected }.map { selector -> PlanRoutineItem(selector.routineId, selector.routineTitle, selector.durationSeconds / 60, selector.durationSeconds, selector.restSeconds, selector.shotsCount) }
                        viewModel.saveTrainingPlan(planBeingEdited?.id, planName, planDesc, items, 60, 15)
                        showCreatePlanDialog = false; planBeingEdited = null
                    },
                    enabled = planName.isNotBlank() && planItemsList.any { it.isSelected }
                ) { Text(if (isEditing) "SAVE" else "CREATE") }
            },
            dismissButton = { OutlinedButton(onClick = { showCreatePlanDialog = false; planBeingEdited = null }) { Text("CANCEL") } })
    }

    Scaffold(containerColor = Surface, bottomBar = { SpinNetBottomBar(currentDestination, onNavigate) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF1A0A2E), Surface), radius = 900f)).padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MY", color = Secondary, style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(if (selectedTab == 0) "Exercises" else "Plans", color = OnSurface, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                if (selectedTab == 1) {
                    Button(onClick = { showCreatePlanDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Secondary)) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Plan")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent, contentColor = Secondary, indicator = { tabPositions -> TabRowDefaults.SecondaryIndicator(modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]), color = Secondary) }) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("EXERCISES (${routines.size})", fontWeight = FontWeight.Bold) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("PLANS (${plans.size})", fontWeight = FontWeight.Bold) })
            }
            Spacer(Modifier.height(16.dp))
            if (selectedTab == 0) {
                if (routines.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Outlined.FitnessCenter, null, tint = OnSurfaceVariant, modifier = Modifier.size(48.dp)); Spacer(Modifier.height(12.dp)); Text("No exercises saved yet.", color = OnSurfaceVariant) } }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(routines, key = { it.id }) { routine ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(routine.title, color = OnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${routine.shots.size} shots", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row {
                                        IconButton(onClick = { routineToShare = routine }) { Icon(Icons.Outlined.Share, null, tint = Tertiary) }
                                        IconButton(onClick = { routineToDelete = routine }) { Icon(Icons.Outlined.Delete, null, tint = Secondary) }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (plans.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Outlined.ListAlt, null, tint = OnSurfaceVariant, modifier = Modifier.size(48.dp)); Spacer(Modifier.height(12.dp)); Text("No training plans yet.", color = OnSurfaceVariant) } }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(plans, key = { it.id }) { plan ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(plan.title, color = OnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (plan.description.isNotBlank()) { Text(plan.description, color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                                        }
                                        Row {
                                            IconButton(onClick = { planBeingEdited = plan; showCreatePlanDialog = true }) { Icon(Icons.Outlined.Edit, null) }
                                            IconButton(onClick = { planToShare = plan }) { Icon(Icons.Outlined.Share, null, tint = Tertiary) }
                                            IconButton(onClick = { planToDelete = plan }) { Icon(Icons.Outlined.Delete, null, tint = Secondary) }
                                        }
                                    }
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.3f))
                                    plan.routines.forEach { rItem ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(rItem.routineTitle, color = OnSurface, style = MaterialTheme.typography.bodySmall)
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Text("${rItem.durationSeconds}s / ${rItem.restSeconds}s", color = Tertiary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                Icon(Icons.Outlined.PlayArrow, null, tint = NeonGreen, modifier = Modifier.size(16.dp).clickable { viewModel.activeTrainingPlan.value = plan; viewModel.activeTrainingRoutine.value = null; onNavigate(SpinNetDestination.TrainingSession) })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
