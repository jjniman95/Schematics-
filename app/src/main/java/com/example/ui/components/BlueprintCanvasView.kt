package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DrawTool
import com.example.model.InkColorOption
import com.example.model.InteractionMode
import com.example.model.LOGICAL_HEIGHT
import com.example.model.LOGICAL_WIDTH
import com.example.model.SchematicState
import com.example.model.SelectedTarget
import com.example.render.SchematicCanvasRenderer
import com.example.render.SchematicTypefaces
import com.example.ui.theme.BlueprintPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import kotlin.math.hypot

@Composable
fun BlueprintCanvasView(
    schematic: SchematicState,
    selectedTarget: SelectedTarget?,
    interactionMode: InteractionMode,
    onSelectTarget: (SelectedTarget?) -> Unit,
    onCycleSignalAspect: (String) -> Unit,
    onMoveTarget: (SelectedTarget, Float, Float) -> Unit,
    onCommitMove: () -> Unit,
    onStartAnnotation: (Float, Float) -> String,
    onUpdateAnnotation: (String, Float, Float) -> Unit,
    onFinishAnnotation: () -> Unit,
    onDeleteSelected: () -> Unit,
    onEditSelected: (() -> Unit)? = null,
    drawTool: DrawTool? = null,
    drawColorHex: Long? = null,
    onSelectDrawTool: ((DrawTool) -> Unit)? = null,
    onSelectDrawColor: ((Long) -> Unit)? = null,
    onUndoAnnotation: (() -> Unit)? = null,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: (() -> Unit)? = null,
    onRedo: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onSelectInteractionMode: ((InteractionMode) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val typefaces = remember(context) { SchematicTypefaces.load(context) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val latestSchematic by rememberUpdatedState(schematic)
    val latestMode by rememberUpdatedState(interactionMode)
    val latestOnSelectTarget by rememberUpdatedState(onSelectTarget)
    val latestOnCycleSignalAspect by rememberUpdatedState(onCycleSignalAspect)
    val latestOnMoveTarget by rememberUpdatedState(onMoveTarget)
    val latestOnCommitMove by rememberUpdatedState(onCommitMove)
    val latestOnStartAnnotation by rememberUpdatedState(onStartAnnotation)
    val latestOnUpdateAnnotation by rememberUpdatedState(onUpdateAnnotation)
    val latestOnFinishAnnotation by rememberUpdatedState(onFinishAnnotation)

    fun screenToLogical(pos: Offset, canvasW: Float, canvasH: Float): Offset {
        if (canvasW <= 0f || canvasH <= 0f) return Offset.Zero
        val baseScale = minOf(canvasW / LOGICAL_WIDTH, canvasH / LOGICAL_HEIGHT)
        val drawW = LOGICAL_WIDTH * baseScale
        val drawH = LOGICAL_HEIGHT * baseScale
        val originX = (canvasW - drawW) / 2f
        val originY = (canvasH - drawH) / 2f

        val cx = canvasW / 2f
        val cy = canvasH / 2f
        val unpannedX = (pos.x - panOffset.x - cx) / zoom + cx
        val unpannedY = (pos.y - panOffset.y - cy) / zoom + cy

        val lx = ((unpannedX - originX) / baseScale).coerceIn(0f, LOGICAL_WIDTH)
        val ly = ((unpannedY - originY) / baseScale).coerceIn(0f, LOGICAL_HEIGHT)
        return Offset(lx, ly)
    }

    val isBlankCanvas = schematic.elements.isEmpty() &&
        schematic.signals.isEmpty() &&
        schematic.annotations.isEmpty() &&
        !schematic.showMainTracks &&
        schematic.backgroundImagePath == null

    val containerModifier = if (isFullscreen) {
        modifier
            .fillMaxSize()
            .background(BlueprintPaper)
            .clipToBounds()
    } else {
        modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(BlueprintPaper)
            .border(1.5.dp, Slate800, RoundedCornerShape(12.dp))
            .clipToBounds()
    }

    Box(modifier = containerModifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("blueprint_canvas")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val canvasW = size.width.toFloat()
                        val canvasH = size.height.toFloat()
                        val baseScale = minOf(canvasW / LOGICAL_WIDTH, canvasH / LOGICAL_HEIGHT)
                        val startLogical = screenToLogical(firstDown.position, canvasW, canvasH)

                        when (latestMode) {
                            InteractionMode.DRAW -> {
                                val annId = latestOnStartAnnotation(startLogical.x, startLogical.y)
                                firstDown.consume()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == firstDown.id }
                                    if (change == null || !change.pressed) {
                                        latestOnFinishAnnotation()
                                        break
                                    }
                                    val curLogical = screenToLogical(change.position, canvasW, canvasH)
                                    latestOnUpdateAnnotation(annId, curLogical.x, curLogical.y)
                                    change.consume()
                                }
                            }

                            InteractionMode.ASPECT -> {
                                var totalMove = 0f
                                var isMultiTouch = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        isMultiTouch = true
                                        val zoomDelta = event.calculateZoom()
                                        val panDelta = event.calculatePan()
                                        zoom = (zoom * zoomDelta).coerceIn(1f, 4f)
                                        panOffset = clampPan(panOffset + panDelta, zoom, canvasW, canvasH)
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1 && !isMultiTouch) {
                                        val c = pressed.first()
                                        val delta = c.positionChange()
                                        totalMove += hypot(delta.x, delta.y)
                                        if (totalMove > 10f) {
                                            panOffset = clampPan(panOffset + delta, zoom, canvasW, canvasH)
                                            c.consume()
                                        }
                                    } else if (pressed.isEmpty()) {
                                        if (!isMultiTouch && totalMove < 12f) {
                                            val hit = SchematicCanvasRenderer.hitTest(
                                                startLogical.x,
                                                startLogical.y,
                                                latestSchematic
                                            )
                                            if (hit is SelectedTarget.Signal) {
                                                latestOnCycleSignalAspect(hit.id)
                                            }
                                        }
                                        break
                                    }
                                }
                            }

                            InteractionMode.SELECT -> {
                                val hit = SchematicCanvasRenderer.hitTest(
                                    startLogical.x,
                                    startLogical.y,
                                    latestSchematic
                                )
                                var dragItemOffset = Offset.Zero
                                if (hit != null) {
                                    latestOnSelectTarget(hit)
                                    val itemOrigin = when (hit) {
                                        is SelectedTarget.Signal -> {
                                            val s = latestSchematic.signals.firstOrNull { it.id == hit.id }
                                            if (s != null) Offset(s.x, s.y) else startLogical
                                        }
                                        is SelectedTarget.Element -> {
                                            val e = latestSchematic.elements.firstOrNull { it.id == hit.id }
                                            if (e != null) Offset(e.x, e.y) else startLogical
                                        }
                                    }
                                    dragItemOffset = startLogical - itemOrigin
                                } else {
                                    latestOnSelectTarget(null)
                                }

                                var movedItem = false
                                var isMultiTouch = false
                                var totalDragDist = 0f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        isMultiTouch = true
                                        val zoomDelta = event.calculateZoom()
                                        val panDelta = event.calculatePan()
                                        zoom = (zoom * zoomDelta).coerceIn(1f, 4f)
                                        panOffset = clampPan(panOffset + panDelta, zoom, canvasW, canvasH)
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1 && !isMultiTouch) {
                                        val c = pressed.first()
                                        val delta = c.positionChange()
                                        totalDragDist += hypot(delta.x, delta.y)
                                        if (hit != null && totalDragDist > 6f) {
                                            movedItem = true
                                            val curLogical = screenToLogical(c.position, canvasW, canvasH)
                                            latestOnMoveTarget(
                                                hit,
                                                curLogical.x - dragItemOffset.x,
                                                curLogical.y - dragItemOffset.y
                                            )
                                            c.consume()
                                        } else if (hit == null && totalDragDist > 6f && (zoom > 1f || baseScale > 0f)) {
                                            panOffset = clampPan(panOffset + delta, zoom, canvasW, canvasH)
                                            c.consume()
                                        }
                                    } else if (pressed.isEmpty()) {
                                        if (movedItem) {
                                            latestOnCommitMove()
                                        }
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val baseScale = minOf(canvasW / LOGICAL_WIDTH, canvasH / LOGICAL_HEIGHT)
            val drawW = LOGICAL_WIDTH * baseScale
            val drawH = LOGICAL_HEIGHT * baseScale
            val originX = (canvasW - drawW) / 2f
            val originY = (canvasH - drawH) / 2f

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(panOffset.x, panOffset.y)
                native.scale(zoom, zoom, canvasW / 2f, canvasH / 2f)
                native.translate(originX, originY)
                native.scale(baseScale, baseScale)

                SchematicCanvasRenderer.render(
                    canvas = native,
                    state = schematic,
                    selected = selectedTarget,
                    typefaces = typefaces
                )
                native.restore()
            }
        }

        // Non-blocking blank canvas hint pill
        if (isBlankCanvas && interactionMode != InteractionMode.DRAW) {
            Surface(
                color = Slate900.copy(alpha = 0.78f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Blank Canvas — Add signals, tracks, hand notes & arrows",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Floating Ink Toolbar in Hand Callout Draw Mode
        if (interactionMode == InteractionMode.DRAW && drawTool != null && onSelectDrawTool != null) {
            Surface(
                color = Slate900.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Slate700),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DrawTool.entries.forEach { tool ->
                        val active = tool == drawTool
                        Surface(
                            onClick = { onSelectDrawTool(tool) },
                            color = if (active) ElectricBlue else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("canvas_draw_tool_${tool.name.lowercase()}")
                        ) {
                            Text(
                                text = tool.label,
                                color = if (active) Color.White else Slate300,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (onSelectDrawColor != null && drawColorHex != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InkColorOption.entries.forEach { opt ->
                                val selected = opt.hex == drawColorHex
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(opt.hex))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) Color.White else Slate500,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectDrawColor(opt.hex) }
                                )
                            }
                        }
                    }

                    if (onUndoAnnotation != null) {
                        IconButton(
                            onClick = onUndoAnnotation,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("canvas_undo_ink_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last ink stroke",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top-Right Floating Undo / Redo & Fullscreen Interface Controls
        if (onUndo != null || onToggleFullscreen != null) {
            Surface(
                color = Slate900.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Slate700),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onUndo != null) {
                        Surface(
                            onClick = onUndo,
                            enabled = canUndo,
                            color = if (canUndo) ElectricBlue.copy(alpha = 0.22f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("canvas_undo_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    tint = if (canUndo) Color.White else Slate500,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Undo",
                                    color = if (canUndo) Color.White else Slate500,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (isFullscreen && onRedo != null) {
                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("canvas_redo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) Color.White else Slate500,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (onToggleFullscreen != null) {
                        if (isFullscreen) {
                            Surface(
                                onClick = onToggleFullscreen,
                                color = RoseAlert.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fullscreen_toggle_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FullscreenExit,
                                        contentDescription = "Exit Fullscreen",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Exit",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("fullscreen_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = "Enter Fullscreen Mode",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Zoom & Quick Edit/Delete Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Slate900.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
                tonalElevation = 4.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (zoom - 0.5f).coerceAtLeast(1f)
                            zoom = next
                            if (next == 1f) panOffset = Offset.Zero
                        },
                        modifier = Modifier.size(48.dp).testTag("zoom_out_btn")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${(zoom * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { zoom = (zoom + 0.5f).coerceAtMost(4f) },
                        modifier = Modifier.size(48.dp).testTag("zoom_in_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    if (zoom > 1f || panOffset != Offset.Zero) {
                        IconButton(
                            onClick = {
                                zoom = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.size(48.dp).testTag("zoom_reset_btn")
                        ) {
                            Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset zoom", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (selectedTarget != null) {
                if (onEditSelected != null) {
                    Surface(
                        onClick = onEditSelected,
                        color = EmeraldAccent.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("canvas_edit_selected_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit selected", tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Edit", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
                Surface(
                    onClick = onDeleteSelected,
                    color = RoseAlert.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("canvas_delete_selected_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete selected", tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Delete", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        // Bottom-Right Mode Switcher inside Fullscreen Mode
        if (isFullscreen && onSelectInteractionMode != null) {
            Surface(
                color = Slate900.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Slate700),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .displayCutoutPadding()
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InteractionMode.entries.forEach { mode ->
                        val active = mode == interactionMode
                        Surface(
                            onClick = { onSelectInteractionMode(mode) },
                            color = if (active) ElectricBlue else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fullscreen_mode_${mode.name.lowercase()}_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (active) Color.White else Slate300,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun clampPan(offset: Offset, zoom: Float, width: Float, height: Float): Offset {
    if (zoom <= 1f) return Offset.Zero
    val maxPanX = (width * (zoom - 1f)) / 2f + 40f
    val maxPanY = (height * (zoom - 1f)) / 2f + 40f
    return Offset(
        x = offset.x.coerceIn(-maxPanX, maxPanX),
        y = offset.y.coerceIn(-maxPanY, maxPanY)
    )
}
