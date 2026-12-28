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
 * Modern concentric rounded shapes for frosted glassmorphism:
 * - 24 dp outer cards, pills, bars, menus, and dialogs (paired with 16-24 dp padding -> zero text clipping)
 * - 14 dp concentric inner surfaces (24 - 10 = 14)
 * - 12 dp small controls, day cells, and compact items
 * - Pill (50 %) for circular 48 dp icon buttons, switches, avatars, and tiny badges
 */
object HertzShapes {
    val Card = RoundedCornerShape(24.dp)
    val Dialog = RoundedCornerShape(26.dp)
    val Menu = RoundedCornerShape(24.dp)
    val Control = RoundedCornerShape(24.dp)
    val InputSheet = RoundedCornerShape(24.dp)
    val CardInner = RoundedCornerShape(14.dp)
    val BubbleMine = RoundedCornerShape(20.dp)
    val BubbleTheirs = RoundedCornerShape(20.dp)
    val Pill = RoundedCornerShape(percent = 50)
    val Media = RoundedCornerShape(18.dp)
    val Small = RoundedCornerShape(12.dp)
}

/**
 * Strict DESIGN.md spacing scale: 4, 8, 12, 16, 24, 32, 48, 64 dp.
 * Every screen and component aligns to the 16 dp horizontal grid.
 */
object HertzDimensions {
    val Grid = 4.dp
    val GridMedium = 8.dp
    val GridLarge = 12.dp
    val GridXLarge = 16.dp
    val GridXXLarge = 24.dp
    val NoSpace = 0.dp
    val SectionSpace = 16.dp
    val SectionSpaceLarge = 24.dp

    val ScreenPadding = 16.dp
    val CardPadding = 16.dp
    val DialogPadding = 24.dp
    val DialogMaxWidth = 420.dp
    val DialogContentMaxHeight = 360.dp
    val CalendarDialogContentMaxHeight = 520.dp
    const val CalendarDialogMaxScreenFraction = 0.56f
    val CalendarEditorMaxHeight = CalendarDialogContentMaxHeight
    val CalendarWeekdayMinHeight = 24.dp
    val CalendarEventDotSize = 4.dp
    val CalendarEventDotGap = 4.dp
    val CalendarEventDotAreaHeight = 8.dp
    const val CalendarMaxEventDots = 3
    val CrashReportMaxHeight = 420.dp
    val SheetHandleWidth = 32.dp
    val SheetHandleHeight = 4.dp
    val ProgressHeight = 4.dp
    val ItemSpacing = 8.dp
    val RowSpacing = 12.dp

    val TouchTarget = 48.dp
    val CalendarDayCellMinHeight = 48.dp
    val HomeCalendarDayCell = 28.dp
    val ControlHeight = 48.dp
    val ControlVisualSize = 40.dp
    val ControlIconSize = 20.dp
    val ToolButtonHeight = 48.dp
    val ControlGap = 8.dp
    val IconSize = 20.dp
    val IconSizeSmall = 16.dp
    val IconSizeMedium = 24.dp
    val IconSizeLarge = 32.dp
    val IconSizeXLarge = 64.dp
    val SpinnerSizeMedium = 24.dp
    val SpinnerSizeLarge = 32.dp
    val ColorSwatchSize = 32.dp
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
    val FloatingElevation = 0.dp
    val GlassElevation = 0.dp
    val AvatarSize = 40.dp
    val AvatarSizeTiny = 20.dp
    val AvatarSizeSmall = 32.dp
    /** (BarHeight 48 - AvatarSizeSmall 32) / 2 = 8 dp. */
    val BarAvatarInset = 8.dp
    val AvatarSizeLarge = 48.dp
    val ProfileAvatarSize = 64.dp
    val DetailsAvatarSize = 64.dp
    val EmptyStateIconContainer = 64.dp
    val AvatarTextLargeThreshold = 40.dp

    val BarHeight = 48.dp
    val BarHorizontalPadding = 16.dp
    val BarVerticalPadding = 8.dp
    val BarContentTop = 64.dp
    val HomeListBottomSpace = 160.dp
    val BlurRadius = 28.dp
    val OverlayBlurRadius = 28.dp
    val ScrollFade = 24.dp

    val MenuMinWidth = 220.dp
    val MenuMaxWidth = 312.dp
    val ActionTileHeight = 104.dp
    const val ActionTileColumns = 2
    val MenuMaxHeight = 520.dp
    const val MenuMaxScreenFraction = 0.72f
    val MenuItemMinHeight = 48.dp
    val MenuHorizontalPadding = 12.dp

    val MessageBubbleMinWidth = 48.dp
    val MessageBubbleMaxWidth = 320.dp
    val AttachmentBubbleMinWidth = 220.dp
    val MediaBubbleSize = 220.dp
    val MediaActionIconSize = 32.dp
    val MediaActionContainerSize = 64.dp
    val AttachmentThumbnailSize = 64.dp
    val CompactPillHeight = 32.dp
    val CompactPillIcon = 16.dp
    val CompactPillThumb = 20.dp
    val CompactPillMaxWidth = 168.dp
    val ViewfinderStrokeWidth = 4.dp
    val StrokeWidthThin = 2.dp
    val QrCodeSizeSmall = 180.dp
    val QrCodeSizeCompact = 144.dp
    val QrCodeSize = 220.dp
    val QrCodeSizeLarge = 240.dp
    val ComposerFallbackHeight = 64.dp
    val ComposerAttachmentsFallback = 32.dp
    val ComposerFallbackMaxHeight = 112.dp
    val ComposerBarHeight = 56.dp
    val ComposerControlVisualSize = ControlVisualSize
    val ComposerIconSize = ControlIconSize
    val ComposerRowHorizontalPadding = Grid
    /** Alpha-centroid corrections measured from the supplied SVG artwork at 20 dp. */
    val ComposerSendIconOffset = DpOffset((-1.25).dp, 1.5.dp)
    val ComposerAttachIconOffset = DpOffset(0.dp, (-0.25).dp)
    val VoiceCompactHeight = 32.dp
    val VoiceWaveHeight = 24.dp
    val VoiceBarWidth = 3.dp
    val VoiceBarGap = 3.dp
    val VoiceBarMinHeight = 4.dp
    val HomeGerinAvatarSize = 32.dp
    val ProfileTileMinHeight = 64.dp
    val ProfileTileIconSize = 16.dp
    val FeatureCompactMaxHeight = 420.dp
    val TypingBubbleMinWidth = 64.dp
    val TypingDotSize = 6.dp
    val TypingDotGap = 4.dp
}

val HertzThemeShapes = Shapes(
    extraSmall = HertzShapes.Small,
    small = HertzShapes.Control,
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
