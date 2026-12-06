package com.example.campusconnect.feature.auth.ui

import com.example.campusconnect.core.components.FloatingMessageBanner


import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusconnect.R
import com.example.campusconnect.feature.auth.data.credentials.PasswordCredentialStore
import com.example.campusconnect.feature.auth.viewmodel.RegisterViewModel
import com.example.campusconnect.core.ui.theme.LabelColor
import com.example.campusconnect.core.ui.theme.OrangeLight
import com.example.campusconnect.core.ui.theme.OrangePrimary
import com.example.campusconnect.core.ui.theme.White
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/*
below structure is called a modifier chain-
Modifier
.background()
.padding()
.clickable()*/

/*
STATEFLOW

Use for:

username
password
loading
current screen
verified state

SHAREDFLOW
Use for:

popups
snackbars
toasts
navigation
one-time messages */

// Shared field styling so every text field on this screen matches the login card
private val registerFieldShape = RoundedCornerShape(16.dp)

@Composable
private fun registerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color(0xFFF7F8FB),
    unfocusedContainerColor = Color(0xFFF7F8FB),
    focusedBorderColor = Color(0xFFCDD2DE),
    unfocusedBorderColor = Color(0xFFD5D9E2),
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black,
    disabledContainerColor = Color(0xFFECEFF3),
    disabledBorderColor = Color(0xFFD8DDE4),
    disabledTextColor = Color(0xFF9AA1AA),
    disabledPlaceholderColor = Color(0xFFAAB1BA),
    disabledLeadingIconColor = Color(0xFFADB4BD),
    disabledTrailingIconColor = Color(0xFFADB4BD)
)

@Composable
fun RegisterScreen(

    onRegisterSuccess: () -> Unit,

    onNavigateToLogin: () -> Unit,
    //This composable needs a RegisterViewModel type object and if nobody passes one then, create one manually from android's ViewModel system
    viewModel: RegisterViewModel = viewModel()
) {
    val context =
        LocalContext.current

    val username by viewModel.username.collectAsState()

    val rollNumber by viewModel.rollNumber.collectAsState()
    val emailVerified by
    viewModel.emailVerified
        .collectAsState()
    val isStudentAccount by viewModel.isStudentAccount.collectAsState()
    val password by viewModel.password.collectAsState()
    val confirmPassword by viewModel.confirmPassword.collectAsState()

    val realName by viewModel.realName.collectAsState()

    val courses by viewModel.courses.collectAsState()

    val selectedCourse by
    viewModel.selectedCourse.collectAsState()

    val admissionYear by viewModel.admissionYear.collectAsState()
    val gender by viewModel.gender.collectAsState()
    val dob by viewModel.dob.collectAsState()


    val registerSuccess by viewModel.registerSuccess.collectAsState()
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    var confirmPasswordVisible by remember {
        mutableStateOf(false)
    }
    val shakeOffset = remember {

        Animatable(0f)
    }

    val scope = rememberCoroutineScope()
    var showBanner by remember {

        mutableStateOf(false)
    }

    var bannerMessage by remember {

        mutableStateOf("")
    }


    LaunchedEffect(registerSuccess) {
        if (registerSuccess) {
            // Registration is still the existing full registration flow. Only after
            // it succeeds do we offer to save the newly-created login credentials.
            PasswordCredentialStore.savePassword(context, username.trim(), password)
            onRegisterSuccess()
        }
    }
    LaunchedEffect(Unit) {

        viewModel.messageEvent.collect {

            bannerMessage = it

            showBanner = true
        }
    }

    Box(
        modifier = Modifier
    ) {

        // ───────── BACKGROUND IMAGE ─────────
        Image(
            painter = painterResource(R.drawable.login_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )


        FloatingMessageBanner(

            visible = showBanner,

            message = bannerMessage,

            onDismiss = {

                showBanner = false
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(top = 40.dp, bottom = 24.dp),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ---- White rounded card, matching the login screen ----
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(12.dp, RoundedCornerShape(28.dp))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val topWave = Path().apply {
                                moveTo(size.width * 0.54f, 0f)
                                cubicTo(size.width * 0.68f, size.height * 0.03f, size.width * 0.78f, size.height * 0.14f, size.width, size.height * 0.18f)
                                lineTo(size.width, 0f)
                                close()
                            }
                            drawPath(topWave, Color(0xFFFFD9C6).copy(alpha = 0.48f))
                            val lowerWave = Path().apply {
                                moveTo(size.width * 0.58f, 0f)
                                cubicTo(size.width * 0.70f, size.height * 0.09f, size.width * 0.79f, size.height * 0.34f, size.width, size.height * 0.40f)
                                lineTo(size.width, size.height * 0.50f)
                                cubicTo(size.width * 0.80f, size.height * 0.44f, size.width * 0.72f, size.height * 0.20f, size.width * 0.52f, 0f)
                                close()
                            }
                            drawPath(lowerWave, Color(0xFFFFE9DF).copy(alpha = 0.68f))
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0xFFFFE3D4), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.School, contentDescription = null, tint = Color(0xFFE95B0C), modifier = Modifier.size(27.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Register",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF182235),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Create your Campus Connect account",
                                fontSize = 14.sp,
                                color = Color(0xFF626B7D),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clipToBounds()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))

                    //RegisterTextField is a user defined function defined below
                    // Institutional identity is the first step.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(registerFieldShape)
                            .background(Color(0xFFFFFCFA))
                            .border(1.dp, Color(0xFFFF7A3D), registerFieldShape)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Email, contentDescription = null, tint = Color(0xFF566074), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = rollNumber,
                            onValueChange = viewModel::onRollNumberChange,
                            modifier = Modifier.weight(1f),
                            enabled = !emailVerified,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            textStyle = TextStyle(fontSize = 16.sp, color = Color(0xFF273044)),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (rollNumber.isEmpty()) {
                                        Text(
                                            text = "Email (Roll No.)",
                                            color = Color(0xFF687286),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        Box(Modifier.width(1.dp).height(36.dp).background(Color(0xFFD8DCE4)))
                        Text(
                            text = "@nitkkr.ac.in",
                            color = Color(0xFF273044),
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!emailVerified) {
                        // Original Verify Email interaction: tapping with an empty
                        // institutional email shakes the label instead of doing nothing.
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .graphicsLayer { translationX = shakeOffset.value }
                                .clickable {
                                    Log.d("GOOGLE_FLOW", "Verify Email clicked")
                                    if (rollNumber.isBlank()) {
                                        scope.launch {
                                            repeat(4) {
                                                shakeOffset.animateTo(20f, tween(40))
                                                shakeOffset.animateTo(-20f, tween(40))
                                            }
                                            shakeOffset.animateTo(0f, tween(40))
                                        }
                                        return@clickable
                                    }
                                    Log.d("GOOGLE_FLOW", "2. Institutional email entered, calling ViewModel")
                                    viewModel.verifyGoogleEmail(context)
                                }
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Verify Email", color = Color(0xFFFF6B35), fontSize = 14.sp)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Email Verified",
                                color = Color(0xFF2E7D32),
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = if (isStudentAccount == true) "Student account" else "Teacher account",
                            color = Color(0xFF616161),
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFD7DBE3)))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Account Details",
                            color = Color(0xFF7A8292), fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFD7DBE3)))
                    }
                    if (!emailVerified) {
                        Text(
                            text = "Verify email to unlock",
                            color = Color(0xFF7A8292),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(18.dp))

                    RegisterTextField(
                        value = username,
                        placeholder = "Username",
                        onValueChange = viewModel::onUsernameChange,
                        enabled = emailVerified,
                        leadingIcon = Icons.Outlined.PersonOutline
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    RegisterPasswordField(
                        value = password,
                        placeholder = "Password",
                        passwordVisible = passwordVisible,
                        onVisibilityChange = { passwordVisible = !passwordVisible },
                        onValueChange = viewModel::onPasswordChange,
                        enabled = emailVerified
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    RegisterPasswordField(
                        value = confirmPassword,
                        placeholder = "Confirm Password",
                        passwordVisible = confirmPasswordVisible,
                        onVisibilityChange = { confirmPasswordVisible = !confirmPasswordVisible },
                        onValueChange = viewModel::onConfirmPasswordChange,
                        enabled = emailVerified
                    )

                    if (isStudentAccount != false) {
                        Spacer(modifier = Modifier.height(20.dp))

                        RegisterTextField(
                            value = realName,
                            placeholder = "Real Name",
                            onValueChange = viewModel::onRealNameChange,
                            enabled = emailVerified,
                            leadingIcon = Icons.Outlined.Badge
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DropdownField(
                            value = selectedCourse?.programName ?: selectedCourse?.degree ?: "",
                            placeholder = "Select Course",
                            options = courses.map { it.programName ?: it.degree },
                            onSelected = { selectedName ->
                                courses.firstOrNull {
                                    (it.programName ?: it.degree) == selectedName
                                }?.let(viewModel::onCourseChange)
                            },
                            enabled = emailVerified,
                            leadingIcon = Icons.Outlined.School
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DropdownField(
                            value = admissionYear,
                            placeholder = "Select Admission Year",
                            options = listOf("2026", "2025", "2024", "2023"),
                            onSelected = viewModel::onAdmissionYearChange,
                            enabled = emailVerified,
                            leadingIcon = Icons.Outlined.CalendarMonth
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DropdownField(
                            value = gender,
                            placeholder = "Select Gender",
                            options = listOf("Male", "Female", "Others"),
                            onSelected = viewModel::onGenderChange,
                            enabled = emailVerified,
                            leadingIcon = Icons.Outlined.People
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DobField(
                            value = dob,
                            onDateSelected = viewModel::onDobChange,
                            enabled = emailVerified
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                        }

                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 24.dp)
                            .padding(top = 8.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    Button(
                        onClick = {
                            viewModel.register()
                        },
                        enabled = emailVerified,

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),

                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(0.dp),

                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color(0xFFE5E5E5)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = if (emailVerified) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFF7A1A), Color(0xFFFF6500))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFE5E5E5), Color(0xFFE5E5E5))
                                        )
                                    },
                                    shape = RoundedCornerShape(22.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Register",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row {
                        Text(
                            text = "Already have an account? ",
                            color = Color(0xFF444444),
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Login",
                            color = Color(0xFFFF6B35),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            /*
                            we can make any text clickable by using modifier
                             */
                            modifier = Modifier.clickable {
                                onNavigateToLogin()
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}


@Composable
fun RegisterTextField(
    // parameterName : parameterType
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {

    OutlinedTextField(
        value = value,

        onValueChange = onValueChange,
        //a placeholder defines the text that acts as suggest text.
        placeholder = {
            Text(
                text = placeholder,
                color = if (enabled) Color.Gray else Color(0xFFAAB1BA)
            )
        },

        leadingIcon = leadingIcon?.let { icon ->
            { Icon(icon, contentDescription = null, tint = if (enabled) Color(0xFF566074) else Color(0xFFADB4BD)) }
        },

        singleLine = true,
        enabled = enabled,

        shape = registerFieldShape,

        colors = registerFieldColors(),

        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    )
}

@Composable
fun RegisterPasswordField(

    value: String,

    placeholder: String,

    passwordVisible: Boolean,

    onVisibilityChange: () -> Unit,

    onValueChange: (String) -> Unit,
    enabled: Boolean = true
) {

    OutlinedTextField(
        value = value,

        onValueChange = onValueChange,

        placeholder = {
            Text(
                text = placeholder,
                color = if (enabled) Color.Gray else Color(0xFFAAB1BA)
            )
        },

        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (enabled) Color.Gray else Color(0xFFADB4BD)
            )
        },

        singleLine = true,
        enabled = enabled,

        visualTransformation =

            if (passwordVisible)
                VisualTransformation.None
            else
                PasswordVisualTransformation(),

        trailingIcon = {

            IconButton(
                enabled = enabled,
                onClick = onVisibilityChange
            ) {

                Icon(
                    imageVector =

                        if (passwordVisible)
                            Icons.Default.Visibility
                        else
                            Icons.Default.VisibilityOff,

                    contentDescription =
                        "Password Visibility",

                    tint = if (enabled) Color.Gray else Color(0xFFADB4BD)
                )
            }
        },

        shape = registerFieldShape,

        colors = registerFieldColors(),

        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    )
}
@Composable
fun RollNumberField(
    value: String,
    onValueChange: (String) -> Unit
) {

    Row(
        modifier = Modifier.fillMaxWidth(),

        verticalAlignment = Alignment.CenterVertically
    ) {

        OutlinedTextField(
            value = value,

            onValueChange = onValueChange,

            placeholder = {
                Text("Roll Number", color = Color.Gray)
            },

            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.Gray
                )
            },

            singleLine = true,

            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),

            shape = registerFieldShape,

            colors = registerFieldColors(),

            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "@nitkkr.ac.in",
            color = Color(0xFF616161),
            fontSize = 13.sp
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)

@Composable
fun DropdownField(

    value: String,

    placeholder: String,

    options: List<String>,

    onSelected: (String) -> Unit,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    ExposedDropdownMenuBox(

        expanded = expanded,

        onExpandedChange = {
            if (enabled) expanded = !expanded
        }

    ) {

        OutlinedTextField(

            value = value,

            onValueChange = {},

            readOnly = true,
            enabled = enabled,

            placeholder = {
                Text(
                    placeholder,
                    color = if (enabled) Color.Gray else Color(0xFFAAB1BA)
                )
            },

            leadingIcon = leadingIcon?.let { icon ->
                { Icon(icon, contentDescription = null, tint = if (enabled) Color(0xFF566074) else Color(0xFFADB4BD)) }
            },

            trailingIcon = {
                if (enabled) {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                }
            },

            shape = registerFieldShape,

            colors = registerFieldColors(),

            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = OrangePrimary,
                onPrimary = White,
                primaryContainer = OrangeLight,
                onPrimaryContainer = LabelColor,
                surface = White,
                onSurface = LabelColor,
                surfaceVariant = OrangeLight,
                onSurfaceVariant = LabelColor,
                surfaceTint = White
            )
        ) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item, color = LabelColor) },
                        onClick = {
                            onSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DobField(
    value: String,
    onDateSelected: (String) -> Unit,
    enabled: Boolean = true
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val todayUtc = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val currentYear = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).get(Calendar.YEAR)
    }

    if (showDatePicker) {
        val datePickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = parseRegistrationDate(value),
            yearRange = 1900..currentYear,
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtc
                override fun isSelectableYear(year: Int): Boolean = year <= currentYear
            }
        )

        Dialog(
            onDismissRequest = { showDatePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BoxWithConstraints {
                // Keep the seven-column calendar usable on compact phones while
                // giving the modal visible side margins on regular and wide screens.
                val dialogWidth = minOf(maxWidth, maxOf(336.dp, maxWidth * 0.75f), 420.dp)
                val calendarMaxHeight = (maxHeight - 72.dp).coerceAtLeast(0.dp).coerceAtMost(500.dp)

                Surface(
                    modifier = Modifier
                        .width(dialogWidth)
                        .heightIn(max = maxHeight),
                    shape = RoundedCornerShape(24.dp),
                    color = White,
                    shadowElevation = 8.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DatePicker(
                            state = datePickerState,
                            title = null,
                            headline = null,
                            showModeToggle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = calendarMaxHeight),
                            colors = DatePickerDefaults.colors(
                                containerColor = White,
                                weekdayContentColor = LabelColor,
                                subheadContentColor = LabelColor,
                                dayContentColor = LabelColor,
                                selectedDayContainerColor = OrangePrimary,
                                selectedDayContentColor = White,
                                todayContentColor = OrangePrimary,
                                todayDateBorderColor = OrangePrimary,
                                selectedYearContainerColor = OrangePrimary,
                                selectedYearContentColor = White
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showDatePicker = false }) {
                                Text("Cancel", color = OrangePrimary)
                            }
                            TextButton(
                                onClick = {
                                    datePickerState.selectedDateMillis?.let { selectedDateMillis ->
                                        val selectedDate = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                            timeInMillis = selectedDateMillis
                                        }
                                        onDateSelected(
                                            "${selectedDate.get(Calendar.DAY_OF_MONTH)}/${selectedDate.get(Calendar.MONTH) + 1}/${selectedDate.get(Calendar.YEAR)}"
                                        )
                                    }
                                    showDatePicker = false
                                }
                            ) {
                                Text("OK", color = OrangePrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            placeholder = {
                Text(
                    "Select DOB",
                    color = if (enabled) Color.Gray else Color(0xFFAAB1BA)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = if (enabled) Color.Gray else Color(0xFFADB4BD)
                )
            },
            shape = registerFieldShape,
            colors = registerFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable {
                        showDatePicker = true
                    }
            )
        }
    }
}

private fun parseRegistrationDate(value: String): Long? {
    val parts = value.split('/').mapNotNull(String::toIntOrNull)
    if (parts.size != 3) return null

    val (day, month, year) = parts
    return runCatching {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
        }.timeInMillis
    }.getOrNull()
}
