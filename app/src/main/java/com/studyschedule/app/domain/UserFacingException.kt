package com.studyschedule.app.domain

/**
 * Ошибка, текст которой уже написан для пользователя и не содержит
 * технических подробностей. Интерфейс показывает её как есть.
 */
open class UserFacingException(message: String) : Exception(message)
