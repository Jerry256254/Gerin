package cz.kuclab.hertzchat.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Compact, continuous rounded geometry. Controls are full pills; cards, sheets
 * and dialogs keep concentric radii so nested glass pills align tightly.
 */
object HertzShapes {
    val Card = RoundedCornerShape(24.dp)
    val Dialog = RoundedCornerShape(28.dp)
    val Menu = RoundedCornerShape(24.dp)
    val Control = RoundedCornerShape(percent = 50)
    val InputSheet = RoundedCornerShape(24.dp)
    val CardInner = RoundedCornerShape(16.dp)
    val BubbleMine = RoundedCornerShape(22.dp)
    val BubbleTheirs = RoundedCornerShape(22.dp)
    val Pill = RoundedCornerShape(percent = 50)
    val Media = RoundedCornerShape(20.dp)
    val Small = RoundedCornerShape(12.dp)
}

/**
 * Shared 4 dp precision grid and compact control geometry. Screens compose
 * these values to maximize usable space while preserving 48 dp touch targets.
 */
object HertzDimensions {
    val Grid = 4.dp
    val GridMedium = 8.dp
    val GridLarge = 12.dp
    val GridXLarge = 16.dp
    val GridXXLarge = 20.dp
    val NoSpace = 0.dp
    val SectionSpace = 16.dp
    val SectionSpaceLarge = 24.dp

    val ScreenPadding = 16.dp
    val CardPadding = 14.dp
    val DialogPadding = 20.dp
    val DialogMaxWidth = 420.dp
    val DialogContentMaxHeight = 360.dp
    /** Floating month window: bounded content, fixed six-week grid and small markers. */
    val CalendarDialogContentMaxHeight = 520.dp
    const val CalendarDialogMaxScreenFraction = 0.56f
    val CalendarEditorMaxHeight = CalendarDialogContentMaxHeight
    val CalendarWeekdayMinHeight = 28.dp
    val CalendarEventDotSize = 5.dp
    val CalendarEventDotGap = 3.dp
    val CalendarEventDotAreaHeight = 7.dp
    const val CalendarMaxEventDots = 3
    val CrashReportMaxHeight = 420.dp
    val SheetHandleWidth = 36.dp
    val SheetHandleHeight = 4.dp
    val ProgressHeight = 5.dp
    val ItemSpacing = 8.dp
    val RowSpacing = 12.dp

    val TouchTarget = 48.dp
    val CalendarDayCellMinHeight = 44.dp
    val HomeCalendarDayCell = 26.dp
    val ControlHeight = 48.dp
    val ControlVisualSize = 40.dp
    val ControlIconSize = 20.dp
    val ToolButtonHeight = 52.dp
    val ControlGap = 8.dp
    val IconSize = 20.dp
    val IconSizeSmall = 16.dp
    val IconSizeMedium = 26.dp
    val IconSizeLarge = 36.dp
    val IconSizeXLarge = 60.dp
    val SpinnerSizeMedium = 24.dp
    val SpinnerSizeLarge = 30.dp
    val ColorSwatchSize = 30.dp
    val SwitchWidth = 48.dp
    val SwitchHeight = 28.dp
    val SwitchThumbSize = 20.dp
    /** 48 - 4 start - 20 thumb - 4 end = 20 dp; both thumb positions stay inset. */
    val SwitchTravel = 20.dp
    val CheckboxVisualSize = 24.dp
    val SliderThumbRadius = 10.dp
    val SliderTrackHeight = 4.dp
    val SliderThumbCoreRadius = 4.dp
    val Hairline = 1.dp
    val FocusRing = 2.dp
    val NoElevation = 0.dp
    val FloatingElevation = 8.dp
    val GlassElevation = 10.dp
    val AvatarSize = 44.dp
    val AvatarSizeTiny = 20.dp
    val AvatarSizeSmall = 34.dp
    /** (BarHeight 48 - AvatarSizeSmall 34) / 2: avatar inset matches the pill's top and sides. */
    val BarAvatarInset = 7.dp
    val AvatarSizeLarge = 52.dp
    val ProfileAvatarSize = 96.dp
    val DetailsAvatarSize = 72.dp
    val EmptyStateIconContainer = 76.dp
    val AvatarTextLargeThreshold = 40.dp

    val BarHeight = 48.dp
    val BarHorizontalPadding = 16.dp
    val BarVerticalPadding = 8.dp
    val BarContentTop = 68.dp
    val HomeListBottomSpace = 160.dp
    val BlurRadius = 26.dp
    val OverlayBlurRadius = 26.dp
    val ScrollFade = 28.dp

    val MenuMinWidth = 200.dp
    val MenuMaxWidth = 312.dp
    /** Two-column attachment tiles share this height so a leftover tile stays the same size. */
    val ActionTileHeight = 112.dp
    const val ActionTileColumns = 2
    val MenuMaxHeight = 360.dp
    const val MenuMaxScreenFraction = 0.6f
    val MenuItemMinHeight = 46.dp
    val MenuHorizontalPadding = 14.dp

    val MessageBubbleMinWidth = 48.dp
    val MessageBubbleMaxWidth = 320.dp
    val AttachmentBubbleMinWidth = 220.dp
    val MediaBubbleSize = 220.dp
    val MediaActionIconSize = 34.dp
    val MediaActionContainerSize = 60.dp
    val AttachmentThumbnailSize = 68.dp
    /** Compact attachment, tool and Space pills: short enough to sit side by side. */
    val CompactPillHeight = 30.dp
    val CompactPillIcon = 15.dp
    val CompactPillThumb = 18.dp
    val CompactPillMaxWidth = 168.dp
    val ViewfinderStrokeWidth = 5.dp
    val StrokeWidthThin = 2.dp
    val QrCodeSizeSmall = 180.dp
    val QrCodeSizeCompact = 144.dp
    val QrCodeSize = 220.dp
    val QrCodeSizeLarge = 240.dp
    val ComposerFallbackHeight = 68.dp
    val ComposerAttachmentsFallback = 36.dp
    val ComposerFallbackMaxHeight = 116.dp
    val ComposerBarHeight = 56.dp
    val ComposerControlVisualSize = ControlVisualSize
    val ComposerIconSize = ControlIconSize
    val ComposerRowHorizontalPadding = Grid
    /** Alpha-centroid corrections measured from the supplied SVG artwork at 20 dp. */
    val ComposerSendIconOffset = DpOffset((-1.25).dp, 1.5.dp)
    val ComposerAttachIconOffset = DpOffset(0.dp, (-0.25).dp)
    val VoiceCompactHeight = 30.dp
    val VoiceWaveHeight = 22.dp
    val VoiceBarWidth = 3.dp
    val VoiceBarGap = 3.dp
    val VoiceBarMinHeight = 4.dp
    val HomeGerinAvatarSize = 44.dp
    val ProfileTileMinHeight = 76.dp
    val ProfileTileIconSize = 18.dp
    val FeatureCompactMaxHeight = 420.dp
    val TypingBubbleMinWidth = 60.dp
    val TypingDotSize = 6.dp
    val TypingDotGap = 5.dp
}

/** Rounded defaults for any remaining Material container; custom controls use HertzShapes directly. */
val HertzThemeShapes = Shapes(
    extraSmall = HertzShapes.Small,
    small = HertzShapes.Media,
    medium = HertzShapes.Card,
    large = HertzShapes.Dialog,
    extraLarge = HertzShapes.Dialog,
)

/** The only duration/easing source for UI motion. Reduced motion resolves every spec to an instant cut. */
object HertzMotion {
    const val PRESS_MS = 125
    const val MICRO_MS = 125
    const val CONTAINER_MS = 300
    const val SCREEN_ENTER_MS = 300
    const val SCREEN_EXIT_MS = 125
    const val OVERLAY_ENTER_MS = 300
    const val OVERLAY_EXIT_MS = 125
    const val TYPING_MS = 900

    val EnterEasing = CubicBezierEasing(0.22f, 0.8f, 0.2f, 1f)
    val LocalEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val ExitEasing = LocalEasing

    val reduced: Boolean
        @Composable get() = LocalHertzReducedMotion.current

    @Composable
    fun <T> spec(durationMs: Int, easing: Easing): TweenSpec<T> =
        if (reduced) tween<T>(durationMillis = 0) else tween<T>(durationMillis = durationMs, easing = easing)

    @Composable
    fun pressSpec(): TweenSpec<Float> = spec(PRESS_MS, LocalEasing)

    @Composable
    fun <T> microSpec(): TweenSpec<T> = spec(MICRO_MS, LocalEasing)

    @Composable
    fun <T> containerSpec(): TweenSpec<T> = spec(CONTAINER_MS, EnterEasing)

    @Composable
    fun <T> screenEnterSpec(): TweenSpec<T> = spec(SCREEN_ENTER_MS, EnterEasing)

    @Composable
    fun <T> screenExitSpec(): TweenSpec<T> = spec(SCREEN_EXIT_MS, ExitEasing)

    @Composable
    fun <T> overlayEnterSpec(): TweenSpec<T> = spec(OVERLAY_ENTER_MS, EnterEasing)

    @Composable
    fun <T> overlayExitSpec(): TweenSpec<T> = spec(OVERLAY_EXIT_MS, ExitEasing)
}
