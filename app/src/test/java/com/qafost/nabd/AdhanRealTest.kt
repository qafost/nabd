package com.qafost.nabd

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.notify.AdhanService
import com.qafost.nabd.notify.PrayerAlarms
import com.qafost.nabd.notify.PrayerReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * The athan has to be real, not drawn: an alarm that Android will actually fire, a receiver the
 * system can reach, a foreground service that plays the bundled adhan, and a stop that stops.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AdhanRealTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun inMinutes(minutes: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.MINUTE, minutes)
        return "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    private fun day(vararg times: PrayerTime) =
        PrayerDay(times.toList(), "١٤ رجب ١٤٤٨", "Cairo", 30.0444, 31.2357)

    @Test
    fun theManifestCanReachTheAlarmMachinery() {
        val pm = context.packageManager
        // a manifest-less receiver never receives a broadcast on modern Android
        assertNotNull(
            pm.getReceiverInfo(android.content.ComponentName(context, PrayerReceiver::class.java), PackageManager.GET_META_DATA),
        )
        assertNotNull(
            pm.getServiceInfo(android.content.ComponentName(context, AdhanService::class.java), PackageManager.GET_META_DATA),
        )
        assertNotNull(
            pm.getReceiverInfo(android.content.ComponentName(context, com.qafost.nabd.notify.BootReceiver::class.java), PackageManager.GET_META_DATA),
        )
    }

    /** الوقت اللي بيتسلّح هو المحسوب دلوقتي (النهارده أو بكره)، مش النص اللي جاي من الشبكة. */
    private fun freshMillis(key: String): List<Long> {
        val prefs = com.qafost.nabd.data.Prefs(context)
        val now = Calendar.getInstance()
        return (0..1).mapNotNull { offset ->
            val time = PrayerAlarms.computeTimes(context, prefs, offset)[key] ?: return@mapNotNull null
            PrayerAlarms.atMillis(now, time, offset)
        }
    }

    @Test
    fun aPrayerTimeBecomesAnAlarmAtTheFreshlyCalculatedMoment() {
        val manager = context.getSystemService(AlarmManager::class.java)
        PrayerAlarms.schedule(context, day(PrayerTime("fajr", "الفجر", inMinutes(90), true)), setOf("fajr"), preAlert = false)
        val alarms = Shadows.shadowOf(manager).scheduledAlarms
        assertTrue("expected at least one alarm, got ${alarms.size}", alarms.isNotEmpty())
        val expected = freshMillis("fajr")
        assertTrue(
            "fajr must sit on its calculated time $expected, got ${alarms.map { it.triggerAtTime }}",
            alarms.any { alarm -> expected.any { kotlin.math.abs(alarm.triggerAtTime - it) < 1000 } },
        )
    }

    @Test
    fun aStaleTimeFromTheNetworkIsIgnored() {
        val manager = context.getSystemService(AlarmManager::class.java)
        // 03:26 مش وقت فجر القاهرة — لو اتسلّح يبقى التسليح لسه على النص القديم
        PrayerAlarms.schedule(context, day(PrayerTime("fajr", "الفجر", "03:26", true)), setOf("fajr"), preAlert = false)
        val stale = PrayerAlarms.atMillis(Calendar.getInstance(), "03:26", 0)
        val alarms = Shadows.shadowOf(manager).scheduledAlarms
        assertTrue(
            "no alarm may sit on the stale 03:26",
            alarms.none { kotlin.math.abs(it.triggerAtTime - stale) < 1000 },
        )
        assertTrue("but fajr still gets an alarm", alarms.isNotEmpty())
    }

    @Test
    fun everyPrayerAlsoGetsTheFiveMinuteWarning() {
        val manager = context.getSystemService(AlarmManager::class.java)
        PrayerAlarms.schedule(context, day(PrayerTime("fajr", "الفجر", inMinutes(90), true)), setOf("fajr"), preAlert = true)
        val expected = freshMillis("fajr").map { it - PrayerAlarms.PRE_MS }
        assertTrue(
            "the warning should sit five minutes before the calculated fajr",
            Shadows.shadowOf(manager).scheduledAlarms.any { alarm -> expected.any { kotlin.math.abs(alarm.triggerAtTime - it) < 1000 } },
        )
    }

    @Test
    fun theReceiverStartsTheAdhanServiceAtPrayerTime() {
        val intent = Intent(context, PrayerReceiver::class.java).apply {
            putExtra("key", "fajr")
            putExtra("name", "الفجر")
            putExtra("time", inMinutes(1))
            putExtra("kind", PrayerAlarms.KIND_ADHAN)
        }
        PrayerReceiver().onReceive(context, intent)
        val started = Shadows.shadowOf(context as android.app.Application).nextStartedService
        assertNotNull("the prayer receiver must start the adhan service", started)
        assertEquals(AdhanService::class.java.name, started?.component?.className)
    }

    @Test
    fun stopStopsAndDoesNotStartAForegroundPlayer() {
        val service = Robolectric.buildService(AdhanService::class.java).create().get()
        val result = service.onStartCommand(
            Intent().setAction(AdhanService.ACTION_STOP),
            0,
            1,
        )
        assertEquals(android.app.Service.START_NOT_STICKY, result)
        assertNull(
            "a stop must not bring up the playing notification",
            Shadows.shadowOf(service).lastForegroundNotification,
        )
    }

    @Test
    fun offMeansNotificationOnly() {
        // adhanSound = "off" is the user turning the sound off; the receiver must not start the service then
        val prefs = com.qafost.nabd.data.Prefs(context)
        prefs.adhanSound = "off"
        val intent = Intent(context, PrayerReceiver::class.java).apply {
            putExtra("key", "dhuhr")
            putExtra("name", "الظهر")
            putExtra("time", inMinutes(1))
            putExtra("kind", PrayerAlarms.KIND_ADHAN)
        }
        PrayerReceiver().onReceive(context, intent)
        assertNull(Shadows.shadowOf(context as android.app.Application).nextStartedService)
        assertEquals("off", com.qafost.nabd.data.Prefs(context).adhanSound)
    }
}
