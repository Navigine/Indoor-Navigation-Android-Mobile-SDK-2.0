package com.navigine.locationview.camera

import android.util.Log
import androidx.annotation.MainThread
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.navigine.idl.java.AnimationType
import com.navigine.idl.java.Camera
import com.navigine.idl.java.CameraCallback
import com.navigine.idl.java.LocationWindow
import com.navigine.locationview.internal.listeners.CameraListenerBridge

private const val TAG = "NavCameraPositionState"

/**
 * Holds the Navigine map camera and exposes camera commands that can be called from Compose.
 *
 * ## Semantics
 * - [position] reflects only what the SDK reports. Commands do **not** update it optimistically:
 *   if you need to act once a movement is done, use the `onFinished` callback of
 *   [flyTo] / [animateTo].
 * - Commands issued before the state is attached to a map ([isAttached] is `false`) are not lost.
 *   The most recent one is kept and executed on attach ("newest wins"). A command replaced by a
 *   newer one before it ran receives `onFinished(false)`.
 * - For [flyTo] / [animateTo], `onFinished` is invoked exactly once: `true` if the movement
 *   completed, `false` if it was cancelled (e.g. by a gesture or another command), rejected by
 *   the SDK, replaced while pending, or the map was disposed. The library keeps the callback
 *   alive until then — you don't need to hold a reference to it.
 *
 * A single state should be passed to one map at a time.
 *
 * ## Usage
 * ```kotlin
 * val cameraState = rememberNavCameraPositionState()
 *
 * NavigineLocation(cameraPositionState = cameraState)
 *
 * LaunchedEffect(target) {
 *     cameraState.flyTo(Camera(target, 18f, 0f, 0f)) { finished ->
 *         if (finished) onCentered()
 *     }
 * }
 * ```
 *
 * @param initial Camera applied when the state is first attached to a map. Like any other
 * command, it is replaced if another command is issued before attach.
 */
@Stable
public class NavCameraPositionState(initial: Camera? = null) {

    /** The last known camera. May be null until the map window is available. */
    public var position: Camera? by mutableStateOf(initial)
        internal set

    /** True while the camera is moving by a gesture, a command or the SDK itself. */
    public var isMoving: Boolean by mutableStateOf(false)
        private set

    /**
     * True while this state is attached to a live map. Commands issued while `false`
     * are deferred until attach.
     */
    public var isAttached: Boolean by mutableStateOf(false)
        private set

    /** Convenience accessor for the current zoom factor (if known). */
    public val zoomFactor: Float?
        get() = window?.zoomFactor

    // Bound LocationWindow; set/unset by the binder in NavigineLocation.
    internal var window: LocationWindow? = null
        private set

    private var listener : CameraListenerBridge? = null

    /** "Newest wins" sequence token: only the latest animated command may reset [isMoving]. */
    private var commandSeq: Long = 0

    /** Strong references to callbacks handed to the SDK, kept until they are delivered. */
    private val inFlight = mutableSetOf<CommandCallback>()

    /** Latest command issued before attach. */
    private var pending : CameraCommand? = initial?.let { CameraCommand.Move(it) }

    /** Instantly moves the camera using LocationWindow.setCamera. */
    @MainThread
    public fun move(camera: Camera) {
        submit(CameraCommand.Move(camera))
    }

    /** Instantly sets the zoom, keeping the screen center in place. */
    @MainThread
    public fun moveZoomTo(zoom: Float) {
        submit(CameraCommand.Zoom(zoom))
    }

    /**
     * Animated "fly" transition to [camera].
     *
     * @param durationMs Animation duration in milliseconds.
     * @param onFinished Invoked once: `true` if the flight completed, `false` otherwise.
     * See the class docs for details.
     */
    @MainThread
    public fun flyTo(
        camera: Camera,
        durationMs: Int = 350,
        onFinished: ((isFinished: Boolean) -> Unit)? = null,
    ) {
        submit(CameraCommand.Fly(camera, durationMs, onFinished))
    }

    /**
     * Eased transition to [camera].
     *
     * @param durationMs Animation duration in milliseconds.
     * @param type Easing curve.
     * @param onFinished Invoked once: `true` if the movement completed, `false` otherwise.
     * See the class docs for details.
     */
    @MainThread
    public fun animateTo(
        camera: Camera,
        durationMs: Int = 350,
        type: AnimationType = AnimationType.LINEAR,
        onFinished: ((isFinished: Boolean) -> Unit)? = null,
    ) {
        submit(CameraCommand.Animate(camera, durationMs, type, onFinished))
    }

    @Deprecated(
        message = "Use the overload with an onFinished lambda. The library keeps it alive for you.",
        replaceWith = ReplaceWith("flyTo(camera, durationMs) { callback.onMoveFinished(it) }"),
    )
    @MainThread
    public fun flyTo(camera: Camera, durationMs: Int, callback: CameraCallback) {
        flyTo(camera, durationMs) { callback.onMoveFinished(it) }
    }

    @Deprecated(
        message = "Use the overload with an onFinished lambda. The library keeps it alive for you.",
        replaceWith = ReplaceWith("animateTo(camera, durationMs, type) { callback.onMoveFinished(it) }"),
    )
    @MainThread
    public fun animateTo(
        camera: Camera,
        durationMs: Int,
        type: AnimationType,
        callback: CameraCallback
    ) {
        animateTo(camera, durationMs, type) { callback.onMoveFinished(it) }
    }

    // Binding (called by map composables)

    internal fun attach(window: LocationWindow) {
        val current = this.window
        if (current === window) return
        if (current != null) {
            Log.w(TAG, "State is already attached to another map; re-attaching. Use one state per map.")
            detach(current)
        }

        this.window = window
        val bridge = CameraListenerBridge(this)
        runCatching { window.addCameraListener(bridge) }
            .onSuccess { listener = bridge }
            .onFailure { Log.e(TAG, "Failed to add camera listener", it) }

        isAttached = true

        // TODO: drain on a native "map ready" signal instead of attach. Until the location
        //  content is loaded, indoor auto-fit cancels camera commands (they finish with false).
        pending?.let { op ->
            pending = null
            execute(window, op)
        }
    }

    internal fun detach(window: LocationWindow) {
        if (this.window !== window) return

        listener?.let { l -> runCatching { window.removeCameraListener(l) } }
        listener = null
        this.window = null
        isAttached = false
        isMoving = false
        commandSeq++
        inFlight.toList().forEach { it.deliver(false) }
    }

    /** Internal: Called by [CameraListenerBridge] to mirror SDK state. */
    internal fun updateFromSdk(camera: Camera, moving: Boolean) {
        position = camera
        isMoving = moving
    }


    private fun submit(op: CameraCommand) {
        val w = window
        if(w == null) {
            pending?.onFinished?.invoke(false)
            pending = op
            return
        }
        execute(w, op)
    }

    private fun execute(window: LocationWindow, op: CameraCommand) {
        when(op){
            is CameraCommand.Move -> {
                commandSeq++
                isMoving = false
                runCatching { window.camera = op.camera }
                    .onFailure { Log.w(TAG, "move failed", it) }
            }
            is CameraCommand.Zoom -> {
                commandSeq++
                isMoving = false
                runCatching { window.zoomFactor = op.zoom }
                    .onFailure { Log.w(TAG, "moveZoomTo failed", it) }
            }
            is CameraCommand.Fly -> startAnimated(op.onFinished) { cb ->
                window.flyTo(op.camera, op.durationMs, cb)
            }
            is CameraCommand.Animate -> startAnimated(op.onFinished){ cb ->
                window.moveTo(op.camera, op.durationMs, op.type, cb)
            }
        }
    }

    private fun startAnimated(
        onFinished: ((Boolean) -> Unit)?,
        start: (CameraCallback) -> Unit
    ) {
        val cb = CommandCallback(++commandSeq, onFinished)
        inFlight += cb
        isMoving = true
        runCatching { start(cb) }
            .onFailure {
                Log.w(TAG, "camera animation failed to start", it)
                cb.deliver(false)
            }
    }

    private inner class CommandCallback(
        private val token: Long,
        private val onFinished: ((Boolean) -> Unit)?,
    ) : CameraCallback() {

        private var delivered = false

        override fun onMoveFinished(isFinished: Boolean) {
            deliver(isFinished)
        }

        fun deliver(isFinished: Boolean) {
            if (delivered) return
            delivered = true
            inFlight -= this
            if (token == commandSeq) isMoving = false
            onFinished?.invoke(isFinished)
        }
    }

    private sealed interface CameraCommand {
        val onFinished: ((Boolean) -> Unit)?
            get() = null

        class Move(val camera: Camera) : CameraCommand
        class Zoom(val zoom: Float) : CameraCommand
        class Fly(
            val camera: Camera,
            val durationMs: Int,
            override val onFinished: ((Boolean) -> Unit)?,
        ) : CameraCommand
        class Animate(
            val camera: Camera,
            val durationMs: Int,
            val type: AnimationType,
            override val onFinished: ((Boolean) -> Unit)?
        ) : CameraCommand
    }

}

/** Convenient factory for [NavCameraPositionState]. */
@Composable
public fun rememberNavCameraPositionState(
    initial: Camera? = null
) : NavCameraPositionState = remember { NavCameraPositionState(initial) }