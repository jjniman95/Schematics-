package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.InteractionMode
import com.example.model.SignalType
import com.example.render.SchematicTypefaces
import com.example.ui.components.AddHandNoteDialog
import com.example.ui.components.AddSignalDialog
import com.example.ui.components.BlueprintCanvasView
import com.example.ui.components.BlueprintSettingsPanel
import com.example.ui.components.ElementInspectorPanel
import com.example.ui.components.ExportBlueprintDialog
import com.example.ui.components.ModeSwitcherBar
import com.example.ui.components.PlatformsAndCalloutSection
import com.example.ui.components.SignalPalettesSection
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.viewmodel.SchematicViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class MobileToolTab(val label: String, val icon: ImageVector) {
    SIGNALS("Signals", Icons.Filled.Traffic),
    TRACKS("Tracks", Icons.Filled.Route),
    INSPECT("Inspect", Icons.Filled.Build),
    SETTINGS("Title", Icons.Filled.Settings)
}

private enum class ExportFormat(val ext: String, val mime: String) {
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg"),
    SVG("svg", "image/svg+xml")
}

@Composable
fun SlrSchematicScreen(
    viewModel: SchematicViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val typefaces = remember(context) { SchematicTypefaces.load(context) }

    var activeTab by remember { mutableStateOf(MobileToolTab.SIGNALS) }
    var pendingSignalForModal by remember { mutableStateOf<SignalType?>(null) }
    var showHandNoteDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    LaunchedEffect(isFullscreen) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, view)
        if (isFullscreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val activity = context.findActivity()
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(activity.window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = viewModel.generatePngBytes(typefaces)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    }
                    viewModel.showToast("High-Res PNG Blueprint saved")
                } catch (e: Exception) {
                    viewModel.showToast("Failed to save PNG: ${e.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val saveJpgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = viewModel.generateJpgBytes(typefaces)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    }
                    viewModel.showToast("High-Res JPG Blueprint saved")
                } catch (e: Exception) {
                    viewModel.showToast("Failed to save JPG: ${e.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val saveSvgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val svg = viewModel.generateSvgString()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(svg.toByteArray(Charsets.UTF_8)) }
                    }
                    viewModel.showToast("Vector SVG Schematic saved")
                } catch (e: Exception) {
                    viewModel.showToast("Failed to save SVG: ${e.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    val openImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        viewModel.showToast("Could not read selected image file")
                    } else {
                        val storageDir = File(context.filesDir, "imported_images")
                        viewModel.importImageBytes(bytes, storageDir)
                    }
                } catch (e: Exception) {
                    viewModel.showToast("Failed to open image: ${e.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    fun launchShare(format: ExportFormat) {
        scope.launch {
            try {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, viewModel.sanitizedExportFilename(format.ext))
                val bytes = when (format) {
                    ExportFormat.PNG -> viewModel.generatePngBytes(typefaces)
                    ExportFormat.JPG -> viewModel.generateJpgBytes(typefaces)
                    ExportFormat.SVG -> viewModel.generateSvgString().toByteArray(Charsets.UTF_8)
                }
                withContext(Dispatchers.IO) { file.writeBytes(bytes) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share SLR Schematic"))
            } catch (e: Exception) {
                viewModel.showToast("Share failed: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    if (isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate950)
        ) {
            BlueprintCanvasView(
                schematic = uiState.schematic,
                selectedTarget = uiState.selectedTarget,
                interactionMode = uiState.interactionMode,
                onSelectTarget = viewModel::selectTarget,
                onCycleSignalAspect = viewModel::cycleSignalAspect,
                onMoveTarget = viewModel::moveTargetBy,
                onCommitMove = viewModel::commitMove,
                onStartAnnotation = viewModel::startAnnotation,
                onUpdateAnnotation = viewModel::updateAnnotation,
                onFinishAnnotation = viewModel::finishAnnotation,
                onDeleteSelected = viewModel::deleteSelected,
                onEditSelected = {
                    isFullscreen = false
                    activeTab = MobileToolTab.INSPECT
                },
                drawTool = uiState.drawTool,
                drawColorHex = uiState.drawColorHex,
                onSelectDrawTool = viewModel::setDrawTool,
                onSelectDrawColor = viewModel::setDrawColor,
                onUndoAnnotation = viewModel::undoLastAnnotation,
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                isFullscreen = true,
                onToggleFullscreen = { isFullscreen = false },
                onSelectInteractionMode = viewModel::setInteractionMode
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Slate950)) {
            val isExpanded = maxWidth >= 900.dp

        Scaffold(
            containerColor = Slate950,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                SlrTopHeaderBar(
                    isCompact = !isExpanded,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onOpenPng = { openImageLauncher.launch(arrayOf("image/png", "image/jpeg")) },
                    onOpenExport = { showExportDialog = true }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = Slate900,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MobileToolTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == MobileToolTab.INSPECT && uiState.selectedTarget != null) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = EmeraldAccent)
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, fontSize = 10.sp, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = SkyBlue,
                                    indicatorColor = ElectricBlue,
                                    unselectedIconColor = Slate400,
                                    unselectedTextColor = Slate400
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isExpanded) {
                // 3-Column Tablet / Foldable CAD Workspace
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .width(310.dp)
                            .fillMaxHeight()
                            .background(Slate900)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "1. CAD INTERACTION MODE",
                                color = Slate400,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            ModeSwitcherBar(
                                currentMode = uiState.interactionMode,
                                onModeSelected = viewModel::setInteractionMode
                            )
                        }

                        SignalPalettesSection(
                            onSignalSelected = { pendingSignalForModal = it }
                        )

                        PlatformsAndCalloutSection(
                            drawTool = uiState.drawTool,
                            drawColorHex = uiState.drawColorHex,
                            showAnnotations = uiState.schematic.showAnnotations,
                            onAddElement = viewModel::addElement,
                            onOpenAddHandNote = { showHandNoteDialog = true },
                            onAddQuickArrow = { ang -> viewModel.addDirectionArrow(angle = ang) },
                            onDrawToolSelected = viewModel::setDrawTool,
                            onDrawColorSelected = viewModel::setDrawColor,
                            onToggleAnnotations = { viewModel.setDisplayToggles(showAnnotations = it) },
                            onUndoAnnotation = viewModel::undoLastAnnotation,
                            onClearAnnotations = viewModel::clearAnnotations
                        )
                    }

                    VerticalDivider(color = Slate800)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Slate950)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ModeHintBanner(uiState.interactionMode)
                        Spacer(Modifier.height(10.dp))
                        BlueprintCanvasView(
                            schematic = uiState.schematic,
                            selectedTarget = uiState.selectedTarget,
                            interactionMode = uiState.interactionMode,
                            onSelectTarget = viewModel::selectTarget,
                            onCycleSignalAspect = viewModel::cycleSignalAspect,
                            onMoveTarget = viewModel::moveTargetBy,
                            onCommitMove = viewModel::commitMove,
                            onStartAnnotation = viewModel::startAnnotation,
                            onUpdateAnnotation = viewModel::updateAnnotation,
                            onFinishAnnotation = viewModel::finishAnnotation,
                            onDeleteSelected = viewModel::deleteSelected,
                            drawTool = uiState.drawTool,
                            drawColorHex = uiState.drawColorHex,
                            onSelectDrawTool = viewModel::setDrawTool,
                            onSelectDrawColor = viewModel::setDrawColor,
                            onUndoAnnotation = viewModel::undoLastAnnotation,
                            canUndo = uiState.canUndo,
                            canRedo = uiState.canRedo,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            isFullscreen = false,
                            onToggleFullscreen = { isFullscreen = true }
                        )
                    }

                    VerticalDivider(color = Slate800)

                    Column(
                        modifier = Modifier
                            .width(275.dp)
                            .fillMaxHeight()
                            .background(Slate900)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BlueprintSettingsPanel(
                            schematic = uiState.schematic,
                            onHeaderChanged = { title, subtitle, drawingNo, downLabel, upLabel ->
                                viewModel.updateHeader(
                                    title = title,
                                    subtitle = subtitle,
                                    drawingNo = drawingNo,
                                    downLineLabel = downLabel,
                                    upLineLabel = upLabel
                                )
                            },
                            onTogglesChanged = { main, sleepers, hide, legend ->
                                viewModel.setDisplayToggles(
                                    showMainTracks = main,
                                    showSleepers = sleepers,
                                    hideShortCodes = hide,
                                    showLegend = legend
                                )
                            },
                            onOpenPng = { openImageLauncher.launch(arrayOf("image/png", "image/jpeg")) },
                            onUpdateBackdrop = viewModel::updateBackdropSettings,
                            onCommitHistory = viewModel::commitMove,
                            onClearAllToBlank = viewModel::clearAllToBlank
                        )
                        ElementInspectorPanel(
                            schematic = uiState.schematic,
                            selectedTarget = uiState.selectedTarget,
                            onUpdateSignal = viewModel::updateSignal,
                            onUpdateElement = viewModel::updateElement,
                            onDeleteSelected = viewModel::deleteSelected,
                            onCommitHistory = viewModel::commitMove
                        )
                    }
                }
            } else {
                // Compact / Mobile Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate950)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModeSwitcherBar(
                            currentMode = uiState.interactionMode,
                            onModeSelected = viewModel::setInteractionMode
                        )
                        ModeHintBanner(uiState.interactionMode)
                        BlueprintCanvasView(
                            schematic = uiState.schematic,
                            selectedTarget = uiState.selectedTarget,
                            interactionMode = uiState.interactionMode,
                            onSelectTarget = viewModel::selectTarget,
                            onCycleSignalAspect = viewModel::cycleSignalAspect,
                            onMoveTarget = viewModel::moveTargetBy,
                            onCommitMove = viewModel::commitMove,
                            onStartAnnotation = viewModel::startAnnotation,
                            onUpdateAnnotation = viewModel::updateAnnotation,
                            onFinishAnnotation = viewModel::finishAnnotation,
                            onDeleteSelected = viewModel::deleteSelected,
                            onEditSelected = { activeTab = MobileToolTab.INSPECT },
                            drawTool = uiState.drawTool,
                            drawColorHex = uiState.drawColorHex,
                            onSelectDrawTool = viewModel::setDrawTool,
                            onSelectDrawColor = viewModel::setDrawColor,
                            onUndoAnnotation = viewModel::undoLastAnnotation,
                            canUndo = uiState.canUndo,
                            canRedo = uiState.canRedo,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            isFullscreen = false,
                            onToggleFullscreen = { isFullscreen = true }
                        )
                    }

                    HorizontalDivider(color = Slate800)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Slate900)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            MobileToolTab.SIGNALS -> {
                                SignalPalettesSection(
                                    onSignalSelected = { pendingSignalForModal = it }
                                )
                            }
                            MobileToolTab.TRACKS -> {
                                PlatformsAndCalloutSection(
                                    drawTool = uiState.drawTool,
                                    drawColorHex = uiState.drawColorHex,
                                    showAnnotations = uiState.schematic.showAnnotations,
                                    onAddElement = viewModel::addElement,
                                    onOpenAddHandNote = { showHandNoteDialog = true },
                                    onAddQuickArrow = { ang -> viewModel.addDirectionArrow(angle = ang) },
                                    onDrawToolSelected = viewModel::setDrawTool,
                                    onDrawColorSelected = viewModel::setDrawColor,
                                    onToggleAnnotations = { viewModel.setDisplayToggles(showAnnotations = it) },
                                    onUndoAnnotation = viewModel::undoLastAnnotation,
                                    onClearAnnotations = viewModel::clearAnnotations
                                )
                            }
                            MobileToolTab.INSPECT -> {
                                ElementInspectorPanel(
                                    schematic = uiState.schematic,
                                    selectedTarget = uiState.selectedTarget,
                                    onUpdateSignal = viewModel::updateSignal,
                                    onUpdateElement = viewModel::updateElement,
                                    onDeleteSelected = viewModel::deleteSelected,
                                    onCommitHistory = viewModel::commitMove
                                )
                            }
                            MobileToolTab.SETTINGS -> {
                                BlueprintSettingsPanel(
                                    schematic = uiState.schematic,
                                    onHeaderChanged = { title, subtitle, drawingNo, downLabel, upLabel ->
                                        viewModel.updateHeader(
                                            title = title,
                                            subtitle = subtitle,
                                            drawingNo = drawingNo,
                                            downLineLabel = downLabel,
                                            upLineLabel = upLabel
                                        )
                                    },
                                    onTogglesChanged = { main, sleepers, hide, legend ->
                                        viewModel.setDisplayToggles(
                                            showMainTracks = main,
                                            showSleepers = sleepers,
                                            hideShortCodes = hide,
                                            showLegend = legend
                                        )
                                    },
                                    onOpenPng = { openImageLauncher.launch(arrayOf("image/png", "image/jpeg")) },
                                    onUpdateBackdrop = viewModel::updateBackdropSettings,
                                    onCommitHistory = viewModel::commitMove,
                                    onClearAllToBlank = viewModel::clearAllToBlank
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    pendingSignalForModal?.let { sigType ->
        AddSignalDialog(
            signalType = sigType,
            onDismiss = { pendingSignalForModal = null },
            onConfirm = { number, track, facing, note, placement, customName ->
                viewModel.addSignal(sigType, number, track, facing, note, placement, customName)
                pendingSignalForModal = null
            }
        )
    }

    if (showHandNoteDialog) {
        AddHandNoteDialog(
            onDismiss = { showHandNoteDialog = false },
            onConfirm = { text, style, colorHex, fontSize ->
                viewModel.addHandNote(text, style, colorHex, fontSize)
                showHandNoteDialog = false
            }
        )
    }

    if (showExportDialog) {
        ExportBlueprintDialog(
            drawingNo = uiState.schematic.drawingNo,
            onSavePng = { savePngLauncher.launch(viewModel.sanitizedExportFilename("png")) },
            onSaveJpg = { saveJpgLauncher.launch(viewModel.sanitizedExportFilename("jpg")) },
            onSaveSvg = { saveSvgLauncher.launch(viewModel.sanitizedExportFilename("svg")) },
            onSharePng = { launchShare(ExportFormat.PNG) },
            onShareJpg = { launchShare(ExportFormat.JPG) },
            onShareSvg = { launchShare(ExportFormat.SVG) },
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun SlrTopHeaderBar(
    isCompact: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenPng: () -> Unit,
    onOpenExport: () -> Unit
) {
    Surface(
        color = Slate900,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(ElectricBlue, IndigoAccent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("SLR", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column {
                        Text(
                            text = if (isCompact) "SLR Schematic CAD" else "Sri Lanka Railways — Schematic CAD",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Color-Light & Semaphore CAD",
                            color = Slate400,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.size(48.dp).testTag("undo_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) Color.White else Slate400.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (!isCompact) {
                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier.size(48.dp).testTag("redo_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) Color.White else Slate400.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenPng,
                        modifier = Modifier.size(48.dp).testTag("open_png_btn")
                    ) {
                        Icon(
                            Icons.Filled.UploadFile,
                            contentDescription = "Upload PNG or JPG",
                            tint = SkyBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenExport,
                        color = ElectricBlue,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("open_export_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = "Export", tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("Export", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            HorizontalDivider(color = Slate800)
        }
    }
}

@Composable
private fun ModeHintBanner(mode: InteractionMode) {
    val (dotColor, hintText) = when (mode) {
        InteractionMode.SELECT -> EmeraldAccent to "Select / Move: Tap any signal, track, note, or arrow to edit or drag anywhere."
        InteractionMode.ASPECT -> AmberGold to "Test Aspect: Tap any signal to cycle lights or pull semaphore arms to 45° Clear."
        InteractionMode.DRAW -> SkyBlue to "Hand Callout: Drag on the blueprint to sketch freehand notes, arrows, or ovals."
    }
    Surface(
        color = Slate900,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Slate800),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = hintText,
                color = Slate300,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
