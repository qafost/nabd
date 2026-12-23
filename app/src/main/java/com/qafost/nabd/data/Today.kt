package com.qafost.nabd.data

import java.util.Calendar

data class RingTask(
    val key: String,
    val title: String,
    val detail: String,
    val fraction: Float,
)

data class RingState(
    val percent: Float,
    val tasks: List<RingTask>,
    val streak: Int,
    val best: Int,
    val pagesPerDay: Int,
    val pagesDoneToday: Int,
    val pagesLeftToday: Int,
)

/**
 * «حلقة اليوم»: five daily tasks — the five prayers, the Quran wird, morning and evening adhkar,
 * the tasbih and a dua. Everything is read from what the rest of the app already recorded today.
 */
fun computeRing(
    prefs: Prefs,
    day: String,
    items: List<Dhikr>,
    prayer: PrayerDay?,
): RingState {
    prefs.rollDay(day)
    val calendar = Calendar.getInstance()
    val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

    val prayers = prayer?.times?.filter { it.key != "sunrise" }.orEmpty()
    val prayersDone = prayers.count { p ->
        val parts = p.time.split(":")
        parts[0].toInt() * 60 + parts[1].toInt() <= nowMinutes
    }
    val prayersFraction = if (prayers.isEmpty()) 0f else prayersDone.toFloat() / prayers.size

    fun adhkarPart(period: String): Float {
        if (items.isEmpty()) return 0f
        val counts = prefs.adhkarCounts(day, period)
        val total = items.sumOf { it.repeat }
        val done = items.indices.sumOf { i -> counts.getOrElse(i) { 0 }.coerceAtMost(items[i].repeat) }
        return if (total == 0) 0f else done.toFloat() / total
    }

    val morning = adhkarPart("morning")
    val evening = adhkarPart("evening")
    val adhkarDone = (morning + evening) / 2f

    val wirdDays = prefs.wirdDays.coerceAtLeast(1)
    val pagesPerDay = (604 + wirdDays - 1) / wirdDays
    val pagesDone = prefs.quranPagesToday
    val quranFraction = (pagesDone.toFloat() / pagesPerDay).coerceIn(0f, 1f)

    val tasbihFraction = (prefs.tasbihToday.toFloat() / 33f).coerceIn(0f, 1f)
    val duaFraction = if (prefs.duaToday) 1f else 0f

    val tasks = listOf(
        RingTask("prayers", "الصلوات الخمس", "$prayersDone من ${prayers.size.coerceAtLeast(5)}", prayersFraction),
        RingTask("quran", "ورد القرآن", "${minOf(pagesDone, pagesPerDay)} من $pagesPerDay صفحة", quranFraction),
        RingTask("adhkar", "أذكار الصباح والمساء", "${(morning * 100).toInt()}% صباح · ${(evening * 100).toInt()}% مساء", adhkarDone),
        RingTask("tasbih", "السبحة", "${prefs.tasbihToday} من 33", tasbihFraction),
        RingTask("dua", "دعاء", if (prefs.duaToday) "تم" else "لم يتم بعد", duaFraction),
    )

    val percent = (prayersFraction + quranFraction + adhkarDone + tasbihFraction + duaFraction) / 5f
    if (percent >= 0.999f) prefs.completeDay(day)

    return RingState(
        percent = percent,
        tasks = tasks,
        streak = prefs.streak,
        best = prefs.bestStreak,
        pagesPerDay = pagesPerDay,
        pagesDoneToday = pagesDone,
        pagesLeftToday = (pagesPerDay - pagesDone).coerceAtLeast(0),
    )
}
