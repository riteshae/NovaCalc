package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.CalcMode
import com.example.data.FeedbackHelper
import com.example.ui.screens.DateTimeScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.ProgrammerScreen
import com.example.ui.screens.StandardScientificScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.sheets.ConstantsSheet
import com.example.ui.sheets.HistorySheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.theme.SlateCalcTheme
import com.example.ui.viewmodel.CalculatorViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: CalculatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            SlateCalcTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor
            ) {
                SlateCalcApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlateCalcApp(viewModel: CalculatorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedbackHelper = remember(context) { FeedbackHelper(context) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val history by viewModel.historyEntries.collectAsStateWithLifecycle()
    val historyQuery by viewModel.historyQuery.collectAsStateWithLifecycle()
    val constants by viewModel.userConstants.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showHistory by remember { mutableStateOf(false) }
    var showConstants by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // Pending SAF export payload
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("File saved offline") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not save file") }
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { json ->
                if (!json.isNullOrBlank()) {
                    viewModel.importHistoryJson(json)
                }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not read file") }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary modes returns cleanly to Standard mode
    BackHandler(enabled = uiState.activeMode != CalcMode.STANDARD) {
        viewModel.selectMode(CalcMode.STANDARD)
    }

    val triggerExport: (String, String) -> Unit = { filename, content ->
        pendingExportContent = content
        createDocLauncher.launch(filename)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• ${uiState.activeMode.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showConstants = true },
                            modifier = Modifier.testTag("open_constants_btn")
                        ) {
                            Icon(
                                Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.cd_open_constants)
                            )
                        }
                        IconButton(
                            onClick = { showHistory = true },
                            modifier = Modifier.testTag("open_history_btn")
                        ) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = stringResource(R.string.cd_open_history)
                            )
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("open_settings_btn")
                        ) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_open_settings)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        CalcMode.entries.forEach { mode ->
                            NavigationRailItem(
                                selected = uiState.activeMode == mode,
                                onClick = { viewModel.selectMode(mode) },
                                icon = { Icon(modeIcon(mode), contentDescription = mode.label) },
                                label = { Text(mode.shortLabel) },
                                modifier = Modifier.testTag("nav_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (!useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CalcMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.activeMode == mode,
                                    onClick = { viewModel.selectMode(mode) },
                                    leadingIcon = {
                                        Icon(
                                            modeIcon(mode),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(mode.shortLabel, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (uiState.activeMode) {
                            CalcMode.STANDARD, CalcMode.SCIENTIFIC -> StandardScientificScreen(
                                uiState = uiState,
                                prefs = prefs,
                                constants = constants,
                                feedbackHelper = feedbackHelper,
                                onExpressionChange = viewModel::onExpressionFieldChange,
                                onInsertToken = viewModel::insertToken,
                                onSmartParen = viewModel::insertSmartParenthesis,
                                onToggleSign = viewModel::toggleSign,
                                onBackspace = viewModel::backspace,
                                onClearAll = viewModel::clearAll,
                                onEvaluate = viewModel::evaluateCurrent,
                                onPaste = viewModel::pasteExpression,
                                onCopyFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onAngleModeChange = viewModel::setAngleMode,
                                onToggleSecond = viewModel::toggleSecondShift,
                                onMemoryClear = viewModel::memoryClear,
                                onMemoryRecall = viewModel::memoryRecall,
                                onMemoryAdd = viewModel::memoryAdd,
                                onMemorySub = viewModel::memorySubtract,
                                onMemoryStore = viewModel::memoryStore
                            )
                            CalcMode.PROGRAMMER -> ProgrammerScreen(
                                uiState = uiState,
                                prefs = prefs,
                                feedbackHelper = feedbackHelper,
                                onBaseChange = viewModel::setProgrammerBase,
                                onWordSizeChange = viewModel::setWordSize,
                                onDigit = viewModel::onProgrammerDigit,
                                onBackspace = viewModel::onProgrammerBackspace,
                                onClear = viewModel::onProgrammerClear,
                                onBinaryOp = viewModel::onProgrammerBinaryOp,
                                onNot = viewModel::onProgrammerNot,
                                onEquals = viewModel::onProgrammerEquals,
                                onToggleBit = viewModel::toggleProgrammerBit
                            )
                            CalcMode.DATE_TIME -> DateTimeScreen()
                            CalcMode.CONVERTER -> UnitConverterScreen(prefs = prefs)
                            CalcMode.FINANCE -> FinanceScreen(
                                prefs = prefs,
                                onExportCsv = triggerExport
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        HistorySheet(
            entries = history,
            searchQuery = historyQuery,
            onSearchChange = viewModel::setHistoryQuery,
            onReuse = viewModel::reuseHistoryEntry,
            onTogglePin = viewModel::togglePin,
            onDelete = viewModel::deleteHistory,
            onClearAll = viewModel::clearAllHistory,
            onExportJson = {
                scope.launch { triggerExport("slatecalc_history.json", viewModel.getExportJson()) }
            },
            onExportCsv = {
                scope.launch { triggerExport("slatecalc_history.csv", viewModel.getExportCsv()) }
            },
            onImportJson = {
                openDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = { showHistory = false }
        )
    }

    if (showConstants) {
        ConstantsSheet(
            constants = constants,
            onSave = viewModel::saveConstant,
            onDelete = viewModel::deleteConstant,
            onInsert = { name -> viewModel.insertToken(name, false) },
            onDismiss = { showConstants = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            prefs = prefs,
            onThemeModeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColor,
            onFormatStyleChange = viewModel::setNumberFormatStyle,
            onPrecisionChange = viewModel::setDecimalPrecision,
            onLivePreviewChange = viewModel::setShowLivePreview,
            onHapticsChange = viewModel::setHapticsEnabled,
            onSoundChange = viewModel::setSoundEnabled,
            onDismiss = { showSettings = false }
        )
    }
}

private fun modeIcon(mode: CalcMode): ImageVector = when (mode) {
    CalcMode.STANDARD -> Icons.Outlined.Calculate
    CalcMode.SCIENTIFIC -> Icons.Outlined.Functions
    CalcMode.PROGRAMMER -> Icons.Outlined.Code
    CalcMode.DATE_TIME -> Icons.Outlined.CalendarMonth
    CalcMode.CONVERTER -> Icons.Outlined.SwapHoriz
    CalcMode.FINANCE -> Icons.Outlined.AccountBalanceWallet
}
