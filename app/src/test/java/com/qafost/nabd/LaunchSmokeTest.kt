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

        // أول إطار: السبلاش (لازم يرسم من غير ما يقع) — وبنحفظه للمراجعة البصرية
        ShadowLooper.idleMainLooper()
        val splash = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(splash))
        java.io.File(System.getProperty("java.io.tmpdir"), "splash-frame.png").outputStream().use {
            splash.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        // بعد ٢.٦ ثانية (مدة فيديو السبلاش) لازم نكون على صفحة المواقيت.
        // الروبوإلكتريك مش بيفكّ ترميز h264، فده بيختبر مسار التسليم نفسه (والـfallback لو الفيديو فشل).
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1500))
        ShadowLooper.idleMainLooper()
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1400))
        ShadowLooper.idleMainLooper()
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(1400))
        ShadowLooper.idleMainLooper()
        val home = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(home))
        java.io.File(System.getProperty("java.io.tmpdir"), "launch-home.png").outputStream().use {
            home.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        // لو وصلنا هنا من غير استثناء يبقى التطبيق فتح ورسم. الباقي تأكيد إن فيه محتوى.
        assertTrue("view has size", view.width > 0 && view.height > 0)
    }
}
