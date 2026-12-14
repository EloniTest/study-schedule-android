package com.studyschedule.app.domain

import java.time.Instant

data class NotificationSettings(
    val enabled: Boolean = true,
    val pairLeadMinutes: Int = 15,
    val assessmentLeadHours: Int = 3,
    val practiceLeadDays: Int = 2,
    val practiceReminderTime: String = "00:00",
)

enum class NotificationKind {
    PAIR_START,
    PAIR_END,
    ASSESSMENT,
    PRACTICE,
}

data class NotificationTrigger(
    val id: String,
    val entryId: String,
    val kind: NotificationKind,
    val at: Instant,
    val title: String,
    val body: String,
)

