package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DOWN_Y
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.InkColorOption
import com.example.model.LabelStyle
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SelectedTarget
import com.example.model.SignalAspect
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackDirection
import com.example.model.TrackLine
import com.example.model.UP_Y
import com.example.render.SchematicCanvasRenderer
import com.example.render.SchematicTypefaces
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueprintPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlin.math.roundToInt

@Composable
fun BlueprintSettingsPanel(
    schematic: SchematicState,
    onHeaderChanged: (
        title: String,
        subtitle: String,
        drawingNo: String,
        downLineLabel: String,
        upLineLabel: String
    ) -> Unit,
    onTogglesChanged: (mainTracks: Boolean, sleepers: Boolean, hideShortCodes: Boolean, legend: Boolean) -> Unit,
    onOpenPng: () -> Unit = {},
    onUpdateBackdrop: (showFrame: Boolean, alpha: Float, commit: Boolean, remove: Boolean) -> Unit = { _, _, _, _ -> },
    onCommitHistory: () -> Unit = {},
    onClearAllToBlank: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Slate950.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate800)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "IMPORT & EDIT EXPORTED .PNG / .JPG",
                color = EmeraldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = onOpenPng,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ElectricBlue.copy(alpha = 0.14f),
                    contentColor = SkyBlue
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_png_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.UploadFile,
                    contentDescription = "Upload Exported PNG or JPG",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Upload / Edit .PNG or .JPG", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            if (schematic.backgroundImagePath != null) {
                Surface(
                    color = Slate900,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "IMPORTED IMAGE BACKDROP",
                            color = AmberGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Backdrop Opacity (${(schematic.backgroundAlpha * 100).roundToInt()}%)",
                            color = Slate300,
                            fontSize = 11.sp
                        )
                        Slider(
                            value = schematic.backgroundAlpha.coerceIn(0.15f, 1f),
                            onValueChange = { alpha ->
                                onUpdateBackdrop(schematic.showFrame, alpha, false, false)
                            },
                            onValueChangeFinished = {
                                onUpdateBackdrop(schematic.showFrame, schematic.backgroundAlpha, true, false)
                            },
                            valueRange = 0.15f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricBlue,
                                activeTrackColor = ElectricBlue
                            )
                        )
                        OutlinedButton(
                            onClick = { onUpdateBackdrop(true, 1f, true, true) },
                            border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = RoseAlert.copy(alpha = 0.12f),
                                contentColor = Color(0xFFFDA4AF)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("remove_png_backdrop_btn")
                        ) {
                            Text("Remove Image Backdrop", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Text(
                text = "BLUEPRINT TITLE & TRACK NAMES",
                color = SkyBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            CadTextField(
                label = "Main Header",
                value = schematic.headerTitle,
                onValueChange = {
                    onHeaderChanged(
                        it,
                        schematic.headerSubtitle,
                        schematic.drawingNo,
                        schematic.downLineLabel,
                        schematic.upLineLabel
                    )
                },
                testTag = "input_header_title",
                onCommitHistory = onCommitHistory
            )
            CadTextField(
                label = "Station Subtitle",
                value = schematic.headerSubtitle,
                onValueChange = {
                    onHeaderChanged(
                        schematic.headerTitle,
                        it,
                        schematic.drawingNo,
                        schematic.downLineLabel,
                        schematic.upLineLabel
                    )
                },
                testTag = "input_header_subtitle",
                onCommitHistory = onCommitHistory
            )
            CadTextField(
                label = "Drawing No.",
                value = schematic.drawingNo,
                onValueChange = {
                    onHeaderChanged(
                        schematic.headerTitle,
                        schematic.headerSubtitle,
                        it,
                        schematic.downLineLabel,
                        schematic.upLineLabel
                    )
                },
                mono = true,
                testTag = "input_drawing_no",
                onCommitHistory = onCommitHistory
            )

            if (schematic.showMainTracks) {
                CadTextField(
                    label = "Down Line Name (Top Track)",
                    value = schematic.downLineLabel,
                    onValueChange = {
                        onHeaderChanged(
                            schematic.headerTitle,
                            schematic.headerSubtitle,
                            schematic.drawingNo,
                            it,
                            schematic.upLineLabel
                        )
                    },
                    testTag = "input_down_line_label",
                    onCommitHistory = onCommitHistory
                )
                CadTextField(
                    label = "Up Line Name (Bottom Track)",
                    value = schematic.upLineLabel,
                    onValueChange = {
                        onHeaderChanged(
                            schematic.headerTitle,
                            schematic.headerSubtitle,
                            schematic.drawingNo,
                            schematic.downLineLabel,
                            it
                        )
                    },
                    testTag = "input_up_line_label",
                    onCommitHistory = onCommitHistory
                )
            }

            SettingSwitchRow(
                label = "Show Main Up/Down Lines",
                checked = schematic.showMainTracks,
                onCheckedChange = {
                    onTogglesChanged(it, schematic.showSleepers, schematic.hideShortCodes, schematic.showLegend)
                }
            )
            SettingSwitchRow(
                label = "Show Track Sleepers",
                checked = schematic.showSleepers,
                onCheckedChange = {
                    onTogglesChanged(schematic.showMainTracks, it, schematic.hideShortCodes, schematic.showLegend)
                }
            )
            SettingSwitchRow(
                label = "Hide Short Codes (HCS/AB/AA)",
                checked = schematic.hideShortCodes,
                onCheckedChange = {
                    onTogglesChanged(schematic.showMainTracks, schematic.showSleepers, it, schematic.showLegend)
                }
            )
            SettingSwitchRow(
                label = "Show Legend Box",
                checked = schematic.showLegend,
                onCheckedChange = {
                    onTogglesChanged(schematic.showMainTracks, schematic.showSleepers, schematic.hideShortCodes, it)
                }
            )
            SettingSwitchRow(
                label = "Show Header & Border",
                checked = schematic.showFrame,
                onCheckedChange = { checked ->
                    onUpdateBackdrop(checked, schematic.backgroundAlpha, true, false)
                }
            )

            OutlinedButton(
                onClick = onClearAllToBlank,
                border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = RoseAlert.copy(alpha = 0.12f),
                    contentColor = Color(0xFFFDA4AF)
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_all_blank_btn")
            ) {
                Text("Clear Canvas to Blank", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ElementInspectorPanel(
    schematic: SchematicState,
    selectedTarget: SelectedTarget?,
    onUpdateSignal: (String, Boolean, (SignalItem) -> SignalItem) -> Unit,
    onUpdateElement: (String, Boolean, (SchematicElement) -> SchematicElement) -> Unit,
    onDeleteSelected: () -> Unit,
    onCommitHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Slate950.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate800)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ELEMENT INSPECTOR",
                color = EmeraldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            when (selectedTarget) {
                null -> {
                    Text(
                        text = "Tap any signal, free track, siding, platform, crossover, arrow, or hand note on the blueprint to rename, resize, or drag anywhere.",
                        color = Slate500,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp)
                    )
                }

                is SelectedTarget.Signal -> {
                    val sig = schematic.signals.firstOrNull { it.id == selectedTarget.id }
                    if (sig != null) {
                        SignalInspectorContent(
                            sig = sig,
                            onUpdate = { commit, fn -> onUpdateSignal(sig.id, commit, fn) },
                            onCommitHistory = onCommitHistory,
                            onDelete = onDeleteSelected
                        )
                    }
                }

                is SelectedTarget.Element -> {
                    val el = schematic.elements.firstOrNull { it.id == selectedTarget.id }
                    if (el != null) {
                        ElementInspectorContent(
                            el = el,
                            onUpdate = { commit, fn -> onUpdateElement(el.id, commit, fn) },
                            onCommitHistory = onCommitHistory,
                            onDelete = onDeleteSelected
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalInspectorContent(
    sig: SignalItem,
    onUpdate: (Boolean, (SignalItem) -> SignalItem) -> Unit,
    onCommitHistory: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val typefaces = remember(context) { SchematicTypefaces.load(context) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(sig.type.longName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(sig.type.sinhalaName, color = AmberGold, fontSize = 10.sp)
            Text(
                text = "Drag anywhere on canvas • X: ${sig.x.roundToInt()}, Y: ${sig.y.roundToInt()}",
                color = Slate400,
                fontSize = 10.sp
            )
        }

        CadDropdown(
            label = "Signal Type",
            selectedLabel = "${sig.type.shortTitle} (${sig.type.code})",
            options = SignalType.entries.map { it to "${it.shortTitle} (${it.code})" },
            onSelect = { newType -> onUpdate(true) { it.copy(type = newType) } }
        )

        CadTextField(
            label = "Signal Number (Plate)",
            value = sig.number,
            onValueChange = { num -> onUpdate(false) { it.copy(number = num) } },
            mono = true,
            testTag = "insp_sig_number",
            onCommitHistory = onCommitHistory
        )

        CadTextField(
            label = "Custom Name (Display on Canvas)",
            value = sig.customName,
            onValueChange = { name -> onUpdate(false) { it.copy(customName = name) } },
            testTag = "insp_sig_custom_name",
            onCommitHistory = onCommitHistory
        )

        // Visual Facing Direction Cards
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Facing Direction", color = Slate400, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    FacingDirection.LEFT to "← Left",
                    FacingDirection.RIGHT to "Right →"
                ).forEach { (dir, lbl) ->
                    val selected = sig.facing == dir
                    Surface(
                        onClick = { onUpdate(true) { it.copy(facing = dir) } },
                        color = if (selected) ElectricBlue.copy(alpha = 0.22f) else Slate900,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) ElectricBlue else Slate700),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 32.dp, height = 36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BlueprintPaper),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(width = 30.dp, height = 34.dp)) {
                                    drawIntoCanvas { canvas ->
                                        SchematicCanvasRenderer.renderSignalPreview(
                                            canvas = canvas.nativeCanvas,
                                            type = sig.type,
                                            facing = dir,
                                            placement = SignalPlacement.ABOVE,
                                            width = size.width,
                                            height = size.height,
                                            typefaces = typefaces
                                        )
                                    }
                                }
                            }
                            Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CadDropdown(
                label = "Snap to Main Track",
                selectedLabel = sig.track.name,
                options = TrackLine.entries.map { it to it.label },
                onSelect = { tr ->
                    onUpdate(true) {
                        it.copy(
                            track = tr,
                            y = if (tr == TrackLine.DOWN) DOWN_Y else UP_Y,
                            placement = if (tr == TrackLine.DOWN) SignalPlacement.ABOVE else SignalPlacement.BELOW
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            )
            CadDropdown(
                label = "Post Side",
                selectedLabel = sig.placement.label,
                options = SignalPlacement.entries.map { it to it.label },
                onSelect = { pl -> onUpdate(true) { it.copy(placement = pl) } },
                modifier = Modifier.weight(1f)
            )
        }

        CadDropdown(
            label = "Aspect / Arm",
            selectedLabel = sig.aspect.displayLabel,
            options = SignalAspect.entries.map { it to it.displayLabel },
            onSelect = { asp -> onUpdate(true) { it.copy(aspect = asp) } }
        )

        CadTextField(
            label = "Sub-Note (e.g., WRONG LINE)",
            value = sig.note,
            onValueChange = { note -> onUpdate(false) { it.copy(note = note.uppercase()) } },
            testTag = "insp_sig_note",
            onCommitHistory = onCommitHistory
        )

        DeleteInspectorButton("Delete Signal", onDelete)
    }
}

@Composable
private fun ElementInspectorContent(
    el: SchematicElement,
    onUpdate: (Boolean, (SchematicElement) -> SchematicElement) -> Unit,
    onCommitHistory: () -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(
                text = el.type.displayName.uppercase(),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Drag anywhere on canvas • X: ${el.x.roundToInt()}, Y: ${el.y.roundToInt()}",
                color = Slate400,
                fontSize = 10.sp
            )
        }

        when {
            el.type == ElementType.TEXT_LABEL -> {
                CadTextField(
                    label = "Handnote / Label Text",
                    value = el.text.orEmpty(),
                    onValueChange = { txt -> onUpdate(false) { it.copy(text = txt) } },
                    testTag = "insp_el_text",
                    onCommitHistory = onCommitHistory
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CadDropdown(
                        label = "Font Style",
                        selectedLabel = el.style.label,
                        options = LabelStyle.entries.map { it to it.label },
                        onSelect = { st -> onUpdate(true) { it.copy(style = st) } },
                        modifier = Modifier.weight(1f)
                    )
                    val curInk = InkColorOption.entries.firstOrNull { it.hex == el.colorHex } ?: InkColorOption.DARK
                    CadDropdown(
                        label = "Ink Color",
                        selectedLabel = curInk.label,
                        options = InkColorOption.entries.map { it to it.label },
                        onSelect = { ink -> onUpdate(true) { it.copy(colorHex = ink.hex) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Column {
                    Text(
                        text = "Font Size (${el.fontSize.roundToInt()}sp)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.fontSize.coerceIn(14f, 34f),
                        onValueChange = { sz -> onUpdate(false) { it.copy(fontSize = sz) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = 14f..34f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
            }

            el.type == ElementType.DIRECTION_ARROW -> {
                CadTextField(
                    label = "Optional Arrow Caption",
                    value = el.text.orEmpty(),
                    onValueChange = { txt -> onUpdate(false) { it.copy(text = txt) } },
                    testTag = "insp_arrow_text",
                    onCommitHistory = onCommitHistory
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Quick Direction", color = Slate400, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            0f to "→ 0°",
                            180f to "← 180°",
                            -90f to "↑ -90°",
                            90f to "↓ 90°"
                        ).forEach { (deg, lbl) ->
                            val active = kotlin.math.abs(el.arrowAngle - deg) < 2f
                            Surface(
                                onClick = { onUpdate(true) { it.copy(arrowAngle = deg) } },
                                color = if (active) ElectricBlue else Slate900,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (active) ElectricBlue else Slate700),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Column {
                    Text(
                        text = "Rotation Angle (${el.arrowAngle.roundToInt()}°)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.arrowAngle.coerceIn(-180f, 180f),
                        onValueChange = { ang -> onUpdate(false) { it.copy(arrowAngle = ang) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = -180f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
                Column {
                    Text(
                        text = "Arrow Length (${el.w.coerceAtLeast(40f).roundToInt()}u)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.w.coerceIn(40f, 280f),
                        onValueChange = { len -> onUpdate(false) { it.copy(w = len) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = 40f..280f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CadDropdown(
                        label = "Arrow Style",
                        selectedLabel = el.style.label,
                        options = LabelStyle.entries.map { it to it.label },
                        onSelect = { st -> onUpdate(true) { it.copy(style = st) } },
                        modifier = Modifier.weight(1f)
                    )
                    val curInk = InkColorOption.entries.firstOrNull { it.hex == el.colorHex } ?: InkColorOption.DARK
                    CadDropdown(
                        label = "Ink Color",
                        selectedLabel = curInk.label,
                        options = InkColorOption.entries.map { it to it.label },
                        onSelect = { ink -> onUpdate(true) { it.copy(colorHex = ink.hex) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            el.type.isTrackStructure() -> {
                CadTextField(
                    label = if (el.type.isCrossover()) "Crossover Name / Point No." else "Track Name / Label",
                    value = el.label.orEmpty(),
                    onValueChange = { lbl -> onUpdate(false) { it.copy(label = lbl) } },
                    testTag = "insp_el_label",
                    onCommitHistory = onCommitHistory
                )
                if (el.type == ElementType.TRACK_LINE || el.type == ElementType.SIDING_LOOP) {
                    CadDropdown(
                        label = "Direction Arrows",
                        selectedLabel = el.trackDirection.label,
                        options = TrackDirection.entries.map { it to it.label },
                        onSelect = { dir -> onUpdate(true) { it.copy(trackDirection = dir) } }
                    )
                    SettingSwitchRow(
                        label = "Show Track Sleepers",
                        checked = el.showSleepers,
                        onCheckedChange = { checked -> onUpdate(true) { it.copy(showSleepers = checked) } }
                    )
                }
                Column {
                    Text(
                        text = "Length / Width (${el.w.roundToInt()}u)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.w.coerceIn(100f, 1180f),
                        onValueChange = { w -> onUpdate(false) { it.copy(w = w) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = 100f..1180f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
                if (el.type == ElementType.SIDING_LOOP) {
                    Column {
                        Text(
                            text = "Loop Offset / Depth (${el.h.roundToInt()}u)",
                            color = Slate400,
                            fontSize = 11.sp
                        )
                        Slider(
                            value = el.h.coerceIn(-180f, 240f),
                            onValueChange = { h -> onUpdate(false) { it.copy(h = h) } },
                            onValueChangeFinished = { onUpdate(true) { it } },
                            valueRange = -180f..240f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricBlue,
                                activeTrackColor = ElectricBlue
                            )
                        )
                    }
                } else if (el.type.isCrossover()) {
                    Column {
                        Text(
                            text = "Vertical Span (${el.h.roundToInt()}u)",
                            color = Slate400,
                            fontSize = 11.sp
                        )
                        Slider(
                            value = el.h.coerceIn(60f, 260f),
                            onValueChange = { h -> onUpdate(false) { it.copy(h = h) } },
                            onValueChangeFinished = { onUpdate(true) { it } },
                            valueRange = 60f..260f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricBlue,
                                activeTrackColor = ElectricBlue
                            )
                        )
                    }
                }
            }

            else -> {
                if (el.type.isPlatform()) {
                    CadTextField(
                        label = "Platform Name",
                        value = el.label.orEmpty(),
                        onValueChange = { lbl -> onUpdate(false) { it.copy(label = lbl) } },
                        testTag = "insp_el_label",
                        onCommitHistory = onCommitHistory
                    )
                    CadTextField(
                        label = "Station Building Name",
                        value = el.sublabel.orEmpty(),
                        onValueChange = { sub -> onUpdate(false) { it.copy(sublabel = sub) } },
                        testTag = "insp_el_sublabel",
                        onCommitHistory = onCommitHistory
                    )
                }
                val minW = if (el.type == ElementType.FOOTBRIDGE) 28f else 80f
                val maxW = if (el.type == ElementType.FOOTBRIDGE) 120f else 880f
                Column {
                    Text(
                        text = "Width (${el.w.roundToInt()}u)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.w.coerceIn(minW, maxW),
                        onValueChange = { w -> onUpdate(false) { it.copy(w = w) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = minW..maxW,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
                val minH = if (el.type == ElementType.FOOTBRIDGE) 80f else 24f
                val maxH = if (el.type == ElementType.FOOTBRIDGE) 340f else 140f
                Column {
                    Text(
                        text = "Height (${el.h.roundToInt()}u)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = el.h.coerceIn(minH, maxH),
                        onValueChange = { h -> onUpdate(false) { it.copy(h = h) } },
                        onValueChangeFinished = { onUpdate(true) { it } },
                        valueRange = minH..maxH,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue
                        )
                    )
                }
            }
        }

        DeleteInspectorButton("Delete Element", onDelete)
    }
}

@Composable
private fun DeleteInspectorButton(label: String, onDelete: () -> Unit) {
    OutlinedButton(
        onClick = onDelete,
        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RoseAlert.copy(alpha = 0.14f),
            contentColor = Color(0xFFFDA4AF)
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inspector_delete_btn")
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CadTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    mono: Boolean = false,
    testTag: String,
    onCommitHistory: () -> Unit = {}
) {
    var hadFocus by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Slate400, fontSize = 11.sp)
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.uppercase()) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = if (mono) JetBrainsMonoFontFamily else null
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Slate900,
                unfocusedContainerColor = Slate900,
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = Slate700
            ),
            shape = RoundedCornerShape(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (hadFocus && !state.isFocused) {
                        onCommitHistory()
                    }
                    hadFocus = state.isFocused
                }
                .testTag(testTag)
        )
    }
}

@Composable
private fun <T> CadDropdown(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Slate400, fontSize = 11.sp)
        Box {
            Surface(
                onClick = { expanded = true },
                color = Slate900,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedLabel,
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text, fontSize = 12.sp) },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Slate300, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricBlue
            )
        )
    }
}
