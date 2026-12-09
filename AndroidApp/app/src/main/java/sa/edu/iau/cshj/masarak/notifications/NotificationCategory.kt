package sa.edu.iau.cshj.masarak.notifications

import java.util.Locale
import sa.edu.iau.cshj.masarak.R

/** Stable channel IDs: changing them would discard the user's channel choices. */
enum class NotificationCategory(val channelId: String, val label: Int, val description: Int) {
    TASKS("masarak_tasks", R.string.notification_category_tasks, R.string.notification_category_tasks_description),
    ATTENDANCE("masarak_attendance", R.string.notification_category_attendance, R.string.notification_category_attendance_description),
    EVALUATIONS("masarak_evaluations", R.string.notification_category_evaluations, R.string.notification_category_evaluations_description),
    LINKS("masarak_links", R.string.notification_category_links, R.string.notification_category_links_description),
    MESSAGES("masarak_messages", R.string.notification_category_messages, R.string.notification_category_messages_description),
    GENERAL("masarak_general", R.string.notification_category_general, R.string.notification_category_general_description)
}

enum class NotificationEvent(val category: NotificationCategory, val title: Int) {
    TASK_SUBMITTED(NotificationCategory.TASKS, R.string.notification_event_task_submitted),
    TASK_RESUBMITTED(NotificationCategory.TASKS, R.string.notification_event_task_resubmitted),
    TASK_APPROVED(NotificationCategory.TASKS, R.string.notification_event_task_approved),
    TASK_RETURNED(NotificationCategory.TASKS, R.string.notification_event_task_returned),
    TASK_REVIEWED(NotificationCategory.TASKS, R.string.notification_event_task_reviewed),
    TASK_RELEVANCE_REVIEWED(NotificationCategory.TASKS, R.string.notification_event_task_relevance_reviewed),
    ATTENDANCE_SUBMITTED(NotificationCategory.ATTENDANCE, R.string.notification_event_attendance_submitted),
    WEEK_CONFIRMED(NotificationCategory.ATTENDANCE, R.string.notification_event_week_confirmed),
    WEEKLY_EVALUATION_ADDED(NotificationCategory.EVALUATIONS, R.string.notification_event_weekly_evaluation_added),
    ACADEMIC_ALERT(NotificationCategory.EVALUATIONS, R.string.notification_event_academic_alert),
    LINK_REQUEST(NotificationCategory.LINKS, R.string.notification_event_link_request),
    LINK_ACCEPTED(NotificationCategory.LINKS, R.string.notification_event_link_accepted),
    LINK_REJECTED(NotificationCategory.LINKS, R.string.notification_event_link_rejected),
    NEW_MESSAGE(NotificationCategory.MESSAGES, R.string.notification_event_new_message),
    GENERAL(NotificationCategory.GENERAL, R.string.notification_event_general);

    companion object {
        fun from(raw: String): NotificationEvent {
            val key = raw.trim().uppercase(Locale.ROOT).replace(Regex("[ -]+"), "_")
            return when (key) {
                "RETURNED", "RETURNED_FOR_UPDATES", "TASK_RETURNED_FOR_UPDATES" -> TASK_RETURNED
                "NEEDS_REVIEW" -> TASK_SUBMITTED
                "WEEK_READY_TO_CONFIRM", "WEEK_SUBMITTED" -> ATTENDANCE_SUBMITTED
                "WEEKLY_EVALUATION", "EVALUATION_PUBLISHED" -> WEEKLY_EVALUATION_ADDED
                "RELEVANCE_ALERT" -> ACADEMIC_ALERT
                "LINKING_REQUEST" -> LINK_REQUEST
                "MESSAGE_RECEIVED" -> NEW_MESSAGE
                else -> entries.firstOrNull { it.name == key } ?: GENERAL
            }
        }
    }
}


