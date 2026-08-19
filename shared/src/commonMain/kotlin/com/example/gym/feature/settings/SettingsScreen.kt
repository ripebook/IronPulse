package com.example.gym.feature.settings

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gym.core.theme.*
import com.example.gym.core.util.rememberFilePickerLauncher
import com.example.gym.core.util.rememberFileSaverLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import com.example.gym.core.components.ResponsiveContainer
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.rememberTimerNotificationPermissionController

@Composable
fun SettingsScreen(
    navController: NavController,
    resetScrollKey: Int,
    onNavigateToCreateRoutine: () -> Unit,
    onNavigateToEditRoutine: (routineId: String) -> Unit,
    onNavigateToCreateCardioRoutine: () -> Unit,
    onNavigateToEditCardioRoutine: (routineId: String) -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()
    val routinesJson = remember(uiState.routines, uiState.cardioRoutines) { viewModel.getRoutinesJson() }
    var notificationMessage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val notificationPermission = rememberTimerNotificationPermissionController()

    val backStackEntry = navController.currentBackStackEntryAsState().value
    LaunchedEffect(backStackEntry) {
        val message = backStackEntry?.savedStateHandle?.get<String>("notification")
        if (message != null) {
            notificationMessage = message
            backStackEntry.savedStateHandle.remove<String>("notification")
        }
    }

    LaunchedEffect(resetScrollKey) {
        if (resetScrollKey > 0) {
            listState.scrollToItem(0)
        }
    }

    val exampleRoutinesJson = remember(strings) {
        com.example.gym.data.serialization.ExampleRoutines.getExampleRoutinesJson(strings)
    }
    var showExportDialog by remember { mutableStateOf(false) }

    val fileSaverUser = rememberFileSaverLauncher(
        fileName = "gym_routines.json",
        content = routinesJson
    ) { success ->
        if (success) {
            notificationMessage = strings.notificationExported
        }
    }

    val fileSaverExample = rememberFileSaverLauncher(
        fileName = "gym_ejemplo_ia.json",
        content = exampleRoutinesJson
    ) { success ->
        if (success) {
            notificationMessage = strings.notificationExampleExported
        }
    }

    val filePicker = rememberFilePickerLauncher { jsonStr ->
        if (jsonStr != null) {
            viewModel.importRoutinesJson(
                jsonStr = jsonStr,
                onSuccess = {
                    notificationMessage = strings.notificationImported
                },
                onError = { error ->
                    notificationMessage = error
                }
            )
        }
    }


    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            ResponsiveContainer(
                modifier = Modifier.padding(paddingValues),
                horizontalPaddingEnabled = false
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.settingsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.strengthRoutinesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onNavigateToCreateRoutine,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, GymGreen),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = GymGreen
                        )
                    ) {
                        Icon(Icons.Filled.Add, strings.createStrengthDesc, Modifier.size(14.dp), tint = GymGreen)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.newButton)
                    }
                }
            }

            items(uiState.routines, key = { "str-${it.id}" }) { routine ->
                RoutineSettingsCard(
                    routine = routine,
                    onEdit = { onNavigateToEditRoutine(routine.id) },
                    onDelete = {
                        viewModel.deleteRoutine(routine.id)
                        notificationMessage = strings.notificationDeleted
                    }
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.cardioRoutinesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onNavigateToCreateCardioRoutine,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, GymOrange),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = GymOrange
                        )
                    ) {
                        Icon(Icons.Filled.Add, strings.createCardioDesc, Modifier.size(14.dp), tint = GymOrange)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.newButton)
                    }
                }
            }

            items(uiState.cardioRoutines, key = { "car-${it.id}" }) { routine ->
                CardioRoutineSettingsCard(
                    routine = routine,
                    onEdit = { onNavigateToEditCardioRoutine(routine.id) },
                    onDelete = {
                        viewModel.deleteCardioRoutine(routine.id)
                        notificationMessage = strings.notificationDeleted
                    }
                )
            }

            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.preferencesTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
            }


            item {
                var showNameDialog by remember { mutableStateOf(false) }
                var tempName by remember { mutableStateOf(uiState.userName) }

                LaunchedEffect(showNameDialog) {
                    if (showNameDialog) {
                        tempName = uiState.userName
                    }
                }

                PreferenceItem(
                    icon = Icons.Filled.Person,
                    title = strings.profileNameTitle,
                    subtitle = uiState.userName,
                    trailing = {
                        IconButton(onClick = { showNameDialog = true }) {
                            Icon(
                                Icons.Filled.Edit,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                if (showNameDialog) {
                    AlertDialog(
                        onDismissRequest = { showNameDialog = false },
                        title = { Text(strings.editNameTitle) },
                        text = {
                            OutlinedTextField(
                                value = tempName,
                                onValueChange = { tempName = it },
                                label = { Text(strings.yourNameLabel) },
                                singleLine = true
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (tempName.isNotBlank()) {
                                        viewModel.updateUserName(tempName)
                                    }
                                    showNameDialog = false
                                }
                            ) {
                                Text(strings.saveButton)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showNameDialog = false }) {
                                Text(strings.cancelButton)
                            }
                        }
                    )
                }
            }

            item {
                PreferenceItem(
                    icon = Icons.Filled.Visibility,
                    title = strings.muscleFocusViewTitle,
                    subtitle = strings.muscleFocusViewSubtitle,
                    trailing = {
                        CyberpunkSwitch(
                            checked = uiState.showBodyHighlight,
                            onCheckedChange = { viewModel.toggleBodyHighlight() }
                        )
                    }
                )
            }

            item {
                var showLanguageMenu by remember { mutableStateOf(false) }

                Box {
                    PreferenceItem(
                        icon = Icons.Filled.Translate,
                        title = strings.appLanguageTitle,
                        subtitle = if (uiState.appLanguage == "en") "English" else "Español",
                        onClick = { showLanguageMenu = true },
                        trailing = {
                            IconButton(onClick = { showLanguageMenu = true }) {
                                Icon(
                                    Icons.Filled.ArrowDropDown,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Español") },
                            onClick = {
                                viewModel.updateAppLanguage("es")
                                showLanguageMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("English") },
                            onClick = {
                                viewModel.updateAppLanguage("en")
                                showLanguageMenu = false
                            }
                        )
                    }
                }
            }

            item {
                PreferenceItem(
                    icon = Icons.Filled.Notifications,
                    title = if (strings is com.example.gym.core.util.Strings.English) "Timer notifications" else "Notificaciones del temporizador",
                    subtitle = if (notificationPermission.permissionGranted) {
                        if (strings is com.example.gym.core.util.Strings.English) "Allowed" else "Permitidas"
                    } else {
                        if (strings is com.example.gym.core.util.Strings.English) "Open system settings to enable them" else "Ábrelas en los ajustes del sistema"
                    },
                    onClick = notificationPermission::openSettings,
                    trailing = {
                        IconButton(onClick = notificationPermission::openSettings) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
            }


            item {
                PreferenceItem(
                    icon = Icons.Filled.Share,
                    title = strings.exportRoutinesTitle,
                    subtitle = strings.exportRoutinesSubtitle,
                    onClick = { showExportDialog = true },
                    trailing = {
                        IconButton(onClick = { showExportDialog = true }) {
                            Icon(
                                Icons.Filled.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                if (showExportDialog) {
                    AlertDialog(
                        onDismissRequest = { showExportDialog = false },
                        title = {
                            Text(
                                text = strings.exportDialogTitle,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.exportDialogDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showExportDialog = false
                                            fileSaverUser()
                                        },
                                    border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.4f)),
                                    colors = CardDefaults.cardColors(containerColor = DarkCard)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            tint = GymGreen,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.exportCurrentTitle,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = strings.exportCurrentSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showExportDialog = false
                                            fileSaverExample()
                                        },
                                    border = BorderStroke(1.dp, GymOrange.copy(alpha = 0.4f)),
                                    colors = CardDefaults.cardColors(containerColor = DarkCard)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = GymOrange,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.exportAiTitle,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = strings.exportAiSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showExportDialog = false
                                            viewModel.importRoutinesJson(
                                                jsonStr = exampleRoutinesJson,
                                                onSuccess = {
                                                    notificationMessage = strings.notificationExampleLoaded
                                                },
                                                onError = { error ->
                                                    notificationMessage = error
                                                }
                                            )
                                        },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    colors = CardDefaults.cardColors(containerColor = DarkCard)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.loadExampleTitle,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = strings.loadExampleSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showExportDialog = false }) {
                                Text(strings.closeButton)
                            }
                        }
                    )
                }
            }

            item {
                PreferenceItem(
                    icon = Icons.Filled.Download,
                    title = strings.importRoutinesTitle,
                    subtitle = strings.importRoutinesSubtitle,
                    trailing = {
                        IconButton(onClick = filePicker) {
                            Icon(
                                Icons.Filled.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }

            item {
                var showClearDialog by remember { mutableStateOf(false) }

                PreferenceItem(
                    icon = Icons.Filled.DeleteForever,
                    title = strings.clearDataTitle,
                    subtitle = strings.clearDataSubtitle,
                    trailing = {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                Icons.Filled.DeleteForever,
                                null,
                                tint = ErrorRed
                            )
                        }
                    }
                )

                if (showClearDialog) {
                    AlertDialog(
                        onDismissRequest = { showClearDialog = false },
                        title = { Text(strings.clearDataTitle) },
                        text = { Text(strings.clearDataDialogDesc) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    viewModel.clearAllData()
                                    showClearDialog = false
                                    notificationMessage = strings.notificationCleared
                                }
                            ) {
                                Text(strings.resetButton, color = ErrorRed)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showClearDialog = false }) {
                                Text(strings.cancelButton)
                            }
                        }
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Iron Pulse 1.0.1 — KMP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.navigationBarsPadding().height(100.dp))
            }
        }
        }
    }

    FloatingNotification(
        message = notificationMessage,
        onDismiss = { notificationMessage = null },
        modifier = Modifier
            .align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(16.dp)
            .zIndex(99f)
    )
}
}


@Composable
private fun RoutineSettingsCard(
    routine: Routine,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    var showDeleteDialog by remember { mutableStateOf(false) }


    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val typeColor = if (routine.type == RoutineType.STRENGTH) GymGreen else GymOrange
            val typeIcon = if (routine.type == RoutineType.STRENGTH)
                Icons.Filled.FitnessCenter else Icons.AutoMirrored.Filled.DirectionsRun

            Icon(
                imageVector = typeIcon,
                contentDescription = null,
                tint = typeColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            val totalExercises = routine.days.sumOf { it.exercises.size }
            val avgRest = routine.days.flatMap { it.exercises }.map { it.restSeconds }.average().let { if (it.isNaN()) 0 else it.toInt() }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${routine.days.size} días · $totalExercises ejerc.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Filled.Edit,
                    "Editar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    Icons.Filled.Delete,
                    strings.deleteRoutineTitle.substringBefore(" "),
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteRoutineTitle) },
            text = { Text(strings.deleteRoutineConfirm.replace("%s", routine.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    }
                ) {
                    Text(strings.deleteRoutineTitle.substringBefore(" "), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun CardioRoutineSettingsCard(
    routine: CardioRoutine,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymOrange.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                contentDescription = null,
                tint = GymOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            val totalExercises = routine.exercises.size
            val totalDurationMin = routine.totalDurationSeconds / 60

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$totalExercises intervalos · Duración: ${totalDurationMin}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Filled.Edit,
                    "Editar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    Icons.Filled.Delete,
                    strings.deleteRoutineTitle.substringBefore(" "),
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteCardioRoutineTitle) },
            text = { Text(strings.deleteRoutineConfirm.replace("%s", routine.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    }
                ) {
                    Text(strings.deleteRoutineTitle.substringBefore(" "), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun PreferenceItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.2f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = clickModifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailing()
        }
    }
}

@Composable
fun FloatingNotification(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if (message != null) {
            activeMessage = message
            delay(3000)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null && activeMessage != null,
        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        activeMessage?.let { msg ->
            val isSuccess = msg.contains("éxito", ignoreCase = true) ||
                    msg.contains("success", ignoreCase = true) ||
                    msg.contains("guardada", ignoreCase = true) ||
                    msg.contains("cargada", ignoreCase = true) ||
                    msg.contains("eliminada", ignoreCase = true) ||
                    msg.contains("saved", ignoreCase = true) ||
                    msg.contains("loaded", ignoreCase = true) ||
                    msg.contains("deleted", ignoreCase = true) ||
                    msg.contains("cleared", ignoreCase = true)

            Card(
                shape = androidx.compose.ui.graphics.RectangleShape,
                border = BorderStroke(1.dp, GymGreen),
                colors = CardDefaults.cardColors(
                    containerColor = DarkCard
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}


@Composable
private fun CyberpunkSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    activeColor: Color = GymGreen,
    inactiveColor: Color = TextSecondary.copy(alpha = 0.5f)
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val clickModifier = if (onCheckedChange != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { onCheckedChange(!checked) }
        )
    } else {
        Modifier
    }

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .then(clickModifier)
            .size(width = 44.dp, height = 24.dp)
            .border(1.dp, if (checked) activeColor else inactiveColor, androidx.compose.ui.graphics.RectangleShape)
            .background(Color.Transparent)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(16.dp)
                .offset(x = thumbOffset)
                .background(if (checked) activeColor else inactiveColor, androidx.compose.ui.graphics.RectangleShape)
        )
    }
}
