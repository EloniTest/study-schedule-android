package com.studyschedule.app.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

val ISO_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
val SHORT_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
val RU_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun String.toLocalDateOrNull(): LocalDate? =
    try {
        LocalDate.parse(this, ISO_DATE_FORMAT)
    } catch (_: DateTimeParseException) {
        null
    }

fun String.toLocalTimeOrNull(): LocalTime? =
    try {
        LocalTime.parse(this, SHORT_TIME_FORMAT)
    } catch (_: DateTimeParseException) {
        null
    }

fun LocalDate.toIsoString(): String = format(ISO_DATE_FORMAT)

fun LocalTime.toShortString(): String = format(SHORT_TIME_FORMAT)

