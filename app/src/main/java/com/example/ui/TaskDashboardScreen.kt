package com.example.ui

import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.FastOutSlowInEasing
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TaskEntity
import com.example.data.Subtask
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TaskDashboardScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.filteredTasks.collectAsStateWithLifecycle()
    val stats by viewModel.taskStats.collectAsStateWithLifecycle()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSortOrder.collectAsStateWithLifecycle()
    val isCardLayout by viewModel.isCardLayout.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isAddTaskOpen by viewModel.isAddTaskSheetOpen.collectAsStateWithLifecycle()
    val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()

    // Focus / Pomodoro Timer States
    val activeFocusTask by viewModel.activeFocusTask.collectAsStateWithLifecycle()
    val focusTimeRemaining by viewModel.focusTimeRemaining.collectAsStateWithLifecycle()
    val focusIsRunning by viewModel.focusIsRunning.collectAsStateWithLifecycle()
    val focusIsWorkMode by viewModel.focusIsWorkMode.collectAsStateWithLifecycle()
    val focusSessionCompletedCount by viewModel.focusSessionCompletedCount.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // Local state for quick adding title
    var quickAddTitle by remember { mutableStateOf("") }
    var currentTab by remember { mutableStateOf(0) }
    var isMetricsExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }
    val selectedTimeFilter by viewModel.selectedTimeFilter.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasksState.collectAsStateWithLifecycle(initialValue = emptyList())

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val backupData = com.example.utils.BackupManager.createBackupString(allTasks)
                if (backupData != null) {
                    context.contentResolver.openOutputStream(uri)?.use { outStream ->
                        outStream.write(backupData.toByteArray(Charsets.UTF_8))
                    }
                    android.widget.Toast.makeText(context, "Copia de seguridad guardada correctamente", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Error al generar la copia de seguridad", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(context, "Error: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val backupData = inputStream?.bufferedReader()?.use { it.readText() }
                if (!backupData.isNullOrBlank()) {
                    viewModel.restoreBackup(
                        backupData = backupData,
                        onSuccess = {
                            android.widget.Toast.makeText(context, "¡Copia de seguridad restaurada con éxito!", android.widget.Toast.LENGTH_LONG).show()
                        },
                        onError = { errorMsg ->
                            android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_LONG).show()
                        }
                    )
                } else {
                    android.widget.Toast.makeText(context, "El archivo está vacío o no es válido", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(context, "Error al abrir el archivo: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val shareBackup: () -> Unit = {
        val tempFile = com.example.utils.BackupManager.prepareBackupFileForShare(context, allTasks)
        if (tempFile != null) {
            try {
                val authority = "${context.packageName}.fileprovider"
                val fileUri = androidx.core.content.FileProvider.getUriForFile(context, authority, tempFile)
                
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, fileUri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Compartir Copia de Seguridad"))
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(context, "Error al compartir: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            android.widget.Toast.makeText(context, "Error al preparar archivo de copia de seguridad", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val categories = listOf("TODAS", "Personal", "Trabajo", "Salud", "Compras", "Ideas", "Estudios")
    val statuses = listOf(
        Triple("TODAS", "Todas", Icons.Default.AllInclusive),
        Triple("PENDIENTES", "Pendientes", Icons.Default.PendingActions),
        Triple("COMPLETADAS", "Completadas", Icons.Default.CheckCircle)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
        topBar = {
            // Clean Minimalism Large Custom Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
            ) {
                // Title Area
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (currentTab) {
                                1 -> "Planificador"
                                2 -> "Estadísticas"
                                3 -> "Ajustes"
                                else -> "Mis tareas"
                            },
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = getCurrentFormattedDate(),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (currentTab == 0 && !isMetricsExpanded) {
                            Spacer(modifier = Modifier.height(6.dp))
                            androidx.compose.material3.Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${stats.percentage}% completado hoy",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (currentTab == 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Expand/Collapse Metrics and Filters Panel
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isMetricsExpanded) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .clickable { isMetricsExpanded = !isMetricsExpanded }
                                    .testTag("toggle_metrics_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMetricsExpanded) Icons.Default.Dashboard else Icons.Outlined.Dashboard,
                                        tint = if (isMetricsExpanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                        contentDescription = if (isMetricsExpanded) "Ocultar panel de métricas" else "Ver panel de métricas",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Panel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMetricsExpanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Layout view style toggle (Cards vs List view)
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .clickable { viewModel.isCardLayout.value = !isCardLayout }
                                    .testTag("toggle_layout_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCardLayout) Icons.Default.GridView else Icons.AutoMirrored.Filled.List,
                                        tint = MaterialTheme.colorScheme.primary,
                                        contentDescription = if (isCardLayout) "Cambiar a formato de lista" else "Cambiar a formato de tarjetas",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isCardLayout) "Tarjetas" else "Lista",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else if (currentTab == 1) {
                        // Fast toggle layout format control inline (Cards vs List view) for Planner
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clickable { viewModel.isCardLayout.value = !isCardLayout }
                                .testTag("toggle_layout_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCardLayout) Icons.Default.GridView else Icons.AutoMirrored.Filled.List,
                                    tint = MaterialTheme.colorScheme.primary,
                                    contentDescription = if (isCardLayout) "Cambiar a formato de lista" else "Cambiar a formato de tarjetas",
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isCardLayout) "Tarjetas" else "Lista",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.setAddTaskSheetOpen(true) },
                // Clean blue styling from design HTML (#D3E3FD background, #001D35 text) in light, primary container in dark
                containerColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFD3E3FD),
                contentColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF001D35),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_task_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Añadir Tarea",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        bottomBar = {
            // High fidelity bottom navigation bar adapting gracefully to dark/light theme
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.height(80.dp),
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == 0) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = "Tareas",
                            tint = if (currentTab == 0) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF21005D)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    label = {
                        Text(
                            "Tareas",
                            fontWeight = if (currentTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (currentTab == 0) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onBackground else Color(0xFF1C1B1F)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 12.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFEADDFF)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == 1) Icons.Default.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = "Calendario",
                            tint = if (currentTab == 1) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF21005D)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    label = {
                        Text(
                            "Calendario",
                            fontWeight = if (currentTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (currentTab == 1) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onBackground else Color(0xFF1C1B1F)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 12.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFEADDFF)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == 2) Icons.Default.BarChart else Icons.Outlined.BarChart,
                            contentDescription = "Estadísticas",
                            tint = if (currentTab == 2) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF21005D)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    label = {
                        Text(
                            "Estadísticas",
                            fontWeight = if (currentTab == 2) FontWeight.Bold else FontWeight.Medium,
                            color = if (currentTab == 2) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onBackground else Color(0xFF1C1B1F)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 11.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFEADDFF)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == 3) Icons.Default.Settings else Icons.Outlined.Settings,
                            contentDescription = "Ajustes",
                            tint = if (currentTab == 3) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF21005D)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    label = {
                        Text(
                            "Ajustes",
                            fontWeight = if (currentTab == 3) FontWeight.Bold else FontWeight.Medium,
                            color = if (currentTab == 3) {
                                if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onBackground else Color(0xFF1C1B1F)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 11.sp
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFEADDFF)
                    )
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (currentTab) {
                0 -> {
                    val countToday = remember(allTasks) {
                        allTasks.count { task ->
                            if (task.dueDate <= 0L || task.isCompleted) false
                            else {
                                val today = Calendar.getInstance()
                                val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                                today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                                        today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
                            }
                        }
                    }
                    val countOverdue = remember(allTasks) {
                        allTasks.count { task ->
                            if (task.dueDate <= 0L || task.isCompleted) false
                            else {
                                val today = Calendar.getInstance()
                                val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                                check.before(today) && !(
                                    today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                                    today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
                                )
                            }
                        }
                    }
                    val countNext7Days = remember(allTasks) {
                        allTasks.count { task ->
                            if (task.dueDate <= 0L || task.isCompleted) false
                            else {
                                val today = Calendar.getInstance()
                                val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                                val diffTime = task.dueDate - System.currentTimeMillis()
                                val sevenDaysMs = 7 * 24 * 60 * 60 * 1000L
                                (today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                                        today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)) ||
                                        (diffTime in 0L..sevenDaysMs)
                            }
                        }
                    }
                    val countUndated = remember(allTasks) {
                        allTasks.count { task ->
                            task.dueDate <= 0L && !task.isCompleted
                        }
                    }

                    // Collapsible Advanced Dashboard Metrics & Filters Panel
                    AnimatedVisibility(
                        visible = isMetricsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            // Progression Dashboard Card (Refitted with Clean Minimalistic soft colors)
                            ProgressionCard(stats = stats, selectedCategory = selectedCategory)

                            Spacer(modifier = Modifier.height(10.dp))

                            // --- VISTAS DE FILTRO RÁPIDO (GRID 2x2) ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TimeFilterCard(
                                        title = "Hoy",
                                        count = countToday,
                                        icon = Icons.Default.CalendarToday,
                                        isSelected = selectedTimeFilter == "HOY",
                                        activeColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            viewModel.selectedTimeFilter.value = if (selectedTimeFilter == "HOY") "TODAS" else "HOY"
                                        }
                                    )

                                    TimeFilterCard(
                                        title = "Vencidas (Urgente)",
                                        count = countOverdue,
                                        icon = Icons.Default.ErrorOutline,
                                        isSelected = selectedTimeFilter == "VENCIDAS",
                                        activeColor = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            viewModel.selectedTimeFilter.value = if (selectedTimeFilter == "VENCIDAS") "TODAS" else "VENCIDAS"
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TimeFilterCard(
                                        title = "Próximos 7 días",
                                        count = countNext7Days,
                                        icon = Icons.Default.DateRange,
                                        isSelected = selectedTimeFilter == "PROXIMOS_7",
                                        activeColor = Color(0xFF4CAF50),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            viewModel.selectedTimeFilter.value = if (selectedTimeFilter == "PROXIMOS_7") "TODAS" else "PROXIMOS_7"
                                        }
                                    )

                                    TimeFilterCard(
                                        title = "Sin fecha",
                                        count = countUndated,
                                        icon = Icons.Default.CalendarViewMonth,
                                        isSelected = selectedTimeFilter == "SIN_FECHA",
                                        activeColor = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            viewModel.selectedTimeFilter.value = if (selectedTimeFilter == "SIN_FECHA") "TODAS" else "SIN_FECHA"
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // Search Bar & Filter Section
                    Spacer(modifier = Modifier.height(12.dp))

                    val searchPadding by animateDpAsState(
                        targetValue = if (isSearchFocused) 12.dp else 16.dp,
                        animationSpec = tween(durationMillis = 200),
                        label = "searchPadding"
                    )

                    val searchBarBgColor by animateColorAsState(
                        targetValue = if (isSearchFocused) {
                            if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceContainerHighest
                            else MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        } else {
                            if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceVariant
                        }
                    )

                    val searchBorderColor by animateColorAsState(
                        targetValue = if (isSearchFocused) MaterialTheme.colorScheme.primary 
                                      else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = tween(durationMillis = 200),
                        label = "searchBorderColor"
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.searchQuery.value = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = searchPadding)
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .focusRequester(focusRequester)
                            .testTag("search_input"),
                        placeholder = { Text("Buscar tareas por título o descripción...") },
                        leadingIcon = { 
                            Icon(
                                Icons.Default.Search, 
                                contentDescription = "Buscar",
                                tint = if (isSearchFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            ) 
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                    Icon(
                                        Icons.Default.Clear, 
                                        contentDescription = "Limpiar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = searchBorderColor,
                            unfocusedBorderColor = searchBorderColor,
                            focusedContainerColor = searchBarBgColor,
                            unfocusedContainerColor = searchBarBgColor,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                    )

                    // Compact active filter tag if the main layout is collapsed
                    if (!isMetricsExpanded && selectedTimeFilter != "TODAS") {
                        val filterLabel = when (selectedTimeFilter) {
                            "HOY" -> "Hoy"
                            "VENCIDAS" -> "Vencidas"
                            "PROXIMOS_7" -> "Próximos 7 días"
                            "SIN_FECHA" -> "Sin fecha"
                            else -> ""
                        }
                        if (filterLabel.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.clickable {
                                        viewModel.selectedTimeFilter.value = "TODAS"
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Filtro: $filterLabel",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Quitar filtro",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Status Filter Chips (Todas, Pendientes, Completadas) - Scrollable to prevent "Completad \n as"
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(statuses) { (statusId, label, icon) ->
                            val isSelected = selectedStatus == statusId
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectedStatusFilter.value = statusId },
                                label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon, 
                                        contentDescription = null, 
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier.testTag("filter_status_$statusId")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Category Horizontal selection styled to look like Clean Minimalism
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isSelected = selectedCategory == category
                            if (isSelected) {
                                Button(
                                    onClick = { viewModel.selectedCategoryFilter.value = category },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("category_chip_$category")
                                ) {
                                    Text(category, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.selectedCategoryFilter.value = category },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("category_chip_$category")
                                ) {
                                    Text(category, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick Add Input Box
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Rápido",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            OutlinedTextField(
                                value = quickAddTitle,
                                onValueChange = { quickAddTitle = it },
                                placeholder = { Text("Añadir tarea rápida...", fontSize = 14.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (quickAddTitle.isNotBlank()) {
                                        val currentCategory = if (selectedCategory == "TODAS") "Personal" else selectedCategory
                                        viewModel.quickAddTodayTask(quickAddTitle.trim(), category = currentCategory)
                                        quickAddTitle = ""
                                        focusManager.clearFocus()
                                    }
                                })
                            )
                            IconButton(
                                onClick = {
                                    if (quickAddTitle.isNotBlank()) {
                                        val currentCategory = if (selectedCategory == "TODAS") "Personal" else selectedCategory
                                        viewModel.quickAddTodayTask(quickAddTitle.trim(), category = currentCategory)
                                        quickAddTitle = ""
                                        focusManager.clearFocus()
                                    }
                                },
                                enabled = quickAddTitle.isNotBlank(),
                                modifier = Modifier.testTag("quick_add_submit")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowCircleUp,
                                    tint = if (quickAddTitle.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    contentDescription = "Enviar"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Task List
                    if (tasks.isEmpty()) {
                        EmptyStateView(
                            hasQuery = searchQuery.isNotEmpty() || selectedCategory != "TODAS" || selectedStatus != "TODAS" || selectedTimeFilter != "TODAS",
                            onClearFilters = {
                                viewModel.searchQuery.value = ""
                                viewModel.selectedCategoryFilter.value = "TODAS"
                                viewModel.selectedStatusFilter.value = "TODAS"
                                viewModel.selectedTimeFilter.value = "TODAS"
                            }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = if (isCardLayout) Arrangement.spacedBy(10.dp) else Arrangement.spacedBy(4.dp)
                        ) {
                            items(tasks, key = { it.id }) { task ->
                                Box(modifier = Modifier.animateItem()) {
                                    TaskListItem(
                                        task = task,
                                        isCardLayout = isCardLayout,
                                        onToggleCompletion = { viewModel.toggleTaskCompletion(task) },
                                        onEditClick = { viewModel.setEditingTask(task) },
                                        onDeleteClick = { viewModel.deleteTask(task) },
                                        onToggleSubtask = { subtaskId -> viewModel.toggleSubtask(task, subtaskId) },
                                        onFocusClick = { viewModel.startFocusSession(task) }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    CalendarPlannerScreen(viewModel = viewModel, modifier = Modifier.weight(1f))
                }
                2 -> {
                    // --- TAB 2: ESTADÍSTICAS ---
                    val allTasks by viewModel.allTasksState.collectAsStateWithLifecycle()
                    StatisticsScreen(
                        tasks = allTasks,
                        completedFocusSessions = focusSessionCompletedCount
                    )
                }
                3 -> {
                    // --- TAB 3: SETTINGS (Ajustes) ---
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "General",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                // Row to delete all completed tasks
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            tasks.filter { it.isCompleted }.forEach {
                                                viewModel.deleteTask(it)
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Limpiar completadas",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Limpiar tareas completadas",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Borrar permanentemente todas las tareas completadas",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                // Format switch
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.isCardLayout.value = !isCardLayout
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isCardLayout) Icons.Default.GridView else Icons.AutoMirrored.Filled.List,
                                        contentDescription = "Formato de visualización",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Formato de visualización",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isCardLayout) "Visualizando en Tarjetas" else "Visualizando en Lista",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Copia de Seguridad",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                
                                Text(
                                    text = "Guarda tus datos localmente en un archivo encriptado para compartirlos o restaurarlos en otro dispositivo de forma segura.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                // Export & Share Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { shareBackup() }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Enviar o compartir copia",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Exportar y Compartir",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Compartir por WhatsApp, correo u otra app",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )

                                // Save locally Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { saveBackupLauncher.launch("mis_tareas_backup_encriptado.json") }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = "Guardar copia en el dispositivo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Guardar en el Dispositivo",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Guardar archivo .json encriptado localmente u Google Drive",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )

                                // Restore Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { importBackupLauncher.launch("application/json") }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "Restaurar copia de seguridad",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Restaurar Copia de Seguridad",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Seleccionar archivo encriptado para restaurar tu base de datos",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "Acerca de",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "App info",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = "Mis Tareas",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Versión: 1.0.0",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Task dialog (Standard custom M3 Dialog with elegant, scrollable components)
        if (isAddTaskOpen) {
            TaskFormDialog(
                titleText = "Nueva Tarea",
                confirmText = "Añadir",
                onDismiss = { viewModel.setAddTaskSheetOpen(false) },
                onSubmit = { title, desc, cat, prio, date, time, reminderOffset, subtasks, isRec, pattern ->
                    viewModel.addTask(title, desc, cat, prio, date, time, reminderOffset, subtasks, isRec, pattern)
                    viewModel.setAddTaskSheetOpen(false)
                }
            )
        }

        // Edit Task dialog
        if (editingTask != null) {
            TaskFormDialog(
                titleText = "Editar Tarea",
                confirmText = "Guardar",
                initialTask = editingTask,
                onDismiss = { viewModel.setEditingTask(null) },
                onSubmit = { title, desc, cat, prio, date, time, reminderOffset, subtasks, isRec, pattern ->
                    editingTask?.let {
                        val updated = it.copy(
                            title = title,
                            description = desc,
                            category = cat,
                            priority = prio,
                            dueDate = date,
                            dueTime = time,
                            reminderOffsetMinutes = reminderOffset,
                            subtasks = subtasks,
                            isRecurring = isRec,
                            recurrencePattern = pattern
                        )
                        viewModel.updateTask(updated)
                    }
                    viewModel.setEditingTask(null)
                }
            )
        }
    }

        // Animated Focus Mode Overlay (Pomodoro Timer)
        AnimatedVisibility(
            visible = activeFocusTask != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            activeFocusTask?.let { task ->
                FocusModeOverlay(
                    task = task,
                    timeRemainingSeconds = focusTimeRemaining,
                    isRunning = focusIsRunning,
                    isWorkMode = focusIsWorkMode,
                    completedSessionsCount = focusSessionCompletedCount,
                    onPlayPauseClick = {
                        if (focusIsRunning) {
                            viewModel.pauseFocusSession()
                        } else {
                            viewModel.resumeFocusSession()
                        }
                    },
                    onResetClick = { viewModel.resetFocusSession() },
                    onSkipClick = { viewModel.switchFocusMode() },
                    onCloseClick = { viewModel.stopFocusSession() },
                    onToggleSubtask = { subtaskId -> viewModel.toggleSubtask(task, subtaskId) }
                )
            }
        }
    }
}

@Composable
fun ProgressionCard(stats: TaskStats, selectedCategory: String) {
    val progressFloat by animateFloatAsState(
        targetValue = stats.percentage / 100f,
        animationSpec = tween(durationMillis = 600),
        label = "progressPercentage"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF6750A4),
                            Color(0xFF8B75C1)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Progreso de Hoy",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (selectedCategory == "TODAS") "Todas las categorías" else "Categoría: $selectedCategory",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = "${stats.percentage}%",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = progressFloat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${stats.completed} de ${stats.total} tareas completadas",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val alpha: Float,
    val rotation: Float,
    val vr: Float
)

@Composable
fun TaskListItem(
    task: TaskEntity,
    isCardLayout: Boolean = true,
    onToggleCompletion: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleSubtask: (subtaskId: String) -> Unit = {},
    onFocusClick: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    var isExpandedSubtasks by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    var confettiParticles by remember { mutableStateOf(emptyList<ConfettiParticle>()) }
    var isJustCompletedAnimation by remember { mutableStateOf(false) }
    var triggerCount by remember { mutableStateOf(0) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            isJustCompletedAnimation = true
            try {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } catch (e: Exception) {
                // Ignore haptic feedback errors on unsupported environments
            }
            val rand = java.util.Random()
            var currentParticles = List(25) { idx ->
                val angle = rand.nextFloat() * 2f * Math.PI.toFloat()
                val speed = 2f + rand.nextFloat() * 7f
                ConfettiParticle(
                    id = idx,
                    x = 0f,
                    y = 0f,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 3f,
                    color = listOf(
                        Color(0xFFFFC107), // Gold
                        Color(0xFFE91E63), // Pink
                        Color(0xFF00BCD4), // Cyan
                        Color(0xFF4CAF50), // Green
                        Color(0xFFFF5722), // Orange
                        Color(0xFF9C27B0), // Purple
                        Color(0xFFEADDFF)  // Lavender
                    )[rand.nextInt(7)],
                    size = 10f + rand.nextFloat() * 14f,
                    alpha = 1f,
                    rotation = rand.nextFloat() * 360f,
                    vr = -6f + rand.nextFloat() * 12f
                )
            }
            confettiParticles = currentParticles

            val gravity = 0.35f
            while (currentParticles.any { it.alpha > 0.05f }) {
                kotlinx.coroutines.delay(16)
                currentParticles = currentParticles.map { p ->
                    p.copy(
                        x = p.x + p.vx,
                        y = p.y + p.vy,
                        vy = p.vy + gravity,
                        vx = p.vx * 0.98f,
                        alpha = (p.alpha - 0.025f).coerceAtLeast(0f),
                        rotation = p.rotation + p.vr
                    )
                }
                confettiParticles = currentParticles
            }
            confettiParticles = emptyList()
            isJustCompletedAnimation = false
        }
    }

    val rewardingTransitionProgress by animateFloatAsState(
        targetValue = if (task.isCompleted && isJustCompletedAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "rewarding_transition"
    )

    val triggerConfetti = {
        triggerCount++
        onToggleCompletion()
    }
    
    // Styling from Clean Minimalism
    val opacity = if (task.isCompleted) 0.6f else 1f

    val textColor = if (task.isCompleted) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val textDecoration = if (task.isCompleted) {
        TextDecoration.LineThrough
    } else {
        TextDecoration.None
    }

    // Set colors based on priority
    val (priorityBg, priorityText) = when (task.priority) {
        "ALTA" -> if (isDark) Color(0xFF8C1D18) to Color(0xFFF9DEDC) else Color(0xFFFFDADA) to Color(0xFFB3261E)
        "BAJA" -> if (isDark) Color(0xFF004F58) to Color(0xFFC2F0FC) else Color(0xFFD6F5FF) to Color(0xFF00687A)
        else -> if (isDark) Color(0xFF623B00) to Color(0xFFFFDDB3) else Color(0xFFFFF0D4) to Color(0xFF8A5100) // MEDIA
    }

    // Map Category to icon of Clean Minimalism
    val categoryIcon = when (task.category.lowercase(Locale.ROOT)) {
        "trabajo" -> Icons.Outlined.WorkOutline
        "personal" -> Icons.Outlined.PersonOutline
        "salud" -> Icons.Outlined.FavoriteBorder
        "compras" -> Icons.Outlined.ShoppingCart
        "ideas" -> Icons.Outlined.Lightbulb
        "estudios" -> Icons.Outlined.School
        else -> Icons.Outlined.Assignment
    }

    if (isCardLayout) {
        // --- TARJETA RE-DESIGN (Individual Card style layout) ---
        val cardBg = if (task.isCompleted) {
            if (isDark) Color(0xFF1F1D23) else Color(0xFFF3F3F3)
        } else {
            if (isDark) Color(0xFF2A2830) else Color(0xFFF7F2FA)
        }

        val cardBorder = if (task.isCompleted) {
            null
        } else {
            androidx.compose.foundation.BorderStroke(
                1.dp, 
                if (isDark) Color(0xFF49454F) else Color(0xFFE7E0EC)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_item_${task.id}")
                .clip(RoundedCornerShape(24.dp))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(24.dp),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Celebration reward background color sweep overlay
                    if (rewardingTransitionProgress > 0f && rewardingTransitionProgress < 0.99f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF4CAF50).copy(alpha = 0.22f * (1f - rewardingTransitionProgress)),
                                            Color(0xFFFFC107).copy(alpha = 0.22f * (1f - rewardingTransitionProgress)),
                                            Color(0xFF9C27B0).copy(alpha = 0.22f * (1f - rewardingTransitionProgress))
                                        )
                                    )
                                )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Done check selector circle representing HTML custom aesthetics
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (task.isCompleted) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (!task.isCompleted) {
                                            triggerConfetti()
                                        } else {
                                            onToggleCompletion()
                                        }
                                    }
                                    .then(
                                        if (!task.isCompleted) {
                                            Modifier.background(
                                                Color.Transparent
                                            ).then(
                                                // simple border ring
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        } else Modifier
                                    )
                                    .testTag("task_checkbox_click_${task.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (task.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Completada",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Confetti overlay inside the alignment wrapper
                            if (confettiParticles.isNotEmpty()) {
                                Canvas(modifier = Modifier.size(250.dp)) {
                                    confettiParticles.forEach { p ->
                                        rotate(p.rotation, pivot = androidx.compose.ui.geometry.Offset(p.x, p.y)) {
                                            drawRoundRect(
                                                color = p.color.copy(alpha = p.alpha),
                                                topLeft = androidx.compose.ui.geometry.Offset(p.x - p.size / 2, p.y - p.size / 2),
                                                size = androidx.compose.ui.geometry.Size(p.size, p.size),
                                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        // Task details
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = task.title,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp,
                                    color = textColor,
                                    textDecoration = textDecoration,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                // Priority Tiny Badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(priorityBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = task.priority,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = priorityText
                                    )
                                }
                            }

                            if (task.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = task.description,
                                    fontSize = 13.sp,
                                    color = if (task.isCompleted) textColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = textDecoration,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Due Time & Due Date indicators
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Fecha de entrega",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = getFormattedDueDate(task.dueDate),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )

                                if (task.dueTime.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = "Hora",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = task.dueTime,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }

                                // Alarm offset info badge
                                val reminderText = when (task.reminderOffsetMinutes) {
                                    0 -> "Al momento"
                                    5 -> "5m antes"
                                    10 -> "10m antes"
                                    30 -> "30m antes"
                                    60 -> "1h antes"
                                    120 -> "2h antes"
                                    1440 -> "1d antes"
                                    else -> null
                                }
                                if (reminderText != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Alerta",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = reminderText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }

                                if (task.isRecurring) {
                                    val patternLabel = when (task.recurrencePattern) {
                                        "DAILY" -> "Diario"
                                        "WEEKLY" -> "Semanal"
                                        "MONTHLY" -> "Mensual"
                                        else -> "Repetir"
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = "Recurrente",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = patternLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            if (task.subtasks.isNotEmpty()) {
                                val completedCount = task.subtasks.count { it.isCompleted }
                                val totalCount = task.subtasks.size
                                val progress = completedCount.toFloat() / totalCount

                                Spacer(modifier = Modifier.height(8.dp))

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isExpandedSubtasks = !isExpandedSubtasks },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (isExpandedSubtasks) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Expandir subtareas",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Pasos: $completedCount de $totalCount (${(progress * 100).toInt()}%)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    )

                                    AnimatedVisibility(
                                        visible = isExpandedSubtasks,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .padding(top = 8.dp, start = 8.dp)
                                                .fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            task.subtasks.forEach { sub ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onToggleSubtask(sub.id) },
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (sub.isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                                                else Color.Transparent
                                                            )
                                                            .then(
                                                                if (!sub.isCompleted) {
                                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
                                                                } else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (sub.isCompleted) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Completado",
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.size(10.dp)
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    Text(
                                                        text = sub.title,
                                                        fontSize = 12.sp,
                                                        color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Category decorative icon + Edit/Delete actions in tidy Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Category icon inside soft background
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = "Categoría",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(28.dp)
                                    .padding(4.dp)
                            )

                            if (!task.isCompleted) {
                                IconButton(
                                    onClick = onFocusClick,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("task_focus_${task.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Iniciar Enfoque",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("task_edit_${task.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("task_delete_${task.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // --- LIST FORMAT DESIGN (Flat, minimal, elegant list layout style) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_item_list_${task.id}")
                .clip(RoundedCornerShape(12.dp))
        ) {
            if (rewardingTransitionProgress > 0f && rewardingTransitionProgress < 0.99f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF4CAF50).copy(alpha = 0.18f * (1f - rewardingTransitionProgress)),
                                    Color(0xFFFFC107).copy(alpha = 0.18f * (1f - rewardingTransitionProgress)),
                                    Color(0xFF9C27B0).copy(alpha = 0.18f * (1f - rewardingTransitionProgress))
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Task check ring
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (task.isCompleted) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable {
                                    if (!task.isCompleted) {
                                        triggerConfetti()
                                    } else {
                                        onToggleCompletion()
                                    }
                                }
                                .then(
                                    if (!task.isCompleted) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    } else Modifier
                                )
                                .testTag("task_checkbox_click_${task.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completada",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Confetti overlay
                        if (confettiParticles.isNotEmpty()) {
                            Canvas(modifier = Modifier.size(200.dp)) {
                                confettiParticles.forEach { p ->
                                    rotate(p.rotation, pivot = androidx.compose.ui.geometry.Offset(p.x, p.y)) {
                                        drawRoundRect(
                                            color = p.color.copy(alpha = p.alpha),
                                            topLeft = androidx.compose.ui.geometry.Offset(p.x - p.size / 2, p.y - p.size / 2),
                                            size = androidx.compose.ui.geometry.Size(p.size, p.size),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Compact Title + Category Indicator
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = task.title,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = textColor,
                                textDecoration = textDecoration,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            // Priority dot indicator
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(priorityText)
                            )

                            // Compact Category tag
                            Text(
                                text = task.category,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                        }

                        // Secondary text with description & due date
                        val secondaryText = buildString {
                            if (task.description.isNotBlank()) {
                                append(task.description)
                            }
                            val formattedDate = getFormattedDueDate(task.dueDate)
                            if (formattedDate.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(formattedDate)
                            }
                            if (task.dueTime.isNotBlank()) {
                                append(" @ ${task.dueTime}")
                            }
                            val reminderText = when (task.reminderOffsetMinutes) {
                                0 -> "Al momento"
                                5 -> "5m antes"
                                10 -> "10m antes"
                                30 -> "30m antes"
                                60 -> "1h antes"
                                120 -> "2h antes"
                                1440 -> "1d antes"
                                else -> null
                            }
                            if (reminderText != null) {
                                if (isNotEmpty()) append(" • 🔔 ")
                                append(reminderText)
                            }
                            if (task.subtasks.isNotEmpty()) {
                                val completed = task.subtasks.count { it.isCompleted }
                                if (isNotEmpty()) append(" • 📋 $completed/${task.subtasks.size}")
                            }
                            if (task.isRecurring) {
                                val patternLabel = when (task.recurrencePattern) {
                                    "DAILY" -> "Diario"
                                    "WEEKLY" -> "Semanal"
                                    "MONTHLY" -> "Mensual"
                                    else -> "Hábito"
                                }
                                if (isNotEmpty()) append(" • 🔁 $patternLabel")
                            }
                        }

                        if (secondaryText.isNotBlank()) {
                            Text(
                                text = secondaryText,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = textDecoration,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        if (task.subtasks.isNotEmpty()) {
                            val completed = task.subtasks.count { it.isCompleted }
                            val pct = completed.toFloat() / task.subtasks.size
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(1.dp)),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Action buttons inline
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!task.isCompleted) {
                            IconButton(
                                onClick = onFocusClick,
                                modifier = Modifier.size(32.dp).testTag("task_focus_list_${task.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Iniciar Enfoque",
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Elegant high contrast simple line separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }
        }
    }
}


@Composable
fun EmptyStateView(hasQuery: Boolean, onClearFilters: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.8f)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (hasQuery) Icons.Default.SearchOff else Icons.AutoMirrored.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                modifier = Modifier.size(84.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (hasQuery) "Sin resultados" else "¡Todo al día!",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasQuery) "Prueba cambiando las palabras clave o limpia los filtros de búsqueda."
                else "No tienes tareas registradas. Comienza agregando una tarea rápida o presiona el botón '+' abajo.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (hasQuery) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onClearFilters) {
                    Text("Limpiar filtros")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskFormDialog(
    titleText: String,
    confirmText: String,
    initialTask: TaskEntity? = null,
    onDismiss: () -> Unit,
    onSubmit: (title: String, desc: String, category: String, priority: String, dueDate: Long, dueTime: String, reminderOffsetMinutes: Int, subtasks: List<Subtask>, isRecurring: Boolean, recurrencePattern: String) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var category by remember { mutableStateOf(initialTask?.category ?: "Personal") }
    var priority by remember { mutableStateOf(initialTask?.priority ?: "MEDIA") }
    var calendarState by remember { mutableStateOf(if (initialTask != null && initialTask.dueDate > 0L) initialTask.dueDate else System.currentTimeMillis()) }
    var hasDueDate by remember { mutableStateOf(initialTask == null || initialTask.dueDate > 0L) }
    var dueTime by remember { mutableStateOf(initialTask?.dueTime ?: "") }
    var reminderOffsetMinutes by remember { mutableStateOf(initialTask?.reminderOffsetMinutes ?: 0) }
    var isReminderMenuExpanded by remember { mutableStateOf(false) }
    var subtasks by remember { mutableStateOf(initialTask?.subtasks ?: emptyList()) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(initialTask?.isRecurring ?: false) }
    var recurrencePattern by remember { mutableStateOf(initialTask?.recurrencePattern ?: "DAILY") }

    val context = LocalContext.current
    var titleError by remember { mutableStateOf(false) }

    val categories = listOf("Personal", "Trabajo", "Salud", "Compras", "Ideas", "Estudios")
    val priorities = listOf("BAJA", "MEDIA", "ALTA")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = titleText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Title field
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (it.isNotBlank()) titleError = false
                    },
                    label = { Text("Título *") },
                    isError = titleError,
                    supportingText = { if (titleError) Text("El título es obligatorio") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_title_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 3
                )

                // Priority Row
                Column {
                    Text("Prioridad", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        priorities.forEach { prio ->
                            val isSelected = priority == prio
                            val color = when (prio) {
                                "ALTA" -> MaterialTheme.colorScheme.error
                                "MEDIA" -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.secondary
                            }
                            Button(
                                onClick = { priority = prio },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) color else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("priority_btn_$prio")
                            ) {
                                Text(prio, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Category Chips Selector
                Column {
                    Text("Categoría", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = category == cat
                            InputChip(
                                selected = isSelected,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                shape = RoundedCornerShape(8.dp),
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("dialog_category_chip_$cat")
                            )
                        }
                    }
                }

                // Toggle defining custom due date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = null,
                            tint = if (hasDueDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Definir fecha de vencimiento",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = hasDueDate,
                        onCheckedChange = { hasDueDate = it },
                        modifier = Modifier.testTag("has_due_date_switch")
                    )
                }

                AnimatedVisibility(
                    visible = hasDueDate,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    // Due Date & Time Picker Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Date Card Picker
                        Card(
                            onClick = {
                                showDatePickerDialog(context, calendarState) { selectedTime ->
                                    calendarState = selectedTime
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("birth_date_picker"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = "Fecha", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(getFormattedDueDate(calendarState), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        // Time Card Picker
                        Card(
                            onClick = {
                                showTimePickerDialog(context, dueTime) { selectedTimeStr ->
                                    dueTime = selectedTimeStr
                                }
                            },
                            modifier = Modifier
                                .weight(1.5f, fill = false)
                                .testTag("time_picker"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = "Hora", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = dueTime.ifEmpty { "Definir hora" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (dueTime.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar hora",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { dueTime = "" },
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Recordatorio / Alerta selector
                val reminderOptions = listOf(
                    Pair(0, "A la hora de la tarea"),
                    Pair(5, "5 minutos antes"),
                    Pair(10, "10 minutos antes"),
                    Pair(30, "30 minutos antes"),
                    Pair(60, "1 hora antes"),
                    Pair(120, "2 horas antes"),
                    Pair(1440, "1 día antes")
                )
                val selectedOptionText = reminderOptions.firstOrNull { it.first == reminderOffsetMinutes }?.second ?: "A la hora de la tarea"

                Column {
                    Text(
                        text = "Configurar Alerta",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Card(
                            onClick = { isReminderMenuExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_time_picker"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Alerta",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedOptionText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Expandir opciones",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isReminderMenuExpanded,
                            onDismissRequest = { isReminderMenuExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            reminderOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.second) },
                                    onClick = {
                                        reminderOffsetMinutes = option.first
                                        isReminderMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Tarea Recurrente (Hábitos)
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Repetir",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Tarea Recurrente (Hábito)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Se reprogramará automáticamente al completarse",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Switch(
                            checked = isRecurring,
                            onCheckedChange = { isRecurring = it }
                        )
                    }

                    AnimatedVisibility(visible = isRecurring) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                text = "Frecuencia de repetición",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val patterns = listOf(
                                    Triple("DAILY", "Diario", Icons.Default.Today),
                                    Triple("WEEKLY", "Semanal", Icons.Default.DateRange),
                                    Triple("MONTHLY", "Mensual", Icons.Default.CalendarMonth)
                                )
                                patterns.forEach { (pCode, pLabel, pIcon) ->
                                    val isPatternSelected = recurrencePattern == pCode
                                    FilterChip(
                                        selected = isPatternSelected,
                                        onClick = { recurrencePattern = pCode },
                                        label = { Text(pLabel, fontSize = 12.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = pIcon,
                                                contentDescription = pLabel,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Checklist / Subtareas Section
                Column {
                    Text(
                        text = "Subtareas / Pasos (${subtasks.count { it.isCompleted }}/${subtasks.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskTitle,
                            onValueChange = { newSubtaskTitle = it },
                            placeholder = { Text("Ej. Paso de la tarea...", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        IconButton(
                            onClick = {
                                if (newSubtaskTitle.isNotBlank()) {
                                    val newSubtask = Subtask(
                                        id = UUID.randomUUID().toString(),
                                        title = newSubtaskTitle.trim(),
                                        isCompleted = false
                                    )
                                    subtasks = subtasks + newSubtask
                                    newSubtaskTitle = ""
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar subtarea")
                        }
                    }

                    if (subtasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                subtasks.forEachIndexed { index, sub ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = sub.isCompleted,
                                                onCheckedChange = { isChecked ->
                                                    subtasks = subtasks.toMutableList().apply {
                                                        this[index] = sub.copy(isCompleted = isChecked)
                                                    }
                                                }
                                            )
                                            Text(
                                                text = sub.title,
                                                fontSize = 13.sp,
                                                color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                textDecoration = if (sub.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                subtasks = subtasks.filterIndexed { idx, _ -> idx != index }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Eliminar paso",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                    titleError = true
                            } else {
                                onSubmit(
                                    title.trim(),
                                    description.trim(),
                                    category,
                                    priority,
                                    if (hasDueDate) calendarState else 0L,
                                    if (hasDueDate) dueTime else "",
                                    reminderOffsetMinutes,
                                    subtasks,
                                    isRecurring,
                                    recurrencePattern
                                )
                            }
                        },
                        modifier = Modifier.testTag("dialog_submit_button")
                    ) {
                        Text(confirmText)
                    }
                }
            }
        }
    }
}

// Dialog Launchers
private fun showDatePickerDialog(context: Context, currentTime: Long, onDateSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val resultCalendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            onDateSelected(resultCalendar.timeInMillis)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun showTimePickerDialog(context: Context, currentTimeStr: String, onTimeSelected: (String) -> Unit) {
    val calendar = Calendar.getInstance()
    if (currentTimeStr.isNotEmpty()) {
        try {
            val parts = currentTimeStr.split(":")
            calendar.set(Calendar.HOUR_OF_DAY, parts[0].toInt())
            calendar.set(Calendar.MINUTE, parts[1].toInt())
        } catch (_: Exception) { }
    }
    TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val formatted = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
            onTimeSelected(formatted)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    ).show()
}

private fun getCurrentFormattedDate(): String {
    val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es"))
    return sdf.format(Date()).replaceFirstChar { it.uppercase() }
}

private fun getFormattedDueDate(time: Long): String {
    if (time <= 0L) return "Sin fecha"
    val today = Calendar.getInstance()
    val check = Calendar.getInstance().apply { timeInMillis = time }

    return if (today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
    ) {
        "Hoy"
    } else {
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        if (tomorrow.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
            tomorrow.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
        ) {
            "Mañana"
        } else {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            sdf.format(Date(time))
        }
    }
}

@Composable
fun FocusModeOverlay(
    task: TaskEntity,
    timeRemainingSeconds: Int,
    isRunning: Boolean,
    isWorkMode: Boolean,
    completedSessionsCount: Int,
    onPlayPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onSkipClick: () -> Unit,
    onCloseClick: () -> Unit,
    onToggleSubtask: (subtaskId: String) -> Unit
) {
    // Elegant Deep Dark/Purple Concentration Space Gradient Background
    val gradientBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0D0B14),
            Color(0xFF161224),
            Color(0xFF0F0B18)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Focus session indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) Color(0xFF4CAF50) else Color(0xFFFF9800))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isWorkMode) "MODO DE ENFOQUE (Tú puedes!)" else "TIEMPO DE DESCANSO (Relájate)",
                        color = if (isWorkMode) Color(0xFFD0BCFF) else Color(0xFFC2F0FC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                // Close focus screen Button
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.08f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Salir de Modo Enfoque",
                        tint = Color.White
                    )
                }
            }

            // Central Ring and Countdown
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1.2f)
            ) {
                val totalDuration = if (isWorkMode) 25 * 60 else 5 * 60
                val progressFraction = if (totalDuration > 0) timeRemainingSeconds.toFloat() / totalDuration else 0f
                val animatedProgress by animateFloatAsState(
                    targetValue = progressFraction,
                    animationSpec = tween(durationMillis = 500),
                    label = "timer_progress"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(260.dp)
                ) {
                    // Soft pulsing background glow
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        if (isWorkMode) Color(0xFFD0BCFF).copy(alpha = 0.08f) else Color(0xFFC2F0FC).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Minimal Track
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.size(220.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        strokeWidth = 6.dp
                    )

                    // Progress Ring
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(220.dp),
                        color = if (isWorkMode) Color(0xFFD292FF) else Color(0xFF4ECCF5),
                        strokeWidth = 6.dp
                    )

                    // Time display & session label
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val minutes = timeRemainingSeconds / 60
                        val seconds = timeRemainingSeconds % 60
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds),
                            color = Color.White,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isWorkMode) "Sesión #${completedSessionsCount + 1}" else "Descanso",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Task info & active subtasks block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = task.title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = task.description,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable subtask checklist inside focus session
                if (task.subtasks.isNotEmpty()) {
                    Text(
                        text = "PASOS DE LA TAREA",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.03f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(task.subtasks) { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleSubtask(sub.id) }
                                    .padding(vertical = 4.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (sub.isCompleted) Color(0xFFD0BCFF)
                                            else Color.Transparent
                                        )
                                        .border(
                                            1.5.dp,
                                            if (sub.isCompleted) Color.Transparent else Color.White.copy(alpha = 0.4f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sub.isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Completado",
                                            tint = Color(0xFF0D0B14),
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = sub.title,
                                    fontSize = 13.sp,
                                    color = if (sub.isCompleted) Color.White.copy(alpha = 0.4f) else Color.White,
                                    textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Lower Control Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset/Restart Timer Button
                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier
                        .size(50.dp)
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reiniciar temporizador",
                        tint = Color.White
                    )
                }

                // Primary Play/Pause Floating concentration pill
                Button(
                    onClick = onPlayPauseClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWorkMode) Color(0xFFD0BCFF) else Color(0xFFC2F0FC),
                        contentColor = Color(0xFF161224)
                    ),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    modifier = Modifier.height(56.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Pausar" else "Iniciar"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRunning) "Pausar" else "Iniciar",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                // Skip Season Button
                IconButton(
                    onClick = onSkipClick,
                    modifier = Modifier
                        .size(50.dp)
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Siguiente bloque",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

private fun getDayOfWeekIndex(timestamp: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timestamp
    val day = cal.get(Calendar.DAY_OF_WEEK)
    return when (day) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
}

private fun getTodayOfWeekIndex(): Int {
    val cal = Calendar.getInstance()
    val day = cal.get(Calendar.DAY_OF_WEEK)
    return when (day) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
}

@Composable
fun CalendarPlannerScreen(
    viewModel: com.example.ui.TaskViewModel,
    modifier: Modifier = Modifier
) {
    val allTasks by viewModel.allTasksState.collectAsStateWithLifecycle(initialValue = emptyList())
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    // View selector: Month view (true) or Week view (false)
    var isMonthPage by remember { mutableStateOf(true) }
    
    // Day Selection State
    val selectedDate = remember { mutableStateOf(Calendar.getInstance()) }
    
    // Page focus (tracking Month / Week currently scrolling)
    var currentMonthPage by remember { mutableStateOf(Calendar.getInstance()) }
    var currentWeekPage by remember { mutableStateOf(Calendar.getInstance()) }
    
    // Moving task (for scheduling drag & drop action)
    var movingTask by remember { mutableStateOf<TaskEntity?>(null) }

    fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun isToday(cal: Calendar): Boolean {
        val today = Calendar.getInstance()
        return isSameDay(cal, today)
    }

    // Days representation in Month Planner (preloaded)
    val monthCells = remember(currentMonthPage) {
        val calendar = currentMonthPage.clone() as Calendar
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        // Adjust Sunday = 1 to Monday start
        var firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 2
        if (firstDayOfWeek < 0) firstDayOfWeek += 7
        
        calendar.add(Calendar.DAY_OF_MONTH, -firstDayOfWeek)
        val result = mutableListOf<Calendar>()
        for (i in 0 until 42) {
            result.add(calendar.clone() as Calendar)
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        result
    }

    // Days representation in Week Planner
    val weekDays = remember(currentWeekPage) {
        val calendar = currentWeekPage.clone() as Calendar
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val diffToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else 2 - dayOfWeek
        calendar.add(Calendar.DAY_OF_MONTH, diffToMonday)
        val result = mutableListOf<Calendar>()
        for (i in 0 until 7) {
            result.add(calendar.clone() as Calendar)
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        result
    }

    // Filter tasks for the selected day
    val selectedDayTasks = remember(allTasks, selectedDate.value) {
        allTasks.filter { task ->
            val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
            isSameDay(selectedDate.value, check)
        }
    }
    
    val activeTasksCount = remember(selectedDayTasks) {
        selectedDayTasks.count { !it.isCompleted }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp)
    ) {
        // 1. Selector Segment Toolbar (Semanal vs Mensual)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { isMonthPage = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMonthPage) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (isMonthPage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vista Mensual", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                
                Button(
                    onClick = { isMonthPage = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isMonthPage) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (!isMonthPage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.ViewWeek, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vista Semanal", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Navigation bar for Month/Week & Header title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dateLabel = if (isMonthPage) {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale("es"))
                sdf.format(currentMonthPage.time).replaceFirstChar { it.uppercase() }
            } else {
                val firstDay = weekDays.first()
                val lastDay = weekDays.last()
                val sdf = SimpleDateFormat("d 'de' MMMM", Locale("es"))
                "Del ${firstDay.get(Calendar.DAY_OF_MONTH)} al ${sdf.format(lastDay.time)}"
            }

            Text(
                text = dateLabel,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        if (isMonthPage) {
                            val next = currentMonthPage.clone() as Calendar
                            next.add(Calendar.MONTH, -1)
                            currentMonthPage = next
                        } else {
                            val next = currentWeekPage.clone() as Calendar
                            next.add(Calendar.DAY_OF_YEAR, -7)
                            currentWeekPage = next
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowLeft,
                        contentDescription = "Anterior",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (isMonthPage) {
                            val next = currentMonthPage.clone() as Calendar
                            next.add(Calendar.MONTH, 1)
                            currentMonthPage = next
                        } else {
                            val next = currentWeekPage.clone() as Calendar
                            next.add(Calendar.DAY_OF_YEAR, 7)
                            currentWeekPage = next
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = "Siguiente",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 3. Move/Replanning Active Info Banner
        if (movingTask != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Modo Re-planificación",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Estás moviendo '${movingTask?.title}'. Toca cualquier día en el calendario para reprogramarla.",
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    IconButton(
                        onClick = { movingTask = null },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancelar",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 4. Rendering interactive grid/bars
        if (isMonthPage) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        val daysShort = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
                        daysShort.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    val wCount = monthCells.size / 7
                    for (w in 0 until wCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (d in 0 until 7) {
                                val cellCal = monthCells[w * 7 + d]
                                val isSelected = isSameDay(cellCal, selectedDate.value)
                                val isToday = isToday(cellCal)
                                val isCurMonth = cellCal.get(Calendar.MONTH) == currentMonthPage.get(Calendar.MONTH)

                                val dayTasks = allTasks.filter { task ->
                                    val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                                    isSameDay(cellCal, check)
                                }
                                val actTasks = dayTasks.filter { !it.isCompleted }
                                val actCount = actTasks.size

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                isToday -> MaterialTheme.colorScheme.surfaceVariant
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = when {
                                                movingTask != null -> 1.5.dp
                                                isSelected -> 2.dp
                                                else -> 0.dp
                                            },
                                            color = when {
                                                movingTask != null -> if (isDark) Color(0xFFFFB300) else Color(0xFFF57C00)
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                else -> Color.Transparent
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (movingTask != null) {
                                                val target = cellCal.timeInMillis
                                                val updated = movingTask!!.copy(dueDate = target)
                                                viewModel.updateTask(updated)
                                                selectedDate.value = cellCal.clone() as Calendar
                                                movingTask = null
                                                try {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                } catch (_: Exception) {}
                                            } else {
                                                selectedDate.value = cellCal.clone() as Calendar
                                                if (!isCurMonth) {
                                                    currentMonthPage = cellCal.clone() as Calendar
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = cellCal.get(Calendar.DAY_OF_MONTH).toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                isToday -> MaterialTheme.colorScheme.primary
                                                isCurMonth -> MaterialTheme.colorScheme.onSurface
                                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                            }
                                        )

                                        if (actCount > 0) {
                                            val badgeColor = when {
                                                actCount in 1..2 -> Color(0xFF4CAF50)
                                                actCount == 3 -> Color(0xFFFFB300)
                                                else -> Color(0xFFE53935)
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(badgeColor, CircleShape)
                                            )
                                        }
                                    }

                                    if (actCount >= 4) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp),
                                            contentAlignment = Alignment.TopEnd
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = "Sobrecargado",
                                                tint = Color(0xFFE53935),
                                                modifier = Modifier.size(9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            WeekViewPlanner(
                weekDays = weekDays,
                selectedDate = selectedDate,
                allTasks = allTasks,
                movingTask = movingTask,
                onDaySelected = { selectedDate.value = it },
                onMoveTask = { target ->
                    val updated = movingTask!!.copy(dueDate = target.timeInMillis)
                    viewModel.updateTask(updated)
                    selectedDate.value = target.clone() as Calendar
                    movingTask = null
                    try {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } catch (_: Exception) {}
                },
                isDark = isDark
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Workload Analysis Indicator Warning Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    activeTasksCount == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    activeTasksCount in 1..2 -> Color(0xFF4CAF50).copy(alpha = 0.08f)
                    activeTasksCount == 3 -> Color(0xFFFFB300).copy(alpha = 0.08f)
                    else -> Color(0xFFE53935).copy(alpha = 0.08f)
                }
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                when {
                    activeTasksCount == 0 -> MaterialTheme.colorScheme.outlineVariant
                    activeTasksCount in 1..2 -> Color(0xFF4CAF50).copy(alpha = 0.25f)
                    activeTasksCount == 3 -> Color(0xFFFFB300).copy(alpha = 0.25f)
                    else -> Color(0xFFE53935).copy(alpha = 0.25f)
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when {
                    activeTasksCount == 0 -> Icons.Default.DoneAll
                    activeTasksCount in 1..2 -> Icons.Default.TaskAlt
                    activeTasksCount == 3 -> Icons.Default.TrendingUp
                    else -> Icons.Default.Warning
                }
                
                val statusColor = when {
                    activeTasksCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                    activeTasksCount in 1..2 -> Color(0xFF4CAF50)
                    activeTasksCount == 3 -> Color(0xFFFFB300)
                    else -> Color(0xFFE53935)
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(32.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    val formattedSelected = remember(selectedDate.value) {
                        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es"))
                        sdf.format(selectedDate.value.time).replaceFirstChar { it.uppercase() }
                    }
                    Text(
                        text = formattedSelected,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    val infoText = when {
                        activeTasksCount == 0 -> "¡Día libre de pendientes! Excelente día para relajarte o re-planificar otras actividades."
                        activeTasksCount in 1..2 -> "Carga de actividades saludable. Tu día está equilibrado perfectamente."
                        activeTasksCount == 3 -> "Día moderadamente ocupado. Mantén la concentración para cumplir tus objetivos."
                        else -> "¡Sobrecarga de trabajo! Tienes muchas tareas para hoy. Considera usar el botón 'Mover' abajo para equilibrar tu agenda."
                    }
                    Text(
                        text = infoText,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6. Selected day tasks title
        Text(
            text = "Tareas del día",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )

        // 7. Render dynamic daily list
        if (selectedDayTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Día limpio",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sin tareas para este día",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedDayTasks.forEach { task ->
                    PlannerTaskItem(
                        task = task,
                        onToggleCompletion = { viewModel.toggleTaskCompletion(task) },
                        onMoveClick = { movingTask = task },
                        onEditClick = { viewModel.setEditingTask(task) },
                        onDeleteClick = { viewModel.deleteTask(task) },
                        isMoving = movingTask?.id == task.id
                    )
                }
            }
        }
    }
}

@Composable
fun WeekViewPlanner(
    weekDays: List<Calendar>,
    selectedDate: MutableState<Calendar>,
    allTasks: List<TaskEntity>,
    movingTask: TaskEntity?,
    onDaySelected: (Calendar) -> Unit,
    onMoveTask: (Calendar) -> Unit,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val daysOfWeekShort = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
        weekDays.forEachIndexed { index, dayCal ->
            val isSelected = dayCal.get(Calendar.YEAR) == selectedDate.value.get(Calendar.YEAR) &&
                    dayCal.get(Calendar.DAY_OF_YEAR) == selectedDate.value.get(Calendar.DAY_OF_YEAR)
            val isToday = dayCal.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR) &&
                    dayCal.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            
            val dayTasks = allTasks.filter { task ->
                val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                dayCal.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                        dayCal.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
            }
            val activeTasks = dayTasks.filter { !it.isCompleted }
            val workloadCount = activeTasks.size

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            isToday -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                    .border(
                        width = when {
                            movingTask != null -> 1.5.dp
                            isSelected -> 2.dp
                            else -> 1.dp
                        },
                        color = when {
                            movingTask != null -> if (isDark) Color(0xFFFFB300) else Color(0xFFF57C00)
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (movingTask != null) {
                            onMoveTask(dayCal)
                        } else {
                            onDaySelected(dayCal)
                        }
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = daysOfWeekShort[index],
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dayCal.get(Calendar.DAY_OF_MONTH).toString(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    
                    Spacer(modifier = Modifier.height(6.dp))

                    if (workloadCount > 0) {
                        val workloadColor = when {
                            workloadCount in 1..2 -> Color(0xFF4CAF50)
                            workloadCount == 3 -> Color(0xFFFFB300)
                            else -> Color(0xFFE53935)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(workloadColor.copy(alpha = 0.15f))
                                .border(1.dp, workloadColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (workloadCount >= 4) "⚠️" else workloadCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = workloadColor
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.05f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "0",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlannerTaskItem(
    task: TaskEntity,
    onToggleCompletion: () -> Unit,
    onMoveClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    isMoving: Boolean = false
) {
    val checkColor = when (task.priority) {
        "ALTA" -> Color(0xFFE53935)
        "MEDIA" -> Color(0xFFFFB300)
        "BAJA" -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMoving) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        border = if (isMoving) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleCompletion,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else checkColor,
                    contentDescription = "Completar tarea"
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.category,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(checkColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.priority,
                            fontSize = 10.sp,
                            color = checkColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    if (task.dueTime.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(10.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = task.dueTime,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onMoveClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = "Mover de día / Re-planificar",
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        contentDescription = "Editar",
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        tint = MaterialTheme.colorScheme.error,
                        contentDescription = "Eliminar",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatisticsScreen(
    tasks: List<TaskEntity>,
    completedFocusSessions: Int
) {
    val completedTasks = tasks.filter { it.isCompleted }
    val totalTasks = tasks.size
    val completionRate = if (totalTasks > 0) (completedTasks.size.toFloat() / totalTasks * 100).toInt() else 0

    // Compute achievements
    // 1. Días más activos
    val weekdayCounts = IntArray(7) { 0 }
    completedTasks.forEach { task ->
        val dayIdx = getDayOfWeekIndex(task.dueDate)
        weekdayCounts[dayIdx]++
    }
    
    // 2. Categories distribution mapping
    val categoryCounts = completedTasks.groupBy { it.category }
        .mapValues { it.value.size }

    val categoryColors = mapOf(
        "Personal" to Color(0xFF2196F3),  // Beautiful soft Blue
        "Trabajo" to Color(0xFF9C27B0),   // Purple
        "Salud" to Color(0xFF4CAF50),     // Green
        "Compras" to Color(0xFFFF9800),   // Orange/Amber
        "Ideas" to Color(0xFFE91E63),     // Pink
        "Estudios" to Color(0xFF3F51B5)   // Indigo
    )

    // Additional categories dynamic color fallback
    val finalCategoryColors = categoryCounts.keys.associateWith { cat ->
        categoryColors[cat] ?: Color(0xFF9E9E9E)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // SUMMARY METRICS HIGHLIGHT ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Metric card 1: Completion
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completadas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${completedTasks.size}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tareas Hechas",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Metric card 2: Productivity rate
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = "Rendimiento",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$completionRate%",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tasa de Éxito",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Metric card 3: Pomodoro Sessions
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Sesiones Pomodoro",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$completedFocusSessions",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pomodoros",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // BAR CHART SCREEN CARD: SEMANAL ACTIVITY
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Calendario",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Actividad Semanal",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Tareas completadas distribuidas por día de la semana",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                if (completedTasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Comienza a completar tus tareas para ver las barras.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    WeeklyBarChart(
                        weekdayCounts = weekdayCounts,
                        todayIndex = getTodayOfWeekIndex()
                    )
                }
            }
        }

        // PIE CHART: CATEGORY TIME CONSUMING
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PieChart,
                        contentDescription = "Distribución de categorías",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Distribución por Categorías",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Reflejo de qué campos están acaparando más productividad",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                if (categoryCounts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay datos suficientes por el momento.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    CategoryPieChart(
                        categoryCounts = categoryCounts,
                        colors = finalCategoryColors
                    )
                }
            }
        }

        // GAMIFICATION / BADGES SECTION
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Logros",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Logros y Trofeos",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Badge 1: Starter
                BadgeItem(
                    title = "Iniciación de Hábitos",
                    desc = "Completa tu primera tarea",
                    isUnlocked = completedTasks.isNotEmpty(),
                    icon = Icons.Default.Flag,
                    unlockedColor = Color(0xFF4CAF50)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Badge 2: Steel focus
                BadgeItem(
                    title = "Enfoque de Acero",
                    desc = "Completa al menos 1 sesión de Pomodoro",
                    isUnlocked = completedFocusSessions > 0,
                    icon = Icons.Default.LocalFireDepartment,
                    unlockedColor = Color(0xFFFF5722)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Badge 3: Overlord
                BadgeItem(
                    title = "Máxima Eficiencia",
                    desc = "Alcanza una tasa de éxito mayor al 70%",
                    isUnlocked = completionRate >= 70 && totalTasks >= 3,
                    icon = Icons.Default.Bolt,
                    unlockedColor = Color(0xFFFFCC00)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun BadgeItem(
    title: String,
    desc: String,
    isUnlocked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    unlockedColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isUnlocked) unlockedColor.copy(alpha = 0.08f) 
                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
            )
            .border(
                width = 1.dp,
                color = if (isUnlocked) unlockedColor.copy(alpha = 0.2f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (isUnlocked) unlockedColor.copy(alpha = 0.15f)
                    else Color.Gray.copy(alpha = 0.12f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isUnlocked) unlockedColor else Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text = desc,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isUnlocked) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Desbloqueado",
                tint = unlockedColor,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Bloqueado",
                tint = Color.Gray.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun WeeklyBarChart(
    weekdayCounts: IntArray,
    todayIndex: Int
) {
    val maxCount = maxOf(weekdayCounts.maxOrNull() ?: 1, 1).toFloat()
    
    val daysLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        weekdayCounts.forEachIndexed { idx, count ->
            val fraction = count.toFloat() / maxCount
            val barHeightFraction by animateFloatAsState(
                targetValue = if (fraction > 0f) fraction else 0.05f, 
                animationSpec = tween(500),
                label = "bar_height"
            )
            val isToday = idx == todayIndex

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                // Number label on top
                AnimatedVisibility(visible = count > 0) {
                    Text(
                        text = "$count",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                // Rounded Bar
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.8f) // reserve space for text
                        .fillMaxWidth(0.45f) // bar thickness
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isToday) {
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primaryContainer
                                    )
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                    )
                                }
                            )
                        )
                        .fillMaxHeight(barHeightFraction)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Weekday label
                Text(
                    text = daysLabels[idx],
                    fontSize = 11.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CategoryPieChart(
    categoryCounts: Map<String, Int>,
    colors: Map<String, Color>
) {
    val total = categoryCounts.values.sum().toFloat()
    if (total == 0f) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No hay suficientes datos completados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Doughnut / Pie canvas
        Canvas(
            modifier = Modifier
                .size(140.dp)
                .padding(8.dp)
        ) {
            var startAngle = -90f
            categoryCounts.forEach { (cat, count) ->
                val sweepAngle = (count.toFloat() / total) * 360f
                val color = colors[cat] ?: Color.Gray
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
                )
                startAngle += sweepAngle
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Legend list
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            categoryCounts.forEach { (cat, count) ->
                val pct = ((count.toFloat() / total) * 100).toInt()
                val color = colors[cat] ?: Color.Gray
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = cat,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$pct% ($count)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TimeFilterCard(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val baseBgColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
    
    val containerColor = if (isSelected) {
        activeColor.copy(alpha = if (isDark) 0.25f else 0.12f)
    } else {
        baseBgColor
    }

    val contentColor = if (isSelected) {
        if (isDark) activeColor else activeColor.copy(alpha = 0.9f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val borderColor = if (isSelected) activeColor else Color.Transparent

    Card(
        modifier = modifier
            .height(58.dp)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) borderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Circular count indicator badge
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) {
                        if (isDark) Color.Black else Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
