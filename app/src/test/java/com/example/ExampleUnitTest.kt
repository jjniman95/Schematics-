package com.example

import com.example.model.ElementType
import com.example.model.FacingDirection
import com.example.model.InkColorOption
import com.example.model.LabelStyle
import com.example.model.SignalType
import com.example.model.TrackLine
import com.example.render.SchematicSvgExporter
import com.example.viewmodel.SchematicViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun viewModelStartsBlankAndSupportsUndoRedo() {
    val vm = SchematicViewModel()
    assertTrue(vm.uiState.value.schematic.signals.isEmpty())
    assertTrue(vm.uiState.value.schematic.elements.isEmpty())
    assertFalse(vm.uiState.value.canUndo)

    vm.addSignal(
      type = SignalType.HCS2,
      number = "27a",
      track = TrackLine.UP,
      facing = FacingDirection.RIGHT,
      note = "wrong line",
      customName = "down home"
    )
    assertEquals(1, vm.uiState.value.schematic.signals.size)
    assertEquals("27A", vm.uiState.value.schematic.signals.first().number)
    assertEquals("DOWN HOME", vm.uiState.value.schematic.signals.first().customName)
    assertTrue(vm.uiState.value.canUndo)

    vm.addElement(ElementType.TRACK_LINE)
    vm.addHandNote("caution", LabelStyle.HAND, InkColorOption.RED.hex, 22f)
    assertEquals(2, vm.uiState.value.schematic.elements.size)

    vm.undo()
    assertEquals(1, vm.uiState.value.schematic.elements.size)
    assertTrue(vm.uiState.value.canRedo)

    vm.redo()
    assertEquals(2, vm.uiState.value.schematic.elements.size)

    vm.clearAllToBlank()
    assertTrue(vm.uiState.value.schematic.signals.isEmpty())
    assertTrue(vm.uiState.value.schematic.elements.isEmpty())
  }

  @Test
  fun svgExporterHandlesAllSignalTypes() {
    val vm = SchematicViewModel()
    SignalType.entries.forEach { sigType ->
      vm.addSignal(
        type = sigType,
        number = "01",
        track = TrackLine.DOWN,
        facing = FacingDirection.LEFT,
        note = "",
        customName = sigType.shortTitle
      )
    }
    val svg = SchematicSvgExporter.generateSvg(vm.uiState.value.schematic)
    assertTrue(svg.contains("<svg"))
    assertTrue(svg.contains("</svg>"))
  }
}
