package com.example.feature.reminders

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** STANDARD preserves existing notification-channel settings, even after an upgrade. */
enum class ReminderStyle { STANDARD, PROMINENT, QUIET }

enum class ReminderTarget { MORNING, EVENING, SALAWAT, DUA, PRAYER, ADHAN_DUA }

data class ReminderMessage(
    val title: String,
    val body: String,
    val target: ReminderTarget,
    val duaId: Long? = null
)

object ReminderPolicy {
    fun activeCount(configs: List<AzkarReminderConfig>, day: LocalDate, allowed: Boolean,
                    blocked: Set<ReminderStyle>): Int {
        if (!allowed) return 0
        return configs.count { it.enabled && it.pausedDay != day.toEpochDay() && it.style !in blocked }
    }

    // These IDs are from the verified local edition. Keep the text and the tap target together.
    private val duas = listOf(
        22201L to "خير الدنيا والآخرة · البقرة ٢٠١",
        23008L to "الثبات على الهدى · آل عمران ٨",
        34041L to "المغفرة للوالدين والمؤمنين · إبراهيم ٤١",
        40114L to "طلب الزيادة في العلم · طه ١١٤",
        45074L to "صلاح الأهل والذرية · الفرقان ٧٤",
        43118L to "طلب المغفرة والرحمة · المؤمنون ١١٨",
        34040L to "الدعاء بإقامة الصلاة · إبراهيم ٤٠"
    )
    fun validDua(id: Long) = duas.any { it.first == id }

    fun message(kind: AzkarReminderKind, day: LocalDate, remaining: Int? = null): ReminderMessage {
        val original = ReminderContent.forKind(kind, day.toEpochDay().toInt())
        val count = remaining?.takeIf { it > 0 }?.let { "المتبقي من وردك اليوم · $it" }
        return when (kind) {
            AzkarReminderKind.MORNING -> ReminderMessage(original.title, count ?: original.text, ReminderTarget.MORNING)
            AzkarReminderKind.EVENING -> ReminderMessage(original.title, count ?: original.text, ReminderTarget.EVENING)
            AzkarReminderKind.SALAWAT -> ReminderMessage(original.title, original.text, ReminderTarget.SALAWAT)
            AzkarReminderKind.DUA -> {
                val (id, description) = duas[Math.floorMod(day.toEpochDay().toInt(), duas.size)]
                ReminderMessage("دعاء اليوم", "$description\n${original.text}", ReminderTarget.DUA, id)
            }
        }
    }

    fun next(config: AzkarReminderConfig, now: Instant, zone: ZoneId): Instant? {
        if (!config.enabled) return null
        val today = now.atZone(zone).toLocalDate()
        fun at(day: LocalDate): Instant {
            val local = day.atTime(config.hour, config.minute)
            // Use the first valid instant in a spring gap, and the first occurrence in an overlap.
            val transition = zone.rules.getTransition(local)
            return if (transition?.isGap == true) transition.instant else local.atZone(zone).toInstant()
        }
        val candidate = at(today)
        return if (candidate > now && config.pausedDay != today.toEpochDay()) candidate
        else at(today.plusDays(1))
    }

    fun eligible(config: AzkarReminderConfig, now: Instant, scheduledAt: Long, zone: ZoneId): Boolean {
        val day = now.atZone(zone).toLocalDate()
        if (!config.enabled || config.pausedDay == day.toEpochDay()) return false
        if (scheduledAt == 0L) return true // An explicit one-shot request without a schedule.
        val target = Instant.ofEpochMilli(scheduledAt)
        return target.atZone(zone).toLocalDate() == day &&
            now.toEpochMilli() - scheduledAt in 0L..90L * 60_000 &&
            config.lastEvent != scheduledAt
    }
}

object ReminderContent {
    data class Message(val title: String, val text: String)

    private val salawat = listOf(
        "«مَن صلّى عليَّ صلاةً صلّى الله عليه بها عشرًا» — رواه مسلم",
        "«البخيلُ مَن ذُكِرتُ عنده فلم يُصلِّ عليَّ» — رواه الترمذي وقال: حسن صحيح",
        "اللهم صلِّ وسلِّم وبارك على نبينا محمد وعلى آله وصحبه أجمعين"
    )
    private val dua = listOf(
        "«الدعاء هو العبادة» — رواه أبو داود والترمذي. ادعُ الله الآن بما تحب.",
        "«ليس شيءٌ أكرمَ على الله من الدعاء» — رواه الترمذي وابن ماجه",
        "﴿وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ﴾ — غافر: ٦٠"
    )

    fun forKind(kind: AzkarReminderKind, dayIndex: Int): Message = when (kind) {
        AzkarReminderKind.MORNING -> Message("أذكار الصباح", "ابدأ صباحك بذكر الله")
        AzkarReminderKind.EVENING -> Message("أذكار المساء", "اختم مساءك بذكر الله")
        AzkarReminderKind.SALAWAT -> Message("الصلاة على النبي ﷺ", salawat[Math.floorMod(dayIndex, salawat.size)])
        AzkarReminderKind.DUA -> Message("لحظة دعاء", dua[Math.floorMod(dayIndex, dua.size)])
    }
}
