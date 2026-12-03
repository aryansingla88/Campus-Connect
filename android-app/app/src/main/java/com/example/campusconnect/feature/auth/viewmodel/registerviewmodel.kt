package com.example.campusconnect.feature.auth.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.campusconnect.feature.metadata.courses.Course
import com.example.campusconnect.feature.metadata.courses.CourseRepositoryProvider
import com.example.campusconnect.feature.auth.data.repo.ApiAuthRepository
import com.example.campusconnect.feature.auth.data.repo.AuthRepository
import com.example.campusconnect.feature.auth.data.remote.request.RegisterRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import com.example.campusconnect.feature.auth.data.google.GoogleEmailVerificationResult
import com.example.campusconnect.feature.auth.data.google.GoogleEmailVerifier
import kotlinx.coroutines.flow.asStateFlow

class RegisterViewModel(application: Application)
    : AndroidViewModel(application) {

    private val courseRepository =
        CourseRepositoryProvider.getRepository(
            application.applicationContext
        )

    private val authRepository: AuthRepository =
        ApiAuthRepository()


    // username
    /*
    Everything has a MutableStateFlow and a StateFlow because:
    private writable state+public read-only state
    Both point to SAME object.
     */
    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username

    // email

    private val _rollNumber = MutableStateFlow("")
    val rollNumber: StateFlow<String> = _rollNumber
    private val _emailVerified =
        MutableStateFlow(false)

    val emailVerified:
            StateFlow<Boolean> =
        _emailVerified

    // null until Google verification identifies the account type.
    private val _isStudentAccount = MutableStateFlow<Boolean?>(null)
    val isStudentAccount: StateFlow<Boolean?> = _isStudentAccount

    private val _googleIdToken =
        MutableStateFlow<String?>(null)

    val googleIdToken:
            StateFlow<String?> =
        _googleIdToken

    // password

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password

    // confirm password

    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword

    // real name

    private val _realName = MutableStateFlow("")
    val realName: StateFlow<String> = _realName

    // course

    private val _courses =
        MutableStateFlow<List<Course>>(emptyList())

    val courses =
        _courses.asStateFlow()

    private val _selectedCourse =
        MutableStateFlow<Course?>(null)

    val selectedCourse =
        _selectedCourse.asStateFlow()

    init {
        loadCourses()
    }

    // admission year
    private val _admissionYear = MutableStateFlow("")
    val admissionYear: StateFlow<String> = _admissionYear

    // gender

    private val _gender = MutableStateFlow("")
    val gender: StateFlow<String> = _gender

    // dob

    private val _dob = MutableStateFlow("")
    val dob: StateFlow<String> = _dob



    //warning
    private val _messageEvent =
        MutableSharedFlow<String>()

    val messageEvent =
        _messageEvent.asSharedFlow()

    // registration status

    private val _registerSuccess = MutableStateFlow(false)
    val registerSuccess: StateFlow<Boolean> = _registerSuccess

    // =========================
    // course loading
    // =========================

    private fun loadCourses() {
        viewModelScope.launch {
            _courses.value = courseRepository.getAllCourses()
        }
    }

    // =========================
    // field update functions
    // =========================

    fun onUsernameChange(value: String) {

        val filtered = value.filter {

            it.isLetterOrDigit() || it == '_'
        }

        if (filtered.length <= 20) {

            _username.value = filtered
        }
    }

    fun onRollNumberChange(value: String) {
        // Numeric local parts are students; non-numeric local parts are teachers.
        val filtered = value.filter {
            it.isLetterOrDigit() || it == '.' || it == '_' || it == '-'
        }.take(64)

        if (filtered != _rollNumber.value) {
            _rollNumber.value = filtered
            _emailVerified.value = false
            _googleIdToken.value = null
            _isStudentAccount.value = null
        }
    }

    fun onPasswordChange(value: String) {

        if (value.length <= 16) {

            _password.value = value
        }
    }

    fun onConfirmPasswordChange(value: String) {

        if (value.length <= 16) {

            _confirmPassword.value = value
        }
    }

    fun onRealNameChange(value: String) {

        val filtered = value

            .filter {

                it.isLetter() || it == ' '
            }

            .lowercase()

            .take(30)

        _realName.value = filtered
    }

    fun onCourseChange(value: Course){
        _selectedCourse.value = value
    }

    fun onAdmissionYearChange(value: String) {
        _admissionYear.value = value
    }

    fun onGenderChange(value: String) {
        _gender.value = value
    }

    fun onDobChange(value: String) {
        _dob.value = value
    }

    // =========================
    // register function
    // =========================

    fun register() {
        val username = _username.value.trim()
        val identifier = _rollNumber.value.trim()
        val email = "$identifier@nitkkr.ac.in"
        val password = _password.value
        val confirmPassword = _confirmPassword.value
        val student = _isStudentAccount.value == true

        val realName = _realName.value.trim()
        val selectedCourse = _selectedCourse.value
        val admissionYear = _admissionYear.value.trim()
        val gender = _gender.value.trim()
        val dob = _dob.value.trim()

        fun reject(message: String) {
            viewModelScope.launch { _messageEvent.emit(message) }
        }

        if (!_emailVerified.value || _googleIdToken.value.isNullOrBlank()) {
            reject("Verify your institutional email first")
            return
        }

        if (!Regex("^[A-Za-z0-9_]{6,20}$").matches(username)) {
            reject("Username must be 6-20 chars with letters, numbers or underscore")
            return
        }

        val passwordRegex = Regex("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@#\\$%^&+=!]).{8,16}$")
        if (!passwordRegex.matches(password)) {
            reject("Password must contain uppercase, lowercase, number and special character. Should have 8-16 length.")
            return
        }
        if (password != confirmPassword) {
            reject("Passwords do not match")
            return
        }

        var backendDob: String? = null
        if (student) {
            if (realName.isEmpty()) { reject("Enter your real name"); return }
            if (selectedCourse == null) { reject("Select course"); return }
            if (admissionYear.isEmpty()) { reject("Select admission year"); return }
            if (gender.isEmpty()) { reject("Select gender"); return }
            if (dob.isEmpty()) { reject("Enter DOB"); return }

            backendDob = try {
                val parts = dob.split("/")
                require(parts.size == 3)
                String.format("%04d-%02d-%02d", parts[2].toInt(), parts[1].toInt(), parts[0].toInt())
            } catch (_: Exception) {
                reject("Invalid DOB")
                return
            }
        }

        val request = RegisterRequest(
            username = username,
            email = email,
            password = password,
            fullName = if (student) realName else "A",
            courseId = if (student) selectedCourse?.courseId else null,
            admissionYear = if (student) admissionYear.toIntOrNull() else null,
            gender = if (student) gender else null,
            dob = backendDob,
            rollNumber = if (student) identifier else null,
            googleIdToken = _googleIdToken.value!!
        )

        viewModelScope.launch {
            authRepository.register(request)
                .onSuccess {
                    _registerSuccess.value = true
                    _messageEvent.emit("Registration successful")
                }
                .onFailure { error ->
                    _messageEvent.emit(error.message ?: "Registration failed")
                }
        }
    }

    fun verifyGoogleEmail(context: Context) {

        Log.e("TEST_AUTH", "VERIFY GOOGLE EMAIL FUNCTION ENTERED")

        val identifier = _rollNumber.value.trim()

        if (identifier.isEmpty() || !Regex("^[A-Za-z0-9._-]+$").matches(identifier)) {
            viewModelScope.launch {
                _messageEvent.emit("Enter a valid institutional email prefix")
            }
            return
        }

        viewModelScope.launch {

            Log.d("GOOGLE_FLOW", "4. Calling GoogleEmailVerifier.verify()")

            when (
                val result =
                    GoogleEmailVerifier.verify(context)
            ) {

                is GoogleEmailVerificationResult.Success -> {

                    if (_rollNumber.value.trim() != identifier) {
                        _messageEvent.emit("Email changed. Please verify again.")
                        return@launch
                    }

                    val expectedEmail =
                        "$identifier@nitkkr.ac.in"

                    if (
                        result.email.equals(
                            expectedEmail,
                            ignoreCase = true
                        )
                    ) {

                        _googleIdToken.value =
                            result.idToken

                        _emailVerified.value =
                            true
                        _isStudentAccount.value = identifier.matches(Regex("^[0-9]+$"))

                        _messageEvent.emit(
                            "Email verified successfully"
                        )

                    } else {

                        _googleIdToken.value =
                            null

                        _emailVerified.value =
                            false
                        _isStudentAccount.value = null

                        _messageEvent.emit(
                            "Google account does not match $expectedEmail"
                        )
                    }
                }

                is GoogleEmailVerificationResult.Failure -> {

                    _googleIdToken.value = null

                    _emailVerified.value = false
                    _isStudentAccount.value = null

                    _messageEvent.emit(
                        result.message
                    )
                }

                GoogleEmailVerificationResult.Cancelled -> {

                    _messageEvent.emit(
                        "Google verification cancelled"
                    )
                }
            }
        }
    }
}