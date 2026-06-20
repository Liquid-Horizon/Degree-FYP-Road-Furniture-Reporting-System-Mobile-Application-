package com.example.roadreportapplication

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.core.util.PatternsCompat

@Composable
fun ChangePasswordScreen(navController: NavHostController, viewModel: SupabaseViewModel = viewModel()) {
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

        // The relevant overlay content being displayed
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
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(min = 56.dp), // This ensures that the specified height remains constant
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Email)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!isValidEmail(userEmail)) {
                        message = "Invalid email format"
                    } else {
                        // Send OTP to the email
                        viewModel.sendForgotPasswordOTP(userEmail) {
                            message = it
                            if (it == "OTP sent to your email") {
                                navController.navigate("change_password_otp/$userEmail")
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
            Spacer(modifier = Modifier.weight(1f)) // This ensures to push the cancel button down below at the bottom
            Button(
                onClick = { navController.navigate("account") },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Cancel", color = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp)) // The Spacer used in order to add space below the cancel button
        }
    }
}