package com.example.gym.core.util

import androidx.compose.runtime.staticCompositionLocalOf

interface Strings {
    val navHome: String
    val navCalendar: String
    val navSettings: String

    val greetingHello: String
    val greetingReady: String
    
    val statStreak: String
    val statWeek: String
    val statTotal: String

    val sectionStrength: String
    val sectionStrengthSubtitle: String
    val sectionCardio: String
    val sectionCardioSubtitle: String
    val noRoutines: String

    val focusPlanned: String
    val viewRecovery: String
    val viewFocus: String
    val recoveryTimeRemaining: String

    // Muscle recovery states
    val muscleRecovered: String
    val muscleMildRecovery: String
    val muscleRecovering: String
    val muscleHighFatigue: String
    val muscleRecentlyTrained: String

    // Heat map
    val heatMapTitleRecovery: String
    val heatMapTitleFocus: String
    val heatMapSubtitleRecovery: String
    val heatMapSubtitleFocus: String
    val guideFatigued: String
    val guideRecovering: String
    val guideReady: String
    val guideIncluded: String
    val guideNotIncluded: String
    val viewFront: String
    val viewBack: String
    val statusDetailTitle: String
    val statusTrained: String
    val statusRecovering: String
    val statusReady: String
    val statusPlanned: String
    val statusInactive: String


    // Calendar
    val calendarTitle: String
    val calendarSubtitle: String
    val calendarMon: String
    val calendarTue: String
    val calendarWed: String
    val calendarThu: String
    val calendarFri: String
    val calendarSat: String
    val calendarSun: String
    val restDay: String
    val recentHistory: String
    val statsSets: String
    val statsRest: String
    val statsMin: String
    val statsSec: String

    // Settings
    val settingsTitle: String
    val settingsSubtitle: String
    val strengthRoutinesTitle: String
    val newButton: String
    val createStrengthDesc: String
    val cardioRoutinesTitle: String
    val createCardioDesc: String
    val preferencesTitle: String
    val profileNameTitle: String
    val editNameTitle: String
    val yourNameLabel: String
    val saveButton: String
    val cancelButton: String
    val muscleFocusViewTitle: String
    val muscleFocusViewSubtitle: String
    val appLanguageTitle: String
    val appLanguageSubtitle: String
    val exportRoutinesTitle: String
    val exportRoutinesSubtitle: String
    val exportDialogTitle: String
    val exportDialogDesc: String
    val exportCurrentTitle: String
    val exportCurrentSubtitle: String
    val exportAiTitle: String
    val exportAiSubtitle: String
    val loadExampleTitle: String
    val loadExampleSubtitle: String
    val closeButton: String
    val importRoutinesTitle: String
    val importRoutinesSubtitle: String
    val clearDataTitle: String
    val clearDataSubtitle: String
    val clearDataDialogDesc: String
    val resetButton: String
    val deleteRoutineTitle: String
    val deleteCardioRoutineTitle: String
    val deleteRoutineConfirm: String

    // Notifications

    val notificationExported: String
    val notificationExampleExported: String
    val notificationImported: String
    val notificationExampleLoaded: String
    val notificationCleared: String
    val notificationDeleted: String
    val notificationSaved: String
    val notificationUpdated: String

    // Cardio Screen
    val selectCardioTitle: String
    val selectCardioEmpty: String
    val selectCardioSettingsHint: String
    val cardioIntervalsLabel: String
    val phaseWarmup: String
    val phaseWork: String
    val phaseRest: String
    val phaseCooldown: String
    val addSecondsLabel: String
    val skipWarmupButton: String
    val finishRoutineButton: String
    val exitRoutineDialogTitle: String
    val exitRoutineDialogDesc: String
    val exitButton: String
    val finishRoutineDialogTitle: String
    val finishRoutineDialogDesc: String
    val finishButton: String
    val routineCompletedTitle: String
    val startButton: String

    // Strength Screen
    val selectStrengthTitle: String
    val selectStrengthEmpty: String
    val selectStrengthSettingsHint: String
    val nextExerciseLabel: String
    val endOfWorkoutLabel: String
    val logSetButton: String
    val setsCompletedStat: String
    val setsPartialStat: String
    val setsSkippedStat: String
    val setsTotalStat: String
    val workoutCompletedTitle: String
    val restTimerTitle: String
    val setLabel: String
    val repsLabel: String
    val weightLabel: String
    val notesLabel: String
    val loadingLabel: String

    // Create / Edit Routine
    val createRoutineTitle: String
    val editRoutineTitle: String
    val routineNameLabel: String
    val routineNamePlaceholder: String
    val routineDescLabel: String
    val trainingDaysTitle: String
    val addDayButton: String
    val deleteDayButton: String
    val dayLabel: String
    val dayNamePlaceholder: String
    val addExerciseButton: String
    val deleteExerciseButton: String
    val exerciseNameLabel: String
    val muscleGroupLabel: String
    val notesPlaceholder: String
    val restSecondsLabel: String
    val supersetLabel: String
    val timedExerciseLabel: String
    val addSetButton: String
    val deleteSetButton: String
    val targetRepsLabel: String
    val dropSetLabel: String
    val saveRoutineButton: String

    // Create / Edit Cardio
    val createCardioTitle: String
    val editCardioTitle: String
    val intervalsTitle: String
    val intervalNameLabel: String
    val durationLabel: String
    val intervalTypeLabel: String
    val addIntervalButton: String
    val deleteIntervalButton: String

    // Muscles
    val muscleChest: String
    val muscleBack: String
    val muscleShoulders: String
    val muscleBiceps: String
    val muscleTriceps: String
    val muscleQuadriceps: String
    val muscleHamstrings: String
    val muscleGlutes: String
    val muscleCalves: String
    val muscleAbs: String
    val muscleForearms: String

    // Example Routine Localized data
    val exampleStrengthName: String
    val exampleStrengthDesc: String
    val exampleDay1Name: String
    val exampleEx1Name: String
    val exampleEx1Notes: String
    val exampleEx2Name: String
    val exampleEx2Notes: String
    val exampleEx3Name: String
    val exampleEx3Notes: String
    val exampleDay2Name: String
    val exampleEx4Name: String
    val exampleEx4Notes: String
    val exampleEx5Name: String
    val exampleEx5Notes: String
    val exampleCardioName: String
    val exampleCardioEx1Name: String
    val exampleCardioEx2Name: String
    val exampleCardioEx3Name: String
    val exampleCardioEx4Name: String
    val exampleCardioEx5Name: String
    val exampleCardioEx6Name: String
    val exampleCardioEx7Name: String
    val exampleCardioEx8Name: String

    object Spanish : Strings {
        override val navHome = "Inicio"
        override val navCalendar = "Calendario"
        override val navSettings = "Ajustes"

        override val greetingHello = "Hola, %s"
        override val greetingReady = "¿Listo para entrenar hoy?"
        
        override val statStreak = "Racha"
        override val statWeek = "Semana"
        override val statTotal = "Total"

        override val sectionStrength = "Fuerza"
        override val sectionStrengthSubtitle = "Entrenamientos con pesas"
        override val sectionCardio = "Cardio"
        override val sectionCardioSubtitle = "Entrenamientos de resistencia"
        override val noRoutines = "Sin rutinas"

        override val focusPlanned = "Enfoque Planificado"
        override val viewRecovery = "Ver recuperación"
        override val viewFocus = "Ver enfoque"
        override val recoveryTimeRemaining = "Tiempo restante de recuperación"

        override val muscleRecovered = "Recuperado"
        override val muscleMildRecovery = "Recuperación leve"
        override val muscleRecovering = "En recuperación"
        override val muscleHighFatigue = "Fatiga alta"
        override val muscleRecentlyTrained = "Recién entrenado"

        override val heatMapTitleRecovery = ":: ESTADO DE RECUPERACIÓN"
        override val heatMapTitleFocus = ":: FOCO DE ENTRENAMIENTO PLANIFICADO"
        override val heatMapSubtitleRecovery = "Esquema de fatiga y recuperación muscular"
        override val heatMapSubtitleFocus = "Músculos de tus rutinas (Sin entrenamientos recientes)"
        override val guideFatigued = "Fatigado (<24h)"
        override val guideRecovering = "Recuperando"
        override val guideReady = "Listo"
        override val guideIncluded = "Incluido"
        override val guideNotIncluded = "No incluido"
        override val viewFront = "VISTA FRONTAL"
        override val viewBack = "VISTA TRASERA"
        override val statusDetailTitle = ":: DETALLE DE ESTADO"
        override val statusTrained = "Fatigado"
        override val statusRecovering = "Recuperando"
        override val statusReady = "Listo"
        override val statusPlanned = "Planificado"
        override val statusInactive = "Inactivo"


        override val calendarTitle = "Calendario"
        override val calendarSubtitle = "Tu historial de entrenamientos"
        override val calendarMon = "Lun"
        override val calendarTue = "Mar"
        override val calendarWed = "Mié"
        override val calendarThu = "Jue"
        override val calendarFri = "Vie"
        override val calendarSat = "Sáb"
        override val calendarSun = "Dom"
        override val restDay = "DÍA DE DESCANSO"
        override val recentHistory = "Historial reciente"
        override val statsSets = "Series"
        override val statsRest = "Descanso"
        override val statsMin = "min"
        override val statsSec = "s"

        override val settingsTitle = "Ajustes"
        override val settingsSubtitle = "Administra tus rutinas y preferencias"
        override val strengthRoutinesTitle = "Rutinas de Fuerza"
        override val newButton = "NUEVA"
        override val createStrengthDesc = "Crear Fuerza"
        override val cardioRoutinesTitle = "Rutinas de Cardio"
        override val createCardioDesc = "Crear Cardio"
        override val preferencesTitle = "Preferencias"
        override val profileNameTitle = "Nombre del perfil"
        override val editNameTitle = "Editar nombre"
        override val yourNameLabel = "Tu nombre"
        override val saveButton = "Guardar"
        override val cancelButton = "Cancelar"
        override val muscleFocusViewTitle = "Vista enfoque de músculos"
        override val muscleFocusViewSubtitle = "Mostrar siluetas en tarjetas de ejercicios"
        override val appLanguageTitle = "Idioma de la aplicación"
        override val appLanguageSubtitle = "Selecciona el idioma de la app"
        override val exportRoutinesTitle = "Exportar rutinas"
        override val exportRoutinesSubtitle = "Guardar tus rutinas como archivo JSON"
        override val exportDialogTitle = "Exportar / Rutina de Ejemplo"
        override val exportDialogDesc = "Elige una opción para gestionar o exportar las rutinas:"
        override val exportCurrentTitle = "Exportar rutinas actuales"
        override val exportCurrentSubtitle = "Tus rutinas personalizadas en JSON."
        override val exportAiTitle = "Exportar JSON optimizado para IA"
        override val exportAiSubtitle = "Agrega el JSON a tu chat de IA favorito para que lo edite según tus preferencias."
        override val loadExampleTitle = "Cargar rutina de ejemplo en la app"
        override val loadExampleSubtitle = "Añade la rutina de ejemplo directamente a tu biblioteca local para probarla."
        override val closeButton = "Cerrar"
        override val importRoutinesTitle = "Importar rutinas"
        override val importRoutinesSubtitle = "Cargar rutinas desde archivo JSON"
        override val clearDataTitle = "Borrar todos los datos"
        override val clearDataSubtitle = "Limpiar rutinas e historial"
        override val clearDataDialogDesc = "¿Estás seguro de que quieres restablecer la aplicación? Se perderán todas tus rutinas e historial."
        override val resetButton = "Restablecer"
        override val deleteRoutineTitle = "Eliminar rutina"
        override val deleteCardioRoutineTitle = "Eliminar rutina cardio"
        override val deleteRoutineConfirm = "¿Estás seguro de que quieres eliminar \"%s\"?"


        override val notificationExported = "Rutinas exportadas con éxito"
        override val notificationExampleExported = "JSON de ejemplo exportado con éxito"
        override val notificationImported = "Rutinas importadas con éxito"
        override val notificationExampleLoaded = "Rutinas de ejemplo cargadas en la app"
        override val notificationCleared = "Todos los datos eliminados con éxito"
        override val notificationDeleted = "Rutina eliminada con éxito"
        override val notificationSaved = "Rutina guardada con éxito"
        override val notificationUpdated = "Rutina actualizada con éxito"

        override val selectCardioTitle = "Selecciona Cardio"
        override val selectCardioEmpty = "No tienes rutinas de cardio"
        override val selectCardioSettingsHint = "Ve a Ajustes para crear o importar rutinas de cardio."
        override val cardioIntervalsLabel = "%s INTERVALOS"
        override val phaseWarmup = "Calentamiento"
        override val phaseWork = "Trabajo"
        override val phaseRest = "Descanso"
        override val phaseCooldown = "Enfriamiento"
        override val addSecondsLabel = "+5S"
        override val skipWarmupButton = "SALTAR CALENTAMIENTO"
        override val finishRoutineButton = "FINALIZAR RUTINA"
        override val exitRoutineDialogTitle = "Salir de la rutina"
        override val exitRoutineDialogDesc = "¿Deseas salir de la rutina? Se perderá el progreso actual."
        override val exitButton = "Salir"
        override val finishRoutineDialogTitle = "Finalizar rutina"
        override val finishRoutineDialogDesc = "¿Estás seguro de que quieres finalizar la rutina actual?"
        override val finishButton = "Finalizar"
        override val routineCompletedTitle = "Rutina Completada"
        override val startButton = "VOLVER AL INICIO"

        override val selectStrengthTitle = "Selecciona Fuerza"
        override val selectStrengthEmpty = "No tienes rutinas de fuerza"
        override val selectStrengthSettingsHint = "Ve a Ajustes para crear o importar rutinas de fuerza."
        override val nextExerciseLabel = "SIGUIENTE"
        override val endOfWorkoutLabel = "Fin del entrenamiento"
        override val logSetButton = "REGISTRAR SERIE"
        override val setsCompletedStat = "SERIES COMPLETADAS"
        override val setsPartialStat = "SERIES PARCIALES"
        override val setsSkippedStat = "SERIES OMITIDAS"
        override val setsTotalStat = "TOTAL SERIES"
        override val workoutCompletedTitle = "Entrenamiento Completado"
        override val restTimerTitle = "Descanso"
        override val setLabel = "Serie"
        override val repsLabel = "Repes"
        override val weightLabel = "Peso"
        override val notesLabel = "Notas"
        override val loadingLabel = "Cargando..."

        override val createRoutineTitle = "Nueva Rutina"
        override val editRoutineTitle = "Editar Rutina"
        override val routineNameLabel = "Nombre de la rutina"
        override val routineNamePlaceholder = "Ej. Push Pull Legs, Fuerza..."
        override val routineDescLabel = "Descripción (opcional)"
        override val trainingDaysTitle = "Días de entrenamiento"
        override val addDayButton = "Añadir Día"
        override val deleteDayButton = "Eliminar Día"
        override val dayLabel = "Día %d"
        override val dayNamePlaceholder = "Nombre del día (ej. Empuje)"
        override val addExerciseButton = "Añadir Ejercicio"
        override val deleteExerciseButton = "Eliminar Ejercicio"
        override val exerciseNameLabel = "Nombre del ejercicio"
        override val muscleGroupLabel = "Grupo muscular"
        override val notesPlaceholder = "Notas (ej. enfócate en la excéntrica)"
        override val restSecondsLabel = "Descanso entre series (segundos)"
        override val supersetLabel = "Superserie con el siguiente"
        override val timedExerciseLabel = "Ejercicio con tiempo (ej. Plancha)"
        override val addSetButton = "Añadir Serie"
        override val deleteSetButton = "Eliminar Serie"
        override val targetRepsLabel = "Repes objetivo"
        override val dropSetLabel = "Drop-set"
        override val saveRoutineButton = "Guardar Rutina"

        override val createCardioTitle = "Nueva Rutina de Cardio"
        override val editCardioTitle = "Editar Rutina de Cardio"
        override val intervalsTitle = "Intervalos"
        override val intervalNameLabel = "Nombre del intervalo"
        override val durationLabel = "Duración (segundos)"
        override val intervalTypeLabel = "Tipo de intervalo"
        override val addIntervalButton = "Añadir Intervalo"
        override val deleteIntervalButton = "Eliminar Intervalo"

        override val muscleChest = "Pecho"
        override val muscleBack = "Espalda"
        override val muscleShoulders = "Hombros"
        override val muscleBiceps = "Bíceps"
        override val muscleTriceps = "Tríceps"
        override val muscleQuadriceps = "Cuádriceps"
        override val muscleHamstrings = "Femoral"
        override val muscleGlutes = "Glúteos"
        override val muscleCalves = "Pantorrilla"
        override val muscleAbs = "Abdomen"
        override val muscleForearms = "Antebrazo"

        // Example Routine localizations
        override val exampleStrengthName = "Rutina Híbrida de Fuerza (Ejemplo)"
        override val exampleStrengthDesc = "Rutina diseñada para mostrar superseries, drop-sets y ejercicios con tiempo."
        override val exampleDay1Name = "Día 1: Empuje (Superseries)"
        override val exampleEx1Name = "Press de Banca con Barra"
        override val exampleEx1Notes = "Enfócate en la fase excéntrica lenta. Realizado en superserie con Aperturas."
        override val exampleEx2Name = "Aperturas con Mancuernas"
        override val exampleEx2Notes = "Estiramiento profundo abajo. Parte de la superserie con Press de Banca."
        override val exampleEx3Name = "Press Militar con Mancuernas"
        override val exampleEx3Notes = "Codos ligeramente hacia adelante."
        override val exampleDay2Name = "Día 2: Tirón y Core (Drop-sets y Tiempo)"
        override val exampleEx4Name = "Jalón al Pecho (Drop-set)"
        override val exampleEx4Notes = "El último set incluye una serie descendente (drop-set) inmediata reduciendo un 30% del peso."
        override val exampleEx5Name = "Plancha Abdominal (Con tiempo)"
        override val exampleEx5Notes = "Mantén el core contraído y la cadera alineada. Ejercicio controlado por tiempo."
        override val exampleCardioName = "HIIT Quemagrasas Avanzado (Ejemplo)"
        override val exampleCardioEx1Name = "Trote Suave de Calentamiento"
        override val exampleCardioEx2Name = "Sprint de Alta Intensidad"
        override val exampleCardioEx3Name = "Recuperación Activa (Caminata)"
        override val exampleCardioEx4Name = "Sprint de Alta Intensidad"
        override val exampleCardioEx5Name = "Recuperación Activa (Caminata)"
        override val exampleCardioEx6Name = "Sprint de Alta Intensidad"
        override val exampleCardioEx7Name = "Recuperación Activa (Caminata)"
        override val exampleCardioEx8Name = "Estiramientos y Enfriamiento"
    }

    object English : Strings {
        override val navHome = "Home"
        override val navCalendar = "Calendar"
        override val navSettings = "Settings"

        override val greetingHello = "Hello, %s"
        override val greetingReady = "Ready to workout today?"
        
        override val statStreak = "Streak"
        override val statWeek = "Week"
        override val statTotal = "Total"

        override val sectionStrength = "Strength"
        override val sectionStrengthSubtitle = "Weight training"
        override val sectionCardio = "Cardio"
        override val sectionCardioSubtitle = "Endurance training"
        override val noRoutines = "No routines"

        override val focusPlanned = "Planned Focus"
        override val viewRecovery = "View recovery"
        override val viewFocus = "View focus"
        override val recoveryTimeRemaining = "Remaining recovery time"

        override val muscleRecovered = "Recovered"
        override val muscleMildRecovery = "Mild recovery"
        override val muscleRecovering = "Recovering"
        override val muscleHighFatigue = "High fatigue"
        override val muscleRecentlyTrained = "Recently trained"

        override val heatMapTitleRecovery = ":: RECOVERY STATUS"
        override val heatMapTitleFocus = ":: PLANNED WORKOUT FOCUS"
        override val heatMapSubtitleRecovery = "Muscle fatigue and recovery layout"
        override val heatMapSubtitleFocus = "Muscles in your routines (No recent workouts)"
        override val guideFatigued = "Fatigued (<24h)"
        override val guideRecovering = "Recovering"
        override val guideReady = "Ready"
        override val guideIncluded = "Included"
        override val guideNotIncluded = "Not included"
        override val viewFront = "FRONT VIEW"
        override val viewBack = "BACK VIEW"
        override val statusDetailTitle = ":: STATUS DETAILS"
        override val statusTrained = "Fatigued"
        override val statusRecovering = "Recovering"
        override val statusReady = "Ready"
        override val statusPlanned = "Planned"
        override val statusInactive = "Inactive"


        override val calendarTitle = "Calendar"
        override val calendarSubtitle = "Your workout history"
        override val calendarMon = "Mon"
        override val calendarTue = "Tue"
        override val calendarWed = "Wed"
        override val calendarThu = "Thu"
        override val calendarFri = "Fri"
        override val calendarSat = "Sat"
        override val calendarSun = "Sun"
        override val restDay = "REST DAY"
        override val recentHistory = "Recent history"
        override val statsSets = "Sets"
        override val statsRest = "Rest"
        override val statsMin = "min"
        override val statsSec = "s"

        override val settingsTitle = "Settings"
        override val settingsSubtitle = "Manage your routines and preferences"
        override val strengthRoutinesTitle = "Strength Routines"
        override val newButton = "NEW"
        override val createStrengthDesc = "Create Strength"
        override val cardioRoutinesTitle = "Cardio Routines"
        override val createCardioDesc = "Create Cardio"
        override val preferencesTitle = "Preferences"
        override val profileNameTitle = "Profile name"
        override val editNameTitle = "Edit name"
        override val yourNameLabel = "Your name"
        override val saveButton = "Save"
        override val cancelButton = "Cancel"
        override val muscleFocusViewTitle = "Muscle focus view"
        override val muscleFocusViewSubtitle = "Show silhouettes on exercise cards"
        override val appLanguageTitle = "App language"
        override val appLanguageSubtitle = "Select the app language"
        override val exportRoutinesTitle = "Export routines"
        override val exportRoutinesSubtitle = "Save your routines as a JSON file"
        override val exportDialogTitle = "Export / Example Routine"
        override val exportDialogDesc = "Choose an option to manage or export routines:"
        override val exportCurrentTitle = "Export current routines"
        override val exportCurrentSubtitle = "Your custom routines in JSON."
        override val exportAiTitle = "Export JSON optimized for AI"
        override val exportAiSubtitle = "Add the JSON to your favorite AI chat to edit it according to your preferences."
        override val loadExampleTitle = "Load example routine in the app"
        override val loadExampleSubtitle = "Add the example routine directly to your local library to try it."
        override val closeButton = "Close"
        override val importRoutinesTitle = "Import routines"
        override val importRoutinesSubtitle = "Load routines from JSON file"
        override val clearDataTitle = "Delete all data"
        override val clearDataSubtitle = "Clear routines and history"
        override val clearDataDialogDesc = "Are you sure you want to reset the application? All your routines and history will be lost."
        override val resetButton = "Reset"
        override val deleteRoutineTitle = "Delete routine"
        override val deleteCardioRoutineTitle = "Delete cardio routine"
        override val deleteRoutineConfirm = "Are you sure you want to delete \"%s\"?"


        override val notificationExported = "Routines exported successfully"
        override val notificationExampleExported = "Example JSON exported successfully"
        override val notificationImported = "Routines imported successfully"
        override val notificationExampleLoaded = "Example routines loaded in the app"
        override val notificationCleared = "All data deleted successfully"
        override val notificationDeleted = "Routine deleted successfully"
        override val notificationSaved = "Routine saved successfully"
        override val notificationUpdated = "Routine updated successfully"

        override val selectCardioTitle = "Select Cardio"
        override val selectCardioEmpty = "You have no cardio routines"
        override val selectCardioSettingsHint = "Go to Settings to create or import cardio routines."
        override val cardioIntervalsLabel = "%s INTERVALS"
        override val phaseWarmup = "Warmup"
        override val phaseWork = "Work"
        override val phaseRest = "Rest"
        override val phaseCooldown = "Cooldown"
        override val addSecondsLabel = "+5S"
        override val skipWarmupButton = "SKIP WARMUP"
        override val finishRoutineButton = "FINISH ROUTINE"
        override val exitRoutineDialogTitle = "Exit routine"
        override val exitRoutineDialogDesc = "Do you want to exit the routine? Current progress will be lost."
        override val exitButton = "Exit"
        override val finishRoutineDialogTitle = "Finish routine"
        override val finishRoutineDialogDesc = "Are you sure you want to finish the current routine?"
        override val finishButton = "Finish"
        override val routineCompletedTitle = "Routine Completed"
        override val startButton = "RETURN TO START"

        override val selectStrengthTitle = "Select Strength"
        override val selectStrengthEmpty = "You have no strength routines"
        override val selectStrengthSettingsHint = "Go to Settings to create or import strength routines."
        override val nextExerciseLabel = "NEXT"
        override val endOfWorkoutLabel = "End of workout"
        override val logSetButton = "LOG SET"
        override val setsCompletedStat = "COMPLETED SETS"
        override val setsPartialStat = "PARTIAL SETS"
        override val setsSkippedStat = "SKIPPED SETS"
        override val setsTotalStat = "TOTAL SETS"
        override val workoutCompletedTitle = "Workout Completed"
        override val restTimerTitle = "Rest"
        override val setLabel = "Set"
        override val repsLabel = "Reps"
        override val weightLabel = "Weight"
        override val notesLabel = "Notes"
        override val loadingLabel = "Loading..."

        override val createRoutineTitle = "New Routine"
        override val editRoutineTitle = "Edit Routine"
        override val routineNameLabel = "Routine name"
        override val routineNamePlaceholder = "e.g. Push Pull Legs, Strength..."
        override val routineDescLabel = "Description (optional)"
        override val trainingDaysTitle = "Training days"
        override val addDayButton = "Add Day"
        override val deleteDayButton = "Delete Day"
        override val dayLabel = "Day %d"
        override val dayNamePlaceholder = "Day name (e.g. Push)"
        override val addExerciseButton = "Add Exercise"
        override val deleteExerciseButton = "Delete Exercise"
        override val exerciseNameLabel = "Exercise name"
        override val muscleGroupLabel = "Muscle group"
        override val notesPlaceholder = "Notes (e.g. focus on eccentric)"
        override val restSecondsLabel = "Rest between sets (seconds)"
        override val supersetLabel = "Superset with next"
        override val timedExerciseLabel = "Timed exercise (e.g. Plank)"
        override val addSetButton = "Add Set"
        override val deleteSetButton = "Delete Set"
        override val targetRepsLabel = "Target reps"
        override val dropSetLabel = "Drop-set"
        override val saveRoutineButton = "Save Routine"

        override val createCardioTitle = "New Cardio Routine"
        override val editCardioTitle = "Edit Cardio Routine"
        override val intervalsTitle = "Intervals"
        override val intervalNameLabel = "Interval name"
        override val durationLabel = "Duration (seconds)"
        override val intervalTypeLabel = "Interval type"
        override val addIntervalButton = "Add Interval"
        override val deleteIntervalButton = "Delete Interval"

        override val muscleChest = "Chest"
        override val muscleBack = "Back"
        override val muscleShoulders = "Shoulders"
        override val muscleBiceps = "Biceps"
        override val muscleTriceps = "Triceps"
        override val muscleQuadriceps = "Quadriceps"
        override val muscleHamstrings = "Hamstrings"
        override val muscleGlutes = "Glutes"
        override val muscleCalves = "Calves"
        override val muscleAbs = "Abs"
        override val muscleForearms = "Forearms"

        // Example Routine localizations
        override val exampleStrengthName = "Hybrid Strength Routine (Example)"
        override val exampleStrengthDesc = "Routine designed to showcase supersets, drop-sets and timed exercises."
        override val exampleDay1Name = "Day 1: Push (Supersets)"
        override val exampleEx1Name = "Barbell Bench Press"
        override val exampleEx1Notes = "Focus on the slow eccentric phase. Done in superset with DB Flyes."
        override val exampleEx2Name = "Dumbbell Flyes"
        override val exampleEx2Notes = "Deep stretch at the bottom. Part of superset with Bench Press."
        override val exampleEx3Name = "Dumbbell Overhead Press"
        override val exampleEx3Notes = "Elbows slightly forward."
        override val exampleDay2Name = "Day 2: Pull & Core (Drop-sets & Time)"
        override val exampleEx4Name = "Lat Pulldown (Drop-set)"
        override val exampleEx4Notes = "The last set includes an immediate drop-set reducing the weight by 30%."
        override val exampleEx5Name = "Abdominal Plank (Timed)"
        override val exampleEx5Notes = "Keep core tight and hips aligned. Exercise controlled by duration."
        override val exampleCardioName = "Advanced Fat Burning HIIT (Example)"
        override val exampleCardioEx1Name = "Gentle Warmup Jog"
        override val exampleCardioEx2Name = "High Intensity Sprint"
        override val exampleCardioEx3Name = "Active Recovery (Walk)"
        override val exampleCardioEx4Name = "High Intensity Sprint"
        override val exampleCardioEx5Name = "Active Recovery (Walk)"
        override val exampleCardioEx6Name = "High Intensity Sprint"
        override val exampleCardioEx7Name = "Active Recovery (Walk)"
        override val exampleCardioEx8Name = "Stretching and Cooldown"
    }
}

val LocalStrings = staticCompositionLocalOf<Strings> { Strings.Spanish }
