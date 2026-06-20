@file:Suppress("IMPLICIT_CAST_TO_ANY", "DEPRECATION")

package com.example.roadreportapplication

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavHostController
import com.example.roadreportapplication.ui.theme.RoadReportApplicationTheme
import com.google.android.gms.location.LocationServices
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.DropdownMenu
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.runtime.LaunchedEffect
import com.google.maps.android.compose.CameraPositionState
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.res.painterResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.window.Dialog
import androidx.core.util.PatternsCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.roadreportapplication.data.model.UserState
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import com.example.roadreportapplication.data.network.SupabaseClient.client

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RoadReportApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    val navController = rememberNavController()
                    val context = LocalContext.current
                    val viewModel: SupabaseViewModel = viewModel()

                    LaunchedEffect(Unit) {
                        viewModel.isUserLoggedIn(context)
                    }

                    val placesClient = remember {
                        if (!Places.isInitialized()) {
                            Places.initialize(context, "CONFIDENTIAL", Locale.getDefault())
                        }
                        Places.createClient(context)
                    }

                    val userState by viewModel.userState

                    NavHost(navController, startDestination = "login") {
                        composable("login") { LoginScreen(navController) }
                        composable("register") { RegisterScreen(navController) }
                        composable("createReport") { CreateReportScreen(navController, placesClient) }
                        composable("dashboard") { DashboardScreen(navController) }
                        composable("account") { UserAccountScreen(navController) }
                        composable("viewReport/{reportId}", arguments = listOf(navArgument("reportId") { type = NavType.IntType })) { backStackEntry ->
                            ViewReportScreen(navController, backStackEntry.arguments?.getInt("reportId") ?: -1)
                        }
                        composable("forgot_pass") {
                            var userEmail by remember { mutableStateOf("") }
                            ForgotPassScreen(
                                navController = navController,
                                onOtpSent = {
                                    navController.navigate("forgot_pass_otp/$userEmail")
                                },
                                onEmailEntered = { email ->
                                    userEmail = email
                                }
                            )
                        }
                        composable(
                            "forgot_pass_otp/{email}",
                            arguments = listOf(navArgument("email") { defaultValue = "" })
                        ) { backStackEntry ->
                            val email = backStackEntry.arguments?.getString("email") ?: ""
                            ForgotPassOTPScreen(
                                email = email,
                                onOtpVerified = {
                                    navController.navigate("forgot_pass_new")
                                },
                                onOtpFailed = {
                                    navController.navigate("login")
                                }
                            )
                        }
                        composable("forgot_pass_new") {
                            ForgotPassNewScreen {
                                navController.navigate("login")
                            }
                        }
                        composable("signup_otp/{email}", arguments = listOf(navArgument("email") { defaultValue = "" })) { backStackEntry ->
                            val email = backStackEntry.arguments?.getString("email") ?: ""
                            SignUpOTPScreen(
                                email = email,
                                onOtpVerified = {
                                    navController.navigate("login")
                                },
                                onOtpFailed = {
                                    navController.navigate("login")
                                }
                            )
                        }
                        composable("change_password") {
                            ChangePasswordScreen(navController)
                        }
                        composable("change_password_otp/{email}", arguments = listOf(navArgument("email") { defaultValue = "" })) { backStackEntry ->
                            val email = backStackEntry.arguments?.getString("email") ?: ""
                            ChangePasswordOTPScreen(navController, email)
                        }
                        composable("change_password_new") {
                            ChangePasswordNewScreen(navController)
                        }
                        composable("updateReport/{reportId}", arguments = listOf(navArgument("reportId") { type = NavType.IntType })) { backStackEntry ->
                            UpdateReportScreen(navController, backStackEntry.arguments?.getInt("reportId") ?: -1, placesClient)
                        }
                    }

                    LaunchedEffect(userState) {
                        if (userState is UserState.Success && (userState as UserState.Success).message == "User is already logged in!") {
                            navController.navigate("dashboard") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    navController: NavHostController,
    viewModel: SupabaseViewModel = viewModel()
) {
    val context = LocalContext.current
    var userEmail by remember { mutableStateOf("") }
    var userPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val userState by viewModel.userState

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image), // Can change and replace with the your new image name
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // The relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.rfrslogo), // This is ensuring the name matches your relevant image file name
                contentDescription = null,
                modifier = Modifier
                    .size(250.dp) // Allows the adjustment of the size as seen fit
            )
            OutlinedTextField(
                value = userEmail,
                placeholder = { Text(text = "Email") },
                onValueChange = { userEmail = it },
                modifier = Modifier.fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp)) // This reduces the height
            OutlinedTextField(
                value = userPassword,
                placeholder = { Text(text = "Password") },
                onValueChange = { userPassword = it },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp)) // This reduces the height
            Button(
                onClick = {
                    viewModel.login(context, userEmail, userPassword)
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(
                    text = "Login",
                    color = Color(0xFFFFFFFF)
                )
            }
            Spacer(modifier = Modifier.height(8.dp)) // This reduces the height
            TextButton(onClick = { navController.navigate("forgot_pass") }) {
                Text(text = "Forgot Password/Confirm Signup")
            }
            Spacer(modifier = Modifier.height(4.dp)) // This reduces the height
            TextButton(onClick = { navController.navigate("register") }) {
                Text(text = "Don't have an account? Click here to make one")
            }
            Spacer(modifier = Modifier.height(8.dp)) // This reduces the height
            when (userState) {
                is UserState.Loading -> {

                }
                is UserState.Success -> {
                    val successMessage = (userState as UserState.Success).message
                    message = successMessage
                    if (successMessage == "Logged in successfully!") {
                        navController.navigate("dashboard")
                    }
                }
                is UserState.Error -> {
                    val errorMessage = (userState as UserState.Error).message
                    message = "Incorrect Credentials"
                }
                else -> {} // We leave it as is. This is because occasionally we get an error outcome without it if and when the compiler is not loading the entire code properly
            }
            if (message.isNotEmpty()) {
                Text(text = message, color = if (userState is UserState.Error) Color.Red else Color.Green)
            }
        }
    }
}

@Composable
fun RegisterScreen(
    navController: NavHostController,
    viewModel: SupabaseViewModel = viewModel()
) {
    val context = LocalContext.current
    var userEmail by remember { mutableStateOf("") }
    var userPassword by remember { mutableStateOf("") }
    var userConfirmPassword by remember { mutableStateOf("") }
    var userDisplayName by remember { mutableStateOf("") }
    var userPhoneNumber by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val userState by viewModel.userState

    fun isValidEmail(email: String): Boolean {
        return PatternsCompat.EMAIL_ADDRESS.matcher(email).matches()
    }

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
            painter = painterResource(id = R.drawable.background_image), // We can replace it with your new image name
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
            Spacer(modifier = Modifier.height(24.dp)) // We can do the adjustment for the top spacing as seen fit
            Image(
                painter = painterResource(id = R.drawable.rfrslogo), // This is ensuring that the name matches with your relevant image file name
                contentDescription = null,
                modifier = Modifier
                    .size(150.dp) // Allowing the adjustment of the size as seen fit
            )
            Spacer(modifier = Modifier.height(16.dp)) // Using the Spacer in order to differentiate the logos and the relevant fields
            OutlinedTextField(
                value = userDisplayName,
                placeholder = { Text(text = "Display Name") },
                onValueChange = {
                    if (it.length <= 50) {
                        userDisplayName = it
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = userPhoneNumber,
                placeholder = { Text(text = "Phone Number") },
                onValueChange = {
                    if (it.length <= 15 && it.all { char -> char.isDigit() }) {
                        userPhoneNumber = it
                    }
                },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = userEmail,
                placeholder = { Text(text = "Email") },
                onValueChange = {
                    if (it.length <= 50) {
                        userEmail = it
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = userPassword,
                placeholder = { Text(text = "Password") },
                onValueChange = {
                    if (it.length <= 50) {
                        userPassword = it
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = userConfirmPassword,
                placeholder = { Text(text = "Confirm Password") },
                onValueChange = {
                    if (it.length <= 50) {
                        userConfirmPassword = it
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    when {
                        userDisplayName.isEmpty() || userPhoneNumber.isEmpty() || userEmail.isEmpty() || userPassword.isEmpty() || userConfirmPassword.isEmpty() -> message = "All fields must be filled"
                        userPhoneNumber.length < 9 -> message = "Phone number must be at least 9 digits"
                        !isValidEmail(userEmail) -> message = "Invalid email format"
                        !isValidPassword(userPassword) -> message = "Password must be at least 8 characters containing at least one uppercase letter, one special character and one number"
                        userPassword != userConfirmPassword -> message = "Passwords do not match"
                        else -> {
                            viewModel.signUp(
                                context,
                                userEmail,
                                userPassword,
                                userDisplayName,
                                userPhoneNumber,
                                onOtpSent = {
                                    navController.navigate("signup_otp/$userEmail")
                                },
                                onError = {
                                    message = it
                                }
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text(text = "Sign Up", color = Color(0xFFFFFFFF))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = {
                navController.navigate("login")
            }) {
                Text(text = "Already have an account? Click here to login")
            }
            Spacer(modifier = Modifier.height(8.dp))
            when (userState) {
                is UserState.Loading -> {
                }
                is UserState.Success -> {
                    message = (userState as UserState.Success).message
                }
                is UserState.Error -> {
                    message = (userState as UserState.Error).message
                }
                else -> {} // We leave it alone as is. This is due to sometimes the output we get is showing error without it if and when compiler does not load the entire code properly
            }
            if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = if (message == "Passwords do not match" || message == "Invalid email format" || message == "All fields must be filled" || message == "Phone number must be at least 9 digits" || message.contains("Password")) Color.Red
                    else if (userState is UserState.Error) Color.Red else Color.Green,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.8f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp)) // This time we are using the Spacer in order to move relevant content upwards and above
        }
    }
}

fun generateUniqueFileName(extension: String = "jpg"): String {
    return "${System.currentTimeMillis()}_${UUID.randomUUID()}.$extension"
}

@Composable
fun CreateReportScreen(
    navController: NavHostController,
    placesClient: PlacesClient, // The addition of the parameter relevant. in this case it is the location of the client
    viewModel: SupabaseViewModel = viewModel()
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var customLocation by remember { mutableStateOf("") }
    var gpsLocation by remember { mutableStateOf("Not Captured") }
    var showMap by remember { mutableStateOf(false) }
    var locationReady by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(LatLng(0.0, 0.0)) }
    var selectedCategory by remember { mutableStateOf("Select Category") }
    var selectedItem by remember { mutableStateOf("") }
    val categories = mapOf(
        "Hazard" to listOf("Hazard"),
        "Road Signs" to listOf("Directional Signs", "Regulatory Signs", "Warning Signs", "Informational Signs"),
        "Road Defects" to listOf("Pothole", "Crack", "Depression", "Root Intrusion", "Speed Bump", "Speed Hump"),
        "Road Marks" to listOf("Road Marks"),
        "Lights" to listOf("Traffic Light", "Light Pole", "Road Stud", "Delineator"),
        "Barriers" to listOf("Road Barriers", "Bollards", "Road Curb", "Concrete Barrier", "Crash Cushion", "Rolling Barrier", "Metal Guardrail", "Traffic Cone"),
        "Street Amenities" to listOf("Bus Stop", "Trash Bin", "Bench", "Public Restroom", "Phone Booth", "Bicycle Rack"),
        "Other/Unknown" to listOf("Other/Unknown")
    )

    val itemMapping = mapOf(
        "Hazard" to 3,
        "Directional Signs" to 6,
        "Regulatory Signs" to 7,
        "Warning Signs" to 8,
        "Informational Signs" to 9,
        "Pothole" to 5,
        "Crack" to 10,
        "Depression" to 11,
        "Root Intrusion" to 12,
        "Speed Bump" to 4,
        "Speed Hump" to 2,
        "Road Marks" to 13,
        "Traffic Light" to 1,
        "Light Pole" to 14,
        "Road Stud" to 16,
        "Delineator" to 15,
        "Road Barriers" to 17,
        "Bollards" to 18,
        "Road Curb" to 19,
        "Concrete Barrier" to 20,
        "Crash Cushion" to 21,
        "Rolling Barrier" to 22,
        "Metal Guardrail" to 23,
        "Traffic Cone" to 24,
        "Bus Stop" to 25,
        "Trash Bin" to 26,
        "Bench" to 27,
        "Public Restroom" to 28,
        "Phone Booth" to 29,
        "Bicycle Rack" to 30,
        "Other/Unknown" to 31
    )

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
    }

    val locationPermissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted: Boolean ->
            if (isGranted) {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        currentPosition = LatLng(it.latitude, it.longitude)
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
                        locationReady = true
                    }
                }
            }
        }
    )

    LaunchedEffect(key1 = true) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    currentPosition = LatLng(it.latitude, it.longitude)
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
                    locationReady = true
                }
            }
        }
    }

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val imageUrls = remember { mutableStateListOf<String>() }
    var allTheImageURLs by remember { mutableStateOf("") }

    fun updateImageURLs(url: String, add: Boolean) {
        allTheImageURLs = if (add) {
            if (allTheImageURLs.isEmpty()) {
                url
            } else {
                "$allTheImageURLs||$url"
            }
        } else {
            allTheImageURLs.split("||").filter { it != url }.joinToString("||")
        }
    }

    // Thia is the function used in order to compress images that are uploaded
    fun compressImage(context: Context, uri: Uri): ByteArray? {
        return try {
            val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.createSource(context.contentResolver, uri)
            } else {
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            val bitmap = ImageDecoder.decodeBitmap(source as ImageDecoder.Source)
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream) // This then compresses the image to desired JPEG format with a 50 percent quality requirement
            outputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
        uri?.let {
            val uniqueFileName = generateUniqueFileName("jpg")
            val compressedImageByteArray = compressImage(context, it)
            compressedImageByteArray?.let { byteArray ->
                Log.d("CreateReportScreen", "Starting upload for $uniqueFileName")
                viewModel.uploadFile("user-uploads", uniqueFileName, byteArray) { url ->
                    Log.d("CreateReportScreen", "Upload successful for $uniqueFileName")
                    imageUrls.add(url)
                    updateImageURLs(url, true)
                }
            }
        }
    }

    val captureImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            imageUri?.let { uri ->
                val compressedImageByteArray = compressImage(context, uri)
                val uniqueFileName = generateUniqueFileName("jpg")
                compressedImageByteArray?.let { byteArray ->
                    Log.d("CreateReportScreen", "Starting upload for $uniqueFileName")
                    viewModel.uploadFile("user-uploads", uniqueFileName, byteArray) { url ->
                        Log.d("CreateReportScreen", "Upload successful for $uniqueFileName")
                        imageUrls.add(url)
                        updateImageURLs(url, true)
                    }
                }
            }
        } else {
            Toast.makeText(context, "Image capture failed.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, generateUniqueFileName("jpg"))
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                }
                imageUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (imageUri != null) {
                    captureImageLauncher.launch(imageUri!!)
                } else {
                    Toast.makeText(context, "Camera error: Unable to create image file.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Camera permission is required to capture images.", Toast.LENGTH_SHORT).show()
            }
        }
    )

    var message by remember { mutableStateOf("") }  // The line here is being changed
    val userState by viewModel.userState
    val session = client.auth.currentSessionOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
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
                .padding(1.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 50) {
                        title = it
                    }
                },
                label = { Text("Title") },
                singleLine = true,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(100.dp), // This allows us to confirm that from the start we are ensuring it is being expanded into three rows
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(8.dp))
            CategoryDropdown(
                items = categories.keys.toList(),
                selectedItem = selectedCategory,
                onItemSelected = { category ->
                    selectedCategory = category
                    selectedItem = categories[category]?.first() ?: ""
                }
            )
            CategoryDropdown(
                items = categories[selectedCategory] ?: listOf(),
                selectedItem = selectedItem,
                onItemSelected = { item ->
                    selectedItem = item
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { showMap = !showMap },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Capture Location", color = Color.White)
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GPS Location: $gpsLocation",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = customLocation,
                onValueChange = { customLocation = it },
                label = { Text("Custom Location") },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(90.dp), // This allows us to confirm that from the start we are ensuring it is being expanded into two rows
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { launcher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                    enabled = imageUrls.size < 5 // If and when 5 images has already been selected then we will proceed to disable the relevant button
                ) {
                    Text(text = "Select Image", color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { cameraPermissionRequest.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1.1f),
                    enabled = imageUrls.size < 5 // If and when 5 images has already been captured then we will proceed to disable the relevant button
                ) {
                    Text(text = "Capture Image", color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(imageUrls) { url ->
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .padding(8.dp)
                    ) {
                        AsyncImage(model = url, contentDescription = "Selected Image")
                        IconButton(
                            onClick = {
                                imageUrls.remove(url)
                                updateImageURLs(url, false)
                                viewModel.deleteFile("user-uploads", url.substringAfterLast("/"))
                            },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Image")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f)) // This ensures we move the buttons below down to the bottom

            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { navController.navigate("dashboard") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Cancel", color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        when {
                            title.isEmpty() -> message = "Title is required"
                            description.isEmpty() -> message = "Description is required"
                            customLocation.isEmpty() -> message = "Custom location is required"
                            selectedCategory == "Select Category" -> message = "Category is required"
                            imageUrls.isEmpty() -> message = "At least one image is required"
                            else -> {
                                session?.user?.id?.let { mobileUserId ->
                                    val itemValue = itemMapping[selectedItem] ?: 31
                                    viewModel.createReport(
                                        mobileUser = mobileUserId,
                                        title = title,
                                        description = description,
                                        address = customLocation,
                                        coordinate = gpsLocation,
                                        item = itemValue,
                                        imageUrls = allTheImageURLs
                                    ) {
                                        navController.navigate("dashboard")
                                        // This is confirmation and ensuring that the pictures are inserted once report is created and made
                                        viewModel.insertImagesForLastReport(
                                            onSuccess = { Log.d("MainActivity", "Images inserted successfully.") },
                                            onError = { error -> Log.e("MainActivity", "Error inserting images: $error") }
                                        )
                                        message = "" // Displaying the relevant messages the moment report creation is a success
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Create Report", color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(1.dp))
            if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = if (message.contains("required")) Color.Red else Color.Green,
                    modifier = Modifier.fillMaxWidth(0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (showMap && locationReady) {
            FullScreenMapWithSearch(cameraPositionState, placesClient) { selectedLatLng ->
                gpsLocation = "${selectedLatLng.latitude}, ${selectedLatLng.longitude}"
                customLocation = gpsLocation
                showMap = false
            }
        }
    }
}

@Composable
fun UpdateReportScreen(
    navController: NavHostController,
    reportId: Int,
    placesClient: PlacesClient,
    viewModel: SupabaseViewModel = viewModel()
) {
    var report by remember { mutableStateOf<Report?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var customLocation by remember { mutableStateOf("") }
    var gpsLocation by remember { mutableStateOf("Not Captured") }
    var showMap by remember { mutableStateOf(false) }
    var locationReady by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(LatLng(0.0, 0.0)) }
    var selectedCategory by remember { mutableStateOf("Select Category") }
    var selectedItem by remember { mutableStateOf("") }
    var imageUrls by remember { mutableStateOf(listOf<String>()) }
    var allTheImageURLs by remember { mutableStateOf("") }

    val categories = mapOf(
        "Hazard" to listOf("Hazard"),
        "Road Signs" to listOf("Directional Signs", "Regulatory Signs", "Warning Signs", "Informational Signs"),
        "Road Defects" to listOf("Pothole", "Crack", "Depression", "Root Intrusion", "Speed Bump", "Speed Hump"),
        "Road Marks" to listOf("Road Marks"),
        "Lights" to listOf("Traffic Light", "Light Pole", "Road Stud", "Delineator"),
        "Barriers" to listOf("Road Barriers", "Bollards", "Road Curb", "Concrete Barrier", "Crash Cushion", "Rolling Barrier", "Metal Guardrail", "Traffic Cone"),
        "Street Amenities" to listOf("Bus Stop", "Trash Bin", "Bench", "Public Restroom", "Phone Booth", "Bicycle Rack"),
        "Other/Unknown" to listOf("Other/Unknown")
    )

    val itemMapping = mapOf(
        "Hazard" to 3,
        "Directional Signs" to 6,
        "Regulatory Signs" to 7,
        "Warning Signs" to 8,
        "Informational Signs" to 9,
        "Pothole" to 5,
        "Crack" to 10,
        "Depression" to 11,
        "Root Intrusion" to 12,
        "Speed Bump" to 4,
        "Speed Hump" to 2,
        "Road Marks" to 13,
        "Traffic Light" to 1,
        "Light Pole" to 14,
        "Road Stud" to 16,
        "Delineator" to 15,
        "Road Barriers" to 17,
        "Bollards" to 18,
        "Road Curb" to 19,
        "Concrete Barrier" to 20,
        "Crash Cushion" to 21,
        "Rolling Barrier" to 22,
        "Metal Guardrail" to 23,
        "Traffic Cone" to 24,
        "Bus Stop" to 25,
        "Trash Bin" to 26,
        "Bench" to 27,
        "Public Restroom" to 28,
        "Phone Booth" to 29,
        "Bicycle Rack" to 30,
        "Other/Unknown" to 31
    )

    val context = LocalContext.current

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
    }

    val locationPermissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted: Boolean ->
            if (isGranted) {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        currentPosition = LatLng(it.latitude, it.longitude)
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
                        locationReady = true
                    }
                }
            }
        }
    )

    LaunchedEffect(reportId) {
        viewModel.getReportById(reportId) { retrievedReport ->
            report = retrievedReport
            retrievedReport?.let {
                title = it.title
                description = it.description
                customLocation = it.address
                gpsLocation = it.coordinate
                selectedCategory = categories.entries.find { entry -> entry.value.contains(viewModel.getItemDescription(it.item)) }?.key ?: "Select Category"
                selectedItem = viewModel.getItemDescription(it.item)
                imageUrls = it.image_URLs?.split("||") ?: emptyList()
                allTheImageURLs = it.image_URLs ?: ""
            }
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    currentPosition = LatLng(it.latitude, it.longitude)
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(currentPosition, 18f)
                    locationReady = true
                }
            }
        }
    }

    var imageUri by remember { mutableStateOf<Uri?>(null) }

    fun updateImageURLs(url: String, add: Boolean) {
        allTheImageURLs = if (add) {
            if (allTheImageURLs.isEmpty()) {
                url
            } else {
                "$allTheImageURLs||$url"
            }
        } else {
            allTheImageURLs.split("||").filter { it != url }.joinToString("||")
        }
    }

    // This is the relevant function in order to have the image compressed down
    fun compressImage(uri: Uri): ByteArray? {
        return try {
            val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.createSource(context.contentResolver, uri)
            } else {
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            val bitmap = ImageDecoder.decodeBitmap(source as ImageDecoder.Source)
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream) // This compresses the image down to a JPEG format with the desired 50 percent quality
            outputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
        uri?.let {
            val uniqueFileName = generateUniqueFileName("jpg")
            val compressedImageByteArray = compressImage(it)
            compressedImageByteArray?.let { byteArray ->
                Log.d("UpdateReportScreen", "Starting upload for $uniqueFileName")
                viewModel.uploadFile("user-uploads", uniqueFileName, byteArray) { url ->
                    Log.d("UpdateReportScreen", "Upload successful for $uniqueFileName")
                    imageUrls = imageUrls + url
                    updateImageURLs(url, true)
                }
            }
        }
    }

    val captureImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            imageUri?.let { uri ->
                val compressedImageByteArray = compressImage(uri)
                val uniqueFileName = generateUniqueFileName("jpg")
                compressedImageByteArray?.let { byteArray ->
                    Log.d("UpdateReportScreen", "Starting upload for $uniqueFileName")
                    viewModel.uploadFile("user-uploads", uniqueFileName, byteArray) { url ->
                        Log.d("UpdateReportScreen", "Upload successful for $uniqueFileName")
                        imageUrls = imageUrls + url
                        updateImageURLs(url, true)
                    }
                }
            }
        } else {
            Toast.makeText(context, "Image capture failed.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, generateUniqueFileName("jpg"))
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                }
                imageUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (imageUri != null) {
                    captureImageLauncher.launch(imageUri!!)
                } else {
                    Toast.makeText(context, "Camera error: Unable to create image file.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Camera permission is required to capture images.", Toast.LENGTH_SHORT).show()
            }
        }
    )

    var message by remember { mutableStateOf("") }  // We are having this particular line being changed
    val userState by viewModel.userState
    val session = client.auth.currentSessionOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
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
                .padding(1.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 50) {
                        title = it
                    }
                },
                label = { Text("Title") },
                singleLine = true,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(100.dp), // This is to confirm that from the start we are ensuring it is being expanded to three rows
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(8.dp))
            CategoryDropdown(
                items = categories.keys.toList(),
                selectedItem = selectedCategory,
                onItemSelected = { category ->
                    selectedCategory = category
                    selectedItem = categories[category]?.first() ?: ""
                }
            )
            CategoryDropdown(
                items = categories[selectedCategory] ?: listOf(),
                selectedItem = selectedItem,
                onItemSelected = { item ->
                    selectedItem = item
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { showMap = !showMap },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Capture Location", color = Color.White)
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GPS Location: $gpsLocation",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = customLocation,
                onValueChange = { customLocation = it },
                label = { Text("Custom Location") },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(90.dp), // This is to confirm that from the start we are ensuring it is being expanded to two rows
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { launcher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                    enabled = imageUrls.size < 5 // If and when 5 images have already been selected then we proceed to disable the relevant button
                ) {
                    Text(text = "Select Image", color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { cameraPermissionRequest.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1.1f),
                    enabled = imageUrls.size < 5 // If and when 5 images have already been captured then we proceed to disable the relevant button
                ) {
                    Text(text = "Capture Image", color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(imageUrls) { url ->
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .padding(8.dp)
                    ) {
                        AsyncImage(model = url, contentDescription = "Selected Image")
                        IconButton(
                            onClick = {
                                imageUrls = imageUrls.filter { it != url }
                                updateImageURLs(url, false)
                                viewModel.deleteFile("user-uploads", url.substringAfterLast("/"))
                            },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Image")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f)) // This then pushes the buttons below down to bottom

            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { navController.navigate("viewReport/$reportId") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Cancel", color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        when {
                            title.isEmpty() -> message = "Title is required"
                            description.isEmpty() -> message = "Description is required"
                            customLocation.isEmpty() -> message = "Custom location is required"
                            selectedCategory == "Select Category" -> message = "Category is required"
                            imageUrls.isEmpty() -> message = "At least one image is required"
                            else -> {
                                session?.user?.id?.let { mobileUserId ->
                                    val itemValue = itemMapping[selectedItem] ?: 31
                                    viewModel.updateReport(
                                        reportId = reportId,
                                        mobileUser = mobileUserId,
                                        title = title,
                                        description = description,
                                        address = customLocation,
                                        coordinate = gpsLocation,
                                        item = itemValue,
                                        imageUrls = allTheImageURLs,
                                        onSuccess = {
                                            viewModel.insertImagesForUpdatedReport(reportId, allTheImageURLs,
                                                onSuccess = {
                                                    navController.navigate("viewReport/$reportId")
                                                    Log.d("UpdateReportScreen", "Images inserted successfully.")
                                                },
                                                onError = { error ->
                                                    Log.e("UpdateReportScreen", "Error inserting images: $error")
                                                }
                                            )
                                            message = "" // We then display relevant message on the successful completion of the updated report
                                        },
                                        onError = { error ->
                                            Log.e("UpdateReportScreen", "Error updating report: $error")
                                        }
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1.1f)
                ) {
                    Text(text = "Update Report", color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(1.dp))
            if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = if (message.contains("required")) Color.Red else Color.Green,
                    modifier = Modifier.fillMaxWidth(0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (showMap && locationReady) {
            FullScreenMapWithSearch(cameraPositionState, placesClient) { selectedLatLng ->
                gpsLocation = "${selectedLatLng.latitude}, ${selectedLatLng.longitude}"
                customLocation = gpsLocation
                showMap = false
            }
        }
    }
}

@Composable
fun FullScreenMapWithSearch(
    cameraPositionState: CameraPositionState,
    placesClient: PlacesClient,
    onLocationSelected: (LatLng) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(emptyList<AutocompletePrediction>()) }

    // We then proceed to initiate the places API parameter once
    if (!Places.isInitialized()) {
        Places.initialize(context, "CONFIDENTIAL", Locale.getDefault())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        )
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { query ->
                    searchQuery = query
                    if (query.isNotEmpty()) {
                        val request = FindAutocompletePredictionsRequest.builder()
                            .setQuery(query)
                            .build()
                        placesClient.findAutocompletePredictions(request)
                            .addOnSuccessListener { response ->
                                searchResults = response.autocompletePredictions
                            }
                            .addOnFailureListener { exception ->
                                Log.e("PlacesAPI", "Autocomplete prediction fetch failed: $exception")
                            }
                    } else {
                        searchResults = emptyList()
                    }
                },
                label = { Text("Search location") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .background(Color.White, shape = MaterialTheme.shapes.small) // This allows to choose the background colour and have it added
            )
            LazyColumn(
                modifier = Modifier
                    .background(Color.White) // We then add the background colour to the relevant search result
                    .padding(16.dp)
            ) {
                items(searchResults) { prediction ->
                    Text(
                        text = prediction.getFullText(null).toString(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val placeId = prediction.placeId
                                val placeFields = listOf(Place.Field.LAT_LNG)
                                val request = FetchPlaceRequest.builder(placeId, placeFields).build()
                                placesClient.fetchPlace(request)
                                    .addOnSuccessListener { response ->
                                        val place = response.place
                                        place.latLng?.let { latLng ->
                                            cameraPositionState.position = CameraPosition.fromLatLngZoom(latLng, 15f)
                                            searchResults = emptyList()
                                        }
                                    }
                                    .addOnFailureListener { exception ->
                                        Log.e("PlacesAPI", "Place fetch failed: $exception")
                                    }
                            }
                            .padding(16.dp)
                    )
                }
            }
        }
        // Here we will then have the overlay for the relevant centre marker
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                painter = painterResource(id = R.drawable.pin2),
                contentDescription = "Marker",
                modifier = Modifier.size(48.dp),
                tint = Color.Red
            )
        }
        // This is for the button in order to save the location
        Button(
            onClick = { onLocationSelected(cameraPositionState.position.target) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            Text("Save Location", color = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDropdown(items: List<String>, selectedItem: String, onItemSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        TextField(
            value = selectedItem,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.textFieldColors()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { label ->
                DropdownMenuItem(
                    onClick = {
                        onItemSelected(label)
                        expanded = false
                    },
                    text = { Text(label) }
                )
            }
        }
    }
}

@Composable
fun ViewReportScreen(navController: NavHostController, reportId: Int, viewModel: SupabaseViewModel = viewModel()) {
    var report by remember { mutableStateOf<Report?>(null) }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedImageUrl by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    LaunchedEffect(reportId) {
        viewModel.getReportById(reportId) { retrievedReport ->
            report = retrievedReport
            retrievedReport?.let {
                images = it.image_URLs?.split("||") ?: emptyList()
            }
        }
    }

    if (selectedImageUrl != null) {
        FullScreenImageDialog(imageUrl = selectedImageUrl!!) {
            selectedImageUrl = null
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Cancel Report") },
            text = { Text("Are you sure you want to cancel this report? Know that this action cannot be undone") },
            confirmButton = {
                Button(
                    onClick = {
                        showDialog = false
                        report?.let { report ->
                            viewModel.updateReportStatus(report.id, 15,
                                onSuccess = {
                                    Log.d("ViewReportScreen", "Report has been cancelled.")
                                    navController.navigate("dashboard")
                                },
                                onError = { error ->
                                    Log.e("ViewReportScreen", "Error cancelling report: $error")
                                }
                            )
                        }
                    }
                ) {
                    Text("Yes", color = Color.White)
                }
            },
            dismissButton = {
                Button(onClick = { showDialog = false }) {
                    Text("No", color = Color.White)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // At the top center of page we will have the placement of the back button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Button(
                    onClick = {
                        navController.navigate("dashboard") {
                            popUpTo("dashboard") { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text("Back", color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(1.dp))

            report?.let {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(30f)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        item {
                            Column {
                                Text(
                                    text = "Report Title:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = it.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Furniture/Issue:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = viewModel.getItemDescription(it.item),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Description:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = it.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Date Reported:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = it.create_at?.let { date -> viewModel.formatTimestamp(date) } ?: "N/A",
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Address:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = it.address,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Coordinate:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = it.coordinate,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Status:",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, textAlign = TextAlign.Left)
                                )
                                Text(
                                    text = viewModel.getViewReportStatusDescription(it.status),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Left
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }

                //This is where the images will be displayed
                LazyRow(
                    modifier = Modifier.padding(vertical = 16.dp)
                ) {
                    items(images) { url ->
                        Box(modifier = Modifier.size(150.dp).padding(8.dp)) {
                            AsyncImage(
                                model = url,
                                contentDescription = "Report Image",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { selectedImageUrl = url }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (it.status != 15 && it.status != 16 && it.status != 17) {
                        Button(
                            onClick = { showDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel Report", color = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (it.status == 5) {
                        Button(
                            onClick = { navController.navigate("updateReport/${it.id}") },
                            colors = ButtonDefaults.buttonColors(
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Update Report", color = Color.White)
                        }
                    }
                }
            } ?: run {
                Text(text = "Loading...", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun FullScreenImageDialog(imageUrl: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Expanded Image",
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onDismiss() },
                contentScale = ContentScale.Fit
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

@Suppress("PropertyName")
@Serializable
data class Report(
    val id: Int,
    val mobile_user: String?,
    val service: Int,
    val item: Int,
    val title: String,
    val description: String,
    val create_at: String?,
    val address: String,
    val coordinate: String,
    val status: Int,
    val status_at: String?,
    val status_by: Int,
    val image_URLs: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(navController: NavHostController, viewModel: SupabaseViewModel = viewModel()) {
    val context = LocalContext.current
    val reports = remember { mutableStateListOf<Report>() }
    val coroutineScope = rememberCoroutineScope()
    val session = client.auth.currentSessionOrNull()
    val displayName by viewModel.displayName
    var searchQuery by remember { mutableStateOf("") }
    var filterExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf("Most Recent") }

    LaunchedEffect(session?.user?.id) {
        session?.user?.id?.let { userId ->
            viewModel.fetchDisplayName(userId)
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            withContext(Dispatchers.IO) {
                val results = client.from("report").select(columns = Columns.list("id", "mobile_user", "service", "item", "title", "description", "create_at", "address", "coordinate", "status", "status_at", "status_by", "image_URLs")) {
                    filter {
                        session?.user?.id?.let { eq("mobile_user", it) }
                    }
                }.decodeList<Report>()
                reports.addAll(results)
            }
        }
    }

    val filteredReports = reports.filter {
        it.title.contains(searchQuery, ignoreCase = true) &&
                (selectedFilter == "All" ||
                        (selectedFilter == "Ongoing" && it.status != 15 && it.status != 16 && it.status != 17) ||
                        (selectedFilter == "Closed" && (it.status == 15 || it.status == 16 || it.status == 17)))
    }

    val sortedReports = when (selectedSort) {
        "Most Recent" -> filteredReports.sortedByDescending { it.create_at }
        "Oldest" -> filteredReports.sortedBy { it.create_at }
        "A-Z" -> filteredReports.sortedBy { it.title }
        "Z-A" -> filteredReports.sortedByDescending { it.title }
        else -> filteredReports
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image), // We can proceed to replace it with your relevant image new name
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // The relevant overlay content is being displayed
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { navController.navigate("account") },
                    modifier = Modifier
                        .weight(1f)
                        .padding(1.dp)
                ) {
                    Text(text = "Account", color = Color.White)
                }
                Button(
                    onClick = { navController.navigate("createReport") },
                    modifier = Modifier
                        .weight(1.3f)
                        .padding(1.dp)
                ) {
                    Text(text = "Create Report", color = Color.White)
                }
                Button(
                    onClick = {
                        viewModel.logout(context) // Over here this is to call the function that is relevant to logout
                        navController.navigate("login")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(1.dp)
                ) {
                    Text(text = "Logout", color = Color.White)
                }
            }

            // This is where the relevant name information is being displayed
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (displayName.isEmpty() || displayName == "Error fetching name") {
                        "Sorry for the inconvenience, but we ran into some problems. Please restart the application."
                    } else {
                        "Welcome $displayName!"
                    }
                )
            }

            // Here we will have the search box so that we can use the filter and then sort through the relevant dropdowns
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(1.dp)
            ) {
                Column {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search by Title") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp), // This is to ensure the height remains unchanged
                        singleLine = true,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.padding(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // We can then proceed to filter through it by the dropdowns
                        ExposedDropdownMenuBox(
                            expanded = filterExpanded,
                            onExpandedChange = { filterExpanded = !filterExpanded },
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            TextField(
                                value = selectedFilter,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Filter reports by") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterExpanded)
                                },
                                colors = ExposedDropdownMenuDefaults.textFieldColors(),
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = filterExpanded,
                                onDismissRequest = { filterExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        selectedFilter = "All"
                                        filterExpanded = false
                                    },
                                    text = { Text("All") }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        selectedFilter = "Ongoing"
                                        filterExpanded = false
                                    },
                                    text = { Text("Ongoing") }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        selectedFilter = "Closed"
                                        filterExpanded = false
                                    },
                                    text = { Text("Closed") }
                                )
                            }
                        }
                        // Now we can sort it by the dropdowns
                        ExposedDropdownMenuBox(
                            expanded = sortExpanded,
                            onExpandedChange = { sortExpanded = !sortExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            TextField(
                                value = selectedSort,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sort reports by") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = sortExpanded)
                                },
                                colors = ExposedDropdownMenuDefaults.textFieldColors(),
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        selectedSort = "Most Recent"
                                        sortExpanded = false
                                    },
                                    text = { Text("Most Recent") }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        selectedSort = "Oldest"
                                        sortExpanded = false
                                    },
                                    text = { Text("Oldest") }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        selectedSort = "A-Z"
                                        sortExpanded = false
                                    },
                                    text = { Text("A-Z") }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        selectedSort = "Z-A"
                                        sortExpanded = false
                                    },
                                    text = { Text("Z-A") }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sortedReports) { report ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                                .clickable {
                                    navController.navigate("viewReport/${report.id}")
                                },
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(text = "Title: ${report.title}")
                                Text(text = "Furniture: ${viewModel.getItemDescription(report.item)}")
                                Text(text = "Date: ${report.create_at?.let { viewModel.formatTimestamp(it) } ?: "N/A"}")
                                Text(text = "Status: ${viewModel.getViewDashboardDescription(report.status)}")
                            }
                        }
                    }
                }

                if (reports.isEmpty()) {
                    Text(text = "You have no reports", modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

@Composable
fun UserAccountScreen(navController: NavHostController, viewModel: SupabaseViewModel = viewModel()) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun isValidEmail(email: String): Boolean {
        return PatternsCompat.EMAIL_ADDRESS.matcher(email).matches()
    }

    LaunchedEffect(Unit) {
        viewModel.fetchUserProfile(client.auth.currentSessionOrNull()?.user?.id.orEmpty())
    }

    val displayName by viewModel.displayName
    val userPhoneNumber by viewModel.phoneNumber
    val fetchedUserEmail by viewModel.email

    LaunchedEffect(displayName, userPhoneNumber, fetchedUserEmail) {
        name = displayName
        phoneNumber = userPhoneNumber
        userEmail = fetchedUserEmail
    }

    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Change Password") },
            text = { Text("Are you sure you want to change your password?") },
            confirmButton = {
                Button(onClick = {
                    showDialog = false
                    navController.navigate("change_password")
                }) {
                    Text("Yes", color = Color.White)
                }
            },
            dismissButton = {
                Button(onClick = { showDialog = false }) {
                    Text("No", color = Color.White)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // The background image displayed here
        Image(
            painter = painterResource(id = R.drawable.background_image), // Proceed to now replace it with your new relevant name of image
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
            Text(
                text = "Account Details",
                style = MaterialTheme.typography.displayLarge, // Any adjustments can be made as seen fit
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 50) {
                        name = it
                    }
                },
                placeholder = { Text(text = "Name") },
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    if (it.length <= 15 && it.all { char -> char.isDigit() }) {
                        phoneNumber = it
                    }
                },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
                placeholder = { Text(text = "Phone Number") },
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = userEmail,
                onValueChange = {
                    if (it.length <= 50) {
                        userEmail = it
                    }
                },
                placeholder = { Text(text = "Email") },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth(0.8f),
                singleLine = true,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    when {
                        name.isEmpty() || phoneNumber.isEmpty() || userEmail.isEmpty() -> message = "All fields must be filled"
                        phoneNumber.length < 9 -> message = "Phone number must be at least 9 digits"
                        !isValidEmail(userEmail) -> message = "Invalid email format"
                        else -> {
                            val userId = client.auth.currentSessionOrNull()?.user?.id.orEmpty()
                            if (userId.isNotEmpty()) {
                                viewModel.updateUserInfo(userId, name, phoneNumber, userEmail,
                                    onSuccess = {
                                        Toast.makeText(context, "Information updated successfully", Toast.LENGTH_SHORT).show()
                                        message = ""
                                    },
                                    onError = { error ->
                                        message = "Error updating information: $error"
                                    }
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Update Basic Information", color = Color.White)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showDialog = true },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Change Password", color = Color.White)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { navController.navigate("dashboard") },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Back", color = Color.White)
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = if (message == "Information updated successfully") Color.Green else Color.Red,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.8f)
                )
            }
        }
    }
}
