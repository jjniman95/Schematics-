package com.example.render

import com.example.model.AnnotationItem
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.InkColorOption
import com.example.model.LabelStyle
import com.example.model.Point2D
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SignalAspect
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackDirection
import com.example.model.TrackLine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Embeds and extracts editable [SchematicState] JSON inside exported PNG files
 * (`zTXt` chunk) and JPEG files (chunked `APP1` segment) using `SLR_SCHEMATIC_V1`.
 */
object PngSchematicCodec {

    private const val KEYWORD = "SLR_SCHEMATIC_V1"
    private const val JPEG_MAX_CHUNK_DATA = 60_000
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )
    private val JPEG_APP1_PREFIX = "$KEYWORD\u0000".toByteArray(StandardCharsets.ISO_8859_1)

    fun injectSchematicMetadata(pngBytes: ByteArray, state: SchematicState): ByteArray {
        if (!hasPngSignature(pngBytes)) return pngBytes
        val iendOffset = findChunkOffset(pngBytes, "IEND") ?: return pngBytes

        val jsonBytes = stateToJson(state).toString().toByteArray(StandardCharsets.UTF_8)
        val compressed = deflateBytes(jsonBytes)

        val chunkDataOut = ByteArrayOutputStream()
        chunkDataOut.write(KEYWORD.toByteArray(StandardCharsets.ISO_8859_1))
        chunkDataOut.write(0) // Null separator
        chunkDataOut.write(0) // Compression method 0 (zlib/deflate)
        chunkDataOut.write(compressed)
        val chunkData = chunkDataOut.toByteArray()

        val typeBytes = "zTXt".toByteArray(StandardCharsets.ISO_8859_1)
        val crc = CRC32().apply {
            update(typeBytes)
            update(chunkData)
        }.value.toInt()

        val out = ByteArrayOutputStream(pngBytes.size + chunkData.size + 12)
        out.write(pngBytes, 0, iendOffset)
        out.write(intToBigEndian(chunkData.size))
        out.write(typeBytes)
        out.write(chunkData)
        out.write(intToBigEndian(crc))
        out.write(pngBytes, iendOffset, pngBytes.size - iendOffset)
        return out.toByteArray()
    }

    fun injectJpegSchematicMetadata(jpegBytes: ByteArray, state: SchematicState): ByteArray {
        if (!hasJpegSignature(jpegBytes)) return jpegBytes

        val jsonBytes = stateToJson(state).toString().toByteArray(StandardCharsets.UTF_8)
        val compressed = deflateBytes(jsonBytes)
        val totalParts = ((compressed.size + JPEG_MAX_CHUNK_DATA - 1) / JPEG_MAX_CHUNK_DATA)
            .coerceAtLeast(1)
        if (totalParts > 255) return jpegBytes

        // Insert right after SOI (and any leading APP0/JFIF segment) to stay strictly JFIF-compliant.
        var insertOffset = 2
        if (jpegBytes.size >= 6 &&
            (jpegBytes[2].toInt() and 0xFF) == 0xFF &&
            (jpegBytes[3].toInt() and 0xFF) == 0xE0
        ) {
            val app0Len = readUShortBigEndian(jpegBytes, 4)
            if (app0Len >= 2 && 4 + app0Len <= jpegBytes.size) {
                insertOffset = 4 + app0Len
            }
        }

        val out = ByteArrayOutputStream(jpegBytes.size + compressed.size + totalParts * 32)
        out.write(jpegBytes, 0, insertOffset)

        for (part in 0 until totalParts) {
            val start = part * JPEG_MAX_CHUNK_DATA
            val end = minOf(start + JPEG_MAX_CHUNK_DATA, compressed.size)
            val sliceLen = end - start
            val payloadLen = JPEG_APP1_PREFIX.size + 2 + sliceLen
            val segmentLength = payloadLen + 2 // Includes the 2-byte length field itself

            out.write(0xFF)
            out.write(0xE1) // APP1
            out.write((segmentLength ushr 8) and 0xFF)
            out.write(segmentLength and 0xFF)
            out.write(JPEG_APP1_PREFIX)
            out.write(part and 0xFF)
            out.write(totalParts and 0xFF)
            out.write(compressed, start, sliceLen)
        }

        out.write(jpegBytes, insertOffset, jpegBytes.size - insertOffset)
        return out.toByteArray()
    }

    fun isJpegBytes(bytes: ByteArray): Boolean = hasJpegSignature(bytes)

    fun extractSchematicState(imageBytes: ByteArray): SchematicState? {
        if (hasPngSignature(imageBytes)) return extractPngSchematicState(imageBytes)
        if (hasJpegSignature(imageBytes)) return extractJpegSchematicState(imageBytes)
        return null
    }

    private fun extractPngSchematicState(pngBytes: ByteArray): SchematicState? {
        var offset = 8
        while (offset + 12 <= pngBytes.size) {
            val length = readIntBigEndian(pngBytes, offset)
            if (length < 0 || offset + 12L + length > pngBytes.size) break
            val type = String(pngBytes, offset + 4, 4, StandardCharsets.ISO_8859_1)
            val dataStart = offset + 8
            val keyBytes = KEYWORD.toByteArray(StandardCharsets.ISO_8859_1)

            if (type == "zTXt" && length > keyBytes.size + 2) {
                if (matchesPrefix(pngBytes, dataStart, keyBytes) &&
                    pngBytes[dataStart + keyBytes.size] == 0.toByte()
                ) {
                    val compStart = dataStart + keyBytes.size + 2
                    val compLen = length - (keyBytes.size + 2)
                    val inflated = runCatching {
                        inflateBytes(pngBytes, compStart, compLen)
                    }.getOrNull()
                    if (inflated != null) {
                        val jsonStr = String(inflated, StandardCharsets.UTF_8)
                        return runCatching { jsonToState(JSONObject(jsonStr)) }.getOrNull()
                    }
                }
            } else if (type == "tEXt" && length > keyBytes.size + 1) {
                if (matchesPrefix(pngBytes, dataStart, keyBytes) &&
                    pngBytes[dataStart + keyBytes.size] == 0.toByte()
                ) {
                    val txtStart = dataStart + keyBytes.size + 1
                    val txtLen = length - (keyBytes.size + 1)
                    val jsonStr = String(pngBytes, txtStart, txtLen, StandardCharsets.UTF_8)
                    return runCatching { jsonToState(JSONObject(jsonStr)) }.getOrNull()
                }
            }

            if (type == "IEND") break
            offset += 12 + length
        }
        return null
    }

    private fun extractJpegSchematicState(jpegBytes: ByteArray): SchematicState? {
        var offset = 2
        val parts = mutableMapOf<Int, ByteArray>()
        var expectedTotal = -1

        while (offset + 4 <= jpegBytes.size) {
            if ((jpegBytes[offset].toInt() and 0xFF) != 0xFF) break
            var markerOffset = offset + 1
            while (markerOffset < jpegBytes.size && (jpegBytes[markerOffset].toInt() and 0xFF) == 0xFF) {
                markerOffset++
            }
            if (markerOffset >= jpegBytes.size) break
            val marker = jpegBytes[markerOffset].toInt() and 0xFF

            // Stop at Start Of Scan (0xDA) or End Of Image (0xD9)
            if (marker == 0xDA || marker == 0xD9) break
            // Standalone markers without length field (RST0-RST7, SOI, TEM)
            if (marker in 0xD0..0xD8 || marker == 0x01) {
                offset = markerOffset + 1
                continue
            }

            val lenOffset = markerOffset + 1
            if (lenOffset + 2 > jpegBytes.size) break
            val segLen = readUShortBigEndian(jpegBytes, lenOffset)
            if (segLen < 2) break
            val dataStart = lenOffset + 2
            val dataLen = segLen - 2
            if (dataStart + dataLen > jpegBytes.size) break

            if (marker == 0xE1 && dataLen >= JPEG_APP1_PREFIX.size + 2) {
                if (matchesPrefix(jpegBytes, dataStart, JPEG_APP1_PREFIX)) {
                    val partIdx = jpegBytes[dataStart + JPEG_APP1_PREFIX.size].toInt() and 0xFF
                    val total = jpegBytes[dataStart + JPEG_APP1_PREFIX.size + 1].toInt() and 0xFF
                    if (total > 0 && partIdx < total) {
                        expectedTotal = total
                        val chunkStart = dataStart + JPEG_APP1_PREFIX.size + 2
                        val chunkLen = dataLen - JPEG_APP1_PREFIX.size - 2
                        parts[partIdx] = jpegBytes.copyOfRange(chunkStart, chunkStart + chunkLen)
                    }
                }
            }

            offset = dataStart + dataLen
        }

        if (expectedTotal <= 0 || parts.size < expectedTotal) return null
        val combined = ByteArrayOutputStream()
        for (i in 0 until expectedTotal) {
            val part = parts[i] ?: return null
            combined.write(part)
        }
        val inflated = runCatching {
            val raw = combined.toByteArray()
            inflateBytes(raw, 0, raw.size)
        }.getOrNull() ?: return null
        val jsonStr = String(inflated, StandardCharsets.UTF_8)
        return runCatching { jsonToState(JSONObject(jsonStr)) }.getOrNull()
    }

    private fun hasPngSignature(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        for (i in 0 until 8) {
            if (bytes[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun hasJpegSignature(bytes: ByteArray): Boolean {
        return bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
    }

    private fun readUShortBigEndian(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
    }

    private fun findChunkOffset(bytes: ByteArray, targetType: String): Int? {
        var offset = 8
        while (offset + 12 <= bytes.size) {
            val length = readIntBigEndian(bytes, offset)
            if (length < 0 || offset + 12L + length > bytes.size) return null
            val type = String(bytes, offset + 4, 4, StandardCharsets.ISO_8859_1)
            if (type == targetType) return offset
            offset += 12 + length
        }
        return null
    }

    private fun matchesPrefix(bytes: ByteArray, start: Int, prefix: ByteArray): Boolean {
        if (start + prefix.size > bytes.size) return false
        for (i in prefix.indices) {
            if (bytes[start + i] != prefix[i]) return false
        }
        return true
    }

    private fun readIntBigEndian(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 4).int
    }

    private fun intToBigEndian(value: Int): ByteArray {
        return ByteBuffer.allocate(4).putInt(value).array()
    }

    private fun deflateBytes(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            if (count > 0) out.write(buf, 0, count) else break
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflateBytes(input: ByteArray, offset: Int, length: Int): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input, offset, length)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!inflater.finished()) {
            val count = inflater.inflate(buf)
            if (count > 0) {
                out.write(buf, 0, count)
            } else if (inflater.needsInput() || inflater.needsDictionary()) {
                break
            }
        }
        inflater.end()
        return out.toByteArray()
    }

    private fun stateToJson(state: SchematicState): JSONObject {
        return JSONObject().apply {
            put("headerTitle", state.headerTitle)
            put("headerSubtitle", state.headerSubtitle)
            put("drawingNo", state.drawingNo)
            put("downLineLabel", state.downLineLabel)
            put("upLineLabel", state.upLineLabel)
            put("showMainTracks", state.showMainTracks)
            put("showSleepers", state.showSleepers)
            put("hideShortCodes", state.hideShortCodes)
            put("showLegend", state.showLegend)
            put("showAnnotations", state.showAnnotations)
            put("showFrame", state.showFrame)

            put("elements", JSONArray().apply {
                state.elements.forEach { el ->
                    put(JSONObject().apply {
                        put("id", el.id)
                        put("type", el.type.name)
                        put("x", el.x.toDouble())
                        put("y", el.y.toDouble())
                        put("w", el.w.toDouble())
                        put("h", el.h.toDouble())
                        if (el.label != null) put("label", el.label)
                        if (el.sublabel != null) put("sublabel", el.sublabel)
                        if (el.text != null) put("text", el.text)
                        put("style", el.style.name)
                        put("colorHex", el.colorHex)
                        put("trackDirection", el.trackDirection.name)
                        put("showSleepers", el.showSleepers)
                        put("fontSize", el.fontSize.toDouble())
                        put("arrowAngle", el.arrowAngle.toDouble())
                    })
                }
            })

            put("signals", JSONArray().apply {
                state.signals.forEach { sig ->
                    put(JSONObject().apply {
                        put("id", sig.id)
                        put("type", sig.type.name)
                        put("number", sig.number)
                        put("customName", sig.customName)
                        put("x", sig.x.toDouble())
                        put("y", sig.y.toDouble())
                        put("track", sig.track.name)
                        put("facing", sig.facing.name)
                        put("placement", sig.placement.name)
                        put("aspect", sig.aspect.name)
                        put("note", sig.note)
                    })
                }
            })

            put("annotations", JSONArray().apply {
                state.annotations.forEach { ann ->
                    put(JSONObject().apply {
                        put("id", ann.id)
                        put("colorHex", ann.colorHex)
                        when (ann) {
                            is AnnotationItem.Freehand -> {
                                put("kind", "FREEHAND")
                                put("points", JSONArray().apply {
                                    ann.points.forEach { pt ->
                                        put(JSONObject().apply {
                                            put("x", pt.x.toDouble())
                                            put("y", pt.y.toDouble())
                                        })
                                    }
                                })
                            }
                            is AnnotationItem.Arrow -> {
                                put("kind", "ARROW")
                                put("x1", ann.x1.toDouble())
                                put("y1", ann.y1.toDouble())
                                put("x2", ann.x2.toDouble())
                                put("y2", ann.y2.toDouble())
                            }
                            is AnnotationItem.Oval -> {
                                put("kind", "OVAL")
                                put("x1", ann.x1.toDouble())
                                put("y1", ann.y1.toDouble())
                                put("x2", ann.x2.toDouble())
                                put("y2", ann.y2.toDouble())
                            }
                        }
                    })
                }
            })
        }
    }

    private fun jsonToState(obj: JSONObject): SchematicState {
        val elementsArr = obj.optJSONArray("elements") ?: JSONArray()
        val elements = buildList {
            for (i in 0 until elementsArr.length()) {
                val item = elementsArr.optJSONObject(i) ?: continue
                val type = enumOrNull<ElementType>(item.optString("type")) ?: continue
                add(
                    SchematicElement(
                        id = item.optString("id", "el_${i}"),
                        type = type,
                        x = item.optDouble("x", 0.0).toFloat(),
                        y = item.optDouble("y", 0.0).toFloat(),
                        w = item.optDouble("w", 0.0).toFloat(),
                        h = item.optDouble("h", 0.0).toFloat(),
                        label = if (item.has("label")) item.optString("label") else null,
                        sublabel = if (item.has("sublabel")) item.optString("sublabel") else null,
                        text = if (item.has("text")) item.optString("text") else null,
                        style = enumOrNull<LabelStyle>(item.optString("style")) ?: LabelStyle.HAND,
                        colorHex = item.optLong("colorHex", InkColorOption.DARK.hex),
                        trackDirection = enumOrNull<TrackDirection>(item.optString("trackDirection")) ?: TrackDirection.BOTH,
                        showSleepers = item.optBoolean("showSleepers", true),
                        fontSize = item.optDouble("fontSize", 22.0).toFloat(),
                        arrowAngle = item.optDouble("arrowAngle", 0.0).toFloat()
                    )
                )
            }
        }

        val signalsArr = obj.optJSONArray("signals") ?: JSONArray()
        val signals = buildList {
            for (i in 0 until signalsArr.length()) {
                val item = signalsArr.optJSONObject(i) ?: continue
                val type = enumOrNull<SignalType>(item.optString("type"))
                    ?: SignalType.fromCode(item.optString("type"))
                add(
                    SignalItem(
                        id = item.optString("id", "sig_${i}"),
                        type = type,
                        number = item.optString("number", "01"),
                        customName = item.optString("customName", ""),
                        x = item.optDouble("x", 320.0).toFloat(),
                        y = item.optDouble("y", 340.0).toFloat(),
                        track = enumOrNull<TrackLine>(item.optString("track")) ?: TrackLine.UP,
                        facing = enumOrNull<FacingDirection>(item.optString("facing")) ?: FacingDirection.RIGHT,
                        placement = enumOrNull<SignalPlacement>(item.optString("placement")) ?: SignalPlacement.ABOVE,
                        aspect = enumOrNull<SignalAspect>(item.optString("aspect")) ?: SignalAspect.RED,
                        note = item.optString("note", "")
                    )
                )
            }
        }

        val annArr = obj.optJSONArray("annotations") ?: JSONArray()
        val annotations = buildList {
            for (i in 0 until annArr.length()) {
                val item = annArr.optJSONObject(i) ?: continue
                val id = item.optString("id", "ann_${i}")
                val colorHex = item.optLong("colorHex", InkColorOption.NAVY.hex)
                when (item.optString("kind")) {
                    "FREEHAND" -> {
                        val ptsArr = item.optJSONArray("points") ?: JSONArray()
                        val pts = buildList {
                            for (p in 0 until ptsArr.length()) {
                                val ptObj = ptsArr.optJSONObject(p) ?: continue
                                add(
                                    Point2D(
                                        x = ptObj.optDouble("x", 0.0).toFloat(),
                                        y = ptObj.optDouble("y", 0.0).toFloat()
                                    )
                                )
                            }
                        }
                        if (pts.isNotEmpty()) add(AnnotationItem.Freehand(id, colorHex, pts))
                    }
                    "ARROW" -> add(
                        AnnotationItem.Arrow(
                            id = id,
                            colorHex = colorHex,
                            x1 = item.optDouble("x1", 0.0).toFloat(),
                            y1 = item.optDouble("y1", 0.0).toFloat(),
                            x2 = item.optDouble("x2", 0.0).toFloat(),
                            y2 = item.optDouble("y2", 0.0).toFloat()
                        )
                    )
                    "OVAL" -> add(
                        AnnotationItem.Oval(
                            id = id,
                            colorHex = colorHex,
                            x1 = item.optDouble("x1", 0.0).toFloat(),
                            y1 = item.optDouble("y1", 0.0).toFloat(),
                            x2 = item.optDouble("x2", 0.0).toFloat(),
                            y2 = item.optDouble("y2", 0.0).toFloat()
                        )
                    )
                }
            }
        }

        return SchematicState(
            headerTitle = obj.optString("headerTitle", "SRI LANKA RAILWAYS (SLR) - TRACK & SIGNALING SCHEMATIC"),
            headerSubtitle = obj.optString("headerSubtitle", "STATION NAME • TRACK & SIGNALING LAYOUT"),
            drawingNo = obj.optString("drawingNo", "SLR/SIG-01"),
            downLineLabel = obj.optString("downLineLabel", "DOWN LINE (LANDSIDE - TO GALLE / MATARA)"),
            upLineLabel = obj.optString("upLineLabel", "UP LINE (SEASIDE - TO COLOMBO FORT)"),
            showMainTracks = obj.optBoolean("showMainTracks", false),
            showSleepers = obj.optBoolean("showSleepers", true),
            hideShortCodes = obj.optBoolean("hideShortCodes", true),
            showLegend = obj.optBoolean("showLegend", true),
            showAnnotations = obj.optBoolean("showAnnotations", true),
            showFrame = obj.optBoolean("showFrame", true),
            backgroundImagePath = null,
            backgroundAlpha = 1f,
            elements = elements,
            signals = signals,
            annotations = annotations
        )
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String): T? {
        return enumValues<T>().firstOrNull { it.name == name }
    }
}
