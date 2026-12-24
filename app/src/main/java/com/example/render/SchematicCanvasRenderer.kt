package com.example.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.core.content.res.ResourcesCompat
import java.io.File
import com.example.R
import com.example.model.AnnotationItem
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.LOGICAL_HEIGHT
import com.example.model.LOGICAL_WIDTH
import com.example.model.LabelStyle
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SelectedTarget
import com.example.model.SignalAspect
import com.example.model.SignalCategory
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackDirection
import com.example.model.DOWN_Y
import com.example.model.UP_Y
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class SchematicTypefaces(
    val interRegular: Typeface,
    val interBold: Typeface,
    val monoBold: Typeface,
    val caveatBold: Typeface
) {
    companion object {
        fun load(context: Context): SchematicTypefaces {
            val inter = try {
                ResourcesCompat.getFont(context, R.font.inter)
            } catch (_: Exception) {
                null
            } ?: Typeface.SANS_SERIF

            val mono = try {
                ResourcesCompat.getFont(context, R.font.jetbrains_mono)
            } catch (_: Exception) {
                null
            } ?: Typeface.MONOSPACE

            val caveat = try {
                ResourcesCompat.getFont(context, R.font.caveat)
            } catch (_: Exception) {
                null
            } ?: Typeface.SERIF

            return SchematicTypefaces(
                interRegular = Typeface.create(inter, Typeface.NORMAL),
                interBold = Typeface.create(inter, Typeface.BOLD),
                monoBold = Typeface.create(mono, Typeface.BOLD),
                caveatBold = Typeface.create(caveat, Typeface.BOLD)
            )
        }
    }
}

object SchematicCanvasRenderer {

    private val colorPaper = Color.parseColor("#F8FBFF")
    private val colorMinorGrid = Color.parseColor("#E2ECF7")
    private val colorMajorGrid = Color.parseColor("#CBD9EB")
    private val colorNavy = Color.parseColor("#132D54")
    private val colorRail = Color.parseColor("#16325C")
    private val colorSubtitle = Color.parseColor("#CBD5E1")
    private val colorSleeper = Color.parseColor("#94A3B8")
    private val colorPlatform = Color.parseColor("#E2E8F0")
    private val colorBuilding = Color.parseColor("#F1F5F9")
    private val colorSlateDark = Color.parseColor("#0F172A")
    private val colorSlate800 = Color.parseColor("#1E293B")
    private val colorSlate600 = Color.parseColor("#475569")
    private val colorSlate700 = Color.parseColor("#334155")
    private val colorSlate500 = Color.parseColor("#64748B")
    private val colorSelection = Color.parseColor("#2563EB")
    private val colorRedOn = Color.parseColor("#EF4444")
    private val colorRedSem = Color.parseColor("#DC2626")
    private val colorRedOff = Color.parseColor("#451A1A")
    private val colorYellowOn = Color.parseColor("#FACC15")
    private val colorYellowOff = Color.parseColor("#422006")
    private val colorGreenOn = Color.parseColor("#22C55E")
    private val colorGreenOff = Color.parseColor("#052E16")

    private val backdropCache = object : LruCache<String, Bitmap>(4) {}

    private fun getCachedBackdrop(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        backdropCache.get(path)?.let { bmp ->
            if (!bmp.isRecycled) return bmp
            backdropCache.remove(path)
        }
        val file = File(path)
        if (!file.exists()) return null
        val decoded = BitmapFactory.decodeFile(path) ?: return null
        backdropCache.put(path, decoded)
        return decoded
    }

    fun exportToBitmap(
        state: SchematicState,
        typefaces: SchematicTypefaces,
        width: Int = 2560,
        height: Int = 1440
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.save()
        canvas.scale(width / LOGICAL_WIDTH, height / LOGICAL_HEIGHT)
        render(canvas, state, selected = null, typefaces = typefaces)
        canvas.restore()
        return bitmap
    }

    fun render(
        canvas: Canvas,
        state: SchematicState,
        selected: SelectedTarget?,
        typefaces: SchematicTypefaces
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Blueprint Paper & Grid
        fillPaint.color = colorPaper
        canvas.drawRect(0f, 0f, LOGICAL_WIDTH, LOGICAL_HEIGHT, fillPaint)

        strokePaint.color = colorMinorGrid
        strokePaint.strokeWidth = 0.8f
        var gx = 20f
        while (gx < LOGICAL_WIDTH) {
            if ((gx % 100f) != 0f) {
                canvas.drawLine(gx, 0f, gx, LOGICAL_HEIGHT, strokePaint)
            }
            gx += 20f
        }
        var gy = 20f
        while (gy < LOGICAL_HEIGHT) {
            if ((gy % 100f) != 0f) {
                canvas.drawLine(0f, gy, LOGICAL_WIDTH, gy, strokePaint)
            }
            gy += 20f
        }

        strokePaint.color = colorMajorGrid
        strokePaint.strokeWidth = 1.3f
        gx = 100f
        while (gx < LOGICAL_WIDTH) {
            canvas.drawLine(gx, 0f, gx, LOGICAL_HEIGHT, strokePaint)
            gx += 100f
        }
        gy = 100f
        while (gy < LOGICAL_HEIGHT) {
            canvas.drawLine(0f, gy, LOGICAL_WIDTH, gy, strokePaint)
            gy += 100f
        }

        // 1b. Imported PNG Backdrop (when editing an external/legacy PNG image)
        val backdrop = getCachedBackdrop(state.backgroundImagePath)
        if (backdrop != null && backdrop.width > 0 && backdrop.height > 0) {
            val scale = min(LOGICAL_WIDTH / backdrop.width.toFloat(), LOGICAL_HEIGHT / backdrop.height.toFloat())
            val drawW = backdrop.width * scale
            val drawH = backdrop.height * scale
            val left = (LOGICAL_WIDTH - drawW) / 2f
            val top = (LOGICAL_HEIGHT - drawH) / 2f
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (state.backgroundAlpha.coerceIn(0.1f, 1f) * 255f).toInt()
            }
            canvas.drawBitmap(
                backdrop,
                Rect(0, 0, backdrop.width, backdrop.height),
                RectF(left, top, left + drawW, top + drawH),
                bmpPaint
            )
        }

        if (state.showFrame) {
            // Technical Border
            strokePaint.color = colorRail
            strokePaint.strokeWidth = 2.5f
            canvas.drawRect(14f, 14f, 1266f, 706f, strokePaint)

            // 2. SLR Navy Header
            fillPaint.color = colorNavy
            canvas.drawRect(14f, 14f, 1266f, 80f, fillPaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = typefaces.interBold
            textPaint.color = Color.WHITE
            textPaint.textSize = 21f
            canvas.drawText(state.headerTitle, 640f, 45f, textPaint)

            textPaint.color = colorSubtitle
            textPaint.textSize = 13f
            canvas.drawText(state.headerSubtitle, 640f, 68f, textPaint)
        }

        // 3. Platforms & Footbridges
        state.elements.filter {
            it.isPlatformOrBridge()
        }.forEach { el ->
            val isSel = selected is SelectedTarget.Element && selected.id == el.id
            drawElement(canvas, el, isSel, fillPaint, strokePaint, textPaint, typefaces)
        }

        // 4. Main Tracks & Free Tracks / Crossovers
        if (state.showMainTracks) {
            drawMainTracks(canvas, state, fillPaint, strokePaint, textPaint, typefaces)
        }
        state.elements.filter { it.type.isTrackStructure() }.forEach { el ->
            val isSel = selected is SelectedTarget.Element && selected.id == el.id
            drawElement(canvas, el, isSel, fillPaint, strokePaint, textPaint, typefaces)
        }

        // 5. Signals
        state.signals.forEach { sig ->
            val isSel = selected is SelectedTarget.Signal && selected.id == sig.id
            drawSignal(canvas, sig, state.hideShortCodes, isSel, fillPaint, strokePaint, textPaint, typefaces)
        }

        // 6. Text Labels & Direction Arrows
        state.elements.filter {
            it.type == ElementType.TEXT_LABEL || it.type == ElementType.DIRECTION_ARROW
        }.forEach { el ->
            val isSel = selected is SelectedTarget.Element && selected.id == el.id
            drawElement(canvas, el, isSel, fillPaint, strokePaint, textPaint, typefaces)
        }

        // 7. Hand-Drawn Callout Annotations
        if (state.showAnnotations) {
            state.annotations.forEach { ann ->
                drawAnnotation(canvas, ann, fillPaint, strokePaint)
            }
        }

        // 8. Legend Box
        if (state.showLegend) {
            drawLegend(canvas, state, fillPaint, strokePaint, textPaint, typefaces)
        }
    }

    private fun SchematicElement.isPlatformOrBridge(): Boolean =
        type.isPlatform() || type == ElementType.FOOTBRIDGE

    private fun drawMainTracks(
        canvas: Canvas,
        state: SchematicState,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        data class TrackSpec(val y: Float, val label: String, val dirRight: Boolean, val labelY: Float)
        val specs = listOf(
            TrackSpec(DOWN_Y, state.downLineLabel, false, DOWN_Y - 12f),
            TrackSpec(UP_Y, state.upLineLabel, true, UP_Y + 22f)
        )

        specs.forEach { tr ->
            if (state.showSleepers) {
                fillPaint.color = colorSleeper
                fillPaint.alpha = 140
                var sx = 44f
                while (sx <= 1236f) {
                    canvas.drawRect(sx - 2f, tr.y - 7f, sx + 2f, tr.y + 7f, fillPaint)
                    sx += 14f
                }
                fillPaint.alpha = 255
            }

            strokePaint.color = colorRail
            strokePaint.strokeWidth = 2.2f
            canvas.drawLine(40f, tr.y - 2.5f, 1240f, tr.y - 2.5f, strokePaint)
            canvas.drawLine(40f, tr.y + 2.5f, 1240f, tr.y + 2.5f, strokePaint)

            strokePaint.color = colorNavy
            strokePaint.strokeWidth = 2.4f
            strokePaint.strokeCap = Paint.Cap.ROUND
            listOf(140f, 620f, 1120f).forEach { ax ->
                drawDirectionChevron(canvas, ax, tr.y, tr.dirRight, strokePaint)
            }
            strokePaint.strokeCap = Paint.Cap.BUTT

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = typefaces.interBold
            textPaint.color = colorNavy
            textPaint.textSize = 11f
            canvas.drawText(tr.label, 640f, tr.labelY, textPaint)
        }
    }

    private fun drawDirectionChevron(canvas: Canvas, ax: Float, ty: Float, dirRight: Boolean, strokePaint: Paint) {
        val p = Path()
        if (dirRight) {
            p.moveTo(ax - 6f, ty - 6f)
            p.lineTo(ax + 4f, ty)
            p.lineTo(ax - 6f, ty + 6f)
        } else {
            p.moveTo(ax + 6f, ty - 6f)
            p.lineTo(ax - 4f, ty)
            p.lineTo(ax + 6f, ty + 6f)
        }
        canvas.drawPath(p, strokePaint)
    }

    private fun drawElement(
        canvas: Canvas,
        el: SchematicElement,
        isSelected: Boolean,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        when (el.type) {
            ElementType.TRACK_LINE -> {
                val x1 = el.x
                val x2 = el.x + el.w
                val ty = el.y

                if (isSelected) {
                    strokePaint.color = colorSelection
                    strokePaint.strokeWidth = 2f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                    canvas.drawRect(x1 - 4f, ty - 16f, x2 + 4f, ty + 16f, strokePaint)
                    strokePaint.pathEffect = null
                }

                if (el.showSleepers) {
                    fillPaint.color = colorSleeper
                    fillPaint.alpha = 140
                    var sx = x1 + 6f
                    while (sx <= x2 - 6f) {
                        canvas.drawRect(sx - 2f, ty - 7f, sx + 2f, ty + 7f, fillPaint)
                        sx += 14f
                    }
                    fillPaint.alpha = 255
                }

                strokePaint.color = colorRail
                strokePaint.strokeWidth = 2.2f
                canvas.drawLine(x1, ty - 2.5f, x2, ty - 2.5f, strokePaint)
                canvas.drawLine(x1, ty + 2.5f, x2, ty + 2.5f, strokePaint)

                strokePaint.color = colorNavy
                strokePaint.strokeWidth = 2.3f
                strokePaint.strokeCap = Paint.Cap.ROUND
                when (el.trackDirection) {
                    TrackDirection.RIGHT -> listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
                        drawDirectionChevron(canvas, x1 + el.w * frac, ty, true, strokePaint)
                    }
                    TrackDirection.LEFT -> listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
                        drawDirectionChevron(canvas, x1 + el.w * frac, ty, false, strokePaint)
                    }
                    TrackDirection.BOTH -> {
                        drawDirectionChevron(canvas, x1 + el.w * 0.22f, ty, false, strokePaint)
                        drawDirectionChevron(canvas, x1 + el.w * 0.78f, ty, true, strokePaint)
                    }
                    TrackDirection.NONE -> Unit
                }
                strokePaint.strokeCap = Paint.Cap.BUTT

                if (!el.label.isNullOrBlank()) {
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = typefaces.interBold
                    textPaint.color = colorNavy
                    textPaint.textSize = 11f
                    canvas.drawText(el.label, x1 + el.w / 2f, ty - 12f, textPaint)
                }
            }

            ElementType.SIDING_LOOP -> {
                val x1 = el.x
                val x2 = el.x + el.w
                val yBase = el.y
                val yLoop = el.y + el.h
                val ramp = el.w * 0.22f
                val midStart = x1 + ramp
                val midEnd = x2 - ramp

                if (isSelected) {
                    val topBound = min(yBase, yLoop) - 14f
                    val botBound = max(yBase, yLoop) + 18f
                    strokePaint.color = colorSelection
                    strokePaint.strokeWidth = 2f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                    canvas.drawRect(x1 - 4f, topBound, x2 + 4f, botBound, strokePaint)
                    strokePaint.pathEffect = null
                }

                if (el.showSleepers) {
                    fillPaint.color = colorSleeper
                    fillPaint.alpha = 135
                    var sx = midStart + 4f
                    while (sx <= midEnd - 4f) {
                        canvas.drawRect(sx - 2f, yLoop - 7f, sx + 2f, yLoop + 7f, fillPaint)
                        sx += 14f
                    }
                    fillPaint.alpha = 255
                }

                strokePaint.color = colorRail
                strokePaint.strokeWidth = 2.6f
                val c = ramp * 0.45f
                val loopPath = Path().apply {
                    moveTo(x1, yBase)
                    cubicTo(x1 + c, yBase, midStart - c, yLoop, midStart, yLoop)
                    lineTo(midEnd, yLoop)
                    cubicTo(midEnd + c, yLoop, x2 - c, yBase, x2, yBase)
                }
                canvas.drawPath(loopPath, strokePaint)

                strokePaint.color = colorNavy
                strokePaint.strokeWidth = 2.2f
                strokePaint.strokeCap = Paint.Cap.ROUND
                when (el.trackDirection) {
                    TrackDirection.RIGHT -> drawDirectionChevron(canvas, x1 + el.w * 0.5f, yLoop, true, strokePaint)
                    TrackDirection.LEFT -> drawDirectionChevron(canvas, x1 + el.w * 0.5f, yLoop, false, strokePaint)
                    TrackDirection.BOTH -> {
                        drawDirectionChevron(canvas, midStart + 22f, yLoop, false, strokePaint)
                        drawDirectionChevron(canvas, midEnd - 22f, yLoop, true, strokePaint)
                    }
                    TrackDirection.NONE -> Unit
                }
                strokePaint.strokeCap = Paint.Cap.BUTT

                if (!el.label.isNullOrBlank()) {
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = typefaces.interBold
                    textPaint.color = colorNavy
                    textPaint.textSize = 11f
                    val lblY = if (el.h >= 0f) yLoop + 20f else yLoop - 12f
                    canvas.drawText(el.label, x1 + el.w / 2f, lblY, textPaint)
                }
            }

            ElementType.PLATFORM_SIDE_DOWN,
            ElementType.PLATFORM_SIDE_UP,
            ElementType.PLATFORM_ISLAND -> {
                if (!el.sublabel.isNullOrBlank()) {
                    val bldY = if (el.type == ElementType.PLATFORM_SIDE_UP) el.y + el.h + 4f else el.y - 34f
                    val bldW = min(240f, el.w * 0.65f)
                    val bldX = el.x + (el.w - bldW) / 2f
                    fillPaint.color = colorBuilding
                    canvas.drawRect(bldX, bldY, bldX + bldW, bldY + 30f, fillPaint)
                    strokePaint.color = colorSlate700
                    strokePaint.strokeWidth = 1.6f
                    canvas.drawRect(bldX, bldY, bldX + bldW, bldY + 30f, strokePaint)

                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = typefaces.interBold
                    textPaint.color = colorSlateDark
                    textPaint.textSize = 11f
                    canvas.drawText(el.sublabel, el.x + el.w / 2f, bldY + 19f, textPaint)
                }

                fillPaint.color = colorPlatform
                canvas.drawRect(el.x, el.y, el.x + el.w, el.y + el.h, fillPaint)

                // Diagonal hatch strips along top & bottom edges
                canvas.save()
                strokePaint.color = colorSleeper
                strokePaint.strokeWidth = 1.2f
                val hatchTop = RectF(el.x, el.y, el.x + el.w, el.y + 6f)
                canvas.clipRect(hatchTop)
                var hx = el.x - 8f
                while (hx < el.x + el.w + 8f) {
                    canvas.drawLine(hx, el.y + 6f, hx + 6f, el.y, strokePaint)
                    hx += 8f
                }
                canvas.restore()

                canvas.save()
                val hatchBot = RectF(el.x, el.y + el.h - 6f, el.x + el.w, el.y + el.h)
                canvas.clipRect(hatchBot)
                hx = el.x - 8f
                while (hx < el.x + el.w + 8f) {
                    canvas.drawLine(hx, el.y + el.h, hx + 6f, el.y + el.h - 6f, strokePaint)
                    hx += 8f
                }
                canvas.restore()

                strokePaint.color = if (isSelected) colorSelection else colorSlate700
                strokePaint.strokeWidth = if (isSelected) 3f else 1.8f
                canvas.drawRect(el.x, el.y, el.x + el.w, el.y + el.h, strokePaint)

                textPaint.textAlign = Paint.Align.CENTER
                textPaint.typeface = typefaces.interBold
                textPaint.color = colorSlateDark
                textPaint.textSize = 12f
                canvas.drawText(el.label ?: "PLATFORM", el.x + el.w / 2f, el.y + el.h / 2f + 4f, textPaint)
            }

            ElementType.FOOTBRIDGE -> {
                fillPaint.color = colorPaper
                canvas.drawRect(el.x, el.y, el.x + el.w, el.y + el.h, fillPaint)
                strokePaint.color = if (isSelected) colorSelection else colorSlate600
                strokePaint.strokeWidth = if (isSelected) 2.8f else 1.6f
                canvas.drawRect(el.x, el.y, el.x + el.w, el.y + el.h, strokePaint)

                strokePaint.color = colorSlate500
                strokePaint.strokeWidth = 1.2f
                var sy = el.y + 6f
                while (sy < el.y + 34f) {
                    canvas.drawLine(el.x + 4f, sy, el.x + el.w - 4f, sy, strokePaint)
                    sy += 5f
                }
                sy = el.y + el.h - 32f
                while (sy < el.y + el.h - 4f) {
                    canvas.drawLine(el.x + 4f, sy, el.x + el.w - 4f, sy, strokePaint)
                    sy += 5f
                }
            }

            ElementType.CROSSOVER_DOWN_TO_UP,
            ElementType.CROSSOVER_UP_TO_DOWN,
            ElementType.SCISSORS_CROSSOVER -> {
                val x1 = el.x
                val x2 = el.x + el.w
                val topY = el.y
                val botY = el.y + el.h
                val c = el.w * 0.35f

                if (isSelected) {
                    strokePaint.color = colorSelection
                    strokePaint.strokeWidth = 2f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                    canvas.drawRect(x1, topY - 10f, x2, botY + 10f, strokePaint)
                    strokePaint.pathEffect = null
                }

                strokePaint.color = colorRail
                strokePaint.strokeWidth = 3f
                if (el.type == ElementType.CROSSOVER_DOWN_TO_UP || el.type == ElementType.SCISSORS_CROSSOVER) {
                    val p = Path().apply {
                        moveTo(x1, topY)
                        cubicTo(x1 + c, topY, x2 - c, botY, x2, botY)
                    }
                    canvas.drawPath(p, strokePaint)
                }
                if (el.type == ElementType.CROSSOVER_UP_TO_DOWN || el.type == ElementType.SCISSORS_CROSSOVER) {
                    val p = Path().apply {
                        moveTo(x1, botY)
                        cubicTo(x1 + c, botY, x2 - c, topY, x2, topY)
                    }
                    canvas.drawPath(p, strokePaint)
                }

                if (!el.label.isNullOrBlank()) {
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = typefaces.interBold
                    textPaint.color = colorNavy
                    textPaint.textSize = 10.5f
                    canvas.drawText(el.label, (x1 + x2) / 2f, topY - 10f, textPaint)
                }
            }

            ElementType.TEXT_LABEL -> {
                val isHand = el.style == LabelStyle.HAND
                val labelText = el.text ?: "Label"
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.typeface = if (isHand) typefaces.caveatBold else typefaces.interBold
                textPaint.color = el.colorHex.toInt()
                textPaint.textSize = if (isHand) el.fontSize else max(11f, el.fontSize * 0.65f)

                if (isSelected) {
                    val w = textPaint.measureText(labelText)
                    val h = textPaint.textSize
                    strokePaint.color = colorSelection
                    strokePaint.strokeWidth = 1.6f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
                    canvas.drawRect(el.x - w / 2f - 8f, el.y - h, el.x + w / 2f + 8f, el.y + 8f, strokePaint)
                    strokePaint.pathEffect = null
                }
                canvas.drawText(labelText, el.x, el.y, textPaint)
            }

            ElementType.DIRECTION_ARROW -> {
                val halfLen = max(24f, el.w / 2f)
                val isHand = el.style == LabelStyle.HAND
                val inkColor = el.colorHex.toInt()

                canvas.save()
                canvas.translate(el.x, el.y)
                canvas.rotate(el.arrowAngle)

                if (isSelected) {
                    strokePaint.color = colorSelection
                    strokePaint.strokeWidth = 1.6f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
                    canvas.drawRect(-halfLen - 8f, -16f, halfLen + 8f, 16f, strokePaint)
                    strokePaint.pathEffect = null
                }

                strokePaint.color = inkColor
                strokePaint.strokeWidth = if (isHand) 2.8f else 2.4f
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.strokeJoin = Paint.Join.ROUND
                canvas.drawLine(-halfLen, 0f, halfLen - 6f, 0f, strokePaint)

                val headLen = 13f
                val headHalfH = 6.5f
                if (isHand) {
                    val arrowHead = Path().apply {
                        moveTo(halfLen - headLen, -headHalfH)
                        lineTo(halfLen, 0f)
                        lineTo(halfLen - headLen, headHalfH)
                    }
                    canvas.drawPath(arrowHead, strokePaint)
                } else {
                    drawPolygon(
                        canvas,
                        floatArrayOf(
                            halfLen - headLen, -headHalfH,
                            halfLen, 0f,
                            halfLen - headLen, headHalfH
                        ),
                        inkColor,
                        null,
                        0f,
                        fillPaint,
                        strokePaint
                    )
                }
                strokePaint.strokeCap = Paint.Cap.BUTT
                strokePaint.strokeJoin = Paint.Join.MITER
                canvas.restore()

                if (!el.text.isNullOrBlank()) {
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = if (isHand) typefaces.caveatBold else typefaces.interBold
                    textPaint.color = inkColor
                    textPaint.textSize = if (isHand) 20f else 12.5f
                    canvas.drawText(el.text, el.x, el.y - 16f, textPaint)
                }
            }
        }
    }

    fun renderSignalPreview(
        canvas: Canvas,
        type: SignalType,
        facing: FacingDirection,
        placement: SignalPlacement = SignalPlacement.ABOVE,
        width: Float,
        height: Float,
        typefaces: SchematicTypefaces
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val previewSig = SignalItem(
            id = "preview",
            type = type,
            number = "54",
            x = 0f,
            y = 0f,
            track = com.example.model.TrackLine.DOWN,
            facing = facing,
            placement = SignalPlacement.ABOVE,
            aspect = SignalAspect.RED,
            note = ""
        )

        val contentH = when (type) {
            SignalType.HCS -> 136f
            SignalType.HCS2 -> 104f
            else -> 88f
        }
        val scale = min(width / 82f, height / (contentH + 14f))

        canvas.save()
        canvas.translate(width / 2f, height * 0.86f)
        canvas.scale(scale, scale)
        val isAbove = placement == SignalPlacement.ABOVE
        if (!isAbove) {
            canvas.translate(0f, -contentH * 0.5f)
            canvas.scale(1f, -1f)
            canvas.translate(0f, contentH * 0.5f)
        }
        drawSignalBody(canvas, previewSig, above = isAbove, fillPaint, strokePaint, textPaint, typefaces)

        // Small facing arrow beside post
        val dirSign = if (facing == FacingDirection.RIGHT) 1f else -1f
        val arrowY = -18f
        val arrowX = dirSign * 22f
        strokePaint.color = colorSlate800
        strokePaint.strokeWidth = 1.8f
        canvas.drawLine(arrowX - 7f, arrowY, arrowX + 7f, arrowY, strokePaint)
        val tri = if (facing == FacingDirection.RIGHT) {
            floatArrayOf(arrowX - 3f, arrowY - 3.2f, arrowX + 7f, arrowY, arrowX - 3f, arrowY + 3.2f)
        } else {
            floatArrayOf(arrowX + 3f, arrowY - 3.2f, arrowX - 7f, arrowY, arrowX + 3f, arrowY + 3.2f)
        }
        drawPolygon(canvas, tri, colorSlate800, null, 0f, fillPaint, strokePaint)
        canvas.restore()
    }

    private fun drawSignal(
        canvas: Canvas,
        sig: SignalItem,
        hideShortCodes: Boolean,
        isSelected: Boolean,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        val above = sig.placement == SignalPlacement.ABOVE
        val baseY = sig.y
        val postY = if (above) baseY - 12f else baseY + 12f

        if (isSelected) {
            fillPaint.color = colorSelection
            fillPaint.alpha = 32
            val cy = if (above) postY - 56f else postY + 56f
            canvas.drawCircle(sig.x, cy, 42f, fillPaint)
            fillPaint.alpha = 255
            strokePaint.color = colorSelection
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(sig.x, cy, 42f, strokePaint)
        }

        canvas.save()
        canvas.translate(sig.x, postY)
        if (!above) {
            canvas.scale(1f, -1f)
        }
        drawSignalBody(canvas, sig, above, fillPaint, strokePaint, textPaint, typefaces)
        canvas.restore()

        // Facing arrow
        val arrowY = if (above) postY - 18f else postY + 18f
        val arrowX = sig.x + if (sig.facing == FacingDirection.RIGHT) 22f else -22f
        strokePaint.color = colorSlate800
        strokePaint.strokeWidth = 1.6f
        canvas.drawLine(arrowX - 8f, arrowY, arrowX + 8f, arrowY, strokePaint)
        val tri = if (sig.facing == FacingDirection.RIGHT) {
            floatArrayOf(arrowX - 3f, arrowY - 3.2f, arrowX + 8f, arrowY, arrowX - 3f, arrowY + 3.2f)
        } else {
            floatArrayOf(arrowX + 3f, arrowY - 3.2f, arrowX - 8f, arrowY, arrowX + 3f, arrowY + 3.2f)
        }
        drawPolygon(canvas, tri, colorSlate800, null, 0f, fillPaint, strokePaint)

        // Custom Signal Name & Optional Note (no automatic signal names added)
        if (sig.customName.isNotBlank() || sig.note.isNotBlank()) {
            val labelX = sig.x + 26f
            val labelOffset = when (sig.type) {
                SignalType.HCS -> 76f
                SignalType.HCS2 -> 66f
                else -> 58f
            }
            val labelBaseY = if (above) postY - labelOffset else postY + labelOffset - 10f

            textPaint.textAlign = Paint.Align.LEFT
            if (sig.note.isNotBlank()) {
                textPaint.typeface = typefaces.interBold
                textPaint.color = colorSlateDark
                textPaint.textSize = 10.5f
                val noteY = if (sig.customName.isNotBlank()) labelBaseY - 13f else labelBaseY
                canvas.drawText(sig.note, labelX, noteY, textPaint)
            }

            if (sig.customName.isNotBlank()) {
                textPaint.typeface = typefaces.interBold
                textPaint.color = colorSlateDark
                textPaint.textSize = 11.5f
                canvas.drawText(sig.customName, labelX, labelBaseY, textPaint)
            }
        }
    }

    private fun drawSignalBody(
        canvas: Canvas,
        sig: SignalItem,
        above: Boolean,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        val isRed = sig.aspect == SignalAspect.RED
        val isYellow = sig.aspect == SignalAspect.YELLOW || sig.aspect == SignalAspect.DOUBLE_YELLOW
        val isDoubleYellow = sig.aspect == SignalAspect.DOUBLE_YELLOW
        val isGreen = sig.aspect == SignalAspect.GREEN
        val isShunt = sig.aspect == SignalAspect.SHUNT
        val isSemProceed = isGreen || sig.aspect == SignalAspect.YELLOW

        val redFill = if (isRed) colorRedOn else colorRedOff
        val yelFill = if (isYellow) colorYellowOn else colorYellowOff
        val grnFill = if (isGreen) colorGreenOn else colorGreenOff
        val dirSign = if (sig.facing == FacingDirection.RIGHT) 1f else -1f

        when (sig.type) {
            SignalType.HCS -> {
                // 4-Unit High Control Signal: 3-Aspect + 2-Aspect + Single-Aspect + Call-On 3-Lights
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -124f, 2f, -4f, fillPaint)

                // Red-white base marker cone
                drawPolygon(canvas, floatArrayOf(-9f, 0f, 9f, 0f, 6f, -12f, -6f, -12f), Color.WHITE, colorSlate800, 1.2f, fillPaint, strokePaint)
                strokePaint.color = colorRedSem
                strokePaint.strokeWidth = 2.5f
                canvas.drawLine(-7.5f, -4f, 7.5f, -4f, strokePaint)
                canvas.drawLine(-6.5f, -9f, 6.5f, -9f, strokePaint)

                // Number plate
                drawRoundedBox(canvas, -11f, -26f, 11f, -14f, 1.5f, Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)

                // Route sector oriented toward facing side
                drawRouteSector(canvas, -38f, dirSign, fillPaint, strokePaint)

                // Unit 4: Call-On 3-Lights Unit (-41 to -57)
                drawRoundedBox(canvas, -9.5f, -57f, 9.5f, -41f, 3.5f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                val callOnLightColor = if (isShunt) Color.WHITE else colorSlate500
                fillPaint.color = callOnLightColor
                canvas.drawCircle(0f, -52.5f, 2.2f, fillPaint)
                canvas.drawCircle(-4.5f, -45.5f, 2.2f, fillPaint)
                canvas.drawCircle(4.5f, -45.5f, 2.2f, fillPaint)

                // Unit 3: Single-Aspect Unit (-60 to -73)
                fillPaint.color = colorSlate800
                canvas.drawCircle(0f, -66.5f, 6.2f, fillPaint)
                strokePaint.color = colorSlateDark
                strokePaint.strokeWidth = 1.3f
                canvas.drawCircle(0f, -66.5f, 6.2f, strokePaint)
                drawHoodedLens(canvas, 0f, -66.5f, 3.1f, if (isYellow || isGreen) colorYellowOn else colorYellowOff, dirSign, fillPaint)

                // Unit 2: 2-Aspect Head (-76 to -96)
                drawRoundedBox(canvas, -8f, -96f, 8f, -76f, 5.5f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -90.5f, 2.7f, if (isDoubleYellow) colorYellowOn else colorYellowOff, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -81.5f, 2.7f, if (isGreen) colorGreenOn else colorGreenOff, dirSign, fillPaint)

                // Unit 1 (Top): 3-Aspect Head (-99 to -125)
                drawRoundedBox(canvas, -8f, -125f, 8f, -99f, 6f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -119.5f, 2.8f, redFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -112f, 2.8f, yelFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -104.5f, 2.8f, grnFill, dirSign, fillPaint)

                drawSignalNumberPlateText(canvas, sig.number, above, -17f, 23f, textPaint, typefaces)
            }

            SignalType.HCS2 -> {
                // 2-Unit High Control Signal: 3-Aspect (top) + 2-Aspect (lower)
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -90f, 2f, -4f, fillPaint)

                drawPolygon(canvas, floatArrayOf(-9f, 0f, 9f, 0f, 6f, -12f, -6f, -12f), Color.WHITE, colorSlate800, 1.2f, fillPaint, strokePaint)
                strokePaint.color = colorRedSem
                strokePaint.strokeWidth = 2.5f
                canvas.drawLine(-7.5f, -4f, 7.5f, -4f, strokePaint)
                canvas.drawLine(-6.5f, -9f, 6.5f, -9f, strokePaint)

                drawRoundedBox(canvas, -11f, -26f, 11f, -14f, 1.5f, Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawRouteSector(canvas, -38f, dirSign, fillPaint, strokePaint)

                // Unit 2 (Lower): 2-Aspect Head (-41 to -61)
                drawRoundedBox(canvas, -8f, -61f, 8f, -41f, 5.5f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -55.5f, 2.7f, if (isDoubleYellow) colorYellowOn else colorYellowOff, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -46.5f, 2.7f, if (isGreen) colorGreenOn else colorGreenOff, dirSign, fillPaint)

                // Unit 1 (Top): 3-Aspect Head (-64 to -90)
                drawRoundedBox(canvas, -8f, -90f, 8f, -64f, 6f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -84.5f, 2.8f, redFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -77f, 2.8f, yelFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -69.5f, 2.8f, grnFill, dirSign, fillPaint)

                drawSignalNumberPlateText(canvas, sig.number, above, -17f, 23f, textPaint, typefaces)
            }

            SignalType.LCS -> {
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -68f, 2f, -4f, fillPaint)
                drawPolygon(canvas, floatArrayOf(-9f, 0f, 9f, 0f, 6f, -12f, -6f, -12f), Color.WHITE, colorSlate800, 1.2f, fillPaint, strokePaint)
                strokePaint.color = colorRedSem
                strokePaint.strokeWidth = 2.5f
                canvas.drawLine(-7.5f, -4f, 7.5f, -4f, strokePaint)
                canvas.drawLine(-6.5f, -9f, 6.5f, -9f, strokePaint)

                drawRoundedBox(canvas, -11f, -26f, 11f, -14f, 1.5f, Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawRouteSector(canvas, -41f, dirSign, fillPaint, strokePaint)

                drawRoundedBox(canvas, -8f, -70f, 8f, -45f, 6f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -64f, 2.8f, redFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -57.5f, 2.8f, yelFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -51f, 2.8f, grnFill, dirSign, fillPaint)

                drawSignalNumberPlateText(canvas, sig.number, above, -17f, 23f, textPaint, typefaces)
            }

            SignalType.AB -> {
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -62f, 2f, -4f, fillPaint)
                fillPaint.color = colorSlate700
                canvas.drawRect(-8f, -4f, 8f, 0f, fillPaint)

                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawCircle(0f, -21f, 8.5f, fillPaint)
                strokePaint.color = colorSlate800
                strokePaint.strokeWidth = 1.3f
                canvas.drawCircle(0f, -21f, 8.5f, strokePaint)

                drawRoundedBox(canvas, -8.5f, -64f, 8.5f, -36f, 7f, colorSlate800, colorSlateDark, 1.4f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -57f, 3.1f, redFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -50f, 3.1f, yelFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -43f, 3.1f, grnFill, dirSign, fillPaint)

                drawSignalNumberPlateText(canvas, sig.number, above, -18f, 24f, textPaint, typefaces)
            }

            SignalType.AA -> {
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -62f, 2f, -4f, fillPaint)
                fillPaint.color = colorSlate700
                canvas.drawRect(-8f, -4f, 8f, 0f, fillPaint)

                strokePaint.color = colorSlate600
                strokePaint.strokeWidth = 2.2f
                val sideX = dirSign * 15f
                val arm = Path().apply {
                    moveTo(0f, -32f)
                    lineTo(sideX, -32f)
                    lineTo(sideX, -40f)
                }
                canvas.drawPath(arm, strokePaint)

                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawCircle(0f, -20f, 8.5f, fillPaint)
                strokePaint.color = colorSlate800
                strokePaint.strokeWidth = 1.3f
                canvas.drawCircle(0f, -20f, 8.5f, strokePaint)

                drawRoundedBox(canvas, -8.5f, -64f, 8.5f, -36f, 7f, colorSlate800, colorSlateDark, 1.4f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -57f, 3.1f, redFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -50f, 3.1f, yelFill, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -43f, 3.1f, grnFill, dirSign, fillPaint)

                val sLeft = min(dirSign * 9f, dirSign * 21f)
                val sRight = max(dirSign * 9f, dirSign * 21f)
                drawRoundedBox(canvas, sLeft, -56f, sRight, -37f, 5f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, sideX, -50.5f, 2.5f, if (isRed) colorRedOn else colorRedOff, dirSign, fillPaint)
                drawHoodedLens(canvas, sideX, -42.5f, 2.5f, if (isGreen) colorGreenOn else colorGreenOff, dirSign, fillPaint)

                drawSignalNumberPlateText(canvas, sig.number, above, -17f, 23f, textPaint, typefaces)
            }

            SignalType.GS -> {
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -66f, 2f, -4f, fillPaint)
                fillPaint.color = colorSlate700
                canvas.drawRect(-8f, -4f, 8f, 0f, fillPaint)

                strokePaint.color = colorSlate600
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(0f, -14f, 5f, strokePaint)

                drawRoundedBox(canvas, -12f, -41f, 12f, -22f, 2.5f, colorSlate800, colorSlateDark, 1.2f, fillPaint, strokePaint)
                fillPaint.color = if (isGreen) colorGreenOn else colorGreenOff
                listOf(-7f to -36f, 7f to -36f, 0f to -31.5f, -7f to -27f, 7f to -27f).forEach { (cx, cy) ->
                    canvas.drawCircle(cx, cy, 2f, fillPaint)
                }

                drawRoundedBox(canvas, -12f, -65f, 12f, -44f, 2.5f, colorSlate800, colorSlateDark, 1.2f, fillPaint, strokePaint)
                fillPaint.color = if (isRed) colorRedOn else colorRedOff
                listOf(-7f to -60f, 7f to -60f, 0f to -54.5f, -7f to -49f, 7f to -49f).forEach { (cx, cy) ->
                    canvas.drawCircle(cx, cy, 2.1f, fillPaint)
                }
            }

            SignalType.GW -> {
                // Gate Warning Signal: Yellow / W / Green + Crossbuck X
                drawPolygon(canvas, floatArrayOf(-7f, 0f, 7f, 0f, 4.5f, -5f, -4.5f, -5f), colorSlate700, colorSlateDark, 1.1f, fillPaint, strokePaint)
                fillPaint.color = colorSlate600
                canvas.drawRect(-1.8f, -28f, 1.8f, -5f, fillPaint)

                // White-bordered X Crossbuck
                strokePaint.strokeCap = Paint.Cap.SQUARE
                strokePaint.color = colorSlateDark
                strokePaint.strokeWidth = 4.6f
                canvas.drawLine(-7f, -21f, 7f, -9f, strokePaint)
                canvas.drawLine(-7f, -9f, 7f, -21f, strokePaint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 3.4f
                canvas.drawLine(-7f, -21f, 7f, -9f, strokePaint)
                canvas.drawLine(-7f, -9f, 7f, -21f, strokePaint)
                strokePaint.color = colorSlateDark
                strokePaint.strokeWidth = 1.9f
                canvas.drawLine(-7f, -21f, 7f, -9f, strokePaint)
                canvas.drawLine(-7f, -9f, 7f, -21f, strokePaint)
                strokePaint.strokeCap = Paint.Cap.BUTT

                // Rectangular signal head
                drawRoundedBox(canvas, -9.5f, -66f, 9.5f, -28f, 2.5f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawHoodedLens(canvas, 0f, -59.5f, 3.0f, if (isRed || isYellow || isDoubleYellow) colorYellowOn else colorYellowOff, dirSign, fillPaint)
                drawHoodedLens(canvas, 0f, -34.5f, 3.0f, if (isGreen) colorGreenOn else colorGreenOff, dirSign, fillPaint)

                // White "W" in center
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.typeface = typefaces.interBold
                textPaint.color = Color.WHITE
                textPaint.textSize = 9.5f
                if (above) {
                    canvas.drawText("W", 0f, -43.5f, textPaint)
                } else {
                    canvas.save()
                    canvas.scale(1f, -1f)
                    canvas.drawText("W", 0f, 50.5f, textPaint)
                    canvas.restore()
                }
            }

            SignalType.COL -> {
                // Calling-On Light Signal: 3-light chamfered housing
                fillPaint.color = colorSlate700
                canvas.drawRect(-7f, -3f, 7f, 0f, fillPaint)
                fillPaint.color = colorSlate600
                canvas.drawRect(-2f, -15f, 2f, -3f, fillPaint)

                drawPolygon(
                    canvas,
                    floatArrayOf(-12.5f, -15f, 12.5f, -15f, 12.5f, -27f, 2.5f, -46f, -5.5f, -46f, -12.5f, -35f),
                    colorSlate800,
                    colorSlateDark,
                    1.3f,
                    fillPaint,
                    strokePaint
                )
                val topCol = if (isRed) colorRedOn else colorSlate600
                val lowCol = if (isShunt || isGreen || isYellow || isDoubleYellow) Color.WHITE else colorSlate500
                drawHoodedLens(canvas, -1.5f, -38.5f, 2.6f, topCol, dirSign, fillPaint)
                drawHoodedLens(canvas, -6.5f, -22.5f, 2.7f, lowCol, dirSign, fillPaint)
                drawHoodedLens(canvas, 6.5f, -22.5f, 2.7f, lowCol, dirSign, fillPaint)
            }

            SignalType.SEM -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawSemaphorePost(canvas, 74f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -64f, 34f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                canvas.restore()
            }

            SignalType.DIST -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawSemaphorePost(canvas, 74f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -64f, 35f, isDistant = true, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                canvas.restore()
            }

            SignalType.BRK -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                strokePaint.color = colorSlate800
                strokePaint.strokeWidth = 2f
                canvas.drawLine(-12f, 0f, 12f, 0f, strokePaint)

                drawBoxWithBorder(canvas, -2.2f, -32f, 2.2f, 0f, Color.parseColor("#F8FAFC"), colorSlate800, 1.3f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -16f, -36f, 16f, -32f, Color.parseColor("#F8FAFC"), colorSlate800, 1.3f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -16f, -62f, -12.4f, -36f, Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawPolygon(canvas, floatArrayOf(-16f, -62f, -14.2f, -67f, -12.4f, -62f), Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, -14.2f, -53f, 24f, isDistant = false, isProceed = isShunt, isCallingOn = false, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, 12.4f, -84f, 16f, -36f, Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawPolygon(canvas, floatArrayOf(12.4f, -84f, 14.2f, -89f, 16f, -84f), Color.parseColor("#F8FAFC"), colorSlate800, 1.2f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 14.2f, -74f, 26f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                canvas.restore()
            }

            SignalType.CALL -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawSemaphorePost(canvas, 78f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -68f, 34f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -46f, 22f, isDistant = false, isProceed = isShunt, isCallingOn = true, fillPaint, strokePaint)
                canvas.restore()
            }

            SignalType.COACT -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawSemaphorePost(canvas, 82f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -72f, 34f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -48f, 34f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                canvas.restore()
            }

            SignalType.TRAP -> {
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawSemaphorePost(canvas, 74f, fillPaint, strokePaint)
                drawSemaphoreBlade(canvas, 0f, -60f, 34f, isDistant = false, isProceed = isSemProceed, isCallingOn = false, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -26f, -72f, -23.4f, -54f, Color.parseColor("#F8FAFC"), colorSlateDark, 1.1f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -30f, -74f, -19f, -71f, Color.parseColor("#F8FAFC"), colorSlateDark, 1.1f, fillPaint, strokePaint)
                fillPaint.color = colorSlateDark
                canvas.drawRect(-30f, -74f, -26.5f, -71f, fillPaint)
                canvas.restore()
            }

            SignalType.DISC -> {
                // Ground Disc Shunt Signal (Red band on white disc + side counterweight)
                canvas.save()
                if (sig.facing == FacingDirection.RIGHT) canvas.scale(-1f, 1f)
                drawBoxWithBorder(canvas, -10f, -3f, 10f, 0f, colorSlate800, colorSlateDark, 1.1f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -3.2f, -24f, 3.2f, -3f, colorSlate700, colorSlateDark, 1.2f, fillPaint, strokePaint)

                // Counterweight arm & disc
                strokePaint.color = colorSlateDark
                strokePaint.strokeWidth = 2f
                canvas.drawLine(-3f, -15f, -10f, -12f, strokePaint)
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawCircle(-10f, -12f, 4.2f, fillPaint)
                strokePaint.strokeWidth = 1.1f
                canvas.drawCircle(-10f, -12f, 4.2f, strokePaint)

                // Main circular disc
                canvas.save()
                canvas.translate(0f, -34f)
                if (isSemProceed || isShunt) {
                    canvas.rotate(-45f)
                }
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawCircle(0f, 0f, 11.5f, fillPaint)
                fillPaint.color = colorRedSem
                canvas.drawRect(-10.8f, -2.8f, 10.8f, 2.8f, fillPaint)
                strokePaint.color = colorSlateDark
                strokePaint.strokeWidth = 1.3f
                canvas.drawCircle(0f, 0f, 11.5f, strokePaint)
                fillPaint.color = if (isSemProceed || isShunt) colorGreenOn else Color.parseColor("#14532D")
                canvas.drawCircle(0f, -6.8f, 2.3f, fillPaint)
                fillPaint.color = if (isRed) colorRedOn else Color.parseColor("#7F1D1D")
                canvas.drawCircle(4.5f, 0f, 1.7f, fillPaint)
                canvas.restore()
                canvas.restore()
            }

            SignalType.GLAMP -> {
                // Ground Lamp / Point Lantern Signal on tapered pedestal
                drawBoxWithBorder(canvas, -10f, -3f, 10f, 0f, colorSlate800, colorSlateDark, 1.1f, fillPaint, strokePaint)
                drawPolygon(canvas, floatArrayOf(-6.5f, -3f, 6.5f, -3f, 2.8f, -20f, -2.8f, -20f), colorSlate700, colorSlateDark, 1.2f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -4f, -24f, 4f, -20f, colorSlate600, colorSlateDark, 1.1f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -9f, -42f, 9f, -24f, colorSlate800, colorSlateDark, 1.3f, fillPaint, strokePaint)
                drawPolygon(canvas, floatArrayOf(-11.5f, -42f, 0f, -48.5f, 11.5f, -42f), colorSlate700, colorSlateDark, 1.2f, fillPaint, strokePaint)
                drawBoxWithBorder(canvas, -3.5f, -51.5f, 3.5f, -48.5f, colorSlate700, colorSlateDark, 1.1f, fillPaint, strokePaint)
                drawPolygon(canvas, floatArrayOf(-5.5f, -51.5f, 0f, -55f, 5.5f, -51.5f), colorSlate800, colorSlateDark, 1.1f, fillPaint, strokePaint)

                fillPaint.color = colorSlateDark
                canvas.drawCircle(0f, -33f, 5.5f, fillPaint)
                fillPaint.color = when {
                    isRed -> colorRedOn
                    isYellow || isDoubleYellow -> colorYellowOn
                    isGreen -> colorGreenOn
                    else -> Color.WHITE
                }
                canvas.drawCircle(0f, -33f, 4.2f, fillPaint)
            }
        }
    }

    private fun drawHoodedLens(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        lensColor: Int,
        dirSign: Float,
        fillPaint: Paint
    ) {
        val shiftedX = cx + dirSign * 0.9f
        fillPaint.color = lensColor
        canvas.drawCircle(shiftedX, cy, r, fillPaint)

        // Angled signal visor/hood projecting in the facing direction (matching SLR signal icon)
        val hoodPath = Path().apply {
            moveTo(shiftedX - dirSign * (r * 0.4f), cy - r - 1.3f)
            lineTo(shiftedX + dirSign * (r + 6.4f), cy - r + 1.0f)
            lineTo(shiftedX + dirSign * (r + 5.3f), cy + 1.4f)
            lineTo(shiftedX + dirSign * (r + 0.6f), cy - 0.6f)
            close()
        }
        fillPaint.color = colorSlateDark
        canvas.drawPath(hoodPath, fillPaint)
    }

    private fun drawRouteSector(
        canvas: Canvas,
        topY: Float,
        dirSign: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val routePath = Path().apply {
            moveTo(0f, topY)
            lineTo(dirSign * 11f, topY)
            if (dirSign >= 0f) {
                arcTo(RectF(-11f, topY - 11f, 11f, topY + 11f), 0f, 90f, false)
            } else {
                arcTo(RectF(-11f, topY - 11f, 11f, topY + 11f), 180f, -90f, false)
            }
            close()
        }
        fillPaint.color = colorSlate700
        canvas.drawPath(routePath, fillPaint)
        strokePaint.color = colorSlate800
        strokePaint.strokeWidth = 1.1f
        canvas.drawPath(routePath, strokePaint)
    }

    private fun drawSignalNumberPlateText(
        canvas: Canvas,
        number: String,
        above: Boolean,
        aboveY: Float,
        belowY: Float,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        if (number.isBlank()) return
        canvas.save()
        if (!above) canvas.scale(1f, -1f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = typefaces.monoBold
        textPaint.color = colorSlateDark
        textPaint.textSize = 8.5f
        canvas.drawText(number, 0f, if (above) aboveY else belowY, textPaint)
        canvas.restore()
    }

    private fun drawSemaphorePost(canvas: Canvas, height: Float, fillPaint: Paint, strokePaint: Paint) {
        strokePaint.color = colorSlate800
        strokePaint.strokeWidth = 2f
        canvas.drawLine(-11f, 0f, 11f, 0f, strokePaint)
        drawBoxWithBorder(canvas, -2.2f, -height, 2.2f, 0f, Color.parseColor("#F8FAFC"), colorSlate800, 1.3f, fillPaint, strokePaint)
        drawPolygon(canvas, floatArrayOf(-2.2f, -height, 0f, -height - 6f, 2.2f, -height), Color.parseColor("#F8FAFC"), colorSlate800, 1.3f, fillPaint, strokePaint)
    }

    private fun drawSemaphoreBlade(
        canvas: Canvas,
        pivotX: Float,
        pivotY: Float,
        length: Float,
        isDistant: Boolean,
        isProceed: Boolean,
        isCallingOn: Boolean,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        canvas.save()
        canvas.translate(pivotX, pivotY)
        if (isProceed) canvas.rotate(-45f)

        val h = if (isCallingOn) 6.5f else 8.5f
        val yTop = -h / 2f

        if (isDistant) {
            drawPolygon(
                canvas,
                floatArrayOf(-length, yTop, 2f, yTop, 2f, yTop + h, -length, yTop + h, -length + 7f, 0f),
                colorYellowOn,
                colorSlateDark,
                1.2f,
                fillPaint,
                strokePaint
            )
            val chevX = -length * 0.52f
            strokePaint.color = colorSlateDark
            strokePaint.strokeWidth = 2f
            val chev = Path().apply {
                moveTo(chevX - 4f, yTop + 1f)
                lineTo(chevX + 2f, 0f)
                lineTo(chevX - 4f, yTop + h - 1f)
            }
            canvas.drawPath(chev, strokePaint)
        } else {
            drawBoxWithBorder(canvas, -length, yTop, 2f, yTop + h, colorRedSem, colorSlateDark, 1.2f, fillPaint, strokePaint)
            val bandX = -length * 0.72f
            fillPaint.color = Color.WHITE
            canvas.drawRect(bandX, yTop + 0.6f, bandX + 4.5f, yTop + h - 0.6f, fillPaint)
        }

        val topSpec = Path().apply {
            moveTo(2f, yTop - 1.5f)
            arcTo(RectF(-3.5f, yTop - 1.5f, 7.5f, yTop + 9.5f), -90f, 90f, false)
            lineTo(2f, 0f)
            close()
        }
        fillPaint.color = if (isDistant) colorYellowOn else colorRedOn
        canvas.drawPath(topSpec, fillPaint)
        strokePaint.color = colorSlateDark
        strokePaint.strokeWidth = 1.1f
        canvas.drawPath(topSpec, strokePaint)

        val botSpec = Path().apply {
            moveTo(2f, 0f)
            lineTo(7.5f, 0f)
            arcTo(RectF(-3.5f, 0f - 5.5f, 7.5f, yTop + h + 1.5f), 0f, 90f, false)
            close()
        }
        fillPaint.color = colorGreenOn
        canvas.drawPath(botSpec, fillPaint)
        canvas.drawPath(botSpec, strokePaint)

        fillPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawCircle(0f, 0f, 2f, fillPaint)
        strokePaint.color = colorSlateDark
        strokePaint.strokeWidth = 1f
        canvas.drawCircle(0f, 0f, 2f, strokePaint)

        canvas.restore()
    }

    private fun drawAnnotation(
        canvas: Canvas,
        ann: AnnotationItem,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        strokePaint.color = ann.colorHex.toInt()
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeJoin = Paint.Join.ROUND

        when (ann) {
            is AnnotationItem.Freehand -> {
                if (ann.points.size < 2) return
                strokePaint.strokeWidth = 2.2f
                val path = Path().apply {
                    moveTo(ann.points.first().x, ann.points.first().y)
                    for (i in 1 until ann.points.size) {
                        lineTo(ann.points[i].x, ann.points[i].y)
                    }
                }
                canvas.drawPath(path, strokePaint)
            }
            is AnnotationItem.Arrow -> {
                strokePaint.strokeWidth = 2.4f
                canvas.drawLine(ann.x1, ann.y1, ann.x2, ann.y2, strokePaint)
                val angle = atan2((ann.y2 - ann.y1).toDouble(), (ann.x2 - ann.x1).toDouble())
                val headLen = 12f
                val p = Path().apply {
                    moveTo(ann.x2, ann.y2)
                    lineTo(
                        (ann.x2 - headLen * cos(angle - 0.42)).toFloat(),
                        (ann.y2 - headLen * sin(angle - 0.42)).toFloat()
                    )
                    lineTo(
                        (ann.x2 - headLen * cos(angle + 0.42)).toFloat(),
                        (ann.y2 - headLen * sin(angle + 0.42)).toFloat()
                    )
                    close()
                }
                fillPaint.color = ann.colorHex.toInt()
                canvas.drawPath(p, fillPaint)
            }
            is AnnotationItem.Oval -> {
                strokePaint.strokeWidth = 2f
                val left = min(ann.x1, ann.x2)
                val top = min(ann.y1, ann.y2)
                val right = max(ann.x1, ann.x2)
                val bottom = max(ann.y1, ann.y2)
                canvas.drawOval(RectF(left, top, right, bottom), strokePaint)
            }
        }
        strokePaint.strokeCap = Paint.Cap.BUTT
        strokePaint.strokeJoin = Paint.Join.MITER
    }

    private fun drawLegend(
        canvas: Canvas,
        state: SchematicState,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint,
        typefaces: SchematicTypefaces
    ) {
        val presentTypes = state.signals.map { it.type }.distinct()
        val hasCustomTracks = state.elements.any { it.type.isTrackStructure() }
        val trackRows = when {
            state.showMainTracks -> 2
            hasCustomTracks -> 1
            else -> 0
        }
        val boxH = 54f + trackRows * 17f + presentTypes.size * 18f
        val boxY = 700f - boxH
        val boxX = 1015f
        val boxW = 245f

        fillPaint.color = Color.WHITE
        canvas.drawRect(boxX, boxY, boxX + boxW, boxY + boxH, fillPaint)
        strokePaint.color = colorRail
        strokePaint.strokeWidth = 1.8f
        canvas.drawRect(boxX, boxY, boxX + boxW, boxY + boxH, strokePaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = typefaces.interBold
        textPaint.color = colorNavy
        textPaint.textSize = 11.5f
        canvas.drawText("LEGEND:", boxX + 12f, boxY + 20f, textPaint)

        var cy = boxY + 21f
        if (state.showMainTracks) {
            cy += 17f
            strokePaint.color = colorRail
            strokePaint.strokeWidth = 2.5f
            canvas.drawLine(boxX + 12f, cy - 3f, boxX + 34f, cy - 3f, strokePaint)
            textPaint.color = colorSlate800
            textPaint.textSize = 9.5f
            canvas.drawText("DOWN LINE (LANDSIDE)", boxX + 42f, cy, textPaint)

            cy += 17f
            canvas.drawLine(boxX + 12f, cy - 3f, boxX + 34f, cy - 3f, strokePaint)
            canvas.drawText("UP LINE (SEASIDE)", boxX + 42f, cy, textPaint)
        } else if (hasCustomTracks) {
            cy += 17f
            strokePaint.color = colorRail
            strokePaint.strokeWidth = 2.5f
            canvas.drawLine(boxX + 12f, cy - 3f, boxX + 34f, cy - 3f, strokePaint)
            textPaint.color = colorSlate800
            textPaint.textSize = 9.5f
            canvas.drawText("TRACK / LOOP LINE", boxX + 42f, cy, textPaint)
        }

        presentTypes.forEach { t ->
            cy += 18f
            if (t.category == SignalCategory.SEMAPHORE) {
                val barColor = if (t == SignalType.DIST) colorYellowOn else colorRedSem
                drawBoxWithBorder(canvas, boxX + 14f, cy - 6f, boxX + 32f, cy - 1f, barColor, colorSlate800, 1f, fillPaint, strokePaint)
            } else {
                fillPaint.color = colorRedOn
                canvas.drawCircle(boxX + 23f, cy - 3f, 4.5f, fillPaint)
                strokePaint.color = colorSlate800
                strokePaint.strokeWidth = 1.2f
                canvas.drawCircle(boxX + 23f, cy - 3f, 4.5f, strokePaint)
            }
            textPaint.typeface = typefaces.interBold
            textPaint.color = colorSlate800
            textPaint.textSize = 9.5f
            canvas.drawText(t.longName, boxX + 42f, cy, textPaint)
        }

        strokePaint.color = colorRail
        strokePaint.strokeWidth = 1.3f
        canvas.drawLine(boxX, 678f, boxX + boxW, 678f, strokePaint)

        textPaint.typeface = typefaces.monoBold
        textPaint.color = colorSlateDark
        textPaint.textSize = 10f
        canvas.drawText("DRAWING NO: ${state.drawingNo}", boxX + 12f, 693f, textPaint)
    }

    private fun drawRoundedBox(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float,
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val rect = RectF(left, top, right, bottom)
        fillPaint.color = fillColor
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = strokeWidth
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawBoxWithBorder(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        fillPaint.color = fillColor
        canvas.drawRect(left, top, right, bottom, fillPaint)
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = strokeWidth
        canvas.drawRect(left, top, right, bottom, strokePaint)
    }

    private fun drawPolygon(
        canvas: Canvas,
        pts: FloatArray,
        fillColor: Int,
        strokeColor: Int?,
        strokeWidth: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val path = Path().apply {
            moveTo(pts[0], pts[1])
            var i = 2
            while (i < pts.size) {
                lineTo(pts[i], pts[i + 1])
                i += 2
            }
            close()
        }
        fillPaint.color = fillColor
        canvas.drawPath(path, fillPaint)
        if (strokeColor != null && strokeWidth > 0f) {
            strokePaint.color = strokeColor
            strokePaint.strokeWidth = strokeWidth
            canvas.drawPath(path, strokePaint)
        }
    }

    // Hit testing in 1280x720 logical coordinates
    fun hitTest(x: Float, y: Float, state: SchematicState): SelectedTarget? {
        // 1. Check signals first (reverse order so top-most wins)
        state.signals.asReversed().forEach { sig ->
            val above = sig.placement == SignalPlacement.ABOVE
            val baseY = sig.y
            val postY = if (above) baseY - 12f else baseY + 12f
            val reach = when (sig.type) {
                SignalType.HCS -> 132f
                SignalType.HCS2 -> 108f
                else -> 104f
            }
            val minY = if (above) postY - reach else postY - 10f
            val maxY = if (above) postY + 10f else postY + reach
            val maxX = if (sig.customName.isNotBlank() || sig.note.isNotBlank()) sig.x + 145f else sig.x + 38f
            if (x in (sig.x - 36f)..maxX && y in minY..maxY) {
                return SelectedTarget.Signal(sig.id)
            }
            if (hypot((x - sig.x).toDouble(), (y - (if (above) postY - 56f else postY + 56f)).toDouble()) <= 44.0) {
                return SelectedTarget.Signal(sig.id)
            }
        }

        // 2. Check text labels & direction arrows
        state.elements.asReversed().filter {
            it.type == ElementType.TEXT_LABEL || it.type == ElementType.DIRECTION_ARROW
        }.forEach { el ->
            if (el.type == ElementType.DIRECTION_ARROW) {
                val radius = max(36f, el.w * 0.56f)
                if (hypot((x - el.x).toDouble(), (y - el.y).toDouble()) <= radius) {
                    return SelectedTarget.Element(el.id)
                }
            } else {
                val halfW = max(55f, (el.text?.length ?: 6) * (el.fontSize * 0.28f))
                if (x in (el.x - halfW)..(el.x + halfW) && y in (el.y - el.fontSize - 6f)..(el.y + 14f)) {
                    return SelectedTarget.Element(el.id)
                }
            }
        }

        // 3. Check platforms & footbridges
        state.elements.asReversed().filter { it.isPlatformOrBridge() }.forEach { el ->
            if (x in (el.x - 8f)..(el.x + el.w + 8f) && y in (el.y - 8f)..(el.y + el.h + 8f)) {
                return SelectedTarget.Element(el.id)
            }
        }

        // 4. Check crossovers, siding loops, and free track lines
        state.elements.asReversed().filter { it.type.isTrackStructure() }.forEach { el ->
            when {
                el.type == ElementType.TRACK_LINE -> {
                    if (x in (el.x - 8f)..(el.x + el.w + 8f) && y in (el.y - 20f)..(el.y + 20f)) {
                        return SelectedTarget.Element(el.id)
                    }
                }
                el.type == ElementType.SIDING_LOOP -> {
                    val topY = min(el.y, el.y + el.h) - 16f
                    val botY = max(el.y, el.y + el.h) + 20f
                    if (x in (el.x - 8f)..(el.x + el.w + 8f) && y in topY..botY) {
                        return SelectedTarget.Element(el.id)
                    }
                }
                el.type.isCrossover() -> {
                    val topY = min(el.y, el.y + el.h) - 14f
                    val botY = max(el.y, el.y + el.h) + 14f
                    if (x in (el.x - 10f)..(el.x + el.w + 10f) && y in topY..botY) {
                        return SelectedTarget.Element(el.id)
                    }
                }
            }
        }

        return null
    }
}
