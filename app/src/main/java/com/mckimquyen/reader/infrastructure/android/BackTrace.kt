package com.mckimquyen.reader.infrastructure.android

import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Trace lines for the "Back / swipe-back stops working after background -> resume" report. Read with `adb logcat -s roy93~Flow:D`.
 * Trace only: nothing here handles, consumes or delays a back event.
 *
 * Lines: `back: lifecycle`, `back: key`, `back: nav` (route, route below it, top entry lifecycle state, whether any Compose/Nav back callback is enabled)
 * and `back: main-thread-stall` (the main thread did not run for more than [STALL_THRESHOLD_MS], which is what a dead-looking Back is).
 */
object BackTrace {
    const val STALL_THRESHOLD_MS = 500L
    const val HEARTBEAT_MS = 1000L

    fun lifecycle(event: String, taskId: Int, instance: Int, hasBackCallbacks: Boolean) =
        AppLog.event("back", "lifecycle", "event" to event, "task" to taskId, "instance" to instance, "backCallbacks" to hasBackCallbacks)

    fun key(down: Boolean, hasBackCallbacks: Boolean) =
        AppLog.event("back", "key", "action" to (if (down) "down" else "up"), "backCallbacks" to hasBackCallbacks)

    /**
     * [previous] is the route under the current one (public `previousBackStackEntry`); [state] the lifecycle state of the top entry (RESUMED once its transition is done).
     * The whole stack is not logged: `NavController.currentBackStack` is a restricted API and lint (`RestrictedApi`) fails the build on it.
     */
    fun nav(route: String?, previous: String?, hasBackCallbacks: Boolean, state: String? = null) =
        AppLog.event(
            "back", "nav",
            *listOfNotNull(
                "route" to route, "previous" to previous, "backCallbacks" to hasBackCallbacks,
                state?.let { "state" to it },
            ).toTypedArray(),
        )

    /** A tap on a Settings row, logged before its handler runs so a tap that lands during a transition can be matched to the nav line after it. */
    fun click(label: String?) = AppLog.event("back", "click", "label" to label)

    /** A back (key, gesture or predictive) reached the Activity and no Compose/Nav callback wanted it: the "leave the app" path. */
    fun unhandled(taskId: Int) = AppLog.event("back", "unhandled-reached-activity", "task" to taskId)

    fun finish(taskId: Int, caller: String?) = AppLog.event("back", "finish", "task" to taskId, "caller" to caller)

    /** A Compose BackHandler took the back; [screen] names which one. */
    fun handled(screen: String) = AppLog.event("back", "handled", "by" to screen)

    fun tap(label: String?) = AppLog.event("back", "tap", "label" to label)

    /** How late the heartbeat ran; zero or less means on time. */
    internal fun lateByMs(expectedAt: Long, now: Long): Long = now - expectedAt

    /** Posts a heartbeat on the main looper while the activity is resumed and logs when the main thread was blocked. */
    class StallWatch(private val handler: Handler = Handler(Looper.getMainLooper())) {
        private var expectedAt = 0L
        private var running = false
        private val beat = object : Runnable {
            override fun run() {
                if (!running) return
                val late = lateByMs(expectedAt, SystemClock.uptimeMillis())
                if (late > STALL_THRESHOLD_MS) AppLog.event("back", "main-thread-stall", "ms" to late)
                expectedAt = SystemClock.uptimeMillis() + HEARTBEAT_MS
                handler.postDelayed(this, HEARTBEAT_MS)
            }
        }

        fun start() {
            if (running) return
            running = true
            expectedAt = SystemClock.uptimeMillis() + HEARTBEAT_MS
            handler.postDelayed(beat, HEARTBEAT_MS)
        }

        fun stop() {
            running = false
            handler.removeCallbacks(beat)
        }
    }
}
