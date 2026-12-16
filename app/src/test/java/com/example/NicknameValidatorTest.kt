package com.example

import com.example.data.validation.NicknameValidationResult
import com.example.data.validation.NicknameValidator
import org.junit.Assert.assertTrue
import org.junit.Test

class NicknameValidatorTest {

    @Test
    fun validNicknamesPass() {
        assertTrue(NicknameValidator.validate("ReiDama") is NicknameValidationResult.Valid)
        assertTrue(NicknameValidator.validate("Lucas_BR99") is NicknameValidationResult.Valid)
        assertTrue(NicknameValidator.validate("Royal12") is NicknameValidationResult.Valid)
    }

    @Test
    fun lengthAndSymbolConstraintsEnforced() {
        assertTrue(NicknameValidator.validate("Ab") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("NicknameMuitoLongo") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("Rei@Dama") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("Rei Dama") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("123456") is NicknameValidationResult.Invalid)
    }

    @Test
    fun profanityAndLeetspeakBypassBlocked() {
        assertTrue(NicknameValidator.validate("puto123") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("p_u_t_0") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("c4r4lh0") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("f0d4se") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("ppuuttoo") is NicknameValidationResult.Invalid)
        assertTrue(NicknameValidator.validate("m3rd4") is NicknameValidationResult.Invalid)
    }
}
