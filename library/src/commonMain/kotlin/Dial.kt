package com.sinasamaki.chroma.dial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Which side of the available space a [DialLayout] measures the radius against. */
public enum class RadiusMode {
    WIDTH,
    HEIGHT
}

/**
 * Controls how the dial's radius and center are derived from available layout space.
 *
 * @param radiusMode Which dimension (width or height) the radius is based on.
 * @param radiusFraction Fraction of the chosen dimension to use as radius. Default is 0.5 (half).
 * @param center Center of the dial as a fraction of (width, height). Default is Offset(0.5, 0.5).
 */
public data class DialLayout(
    val radiusMode: RadiusMode = RadiusMode.WIDTH,
    val radiusFraction: Float = 0.5f,
    val center: Offset = Offset(0.5f, 0.5f),
) {
    public companion object {
        public fun width(
            fraction: Float = 0.5f,
            center: Offset = Offset(0.5f, 0.5f),
        ): DialLayout = DialLayout(RadiusMode.WIDTH, fraction, center)

        public fun height(
            fraction: Float = 0.5f,
            center: Offset = Offset(0.5f, 0.5f),
        ): DialLayout = DialLayout(RadiusMode.HEIGHT, fraction, center)
    }
}

/**
 * Lets the dial keep turning after a quick release, slowing down until it stops.
 *
 * The fling starts from the angular velocity of the drag at release, in degrees per second.
 * If it reaches either end of the sweep while still moving, the remaining velocity is carried
 * into the overshoot, so a faster fling pushes further past the end before springing back.
 *
 * @param decay How the velocity decays over time. A higher friction stops the dial sooner.
 * @param velocityThreshold Minimum release speed in degrees per second that starts a fling.
 * Slower releases settle immediately, as without a fling.
 */
@Immutable
public class DialFling(
    public val decay: DecayAnimationSpec<Float> = exponentialDecay(),
    public val velocityThreshold: Float = 90f,
) {
    override fun equals(other: Any?): Boolean =
        other is DialFling && decay == other.decay && velocityThreshold == other.velocityThreshold

    override fun hashCode(): Int = 31 * decay.hashCode() + velocityThreshold.hashCode()

    public companion object {
        /** A fling with the default exponential decay. */
        public val Default: DialFling = DialFling()

        /** A fling with [exponentialDecay] at the given [friction]. Higher values stop sooner. */
        public fun friction(friction: Float, velocityThreshold: Float = 90f): DialFling =
            DialFling(exponentialDecay(frictionMultiplier = friction), velocityThreshold)
    }
}

/**
 * Holds a dial's position, and exposes everything a custom thumb or track needs to draw it.
 *
 * There are three ways to read the position, and one that is only for drawing:
 * - [degree]: how far the dial has turned from its start, `0f..sweepDegrees`. Not a screen angle.
 * - [value]: [degree] as a fraction of the sweep, `0f..1f`.
 * - [mappedValue]: [value] rescaled into the dial's `valueRange`, e.g. `21f` on a `16f..28f` dial.
 * - [absoluteDegree]: the thumb's angle on screen, with 0° at 12 o'clock.
 *
 * [degree] and [mappedValue] can be set. Everything else is configured on the [Dial] composable.
 *
 * @param initialDegree Starting position, in degrees from the start of the sweep.
 * @param initialMappedValue Starting position as a value in the dial's `valueRange`. Wins over
 * [initialDegree] when set. It is applied, clamped to the range, when a dial first composes with
 * this state. Until then [mappedValue] returns it as is.
 */
@Stable
public class DialState(
    initialDegree: Float = 0f,
    initialMappedValue: Float? = null,
) {
    /** A [mappedValue] set before a dial gave this state its range and sweep. */
    private var pendingMappedValue by mutableStateOf(initialMappedValue)
    private var isConfigured = false
    private var degreeState by mutableFloatStateOf(initialDegree)
    private val _degreeAnimatable = Animatable(initialDegree)
    private var radiusState by mutableFloatStateOf(0f)
    private var centerState by mutableStateOf(Offset.Zero)
    private var thumbSizeState by mutableFloatStateOf(0f)
    internal val overshootAnimatable = Animatable(0f)
    private val flingAnimatable = Animatable(initialDegree)
    private val mutatorMutex = MutatorMutex()
    private var isFlingingState by mutableStateOf(false)

    private var sweepDegreesState by mutableFloatStateOf(360f)
    private var startDegreesState by mutableFloatStateOf(0f)
    private var intervalState by mutableFloatStateOf(0f)
    private var layoutState by mutableStateOf(DialLayout())
    private var valueRangeState by mutableStateOf<ClosedFloatingPointRange<Float>>(0f..1f)
    private var clockwiseState by mutableStateOf(true)
    private var enabledState by mutableStateOf(true)
    private var loopState by mutableStateOf(false)

    /** Total arc sweep in degrees. Set by the [Dial] composable. */
    public var sweepDegrees: Float
        get() = sweepDegreesState
        internal set(value) { sweepDegreesState = value }

    /** Visual starting position on screen (e.g. 180f for bottom). Set by the [Dial] composable. */
    public var startDegrees: Float
        get() = startDegreesState
        internal set(value) { startDegreesState = value }

    /** Snap interval in degrees (0 = continuous rotation). Set by the [Dial] composable. */
    public var interval: Float
        get() = intervalState
        internal set(value) {
            require(value >= 0f) { "interval must be >= 0" }
            intervalState = value
        }

    /** Controls radius and center derivation. Set by the [Dial] composable. See [DialLayout]. */
    public var layout: DialLayout
        get() = layoutState
        internal set(value) { layoutState = value }

    /** The range that [mappedValue] maps to. Set by the [Dial] composable. */
    public var valueRange: ClosedFloatingPointRange<Float>
        get() = valueRangeState
        internal set(value) { valueRangeState = value }

    /** Rotation direction. When false, rotation is counterclockwise. Set by the [Dial] composable. */
    public var clockwise: Boolean
        get() = clockwiseState
        internal set(value) { clockwiseState = value }

    /** Whether the dial responds to drag input. Set by the [Dial] composable. */
    public var enabled: Boolean
        get() = enabledState
        internal set(value) { enabledState = value }

    /**
     * When true, the dial wraps around instead of stopping at the ends: turning past the end of
     * the sweep continues from the start and vice versa, with no overshoot. [degree] stays in
     * `0f until sweepDegrees`, and the end of the range counts as the same snap point as the start.
     * Meant for sweeps whose start and end look the same (360° or a whole number of turns).
     * Set by the [Dial] composable.
     */
    public var loop: Boolean
        get() = loopState
        internal set(value) { loopState = value }

    private val isLooping: Boolean
        get() = loopState && sweepDegreesState > 0f

    /** Wraps [value] into `0f until sweepDegrees`. */
    internal fun wrap(value: Float): Float {
        val sweep = sweepDegreesState
        if (sweep <= 0f) return 0f
        val wrapped = value % sweep
        return if (wrapped < 0f) wrapped + sweep else if (wrapped >= sweep) 0f else wrapped
    }

    /** Momentum applied after a quick release, or null for none. Set by the [Dial] composable. */
    public var fling: DialFling? = null
        internal set

    /** True while the dial is still turning from a fling after the user let go. */
    public val isFlinging: Boolean
        get() = isFlingingState

    /** Called when the user finishes dragging. Set by the [Dial] composable. */
    public var onDegreeChangeFinished: (() -> Unit)? = null
        internal set

    /** Internal allowed rotation range (0f..[sweepDegrees]). */
    public val degreeRange: ClosedFloatingPointRange<Float>
        get() = 0f..sweepDegreesState

    /**
     * The thumb's angle on screen, with 0° at 12 o'clock: `startDegrees + degree`, or
     * `startDegrees - degree` when [clockwise] is false. [degree] is clamped to [degreeRange] first.
     * Use it to draw something that lines up with the thumb. To move the dial, set [degree] or
     * [mappedValue] instead.
     */
    public val absoluteDegree: Float
        get() {
            val clamped = degree.coerceIn(degreeRange)
            return if (clockwise) startDegrees + clamped else startDegrees - clamped
        }

    /** Dial radius in pixels, to the outer edge of the track. Derived from [layout]. */
    public var radius: Float
        internal set(value) {
            radiusState = value
        }
        get() = radiusState

    /** Dial center in pixels. Set by the [Dial] composable based on constraints and [layout]. */
    public var center: Offset
        internal set(value) {
            centerState = value
        }
        get() = centerState

    /** The thumb's measured width in pixels, `0f` until it has been laid out. */
    public var thumbSize: Float
        internal set(value) {
            thumbSizeState = value
        }
        get() = thumbSizeState

    /** The snap point nearest to [value]. Both are in degrees from the start, like [degree]. */
    public fun calculateSnappedValue(value: Float): Float {
        if (isLooping) {
            val wrapped = wrap(value)
            if (interval == 0f) return wrapped
            val regularSnap = (wrapped / interval).roundToInt() * interval
            // The end of the sweep is the start again, so it snaps to 0 like any other detent.
            return if (sweepDegrees - wrapped < abs(wrapped - regularSnap)) 0f else wrap(regularSnap)
        }
        if (interval == 0f) return value.coerceIn(degreeRange)

        val coercedValue = value.coerceIn(degreeRange)
        val relativeValue = coercedValue - degreeRange.start

        // Find nearest regular snap point based on interval
        val snappedIndex = (relativeValue / interval).roundToInt()
        val regularSnap = (degreeRange.start + snappedIndex * interval).coerceIn(degreeRange)

        // The end of range is always a valid snap point, even if not aligned with interval
        val distToRegularSnap = kotlin.math.abs(coercedValue - regularSnap)
        val distToEnd = kotlin.math.abs(coercedValue - degreeRange.endInclusive)

        return if (distToEnd < distToRegularSnap) degreeRange.endInclusive else regularSnap
    }

    /**
     * How far the dial has turned from its start, from `0f` to [sweepDegrees]. It is relative to
     * [startDegrees] and always grows in the dial's own direction, so it is not a screen angle:
     * a dial with `startDegrees = 225f` still starts at `degree = 0f`. For the screen angle, see
     * [absoluteDegree].
     */
    public var degree: Float
        set(newVal) {
            pendingMappedValue = null
            degreeState = newVal
        }
        get() = degreeState

    /** Normalized 0–1 value based on position within [degreeRange]. */
    public val value: Float
        get() {
            val range = degreeRange.endInclusive - degreeRange.start
            return if (range == 0f) 0f else (degree - degreeRange.start) / range
        }

    /**
     * [value] mapped to [valueRange], e.g. `21f` on a `16f..28f` dial.
     *
     * Setting it moves the dial there at once, clamped to [valueRange]. Like setting [degree], it
     * doesn't snap to [interval] or call `onDegreeChange`. Use [animateToMappedValue] to move
     * there smoothly. If no dial has composed with this state yet, it is applied when one does.
     *
     * To show a whole number, round it (`mappedValue.roundToInt()`) instead of truncating with
     * `toInt()`: it goes through degrees, so `3f` can read back as `2.9999998f`.
     */
    public var mappedValue: Float
        get() = pendingMappedValue
            ?: (valueRange.start + value * (valueRange.endInclusive - valueRange.start))
        set(newValue) {
            if (isConfigured) degree = degreeForMappedValue(newValue) else pendingMappedValue = newValue
        }

    /** Converts a value in [valueRange] to a [degree], clamped to the sweep. */
    private fun degreeForMappedValue(mappedValue: Float): Float {
        val span = valueRange.endInclusive - valueRange.start
        if (span == 0f) return 0f
        val fraction = ((mappedValue - valueRange.start) / span).coerceIn(0f, 1f)
        val target = fraction * sweepDegrees
        return if (isLooping) wrap(target) else target
    }

    /** How strongly a drag past the ends is dampened, from 0 (not at all) to 1 (no overshoot). */
    public var overshootDecay: Float = 0.5f
        internal set

    /** How the dial springs back after an overshoot. */
    public var overshootAnimationSpec: AnimationSpec<Float> = spring()
        internal set

    /** How far past either end the user is pulling, already dampened. `0f` inside the range. */
    public val overshootDegrees: Float
        get() {
            val x = overshootAnimatable.value
            if (overshootDecay <= 0f) return x
            if (overshootDecay >= 1f) return 0f
            val k = 0.05f * overshootDecay / (1f - overshootDecay)
            val sign = if (x < 0f) -1f else 1f
            val value = sign * (1f - kotlin.math.exp(-kotlin.math.abs(x) * k)) / k
            return if (clockwise) value else -value
        }

    /** Invoked with the new degree as the dial is dragged. Wired by the [Dial] composable. */
    internal var onValueChange: (Float) -> Unit = {}

    /**
     * Applies configuration from the [Dial] composable, mutating this state in place so that
     * changing config (interval, clockwise, valueRange, …) never recreates the state or resets
     * [degree]. Called on every composition; assignments to unchanged snapshot fields are no-ops.
     */
    internal fun applyConfig(
        startDegrees: Float,
        sweepDegrees: Float,
        interval: Float,
        layout: DialLayout,
        valueRange: ClosedFloatingPointRange<Float>,
        clockwise: Boolean,
        enabled: Boolean,
        overshootDecay: Float,
        overshootAnimationSpec: AnimationSpec<Float>,
        fling: DialFling?,
        onDegreeChangeFinished: (() -> Unit)?,
        loop: Boolean = false,
    ) {
        this.startDegrees = startDegrees
        this.sweepDegrees = sweepDegrees
        this.interval = interval
        this.layout = layout
        this.valueRange = valueRange
        this.clockwise = clockwise
        this.enabled = enabled
        this.overshootDecay = overshootDecay
        this.overshootAnimationSpec = overshootAnimationSpec
        this.fling = fling
        this.onDegreeChangeFinished = onDegreeChangeFinished
        this.loop = loop
        isConfigured = true
        pendingMappedValue?.let { mappedValue = it }
        if (isLooping) {
            if (degree < 0f || degree >= sweepDegrees) degree = wrap(degree)
        } else if (degree > sweepDegrees) {
            degree = sweepDegrees
        }
    }

    /**
     * Animates [degree] to [targetDegree] using [animationSpec]. [targetDegree] is relative to the
     * start of the sweep, like [degree]. To animate to a value, use [animateToMappedValue].
     * When [loop] is on, it takes the shorter way around, crossing the seam if that is closer.
     * Must be called from a coroutine scope.
     */
    public suspend fun animateTo(
        targetDegree: Float,
        animationSpec: AnimationSpec<Float> = spring(),
    ) {
        mutatorMutex.mutate {
            pendingMappedValue = null
            val looping = isLooping
            val target = if (looping) {
                val sweep = sweepDegrees
                var diff = wrap(targetDegree) - degreeState
                if (diff > sweep / 2f) diff -= sweep
                if (diff < -sweep / 2f) diff += sweep
                degreeState + diff
            } else {
                targetDegree.coerceIn(degreeRange)
            }
            _degreeAnimatable.snapTo(degreeState)
            _degreeAnimatable.animateTo(
                targetValue = target,
                animationSpec = animationSpec,
            ) {
                // A bouncy spec swings past the target; keep degree in range (or wrapped) the whole way.
                val next = if (looping) wrap(value) else value.coerceIn(degreeRange)
                degreeState = next
                onValueChange(next)
            }
        }
    }

    /**
     * Animates the dial until [mappedValue] is [targetValue], clamped to [valueRange]. Otherwise
     * the same as [animateTo]. If no dial has composed with this state yet, there is nothing to
     * animate, so the dial starts at [targetValue].
     */
    public suspend fun animateToMappedValue(
        targetValue: Float,
        animationSpec: AnimationSpec<Float> = spring(),
    ) {
        if (isConfigured) {
            animateTo(degreeForMappedValue(targetValue), animationSpec)
        } else {
            mappedValue = targetValue
        }
    }

    internal suspend fun stopFling() {
        mutatorMutex.mutate(MutatePriority.UserInput) {}
    }

    /**
     * Settles the dial after the user lets go at [releaseDegree] (unclamped, so it may be past
     * either end) moving at [velocity] degrees per second in the dial's own direction.
     * Returns true if it ran to completion, false if a new drag or [animateTo] interrupted it.
     */
    internal suspend fun release(releaseDegree: Float, velocity: Float): Boolean {
        val spec = fling
        val range = degreeRange
        val flings = spec != null && abs(velocity) >= spec.velocityThreshold
        val looping = isLooping
        return try {
            mutatorMutex.mutate {
                when {
                    looping && flings -> {
                        isFlingingState = true
                        try {
                            overshootAnimatable.snapTo(0f)
                            flingAnimatable.updateBounds(null, null)
                            flingAnimatable.snapTo(releaseDegree)
                            flingAnimatable.animateDecay(velocity, spec!!.decay) {
                                val snapped = calculateSnappedValue(value)
                                if (snapped != degree) onValueChange(snapped)
                            }
                        } finally {
                            isFlingingState = false
                        }
                    }
                    looping -> overshootAnimatable.snapTo(0f)
                    !flings || releaseDegree !in range -> overshootAnimatable.animateTo(
                        targetValue = 0f,
                        animationSpec = overshootAnimationSpec,
                        initialVelocity = if (flings) velocity else 0f,
                    )
                    else -> {
                        isFlingingState = true
                        try {
                            overshootAnimatable.snapTo(0f)
                            flingAnimatable.updateBounds(null, null)
                            flingAnimatable.snapTo(releaseDegree)
                            flingAnimatable.updateBounds(range.start, range.endInclusive)
                            val result = flingAnimatable.animateDecay(velocity, spec!!.decay) {
                                val snapped = calculateSnappedValue(value)
                                if (snapped != degree) onValueChange(snapped)
                            }
                            if (result.endReason == AnimationEndReason.BoundReached) {
                                isFlingingState = false
                                overshootAnimatable.animateTo(
                                    targetValue = 0f,
                                    animationSpec = overshootAnimationSpec,
                                    initialVelocity = result.endState.velocity,
                                )
                            }
                        } finally {
                            isFlingingState = false
                        }
                    }
                }
            }
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            false
        }
    }
}

/**
 * Creates and remembers a [DialState] for hoisting the dial's position outside of `thumb`/`track`.
 *
 * Only the initial position lives here; all other configuration (sweep, interval, value range,
 * direction, …) is passed to the [Dial] composable, which applies it onto this state in place.
 * That means changing configuration never recreates the state or resets [DialState.degree].
 *
 * ```
 * val state = rememberDialState(initialMappedValue = 21f)
 *
 * Dial(state = state, sweepDegrees = 270f, valueRange = 16f..28f)
 *
 * Text("${state.mappedValue.roundToInt()}")
 * ```
 *
 * @param initialDegree Initial position in degrees from the start of the sweep. Clamped to the
 * sweep once [Dial] applies its config.
 * @param initialMappedValue Initial position as a value in the dial's `valueRange`. Wins over
 * [initialDegree] when set. Clamped to the range once [Dial] applies its config.
 */
@Composable
public fun rememberDialState(
    initialDegree: Float = 0f,
    initialMappedValue: Float? = null,
): DialState = remember { DialState(initialDegree, initialMappedValue) }

// ─── Simple (colors) overloads ───────────────────────────────────────────────

/**
 * A circular dial that you control: it shows [degree] and reports changes to [onDegreeChange].
 * Draws the default thumb and track in your [colors].
 *
 * To work with values in your own range instead of degrees, use the overload that takes a
 * [DialState].
 *
 * **Degrees:** `degree` is how far the dial has turned from its start, `0f..sweepDegrees`. Only
 * [startDegrees] is a screen angle: 0° is 12 o'clock, 90° is 3 o'clock. So with
 * `startDegrees = 225f`, the dial starts at about 7:30 on screen and `degree` is `0f` there.
 *
 * ```
 * var degree by remember { mutableFloatStateOf(0f) }
 *
 * Dial(
 *     degree = degree,
 *     onDegreeChange = { degree = it },
 *     modifier = Modifier.size(200.dp),
 *     startDegrees = 225f,
 *     sweepDegrees = 270f,
 * )
 * ```
 *
 * @param degree Current position in degrees from the start, `0f..sweepDegrees`. Values outside are
 * clamped (wrapped when [loop] is on) and reported back through [onDegreeChange].
 * @param onDegreeChange Called with each new degree. Store it and pass it back as [degree], or the
 * dial won't move.
 * @param modifier Modifier for the dial. Always give it a size, like `Modifier.size(200.dp)`. Without
 * one the dial shrinks to its thumb and draws outside its bounds.
 * @param startDegrees Screen angle where the dial starts, with 0° at 12 o'clock.
 * @param sweepDegrees How far the dial can turn from there. Past 360 it turns more than once.
 * @param interval Degrees between snap points, 0 for continuous. The end is always a snap point.
 * @param steps Splits the sweep into this many equal steps and snaps to them, 0 for none. Wins over
 * [interval]. That makes `steps + 1` positions counting both ends, or `steps` when [loop] is on.
 * @param layout How the radius and center are derived from the available space. See [DialLayout].
 * @param valueRange The range [DialState.mappedValue] maps to. It has no effect on `degree`.
 * @param clockwise Direction of travel from [startDegrees]. `degree` grows from 0 either way.
 * @param enabled Whether the dial responds to drags.
 * @param overshootDecay How strongly a drag past the ends is dampened, from 0 (follows the finger)
 * to 1 (no overshoot).
 * @param overshootAnimationSpec How the dial springs back after an overshoot.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param loop Wraps around at the ends instead of stopping. Meant for sweeps that start and end at
 * the same spot, like 360°.
 * @param onDegreeChangeFinished Called once the dial settles after a drag, including any fling.
 * @param interactionSource Emits drag and hover interactions.
 * @param colors Colors of the default thumb and track.
 */
@Composable
public fun Dial(
    degree: Float,
    onDegreeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    startDegrees: Float = 0f,
    sweepDegrees: Float = 360f,
    layout: DialLayout = DialLayout(),
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    interval: Float = 0f,
    steps: Int = 0,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    clockwise: Boolean = true,
    enabled: Boolean = true,
    overshootDecay: Float = 0.5f,
    overshootAnimationSpec: AnimationSpec<Float> = spring(),
    fling: DialFling? = null,
    loop: Boolean = false,
    colors: DialColors = DialColors.default(),
) {
    Dial(
        degree = degree,
        onDegreeChange = onDegreeChange,
        modifier = modifier,
        startDegrees = startDegrees,
        sweepDegrees = sweepDegrees,
        layout = layout,
        onDegreeChangeFinished = onDegreeChangeFinished,
        interactionSource = interactionSource,
        interval = interval,
        steps = steps,
        valueRange = valueRange,
        clockwise = clockwise,
        enabled = enabled,
        overshootDecay = overshootDecay,
        overshootAnimationSpec = overshootAnimationSpec,
        fling = fling,
        loop = loop,
        thumb = { state -> DefaultDialThumb(state, colors) },
        track = { state -> DefaultDialTrack(state, colors) }
    )
}

/**
 * A circular dial that you control, drawn with your own [thumb] and [track]. It shows [degree] and
 * reports changes to [onDegreeChange].
 *
 * **Degrees:** `degree` is how far the dial has turned from its start, `0f..sweepDegrees`. Only
 * [startDegrees] is a screen angle: 0° is 12 o'clock, 90° is 3 o'clock. So with
 * `startDegrees = 225f`, the dial starts at about 7:30 on screen and `degree` is `0f` there.
 *
 * @param degree Current position in degrees from the start, `0f..sweepDegrees`. Values outside are
 * clamped (wrapped when [loop] is on) and reported back through [onDegreeChange].
 * @param onDegreeChange Called with each new degree. Store it and pass it back as [degree], or the
 * dial won't move.
 * @param modifier Modifier for the dial. Always give it a size, like `Modifier.size(200.dp)`. Without
 * one the dial shrinks to its thumb and draws outside its bounds.
 * @param startDegrees Screen angle where the dial starts, with 0° at 12 o'clock.
 * @param sweepDegrees How far the dial can turn from there. Past 360 it turns more than once.
 * @param interval Degrees between snap points, 0 for continuous. The end is always a snap point.
 * @param steps Splits the sweep into this many equal steps and snaps to them, 0 for none. Wins over
 * [interval]. That makes `steps + 1` positions counting both ends, or `steps` when [loop] is on.
 * @param layout How the radius and center are derived from the available space. See [DialLayout].
 * @param valueRange The range [DialState.mappedValue] maps to. It has no effect on `degree`.
 * @param clockwise Direction of travel from [startDegrees]. `degree` grows from 0 either way.
 * @param enabled Whether the dial responds to drags.
 * @param overshootDecay How strongly a drag past the ends is dampened, from 0 (follows the finger)
 * to 1 (no overshoot).
 * @param overshootAnimationSpec How the dial springs back after an overshoot.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param loop Wraps around at the ends instead of stopping. Meant for sweeps that start and end at
 * the same spot, like 360°.
 * @param onDegreeChangeFinished Called once the dial settles after a drag, including any fling.
 * @param interactionSource Emits drag and hover interactions.
 * @param thumb The handle the user drags. The dial positions and rotates it along the arc, so only
 * draw it.
 * @param track Drawn behind the thumb, filling the dial's bounds. Draw the arc, ticks and labels
 * here from the [DialState] it receives.
 */
@Composable
public fun Dial(
    degree: Float,
    onDegreeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    startDegrees: Float = 0f,
    sweepDegrees: Float = 360f,
    layout: DialLayout = DialLayout(),
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    interval: Float = 0f,
    steps: Int = 0,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    clockwise: Boolean = true,
    enabled: Boolean = true,
    overshootDecay: Float = 0.5f,
    overshootAnimationSpec: AnimationSpec<Float> = spring(),
    fling: DialFling? = null,
    loop: Boolean = false,
    thumb: @Composable (DialState) -> Unit,
    track: @UiComposable @Composable (DialState) -> Unit,
) {
    val state = remember { DialState(initialDegree = degree) }
    val effectiveInterval = if (steps > 0) sweepDegrees / steps else interval
    state.applyConfig(
        startDegrees = startDegrees,
        sweepDegrees = sweepDegrees,
        interval = effectiveInterval,
        layout = layout,
        valueRange = valueRange,
        clockwise = clockwise,
        enabled = enabled,
        overshootDecay = overshootDecay,
        overshootAnimationSpec = overshootAnimationSpec,
        fling = fling,
        onDegreeChangeFinished = onDegreeChangeFinished,
        loop = loop,
    )
    // Controlled mode: the caller owns `degree`. Drag only reports; the parent drives state.degree.
    state.onValueChange = onDegreeChange
    val clampedDegree = if (loop && sweepDegrees > 0f) state.wrap(degree) else degree.coerceIn(state.degreeRange)
    state.degree = clampedDegree
    SideEffect {
        if (clampedDegree != degree) onDegreeChange(clampedDegree)
    }

    DialImpl(
        state = state,
        enabled = enabled,
        modifier = modifier,
        interactionSource = interactionSource,
        thumb = thumb,
        track = track,
    )
}

// ─── State-hoisting overloads ─────────────────────────────────────────────────

/**
 * A circular dial that keeps its position in [state], so you can read it as a value in your own
 * range anywhere and move it from code. Draws the default thumb and track in your [colors].
 *
 * **Degrees:** `degree` is how far the dial has turned from its start, `0f..sweepDegrees`. Only
 * [startDegrees] is a screen angle: 0° is 12 o'clock, 90° is 3 o'clock. So with
 * `startDegrees = 225f`, the dial starts at about 7:30 on screen and `degree` is `0f` there.
 *
 * ```
 * val state = rememberDialState(initialMappedValue = 21f)
 *
 * Dial(
 *     state = state,
 *     modifier = Modifier.size(200.dp),
 *     startDegrees = 225f,
 *     sweepDegrees = 270f,
 *     steps = 24,
 *     valueRange = 16f..28f,
 * )
 * ```
 *
 * @param state Holds the position. Drags write to it, so [DialState.mappedValue], [DialState.value]
 * and [DialState.degree] can be read anywhere. Create it with [rememberDialState].
 * @param modifier Modifier for the dial. Always give it a size, like `Modifier.size(200.dp)`. Without
 * one the dial shrinks to its thumb and draws outside its bounds.
 * @param startDegrees Screen angle where the dial starts, with 0° at 12 o'clock.
 * @param sweepDegrees How far the dial can turn from there. Past 360 it turns more than once.
 * @param interval Degrees between snap points, 0 for continuous. The end is always a snap point.
 * @param steps Splits the sweep into this many equal steps and snaps to them, 0 for none. Wins over
 * [interval]. That makes `steps + 1` positions counting both ends, or `steps` when [loop] is on.
 * @param layout How the radius and center are derived from the available space. See [DialLayout].
 * @param valueRange The range [DialState.mappedValue] maps to. It has no effect on `degree`.
 * @param clockwise Direction of travel from [startDegrees]. `degree` grows from 0 either way.
 * @param enabled Whether the dial responds to drags.
 * @param overshootDecay How strongly a drag past the ends is dampened, from 0 (follows the finger)
 * to 1 (no overshoot).
 * @param overshootAnimationSpec How the dial springs back after an overshoot.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param loop Wraps around at the ends instead of stopping. Meant for sweeps that start and end at
 * the same spot, like 360°.
 * @param onDegreeChange Called with each new degree after [state] is updated, so
 * `state.mappedValue` is already current inside it. Optional: the dial moves without it.
 * @param onDegreeChangeFinished Called once the dial settles after a drag, including any fling.
 * @param interactionSource Emits drag and hover interactions.
 * @param colors Colors of the default thumb and track.
 */
@Composable
public fun Dial(
    state: DialState = rememberDialState(),
    modifier: Modifier = Modifier,
    startDegrees: Float = 0f,
    sweepDegrees: Float = 360f,
    interval: Float = 0f,
    steps: Int = 0,
    layout: DialLayout = DialLayout(),
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    clockwise: Boolean = true,
    enabled: Boolean = true,
    overshootDecay: Float = 0.5f,
    overshootAnimationSpec: AnimationSpec<Float> = spring(),
    fling: DialFling? = null,
    loop: Boolean = false,
    onDegreeChange: ((Float) -> Unit)? = null,
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: DialColors = DialColors.default(),
) {
    Dial(
        state = state,
        modifier = modifier,
        startDegrees = startDegrees,
        sweepDegrees = sweepDegrees,
        interval = interval,
        steps = steps,
        layout = layout,
        valueRange = valueRange,
        clockwise = clockwise,
        enabled = enabled,
        overshootDecay = overshootDecay,
        overshootAnimationSpec = overshootAnimationSpec,
        fling = fling,
        loop = loop,
        onDegreeChange = onDegreeChange,
        onDegreeChangeFinished = onDegreeChangeFinished,
        interactionSource = interactionSource,
        thumb = { s -> DefaultDialThumb(s, colors) },
        track = { s -> DefaultDialTrack(s, colors) },
    )
}

/**
 * A circular dial that keeps its position in [state], drawn with your own [thumb] and [track].
 * Read the position as a value in your own range with [DialState.mappedValue].
 *
 * **Degrees:** `degree` is how far the dial has turned from its start, `0f..sweepDegrees`. Only
 * [startDegrees] is a screen angle: 0° is 12 o'clock, 90° is 3 o'clock. So with
 * `startDegrees = 225f`, the dial starts at about 7:30 on screen and `degree` is `0f` there.
 *
 * @param state Holds the position. Drags write to it, so [DialState.mappedValue], [DialState.value]
 * and [DialState.degree] can be read anywhere. Create it with [rememberDialState].
 * @param modifier Modifier for the dial. Always give it a size, like `Modifier.size(200.dp)`. Without
 * one the dial shrinks to its thumb and draws outside its bounds.
 * @param startDegrees Screen angle where the dial starts, with 0° at 12 o'clock.
 * @param sweepDegrees How far the dial can turn from there. Past 360 it turns more than once.
 * @param interval Degrees between snap points, 0 for continuous. The end is always a snap point.
 * @param steps Splits the sweep into this many equal steps and snaps to them, 0 for none. Wins over
 * [interval]. That makes `steps + 1` positions counting both ends, or `steps` when [loop] is on.
 * @param layout How the radius and center are derived from the available space. See [DialLayout].
 * @param valueRange The range [DialState.mappedValue] maps to. It has no effect on `degree`.
 * @param clockwise Direction of travel from [startDegrees]. `degree` grows from 0 either way.
 * @param enabled Whether the dial responds to drags.
 * @param overshootDecay How strongly a drag past the ends is dampened, from 0 (follows the finger)
 * to 1 (no overshoot).
 * @param overshootAnimationSpec How the dial springs back after an overshoot.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param loop Wraps around at the ends instead of stopping. Meant for sweeps that start and end at
 * the same spot, like 360°.
 * @param onDegreeChange Called with each new degree after [state] is updated, so
 * `state.mappedValue` is already current inside it. Optional: the dial moves without it.
 * @param onDegreeChangeFinished Called once the dial settles after a drag, including any fling.
 * @param interactionSource Emits drag and hover interactions.
 * @param thumb The handle the user drags. The dial positions and rotates it along the arc, so only
 * draw it.
 * @param track Drawn behind the thumb, filling the dial's bounds. Draw the arc, ticks and labels
 * here from the [DialState] it receives.
 */
@Composable
public fun Dial(
    state: DialState = rememberDialState(),
    modifier: Modifier = Modifier,
    startDegrees: Float = 0f,
    sweepDegrees: Float = 360f,
    interval: Float = 0f,
    steps: Int = 0,
    layout: DialLayout = DialLayout(),
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    clockwise: Boolean = true,
    enabled: Boolean = true,
    overshootDecay: Float = 0.5f,
    overshootAnimationSpec: AnimationSpec<Float> = spring(),
    fling: DialFling? = null,
    loop: Boolean = false,
    onDegreeChange: ((Float) -> Unit)? = null,
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumb: @Composable (DialState) -> Unit,
    track: @UiComposable @Composable (DialState) -> Unit,
) {
    val effectiveInterval = if (steps > 0) sweepDegrees / steps else interval
    state.applyConfig(
        startDegrees = startDegrees,
        sweepDegrees = sweepDegrees,
        interval = effectiveInterval,
        layout = layout,
        valueRange = valueRange,
        clockwise = clockwise,
        enabled = enabled,
        overshootDecay = overshootDecay,
        overshootAnimationSpec = overshootAnimationSpec,
        fling = fling,
        onDegreeChangeFinished = onDegreeChangeFinished,
        loop = loop,
    )
    // Hoisted mode: the state owns `degree`. Drag writes it directly; onDegreeChange just notifies.
    state.onValueChange = { newDegree ->
        state.degree = newDegree
        onDegreeChange?.invoke(newDegree)
    }
    DialImpl(
        state = state,
        enabled = enabled,
        modifier = modifier,
        interactionSource = interactionSource,
        thumb = thumb,
        track = track,
    )
}

// ─── Internal implementation ──────────────────────────────────────────────────

@Composable
private fun DialImpl(
    state: DialState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource,
    thumb: @Composable (DialState) -> Unit,
    track: @UiComposable @Composable (DialState) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier.semantics {
            contentDescription = "Dial"
            stateDescription = "${(state.value * 100).roundToInt()}%"
            setProgress { targetValue ->
                val clampedTarget = targetValue.coerceIn(0f, 1f)
                val targetDegree = state.degreeRange.start +
                        clampedTarget * (state.degreeRange.endInclusive - state.degreeRange.start)
                scope.launch { state.animateTo(targetDegree) }
                true
            }
        }
    ) {
        val dialSize by remember(constraints) {
            derivedStateOf {
                Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        }

        state.radius = state.layout.radiusFraction * when (state.layout.radiusMode) {
            RadiusMode.WIDTH -> dialSize.width
            RadiusMode.HEIGHT -> dialSize.height
        }
        state.center = Offset(
            dialSize.width * state.layout.center.x,
            dialSize.height * state.layout.center.y,
        )

        var thumbPosition by remember { mutableStateOf(Offset.Zero) }
        var draggingAngle by remember { mutableStateOf(state.degree.coerceIn(state.degreeRange)) }
        var currentDragInteraction by remember { mutableStateOf<DragInteraction.Start?>(null) }

        Box(Modifier.matchParentSize()) {
            track(state)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .onGloballyPositioned { coordinates ->
                    state.thumbSize = coordinates.size.width.toFloat()
                }
                .graphicsLayer {
                    val angle = state.absoluteDegree + state.overshootDegrees
                    val angleInRadians = (angle - 90f) * PI.toFloat() / 180f
                    val thumbRadius = state.radius - state.thumbSize / 2f
                    val targetX = state.center.x + thumbRadius * kotlin.math.cos(angleInRadians)
                    val targetY = state.center.y + thumbRadius * kotlin.math.sin(angleInRadians)
                    translationX = targetX - state.thumbSize / 2f
                    translationY = targetY - state.thumbSize / 2f
                    rotationZ = angle
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    alpha = if (state.thumbSize > 0f) 1f else 0f
                },
            content = { thumb(state) }
        )

        if (state.thumbSize > 0f) {
            Box(
                modifier = Modifier
                    .size(with(density) { state.thumbSize.toDp() })
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        val angleInRadians = (state.absoluteDegree - 90f) * PI.toFloat() / 180f
                        val thumbRadius = state.radius - state.thumbSize / 2f

                        val centerX = state.center.x
                        val centerY = state.center.y

                        val targetX = centerX + thumbRadius * kotlin.math.cos(angleInRadians)
                        val targetY = centerY + thumbRadius * kotlin.math.sin(angleInRadians)

                        translationX = targetX - state.thumbSize / 2f
                        translationY = targetY - state.thumbSize / 2f
                    }
                    .onGloballyPositioned {
                        thumbPosition = it.positionInParent()
                    }
                    .then(
                        if (enabled) {
                            Modifier
                                .pointerInput(state.degreeRange) {
                                    val centerPx = state.center

                                    fun calculateAngle(offset: Offset): Float {
                                        val dx = offset.x - centerPx.x
                                        val dy = offset.y - centerPx.y
                                        val radians = atan2(dy, dx)
                                        val degrees = radians * 180f / PI.toFloat()
                                        return degrees
                                    }

                                    var previousAngle by mutableStateOf(0f)
                                    var dragOffset by mutableStateOf(Offset.Zero)
                                    var dragInteraction: Interaction? = null
                                    // Unwrapped total turn, so looping never shows the tracker a jump.
                                    var trackedAngle = 0f
                                    val velocityTracker = VelocityTracker1D(isDataDifferential = false)
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            scope.launch { state.stopFling() }
                                            velocityTracker.resetTracking()
                                            draggingAngle = state.degree
                                            trackedAngle = draggingAngle
                                            dragOffset = offset + thumbPosition
                                            previousAngle = calculateAngle(dragOffset)
                                            val interaction = DragInteraction.Start()
                                            dragInteraction = interaction
                                            scope.launch {
                                                interactionSource.emit(interaction)
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            dragOffset += change.positionChange()
                                            val dragAngle = calculateAngle(dragOffset)
                                            var delta = dragAngle - previousAngle

                                            if (delta > 180f) delta -= 360f
                                            if (delta < -180f) delta += 360f

                                            if (!state.clockwise) delta = -delta

                                            draggingAngle += delta
                                            trackedAngle += delta
                                            velocityTracker.addDataPoint(change.uptimeMillis, trackedAngle)

                                            if (state.loop && state.sweepDegrees > 0f) {
                                                draggingAngle = state.wrap(draggingAngle)
                                                val newValue = state.calculateSnappedValue(draggingAngle)
                                                if (newValue != state.degree) {
                                                    state.onValueChange(newValue)
                                                }
                                            } else if (draggingAngle in state.degreeRange) {
                                                scope.launch { state.overshootAnimatable.snapTo(0f) }
                                                val newValue = state.calculateSnappedValue(draggingAngle)
                                                if (newValue != state.degree) {
                                                    state.onValueChange(newValue)
                                                }
                                            } else {
                                                val clampedAngle = draggingAngle.coerceIn(state.degreeRange)
                                                val rawOvershoot = when {
                                                    draggingAngle < state.degreeRange.start ->
                                                        draggingAngle - state.degreeRange.start
                                                    else ->
                                                        draggingAngle - state.degreeRange.endInclusive
                                                }
                                                scope.launch { state.overshootAnimatable.snapTo(rawOvershoot) }

                                                val newValue = state.calculateSnappedValue(clampedAngle)
                                                if (newValue != state.degree) {
                                                    state.onValueChange(newValue)
                                                }
                                            }
                                            previousAngle = dragAngle
                                        },
                                        onDragEnd = {
                                            val releaseDegree = draggingAngle
                                            val velocity = if (state.fling != null) {
                                                velocityTracker.calculateVelocity()
                                            } else {
                                                0f
                                            }
                                            draggingAngle = state.degree
                                            val flingSpec = state.fling
                                            val settlesLater = flingSpec != null &&
                                                    abs(velocity) >= flingSpec.velocityThreshold
                                            scope.launch {
                                                val completed = state.release(releaseDegree, velocity)
                                                if (settlesLater && completed) {
                                                    state.onDegreeChangeFinished?.invoke()
                                                }
                                            }
                                            if (!settlesLater) state.onDegreeChangeFinished?.invoke()
                                            (dragInteraction as? DragInteraction.Start)?.let {
                                                scope.launch {
                                                    interactionSource.emit(
                                                        DragInteraction.Stop(it)
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                                .pointerHoverIcon(PointerIcon.Hand, true)
                                .hoverable(interactionSource)
                        } else {
                            Modifier
                        }
                    ),
                content = { }
            )
        }
    }
}

