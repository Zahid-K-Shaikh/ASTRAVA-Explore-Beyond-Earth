package com.astrava.explorer

import com.astrava.explorer.core.util.ValidationUtils
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun validEmailPasses() {
        assertNull(ValidationUtils.validateEmail("maya.lin@astrava.space"))
    }

    @Test
    fun invalidEmailFails() {
        assertNotNull(ValidationUtils.validateEmail(""))
        assertNotNull(ValidationUtils.validateEmail("not-an-email"))
    }

    @Test
    fun registrationPasswordRequiresLengthLetterAndDigit() {
        assertNotNull(ValidationUtils.validatePassword("short1", isRegistration = true))
        assertNotNull(ValidationUtils.validatePassword("onlyletters", isRegistration = true))
        assertNull(ValidationUtils.validatePassword("StarGazer2026", isRegistration = true))
    }
}
