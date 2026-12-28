package hu.mostoha.mobile.kmp.huki.service

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid

/**
 * iOS suspends a backgrounded app within seconds: running work asks for background time (about 30 s) and stops when
 * it runs out. Main thread only.
 */
class IosAppForegroundMonitor : AppForegroundMonitor {
    private val application = UIApplication.sharedApplication
    private val canRun = MutableStateFlow(
        application.applicationState != UIApplicationState.UIApplicationStateBackground,
    )
    private var isInBackground = !canRun.value
    private var isWorkRunning = false
    private var backgroundTask: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

    override val canRunWork: Flow<Boolean> = canRun.asStateFlow()

    init {
        val center = NSNotificationCenter.defaultCenter
        val queue = NSOperationQueue.mainQueue
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, queue) { _ -> enterBackground() }
        center.addObserverForName(UIApplicationWillEnterForegroundNotification, null, queue) { _ -> enterForeground() }
    }

    override fun setWorkRunning(isRunning: Boolean) {
        isWorkRunning = isRunning
        if (!isRunning) endBackgroundTask()
    }

    private fun enterBackground() {
        isInBackground = true
        if (isWorkRunning) beginBackgroundTask() else canRun.value = false
    }

    private fun enterForeground() {
        isInBackground = false
        endBackgroundTask()
        canRun.value = true
    }

    private fun beginBackgroundTask() {
        if (backgroundTask != UIBackgroundTaskInvalid) return
        backgroundTask = application.beginBackgroundTaskWithName(BACKGROUND_TASK_NAME) {
            Logger.d { "Offline: background time ran out, downloads stop." }
            canRun.value = false
            endBackgroundTask()
        }
        if (backgroundTask == UIBackgroundTaskInvalid) canRun.value = false
    }

    private fun endBackgroundTask() {
        if (backgroundTask == UIBackgroundTaskInvalid) return
        application.endBackgroundTask(backgroundTask)
        backgroundTask = UIBackgroundTaskInvalid
        if (isInBackground) canRun.value = false
    }

    private companion object {
        const val BACKGROUND_TASK_NAME = "OfflineDownload"
    }
}
