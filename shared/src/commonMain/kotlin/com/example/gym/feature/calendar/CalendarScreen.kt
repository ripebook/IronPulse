package com.example.gym.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gym.core.theme.*
import com.example.gym.core.components.ResponsiveContainer
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.model.SetStatus
import com.example.gym.domain.model.SetDetail
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import org.koin.compose.viewmodel.koinViewModel

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings

@Composable
fun CalendarScreen(
    resetScrollKey: Int,
    viewModel: CalendarViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(resetScrollKey) {
        if (resetScrollKey > 0) {
            scrollState.scrollTo(0)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        ResponsiveContainer(
            modifier = Modifier.padding(paddingValues),
            horizontalPaddingEnabled = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding)
            ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = strings.calendarTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.calendarSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.previousMonth() }) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = if (strings is Strings.English) "Previous month" else "Mes anterior",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${getMonthName(uiState.currentMonth, strings)} ${uiState.currentYear}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { viewModel.nextMonth() }) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = if (strings is Strings.English) "Next month" else "Siguiente mes",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            CalendarGrid(
                month = uiState.currentMonth,
                year = uiState.currentYear,
                workoutDays = uiState.workoutDays,
                selectedDate = uiState.selectedDateMillis,
                onDateSelected = { viewModel.selectDate(it) }
            )

            Spacer(Modifier.height(20.dp))

            if (uiState.selectedWorkouts.isNotEmpty()) {
                uiState.selectedWorkouts.forEach { session ->
                    WorkoutDetailCard(session = session)
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (uiState.selectedDateMillis != null && uiState.selectedWorkouts.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.2f)),
                    colors = CardDefaults.cardColors(
                        containerColor = DarkCard
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.restDay,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = strings.recentHistory,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))

            uiState.workoutHistory.take(5).forEach { session ->
                WorkoutHistoryItem(session = session)
                Spacer(Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.navigationBarsPadding().height(100.dp))
        }
    }
}
}

fun getMonthName(month: Int, strings: Strings): String = when (month) {
    1 -> if (strings is Strings.English) "January" else "Enero"
    2 -> if (strings is Strings.English) "February" else "Febrero"
    3 -> if (strings is Strings.English) "March" else "Marzo"
    4 -> if (strings is Strings.English) "April" else "Abril"
    5 -> if (strings is Strings.English) "May" else "Mayo"
    6 -> if (strings is Strings.English) "June" else "Junio"
    7 -> if (strings is Strings.English) "July" else "Julio"
    8 -> if (strings is Strings.English) "August" else "Agosto"
    9 -> if (strings is Strings.English) "September" else "Septiembre"
    10 -> if (strings is Strings.English) "October" else "Octubre"
    11 -> if (strings is Strings.English) "November" else "Noviembre"
    12 -> if (strings is Strings.English) "December" else "Diciembre"
    else -> ""
}


@Composable
private fun CalendarGrid(
    month: Int,
    year: Int,
    workoutDays: Set<Long>,
    selectedDate: Long?,
    onDateSelected: (Long) -> Unit
) {
    val strings = LocalStrings.current
    val numDays = com.example.gym.core.util.getDaysInMonth(year, month)
    val firstDayOfWeek = com.example.gym.core.util.getDayOfWeek(year, month, 1) 
    val today = com.example.gym.core.util.toStartOfDayMillis(com.example.gym.core.util.currentTimeMillis())

    val cells = remember(month, year) {
        val list = mutableListOf<Pair<Int?, Long?>>()

        repeat(firstDayOfWeek - 1) {
            list.add(Pair(null, null))
        }

        for (day in 1..numDays) {
            val epoch = com.example.gym.core.util.getEpochMillisForDay(year, month, day)
            list.add(Pair(day, epoch))
        }
        list
    }

    val dayLabels = listOf(
        strings.calendarMon,
        strings.calendarTue,
        strings.calendarWed,
        strings.calendarThu,
        strings.calendarFri,
        strings.calendarSat,
        strings.calendarSun
    )


    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                dayLabels.forEach { label ->
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val rows = cells.chunked(7)
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    week.forEach { (day, epochMillis) ->
                        if (day == null || epochMillis == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val hasWorkout = workoutDays.contains(epochMillis)
                            val isSelected = selectedDate == epochMillis
                            val isToday = epochMillis == today

                            CalendarDayCell(
                                day = day,
                                hasWorkout = hasWorkout,
                                isSelected = isSelected,
                                isToday = isToday,
                                onClick = { onDateSelected(epochMillis) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    repeat(7 - week.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    hasWorkout: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .then(
                when {
                    isSelected -> Modifier.background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                    hasWorkout -> Modifier.background(GymGreen.copy(alpha = 0.12f), androidx.compose.ui.graphics.RectangleShape)
                        .border(1.dp, GymGreen.copy(alpha = 0.4f), androidx.compose.ui.graphics.RectangleShape)
                    isToday -> Modifier.border(
                        1.dp,
                        GymBlue,
                        androidx.compose.ui.graphics.RectangleShape
                    )
                    else -> Modifier.border(
                        1.dp,
                        TextSecondary.copy(alpha = 0.08f),
                        androidx.compose.ui.graphics.RectangleShape
                    )
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$day",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> DarkSurface
                    hasWorkout -> GymGreen
                    isToday -> GymBlue
                    else -> TextSecondary
                }
            )
            if (hasWorkout && !isSelected) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .background(GymGreen)
                )
            }
        }
    }
}

@Composable
private fun WorkoutDetailCard(session: WorkoutSession) {
    val strings = LocalStrings.current
    val typeColor = if (session.type == RoutineType.STRENGTH) GymGreen else GymOrange
    var expanded by remember { mutableStateOf(false) }

    val progress = remember(session) {
        if (session.type != RoutineType.STRENGTH) 0f
        else if (session.setDetails.isEmpty()) 1f
        else {
            val completed = session.setDetails.count { it.status == SetStatus.COMPLETED }
            val partial = session.setDetails.count { it.status == SetStatus.PARTIAL }
            val total = session.setDetails.size
            if (total == 0) 1f else (completed * 1.0f + partial * 0.5f) / total
        }
    }

    val face = remember(session, progress) {
        if (session.type != RoutineType.STRENGTH) ""
        else if (session.setDetails.isEmpty()) "[^_^]"
        else when {
            progress >= 0.8f -> "[^_^]"
            progress >= 0.4f -> "[-_-]"
            else -> "[T_T]"
        }
    }

    val faceColor = remember(session, progress) {
        if (session.type != RoutineType.STRENGTH) typeColor
        else if (session.setDetails.isEmpty()) GymGreen
        else when {
            progress >= 0.8f -> GymGreen
            progress >= 0.4f -> WarningAmber
            else -> GymBlue
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = session.type == RoutineType.STRENGTH) { expanded = !expanded },
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, if (expanded) faceColor else typeColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val typeIcon = if (session.type == RoutineType.STRENGTH)
                        Icons.Filled.FitnessCenter else Icons.Filled.DirectionsWalk

                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = session.routineName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (session.type == RoutineType.STRENGTH) strings.sectionStrength.uppercase() else strings.sectionCardio.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = typeColor
                        )
                    }
                }

                if (session.type == RoutineType.STRENGTH) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Face indicator
                        Box(
                            modifier = Modifier
                                .border(1.dp, faceColor.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = face,
                                color = faceColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Icon(
                            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (expanded) (if (strings is Strings.English) "Collapse" else "Colapsar") else (if (strings is Strings.English) "Expand" else "Expandir"),
                            tint = faceColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = (if (expanded) faceColor else typeColor).copy(alpha = 0.2f))
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DetailStat(
                    icon = Icons.Filled.Timer,
                    value = "${session.durationMinutes} ${strings.statsMin.uppercase()}",
                    label = if (strings is Strings.English) "Duration" else "Duración"
                )
                DetailStat(
                    icon = Icons.Filled.FitnessCenter,
                    value = "${session.exercisesCompleted}/${session.totalExercises}",
                    label = if (strings is Strings.English) "Exercises" else "Ejercicios"
                )
                if (session.type == RoutineType.STRENGTH) {
                    DetailStat(
                        icon = Icons.Filled.CheckCircle,
                        value = "${session.setsCompleted}/${session.totalSets}",
                        label = strings.statsSets
                    )
                }
            }

            if (session.notes.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val displayedNote = if (session.type == RoutineType.CARDIO && session.notes.startsWith("Cardio:") && session.notes.endsWith("completado")) {
                    val routineName = session.notes.removePrefix("Cardio:").removeSuffix("completado").trim()
                    "${if (strings is Strings.English) "Completed" else "Completado"}: $routineName"
                } else {
                    session.notes
                }
                Text(
                    text = displayedNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (session.type == RoutineType.STRENGTH) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(color = faceColor.copy(alpha = 0.1f))

                        if (session.setDetails.isEmpty()) {
                            // Backwards compatibility layout
                            Text(
                                text = if (strings is Strings.English) "SET DETAILS (Legacy)" else "DETALLE DE SERIES (Legacy)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings is Strings.English) "This session was completed before the granular progress update. Assumed 100% completed." else "Esta sesión se completó antes de la actualización de progreso granular. Se asume 100% completada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            Text(
                                text = if (strings is Strings.English) "PROGRESS DETAILS" else "DETALLE DE PROGRESO",
                                style = MaterialTheme.typography.labelSmall,
                                color = faceColor,
                                fontWeight = FontWeight.Bold
                            )

                            val groupedDetails = remember(session.setDetails) {
                                session.setDetails.groupBy { it.exerciseName }
                            }

                            groupedDetails.forEach { (exerciseName, details) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, TextSecondary.copy(alpha = 0.1f), androidx.compose.ui.graphics.RectangleShape)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = exerciseName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        details.forEach { detail ->
                                            val (statusSymbol, statusColor) = when (detail.status) {
                                                SetStatus.COMPLETED -> "[✓]" to GymGreen
                                                SetStatus.PARTIAL -> "[!]" to WarningAmber
                                                SetStatus.SKIPPED -> "[X]" to GymBlue
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "S${detail.setNumber}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary
                                                )
                                                Text(
                                                    text = statusSymbol,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Summary at the bottom
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, faceColor.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (strings is Strings.English) "TOTAL PERFORMANCE" else "RENDIMIENTO TOTAL",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = faceColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val completed = session.setDetails.count { it.status == SetStatus.COMPLETED }
                                        val partial = session.setDetails.count { it.status == SetStatus.PARTIAL }
                                        val skipped = session.setDetails.count { it.status == SetStatus.SKIPPED }
                                        Text(
                                            text = "$completed ✓ | $partial ⚠ | $skipped ✗",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = face,
                                            color = faceColor,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${(progress * 100).toInt()}% ${if (strings is Strings.English) "PERFORMANCE" else "RENDIMIENTO"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = faceColor,
                                            fontWeight = FontWeight.Bold
                                        )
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

@Composable
private fun DetailStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WorkoutHistoryItem(session: WorkoutSession) {
    val strings = LocalStrings.current
    val typeColor = if (session.type == RoutineType.STRENGTH) GymGreen else GymOrange
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, typeColor.copy(alpha = 0.3f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(typeColor)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.routineName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Text(
                    text = "${session.durationMinutes} ${strings.statsMin.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            val daysAgo = ((com.example.gym.core.util.currentTimeMillis() - session.date) / (24 * 60 * 60 * 1000L)).toInt()
            Text(
                text = when (daysAgo) {
                    0 -> if (strings is Strings.English) "TODAY" else "HOY"
                    1 -> if (strings is Strings.English) "YESTERDAY" else "AYER"
                    else -> if (strings is Strings.English) "$daysAgo DAYS AGO" else "HACE $daysAgo DÍAS"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

