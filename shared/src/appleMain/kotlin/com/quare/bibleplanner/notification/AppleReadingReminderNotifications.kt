package com.quare.bibleplanner.notification

import bibleplanner.shared.generated.strings.BundledStrings
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.SnoozedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitEra
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Why: one pending notification for each date, whose id carries the date, so planning it again replaces it, and so
 * does putting it off.
 */
internal class AppleReadingReminderNotifications : PlannedReadingNotifications {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val plannedUnits = NSCalendarUnitEra or
        NSCalendarUnitYear or
        NSCalendarUnitMonth or
        NSCalendarUnitDay

    override suspend fun replacePlanned(
        reminders: List<PlannedReadingReminderModel>,
        snoozed: SnoozedReadingReminderModel?,
        time: LocalTime,
        language: Language,
    ) {
        val requests = reminders.map { planned ->
            createRequest(
                reminder = planned.reminder,
                dateTime = planned.date.atTime(time),
                language = language,
            )
        } + listOfNotNull(
            snoozed?.let { putOff ->
                createRequest(
                    reminder = putOff.reminder,
                    dateTime = putOff.until,
                    language = language,
                )
            },
        )
        val plannedIds = requests.map { request -> request.identifier }.toSet()
        val leftoverIds = fetchPendingIds().filter { id -> isReadingReminder(id) && id !in plannedIds }
        center.removePendingNotificationRequestsWithIdentifiers(leftoverIds)
        if (requests.isEmpty()) return
        registerActions(language)
        // Why: up to 61 requests, each a round trip to the system, so they go together instead of one after another.
        coroutineScope {
            requests.map { request -> async { addRequest(request) } }.awaitAll()
        }
    }

    override suspend fun dismissShownExcept(dates: Set<LocalDate>) {
        val keptIds = dates.map(::getNotificationId).toSet()
        val readIds = fetchShownIds().filter { id -> isReadingReminder(id) && id !in keptIds }
        center.removeDeliveredNotificationsWithIdentifiers(readIds)
    }

    private fun createRequest(
        reminder: ReadingReminderModel,
        dateTime: LocalDateTime,
        language: Language,
    ): UNNotificationRequest {
        val content = UNMutableNotificationContent().apply {
            setTitle(reminder.message.getTitle(language))
            setBody(
                BundledStrings.notification_reading_reminder_text.get(
                    language = language,
                    arguments = arrayOf(
                        reminder.passages.toReadingLabel(language),
                        reminder.dayIndex,
                        reminder.totalDays,
                    ),
                ),
            )
            setSound(UNNotificationSound.defaultSound)
            setCategoryIdentifier(CATEGORY_ID)
            setUserInfo(reminder.location.toUserInfo())
        }
        return UNNotificationRequest.requestWithIdentifier(
            getNotificationId(dateTime.date),
            content,
            UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = createComponents(dateTime),
                repeats = false,
            ),
        )
    }

    private fun ReadingReminderMessage.getTitle(language: Language): String = when (this) {
        ReadingReminderMessage.Today -> BundledStrings.notification_reading_reminder_title.get(language)

        is ReadingReminderMessage.KeepStreak -> BundledStrings.notification_reading_reminder_title_streak.get(
            language = language,
            arguments = arrayOf(days),
        )

        ReadingReminderMessage.CatchUp -> BundledStrings.notification_reading_reminder_title_catch_up.get(language)

        ReadingReminderMessage.ComeBack -> BundledStrings.notification_reading_reminder_title_come_back.get(language)
    }

    /*
     * Why: with no calendar and no time zone the hour is the one of wherever the device is, so a trip needs no planning
     * again: a calendar set here would keep the time zone it was made in. The device then reads the date in its own
     * calendar (Buddhist, Japanese), so the date is written in that one. It is converted at noon, an hour no change of
     * the clocks skips, so the chosen hour is kept as it is.
     */
    private fun createComponents(dateTime: LocalDateTime): NSDateComponents {
        val date = dateTime.date
        val gregorianComponents = NSDateComponents().apply {
            year = date.year.toLong()
            month = date.month.number.toLong()
            day = date.day.toLong()
            hour = NOON_HOUR
        }
        val plannedDate = checkNotNull(
            NSCalendar
                .calendarWithIdentifier(NSCalendarIdentifierGregorian)
                ?.dateFromComponents(gregorianComponents),
        ) { "No date for $date" }
        return NSCalendar.currentCalendar
            .components(
                unitFlags = plannedUnits,
                fromDate = plannedDate,
            ).apply {
                hour = dateTime.hour.toLong()
                minute = dateTime.minute.toLong()
                second = dateTime.second.toLong()
            }
    }

    private suspend fun addRequest(request: UNNotificationRequest) {
        suspendCancellableCoroutine { continuation ->
            center.addNotificationRequest(request) { error ->
                if (error == null) {
                    continuation.resume(Unit)
                } else {
                    continuation.resumeWithException(IllegalStateException(error.localizedDescription))
                }
            }
        }
    }

    // Why: the app has no other category, and setting one replaces the titles of the language before.
    private fun registerActions(language: Language) {
        val markRead = UNNotificationAction.actionWithIdentifier(
            identifier = ACTION_MARK_READ,
            title = BundledStrings.notification_reading_reminder_mark_read.get(language),
            options = UNNotificationActionOptionNone,
        )
        val readNow = UNNotificationAction.actionWithIdentifier(
            identifier = ACTION_READ_NOW,
            title = BundledStrings.notification_reading_reminder_read_now.get(language),
            options = UNNotificationActionOptionForeground,
        )
        val snooze = UNNotificationAction.actionWithIdentifier(
            identifier = ACTION_SNOOZE,
            title = BundledStrings.notification_reading_reminder_snooze.get(language),
            options = UNNotificationActionOptionNone,
        )
        val category = UNNotificationCategory.categoryWithIdentifier(
            identifier = CATEGORY_ID,
            actions = listOf(markRead, readNow, snooze),
            intentIdentifiers = emptyList<String>(),
            options = UNNotificationCategoryOptionNone,
        )
        center.setNotificationCategories(setOf(category))
    }

    private suspend fun fetchPendingIds(): List<String> = suspendCancellableCoroutine { continuation ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            continuation.resume(requests.orEmpty().filterIsInstance<UNNotificationRequest>().map { it.identifier })
        }
    }

    private suspend fun fetchShownIds(): List<String> = suspendCancellableCoroutine { continuation ->
        center.getDeliveredNotificationsWithCompletionHandler { notifications ->
            continuation.resume(
                notifications.orEmpty().filterIsInstance<UNNotification>().map { it.request.identifier },
            )
        }
    }

    companion object {
        const val ACTION_MARK_READ = "reading_reminder_mark_read"
        const val ACTION_READ_NOW = "reading_reminder_read_now"
        const val ACTION_SNOOZE = "reading_reminder_snooze"
        private const val CATEGORY_ID = "reading_reminder"
        private const val NOON_HOUR = 12L
        private const val ID_PREFIX = "reading_reminder_"

        fun isReadingReminder(notificationId: String): Boolean = notificationId.startsWith(ID_PREFIX)

        private fun getNotificationId(date: LocalDate): String = "$ID_PREFIX$date"
    }
}
