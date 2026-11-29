package com.mckimquyen.reader.infrastructure.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.util.Log
import android.view.Display
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManagerFactory
import com.mckimquyen.reader.BuildConfig
import com.mckimquyen.reader.domain.repository.AccountDao
import com.mckimquyen.reader.infrastructure.media.video.VideoPipController
import com.mckimquyen.reader.infrastructure.media.video.VideoPipHelper
import com.mckimquyen.reader.infrastructure.pref.AccountSettingsProvider
import com.mckimquyen.reader.infrastructure.pref.LanguagesPref
import com.mckimquyen.reader.infrastructure.pref.SettingsProvider
import com.roy.sdkadbmob.AdManager
import com.mckimquyen.reader.ui.page.common.HomeEntry
import com.mckimquyen.reader.ui.page.home.read.ReaderVolumeKeyBridge
import dagger.hilt.android.AndroidEntryPoint
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

/**
 * The Single-Activity Architecture.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
//    private var adView: AdView? = null

    @Inject
    lateinit var accountDao: AccountDao

    @Inject
    lateinit var wakeLockManager: WakeLockManager

    override fun attachBaseContext(newBase: Context) {
        val languagePref = try {
            newBase.getSharedPreferences("locale_prefs", Context.MODE_PRIVATE)
                .getInt("languages", 0)
        } catch (e: Exception) {
            0
        }

        if (languagePref == 0) {
            super.attachBaseContext(newBase)
            return
        }

        val locale = LanguagesPref.fromValue(languagePref).getLocale()
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocales(LocaleList(locale))
        }

        val wrappedContext = newBase.createConfigurationContext(configuration)
        super.attachBaseContext(wrappedContext)
    }

    // Callback công khai của Activity; AndroidX core gắn RestrictedApi lên override kế thừa.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.repeatCount == 0) {
            BackTrace.key(down = event.action == KeyEvent.ACTION_DOWN, hasBackCallbacks = onBackPressedDispatcher.hasEnabledCallbacks())
        }
        if (ReaderVolumeKeyBridge.dispatch(event.keyCode, event.action, event.repeatCount)) return true
        return super.dispatchKeyEvent(event)
    }

    private val stallWatch = BackTrace.StallWatch()

    /**
     * Debug builds only. Registered first in onCreate, so it is asked last: it runs only when no Compose/Nav handler took the back, logs that, then
     * hands the back on to the normal Activity behaviour. A release build registers nothing, so predictive back-to-home is untouched there.
     * In a debug build `backCallbacks` in the other lines is therefore always true; read `unhandled-reached-activity` instead.
     */
    private val unhandledBackTrace = object : androidx.activity.OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            BackTrace.unhandled(taskId)
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            isEnabled = true
        }
    }

    override fun finish() {
        BackTrace.finish(taskId, Throwable().stackTrace.getOrNull(1)?.let { "${it.className.substringAfterLast('.')}.${it.methodName}" })
        super.finish()
    }

    private fun traceLifecycle(event: String) =
        BackTrace.lifecycle(event, taskId, System.identityHashCode(this), onBackPressedDispatcher.hasEnabledCallbacks())

    override fun onStart() {
        super.onStart()
        traceLifecycle("onStart")
    }

    override fun onStop() {
        traceLifecycle("onStop")
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        traceLifecycle("onNewIntent")
        setIntent(intent)
    }

    /**
     * Shrinks an in-article video into Picture-in-Picture when the user leaves the app, so playback
     * survives navigating away. No video playing means normal backgrounding.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val video = VideoPipController.playing ?: return
        VideoPipHelper.enterPip(this, video.width, video.height)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        // FLAG_KEEP_SCREEN_ON fights the PiP window, so drop it while shrunk and restore it after.
        if (isInPictureInPictureMode) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onResume() {
        super.onResume()
        // Back in front after another app (share chooser, browser, Custom Tab): the app open ad may show again from the next return on.
        AppOpenGuard.shared.onResult()
//        adView?.resume()
        traceLifecycle("onResume")
        stallWatch.start()
        wakeLockManager.acquire()
        rateAppInApp(BuildConfig.DEBUG)
    }

    override fun onPause() {
        stallWatch.stop()
        traceLifecycle("onPause")
//        adView?.pause()
        wakeLockManager.release()
        super.onPause()
    }

    override fun onDestroy() {
        traceLifecycle("onDestroy")
//        adView?.destroy()
        wakeLockManager.release()
        super.onDestroy()
    }

    private fun enableAdaptiveRefreshRate() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display // Sử dụng API mới
        } else {
            @Suppress("DEPRECATION")
            wm.defaultDisplay // Fallback cho API thấp hơn
        }

        if (display != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val supportedModes = display.supportedModes
                val highestRefreshRateMode = supportedModes.maxByOrNull { it.refreshRate }
                if (highestRefreshRateMode != null) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = highestRefreshRateMode.modeId
                    }
                    println("Adaptive refresh rate applied: ${highestRefreshRateMode.refreshRate} Hz")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        traceLifecycle("onCreate")
        if (BuildConfig.DEBUG) onBackPressedDispatcher.addCallback(this, unhandledBackTrace)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
//        Log.i("RLog", "onCreate: ${ProfileInstallerInitializer().create(this)}")

        // Initialize UI first to avoid ANR
        setContent {
            AccountSettingsProvider(accountDao) {
                SettingsProvider {
                    HomeEntry(activity = this@MainActivity)
                }
            }
        }

        // Apply adaptive refresh rate once at startup (no need to re-apply every onResume)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            enableAdaptiveRefreshRate()
        }

        // Language is now applied in attachBaseContext, no need to set it here

        // No interstitial is shown anywhere in the app, so none is loaded: a request that is never shown lowers the unit's show rate.
    }

//    private var doubleBackToExitPressedOnce = false
//
//    @Deprecated("Deprecated in Java")
//    override fun onBackPressed() {
//        if (doubleBackToExitPressedOnce) {
//            super.onBackPressed()
//            return
//        }
//
//        this.doubleBackToExitPressedOnce = true
//        Toast.makeText(this, "Please click BACK again to exit", Toast.LENGTH_SHORT).show()
//        Handler(Looper.getMainLooper()).postDelayed({ doubleBackToExitPressedOnce = false }, 2000)
//    }



}

// Chỉ thử mời review TỐI ĐA 1 lần cho mỗi tiến trình (process). Cờ này reset khi app bị kill,
// nhờ đó dù onResume() được gọi nhiều lần (quay lại từ background, đổi cấu hình...) cũng không
// spam requestReviewFlow. Google vẫn rate-limit ở phía server, đây là lớp chặn phía client.
private var hasAttemptedReviewThisSession = false

// Số lần mở app tối thiểu trước khi mời review lần đầu — tránh hỏi ngay ở launch đầu tiên,
// chọn thời điểm tự nhiên hơn (người dùng đã quay lại app vài lần).
private const val MIN_OPENS_BEFORE_REVIEW = 3
private const val MIN_DAYS_BETWEEN_REVIEWS = 7L
private const val MILLIS_PER_DAY = 1000L * 60 * 60 * 24

//rateAppInApp(BuildConfig.DEBUG)
fun Activity.rateAppInApp(forceRateInApp: Boolean = false) {
    //import gradle app
//    implementation("com.google.android.play:review:2.0.2")
//    implementation("com.google.android.play:review-ktx:2.0.2")

    // Đã thử trong phiên này rồi thì bỏ qua (kể cả khi force, để không bật lại popup mỗi onResume).
    if (hasAttemptedReviewThisSession) return
    hasAttemptedReviewThisSession = true

    val sharedPreferences = getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
    val lastReviewTime = sharedPreferences.getLong("last_review_time", 0L)
    val currentTime = Calendar.getInstance().timeInMillis

    // Chống đổi giờ hệ thống: nếu đồng hồ bị lùi về quá khứ (currentTime < lastReviewTime),
    // coi như mốc cũ không hợp lệ và reset về hiện tại để không vô tình mở popup ngay.
    if (lastReviewTime > currentTime) {
        sharedPreferences.edit().putLong("last_review_time", currentTime).apply()
    }
    val safeLastReviewTime = sharedPreferences.getLong("last_review_time", currentTime)

    // Đếm số lần mở app (tăng 1 lần cho mỗi phiên).
    val openCount = sharedPreferences.getInt("app_open_count", 0) + 1
    sharedPreferences.edit().putInt("app_open_count", openCount).apply()

    val daysSinceLastReview = (currentTime - safeLastReviewTime) / MILLIS_PER_DAY
    val isFirstReview = safeLastReviewTime == 0L

    val shouldRequest = forceRateInApp ||
        (openCount >= MIN_OPENS_BEFORE_REVIEW &&
            (isFirstReview || daysSinceLastReview >= MIN_DAYS_BETWEEN_REVIEWS))

    if (!shouldRequest) return

    val reviewManager = ReviewManagerFactory.create(this)
    val request = reviewManager.requestReviewFlow()
    request.addOnCompleteListener { task ->
        if (task.isSuccessful) {
            val reviewInfo: ReviewInfo = task.result
            reviewManager.launchReviewFlow(this, reviewInfo)
            // Chỉ cập nhật mốc khi thực sự khởi chạy được luồng review.
            sharedPreferences.edit().putLong("last_review_time", currentTime).apply()
        }
    }
}
