package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DrawTool
import com.example.model.ElementType
import com.example.model.InkColorOption
import com.example.model.InteractionMode
import com.example.model.SignalCategory
import com.example.model.SignalType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalYellow
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate950

@Composable
fun ModeSwitcherBar(
    currentMode: InteractionMode,
    onModeSelected: (InteractionMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Slate950,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Slate800)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            InteractionMode.entries.forEach { mode ->
                val active = mode == currentMode
                Surface(
                    onClick = { onModeSelected(mode) },
                    color = if (active) ElectricBlue else Color.Transparent,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_${mode.name.lowercase()}_btn")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (active) Color.White else Slate400,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignalPalettesSection(
    onSignalSelected: (SignalType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorLightSignals = SignalType.entries.filter { it.category == SignalCategory.COLOR_LIGHT }
    val semaphoreSignals = SignalType.entries.filter { it.category == SignalCategory.SEMAPHORE }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "COLOR-LIGHT SIGNALS",
                color = Slate400,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap to place",
                color = Slate500,
                fontSize = 10.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            colorLightSignals.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { sigType ->
                        SignalPaletteCard(
                            signalType = sigType,
                            onClick = { onSignalSelected(sigType) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SEMAPHORE SIGNALS",
                color = AmberGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "SLR Mechanical",
                color = Slate500,
                fontSize = 10.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            semaphoreSignals.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { sigType ->
                        SignalPaletteCard(
                            signalType = sigType,
                            onClick = { onSignalSelected(sigType) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalPaletteCard(
    signalType: SignalType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSem = signalType.category == SignalCategory.SEMAPHORE
    Surface(
        onClick = onClick,
        color = Slate800.copy(alpha = 0.85f),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, Slate700),
        modifier = modifier.testTag("add_signal_${signalType.code.lowercase()}_btn")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isSem) {
                ColorLightThumbnail(signalType)
            } else {
                SemaphoreThumbnail(signalType)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = signalType.shortTitle,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isSem) signalType.sinhalaName else signalType.description,
                    color = Slate400,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ColorLightThumbnail(type: SignalType) {
    Canvas(modifier = Modifier.size(width = 18.dp, height = 28.dp)) {
        val w = size.width
        val h = size.height
        val housingColor = Color(0xFF0F172A)
        val hoodColor = Color(0xFF020617)
        val bodyW = w * 0.62f
        val bodyX = w * 0.12f

        fun drawHoodDot(cy: Float, r: Float, color: Color) {
            val cx = bodyX + bodyW * 0.5f
            drawCircle(color = color, radius = r, center = Offset(cx, cy))
            val hood = Path().apply {
                moveTo(cx - r * 0.2f, cy - r * 1.15f)
                lineTo(cx + r * 2.2f, cy - r * 0.65f)
                lineTo(cx + r * 1.6f, cy + r * 0.05f)
                lineTo(cx - r * 0.2f, cy - r * 0.35f)
                close()
            }
            drawPath(hood, hoodColor)
        }

        // Small post
        drawRect(Slate400, Offset(bodyX + bodyW * 0.42f, h * 0.72f), Size(bodyW * 0.16f, h * 0.26f))

        when (type) {
            SignalType.HCS -> {
                // 4-Unit stacked miniature
                drawRoundRect(housingColor, Offset(bodyX, h * 0.02f), Size(bodyW, h * 0.30f), CornerRadius(3f, 3f))
                drawHoodDot(h * 0.08f, 1.5f, SignalRed)
                drawHoodDot(h * 0.17f, 1.5f, SignalYellow)
                drawHoodDot(h * 0.26f, 1.5f, SignalGreen)

                drawRoundRect(housingColor, Offset(bodyX, h * 0.34f), Size(bodyW, h * 0.20f), CornerRadius(2.5f, 2.5f))
                drawHoodDot(h * 0.40f, 1.4f, SignalYellow)
                drawHoodDot(h * 0.49f, 1.4f, SignalGreen)

                drawCircle(housingColor, radius = 3.2f, center = Offset(bodyX + bodyW * 0.5f, h * 0.61f))
                drawHoodDot(h * 0.61f, 1.5f, SignalYellow)

                drawRoundRect(housingColor, Offset(bodyX - 1f, h * 0.69f), Size(bodyW + 2f, h * 0.16f), CornerRadius(2f, 2f))
                drawCircle(Color.White, radius = 1.1f, center = Offset(bodyX + bodyW * 0.5f, h * 0.74f))
                drawCircle(Color.White, radius = 1.1f, center = Offset(bodyX + bodyW * 0.25f, h * 0.80f))
                drawCircle(Color.White, radius = 1.1f, center = Offset(bodyX + bodyW * 0.75f, h * 0.80f))
            }

            SignalType.HCS2 -> {
                // 2-Unit stacked: 3-aspect top + 2-aspect lower
                drawRoundRect(housingColor, Offset(bodyX, h * 0.04f), Size(bodyW, h * 0.38f), CornerRadius(3.5f, 3.5f))
                drawHoodDot(h * 0.12f, 1.8f, SignalRed)
                drawHoodDot(h * 0.23f, 1.8f, SignalYellow)
                drawHoodDot(h * 0.34f, 1.8f, SignalGreen)

                drawRoundRect(housingColor, Offset(bodyX, h * 0.46f), Size(bodyW, h * 0.26f), CornerRadius(3f, 3f))
                drawHoodDot(h * 0.54f, 1.7f, SignalYellow)
                drawHoodDot(h * 0.64f, 1.7f, SignalGreen)
            }

            SignalType.LCS -> {
                drawRoundRect(housingColor, Offset(bodyX, h * 0.10f), Size(bodyW, h * 0.56f), CornerRadius(4f, 4f))
                drawHoodDot(h * 0.22f, 2.0f, SignalRed)
                drawHoodDot(h * 0.38f, 2.0f, SignalYellow)
                drawHoodDot(h * 0.54f, 2.0f, SignalGreen)
            }

            SignalType.AB -> {
                drawRoundRect(housingColor, Offset(bodyX, h * 0.16f), Size(bodyW, h * 0.50f), CornerRadius(4f, 4f))
                drawHoodDot(h * 0.31f, 2.1f, SignalRed)
                drawHoodDot(h * 0.51f, 2.1f, SignalGreen)
            }

            SignalType.AA -> {
                drawRoundRect(housingColor, Offset(bodyX - 1.5f, h * 0.16f), Size(bodyW, h * 0.50f), CornerRadius(4f, 4f))
                drawHoodDot(h * 0.31f, 1.9f, SignalRed)
                drawHoodDot(h * 0.51f, 1.9f, SignalYellow)
                drawRoundRect(housingColor, Offset(bodyX + bodyW, h * 0.28f), Size(bodyW * 0.65f, h * 0.32f), CornerRadius(2.5f, 2.5f))
                drawCircle(SignalYellow, radius = 1.5f, center = Offset(bodyX + bodyW * 1.32f, h * 0.44f))
            }

            SignalType.GS -> {
                drawRoundRect(housingColor, Offset(bodyX - 1f, h * 0.12f), Size(bodyW + 2f, h * 0.58f), CornerRadius(3f, 3f))
                drawCircle(SignalRed, radius = 2.0f, center = Offset(bodyX + bodyW * 0.5f, h * 0.28f))
                drawCircle(SignalGreen, radius = 2.0f, center = Offset(bodyX + bodyW * 0.5f, h * 0.52f))
            }

            SignalType.GW -> {
                // Gate Warning: yellow top, white W center, green bottom, X crossbuck below
                drawRoundRect(housingColor, Offset(bodyX - 1f, h * 0.04f), Size(bodyW + 2f, h * 0.56f), CornerRadius(3f, 3f))
                drawHoodDot(h * 0.15f, 1.8f, SignalYellow)
                drawLine(Color.White, Offset(w * 0.27f, h * 0.27f), Offset(w * 0.34f, h * 0.37f), strokeWidth = 1.6f)
                drawLine(Color.White, Offset(w * 0.34f, h * 0.37f), Offset(w * 0.42f, h * 0.29f), strokeWidth = 1.6f)
                drawLine(Color.White, Offset(w * 0.42f, h * 0.29f), Offset(w * 0.50f, h * 0.37f), strokeWidth = 1.6f)
                drawLine(Color.White, Offset(w * 0.50f, h * 0.37f), Offset(w * 0.57f, h * 0.27f), strokeWidth = 1.6f)
                drawHoodDot(h * 0.49f, 1.8f, SignalGreen)
                drawLine(Color.White, Offset(w * 0.20f, h * 0.65f), Offset(w * 0.68f, h * 0.90f), strokeWidth = 2.2f)
                drawLine(Color.White, Offset(w * 0.68f, h * 0.65f), Offset(w * 0.20f, h * 0.90f), strokeWidth = 2.2f)
            }

            SignalType.COL -> {
                // Call-On 3-light chamfered housing
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.80f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.88f, h * 0.54f)
                    lineTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.32f, h * 0.18f)
                    lineTo(w * 0.12f, h * 0.40f)
                    close()
                }
                drawPath(p, housingColor)
                drawCircle(Slate500, radius = 1.8f, center = Offset(w * 0.44f, h * 0.34f))
                drawCircle(Color.White, radius = 2.0f, center = Offset(w * 0.30f, h * 0.65f))
                drawCircle(Color.White, radius = 2.0f, center = Offset(w * 0.70f, h * 0.65f))
            }

            else -> Unit
        }
    }
}

@Composable
private fun SemaphoreThumbnail(type: SignalType) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val postColor = Slate400
        when (type) {
            SignalType.SEM -> {
                drawLine(postColor, Offset(w * 0.65f, h * 0.15f), Offset(w * 0.65f, h * 0.92f), strokeWidth = 2.5f)
                drawRect(SignalRed, Offset(w * 0.12f, h * 0.28f), Size(w * 0.58f, h * 0.17f))
                drawRect(Color.White, Offset(w * 0.24f, h * 0.28f), Size(w * 0.08f, h * 0.17f))
                drawCircle(SignalGreen, radius = 2.5f, center = Offset(w * 0.72f, h * 0.36f))
            }
            SignalType.DIST -> {
                drawLine(postColor, Offset(w * 0.65f, h * 0.15f), Offset(w * 0.65f, h * 0.92f), strokeWidth = 2.5f)
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.28f)
                    lineTo(w * 0.7f, h * 0.28f)
                    lineTo(w * 0.7f, h * 0.45f)
                    lineTo(w * 0.12f, h * 0.45f)
                    lineTo(w * 0.22f, h * 0.365f)
                    close()
                }
                drawPath(p, SignalYellow)
                drawCircle(SignalGreen, radius = 2.5f, center = Offset(w * 0.72f, h * 0.36f))
            }
            SignalType.BRK -> {
                drawLine(postColor, Offset(w * 0.52f, h * 0.64f), Offset(w * 0.52f, h * 0.92f), strokeWidth = 2.5f)
                drawLine(postColor, Offset(w * 0.28f, h * 0.64f), Offset(w * 0.76f, h * 0.64f), strokeWidth = 2.5f)
                drawLine(postColor, Offset(w * 0.28f, h * 0.36f), Offset(w * 0.28f, h * 0.64f), strokeWidth = 2f)
                drawLine(postColor, Offset(w * 0.76f, h * 0.20f), Offset(w * 0.76f, h * 0.64f), strokeWidth = 2f)
                drawRect(SignalRed, Offset(w * 0.10f, h * 0.38f), Size(w * 0.32f, h * 0.12f))
                drawRect(SignalRed, Offset(w * 0.54f, h * 0.24f), Size(w * 0.36f, h * 0.12f))
            }
            SignalType.CALL -> {
                drawLine(postColor, Offset(w * 0.65f, h * 0.12f), Offset(w * 0.65f, h * 0.92f), strokeWidth = 2.5f)
                drawRect(SignalRed, Offset(w * 0.12f, h * 0.22f), Size(w * 0.58f, h * 0.15f))
                drawRect(SignalRed, Offset(w * 0.28f, h * 0.50f), Size(w * 0.42f, h * 0.12f))
            }
            SignalType.COACT -> {
                drawLine(postColor, Offset(w * 0.65f, h * 0.12f), Offset(w * 0.65f, h * 0.92f), strokeWidth = 2.5f)
                drawRect(SignalRed, Offset(w * 0.12f, h * 0.22f), Size(w * 0.58f, h * 0.14f))
                drawRect(SignalRed, Offset(w * 0.12f, h * 0.48f), Size(w * 0.58f, h * 0.14f))
            }
            SignalType.TRAP -> {
                drawLine(postColor, Offset(w * 0.65f, h * 0.15f), Offset(w * 0.65f, h * 0.92f), strokeWidth = 2.5f)
                drawRect(SignalRed, Offset(w * 0.12f, h * 0.36f), Size(w * 0.58f, h * 0.15f))
                drawLine(Color.White, Offset(w * 0.25f, h * 0.22f), Offset(w * 0.42f, h * 0.22f), strokeWidth = 2f)
                drawLine(Color.White, Offset(w * 0.335f, h * 0.22f), Offset(w * 0.335f, h * 0.58f), strokeWidth = 2f)
            }
            SignalType.DISC -> {
                // Ground disc with red bar and side counterweight
                drawRect(postColor, Offset(w * 0.42f, h * 0.52f), Size(w * 0.16f, h * 0.38f))
                drawRect(postColor, Offset(w * 0.24f, h * 0.86f), Size(w * 0.52f, h * 0.08f))
                drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.22f, h * 0.68f))
                drawCircle(Color.White, radius = w * 0.25f, center = Offset(w * 0.54f, h * 0.36f))
                drawRect(SignalRed, Offset(w * 0.30f, h * 0.31f), Size(w * 0.48f, h * 0.10f))
                drawCircle(SignalGreen, radius = 1.8f, center = Offset(w * 0.54f, h * 0.21f))
            }
            SignalType.GLAMP -> {
                // Ground lamp lantern on pedestal
                val ped = Path().apply {
                    moveTo(w * 0.32f, h * 0.90f)
                    lineTo(w * 0.68f, h * 0.90f)
                    lineTo(w * 0.58f, h * 0.60f)
                    lineTo(w * 0.42f, h * 0.60f)
                    close()
                }
                drawPath(ped, postColor)
                drawRect(Color(0xFF0F172A), Offset(w * 0.30f, h * 0.28f), Size(w * 0.40f, h * 0.32f))
                val roof = Path().apply {
                    moveTo(w * 0.22f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.78f, h * 0.28f)
                    close()
                }
                drawPath(roof, postColor)
                drawCircle(SignalGreen, radius = 3.2f, center = Offset(w * 0.50f, h * 0.44f))
            }
            else -> Unit
        }
    }
}

@Composable
fun PlatformsAndCalloutSection(
    drawTool: DrawTool,
    drawColorHex: Long,
    showAnnotations: Boolean,
    onAddElement: (ElementType) -> Unit,
    onOpenAddHandNote: () -> Unit,
    onAddQuickArrow: (Float) -> Unit,
    onDrawToolSelected: (DrawTool) -> Unit,
    onDrawColorSelected: (Long) -> Unit,
    onToggleAnnotations: (Boolean) -> Unit,
    onUndoAnnotation: () -> Unit,
    onClearAnnotations: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Movable Hand Notes & Arrows (place and drag anywhere on blueprint)
        Text(
            text = "HAND NOTES & ARROWS (MOVE ANYWHERE)",
            color = AmberGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onOpenAddHandNote,
                color = AmberGold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("add_hand_note_btn")
            ) {
                Text(
                    text = "+ Hand Note (Text)",
                    color = AmberGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp)
                )
            }
            Surface(
                onClick = { onAddQuickArrow(0f) },
                color = EmeraldAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_arrow_right_btn")
            ) {
                Text(
                    text = "+ Arrow (→)",
                    color = Color(0xFF6EE7B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
            Surface(
                onClick = { onAddQuickArrow(180f) },
                color = EmeraldAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_arrow_left_btn")
            ) {
                Text(
                    text = "+ Arrow (←)",
                    color = Color(0xFF6EE7B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
        }

        Text(
            text = "ADD PLATFORMS & TRACKS",
            color = Slate400,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )

        val elementItems = listOf(
            ElementType.TRACK_LINE to "+ Free Track Line (↔)",
            ElementType.SIDING_LOOP to "+ Loop / Siding Track",
            ElementType.PLATFORM_SIDE_DOWN to "+ Platform 1 (Land)",
            ElementType.PLATFORM_SIDE_UP to "+ Platform 2 (Sea)",
            ElementType.PLATFORM_ISLAND to "+ Island Platform",
            ElementType.FOOTBRIDGE to "+ Footbridge",
            ElementType.CROSSOVER_DOWN_TO_UP to "+ Crossover (\\)",
            ElementType.CROSSOVER_UP_TO_DOWN to "+ Crossover (/)",
            ElementType.SCISSORS_CROSSOVER to "+ Scissors (X)",
            ElementType.DIRECTION_ARROW to "+ Rotatable Arrow"
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            elementItems.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { (type, label) ->
                        val isArrow = type == ElementType.DIRECTION_ARROW
                        Surface(
                            onClick = { onAddElement(type) },
                            color = Slate800.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Slate700),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_element_${type.name.lowercase()}_btn")
                        ) {
                            Text(
                                text = label,
                                color = if (isArrow) Color(0xFF6EE7B7) else Slate300,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hand-Drawn Callout Pen Controls
        Surface(
            color = Slate950.copy(alpha = 0.88f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Slate800),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "HAND-DRAWN CALLOUT TOOLS",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap Pen / Arrow / Oval to draw anywhere on blueprint",
                            color = Slate500,
                            fontSize = 9.sp
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onToggleAnnotations(!showAnnotations) }
                    ) {
                        Checkbox(
                            checked = showAnnotations,
                            onCheckedChange = onToggleAnnotations,
                            colors = CheckboxDefaults.colors(checkedColor = ElectricBlue),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Show", color = Slate400, fontSize = 11.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DrawTool.entries.forEach { tool ->
                        val active = tool == drawTool
                        Surface(
                            onClick = { onDrawToolSelected(tool) },
                            color = if (active) ElectricBlue else Slate800,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draw_tool_${tool.name.lowercase()}_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tool.label,
                                    color = if (active) Color.White else Slate300,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InkColorOption.entries.forEach { opt ->
                            val selected = opt.hex == drawColorHex
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(opt.hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Slate500,
                                        shape = CircleShape
                                    )
                                    .clickable { onDrawColorSelected(opt.hex) }
                                    .testTag("ink_color_${opt.name.lowercase()}_btn")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Undo Ink",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onUndoAnnotation)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("undo_ink_btn")
                        )
                        Text(
                            text = "Clear Ink",
                            color = RoseAlert,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onClearAnnotations)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("clear_ink_btn")
                        )
                    }
                }
            }
        }
    }
}
