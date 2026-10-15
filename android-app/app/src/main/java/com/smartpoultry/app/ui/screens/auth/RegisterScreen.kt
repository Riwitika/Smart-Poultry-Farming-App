package com.smartpoultry.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartpoultry.app.R
import com.smartpoultry.app.ui.components.InputField
import com.smartpoultry.app.ui.components.MascotIllustration
import com.smartpoultry.app.ui.components.PrimaryButton

@Composable
fun RegisterScreen(
    onNavigateToDashboard: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val nameState = remember { mutableStateOf("") }
    val emailState = remember { mutableStateOf("") }
    val passwordState = remember { mutableStateOf("") }
    val confirmPasswordState = remember { mutableStateOf("") }

    val authState = viewModel.authState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = authState.value) {
        when (val state = authState.value) {
            is AuthUiState.Error -> {
                snackbarHostState.showSnackbar(state.errorMsg)
                viewModel.resetState()
            }
            else -> {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Mascot Logo
            MascotIllustration(modifier = Modifier.size(90.dp))

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.create_account),
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )

            Text(
                text = stringResource(R.string.register_subtitle),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF94A3B8),
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            InputField(
                value = nameState.value,
                onValueChange = { nameState.value = it },
                label = stringResource(R.string.label_full_name)
            )

            Spacer(modifier = Modifier.height(16.dp))

            InputField(
                value = emailState.value,
                onValueChange = { emailState.value = it },
                label = stringResource(R.string.label_email_address),
                keyboardType = KeyboardType.Email
            )

            Spacer(modifier = Modifier.height(16.dp))

            InputField(
                value = passwordState.value,
                onValueChange = { passwordState.value = it },
                label = stringResource(R.string.label_password),
                isPassword = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            InputField(
                value = confirmPasswordState.value,
                onValueChange = { confirmPasswordState.value = it },
                label = stringResource(R.string.label_confirm_password),
                isPassword = true
            )

            Spacer(modifier = Modifier.height(30.dp))

            PrimaryButton(
                text = stringResource(R.string.btn_register),
                onClick = {
                    viewModel.register(
                        email = emailState.value,
                        password = passwordState.value,
                        passwordConfirm = confirmPasswordState.value,
                        displayName = nameState.value,
                        onSuccess = onNavigateToDashboard
                    )
                },
                isLoading = authState.value is AuthUiState.Loading
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.already_have_account),
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onNavigateToLogin() }
                    .padding(8.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
