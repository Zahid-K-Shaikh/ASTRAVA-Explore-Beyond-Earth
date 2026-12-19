package com.astrava.explorer.data.repository

import com.astrava.explorer.core.network.AstravaApi
import com.astrava.explorer.core.network.ForgotPasswordBody
import com.astrava.explorer.core.network.LoginBody
import com.astrava.explorer.core.network.NetworkResult
import com.astrava.explorer.core.network.RegisterBody
import com.astrava.explorer.core.network.UserSummaryDto
import com.astrava.explorer.core.network.toUserFriendlyMessage
import com.astrava.explorer.core.storage.SecureTokenStore
import com.astrava.explorer.core.storage.UserPreferences
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: AstravaApi,
    private val tokenStore: SecureTokenStore,
    private val prefs: UserPreferences,
) {
    suspend fun login(email: String, password: String): NetworkResult<UserSummaryDto> = try {
        val resp = api.login(LoginBody(email.trim(), password))
        tokenStore.saveTokens(resp.accessToken, resp.refreshToken)
        prefs.setAuthenticatedUser(resp.user.fullName, resp.user.email)
        NetworkResult.Success(resp.user)
    } catch (t: Throwable) {
        NetworkResult.Error(t.toUserFriendlyMessage())
    }

    suspend fun register(fullName: String, email: String, password: String): NetworkResult<UserSummaryDto> = try {
        val resp = api.register(RegisterBody(fullName.trim(), email.trim(), password))
        tokenStore.saveTokens(resp.accessToken, resp.refreshToken)
        prefs.setAuthenticatedUser(resp.user.fullName, resp.user.email)
        NetworkResult.Success(resp.user)
    } catch (t: Throwable) {
        NetworkResult.Error(t.toUserFriendlyMessage())
    }

    suspend fun forgotPassword(email: String): NetworkResult<String> = try {
        val resp = api.forgotPassword(ForgotPasswordBody(email.trim()))
        NetworkResult.Success(resp.message)
    } catch (t: Throwable) {
        NetworkResult.Error(t.toUserFriendlyMessage())
    }

    suspend fun continueAsGuest() {
        tokenStore.clear()
        prefs.setGuestMode()
    }

    suspend fun logout() {
        tokenStore.clear()
        prefs.setGuestMode()
    }

    fun isLoggedIn(): Boolean = !tokenStore.getAccessToken().isNullOrBlank()
}
