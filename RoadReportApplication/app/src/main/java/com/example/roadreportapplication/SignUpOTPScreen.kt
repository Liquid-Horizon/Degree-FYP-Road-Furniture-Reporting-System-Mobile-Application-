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

@Composable
fun SignUpOTPScreen(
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

        // The relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp)) // The top spacing can be adjusted as desired
            Image(
                painter = painterResource(id = R.drawable.rfrslogo),
                contentDescription = null,
                modifier = Modifier
                    .size(250.dp)
                    .padding(bottom = 16.dp) // Can be adjusted as desired for required outcome
            )
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "An OTP has been sent to your email, please enter it here to confirm your signup",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = otp,
                placeholder = {
                    Text(text = "6-Digit OTP")
                },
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
                    // This is for the verification of the required OTP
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