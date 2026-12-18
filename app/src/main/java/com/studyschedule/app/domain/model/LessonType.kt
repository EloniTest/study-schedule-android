package com.studyschedule.app.domain.model

/**
 * Виды занятия, доступные для новой или изменяемой пары.
 *
 * Значение хранится строкой: в уже опубликованных расписаниях могут
 * встречаться прежние свободно введённые значения, которые нельзя
 * переписывать без согласия редактора.
 */
object LessonType {
    const val LECTURE = "Лекция"
    const val PRACTICE = "Практика"

    val choices: List<String> = listOf(LECTURE, PRACTICE)
}
