package com.example.roadreportapplication

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.util.PatternsCompat
import androidx.navigation.NavHostController

@Composable
fun ForgotPassScreen(
    navController: NavHostController,
    viewModel: SupabaseViewModel = viewModel(),
    onOtpSent: () -> Unit,
    onEmailEntered: (String) -> Unit
) {
    val context = LocalContext.current
    var userEmail by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun isValidEmail(email: String): Boolean {
        return PatternsCompat.EMAIL_ADDRESS.matcher(email).matches()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // The relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Image(
                painter = painterResource(id = R.drawable.rfrslogo),
                contentDescription = null,
                modifier = Modifier
                    .size(250.dp)
                    .padding(bottom = 16.dp)
            )
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Please enter your email to receive an OTP",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = userEmail,
                placeholder = { Text(text = "Enter email") },
                onValueChange = {
                    if (it.length <= 50) {
                        userEmail = it
                        onEmailEntered(it)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(min = 56.dp), // This is to ensure the height is not altered
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Email),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!isValidEmail(userEmail)) {
                        message = "Invalid email format"
                    } else {
                        // This prompts the OTP to be sent to the email
                        viewModel.sendForgotPasswordOTP(userEmail) {
                            message = it
                            if (it == "OTP sent to your email") {
                                onOtpSent()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Send OTP", color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (message.isNotEmpty()) {
                Text(text = message, color = Color.Red)
            }
            Spacer(modifier = Modifier.weight(1f)) // This ensure the cancel button is pushed down below to the bottom
            Button(
                onClick = { navController.navigate("login") },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Cancel", color = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp)) // The Spacer used ensuring addition of space after the cancel button
        }
    }
}


@Composable
fun ForgotPassOTPScreen(
    viewModel: SupabaseViewModel = viewModel(),
    email: String,
    onOtpVerified: () -> Unit,
    onOtpFailed: () -> Unit
) {
    var otp by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Image(
                painter = painterResource(id = R.drawable.rfrslogo),
                contentDescription = null,
                modifier = Modifier
                    .size(250.dp)
                    .padding(bottom = 16.dp)
            )
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Enter the 6-digit OTP sent to your email",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = otp,
                placeholder = { Text(text = "6-Digit OTP") },
                onValueChange = {
                    if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                        otp = it
                    }
                },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(0.8f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    // The process of verification of the required OTP
                    viewModel.verifyOTP(email, otp) { success ->
                        if (success) {
                            onOtpVerified()
                        } else {
                            message = "Wrong OTP"
                            onOtpFailed()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Submit", color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (message.isNotEmpty()) {
                Text(text = message, color = Color.Red)
            }
        }
    }
}

@Composable
fun ForgotPassNewScreen(
    viewModel: SupabaseViewModel = viewModel(),
    onPasswordReset: () -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun isValidPassword(password: String): Boolean {
        val passwordPattern = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@\$!%*?&])[A-Za-z\\d@\$!%*?&]{8,}$")
        return passwordPattern.containsMatchIn(password)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // The relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Image(
                painter = painterResource(id = R.drawable.rfrslogo),
                contentDescription = null,
                modifier = Modifier
                    .size(250.dp)
                    .padding(bottom = 16.dp)
            )
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Enter your new password",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = newPassword,
                placeholder = { Text(text = "New password") },
                onValueChange = {
                    if (it.length <= 50) {
                        newPassword = it
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(min = 56.dp),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmPassword,
                placeholder = { Text(text = "Confirm password") },
                onValueChange = {
                    if (it.length <= 50) {
                        confirmPassword = it
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(min = 56.dp),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    when {
                        newPassword.isEmpty() || confirmPassword.isEmpty() -> message = "All fields must be filled"
                        !isValidPassword(newPassword) -> message = "Password must be at least 8 characters containing at least one uppercase letter, one special character and one number"
                        newPassword != confirmPassword -> message = "Passwords do not match"
                        else -> {
                            viewModel.updatePassword(newPassword) { success ->
                                if (success) {
                                    message = "Password updated successfully"
                                    onPasswordReset()
                                } else {
                                    message = "Failed to update password"
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Save", color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (message.isNotEmpty()) {
                val messageColor = if (message == "Password updated successfully") Color.Green else Color.Red
                Text(
                    text = message,
                    color = messageColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.8f)
                )
            }
        }
    }
}