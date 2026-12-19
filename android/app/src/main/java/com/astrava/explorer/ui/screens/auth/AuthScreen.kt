package com.astrava.explorer.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.core.network.NetworkResult
import com.astrava.explorer.core.util.ValidationUtils
import com.astrava.explorer.data.repository.AuthRepository
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.theme.AstravaError
import com.astrava.explorer.ui.theme.AstravaOutline
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import com.astrava.explorer.ui.theme.AstravaTertiary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val authenticated: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setMode(register: Boolean) = _state.update {
        it.copy(isRegisterMode = register, errorMessage = null, infoMessage = null)
    }

    fun onNameChange(v: String) = _state.update { it.copy(fullName = v, errorMessage = null) }
    fun onEmailChange(v: String) = _state.update { it.copy(email = v, errorMessage = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, errorMessage = null) }

    fun submit() {
        val current = _state.value
        val emailErr = ValidationUtils.validateEmail(current.email)
        val pwErr = ValidationUtils.validatePassword(current.password, current.isRegisterMode)
        val nameErr = if (current.isRegisterMode) ValidationUtils.validateName(current.fullName) else null
        val firstErr = nameErr ?: emailErr ?: pwErr
        if (firstErr != null) {
            _state.update { it.copy(errorMessage = firstErr) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = if (current.isRegisterMode) {
                authRepository.register(current.fullName, current.email, current.password)
            } else {
                authRepository.login(current.email, current.password)
            }
            when (result) {
                is NetworkResult.Success -> _state.update { it.copy(isLoading = false, authenticated = true) }
                is NetworkResult.Error -> _state.update { it.copy(isLoading = false, errorMessage = result.message) }
            }
        }
    }

    fun requestPasswordReset(email: String) {
        val emailErr = ValidationUtils.validateEmail(email)
        if (emailErr != null) {
            _state.update { it.copy(errorMessage = emailErr) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = authRepository.forgotPassword(email)) {
                is NetworkResult.Success -> _state.update { it.copy(isLoading = false, infoMessage = res.data) }
                is NetworkResult.Error -> _state.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun continueAsGuest(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.continueAsGuest()
            onDone()
        }
    }
}

@Composable
fun AuthScreen(
    onSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.authenticated) {
        if (state.authenticated) {
            onSuccess()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AstravaPrimary,
        unfocusedBorderColor = AstravaOutlineVariant,
        focusedContainerColor = AstravaSurfaceLow,
        unfocusedContainerColor = AstravaSurfaceLow,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = AstravaPrimary,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ASTRAVA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                    color = AstravaPrimary,
                )
                TextButton(onClick = { viewModel.continueAsGuest(onSuccess) }) {
                    Text("Guest Mode", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = if (state.isRegisterMode) "Create Account" else "Welcome Back",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Sign in to sync your sky discoveries and saved celestial objects.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = CircleShape,
            color = AstravaSurfaceLow,
            border = BorderStroke(1.dp, AstravaOutlineVariant),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                listOf(false to "Sign In", true to "Create Account").forEach { (isReg, label) ->
                    val active = state.isRegisterMode == isReg
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) AstravaPrimary else Color.Transparent)
                            .clickable { viewModel.setMode(isReg) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (state.errorMessage != null) {
            Text(
                text = state.errorMessage!!,
                color = AstravaError,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AstravaError.copy(alpha = 0.12f))
                    .padding(12.dp),
            )
        }
        if (state.infoMessage != null) {
            Text(
                text = state.infoMessage!!,
                color = AstravaTertiary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AstravaTertiary.copy(alpha = 0.12f))
                    .padding(12.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (state.isRegisterMode) {
                OutlinedTextField(
                    value = state.fullName,
                    onValueChange = viewModel::onNameChange,
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle password visibility",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            if (!state.isRegisterMode) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = { showForgotDialog = true }) {
                        Text("Forgot Password?", color = AstravaPrimary)
                    }
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AstravaPrimary)
                }
            } else {
                AstravaPrimaryButton(
                    text = if (state.isRegisterMode) "Create Account" else "Sign In",
                    onClick = viewModel::submit,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = AstravaOutlineVariant)
                Text("OR", style = MaterialTheme.typography.labelSmall, color = AstravaOutline)
                HorizontalDivider(modifier = Modifier.weight(1f), color = AstravaOutlineVariant)
            }

            OutlinedButton(
                onClick = { viewModel.continueAsGuest(onSuccess) },
                shape = CircleShape,
                border = BorderStroke(1.dp, AstravaOutlineVariant),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = AstravaPrimary)
                Text(
                    text = "  Continue as Guest (No Sign-Up)",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Text(
            text = "Guest exploration works offline for AR Sky, 3D Solar System, and catalog discovery. Sign in to sync favorites and chat history across devices.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }

    if (showForgotDialog) {
        var resetEmail by remember { mutableStateOf(state.email) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = AstravaSurfaceLow,
            title = { Text("Reset Password") },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Account Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.requestPasswordReset(resetEmail)
                        showForgotDialog = false
                    },
                ) { Text("Send Reset Link", color = AstravaPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancel") }
            },
        )
    }
}
