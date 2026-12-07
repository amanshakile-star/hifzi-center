package com.example.myapplication.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.SabqiColor

enum class PasswordStrength(val label: String) {
    WEAK("Weak"),
    MEDIUM("Medium"),
    STRONG("Strong")
}

data class PasswordValidationResult(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecialChar: Boolean
) {
    val satisfiedCount: Int
        get() = listOf(hasMinLength, hasUppercase, hasLowercase, hasDigit, hasSpecialChar).count { it }

    val isAccepted: Boolean
        get() = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar

    val strength: PasswordStrength
        get() = when {
            isAccepted -> PasswordStrength.STRONG
            satisfiedCount >= 3 && hasMinLength -> PasswordStrength.MEDIUM
            else -> PasswordStrength.WEAK
        }

    val failureSummary: String
        get() {
            val missing = mutableListOf<String>()
            if (!hasMinLength) missing.add("at least ${PasswordPolicy.MIN_LENGTH} characters")
            if (!hasUppercase) missing.add("an uppercase letter")
            if (!hasLowercase) missing.add("a lowercase letter")
            if (!hasDigit) missing.add("a number")
            if (!hasSpecialChar) missing.add("a special character")
            return if (missing.isEmpty()) "" else "Password must include ${missing.joinToString(", ")}."
        }
}

object PasswordPolicy {
    const val MIN_LENGTH = 8

    fun validate(password: String): PasswordValidationResult {
        return PasswordValidationResult(
            hasMinLength = password.length >= MIN_LENGTH,
            hasUppercase = password.any { it.isUpperCase() },
            hasLowercase = password.any { it.isLowerCase() },
            hasDigit = password.any { it.isDigit() },
            hasSpecialChar = password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        )
    }
}

@Composable
fun PasswordStrengthSection(
    password: String,
    modifier: Modifier = Modifier
) {
    val validation = PasswordPolicy.validate(password)
    val strength = validation.strength
    val barColor = when (strength) {
        PasswordStrength.WEAK -> MaterialTheme.colorScheme.error
        PasswordStrength.MEDIUM -> ManzilColor
        PasswordStrength.STRONG -> SabqiColor
    }
    val progress = (validation.satisfiedCount / 5f).coerceIn(0f, 1f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password Strength",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (password.isEmpty()) "Required" else strength.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (password.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else barColor
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (password.isEmpty()) 0f else progress.coerceAtLeast(0.12f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }

        PasswordCriterionRow("At least ${PasswordPolicy.MIN_LENGTH} characters", validation.hasMinLength)
        PasswordCriterionRow("Uppercase & lowercase letters (A-Z, a-z)", validation.hasUppercase && validation.hasLowercase)
        PasswordCriterionRow("At least one number (0-9)", validation.hasDigit)
        PasswordCriterionRow("At least one special character (!@#\$%^&*)", validation.hasSpecialChar)
    }
}

@Composable
private fun PasswordCriterionRow(label: String, met: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) SabqiColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (met) Color(0xFF155739) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

