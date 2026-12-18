package com.studyschedule.app.ui.common

import com.studyschedule.app.data.remote.ApiException
import com.studyschedule.app.data.remote.DraftConflictException
import com.studyschedule.app.domain.UserFacingException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserMessagesTest {
    @Test
    fun serverTechnicalMessageIsReplacedWithFallback() {
        val message = ApiException(400, "duplicate key value violates unique constraint")
            .toUserMessage("Не удалось войти. Проверьте логин и пароль.")

        assertEquals("Не удалось войти. Проверьте логин и пароль.", message)
        assertFalse(message.contains("constraint"))
    }

    @Test
    fun internalServerErrorDoesNotRevealResponseBody() {
        val message = ApiException(500, "relation admin_password_vault does not exist")
            .toUserMessage("Не удалось сохранить.")

        assertTrue(message.contains("Сервис временно недоступен"))
        assertFalse(message.contains("relation"))
    }

    @Test
    fun knownFriendlyServerMessageIsKeptInUserFacingForm() {
        val message = ApiException(409, "Такой логин уже занят")
            .toUserMessage("Не удалось создать администратора.")

        assertTrue(message.contains("Такой логин уже занят"))
        assertTrue(message.contains("Придумайте другой"))
    }

    @Test
    fun friendlyRepositoryExceptionIsShownAsWritten() {
        val message = UserFacingException("Пароль должен быть не короче 6 символов.")
            .toUserMessage("Не удалось сохранить.")

        assertEquals("Пароль должен быть не короче 6 символов.", message)
    }

    @Test
    fun draftConflictExplainsWhatToDo() {
        val message = DraftConflictException()
            .toUserMessage("Не удалось сохранить.")

        assertTrue(message.contains("уже изменилось"))
        assertTrue(message.contains("Закройте форму"))
    }

    @Test
    fun networkFailureHasUnderstandableText() {
        val message = UnknownHostException("api.example.invalid")
            .toUserMessage("Не удалось загрузить.")

        assertTrue(message.contains("Нет подключения к интернету"))
        assertFalse(message.contains("api.example.invalid"))
    }

    @Test
    fun unknownExceptionNeverDisplaysItsTechnicalMessage() {
        val message = IllegalStateException("SQLiteDatabaseLockedException")
            .toUserMessage("Не удалось сохранить. Попробуйте ещё раз.")

        assertEquals("Не удалось сохранить. Попробуйте ещё раз.", message)
    }
}
