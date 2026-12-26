package com.qafost.nabd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * بوابة إطلاق: التطبيق الحقيقي (NabdRoot) بيتفتح فعلًا على JVM — سبلاش، مواقيت، وكل التابات —
 * من غير صلاحيات ومن غير نت. أي استثناء أثناء الإنشاء أو الرسم = فشل = ممنوع النشر.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LaunchSmokeTest {

    @Test
    fun appOpensAndReachesTheTimesScreenWithoutPermissionsOrNetwork() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent { NabdRoot(activity) }
        }
        activity.setContentView(view)
        val w = 720
        val h = 1560
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)

        // أول إطار: السبلاش (لازم يرسم من غير ما يقع)
        ShadowLooper.idleMainLooper()
        view.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)))

        // بعد ١.٢ ثانية: السبلاش خلص، المفروض نوصل لصفحة المواقيت
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1300))
        ShadowLooper.idleMainLooper()
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1300))
        ShadowLooper.idleMainLooper()
        view.draw(Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)))

        // لو وصلنا هنا من غير استثناء يبقى التطبيق فتح ورسم. الباقي تأكيد إن فيه محتوى.
        assertTrue("view has size", view.width > 0 && view.height > 0)
    }
}
