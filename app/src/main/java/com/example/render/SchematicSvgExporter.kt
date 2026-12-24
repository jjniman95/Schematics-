package com.example.render

import com.example.model.AnnotationItem
import com.example.model.DOWN_Y
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.LabelStyle
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SignalAspect
import com.example.model.SignalCategory
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackDirection
import android.util.Base64
import com.example.model.UP_Y
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object SchematicSvgExporter {

    private fun esc(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    fun generateSvg(state: SchematicState): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<svg viewBox="0 0 1280 720" width="1280" height="720" xmlns="http://www.w3.org/2000/svg">""")
        sb.appendLine(
            """
            <defs>
              <pattern id="smallGrid" width="20" height="20" patternUnits="userSpaceOnUse">
                <path d="M 20 0 L 0 0 0 20" fill="none" stroke="#e2ecf7" stroke-width="0.8" />
              </pattern>
              <pattern id="majorGrid" width="100" height="100" patternUnits="userSpaceOnUse">
                <rect width="100" height="100" fill="url(#smallGrid)" />
                <path d="M 100 0 L 0 0 0 100" fill="none" stroke="#cbd9eb" stroke-width="1.3" />
              </pattern>
              <pattern id="platformHatch" width="8" height="8" patternTransform="rotate(45 0 0)" patternUnits="userSpaceOnUse">
                <line x1="0" y1="0" x2="0" y2="8" stroke="#94a3b8" stroke-width="1.2" />
              </pattern>
              <marker id="inkArrowBlue" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
                <path d="M 0 1.5 L 9 5 L 0 8.5 z" fill="#1e3a8a" />
              </marker>
              <marker id="inkArrowRed" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
                <path d="M 0 1.5 L 9 5 L 0 8.5 z" fill="#b91c1c" />
              </marker>
              <marker id="inkArrowDark" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
                <path d="M 0 1.5 L 9 5 L 0 8.5 z" fill="#1e293b" />
              </marker>
              <marker id="inkArrowGreen" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
                <path d="M 0 1.5 L 9 5 L 0 8.5 z" fill="#15803d" />
              </marker>
            </defs>
            """.trimIndent()
        )
        sb.appendLine("""<rect x="0" y="0" width="1280" height="720" fill="#f8fbff" />""")
        sb.appendLine("""<rect x="0" y="0" width="1280" height="720" fill="url(#majorGrid)" />""")

        if (!state.backgroundImagePath.isNullOrBlank()) {
            val bgFile = File(state.backgroundImagePath)
            if (bgFile.exists()) {
                val b64 = runCatching {
                    Base64.encodeToString(bgFile.readBytes(), Base64.NO_WRAP)
                }.getOrNull()
                if (!b64.isNullOrBlank()) {
                    val mime = if (bgFile.extension.equals("jpg", ignoreCase = true) ||
                        bgFile.extension.equals("jpeg", ignoreCase = true)
                    ) {
                        "image/jpeg"
                    } else {
                        "image/png"
                    }
                    sb.appendLine("""<image x="0" y="0" width="1280" height="720" preserveAspectRatio="xMidYMid meet" opacity="${state.backgroundAlpha}" href="data:$mime;base64,$b64" />""")
                }
            }
        }

        if (state.showFrame) {
            sb.appendLine("""<rect x="14" y="14" width="1252" height="692" fill="none" stroke="#16325c" stroke-width="2.5" />""")

            // Header
            sb.appendLine("""<rect x="14" y="14" width="1252" height="66" fill="#132d54" />""")
            sb.appendLine("""<text x="640" y="45" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="22" font-weight="800">${esc(state.headerTitle)}</text>""")
            sb.appendLine("""<text x="640" y="68" text-anchor="middle" fill="#cbd5e1" font-family="sans-serif" font-size="13" font-weight="600">${esc(state.headerSubtitle)}</text>""")
        }

        // Platforms & Footbridges
        state.elements.filter { it.type.isPlatform() || it.type == ElementType.FOOTBRIDGE }.forEach { appendElement(sb, it) }

        // Main Tracks
        if (state.showMainTracks) {
            listOf(
                Triple(DOWN_Y, state.downLineLabel, false),
                Triple(UP_Y, state.upLineLabel, true)
            ).forEach { (ty, label, dirRight) ->
                if (state.showSleepers) {
                    var sx = 44
                    while (sx <= 1236) {
                        sb.appendLine("""<rect x="${sx - 2}" y="${ty - 7}" width="4" height="14" fill="#94a3b8" opacity="0.55" />""")
                        sx += 14
                    }
                }
                sb.appendLine("""<line x1="40" y1="${ty - 2.5f}" x2="1240" y2="${ty - 2.5f}" stroke="#16325c" stroke-width="2.2" />""")
                sb.appendLine("""<line x1="40" y1="${ty + 2.5f}" x2="1240" y2="${ty + 2.5f}" stroke="#16325c" stroke-width="2.2" />""")
                listOf(140f, 620f, 1120f).forEach { ax ->
                    val pts = if (dirRight) "${ax - 6},${ty - 6} ${ax + 4},$ty ${ax - 6},${ty + 6}"
                    else "${ax + 6},${ty - 6} ${ax - 4},$ty ${ax + 6},${ty + 6}"
                    sb.appendLine("""<polyline points="$pts" fill="none" stroke="#132d54" stroke-width="2.4" stroke-linecap="round" />""")
                }
                val labelY = if (dirRight) ty + 22f else ty - 12f
                sb.appendLine("""<text x="640" y="$labelY" text-anchor="middle" fill="#132d54" font-family="sans-serif" font-size="11" font-weight="700">${esc(label)}</text>""")
            }
        }

        // Track Lines, Siding Loops & Crossovers
        state.elements.filter { it.type.isTrackStructure() }.forEach { appendElement(sb, it) }

        // Signals
        state.signals.forEach { appendSignal(sb, it, state.hideShortCodes) }

        // Text Labels & Direction Arrows
        state.elements.filter {
            it.type == ElementType.TEXT_LABEL || it.type == ElementType.DIRECTION_ARROW
        }.forEach { appendElement(sb, it) }

        // Annotations
        if (state.showAnnotations) {
            state.annotations.forEach { appendAnnotation(sb, it) }
        }

        // Legend
        if (state.showLegend) {
            val presentTypes = state.signals.map { it.type }.distinct()
            val hasCustomTracks = state.elements.any { it.type.isTrackStructure() }
            val trackRows = when {
                state.showMainTracks -> 2
                hasCustomTracks -> 1
                else -> 0
            }
            val boxH = 54 + trackRows * 17 + presentTypes.size * 18
            val boxY = 700 - boxH
            val boxX = 1015
            val boxW = 245
            sb.appendLine("""<rect x="$boxX" y="$boxY" width="$boxW" height="$boxH" fill="#ffffff" stroke="#16325c" stroke-width="1.8" />""")
            sb.appendLine("""<text x="${boxX + 12}" y="${boxY + 20}" fill="#132d54" font-family="sans-serif" font-size="11.5" font-weight="800">LEGEND:</text>""")
            var cy = boxY + 21
            if (state.showMainTracks) {
                cy += 17
                sb.appendLine("""<line x1="${boxX + 12}" y1="${cy - 3}" x2="${boxX + 34}" y2="${cy - 3}" stroke="#16325c" stroke-width="2.5" />""")
                sb.appendLine("""<text x="${boxX + 42}" y="$cy" fill="#1e293b" font-family="sans-serif" font-size="9.5" font-weight="600">DOWN LINE (LANDSIDE)</text>""")
                cy += 17
                sb.appendLine("""<line x1="${boxX + 12}" y1="${cy - 3}" x2="${boxX + 34}" y2="${cy - 3}" stroke="#16325c" stroke-width="2.5" />""")
                sb.appendLine("""<text x="${boxX + 42}" y="$cy" fill="#1e293b" font-family="sans-serif" font-size="9.5" font-weight="600">UP LINE (SEASIDE)</text>""")
            } else if (hasCustomTracks) {
                cy += 17
                sb.appendLine("""<line x1="${boxX + 12}" y1="${cy - 3}" x2="${boxX + 34}" y2="${cy - 3}" stroke="#16325c" stroke-width="2.5" />""")
                sb.appendLine("""<text x="${boxX + 42}" y="$cy" fill="#1e293b" font-family="sans-serif" font-size="9.5" font-weight="600">TRACK / LOOP LINE</text>""")
            }
            presentTypes.forEach { t ->
                cy += 18
                if (t.category == SignalCategory.SEMAPHORE) {
                    val col = if (t == SignalType.DIST) "#facc15" else "#dc2626"
                    sb.appendLine("""<rect x="${boxX + 14}" y="${cy - 6}" width="18" height="5" fill="$col" stroke="#1e293b" stroke-width="1" />""")
                } else {
                    sb.appendLine("""<circle cx="${boxX + 23}" cy="${cy - 3}" r="4.5" fill="#ef4444" stroke="#1e293b" stroke-width="1.2" />""")
                }
                sb.appendLine("""<text x="${boxX + 42}" y="$cy" fill="#1e293b" font-family="sans-serif" font-size="9.5" font-weight="600">${esc(t.longName)}</text>""")
            }
            sb.appendLine("""<line x1="$boxX" y1="678" x2="${boxX + boxW}" y2="678" stroke="#16325c" stroke-width="1.3" />""")
            sb.appendLine("""<text x="${boxX + 12}" y="693" fill="#0f172a" font-family="monospace" font-size="10" font-weight="700">DRAWING NO: ${esc(state.drawingNo)}</text>""")
        }

        sb.appendLine("</svg>")
        return sb.toString()
    }

    private fun appendChevron(sb: StringBuilder, ax: Float, ty: Float, dirRight: Boolean) {
        val pts = if (dirRight) "${ax - 6},${ty - 6} ${ax + 4},$ty ${ax - 6},${ty + 6}"
        else "${ax + 6},${ty - 6} ${ax - 4},$ty ${ax + 6},${ty + 6}"
        sb.appendLine("""<polyline points="$pts" fill="none" stroke="#132d54" stroke-width="2.3" stroke-linecap="round" />""")
    }

    private fun appendElement(sb: StringBuilder, el: SchematicElement) {
        when (el.type) {
            ElementType.TRACK_LINE -> {
                val x1 = el.x
                val x2 = el.x + el.w
                val ty = el.y
                if (el.showSleepers) {
                    var sx = x1 + 6f
                    while (sx <= x2 - 6f) {
                        sb.appendLine("""<rect x="${sx - 2}" y="${ty - 7}" width="4" height="14" fill="#94a3b8" opacity="0.55" />""")
                        sx += 14f
                    }
                }
                sb.appendLine("""<line x1="$x1" y1="${ty - 2.5f}" x2="$x2" y2="${ty - 2.5f}" stroke="#16325c" stroke-width="2.2" />""")
                sb.appendLine("""<line x1="$x1" y1="${ty + 2.5f}" x2="$x2" y2="${ty + 2.5f}" stroke="#16325c" stroke-width="2.2" />""")
                when (el.trackDirection) {
                    TrackDirection.RIGHT -> listOf(0.2f, 0.5f, 0.8f).forEach { appendChevron(sb, x1 + el.w * it, ty, true) }
                    TrackDirection.LEFT -> listOf(0.2f, 0.5f, 0.8f).forEach { appendChevron(sb, x1 + el.w * it, ty, false) }
                    TrackDirection.BOTH -> {
                        appendChevron(sb, x1 + el.w * 0.22f, ty, false)
                        appendChevron(sb, x1 + el.w * 0.78f, ty, true)
                    }
                    TrackDirection.NONE -> Unit
                }
                if (!el.label.isNullOrBlank()) {
                    sb.appendLine("""<text x="${x1 + el.w / 2f}" y="${ty - 12f}" text-anchor="middle" fill="#132d54" font-family="sans-serif" font-size="11" font-weight="700">${esc(el.label)}</text>""")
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
                val c = ramp * 0.45f
                if (el.showSleepers) {
                    var sx = midStart + 4f
                    while (sx <= midEnd - 4f) {
                        sb.appendLine("""<rect x="${sx - 2}" y="${yLoop - 7}" width="4" height="14" fill="#94a3b8" opacity="0.55" />""")
                        sx += 14f
                    }
                }
                sb.appendLine("""<path d="M $x1 $yBase C ${x1 + c} $yBase, ${midStart - c} $yLoop, $midStart $yLoop L $midEnd $yLoop C ${midEnd + c} $yLoop, ${x2 - c} $yBase, $x2 $yBase" fill="none" stroke="#16325c" stroke-width="2.6" />""")
                when (el.trackDirection) {
                    TrackDirection.RIGHT -> appendChevron(sb, x1 + el.w * 0.5f, yLoop, true)
                    TrackDirection.LEFT -> appendChevron(sb, x1 + el.w * 0.5f, yLoop, false)
                    TrackDirection.BOTH -> {
                        appendChevron(sb, midStart + 22f, yLoop, false)
                        appendChevron(sb, midEnd - 22f, yLoop, true)
                    }
                    TrackDirection.NONE -> Unit
                }
                if (!el.label.isNullOrBlank()) {
                    val lblY = if (el.h >= 0f) yLoop + 20f else yLoop - 12f
                    sb.appendLine("""<text x="${x1 + el.w / 2f}" y="$lblY" text-anchor="middle" fill="#132d54" font-family="sans-serif" font-size="11" font-weight="700">${esc(el.label)}</text>""")
                }
            }

            ElementType.PLATFORM_SIDE_DOWN,
            ElementType.PLATFORM_SIDE_UP,
            ElementType.PLATFORM_ISLAND -> {
                if (!el.sublabel.isNullOrBlank()) {
                    val bldY = if (el.type == ElementType.PLATFORM_SIDE_UP) el.y + el.h + 4f else el.y - 34f
                    val bldW = minOf(240f, el.w * 0.65f)
                    val bldX = el.x + (el.w - bldW) / 2f
                    sb.appendLine("""<rect x="$bldX" y="$bldY" width="$bldW" height="30" fill="#f1f5f9" stroke="#334155" stroke-width="1.6" />""")
                    sb.appendLine("""<text x="${el.x + el.w / 2f}" y="${bldY + 19f}" text-anchor="middle" fill="#0f172a" font-family="sans-serif" font-size="11" font-weight="800">${esc(el.sublabel)}</text>""")
                }
                sb.appendLine("""<rect x="${el.x}" y="${el.y}" width="${el.w}" height="${el.h}" fill="#e2e8f0" stroke="#334155" stroke-width="1.8" />""")
                sb.appendLine("""<rect x="${el.x}" y="${el.y}" width="${el.w}" height="6" fill="url(#platformHatch)" />""")
                sb.appendLine("""<rect x="${el.x}" y="${el.y + el.h - 6f}" width="${el.w}" height="6" fill="url(#platformHatch)" />""")
                sb.appendLine("""<text x="${el.x + el.w / 2f}" y="${el.y + el.h / 2f + 4f}" text-anchor="middle" fill="#0f172a" font-family="sans-serif" font-size="12" font-weight="700">${esc(el.label ?: "PLATFORM")}</text>""")
            }
            ElementType.FOOTBRIDGE -> {
                sb.appendLine("""<rect x="${el.x}" y="${el.y}" width="${el.w}" height="${el.h}" fill="#f8fafc" stroke="#475569" stroke-width="1.6" />""")
                var sy = el.y + 6f
                while (sy < el.y + 34f) {
                    sb.appendLine("""<line x1="${el.x + 4f}" y1="$sy" x2="${el.x + el.w - 4f}" y2="$sy" stroke="#64748b" stroke-width="1.2" />""")
                    sy += 5f
                }
                sy = el.y + el.h - 32f
                while (sy < el.y + el.h - 4f) {
                    sb.appendLine("""<line x1="${el.x + 4f}" y1="$sy" x2="${el.x + el.w - 4f}" y2="$sy" stroke="#64748b" stroke-width="1.2" />""")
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
                if (el.type == ElementType.CROSSOVER_DOWN_TO_UP || el.type == ElementType.SCISSORS_CROSSOVER) {
                    sb.appendLine("""<path d="M $x1 $topY C ${x1 + c} $topY, ${x2 - c} $botY, $x2 $botY" fill="none" stroke="#16325c" stroke-width="3" />""")
                }
                if (el.type == ElementType.CROSSOVER_UP_TO_DOWN || el.type == ElementType.SCISSORS_CROSSOVER) {
                    sb.appendLine("""<path d="M $x1 $botY C ${x1 + c} $botY, ${x2 - c} $topY, $x2 $topY" fill="none" stroke="#16325c" stroke-width="3" />""")
                }
                if (!el.label.isNullOrBlank()) {
                    sb.appendLine("""<text x="${(x1 + x2) / 2f}" y="${topY - 10f}" text-anchor="middle" fill="#132d54" font-family="sans-serif" font-size="10.5" font-weight="700">${esc(el.label)}</text>""")
                }
            }
            ElementType.TEXT_LABEL -> {
                val cssColor = String.format("#%06X", 0xFFFFFF and el.colorHex.toInt())
                val isHand = el.style == LabelStyle.HAND
                val fontFam = if (isHand) "cursive" else "sans-serif"
                val size = if (isHand) el.fontSize else max(11f, el.fontSize * 0.65f)
                sb.appendLine("""<text x="${el.x}" y="${el.y}" text-anchor="middle" fill="$cssColor" font-family="$fontFam" font-size="$size" font-weight="700">${esc(el.text ?: "Label")}</text>""")
            }
            ElementType.DIRECTION_ARROW -> {
                val halfLen = max(24f, el.w / 2f)
                val cssColor = String.format("#%06X", 0xFFFFFF and el.colorHex.toInt())
                val isHand = el.style == LabelStyle.HAND
                sb.appendLine("""<g transform="translate(${el.x}, ${el.y}) rotate(${el.arrowAngle})">""")
                sb.appendLine("""<line x1="${-halfLen}" y1="0" x2="${halfLen - 6f}" y2="0" stroke="$cssColor" stroke-width="${if (isHand) 2.8 else 2.4}" stroke-linecap="round" />""")
                if (isHand) {
                    sb.appendLine("""<polyline points="${halfLen - 13f},-6.5 $halfLen,0 ${halfLen - 13f},6.5" fill="none" stroke="$cssColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" />""")
                } else {
                    sb.appendLine("""<polygon points="${halfLen - 13f},-6.5 $halfLen,0 ${halfLen - 13f},6.5" fill="$cssColor" />""")
                }
                sb.appendLine("""</g>""")
                if (!el.text.isNullOrBlank()) {
                    val fontFam = if (isHand) "cursive" else "sans-serif"
                    val size = if (isHand) 20 else 12.5
                    sb.appendLine("""<text x="${el.x}" y="${el.y - 16f}" text-anchor="middle" fill="$cssColor" font-family="$fontFam" font-size="$size" font-weight="700">${esc(el.text)}</text>""")
                }
            }
        }
    }

    private fun appendSignal(sb: StringBuilder, sig: SignalItem, hideShortCodes: Boolean) {
        val above = sig.placement == SignalPlacement.ABOVE
        val baseY = sig.y
        val postY = if (above) baseY - 12f else baseY + 12f
        val transform = if (above) "translate(${sig.x}, $postY)" else "translate(${sig.x}, $postY) scale(1, -1)"

        val isRed = sig.aspect == SignalAspect.RED
        val isYellow = sig.aspect == SignalAspect.YELLOW || sig.aspect == SignalAspect.DOUBLE_YELLOW
        val isDoubleYellow = sig.aspect == SignalAspect.DOUBLE_YELLOW
        val isGreen = sig.aspect == SignalAspect.GREEN
        val isShunt = sig.aspect == SignalAspect.SHUNT
        val isSemProceed = isGreen || sig.aspect == SignalAspect.YELLOW

        val redFill = if (isRed) "#ef4444" else "#451a1a"
        val yelFill = if (isYellow) "#facc15" else "#422006"
        val grnFill = if (isGreen) "#22c55e" else "#052e16"
        val dirSign = if (sig.facing == FacingDirection.RIGHT) 1f else -1f
        val semFlip = if (sig.facing == FacingDirection.RIGHT) """ transform="scale(-1, 1)"""" else ""

        sb.appendLine("""<g transform="$transform">""")
        when (sig.type) {
            SignalType.HCS -> {
                sb.appendLine("""<rect x="-2" y="-124" width="4" height="120" fill="#475569" />""")
                sb.appendLine("""<polygon points="-9,0 9,0 6,-12 -6,-12" fill="#ffffff" stroke="#1e293b" stroke-width="1.2" />""")
                sb.appendLine("""<line x1="-7.5" y1="-4" x2="7.5" y2="-4" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<line x1="-6.5" y1="-9" x2="6.5" y2="-9" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<rect x="-11" y="-26" width="22" height="12" rx="1.5" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                appendRouteSector(sb, -38f, dirSign)

                // Unit 4: Call-On 3-Lights
                sb.appendLine("""<rect x="-9.5" y="-57" width="19" height="16" rx="3.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                val callCol = if (isShunt) "#ffffff" else "#64748b"
                sb.appendLine("""<circle cx="0" cy="-52.5" r="2.2" fill="$callCol" />""")
                sb.appendLine("""<circle cx="-4.5" cy="-45.5" r="2.2" fill="$callCol" />""")
                sb.appendLine("""<circle cx="4.5" cy="-45.5" r="2.2" fill="$callCol" />""")

                // Unit 3: Single-Aspect
                sb.appendLine("""<circle cx="0" cy="-66.5" r="6.2" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -66.5f, 3.1f, if (isYellow || isGreen) "#facc15" else "#422006", dirSign)

                // Unit 2: 2-Aspect Head
                sb.appendLine("""<rect x="-8" y="-96" width="16" height="20" rx="5.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -90.5f, 2.7f, if (isDoubleYellow) "#facc15" else "#422006", dirSign)
                appendHoodedLens(sb, 0f, -81.5f, 2.7f, if (isGreen) "#22c55e" else "#052e16", dirSign)

                // Unit 1: 3-Aspect Head
                sb.appendLine("""<rect x="-8" y="-125" width="16" height="26" rx="6" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -119.5f, 2.8f, redFill, dirSign)
                appendHoodedLens(sb, 0f, -112f, 2.8f, yelFill, dirSign)
                appendHoodedLens(sb, 0f, -104.5f, 2.8f, grnFill, dirSign)

                sb.appendLine("""<text x="0" y="${if (above) -17 else 23}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#0f172a" font-family="monospace" font-size="8.5" font-weight="800">${esc(sig.number)}</text>""")
            }
            SignalType.HCS2 -> {
                sb.appendLine("""<rect x="-2" y="-90" width="4" height="86" fill="#475569" />""")
                sb.appendLine("""<polygon points="-9,0 9,0 6,-12 -6,-12" fill="#ffffff" stroke="#1e293b" stroke-width="1.2" />""")
                sb.appendLine("""<line x1="-7.5" y1="-4" x2="7.5" y2="-4" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<line x1="-6.5" y1="-9" x2="6.5" y2="-9" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<rect x="-11" y="-26" width="22" height="12" rx="1.5" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                appendRouteSector(sb, -38f, dirSign)

                // Unit 2: 2-Aspect Head
                sb.appendLine("""<rect x="-8" y="-61" width="16" height="20" rx="5.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -55.5f, 2.7f, if (isDoubleYellow) "#facc15" else "#422006", dirSign)
                appendHoodedLens(sb, 0f, -46.5f, 2.7f, if (isGreen) "#22c55e" else "#052e16", dirSign)

                // Unit 1: 3-Aspect Head
                sb.appendLine("""<rect x="-8" y="-90" width="16" height="26" rx="6" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -84.5f, 2.8f, redFill, dirSign)
                appendHoodedLens(sb, 0f, -77f, 2.8f, yelFill, dirSign)
                appendHoodedLens(sb, 0f, -69.5f, 2.8f, grnFill, dirSign)

                sb.appendLine("""<text x="0" y="${if (above) -17 else 23}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#0f172a" font-family="monospace" font-size="8.5" font-weight="800">${esc(sig.number)}</text>""")
            }
            SignalType.LCS -> {
                sb.appendLine("""<rect x="-2" y="-68" width="4" height="64" fill="#475569" />""")
                sb.appendLine("""<polygon points="-9,0 9,0 6,-12 -6,-12" fill="#ffffff" stroke="#1e293b" stroke-width="1.2" />""")
                sb.appendLine("""<line x1="-7.5" y1="-4" x2="7.5" y2="-4" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<line x1="-6.5" y1="-9" x2="6.5" y2="-9" stroke="#dc2626" stroke-width="2.5" />""")
                sb.appendLine("""<rect x="-11" y="-26" width="22" height="12" rx="1.5" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                appendRouteSector(sb, -41f, dirSign)
                sb.appendLine("""<rect x="-8" y="-70" width="16" height="25" rx="6" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -64f, 2.8f, redFill, dirSign)
                appendHoodedLens(sb, 0f, -57.5f, 2.8f, yelFill, dirSign)
                appendHoodedLens(sb, 0f, -51f, 2.8f, grnFill, dirSign)
                sb.appendLine("""<text x="0" y="${if (above) -17 else 23}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#0f172a" font-family="monospace" font-size="8.5" font-weight="800">${esc(sig.number)}</text>""")
            }
            SignalType.AB -> {
                sb.appendLine("""<rect x="-2" y="-62" width="4" height="58" fill="#475569" />""")
                sb.appendLine("""<rect x="-8" y="-4" width="16" height="4" fill="#334155" />""")
                sb.appendLine("""<circle cx="0" cy="-21" r="8.5" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
                sb.appendLine("""<rect x="-8.5" y="-64" width="17" height="28" rx="7" fill="#1e293b" stroke="#0f172a" stroke-width="1.4" />""")
                appendHoodedLens(sb, 0f, -57f, 3.1f, redFill, dirSign)
                appendHoodedLens(sb, 0f, -50f, 3.1f, yelFill, dirSign)
                appendHoodedLens(sb, 0f, -43f, 3.1f, grnFill, dirSign)
                sb.appendLine("""<text x="0" y="${if (above) -18 else 24}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#0f172a" font-family="monospace" font-size="8.5" font-weight="800">${esc(sig.number)}</text>""")
            }
            SignalType.AA -> {
                val sideX = dirSign * 15f
                val sLeft = minOf(dirSign * 9f, dirSign * 21f)
                sb.appendLine("""<rect x="-2" y="-62" width="4" height="58" fill="#475569" />""")
                sb.appendLine("""<rect x="-8" y="-4" width="16" height="4" fill="#334155" />""")
                sb.appendLine("""<path d="M 0 -32 L $sideX -32 L $sideX -40" fill="none" stroke="#475569" stroke-width="2.2" />""")
                sb.appendLine("""<circle cx="0" cy="-20" r="8.5" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
                sb.appendLine("""<rect x="-8.5" y="-64" width="17" height="28" rx="7" fill="#1e293b" stroke="#0f172a" stroke-width="1.4" />""")
                appendHoodedLens(sb, 0f, -57f, 3.1f, redFill, dirSign)
                appendHoodedLens(sb, 0f, -50f, 3.1f, yelFill, dirSign)
                appendHoodedLens(sb, 0f, -43f, 3.1f, grnFill, dirSign)
                sb.appendLine("""<rect x="$sLeft" y="-56" width="12" height="19" rx="5" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, sideX, -50.5f, 2.5f, if (isRed) "#ef4444" else "#451a1a", dirSign)
                appendHoodedLens(sb, sideX, -42.5f, 2.5f, if (isGreen) "#22c55e" else "#052e16", dirSign)
                sb.appendLine("""<text x="0" y="${if (above) -17 else 23}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#0f172a" font-family="monospace" font-size="8.5" font-weight="800">${esc(sig.number)}</text>""")
            }
            SignalType.GS -> {
                sb.appendLine("""<rect x="-2" y="-66" width="4" height="62" fill="#475569" />""")
                sb.appendLine("""<rect x="-8" y="-4" width="16" height="4" fill="#334155" />""")
                sb.appendLine("""<circle cx="0" cy="-14" r="5" fill="none" stroke="#475569" stroke-width="2" />""")
                sb.appendLine("""<rect x="-12" y="-41" width="24" height="19" rx="2.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.2" />""")
                val gCol = if (isGreen) "#22c55e" else "#052e16"
                listOf(-7 to -36f, 7 to -36f, 0 to -31.5f, -7 to -27f, 7 to -27f).forEach { (cx, cy) ->
                    sb.appendLine("""<circle cx="$cx" cy="$cy" r="2" fill="$gCol" />""")
                }
                sb.appendLine("""<rect x="-12" y="-65" width="24" height="21" rx="2.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.2" />""")
                val rCol = if (isRed) "#ef4444" else "#451a1a"
                listOf(-7 to -60f, 7 to -60f, 0 to -54.5f, -7 to -49f, 7 to -49f).forEach { (cx, cy) ->
                    sb.appendLine("""<circle cx="$cx" cy="$cy" r="2.1" fill="$rCol" />""")
                }
            }
            SignalType.GW -> {
                sb.appendLine("""<polygon points="-7,0 7,0 4.5,-5 -4.5,-5" fill="#334155" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<rect x="-1.8" y="-28" width="3.6" height="23" fill="#475569" />""")
                sb.appendLine("""<line x1="-7" y1="-21" x2="7" y2="-9" stroke="#0f172a" stroke-width="4.6" stroke-linecap="square" />""")
                sb.appendLine("""<line x1="-7" y1="-9" x2="7" y2="-21" stroke="#0f172a" stroke-width="4.6" stroke-linecap="square" />""")
                sb.appendLine("""<line x1="-7" y1="-21" x2="7" y2="-9" stroke="#ffffff" stroke-width="3.4" stroke-linecap="square" />""")
                sb.appendLine("""<line x1="-7" y1="-9" x2="7" y2="-21" stroke="#ffffff" stroke-width="3.4" stroke-linecap="square" />""")
                sb.appendLine("""<line x1="-7" y1="-21" x2="7" y2="-9" stroke="#0f172a" stroke-width="1.9" stroke-linecap="square" />""")
                sb.appendLine("""<line x1="-7" y1="-9" x2="7" y2="-21" stroke="#0f172a" stroke-width="1.9" stroke-linecap="square" />""")
                sb.appendLine("""<rect x="-9.5" y="-66" width="19" height="38" rx="2.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                appendHoodedLens(sb, 0f, -59.5f, 3.0f, if (isRed || isYellow || isDoubleYellow) "#facc15" else "#422006", dirSign)
                appendHoodedLens(sb, 0f, -34.5f, 3.0f, if (isGreen) "#22c55e" else "#052e16", dirSign)
                sb.appendLine("""<text x="0" y="${if (above) -43.5 else 50.5}" ${if (above) "" else """transform="scale(1, -1)""""} text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="9.5" font-weight="800">W</text>""")
            }
            SignalType.COL -> {
                sb.appendLine("""<rect x="-7" y="-3" width="14" height="3" fill="#334155" />""")
                sb.appendLine("""<rect x="-2" y="-15" width="4" height="12" fill="#475569" />""")
                sb.appendLine("""<polygon points="-12.5,-15 12.5,-15 12.5,-27 2.5,-46 -5.5,-46 -12.5,-35" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                val topCol = if (isRed) "#ef4444" else "#475569"
                val lowCol = if (isShunt || isGreen || isYellow || isDoubleYellow) "#ffffff" else "#64748b"
                appendHoodedLens(sb, -1.5f, -38.5f, 2.6f, topCol, dirSign)
                appendHoodedLens(sb, -6.5f, -22.5f, 2.7f, lowCol, dirSign)
                appendHoodedLens(sb, 6.5f, -22.5f, 2.7f, lowCol, dirSign)
            }
            SignalType.SEM -> {
                sb.appendLine("""<g$semFlip>""")
                appendSemPost(sb, 74)
                appendSemBlade(sb, 0f, -64f, 34f, false, isSemProceed, false)
                sb.appendLine("""</g>""")
            }
            SignalType.DIST -> {
                sb.appendLine("""<g$semFlip>""")
                appendSemPost(sb, 74)
                appendSemBlade(sb, 0f, -64f, 35f, true, isSemProceed, false)
                sb.appendLine("""</g>""")
            }
            SignalType.BRK -> {
                sb.appendLine("""<g$semFlip>""")
                sb.appendLine("""<line x1="-12" y1="0" x2="12" y2="0" stroke="#1e293b" stroke-width="2" />""")
                sb.appendLine("""<rect x="-2.2" y="-32" width="4.4" height="32" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
                sb.appendLine("""<rect x="-16" y="-36" width="32" height="4" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
                sb.appendLine("""<rect x="-16" y="-62" width="3.6" height="26" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                sb.appendLine("""<polygon points="-16,-62 -14.2,-67 -12.4,-62" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                appendSemBlade(sb, -14.2f, -53f, 24f, false, isShunt, false)
                sb.appendLine("""<rect x="12.4" y="-84" width="3.6" height="48" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                sb.appendLine("""<polygon points="12.4,-84 14.2,-89 16,-84" fill="#f8fafc" stroke="#1e293b" stroke-width="1.2" />""")
                appendSemBlade(sb, 14.2f, -74f, 26f, false, isSemProceed, false)
                sb.appendLine("""</g>""")
            }
            SignalType.CALL -> {
                sb.appendLine("""<g$semFlip>""")
                appendSemPost(sb, 78)
                appendSemBlade(sb, 0f, -68f, 34f, false, isSemProceed, false)
                appendSemBlade(sb, 0f, -46f, 22f, false, isShunt, true)
                sb.appendLine("""</g>""")
            }
            SignalType.COACT -> {
                sb.appendLine("""<g$semFlip>""")
                appendSemPost(sb, 82)
                appendSemBlade(sb, 0f, -72f, 34f, false, isSemProceed, false)
                appendSemBlade(sb, 0f, -48f, 34f, false, isSemProceed, false)
                sb.appendLine("""</g>""")
            }
            SignalType.TRAP -> {
                sb.appendLine("""<g$semFlip>""")
                appendSemPost(sb, 74)
                appendSemBlade(sb, 0f, -60f, 34f, false, isSemProceed, false)
                sb.appendLine("""<rect x="-26" y="-72" width="2.6" height="18" fill="#f8fafc" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<rect x="-30" y="-74" width="11" height="3" fill="#f8fafc" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<rect x="-30" y="-74" width="3.5" height="3" fill="#0f172a" />""")
                sb.appendLine("""</g>""")
            }
            SignalType.DISC -> {
                val rot = if (isSemProceed || isShunt) -45 else 0
                sb.appendLine("""<g$semFlip>""")
                sb.appendLine("""<rect x="-10" y="-3" width="20" height="3" fill="#1e293b" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<rect x="-3.2" y="-24" width="6.4" height="21" fill="#334155" stroke="#0f172a" stroke-width="1.2" />""")
                sb.appendLine("""<line x1="-3" y1="-15" x2="-10" y2="-12" stroke="#0f172a" stroke-width="2" />""")
                sb.appendLine("""<circle cx="-10" cy="-12" r="4.2" fill="#f8fafc" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<g transform="translate(0, -34) rotate($rot)">""")
                sb.appendLine("""<circle cx="0" cy="0" r="11.5" fill="#f8fafc" />""")
                sb.appendLine("""<rect x="-10.8" y="-2.8" width="21.6" height="5.6" fill="#dc2626" />""")
                sb.appendLine("""<circle cx="0" cy="0" r="11.5" fill="none" stroke="#0f172a" stroke-width="1.3" />""")
                sb.appendLine("""<circle cx="0" cy="-6.8" r="2.3" fill="${if (isSemProceed || isShunt) "#22c55e" else "#14532d"}" />""")
                sb.appendLine("""<circle cx="4.5" cy="0" r="1.7" fill="${if (isRed) "#ef4444" else "#7f1d1d"}" />""")
                sb.appendLine("""</g>""")
                sb.appendLine("""</g>""")
            }
            SignalType.GLAMP -> {
                val lampCol = when {
                    isRed -> "#ef4444"
                    isYellow || isDoubleYellow -> "#facc15"
                    isGreen -> "#22c55e"
                    else -> "#ffffff"
                }
                sb.appendLine("""<rect x="-10" y="-3" width="20" height="3" fill="#1e293b" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<polygon points="-6.5,-3 6.5,-3 2.8,-20 -2.8,-20" fill="#334155" stroke="#0f172a" stroke-width="1.2" />""")
                sb.appendLine("""<rect x="-4" y="-24" width="8" height="4" fill="#475569" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<rect x="-9" y="-42" width="18" height="18" fill="#1e293b" stroke="#0f172a" stroke-width="1.3" />""")
                sb.appendLine("""<polygon points="-11.5,-42 0,-48.5 11.5,-42" fill="#334155" stroke="#0f172a" stroke-width="1.2" />""")
                sb.appendLine("""<rect x="-3.5" y="-51.5" width="7" height="3" fill="#334155" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<polygon points="-5.5,-51.5 0,-55 5.5,-51.5" fill="#1e293b" stroke="#0f172a" stroke-width="1.1" />""")
                sb.appendLine("""<circle cx="0" cy="-33" r="5.5" fill="#0f172a" />""")
                sb.appendLine("""<circle cx="0" cy="-33" r="4.2" fill="$lampCol" />""")
            }
        }
        sb.appendLine("""</g>""")

        val arrowY = if (above) postY - 18f else postY + 18f
        val arrowX = sig.x + if (sig.facing == FacingDirection.RIGHT) 22f else -22f
        val dirPts = if (sig.facing == FacingDirection.RIGHT) {
            "${arrowX - 3},${arrowY - 3.2f} ${arrowX + 8},$arrowY ${arrowX - 3},${arrowY + 3.2f}"
        } else {
            "${arrowX + 3},${arrowY - 3.2f} ${arrowX - 8},$arrowY ${arrowX + 3},${arrowY + 3.2f}"
        }
        sb.appendLine("""<line x1="${arrowX - 8}" y1="$arrowY" x2="${arrowX + 8}" y2="$arrowY" stroke="#1e293b" stroke-width="1.6" />""")
        sb.appendLine("""<polygon points="$dirPts" fill="#1e293b" />""")

        if (sig.customName.isNotBlank() || sig.note.isNotBlank()) {
            val labelX = sig.x + 26f
            val labelOffset = when (sig.type) {
                SignalType.HCS -> 76f
                SignalType.HCS2 -> 66f
                else -> 58f
            }
            val labelBaseY = if (above) postY - labelOffset else postY + labelOffset - 10f
            if (sig.note.isNotBlank()) {
                val noteY = if (sig.customName.isNotBlank()) labelBaseY - 13f else labelBaseY
                sb.appendLine("""<text x="$labelX" y="$noteY" fill="#0f172a" font-family="sans-serif" font-size="10.5" font-weight="800">${esc(sig.note)}</text>""")
            }
            if (sig.customName.isNotBlank()) {
                sb.appendLine("""<text x="$labelX" y="$labelBaseY" fill="#0f172a" font-family="sans-serif" font-size="11.5" font-weight="800">${esc(sig.customName)}</text>""")
            }
        }
    }

    private fun appendHoodedLens(sb: StringBuilder, cx: Float, cy: Float, r: Float, fill: String, dirSign: Float) {
        val sx = cx + dirSign * 0.9f
        sb.appendLine("""<circle cx="$sx" cy="$cy" r="$r" fill="$fill" />""")
        val x1 = sx - dirSign * (r * 0.4f)
        val y1 = cy - r - 1.3f
        val x2 = sx + dirSign * (r + 6.4f)
        val y2 = cy - r + 1.0f
        val x3 = sx + dirSign * (r + 5.3f)
        val y3 = cy + 1.4f
        val x4 = sx + dirSign * (r + 0.6f)
        val y4 = cy - 0.6f
        sb.appendLine("""<polygon points="$x1,$y1 $x2,$y2 $x3,$y3 $x4,$y4" fill="#0f172a" />""")
    }

    private fun appendRouteSector(sb: StringBuilder, topY: Float, dirSign: Float) {
        val sweep = if (dirSign >= 0f) 1 else 0
        val bottomY = topY + 11f
        sb.appendLine("""<path d="M 0 $topY L ${dirSign * 11f} $topY A 11 11 0 0 $sweep 0 $bottomY Z" fill="#334155" stroke="#1e293b" stroke-width="1.1" />""")
    }

    private fun appendSemPost(sb: StringBuilder, h: Int) {
        sb.appendLine("""<line x1="-11" y1="0" x2="11" y2="0" stroke="#1e293b" stroke-width="2" />""")
        sb.appendLine("""<rect x="-2.2" y="-$h" width="4.4" height="$h" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
        sb.appendLine("""<polygon points="-2.2,-$h 0,-${h + 6} 2.2,-$h" fill="#f8fafc" stroke="#1e293b" stroke-width="1.3" />""")
    }

    private fun appendSemBlade(
        sb: StringBuilder,
        px: Float,
        py: Float,
        len: Float,
        isDistant: Boolean,
        isProceed: Boolean,
        isCallingOn: Boolean
    ) {
        val h = if (isCallingOn) 6.5f else 8.5f
        val yTop = -h / 2f
        val rot = if (isProceed) -45 else 0
        sb.appendLine("""<g transform="translate($px, $py) rotate($rot)">""")
        if (isDistant) {
            sb.appendLine("""<polygon points="${-len},$yTop 2,$yTop 2,${yTop + h} ${-len},${yTop + h} ${-len + 7},0" fill="#facc15" stroke="#0f172a" stroke-width="1.2" />""")
            val cx = -len * 0.52f
            sb.appendLine("""<polyline points="${cx - 4},${yTop + 1} ${cx + 2},0 ${cx - 4},${yTop + h - 1}" fill="none" stroke="#0f172a" stroke-width="2" />""")
        } else {
            sb.appendLine("""<rect x="${-len}" y="$yTop" width="${len + 2}" height="$h" fill="#dc2626" stroke="#0f172a" stroke-width="1.2" />""")
            sb.appendLine("""<rect x="${-len * 0.72f}" y="${yTop + 0.6f}" width="4.5" height="${h - 1.2f}" fill="#ffffff" />""")
        }
        sb.appendLine("""<path d="M 2 ${yTop - 1.5f} A 5.5 5.5 0 0 1 7.5 0 L 2 0 Z" fill="${if (isDistant) "#facc15" else "#ef4444"}" stroke="#0f172a" stroke-width="1.1" />""")
        sb.appendLine("""<path d="M 2 0 L 7.5 0 A 5.5 5.5 0 0 1 2 ${yTop + h + 1.5f} Z" fill="#22c55e" stroke="#0f172a" stroke-width="1.1" />""")
        sb.appendLine("""<circle cx="0" cy="0" r="2" fill="#f8fafc" stroke="#0f172a" stroke-width="1" />""")
        sb.appendLine("""</g>""")
    }

    private fun appendAnnotation(sb: StringBuilder, ann: AnnotationItem) {
        val colorCss = String.format("#%06X", 0xFFFFFF and ann.colorHex.toInt())
        val markerId = when (ann.colorHex) {
            0xFFB91C1CL -> "url(#inkArrowRed)"
            0xFF1E3A8AL -> "url(#inkArrowBlue)"
            0xFF15803DL -> "url(#inkArrowGreen)"
            else -> "url(#inkArrowDark)"
        }
        when (ann) {
            is AnnotationItem.Freehand -> {
                if (ann.points.isEmpty()) return
                val d = buildString {
                    append("M ${ann.points.first().x.roundToInt()} ${ann.points.first().y.roundToInt()}")
                    ann.points.drop(1).forEach { append(" L ${it.x.roundToInt()} ${it.y.roundToInt()}") }
                }
                sb.appendLine("""<path d="$d" fill="none" stroke="$colorCss" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" />""")
            }
            is AnnotationItem.Arrow -> {
                sb.appendLine("""<line x1="${ann.x1}" y1="${ann.y1}" x2="${ann.x2}" y2="${ann.y2}" stroke="$colorCss" stroke-width="2.4" stroke-linecap="round" marker-end="$markerId" />""")
            }
            is AnnotationItem.Oval -> {
                val rx = abs(ann.x2 - ann.x1) / 2f
                val ry = abs(ann.y2 - ann.y1) / 2f
                val cx = (ann.x1 + ann.x2) / 2f
                val cy = (ann.y1 + ann.y2) / 2f
                sb.appendLine("""<ellipse cx="$cx" cy="$cy" rx="$rx" ry="$ry" fill="none" stroke="$colorCss" stroke-width="2" />""")
            }
        }
    }
}
