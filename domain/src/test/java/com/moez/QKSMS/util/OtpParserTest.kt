package dev.octoshrimpy.quik.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpParserTest {
    @Test fun russian() = assertEquals("483920", OtpParser.find("Код: 483920. Никому его не сообщайте"))
    @Test fun codeBeforeWord() = assertEquals("7391", OtpParser.find("7391 - ваш код подтверждения"))
    @Test fun google() = assertEquals("123456", OtpParser.find("G-123456 is your Google verification code."))
    @Test fun split() = assertEquals("902114", OtpParser.find("Your code is 902-114"))
    @Test fun letters() = assertEquals("A1B2C3", OtpParser.find("Your login code: A1B2C3"))
    @Test fun skipsAmount() =
        assertEquals("5521", OtpParser.find("Покупка 12000 руб. Пароль: 5521. Карта *4411"))
    @Test fun skipsMaskedCard() = assertNull(OtpParser.find("Введите пин для карты *4411"))
    @Test fun plainText() = assertNull(OtpParser.find("Встретимся в 1830 у метро"))
    @Test fun phoneNumber() = assertNull(OtpParser.find("Забыли пароль? Звоните +78005553535"))
}
