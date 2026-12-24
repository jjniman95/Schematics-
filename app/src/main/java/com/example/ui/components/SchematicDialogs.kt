package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FacingDirection
import com.example.model.InkColorOption
import com.example.model.LabelStyle
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackLine
import com.example.render.SchematicCanvasRenderer
import com.example.render.SchematicTypefaces
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueprintPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import kotlin.math.roundToInt

@Composable
fun AddSignalDialog(
    signalType: SignalType,
    onDismiss: () -> Unit,
    onConfirm: (
        number: String,
        track: TrackLine,
        facing: FacingDirection,
        note: String,
        placement: SignalPlacement,
        customName: String
    ) -> Unit
) {
    val context = LocalContext.current
    val typefaces = remember(context) { SchematicTypefaces.load(context) }

    var number by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var track by remember { mutableStateOf(TrackLine.UP) }
    var facing by remember { mutableStateOf(FacingDirection.RIGHT) }
    var placement by remember { mutableStateOf(SignalPlacement.ABOVE) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = Color.White,
        title = {
            Column {
                Text("Add ${signalType.longName}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${signalType.sinhalaName} — Choose facing icon, number & track.",
                    color = Slate400,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Hooded Signal Preview Card
                Surface(
                    color = BlueprintPaper,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 76.dp, height = 88.dp)) {
                            drawIntoCanvas { canvas ->
                                SchematicCanvasRenderer.renderSignalPreview(
                                    canvas = canvas.nativeCanvas,
                                    type = signalType,
                                    facing = facing,
                                    placement = placement,
                                    width = size.width,
                                    height = size.height,
                                    typefaces = typefaces
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = signalType.shortTitle,
                                color = Color(0xFF0F172A),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = signalType.description,
                                color = Color(0xFF334155),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${facing.label} • ${placement.label}",
                                color = Color(0xFF1E3A8A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Visual Signal Facing Selector (icons face Left or Right like uploaded reference)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Signal Facing Direction", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FacingOptionCard(
                            label = "← Facing Left",
                            sublabel = "Galle / Matara",
                            signalType = signalType,
                            facing = FacingDirection.LEFT,
                            selected = facing == FacingDirection.LEFT,
                            typefaces = typefaces,
                            onClick = { facing = FacingDirection.LEFT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("facing_left_card")
                        )
                        FacingOptionCard(
                            label = "Facing Right →",
                            sublabel = "Colombo Fort",
                            signalType = signalType,
                            facing = FacingDirection.RIGHT,
                            selected = facing == FacingDirection.RIGHT,
                            typefaces = typefaces,
                            onClick = { facing = FacingDirection.RIGHT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("facing_right_card")
                        )
                    }
                }

                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.uppercase() },
                    label = { Text("Signal Number / ID (Plate)", fontSize = 12.sp) },
                    placeholder = { Text("e.g., 54, 27, 66, 236, 1", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = TextStyle(color = Color.White, fontFamily = JetBrainsMonoFontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate800,
                        unfocusedContainerColor = Slate800,
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = Slate700
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("modal_signal_number")
                )

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it.uppercase() },
                    label = { Text("Custom Name (Display on Canvas)", fontSize = 12.sp) },
                    placeholder = { Text("OPTIONAL — LEAVE BLANK FOR NO NAME ON CANVAS", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate800,
                        unfocusedContainerColor = Slate800,
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = Slate700
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("modal_signal_custom_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalDropdown(
                        label = "Track Reference",
                        selected = track.label,
                        items = TrackLine.entries.map { it to it.label },
                        onSelect = { tr ->
                            track = tr
                            placement = if (tr == TrackLine.DOWN) SignalPlacement.ABOVE else SignalPlacement.BELOW
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ModalDropdown(
                        label = "Post Side",
                        selected = placement.label,
                        items = SignalPlacement.entries.map { it to it.label },
                        onSelect = { placement = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.uppercase() },
                    label = { Text("Optional Sub-Note", fontSize = 12.sp) },
                    placeholder = { Text("e.g., WRONG LINE / FACING FOT SIDE", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate800,
                        unfocusedContainerColor = Slate800,
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = Slate700
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("modal_signal_note")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(number, track, facing, note, placement, customName) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.testTag("confirm_add_signal_btn")
            ) {
                Text("Place Signal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Slate300)
            }
        }
    )
}

@Composable
private fun FacingOptionCard(
    label: String,
    sublabel: String,
    signalType: SignalType,
    facing: FacingDirection,
    selected: Boolean,
    typefaces: SchematicTypefaces,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) ElectricBlue.copy(alpha = 0.22f) else Slate800,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ElectricBlue else Slate700),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 62.dp, height = 66.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BlueprintPaper),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(width = 58.dp, height = 62.dp)) {
                    drawIntoCanvas { canvas ->
                        SchematicCanvasRenderer.renderSignalPreview(
                            canvas = canvas.nativeCanvas,
                            type = signalType,
                            facing = facing,
                            placement = SignalPlacement.ABOVE,
                            width = size.width,
                            height = size.height,
                            typefaces = typefaces
                        )
                    }
                }
            }
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sublabel,
                color = Slate400,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AddHandNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (text: String, style: LabelStyle, colorHex: Long, fontSize: Float) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(LabelStyle.HAND) }
    var colorHex by remember { mutableLongStateOf(InkColorOption.DARK.hex) }
    var fontSize by remember { mutableFloatStateOf(22f) }

    val presets = listOf(
        "WRONGLINE →",
        "← WRONGLINE",
        "← TO GALLE / MATARA",
        "TO COLOMBO FORT →",
        "FACING FOT SIDE"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = Color.White,
        title = {
            Column {
                Text("Add Hand Note Anywhere", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Type a note or pick a quick SLR preset, then drag anywhere on the canvas.",
                    color = Slate400,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.uppercase() },
                    label = { Text("Note Text", fontSize = 12.sp) },
                    placeholder = { Text("e.g., WRONG LINE / FACING FOT SIDE", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate800,
                        unfocusedContainerColor = Slate800,
                        focusedBorderColor = AmberGold,
                        unfocusedBorderColor = Slate700
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("modal_hand_note_text")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Quick Presets", color = Slate400, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Surface(
                                onClick = { text = preset },
                                color = Slate800,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Slate700)
                            ) {
                                Text(
                                    text = preset,
                                    color = Slate300,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Font Style", color = Slate400, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LabelStyle.entries.forEach { st ->
                            val active = st == style
                            Surface(
                                onClick = { style = st },
                                color = if (active) ElectricBlue else Slate800,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (active) ElectricBlue else Slate700),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = st.label,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ink Color", color = Slate400, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InkColorOption.entries.forEach { opt ->
                            val selected = opt.hex == colorHex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(opt.hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Slate500,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = opt.hex }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "Font Size (${fontSize.roundToInt()}sp)",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 14f..34f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberGold,
                            activeTrackColor = AmberGold
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text, style, colorHex, fontSize) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.testTag("confirm_add_hand_note_btn")
            ) {
                Text("Place Hand Note")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Slate300)
            }
        }
    )
}

@Composable
fun ExportBlueprintDialog(
    drawingNo: String,
    onSavePng: () -> Unit,
    onSaveJpg: () -> Unit,
    onSaveSvg: () -> Unit,
    onSharePng: () -> Unit,
    onShareJpg: () -> Unit,
    onShareSvg: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        title = {
            Column {
                Text("Export Engineering Blueprint", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Drawing: $drawingNo", color = Slate400, fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onSavePng(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.fillMaxWidth().testTag("export_save_png_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save High-Res PNG (2560×1440)")
                }

                Button(
                    onClick = { onSaveJpg(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                    modifier = Modifier.fillMaxWidth().testTag("export_save_jpg_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save High-Res JPG (2560×1440)")
                }

                Button(
                    onClick = { onSaveSvg(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    modifier = Modifier.fillMaxWidth().testTag("export_save_svg_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save Vector SVG (1280×720)")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onSharePng(); onDismiss() },
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.weight(1f).testTag("export_share_png_btn")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = Slate300)
                        Spacer(Modifier.size(4.dp))
                        Text("PNG", fontSize = 11.sp, color = Slate300, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onShareJpg(); onDismiss() },
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.weight(1f).testTag("export_share_jpg_btn")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = Slate300)
                        Spacer(Modifier.size(4.dp))
                        Text("JPG", fontSize = 11.sp, color = Slate300, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onShareSvg(); onDismiss() },
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.weight(1f).testTag("export_share_svg_btn")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = Slate300)
                        Spacer(Modifier.size(4.dp))
                        Text("SVG", fontSize = 11.sp, color = Slate300, maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Slate300)
            }
        }
    )
}

@Composable
private fun <T> ModalDropdown(
    label: String,
    selected: String,
    items: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Slate400, fontSize = 11.sp)
        Box {
            Surface(
                onClick = { expanded = true },
                color = Slate800,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(selected, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { (value, text) ->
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
