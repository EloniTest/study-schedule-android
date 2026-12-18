package com.studyschedule.app.ui.common

import com.studyschedule.app.data.remote.ApiException
import com.studyschedule.app.domain.UserFacingException

private const val NETWORK_MESSAGE =
    "Нет подключения к интернету. Проверьте сеть и повторите попытку."
private const val SERVER_MESSAGE =
    "Сервис временно недоступен. Попробуйте ещё раз чуть позже."
private const val RATE_LIMIT_MESSAGE =
    "Слишком много попыток. Подождите немного и попробуйте снова."

/**
 * Тексты, которые сервер уже формулирует для пользователя. Произвольный
 * `message` ответа не выводится: только значения из этого списка.
 */
private val safeServerMessages = mapOf(
    "Такой логин уже занят" to "Такой логин уже занят. Придумайте другой.",
    "Логин: 3–32 символа, латиница, цифры, точка, дефис и подчёркивание" to
        "Логин должен содержать от 3 до 32 символов: латинские буквы, цифры, точку, дефис или подчёркивание.",
    "Пароль должен быть не короче 6 символов" to "Пароль должен быть не короче 6 символов.",
    "Действие доступно только владельцу" to "Это действие доступно только владельцу.",
    "Нельзя удалить самого себя" to "Нельзя удалить собственную учётную запись.",
    "Администратор не найден" to "Администратор не найден. Возможно, он уже удалён. Обновите список.",
    "Нельзя опубликовать расписание без даты начала семестра" to
        "Сначала укажите дату начала семестра, затем опубликуйте расписание.",
    "Черновик уже изменился. Обновите его и попробуйте снова." to
        "Расписание уже изменилось на другом устройстве. Обновите его и повторите действие.",
    "Черновик не найден" to "Черновик не найден. Обновите расписание и попробуйте снова.",
    "Пароль изменён, но не сохранён в хранилище: попробуйте сбросить его владельцем" to
        "Пароль изменён, но сохранить его для просмотра не удалось. Попробуйте сменить пароль ещё раз.",
    "Пароль изменён, но не сохранён в хранилище: сбросьте его ещё раз" to
        "Пароль изменён, но сохранить его для просмотра не удалось. Попробуйте сменить пароль ещё раз.",
)

/**
 * Преобразует любую ошибку операции в понятный пользователю текст.
 * Технические подробности исключений и ответов сервера не выводятся.
 */
fun Throwable.toUserMessage(fallback: String): String = when (this) {
    is UserFacingException -> message ?: fallback
    is ApiException -> safeServerMessages[serverMessage]
        ?: when (statusCode) {
            429 -> RATE_LIMIT_MESSAGE
            in 500..599 -> SERVER_MESSAGE
            else -> fallback
        }
    else -> when {
        hasNetworkCause() -> NETWORK_MESSAGE
        else -> fallback
    }
}

private fun Throwable.hasNetworkCause(): Boolean =
    generateSequence(this) { it.cause }
        .mapNotNull { it::class.simpleName }
        .any {
            it == "UnknownHostException" ||
                it == "ConnectException" ||
                it == "NoRouteToHostException" ||
                it == "UnresolvedAddressException" ||
                it == "SocketTimeoutException" ||
                it == "ConnectTimeoutException" ||
                it == "HttpRequestTimeoutException"
        }
