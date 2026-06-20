package com.example.roadreportapplication

import android.content.Context
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roadreportapplication.data.model.UserState
import com.example.roadreportapplication.data.network.SupabaseClient.client
import com.example.roadreportapplication.utils.SharedPreferenceHelper
import io.github.jan.supabase.gotrue.OtpType
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.withContext

class SupabaseViewModel : ViewModel() {
    private val _userState = mutableStateOf<UserState>(UserState.Loading)
    val userState: State<UserState> = _userState

    fun signUp(
        context: Context,
        userEmail: String,
        userPassword: String,
        userDisplayName: String,
        userPhoneNumber: String,
        onOtpSent: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _userState.value = UserState.Loading
            try {
                client.auth.signUpWith(Email) {
                    email = userEmail
                    password = userPassword
                    data = buildJsonObject {
                        put("display_name", userDisplayName)
                        put("phone", userPhoneNumber)
                    }
                }
                saveToken(context)
                onOtpSent()
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
                onError(e.message ?: "Unknown error")
            }
        }
    }

    private fun saveToken(context: Context) {
        viewModelScope.launch {
            val accessToken = client.auth.currentAccessTokenOrNull()
            val sharedPref = SharedPreferenceHelper(context)
            sharedPref.saveStringData("accessToken", accessToken)
        }
    }

    private fun getToken(context: Context): String? {
        val sharedPref = SharedPreferenceHelper(context)
        return sharedPref.getStringData("accessToken")
    }

    fun login(context: Context, userEmail: String, userPassword: String) {
        viewModelScope.launch {
            _userState.value = UserState.Loading
            try {
                client.auth.signInWith(Email) {
                    email = userEmail
                    password = userPassword
                }
                saveToken(context)
                _userState.value = UserState.Success("Logged in successfully!")
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
            }
        }
    }

    fun logout(context: Context) {
        val sharedPref = SharedPreferenceHelper(context)
        viewModelScope.launch {
            _userState.value = UserState.Loading
            try {
                client.auth.signOut()
                sharedPref.clearPreferences()
                _userState.value = UserState.Success("Logged out successfully!")
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
            }
        }
    }

    fun isUserLoggedIn(context: Context) {
        viewModelScope.launch {
            try {
                val token = getToken(context)
                if (token.isNullOrEmpty()) {
                    _userState.value = UserState.Error("User is not logged in!")
                } else {
                    client.auth.retrieveUser(token)
                    client.auth.refreshCurrentSession()
                    saveToken(context)
                    _userState.value = UserState.Success("User is already logged in!")
                }
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
            }
        }
    }

    fun sendForgotPasswordOTP(userEmail: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                client.auth.resetPasswordForEmail(userEmail)
                onResult("OTP sent to your email")
            } catch (e: Exception) {
                onResult("Error: ${e.message}")
            }
        }
    }

    fun verifyOTP(userEmail: String, otp: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                client.auth.verifyEmailOtp(
                    type = OtpType.Email.EMAIL,
                    email = userEmail,
                    token = otp
                )
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun updatePassword(newPassword: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                client.auth.updateUser {
                    password = newPassword
                }
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun createReport(
        mobileUser: String,
        title: String,
        description: String,
        address: String,
        coordinate: String,
        item: Int,
        imageUrls: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                client.postgrest["report"].insert(buildJsonObject {
                    put("mobile_user", mobileUser)
                    put("title", title)
                    put("description", description)
                    put("address", address)
                    put("coordinate", coordinate)
                    put("item", item)
                    put("service", -1)
                    put("status", 5)
                    put("status_by", -1)
                    put("image_URLs", imageUrls.ifEmpty { "" })
                })
                _userState.value = UserState.Success("Report created successfully!")
                Log.d("SupabaseViewModel", "Report created successfully.")
                onSuccess()
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
                Log.e("SupabaseViewModel", "Error creating report: ${e.message}")
            }
        }
    }
    
    fun insertImagesForLastReport(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // Retrieve the last created report
                val lastReport = client.postgrest["report"].select(columns = Columns.list("id", "mobile_user", "service", "item", "title", "description", "create_at", "address", "coordinate", "status", "status_at", "status_by", "image_URLs")) {
                    order(column = "id", order = Order.DESCENDING)
                    limit(count = 1)
                }.decodeSingle<Report>()

                val reportId = lastReport.id
                val images = lastReport.image_URLs

                if (images.isNullOrEmpty()) {
                    Log.e("SupabaseViewModel", "No images found in the last report.")
                    onError("No images found in the last report.")
                    return@launch
                }

                // Loop through each image URL and insert into the upload_file table
                images.split("||").forEach { imageUrl ->
                    val filename = imageUrl.substringAfterLast("/")
                    val filetype = filename.substringAfterLast(".")

                    client.postgrest["upload_file"].insert(buildJsonObject {
                        put("reportid", reportId)
                        put("filename", filename)
                        put("url", imageUrl)
                        put("filetype", filetype)
                    })
                }

                onSuccess()
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error inserting images for last report: ${e.message}")
                onError(e.message ?: "Unknown error")
            }
        }
    }

    fun uploadFile(bucketName: String, fileName: String, byteArray: ByteArray, onSuccess: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { // We are making sure that it runs on the relevant IO dispatcher
            try {
                _userState.value = UserState.Loading
                val bucket = client.storage[bucketName]
                val fileExtension = ".jpg"
                val finalFileName = if (fileName.endsWith(fileExtension, ignoreCase = true)) {
                    fileName
                } else {
                    "$fileName$fileExtension"
                }
                Log.d("SupabaseViewModel", "Uploading file $finalFileName to $bucketName")
                bucket.upload(finalFileName, byteArray, true)
                val url = bucket.publicUrl(finalFileName)
                Log.d("SupabaseViewModel", "File uploaded successfully: $url")
                withContext(Dispatchers.Main) {
                    onSuccess(url)
                    _userState.value = UserState.Success("File uploaded successfully!")
                }
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error uploading file: ${e.message}")
                withContext(Dispatchers.Main) {
                    _userState.value = UserState.Error("Error: ${e.message}")
                }
            }
        }
    }

    fun deleteFile(bucketName: String, fileName: String) {
        viewModelScope.launch {
            try {
                val bucket = client.storage[bucketName]
                bucket.delete(fileName)
                _userState.value = UserState.Success("File deleted successfully!")
            } catch (e: Exception) {
                _userState.value = UserState.Error("Error: ${e.message}")
            }
        }
    }

    fun getItemDescription(item: Int): String {
        return when (item) {
            3 -> "Hazard"
            6 -> "Directional Signs"
            7 -> "Regulatory Signs"
            8 -> "Warning Signs"
            9 -> "Informational Signs"
            5 -> "Pothole"
            10 -> "Crack"
            11 -> "Depression"
            12 -> "Root Intrusion"
            4 -> "Speed Bump"
            2 -> "Speed Hump"
            13 -> "Road Marks"
            1 -> "Traffic Light"
            14 -> "Light Pole"
            16 -> "Road Stud"
            15 -> "Delineator"
            17 -> "Road Barriers"
            18 -> "Bollards"
            19 -> "Road Curb"
            20 -> "Concrete Barrier"
            21 -> "Crash Cushion"
            22 -> "Rolling Barrier"
            23 -> "Metal Guardrail"
            24 -> "Traffic Cone"
            25 -> "Bus Stop"
            26 -> "Trash Bin"
            27 -> "Bench"
            28 -> "Public Restroom"
            29 -> "Phone Booth"
            30 -> "Bicycle Rack"
            31 -> "Other/Unknown"
            else -> "Unknown"
        }
    }

    fun getViewReportStatusDescription(status: Int): String {
        return when (status) {
            5 -> "Report is being processed"
            6 -> "Reported problem is being verified to be real"
            17 -> "Report has been marked as spam"
            11 -> "Reported problem has been verified to be real"
            16 -> "Reported problem has been resolved"
            15 -> "Report has been cancelled by the user" // This shows the message regarding the updated status
            else -> "Unknown status"
        }
    }

    fun getViewDashboardDescription(status: Int): String {
        return when (status) {
            5 -> "Processing"
            6 -> "Verifying"
            17 -> "Marked as Spam"
            11 -> "Verified as real"
            16 -> "Completed"
            15 -> "Cancelled" // This shows the message regarding the updated status
            else -> "Unknown status"
        }
    }

    private fun getMonthName(month: Int): String {
        return when (month) {
            1 -> "January"
            2 -> "February"
            3 -> "March"
            4 -> "April"
            5 -> "May"
            6 -> "June"
            7 -> "July"
            8 -> "August"
            9 -> "September"
            10 -> "October"
            11 -> "November"
            12 -> "December"
            else -> "Unknown"
        }
    }

    fun formatTimestamp(timestamp: String): String {
        // Here we have to define regex in order to match the relevant timestamps
        val regexWithNano = Regex("""(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2}:\d{2}\.\d{1,6})([+-]\d{2}:\d{2})""")
        val regexWithoutNano = Regex("""(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2}:\d{2})([+-]\d{2}:\d{2})""")

        // Then proceed to using regex in order to extract relevant information
        val matchResultWithNano = regexWithNano.matchEntire(timestamp)
        val matchResultWithoutNano = regexWithoutNano.matchEntire(timestamp)

        val datePart: String
        val timePart: String
        val offsetPart: String

        if (matchResultWithNano != null) {
            datePart = matchResultWithNano.groupValues[1]
            timePart = matchResultWithNano.groupValues[2]
            offsetPart = matchResultWithNano.groupValues[3]
        } else if (matchResultWithoutNano != null) {
            datePart = matchResultWithoutNano.groupValues[1]
            timePart = matchResultWithoutNano.groupValues[2]
            offsetPart = matchResultWithoutNano.groupValues[3]
        } else {
            // In case we encounter an invalid timestamp format we need to handle it
            return "Invalid timestamp format"
        }

        // Proceed to work on extracting the specified year and month as well as the day from the relevant datePart
        val (year, month, day) = datePart.split("-").map { it.toInt() }

        // Proceed to work on extracting the specified hour and minute as well as the seconds from the relevant timePart
        val timeComponents = timePart.split(":")
        val hour = timeComponents[0].toInt()
        val minute = timeComponents[1].toInt()

        // We can now proceed to add the offset in adjusting the hour
        val offsetHours = offsetPart.substring(1, 3).toInt()
        val adjustedHour = (hour + offsetHours) % 24

        // We can now proceed to relevant time format
        val amPm = if (adjustedHour >= 12) "PM" else "AM"
        val formattedHour = if (adjustedHour % 12 == 0) 12 else adjustedHour % 12

        // Here we create the formatted date as well as time string
        val formattedTime = String.format("%02d:%02d %s", formattedHour, minute, amPm)
        val formattedDate = "$day ${getMonthName(month)} $year"

        return "$formattedTime on $formattedDate"
    }

    fun getReportById(reportId: Int, onResult: (Report?) -> Unit) {
        viewModelScope.launch {
            try {
                val result = client.from("report").select(columns = Columns.list("id", "mobile_user", "service", "item", "title", "description", "create_at", "address", "coordinate", "status", "status_at", "status_by", "image_URLs")) {
                    filter { eq("id", reportId) }
                }.decodeSingleOrNull<Report>()
                withContext(Dispatchers.Main) {
                    onResult(result)
                }
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error fetching report: ${e.message}")
                withContext(Dispatchers.Main) {
                    onResult(null)
                }
            }
        }
    }

    fun updateReportStatus(reportId: Int, newStatus: Int, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                client.postgrest["report"].update(buildJsonObject {
                    put("status", newStatus)
                }) {
                    filter { eq("id", reportId) }
                }
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Unknown error")
                }
            }
        }
    }

    private val _displayName = mutableStateOf("")
    val displayName: State<String> = _displayName

    fun fetchDisplayName(userId: String) {
        viewModelScope.launch {
            try {
                val result = client.from("mobile_user").select(columns = Columns.list("display_name")) {
                    filter { eq("id", userId) }
                }.decodeSingleOrNull<Map<String, String>>()

                val name = result?.get("display_name") ?: "we had a problem loading your information, please restart the application. Have no worries as you will remain logged in."
                withContext(Dispatchers.Main) {
                    _displayName.value = name
                }
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error fetching display name: ${e.message}")
                withContext(Dispatchers.Main) {
                    _displayName.value = "Error fetching name"
                }
            }
        }
    }

    private val _phoneNumber = mutableStateOf("")
    val phoneNumber: State<String> = _phoneNumber

    private val _email = mutableStateOf("")
    val email: State<String> = _email

    fun fetchUserProfile(userId: String) {
        viewModelScope.launch {
            try {
                val result = client.from("mobile_user").select(columns = Columns.list("display_name", "phone", "user_email")) {
                    filter { eq("id", userId) }
                }.decodeSingleOrNull<Map<String, String>>()

                val name = result?.get("display_name") ?: "we had a problem loading your information, please restart the application. Have no worries as you will remain logged in."
                val phone = result?.get("phone") ?: ""
                val email = result?.get("user_email") ?: "" // Changed to "user_email"

                withContext(Dispatchers.Main) {
                    _displayName.value = name
                    _phoneNumber.value = phone
                    _email.value = email
                }
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error fetching user profile: ${e.message}")
                withContext(Dispatchers.Main) {
                    _displayName.value = "Error fetching name"
                    _phoneNumber.value = ""
                    _email.value = ""
                }
            }
        }
    }

    fun updateUserInfo(userId: String, newName: String, newPhone: String, newEmail: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val updateObject = buildJsonObject {
                    put("display_name", newName)
                    put("phone", newPhone)
                    put("user_email", newEmail) // user_email is now to be used here and hence updated
                }
                Log.d("UpdateUserInfo", "Update Object: $updateObject")
                client.from("mobile_user").update(updateObject) {
                    filter { eq("id", userId) }
                }
                withContext(Dispatchers.Main) {
                    _displayName.value = newName
                    _phoneNumber.value = newPhone
                    _email.value = newEmail
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.e("SupabaseViewModel", "Error updating user info: ${e.message}")
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Unknown error")
                }
            }
        }
    }

    fun updateReport(
        reportId: Int,
        mobileUser: String,
        title: String,
        description: String,
        address: String,
        coordinate: String,
        item: Int,
        imageUrls: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                // Here we actually have updates regarding informations relevant to report
                client.postgrest["report"].update(buildJsonObject {
                    put("mobile_user", mobileUser)
                    put("title", title)
                    put("description", description)
                    put("address", address)
                    put("coordinate", coordinate)
                    put("item", item)
                    put("image_URLs", imageUrls.ifEmpty { "" })
                }) {
                    filter { eq("id", reportId) }
                }

                // The relevant existing images are to be deleted
                client.postgrest["upload_file"].delete {
                    filter { eq("reportid", reportId) }
                }

                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Unknown error")
            }
        }
    }

    fun insertImagesForUpdatedReport(reportId: Int, imageUrls: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val images = imageUrls.split("||")
                if (images.isEmpty()) {
                    onError("No images found in the updated report.")
                    return@launch
                }

                // Will then cycle through each image URL via loop and then proceed to insert it into the table of upload_file
                images.forEach { imageUrl ->
                    val filename = imageUrl.substringAfterLast("/")
                    val filetype = filename.substringAfterLast(".")

                    client.postgrest["upload_file"].insert(buildJsonObject {
                        put("reportid", reportId)
                        put("filename", filename)
                        put("url", imageUrl)
                        put("filetype", filetype)
                    })
                }

                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Unknown error")
            }
        }
    }

}
