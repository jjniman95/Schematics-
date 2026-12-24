package com.example.viewmodel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import com.example.model.AnnotationItem
import com.example.model.DOWN_Y
import com.example.model.DrawTool
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.InkColorOption
import com.example.model.InteractionMode
import com.example.model.LabelStyle
import com.example.model.Point2D
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SelectedTarget
import com.example.model.SignalAspect
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackLine
import com.example.model.UP_Y
import com.example.render.PngSchematicCodec
import com.example.render.SchematicCanvasRenderer
import com.example.render.SchematicSvgExporter
import com.example.render.SchematicTypefaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt

data class SchematicUiState(
    val schematic: SchematicState = SchematicState(),
    val selectedTarget: SelectedTarget? = null,
    val interactionMode: InteractionMode = InteractionMode.SELECT,
    val drawTool: DrawTool = DrawTool.FREEHAND,
    val drawColorHex: Long = InkColorOption.NAVY.hex,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val toastMessage: String? = null
)

class SchematicViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SchematicUiState())
    val uiState: StateFlow<SchematicUiState> = _uiState.asStateFlow()

    private val history = mutableListOf<SchematicState>()
    private var historyIndex = -1

    init {
        pushHistory(_uiState.value.schematic)
    }

    private fun pushHistory(snapshot: SchematicState) {
        if (historyIndex < history.lastIndex) {
            history.subList(historyIndex + 1, history.size).clear()
        }
        history.add(snapshot)
        if (history.size > 30) {
            history.removeAt(0)
        } else {
            historyIndex++
        }
        syncUndoRedoFlags()
    }

    private fun syncUndoRedoFlags() {
        _uiState.update {
            it.copy(
                canUndo = historyIndex > 0,
                canRedo = historyIndex < history.lastIndex
            )
        }
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            val snap = history[historyIndex]
            _uiState.update {
                it.copy(
                    schematic = snap,
                    selectedTarget = null,
                    canUndo = historyIndex > 0,
                    canRedo = historyIndex < history.lastIndex
                )
            }
        }
    }

    fun redo() {
        if (historyIndex < history.lastIndex) {
            historyIndex++
            val snap = history[historyIndex]
            _uiState.update {
                it.copy(
                    schematic = snap,
                    selectedTarget = null,
                    canUndo = historyIndex > 0,
                    canRedo = historyIndex < history.lastIndex
                )
            }
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    // =========================================================================
    // CAD Mode, Selection, Dragging & Editing
    // =========================================================================

    fun setInteractionMode(mode: InteractionMode) {
        _uiState.update { it.copy(interactionMode = mode) }
    }

    fun setDrawTool(tool: DrawTool) {
        _uiState.update {
            it.copy(
                drawTool = tool,
                interactionMode = InteractionMode.DRAW
            )
        }
    }

    fun setDrawColor(hex: Long) {
        _uiState.update {
            it.copy(
                drawColorHex = hex,
                toastMessage = "Callout ink color selected"
            )
        }
    }

    fun selectTarget(target: SelectedTarget?) {
        _uiState.update { it.copy(selectedTarget = target) }
    }

    fun cycleSignalAspect(signalId: String) {
        val current = _uiState.value.schematic
        val target = current.signals.firstOrNull { it.id == signalId } ?: return
        val nextAspect = target.aspect.next()
        val updated = current.copy(
            signals = current.signals.map {
                if (it.id == signalId) it.copy(aspect = nextAspect) else it
            }
        )
        _uiState.update {
            it.copy(
                schematic = updated,
                toastMessage = "Signal ${target.number}: ${nextAspect.displayLabel}"
            )
        }
        pushHistory(updated)
    }

    fun moveTargetBy(target: SelectedTarget, newX: Float, newY: Float) {
        val snappedX = ((newX / 5f).roundToInt() * 5f).coerceIn(30f, 1250f)
        val snappedY = ((newY / 5f).roundToInt() * 5f).coerceIn(90f, 680f)

        _uiState.update { ui ->
            val updatedSchematic = when (target) {
                is SelectedTarget.Signal -> {
                    ui.schematic.copy(
                        signals = ui.schematic.signals.map {
                            if (it.id == target.id) it.copy(x = snappedX, y = snappedY) else it
                        }
                    )
                }
                is SelectedTarget.Element -> {
                    ui.schematic.copy(
                        elements = ui.schematic.elements.map { el ->
                            if (el.id == target.id) {
                                el.copy(x = snappedX, y = snappedY)
                            } else el
                        }
                    )
                }
            }
            ui.copy(schematic = updatedSchematic)
        }
    }

    fun commitMove() {
        val current = _uiState.value.schematic
        if (history.getOrNull(historyIndex) != current) {
            pushHistory(current)
        }
    }

    fun addSignal(
        type: SignalType,
        number: String,
        track: TrackLine,
        facing: FacingDirection,
        note: String,
        placement: SignalPlacement = if (track == TrackLine.DOWN) SignalPlacement.ABOVE else SignalPlacement.BELOW,
        customName: String = ""
    ) {
        val id = "sig_${System.currentTimeMillis()}"
        val cleanNum = number.trim().uppercase().ifBlank { "01" }
        val cleanCustomName = customName.trim().uppercase()
        val current = _uiState.value.schematic
        val count = current.signals.size
        val baseX = (320f + (count % 6) * 120f).coerceIn(120f, 1140f)
        val baseY = if (current.showMainTracks) {
            if (track == TrackLine.DOWN) DOWN_Y else UP_Y
        } else {
            if (placement == SignalPlacement.ABOVE) 340f else 420f
        }
        val newSig = SignalItem(
            id = id,
            type = type,
            number = cleanNum,
            customName = cleanCustomName,
            x = baseX,
            y = baseY,
            track = track,
            facing = facing,
            placement = placement,
            aspect = SignalAspect.RED,
            note = note.trim().uppercase()
        )
        val updated = current.copy(
            signals = current.signals + newSig
        )
        _uiState.update {
            it.copy(
                schematic = updated,
                selectedTarget = SelectedTarget.Signal(id),
                interactionMode = InteractionMode.SELECT,
                toastMessage = "Added ${cleanCustomName.ifBlank { type.shortTitle }} (drag anywhere)"
            )
        }
        pushHistory(updated)
    }

    fun updateSignal(signalId: String, commitToHistory: Boolean = true, transform: (SignalItem) -> SignalItem) {
        val current = _uiState.value.schematic
        val updated = current.copy(
            signals = current.signals.map { if (it.id == signalId) transform(it) else it }
        )
        _uiState.update { it.copy(schematic = updated) }
        if (commitToHistory) pushHistory(updated)
    }

    fun addElement(type: ElementType) {
        val id = "el_${System.currentTimeMillis()}"
        val current = _uiState.value.schematic
        val stagger = (current.elements.size % 5) * 35f
        val el = when (type) {
            ElementType.TRACK_LINE -> SchematicElement(
                id = id, type = type, x = 140f, y = (240f + stagger).coerceAtMost(560f), w = 980f, h = 16f,
                label = "TRACK ${current.elements.count { it.type == ElementType.TRACK_LINE } + 1}",
                showSleepers = true
            )
            ElementType.SIDING_LOOP -> SchematicElement(
                id = id, type = type, x = 340f, y = (380f + stagger).coerceAtMost(520f), w = 420f, h = 90f,
                label = "SIDING / LOOP TRACK", showSleepers = true
            )
            ElementType.PLATFORM_SIDE_DOWN -> SchematicElement(
                id = id, type = type, x = 400f, y = (220f + stagger).coerceAtMost(500f), w = 420f, h = 36f,
                label = "PLATFORM 1", sublabel = "STATION BUILDING"
            )
            ElementType.PLATFORM_SIDE_UP -> SchematicElement(
                id = id, type = type, x = 400f, y = (450f + stagger).coerceAtMost(580f), w = 420f, h = 36f,
                label = "PLATFORM 2", sublabel = ""
            )
            ElementType.PLATFORM_ISLAND -> SchematicElement(
                id = id, type = type, x = 400f, y = (330f + stagger).coerceAtMost(520f), w = 420f, h = 66f,
                label = "ISLAND PLATFORM", sublabel = ""
            )
            ElementType.FOOTBRIDGE -> SchematicElement(
                id = id, type = type, x = (580f + stagger).coerceAtMost(1080f), y = 235f, w = 42f, h = 260f
            )
            ElementType.CROSSOVER_DOWN_TO_UP,
            ElementType.CROSSOVER_UP_TO_DOWN,
            ElementType.SCISSORS_CROSSOVER -> SchematicElement(
                id = id, type = type, x = (500f + stagger).coerceAtMost(980f), y = 300f, w = 190f, h = 130f,
                label = ""
            )
            ElementType.TEXT_LABEL -> SchematicElement(
                id = id, type = type, x = (540f + stagger).coerceAtMost(1120f), y = (200f + stagger).coerceAtMost(620f),
                text = "WRONGLINE →", style = LabelStyle.HAND, colorHex = InkColorOption.RED.hex
            )
            ElementType.DIRECTION_ARROW -> SchematicElement(
                id = id, type = type, x = (540f + stagger).coerceAtMost(1120f), y = (360f + stagger).coerceAtMost(620f),
                w = 90f, h = 0f, text = "", style = LabelStyle.HAND, colorHex = InkColorOption.DARK.hex, arrowAngle = 0f
            )
        }
        val updated = current.copy(
            elements = current.elements + el
        )
        _uiState.update {
            it.copy(
                schematic = updated,
                selectedTarget = SelectedTarget.Element(id),
                interactionMode = InteractionMode.SELECT,
                toastMessage = "Added ${type.displayName} (drag anywhere)"
            )
        }
        pushHistory(updated)
    }

    fun addHandNote(
        text: String,
        style: LabelStyle,
        colorHex: Long,
        fontSize: Float
    ) {
        val id = "el_${System.currentTimeMillis()}"
        val current = _uiState.value.schematic
        val count = current.elements.count { it.type == ElementType.TEXT_LABEL }
        val x = (460f + (count % 4) * 90f).coerceIn(140f, 1140f)
        val y = (180f + (count % 5) * 55f).coerceIn(120f, 640f)
        val el = SchematicElement(
            id = id,
            type = ElementType.TEXT_LABEL,
            x = x,
            y = y,
            text = text.trim().uppercase().ifBlank { "HAND NOTE" },
            style = style,
            colorHex = colorHex,
            fontSize = fontSize
        )
        val updated = current.copy(elements = current.elements + el)
        _uiState.update {
            it.copy(
                schematic = updated,
                selectedTarget = SelectedTarget.Element(id),
                interactionMode = InteractionMode.SELECT,
                toastMessage = "Hand note placed — drag anywhere to position"
            )
        }
        pushHistory(updated)
    }

    fun addDirectionArrow(
        caption: String = "",
        angle: Float = 0f,
        style: LabelStyle = LabelStyle.HAND,
        colorHex: Long = InkColorOption.DARK.hex
    ) {
        val id = "el_${System.currentTimeMillis()}"
        val current = _uiState.value.schematic
        val count = current.elements.count { it.type == ElementType.DIRECTION_ARROW }
        val x = (460f + (count % 4) * 90f).coerceIn(140f, 1140f)
        val y = (240f + (count % 5) * 55f).coerceIn(120f, 640f)
        val el = SchematicElement(
            id = id,
            type = ElementType.DIRECTION_ARROW,
            x = x,
            y = y,
            w = 90f,
            h = 0f,
            text = caption.trim().uppercase(),
            style = style,
            colorHex = colorHex,
            arrowAngle = angle
        )
        val updated = current.copy(elements = current.elements + el)
        _uiState.update {
            it.copy(
                schematic = updated,
                selectedTarget = SelectedTarget.Element(id),
                interactionMode = InteractionMode.SELECT,
                toastMessage = "Arrow placed — drag anywhere to position"
            )
        }
        pushHistory(updated)
    }

    fun updateElement(elementId: String, commitToHistory: Boolean = true, transform: (SchematicElement) -> SchematicElement) {
        val current = _uiState.value.schematic
        val updated = current.copy(
            elements = current.elements.map { if (it.id == elementId) transform(it) else it }
        )
        _uiState.update { it.copy(schematic = updated) }
        if (commitToHistory) pushHistory(updated)
    }

    fun deleteSelected() {
        val target = _uiState.value.selectedTarget ?: return
        val current = _uiState.value.schematic
        val updated = when (target) {
            is SelectedTarget.Signal -> current.copy(
                signals = current.signals.filterNot { it.id == target.id }
            )
            is SelectedTarget.Element -> current.copy(
                elements = current.elements.filterNot { it.id == target.id }
            )
        }
        _uiState.update {
            it.copy(
                schematic = updated,
                selectedTarget = null,
                toastMessage = "Element removed"
            )
        }
        pushHistory(updated)
    }

    fun clearAllToBlank() {
        val current = _uiState.value.schematic
        val blank = current.copy(
            showMainTracks = false,
            showFrame = true,
            showLegend = true,
            backgroundImagePath = null,
            backgroundAlpha = 1f,
            elements = emptyList(),
            signals = emptyList(),
            annotations = emptyList()
        )
        _uiState.update {
            it.copy(
                schematic = blank,
                selectedTarget = null,
                toastMessage = "Canvas cleared to blank"
            )
        }
        pushHistory(blank)
    }

    suspend fun importImageBytes(bytes: ByteArray, storageDir: File) {
        val isJpeg = PngSchematicCodec.isJpegBytes(bytes)
        val formatLabel = if (isJpeg) "JPG" else "PNG"
        val embeddedState = withContext(Dispatchers.Default) {
            PngSchematicCodec.extractSchematicState(bytes)
        }
        if (embeddedState != null) {
            _uiState.update {
                it.copy(
                    schematic = embeddedState,
                    selectedTarget = null,
                    interactionMode = InteractionMode.SELECT,
                    toastMessage = "Loaded editable $formatLabel schematic (${embeddedState.signals.size} signals, ${embeddedState.elements.size} elements)"
                )
            }
            pushHistory(embeddedState)
            return
        }

        val isValidImage = withContext(Dispatchers.Default) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            opts.outWidth > 0 && opts.outHeight > 0
        }
        if (!isValidImage) {
            showToast("Could not read PNG or JPG file")
            return
        }

        val ext = if (isJpeg) "jpg" else "png"
        val outFile = withContext(Dispatchers.IO) {
            storageDir.mkdirs()
            val file = File(storageDir, "imported_${System.currentTimeMillis()}.$ext")
            file.writeBytes(bytes)
            file
        }

        val current = _uiState.value.schematic
        val imported = current.copy(
            showMainTracks = false,
            showLegend = false,
            showFrame = false,
            backgroundImagePath = outFile.absolutePath,
            backgroundAlpha = 1f,
            elements = emptyList(),
            signals = emptyList(),
            annotations = emptyList()
        )
        _uiState.update {
            it.copy(
                schematic = imported,
                selectedTarget = null,
                interactionMode = InteractionMode.SELECT,
                toastMessage = "$formatLabel loaded onto canvas — add or edit signals, tracks & notes"
            )
        }
        pushHistory(imported)
    }

    suspend fun importPngBytes(bytes: ByteArray, storageDir: File) {
        importImageBytes(bytes, storageDir)
    }

    fun updateBackdropSettings(
        showFrame: Boolean = _uiState.value.schematic.showFrame,
        backgroundAlpha: Float = _uiState.value.schematic.backgroundAlpha,
        commitToHistory: Boolean = true,
        removeBackdrop: Boolean = false
    ) {
        val current = _uiState.value.schematic
        val updated = if (removeBackdrop) {
            current.copy(
                backgroundImagePath = null,
                backgroundAlpha = 1f,
                showFrame = true,
                showLegend = true
            )
        } else {
            current.copy(
                showFrame = showFrame,
                backgroundAlpha = backgroundAlpha.coerceIn(0.15f, 1f)
            )
        }
        _uiState.update {
            it.copy(
                schematic = updated,
                toastMessage = if (removeBackdrop) "Removed image backdrop" else it.toastMessage
            )
        }
        if (commitToHistory) pushHistory(updated)
    }

    // =========================================================================
    // Hand-Drawn Callout Annotations
    // =========================================================================

    fun startAnnotation(x: Float, y: Float): String {
        val id = "ann_${System.currentTimeMillis()}"
        val color = _uiState.value.drawColorHex
        val item = when (_uiState.value.drawTool) {
            DrawTool.FREEHAND -> AnnotationItem.Freehand(id, color, listOf(Point2D(x, y)))
            DrawTool.ARROW -> AnnotationItem.Arrow(id, color, x, y, x, y)
            DrawTool.OVAL -> AnnotationItem.Oval(id, color, x, y, x, y)
        }
        _uiState.update { ui ->
            ui.copy(
                schematic = ui.schematic.copy(
                    annotations = ui.schematic.annotations + item
                )
            )
        }
        return id
    }

    fun updateAnnotation(annId: String, x: Float, y: Float) {
        _uiState.update { ui ->
            val updatedList = ui.schematic.annotations.map { ann ->
                if (ann.id != annId) ann
                else when (ann) {
                    is AnnotationItem.Freehand -> ann.copy(points = ann.points + Point2D(x, y))
                    is AnnotationItem.Arrow -> ann.copy(x2 = x, y2 = y)
                    is AnnotationItem.Oval -> ann.copy(x2 = x, y2 = y)
                }
            }
            ui.copy(schematic = ui.schematic.copy(annotations = updatedList))
        }
    }

    fun finishAnnotation() {
        pushHistory(_uiState.value.schematic)
    }

    fun undoLastAnnotation() {
        val current = _uiState.value.schematic
        if (current.annotations.isEmpty()) return
        val updated = current.copy(annotations = current.annotations.dropLast(1))
        _uiState.update {
            it.copy(
                schematic = updated,
                toastMessage = "Removed last ink stroke"
            )
        }
        pushHistory(updated)
    }

    fun clearAnnotations() {
        val updated = _uiState.value.schematic.copy(annotations = emptyList())
        _uiState.update {
            it.copy(
                schematic = updated,
                toastMessage = "Hand-drawn callouts cleared"
            )
        }
        pushHistory(updated)
    }

    // =========================================================================
    // Header & Display Toggles
    // =========================================================================

    fun updateHeader(
        title: String = _uiState.value.schematic.headerTitle,
        subtitle: String = _uiState.value.schematic.headerSubtitle,
        drawingNo: String = _uiState.value.schematic.drawingNo,
        downLineLabel: String = _uiState.value.schematic.downLineLabel,
        upLineLabel: String = _uiState.value.schematic.upLineLabel
    ) {
        _uiState.update { ui ->
            ui.copy(
                schematic = ui.schematic.copy(
                    headerTitle = title.uppercase(),
                    headerSubtitle = subtitle.uppercase(),
                    drawingNo = drawingNo.uppercase(),
                    downLineLabel = downLineLabel.uppercase(),
                    upLineLabel = upLineLabel.uppercase()
                )
            )
        }
    }

    fun setDisplayToggles(
        showMainTracks: Boolean = _uiState.value.schematic.showMainTracks,
        showSleepers: Boolean = _uiState.value.schematic.showSleepers,
        hideShortCodes: Boolean = _uiState.value.schematic.hideShortCodes,
        showLegend: Boolean = _uiState.value.schematic.showLegend,
        showAnnotations: Boolean = _uiState.value.schematic.showAnnotations
    ) {
        val updated = _uiState.value.schematic.copy(
            showMainTracks = showMainTracks,
            showSleepers = showSleepers,
            hideShortCodes = hideShortCodes,
            showLegend = showLegend,
            showAnnotations = showAnnotations
        )
        _uiState.update { it.copy(schematic = updated) }
        pushHistory(updated)
    }

    // =========================================================================
    // PNG, JPG & SVG Export Helpers
    // =========================================================================

    fun sanitizedExportFilename(ext: String): String {
        val base = _uiState.value.schematic.drawingNo.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "$base.$ext"
    }

    suspend fun generatePngBytes(typefaces: SchematicTypefaces): ByteArray = withContext(Dispatchers.Default) {
        val state = _uiState.value.schematic
        val bmp = SchematicCanvasRenderer.exportToBitmap(state, typefaces, 2560, 1440)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        val rawBytes = out.toByteArray()
        if (state.backgroundImagePath == null) {
            PngSchematicCodec.injectSchematicMetadata(rawBytes, state)
        } else {
            rawBytes
        }
    }

    suspend fun generateJpgBytes(typefaces: SchematicTypefaces): ByteArray = withContext(Dispatchers.Default) {
        val state = _uiState.value.schematic
        val bmp = SchematicCanvasRenderer.exportToBitmap(state, typefaces, 2560, 1440)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
        val rawBytes = out.toByteArray()
        if (state.backgroundImagePath == null) {
            PngSchematicCodec.injectJpegSchematicMetadata(rawBytes, state)
        } else {
            rawBytes
        }
    }

    suspend fun generateSvgString(): String = withContext(Dispatchers.Default) {
        SchematicSvgExporter.generateSvg(_uiState.value.schematic)
    }
}
