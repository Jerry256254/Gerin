package cz.kuclab.hertzchat.ui.theme

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The app's signature icons, drawn from open-source sets instead of
 * Material's defaults. Paths are byte-copies of the upstream SVGs (24dp
 * viewport), so they render exactly like the references.
 */
object HertzIcons {

    private fun strokeIcon(
        name: String,
        vararg paths: String,
        autoMirror: Boolean = false,
    ): ImageVector = ImageVector.Builder(
        name,
        24.dp,
        24.dp,
        24f,
        24f,
        autoMirror = autoMirror,
    ).apply {
        paths.forEach { data ->
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = null,
                stroke = SolidColor(HertzScrim),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

    /** Exact 0.75 dp inset and 0.9375 scale used by the two supplied SVGs. */
    private fun suppliedStrokeIcon(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addGroup(
                scaleX = 0.9375f,
                scaleY = 0.9375f,
                translationX = 0.75f,
                translationY = 0.75f,
            )
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = null,
                stroke = SolidColor(HertzScrim),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    private fun fillIcon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { data ->
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    fill = SolidColor(HertzScrim),
                )
            }
        }.build()

    /** MynaUI `microphone-solid` (fill) - the voice record button. */
    val Mic: ImageVector by lazy {
        ImageVector.Builder("HertzMic", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(
                    "M12 2.25c-2.51 0-4.75 1.767-4.75 4.179v5.142c0 2.412 2.24 4.179 4.75 4.179s4.75-1.767 4.75-4.179V6.43c0-2.412-2.24-4.179-4.75-4.179",
                ).toNodes(),
                fill = SolidColor(HertzScrim),
            )
            addPath(
                pathData = PathParser().parsePathString(
                    "M5.75 11a.75.75 0 0 0-1.5 0a7.75 7.75 0 0 0 7 7.714v1.536H8a.75.75 0 0 0 0 1.5h8a.75.75 0 0 0 0-1.5h-3.25v-1.536a7.75 7.75 0 0 0 7-7.714a.75.75 0 0 0-1.5 0a6.25 6.25 0 1 1-12.5 0",
                ).toNodes(),
                fill = SolidColor(HertzScrim),
            )
        }.build()
    }

    /** Modern rounded symmetrical plus - attachments & tools in every composer. */
    val Attach: ImageVector by lazy {
        strokeIcon(
            "HertzAttach",
            "M12 5v14",
            "M5 12h14",
        )
    }

    /** Modern rounded symmetrical up-arrow - optically centered send button. */
    val Send: ImageVector by lazy {
        strokeIcon(
            "HertzSend",
            "M12 19V5",
            "M6 11l6-6 6 6",
        )
    }

    /**
     * IconPark `down` (2dp outline) - the scroll-to-bottom button. Upstream is
     * a 48dp canvas, halved here to the shared 24dp viewport.
     */
    val ScrollDown: ImageVector by lazy {
        ImageVector.Builder("HertzScrollDown", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString("M18 9L12 15L6 9").toNodes(),
                fill = null,
                stroke = SolidColor(HertzScrim),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /** Tabler `play` (2dp outline) - voice bubbles, previews, video overlay. */
    val Play: ImageVector by lazy {
        ImageVector.Builder("HertzPlay", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(
                    "M5 5v14a2 2 0 0 0 2.75 1.84L20 13.74a2 2 0 0 0 0-3.5L7.75 3.14A2 2 0 0 0 5 4.89",
                ).toNodes(),
                fill = null,
                stroke = SolidColor(HertzScrim),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /**
     * Tabler `pause` (2dp outline) - the playing state everywhere [Play] appears.
     * Upstream draws two `<rect rx=2>`; rects spelled out as rounded paths here.
     */
    val Pause: ImageVector by lazy {
        ImageVector.Builder("HertzPause", 24.dp, 24.dp, 24f, 24f).apply {
            listOf(
                "M6 4h2a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
                "M16 4h2a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-2a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            ).forEach { data ->
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    fill = null,
                    stroke = SolidColor(HertzScrim),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }

    /** Tabler `download` (2dp outline) - every save-to-device button on media. */
    val Download: ImageVector by lazy {
        ImageVector.Builder("HertzDownload", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(
                    "M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2M7 11l5 5l5-5m-5-7v12",
                ).toNodes(),
                fill = null,
                stroke = SolidColor(HertzScrim),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /** Shared navigation and action glyphs, all on the same 24 dp / 2 dp grid. */
    val Back: ImageVector by lazy {
        strokeIcon("HertzBack", "M5 12h14M5 12l6 6M5 12l6-6", autoMirror = true)
    }
    val MoreVert: ImageVector by lazy {
        fillIcon(
            "HertzMoreVert",
            "M12 5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3",
            "M12 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3",
            "M12 16a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3",
        )
    }
    val Close: ImageVector by lazy { strokeIcon("HertzClose", "M18 6L6 18M6 6l12 12") }
    val Stop: ImageVector by lazy {
        fillIcon("HertzStop", "M7 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z")
    }
    val Check: ImageVector by lazy { strokeIcon("HertzCheck", "M5 12l4 4L19 6") }
    val ErrorOutline: ImageVector by lazy {
        strokeIcon("HertzErrorOutline", "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18M12 7v6M12 16v0.01")
    }
    val Block: ImageVector by lazy {
        strokeIcon(
            "HertzBlock",
            "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18",
            "M5.64 5.64l12.72 12.72",
        )
    }
    val ScrollUp: ImageVector by lazy { strokeIcon("HertzScrollUp", "M18 15l-6-6-6 6") }
    val ChevronLeft: ImageVector by lazy {
        strokeIcon("HertzChevronLeft", "M15 18l-6-6 6-6", autoMirror = true)
    }
    val ChevronRight: ImageVector by lazy {
        strokeIcon("HertzChevronRight", "M9 18l6-6-6-6", autoMirror = true)
    }
    val Delete: ImageVector by lazy {
        strokeIcon("HertzDelete", "M4 7h16M10 11v6M14 11v6M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2l1-12M9 7V4h6v3")
    }
    val Copy: ImageVector by lazy { strokeIcon("HertzCopy", "M8 8h12v12H8zM4 16V4h12") }
    val Heart: ImageVector by lazy {
        fillIcon(
            "HertzHeart",
            "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5C2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3C19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z",
        )
    }
    val Camera: ImageVector by lazy {
        strokeIcon(
            "HertzCamera",
            "M5 7h4l2-2h2l2 2h4a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2",
            "M12 17a4 4 0 1 0 0-8a4 4 0 0 0 0 8",
        )
    }

    /** Lucide `settings` (2dp outline) - the settings button. */
    val Settings: ImageVector by lazy {
        ImageVector.Builder("HertzSettings", 24.dp, 24.dp, 24f, 24f).apply {
            listOf(
                "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
                // The hub: Lucide's <circle cx="12" cy="12" r="3"/> as two arcs.
                "M9 12a3 3 0 1 1 6 0a3 3 0 1 1-6 0",
            ).forEach { data ->
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    fill = null,
                    stroke = SolidColor(HertzScrim),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }

    /** Composer and profile glyphs, matching the Gerin web 24 dp outline set. */
    val Photos: ImageVector by lazy {
        strokeIcon(
            "HertzPhotos",
            "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M3 16l5.2-5.2 3.6 3.6 2.6-2.6L21 18",
            "M15.5 8.5h.01",
        )
    }
    val Files: ImageVector by lazy {
        strokeIcon("HertzFiles", "M3 7a2 2 0 0 1 2-2h5l2 3h7a2 2 0 0 1 2 2v9H3z")
    }
    /** Browser window / web site icon for Gerin Spaces. */
    val Spaces: ImageVector by lazy {
        strokeIcon(
            "HertzSpaces",
            "M3 6a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V6z",
            "M3 9h18",
            "M6.5 6.5h.01",
            "M9.5 6.5h.01",
            "M9.5 9v11",
            "M13 13h4.5",
            "M13 16.5h3",
        )
    }
    val MiniApps: ImageVector by lazy {
        strokeIcon(
            "HertzMiniApps",
            "M6 4h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z",
            "M3 9h18M8 4v5M15 13h3M15 17h3",
        )
    }
    val Office: ImageVector by lazy {
        strokeIcon(
            "HertzOffice",
            "M6 3h8l4 4v14H6z",
            "M14 3v5h5M9 12h6M9 16h6",
        )
    }
    /** Word document icon (folded sheet with text lines). */
    val OfficeWord: ImageVector by lazy {
        strokeIcon(
            "HertzOfficeWord",
            "M6 3h8l4 4v14H6z",
            "M14 3v4h4",
            "M9 11h6",
            "M9 14.5h6",
            "M9 18h4",
        )
    }
    /** Excel spreadsheet icon (grid with header row and column divider). */
    val OfficeExcel: ImageVector by lazy {
        strokeIcon(
            "HertzOfficeExcel",
            "M4 5a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2H6a2 2 0 0 1 -2 -2V5z",
            "M4 9h16",
            "M4 15h16",
            "M10 3v18",
        )
    }
    /** PowerPoint presentation icon (projection screen on stand with slide chart). */
    val OfficePowerPoint: ImageVector by lazy {
        strokeIcon(
            "HertzOfficePowerPoint",
            "M3 4h18",
            "M4 4v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2 -2V4",
            "M12 16v5",
            "M8 21l4 -3l4 3",
            "M8 11.5l2.5 -2.5l2 2l3.5 -3.5",
        )
    }
    val Video: ImageVector by lazy {
        strokeIcon(
            "HertzVideo",
            "M6 4h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z",
            "M10 9l5 3-5 3z",
            "M8 4v3M16 4v3",
        )
    }
    val Plus: ImageVector by lazy { strokeIcon("HertzPlus", "M12 5v14M5 12h14") }
    val Calendar: ImageVector by lazy {
        strokeIcon(
            "HertzCalendar",
            "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
            "M3 10h18M8 3v4M16 3v4",
        )
    }
    val Checklist: ImageVector by lazy {
        strokeIcon(
            "HertzChecklist",
            "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z",
            "M8 12l2.5 2.5L16 9",
        )
    }
    val Soul: ImageVector by lazy {
        strokeIcon(
            "HertzSoul",
            "M12 3v2.4M12 18.6V21M3 12h2.4M18.6 12H21",
            "M5.8 5.8l1.7 1.7M16.5 16.5l1.7 1.7M18.2 5.8l-1.7 1.7M7.5 16.5l-1.7 1.7",
            "M12 15.2a3.2 3.2 0 1 0 0-6.4a3.2 3.2 0 0 0 0 6.4z",
        )
    }
    val Memory: ImageVector by lazy {
        strokeIcon(
            "HertzMemory",
            "M6 3h12v18H6z",
            "M9 3v18M12 8h3M12 12h3",
        )
    }
    val Agent: ImageVector by lazy {
        strokeIcon(
            "HertzAgent",
            "M12 5a8 8 0 1 0 0 16a8 8 0 0 0 0-16z",
            "M5 8 4 3l4 3",
            "M19 8l1-5-4 3",
            "M9.2 12.2a.9.9 0 1 0 0.01 0",
            "M14.8 12.2a.9.9 0 1 0 0.01 0",
            "M9 17h6",
        )
    }
    val Connectors: ImageVector by lazy {
        strokeIcon(
            "HertzConnectors",
            "M9 3v5M15 3v5",
            "M7 8h10v3a5 5 0 0 1-10 0z",
            "M12 16v5",
        )
    }
    val Account: ImageVector by lazy {
        strokeIcon(
            "HertzAccount",
            "M12 12a4 4 0 1 0 0-8a4 4 0 0 0 0 8z",
            "M4 21c0-4 3.5-6 8-6s8 2 8 6",
        )
    }
    val File: ImageVector by lazy {
        strokeIcon(
            "HertzFile",
            "M7 3h7l5 5v13H7z",
            "M14 3v5h5",
        )
    }
    val Bell: ImageVector by lazy {
        strokeIcon(
            "HertzBell",
            "M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9",
            "M13.73 21a2 2 0 0 1-3.46 0",
        )
    }
    val Mail: ImageVector by lazy {
        strokeIcon(
            "HertzMail",
            "M4 6h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z",
            "M22 8l-10 6L2 8",
        )
    }
    val Clock: ImageVector by lazy {
        strokeIcon(
            "HertzClock",
            "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z",
            "M12 7v5l3 2",
        )
    }
    val Globe: ImageVector by lazy {
        strokeIcon(
            "HertzGlobe",
            "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z",
            "M3 12h18",
            "M12 3a14 14 0 0 1 0 18",
            "M12 3a14 14 0 0 0 0 18",
        )
    }
    val Lock: ImageVector by lazy {
        strokeIcon(
            "HertzLock",
            "M5 11h14a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z",
            "M8 11V7a4 4 0 0 1 8 0v4",
        )
    }
    val Smartphone: ImageVector by lazy {
        strokeIcon(
            "HertzSmartphone",
            "M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
            "M12 17h.01",
        )
    }
    val Sliders: ImageVector by lazy {
        strokeIcon(
            "HertzSliders",
            "M4 7h5M13 7h7M4 17h11M19 17h1",
            "M9 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
            "M15 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        )
    }
    val Moon: ImageVector by lazy {
        strokeIcon(
            "HertzMoon",
            "M20 14.5A8 8 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z",
        )
    }
    val Sparkles: ImageVector by lazy {
        strokeIcon(
            "HertzSparkles",
            "M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8z",
            "M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z",
        )
    }
    val BrainMap: ImageVector by lazy {
        strokeIcon(
            "HertzBrainMap",
            "M10 5a2 2 0 1 1 4 0a2 2 0 1 1 -4 0",
            "M4 17a2 2 0 1 1 4 0a2 2 0 1 1 -4 0",
            "M16 17a2 2 0 1 1 4 0a2 2 0 1 1 -4 0",
            "M11 7l-4 8",
            "M13 7l4 8",
            "M8 17h8",
        )
    }
    val Info: ImageVector by lazy {
        strokeIcon(
            "HertzInfo",
            "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z",
            "M12 11v5",
            "M12 8h.01",
        )
    }
    val Logout: ImageVector by lazy {
        strokeIcon(
            "HertzLogout",
            "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4",
            "M16 17l5-5-5-5",
            "M21 12H9",
        )
    }
    val BarChart: ImageVector by lazy {
        strokeIcon(
            "HertzBarChart",
            "M6 20v-6",
            "M12 20V4",
            "M18 20v-10",
        )
    }
    val Storage: ImageVector by lazy {
        strokeIcon(
            "HertzStorage",
            "M4 7a8 3 0 1 0 16 0a8 3 0 1 0 -16 0",
            "M4 7v10a8 3 0 0 0 16 0V7",
            "M4 12a8 3 0 0 0 16 0",
        )
    }
    val Update: ImageVector by lazy {
        strokeIcon(
            "HertzUpdate",
            "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z",
            "M12 16V8",
            "M8.5 11.5L12 8l3.5 3.5",
        )
    }
    val Search: ImageVector by lazy {
        strokeIcon(
            "HertzSearch",
            "M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z",
            "M20 20l-3.5-3.5",
        )
    }

    /** Modern stacked project folders / rooms icon (24dp / 2dp round outline). */
    val Rooms: ImageVector by lazy {
        strokeIcon(
            "HertzRooms",
            "M4 8V6a2 2 0 0 1 2-2h4.2l1.8 2H18a2 2 0 0 1 2 2v1",
            "M3 11a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7z",
            "M8 14.5h8",
        )
    }

    /** Lucide external-link icon for opening web pages in the system browser. */
    val ExternalLink: ImageVector by lazy {
        strokeIcon(
            "HertzExternalLink",
            "M15 3h6v6",
            "M10 14L21 3",
            "M18 13v6a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V8a2 2 0 0 1 2 -2h6",
        )
    }

    /** Lucide cloud icon for Gerin Cloud files explorer. */
    val Cloud: ImageVector by lazy {
        strokeIcon(
            "HertzCloud",
            "M17.5 19H9a7 7 0 1 1 6.71 -9h1.79a4.5 4.5 0 1 1 0 9z",
        )
    }
}
