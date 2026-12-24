package com.example.model

const val LOGICAL_WIDTH = 1280f
const val LOGICAL_HEIGHT = 720f
const val DOWN_Y = 300f
const val UP_Y = 430f

enum class SignalCategory {
    COLOR_LIGHT,
    SEMAPHORE
}

enum class SignalType(
    val code: String,
    val shortTitle: String,
    val longName: String,
    val sinhalaName: String,
    val description: String,
    val category: SignalCategory
) {
    HCS(
        code = "HCS",
        shortTitle = "High Control 4U",
        longName = "HIGH CONTROL SIGNAL",
        sinhalaName = "උස පාලන සංඥා",
        description = "4-Unit: 3+2+1+Call-On 3L",
        category = SignalCategory.COLOR_LIGHT
    ),
    HCS2(
        code = "HCS2",
        shortTitle = "High Control 2U",
        longName = "HIGH CONTROL SIGNAL (2U)",
        sinhalaName = "උස පාලන සංඥා (ඒකක 2)",
        description = "2-Unit: 3-Aspect + 2-Aspect",
        category = SignalCategory.COLOR_LIGHT
    ),
    LCS(
        code = "LCS",
        shortTitle = "Low Control",
        longName = "LOW CONTROL SIGNAL",
        sinhalaName = "පහත් පාලන සංඥා",
        description = "Single + Route",
        category = SignalCategory.COLOR_LIGHT
    ),
    AB(
        code = "AB",
        shortTitle = "Auto Block",
        longName = "AUTOMATIC BLOCK SIGNAL",
        sinhalaName = "ස්වයංක්‍රීය බ්ලොක් සංඥා",
        description = "3-Aspect Permissive",
        category = SignalCategory.COLOR_LIGHT
    ),
    AA(
        code = "AA",
        shortTitle = "Auto Approach",
        longName = "AUTOMATIC APPROACH SIGNAL",
        sinhalaName = "ස්වයංක්‍රීය ප්‍රවේශීමේ සංඥා",
        description = "Main + Side 2-Light",
        category = SignalCategory.COLOR_LIGHT
    ),
    GS(
        code = "GS",
        shortTitle = "Gate Signal",
        longName = "GATE SIGNAL",
        sinhalaName = "ගේට්ටු සංඥා",
        description = "5-Red + 5-Green Level Crossing",
        category = SignalCategory.COLOR_LIGHT
    ),
    GW(
        code = "GW",
        shortTitle = "Gate Warning",
        longName = "GATE WARNING SIGNAL",
        sinhalaName = "ගේට්ටු අනතුරු සංඥා",
        description = "Yellow/W/Green + X Crossbuck",
        category = SignalCategory.COLOR_LIGHT
    ),
    COL(
        code = "COL",
        shortTitle = "Call-On Light",
        longName = "CALLING-ON LIGHT SIGNAL",
        sinhalaName = "කැඳවුම් ආලෝක සංඥා",
        description = "3-Light Chamfered Call-On",
        category = SignalCategory.COLOR_LIGHT
    ),
    SEM(
        code = "SEM",
        shortTitle = "Semaphore Stop",
        longName = "SEMAPHORE STOP SIGNAL",
        sinhalaName = "සෙමෆෝ සංඥා",
        description = "Stop Blade + Spectacle",
        category = SignalCategory.SEMAPHORE
    ),
    DIST(
        code = "DIST",
        shortTitle = "Distant Signal",
        longName = "DISTANT SIGNAL",
        sinhalaName = "ඈත සංඥාව",
        description = "Yellow Fish-Tail Blade",
        category = SignalCategory.SEMAPHORE
    ),
    BRK(
        code = "BRK",
        shortTitle = "Bracket Signal",
        longName = "BRACKET SIGNAL",
        sinhalaName = "කරු සංඥා",
        description = "Stepped Dual Dolls",
        category = SignalCategory.SEMAPHORE
    ),
    CALL(
        code = "CALL",
        shortTitle = "Calling-On Sig.",
        longName = "CALLING-ON SIGNAL",
        sinhalaName = "කැඳවුම් සංඥා",
        description = "Stop Arm + Calling-On Arm",
        category = SignalCategory.SEMAPHORE
    ),
    COACT(
        code = "COACT",
        shortTitle = "Co-Acting Arms",
        longName = "CO-ACTING ARMS SIGNAL",
        sinhalaName = "එකවිට ක්‍රියාකරන අත්",
        description = "Dual Synchronized Arms",
        category = SignalCategory.SEMAPHORE
    ),
    TRAP(
        code = "TRAP",
        shortTitle = "Trap Points Sig.",
        longName = "TRAP POINTS SIGNAL",
        sinhalaName = "විමැන්නුම් පොයින්ට් සංඥා",
        description = "Arm + T-Trap Indicator",
        category = SignalCategory.SEMAPHORE
    ),
    DISC(
        code = "DISC",
        shortTitle = "Disc Signal",
        longName = "GROUND DISC SIGNAL",
        sinhalaName = "තැටි සංඥා",
        description = "Red-Band White Shunt Disc",
        category = SignalCategory.SEMAPHORE
    ),
    GLAMP(
        code = "GLAMP",
        shortTitle = "Ground Lamp",
        longName = "GROUND LAMP SIGNAL",
        sinhalaName = "බිම් ලාම්පු සංඥා",
        description = "Lantern Aspect + Pedestal",
        category = SignalCategory.SEMAPHORE
    );

    companion object {
        fun fromCode(code: String?): SignalType {
            return entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: HCS
        }
    }
}

enum class SignalAspect(val wireName: String, val displayLabel: String) {
    RED("red", "Danger / Stop (Red)"),
    YELLOW("yellow", "Caution (1-Yellow)"),
    DOUBLE_YELLOW("double_yellow", "Caution (2-Yellow)"),
    GREEN("green", "Clear / Proceed (Green)"),
    SHUNT("shunt", "Call-On 3-Lights / Shunt");

    fun next(): SignalAspect {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

enum class TrackLine(val wireName: String, val label: String) {
    DOWN("down", "Down Line (Top / Landside)"),
    UP("up", "Up Line (Bottom / Seaside)")
}

enum class SignalPlacement(val wireName: String, val label: String) {
    ABOVE("above", "Above Track"),
    BELOW("below", "Below Track")
}

enum class FacingDirection(val wireName: String, val label: String) {
    RIGHT("right", "Right (→ Colombo Fort)"),
    LEFT("left", "Left (← Galle / Matara)")
}

enum class TrackDirection(val label: String) {
    RIGHT("Right (→)"),
    LEFT("Left (←)"),
    BOTH("Bi-Directional (↔)"),
    NONE("No Arrows")
}

data class SignalItem(
    val id: String,
    val type: SignalType,
    val number: String,
    val customName: String = "",
    val x: Float,
    val y: Float,
    val track: TrackLine,
    val facing: FacingDirection,
    val placement: SignalPlacement,
    val aspect: SignalAspect,
    val note: String = ""
)

enum class ElementType(val displayName: String) {
    TRACK_LINE("Track Line"),
    SIDING_LOOP("Loop / Siding Track"),
    PLATFORM_SIDE_DOWN("Platform 1 (Landside)"),
    PLATFORM_SIDE_UP("Platform 2 (Seaside)"),
    PLATFORM_ISLAND("Island Platform"),
    FOOTBRIDGE("Footbridge"),
    CROSSOVER_DOWN_TO_UP("Crossover (\\)"),
    CROSSOVER_UP_TO_DOWN("Crossover (/)"),
    SCISSORS_CROSSOVER("Scissors Crossover (X)"),
    TEXT_LABEL("Hand Note / Label"),
    DIRECTION_ARROW("Direction Arrow");

    fun isCrossover(): Boolean =
        this == CROSSOVER_DOWN_TO_UP || this == CROSSOVER_UP_TO_DOWN || this == SCISSORS_CROSSOVER

    fun isTrackStructure(): Boolean =
        this == TRACK_LINE || this == SIDING_LOOP || isCrossover()

    fun isPlatform(): Boolean =
        this == PLATFORM_SIDE_DOWN || this == PLATFORM_SIDE_UP || this == PLATFORM_ISLAND
}

enum class LabelStyle(val label: String) {
    HAND("Hand-Drawn"),
    TECH("Technical CAD")
}

enum class InkColorOption(val hex: Long, val label: String) {
    DARK(0xFF1E293B, "Dark Ink"),
    NAVY(0xFF1E3A8A, "Navy Blue"),
    RED(0xFFB91C1C, "Red Callout"),
    GREEN(0xFF15803D, "Emerald Ink")
}

data class SchematicElement(
    val id: String,
    val type: ElementType,
    val x: Float,
    val y: Float,
    val w: Float = 0f,
    val h: Float = 0f,
    val label: String? = null,
    val sublabel: String? = null,
    val text: String? = null,
    val style: LabelStyle = LabelStyle.HAND,
    val colorHex: Long = InkColorOption.DARK.hex,
    val trackDirection: TrackDirection = TrackDirection.BOTH,
    val showSleepers: Boolean = true,
    val fontSize: Float = 22f,
    val arrowAngle: Float = 0f
)

enum class DrawTool(val label: String) {
    FREEHAND("Pen"),
    ARROW("Arrow"),
    OVAL("Oval")
}

data class Point2D(val x: Float, val y: Float)

sealed interface AnnotationItem {
    val id: String
    val colorHex: Long

    data class Freehand(
        override val id: String,
        override val colorHex: Long,
        val points: List<Point2D>
    ) : AnnotationItem

    data class Arrow(
        override val id: String,
        override val colorHex: Long,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float
    ) : AnnotationItem

    data class Oval(
        override val id: String,
        override val colorHex: Long,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float
    ) : AnnotationItem
}

enum class InteractionMode(val label: String) {
    SELECT("Select / Move"),
    ASPECT("Test Aspect"),
    DRAW("Hand Callout")
}

sealed interface SelectedTarget {
    val id: String
    data class Signal(override val id: String) : SelectedTarget
    data class Element(override val id: String) : SelectedTarget
}

data class SchematicState(
    val headerTitle: String = "SRI LANKA RAILWAYS (SLR) - TRACK & SIGNALING SCHEMATIC",
    val headerSubtitle: String = "STATION NAME • TRACK & SIGNALING LAYOUT",
    val drawingNo: String = "SLR/SIG-01",
    val downLineLabel: String = "DOWN LINE (LANDSIDE - TO GALLE / MATARA)",
    val upLineLabel: String = "UP LINE (SEASIDE - TO COLOMBO FORT)",
    val showMainTracks: Boolean = false,
    val showSleepers: Boolean = true,
    val hideShortCodes: Boolean = true,
    val showLegend: Boolean = true,
    val showAnnotations: Boolean = true,
    val showFrame: Boolean = true,
    val backgroundImagePath: String? = null,
    val backgroundAlpha: Float = 1f,
    val elements: List<SchematicElement> = emptyList(),
    val signals: List<SignalItem> = emptyList(),
    val annotations: List<AnnotationItem> = emptyList()
)

fun defaultWellawatteElements(): List<SchematicElement> = listOf(
    SchematicElement(
        id = "el_1",
        type = ElementType.PLATFORM_ISLAND,
        x = 240f,
        y = 332f,
        w = 370f,
        h = 66f,
        label = "ISLAND PLATFORM",
        sublabel = "WELLAWATTE STATION (WTE)"
    ),
    SchematicElement(
        id = "el_2",
        type = ElementType.FOOTBRIDGE,
        x = 355f,
        y = 265f,
        w = 46f,
        h = 200f,
        label = ""
    ),
    SchematicElement(
        id = "el_3",
        type = ElementType.SCISSORS_CROSSOVER,
        x = 730f,
        y = 300f,
        w = 220f,
        h = 130f,
        label = ""
    ),
    SchematicElement(
        id = "el_4",
        type = ElementType.TEXT_LABEL,
        x = 115f,
        y = 355f,
        text = "← To Galle / Matara",
        style = LabelStyle.HAND,
        colorHex = InkColorOption.DARK.hex
    ),
    SchematicElement(
        id = "el_5",
        type = ElementType.TEXT_LABEL,
        x = 1135f,
        y = 355f,
        text = "To Colombo Fort →",
        style = LabelStyle.HAND,
        colorHex = InkColorOption.DARK.hex
    ),
    SchematicElement(
        id = "el_6",
        type = ElementType.TEXT_LABEL,
        x = 840f,
        y = 282f,
        text = "Wrongline →",
        style = LabelStyle.HAND,
        colorHex = InkColorOption.RED.hex
    ),
    SchematicElement(
        id = "el_7",
        type = ElementType.TEXT_LABEL,
        x = 840f,
        y = 462f,
        text = "← Wrongline",
        style = LabelStyle.HAND,
        colorHex = InkColorOption.RED.hex
    )
)

fun defaultWellawatteSignals(): List<SignalItem> = listOf(
    SignalItem(
        id = "sig_1",
        type = SignalType.AB,
        number = "66",
        x = 175f,
        y = UP_Y,
        track = TrackLine.UP,
        facing = FacingDirection.LEFT,
        placement = SignalPlacement.BELOW,
        aspect = SignalAspect.RED,
        note = ""
    ),
    SignalItem(
        id = "sig_2",
        type = SignalType.HCS,
        number = "59",
        x = 705f,
        y = DOWN_Y,
        track = TrackLine.DOWN,
        facing = FacingDirection.RIGHT,
        placement = SignalPlacement.ABOVE,
        aspect = SignalAspect.GREEN,
        note = "UP LINE"
    ),
    SignalItem(
        id = "sig_3",
        type = SignalType.HCS,
        number = "54",
        x = 990f,
        y = DOWN_Y,
        track = TrackLine.DOWN,
        facing = FacingDirection.RIGHT,
        placement = SignalPlacement.ABOVE,
        aspect = SignalAspect.YELLOW,
        note = "WRONG LINE"
    ),
    SignalItem(
        id = "sig_4",
        type = SignalType.HCS,
        number = "57",
        x = 705f,
        y = UP_Y,
        track = TrackLine.UP,
        facing = FacingDirection.LEFT,
        placement = SignalPlacement.BELOW,
        aspect = SignalAspect.RED,
        note = "WRONG LINE"
    ),
    SignalItem(
        id = "sig_5",
        type = SignalType.HCS,
        number = "52",
        x = 990f,
        y = UP_Y,
        track = TrackLine.UP,
        facing = FacingDirection.LEFT,
        placement = SignalPlacement.BELOW,
        aspect = SignalAspect.GREEN,
        note = "DOWN LINE"
    )
)
