package app.daylo.feature.prayer.domain.rules

import app.daylo.feature.prayer.api.PrayerDaySummary
import app.daylo.feature.prayer.api.PrayerName
import app.daylo.feature.prayer.domain.model.AdhkarCollection
import app.daylo.feature.prayer.domain.model.AdhkarDayProgress
import kotlinx.datetime.LocalTime

data class AdhkarAvailability(
    val visibleCollections: List<AdhkarCollection>,
    val pendingPostPrayer: PrayerName?,
    val recommended: AdhkarCollection?,
)

/**
 * Pure domain rule deciding which Adhkar decks are due right now:
 * - Morning, Evening, and Sleep stay visible only until completed for the day.
 * - Post-Prayer reappears automatically after each obligatory prayer (either when marked prayed
 *   or once its time has passed) and hides again once completed for that specific prayer.
 */
object AdhkarScheduler {
    private const val POST_PRAYER_PRIORITY_MINUTES = 60

    fun evaluate(
        summary: PrayerDaySummary,
        nowTime: LocalTime,
        progress: AdhkarDayProgress,
        focusedPostPrayer: PrayerName? = null,
    ): AdhkarAvailability {
        val obligatorySlots = summary.slots.filter { it.prayer.isObligatory }
        val pendingPostPrayer = when {
            focusedPostPrayer != null &&
                focusedPostPrayer.isObligatory &&
                focusedPostPrayer !in progress.completedPostPrayers -> focusedPostPrayer
            else -> obligatorySlots
                .filter { (it.prayed || it.time <= nowTime) && it.prayer !in progress.completedPostPrayers }
                .lastOrNull()
                ?.prayer
        }

        val visible = buildList {
            if (pendingPostPrayer != null) add(AdhkarCollection.PostPrayer)
            if (!progress.morningDone) add(AdhkarCollection.Morning)
            if (!progress.eveningDone) add(AdhkarCollection.Evening)
            if (!progress.sleepDone) add(AdhkarCollection.Sleep)
        }

        val recommended = pickRecommended(
            summary = summary,
            nowTime = nowTime,
            visible = visible,
            pendingPostPrayer = pendingPostPrayer,
            focusedPostPrayer = focusedPostPrayer,
        )

        return AdhkarAvailability(
            visibleCollections = visible,
            pendingPostPrayer = pendingPostPrayer,
            recommended = recommended,
        )
    }

    private fun pickRecommended(
        summary: PrayerDaySummary,
        nowTime: LocalTime,
        visible: List<AdhkarCollection>,
        pendingPostPrayer: PrayerName?,
        focusedPostPrayer: PrayerName?,
    ): AdhkarCollection? {
        if (visible.isEmpty()) return null
        if (focusedPostPrayer != null && AdhkarCollection.PostPrayer in visible) {
            return AdhkarCollection.PostPrayer
        }
        if (pendingPostPrayer != null && AdhkarCollection.PostPrayer in visible) {
            val slot = summary.slots.firstOrNull { it.prayer == pendingPostPrayer }
            val recentlyEntered = slot != null && minutesBetween(slot.time, nowTime) in 0..POST_PRAYER_PRIORITY_MINUTES
            if (slot?.prayed == true || recentlyEntered) {
                return AdhkarCollection.PostPrayer
            }
        }
        val asrTime = summary.slots.firstOrNull { it.prayer == PrayerName.Asr }?.time
        val ishaTime = summary.slots.firstOrNull { it.prayer == PrayerName.Isha }?.time
        return when {
            asrTime != null && nowTime < asrTime && AdhkarCollection.Morning in visible -> AdhkarCollection.Morning
            asrTime != null && nowTime >= asrTime && AdhkarCollection.Evening in visible -> AdhkarCollection.Evening
            ishaTime != null && nowTime >= ishaTime && AdhkarCollection.Sleep in visible -> AdhkarCollection.Sleep
            else -> visible.first()
        }
    }

    private fun minutesBetween(from: LocalTime, to: LocalTime): Int =
        (to.toSecondOfDay() - from.toSecondOfDay()) / 60
}
