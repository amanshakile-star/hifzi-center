package com.example.myapplication.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.myapplication.auth.PasswordPolicy
import com.example.myapplication.auth.PasswordStrengthSection
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.ui.components.HifziAvatar
import com.example.myapplication.ui.components.displayTitle
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.SabqiColor
import com.example.myapplication.ui.theme.TextSecondaryLight
import kotlinx.coroutines.launch

/**
 * Universal Profile, Personal Info, Honest Photo Status, and Real Firebase Re-auth Password Change
 * screen shared across Student, Teacher, and Teacher Manager roles.
 */
@Composable
fun UserProfileScreen(
    currentUser: User,
    assignedTeacher: User? = null,
    authRepository: AuthRepository,
    onUserUpdated: (User) -> Unit,
    onSignOut: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    var fullName by remember(currentUser.id) { mutableStateOf(currentUser.name) }
    var phoneNumber by remember(currentUser.id) { mutableStateOf(currentUser.phoneNumber) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var profileFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(currentUser.name, currentUser.phoneNumber) {
        if (!isSavingProfile) {
            fullName = currentUser.name
            phoneNumber = currentUser.phoneNumber
        }
    }

    // Real Firebase Auth password change form state (hidden until user taps Change Password)
    val hasPasswordSignIn = remember(currentUser.id) { authRepository.hasPasswordProvider() }
    var isPasswordFormExpanded by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var isChangingPassword by remember { mutableStateOf(false) }
    var passwordFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        if (onBack != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Account & Profile • الملف الشخصي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Card
            item {

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HifziAvatar(user = currentUser, size = 82.dp)

                    Text(
                        text = currentUser.name.ifBlank { "Hifzi User" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = currentUser.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = currentUser.role.displayTitle(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SabqiColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = currentUser.status,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SabqiColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (currentUser.role == UserRole.STUDENT) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Halaqah", style = MaterialTheme.typography.labelSmall, color = TextSecondaryLight)
                                Text(
                                    text = currentUser.studentProfile?.assignedGroup?.ifBlank { "General Halaqah" }
                                        ?: "General Halaqah",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Assigned Teacher", style = MaterialTheme.typography.labelSmall, color = TextSecondaryLight)
                                Text(
                                    text = assignedTeacher?.name ?: "Pending Assignment",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honest Zero-Cost Profile Photo Status Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldAccent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, null, tint = GoldAccent)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Profile Photo (Zero-Cost Spark Mode)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your Islamic emerald-gold initials badge is active. Cloud image upload requires Firebase Cloud Storage (Blaze billing plan; currently unprovisioned on this free Spark project).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryLight
                        )
                    }
                }
            }
        }

        // Edit Personal Information
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Personal Details • البيانات الشخصية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    profileFeedback?.let { (isOk, msg) ->
                        FeedbackBanner(isSuccess = isOk, message = msg)
                    }

                    Button(
                        enabled = !isSavingProfile,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            isSavingProfile = true
                            profileFeedback = null
                            scope.launch {
                                val res = authRepository.updateCurrentUserProfile(fullName, phoneNumber)
                                isSavingProfile = false
                                res.fold(
                                    onSuccess = { updated ->
                                        onUserUpdated(updated)
                                        profileFeedback = true to "Profile updated successfully in Firebase."
                                    },
                                    onFailure = { err ->
                                        profileFeedback = false to (err.message ?: "Failed to update profile.")
                                    }
                                )
                            }
                        }
                    ) {
                        if (isSavingProfile) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Save Personal Info")
                    }
                }
            }
        }

        // Real Firebase Auth Password Change (Collapsed behind Change Password button until opened)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.LockReset, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = "Password & Security • الأمان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hasPasswordSignIn) "Protected by Firebase Authentication"
                                    else "Signed in via Google Account",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryLight
                                )
                            }
                        }

                        if (hasPasswordSignIn && !isPasswordFormExpanded) {
                            OutlinedButton(
                                onClick = {
                                    isPasswordFormExpanded = true
                                    passwordFeedback = null
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Change Password", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    passwordFeedback?.let { (isOk, msg) ->
                        FeedbackBanner(isSuccess = isOk, message = msg)
                    }

                    if (!hasPasswordSignIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Info, null, tint = TextSecondaryLight, modifier = Modifier.size(15.dp))
                            Text(
                                text = "This account authenticates through Google Sign-In.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                        }
                    }

                    AnimatedVisibility(visible = hasPasswordSignIn && isPasswordFormExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Update Password",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { showPasswords = !showPasswords }) {
                                    Icon(
                                        imageVector = if (showPasswords) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPasswords) "Hide passwords" else "Show passwords"
                                    )
                                }
                            }

                            val transformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()

                            OutlinedTextField(
                                value = currentPassword,
                                onValueChange = {
                                    currentPassword = it
                                    passwordFeedback = null
                                },
                                label = { Text("Current Password") },
                                visualTransformation = transformation,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = {
                                    newPassword = it
                                    passwordFeedback = null
                                },
                                label = { Text("New Password") },
                                visualTransformation = transformation,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            PasswordStrengthSection(password = newPassword)

                            val mismatch = confirmPassword.isNotEmpty() && confirmPassword != newPassword
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    passwordFeedback = null
                                },
                                label = { Text("Confirm New Password") },
                                isError = mismatch,
                                supportingText = if (mismatch) {
                                    { Text("Passwords do not match.") }
                                } else null,
                                visualTransformation = transformation,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    enabled = !isChangingPassword,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        currentPassword = ""
                                        newPassword = ""
                                        confirmPassword = ""
                                        passwordFeedback = null
                                        isPasswordFormExpanded = false
                                    }
                                ) {
                                    Text("Cancel")
                                }

                                Button(
                                    enabled = !isChangingPassword,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.3f),
                                    onClick = {
                                        if (currentPassword.isBlank()) {
                                            passwordFeedback = false to "Please enter your current password."
                                            return@Button
                                        }
                                        val validation = PasswordPolicy.validate(newPassword)
                                        if (!validation.isAccepted) {
                                            passwordFeedback = false to validation.failureSummary
                                            return@Button
                                        }
                                        if (newPassword != confirmPassword) {
                                            passwordFeedback = false to "New passwords do not match."
                                            return@Button
                                        }
                                        isChangingPassword = true
                                        passwordFeedback = null
                                        scope.launch {
                                            val res = authRepository.reauthenticateAndChangePassword(
                                                currentPassword = currentPassword,
                                                newPassword = newPassword
                                            )
                                            isChangingPassword = false
                                            res.fold(
                                                onSuccess = {
                                                    currentPassword = ""
                                                    newPassword = ""
                                                    confirmPassword = ""
                                                    isPasswordFormExpanded = false
                                                    passwordFeedback = true to "Password updated in Firebase Authentication."
                                                },
                                                onFailure = { err ->
                                                    passwordFeedback = false to (err.message ?: "Password update failed.")
                                                }
                                            )
                                        }
                                    }
                                ) {
                                    if (isChangingPassword) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text("Save Password")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Action
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

@Composable
private fun FeedbackBanner(isSuccess: Boolean, message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSuccess) SabqiColor.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (isSuccess) SabqiColor else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSuccess) SabqiColor else MaterialTheme.colorScheme.error
            )
        }
    }
}

