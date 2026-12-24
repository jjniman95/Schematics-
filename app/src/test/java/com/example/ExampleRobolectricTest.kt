package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.SchematicElement
import com.example.model.SchematicState
import com.example.model.SignalAspect
import com.example.model.SignalItem
import com.example.model.SignalPlacement
import com.example.model.SignalType
import com.example.model.TrackLine
import com.example.render.PngSchematicCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SLR Schematic", appName)
  }

  @Test
  fun `png schematic codec round trips signals and elements`() {
    val minimalPng = buildMinimalPng()
    val state = SchematicState(
      headerTitle = "FORT STATION",
      signals = listOf(
        SignalItem(
          id = "sig_1",
          type = SignalType.HCS,
          number = "54",
          customName = "HOME 54",
          x = 320f,
          y = 340f,
          track = TrackLine.UP,
          facing = FacingDirection.RIGHT,
          placement = SignalPlacement.ABOVE,
          aspect = SignalAspect.GREEN,
          note = "WRONG LINE"
        )
      ),
      elements = listOf(
        SchematicElement(
          id = "el_1",
          type = ElementType.TRACK_LINE,
          x = 140f,
          y = 340f,
          w = 900f,
          h = 16f,
          label = "MAIN LINE"
        )
      )
    )
    val injected = PngSchematicCodec.injectSchematicMetadata(minimalPng, state)
    val restored = PngSchematicCodec.extractSchematicState(injected)
    assertNotNull(restored)
    assertEquals("FORT STATION", restored?.headerTitle)
    assertEquals(1, restored?.signals?.size)
    assertEquals("HOME 54", restored?.signals?.first()?.customName)
    assertEquals(1, restored?.elements?.size)
    assertEquals("MAIN LINE", restored?.elements?.first()?.label)
  }

  @Test
  fun `jpeg schematic codec round trips signals and elements`() {
    val minimalJpeg = buildMinimalJpeg()
    val state = SchematicState(
      headerTitle = "MARADANA",
      signals = listOf(
        SignalItem(
          id = "sig_jpg_1",
          type = SignalType.HCS2,
          number = "12",
          customName = "STARTER 12",
          x = 400f,
          y = 320f,
          track = TrackLine.DOWN,
          facing = FacingDirection.LEFT,
          placement = SignalPlacement.BELOW,
          aspect = SignalAspect.YELLOW,
          note = "CHECK"
        )
      ),
      elements = listOf(
        SchematicElement(
          id = "el_jpg_1",
          type = ElementType.PLATFORM_ISLAND,
          x = 200f,
          y = 300f,
          w = 420f,
          h = 66f,
          label = "PLATFORM 1"
        )
      )
    )
    val injected = PngSchematicCodec.injectJpegSchematicMetadata(minimalJpeg, state)
    assertEquals(true, PngSchematicCodec.isJpegBytes(injected))
    val restored = PngSchematicCodec.extractSchematicState(injected)
    assertNotNull(restored)
    assertEquals("MARADANA", restored?.headerTitle)
    assertEquals(1, restored?.signals?.size)
    assertEquals("STARTER 12", restored?.signals?.first()?.customName)
    assertEquals(1, restored?.elements?.size)
    assertEquals("PLATFORM 1", restored?.elements?.first()?.label)
  }

  private fun buildMinimalJpeg(): ByteArray {
    // SOI + minimal APP0 (JFIF) + SOS + EOI
    return byteArrayOf(
      0xFF.toByte(), 0xD8.toByte(),
      0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10,
      'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 0x00,
      0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
      0xFF.toByte(), 0xDA.toByte(), 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00,
      0xFF.toByte(), 0xD9.toByte()
    )
  }

  private fun buildMinimalPng(): ByteArray {
    val out = ByteArrayOutputStream()
    out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
    val ihdr = ByteBuffer.allocate(13)
      .putInt(1)
      .putInt(1)
      .put(8)
      .put(2)
      .put(0)
      .put(0)
      .put(0)
      .array()
    writeChunk(out, "IHDR", ihdr)
    writeChunk(out, "IEND", ByteArray(0))
    return out.toByteArray()
  }

  private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
    val typeBytes = type.toByteArray(StandardCharsets.ISO_8859_1)
    val crc = CRC32().apply {
      update(typeBytes)
      update(data)
    }.value.toInt()
    out.write(ByteBuffer.allocate(4).putInt(data.size).array())
    out.write(typeBytes)
    out.write(data)
    out.write(ByteBuffer.allocate(4).putInt(crc).array())
  }
}
