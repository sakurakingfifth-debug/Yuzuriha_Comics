package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorUtilsTest {
    @Test
    fun localizesTooManyRequests() {
        assertEquals("请求过于频繁，请稍后再试", friendlyLoginError("too many requests"))
        assertEquals("请求过于频繁，请稍后再试", friendlyLoginError("Too Many Requests"))
    }

    @Test
    fun localizesExistingEmailMessage() {
        assertEquals("用户名已存在", friendlyLoginError("email is already exist"))
    }

    @Test
    fun keepsOtherMessages() {
        assertEquals("账号或密码错误", friendlyLoginError("账号或密码错误"))
    }

    @Test
    fun fallsBackForBlankMessages() {
        assertEquals("登录失败", friendlyLoginError(null))
        assertEquals("登录失败", friendlyLoginError("   "))
    }
}
