package com.example.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.source.QuranRangeValidator
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.SabaqColor
import com.example.myapplication.ui.theme.SabqiColor

/**
 * Subtle Islamic geometric 8-pointed Rub el Hizb watermark rendered in pure Compose vector graphics.
 */
@Composable
fun IslamicGeometricWatermark(
    color: Color = GoldAccent.copy(alpha = 0.08f),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val center = Offset(size.width * 0.86f, size.height * 0.5f)
        val squareSide = minDim * 0.72f
        val stroke = Stroke(width = 2.5f)

        rotate(degrees = 0f, pivot = center) {
            drawRect(
                color = color,
                topLeft = Offset(center.x - squareSide / 2f, center.y - squareSide / 2f),
                size = Size(squareSide, squareSide),
                style = stroke
            )
        }
        rotate(degrees = 45f, pivot = center) {
            drawRect(
                color = color,
                topLeft = Offset(center.x - squareSide / 2f, center.y - squareSide / 2f),
                size = Size(squareSide, squareSide),
                style = stroke
            )
        }
        drawCircle(
            color = color,
            radius = squareSide * 0.38f,
            center = center,
            style = stroke
        )
    }
}

/**
 * Polished User Avatar showing either a verified remote HTTPS photo or an Islamic emerald-gold initials medallion.
 */
@Composable
fun HifziAvatar(
    user: User,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val initials = remember(user.name) {
        user.name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "HC" }
    }

    val ringColor = when (user.role) {
        UserRole.TEACHER_MANAGER -> GoldAccent
        UserRole.TEACHER -> SabaqColor
        UserRole.STUDENT -> SabqiColor
    }

    val hasValidRemotePhoto = user.avatarUrl.startsWith("https://", ignoreCase = true) ||
        user.avatarUrl.startsWith("http://", ignoreCase = true)

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.5.dp, ringColor.copy(alpha = 0.75f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(2.dp)) {
            if (hasValidRemotePhoto) {
                AsyncImage(
                    model = user.avatarUrl,
                    contentDescription = "${user.name} photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp
                    )
                }
            }
        }
    }
}

fun User.abbreviatedDisplayName(): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "User"
        parts.size == 1 -> parts[0]
        else -> "${parts[0]} ${parts[1].first()}."
    }
}

fun UserRole.displayTitle(): String = when (this) {
    UserRole.TEACHER_MANAGER -> "Teacher Manager"
    UserRole.TEACHER -> "Quran Teacher"
    UserRole.STUDENT -> "Hifz Student"
}

/**
 * Clean, responsive top bar for authenticated screens featuring:
 * - Current section header & Arabic title
 * - Notification bell with real unread badge
 * - Profile entry chip (photo/initials, abbreviated name, role, status)
 */
@Composable
fun HifziTopBar(
    currentUser: User,
    sectionTitle: String,
    sectionSubtitleAr: String,
    unreadNotificationsCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Section identity
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = sectionSubtitleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center/Right: Notification Bell + Profile Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationsCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Profile Entry Pill
                Surface(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HifziAvatar(user = currentUser, size = 32.dp)
                        Spacer(modifier = Modifier.width(7.dp))
                        Column {
                            Text(
                                text = currentUser.abbreviatedDisplayName(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = currentUser.role.displayTitle(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (currentUser.isActive) SabqiColor else ManzilColor
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hero Header Banner with Islamic geometric watermark used consistently across screens.
 */
@Composable
fun HifziSectionHeroBanner(
    title: String,
    arabicSubtitle: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricWatermark(
                color = GoldAccent.copy(alpha = 0.14f),
                modifier = Modifier.matchParentSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.5.dp, GoldAccent),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = arabicSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    trailingContent()
                }
            }
        }
    }
}

/**
 * Validated, non-fighting Start & End Ayah input control.
 * Keeps raw text state so users can backspace, clear, and enter multi-digit numbers freely,
 * validates against [surah.totalAyahs] and `end >= start`, and notifies caller whenever valid.
 */
@Composable
fun AyahRangeInput(
    surah: Surah,
    startAyah: Int,
    endAyah: Int,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onValidRangeChanged: (start: Int, end: Int) -> Unit,
    onValidationChanged: (isValid: Boolean, errorMessage: String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var startText by remember(surah.number) { mutableStateOf(startAyah.toString()) }
    var endText by remember(surah.number) { mutableStateOf(endAyah.toString()) }

    // Synchronize external updates (e.g. preset buttons, switching student, switching Surah)
    LaunchedEffect(startAyah, endAyah, surah.number) {
        val currentStartInt = startText.trim().toIntOrNull()
        val currentEndInt = endText.trim().toIntOrNull()
        if (currentStartInt != startAyah) {
            startText = startAyah.toString()
        }
        if (currentEndInt != endAyah) {
            endText = endAyah.toString()
        }
    }

    val validation = remember(surah.number, startText, endText) {
        QuranRangeValidator.validateAyahRange(surah, startText, endText)
    }

    LaunchedEffect(validation) {
        onValidationChanged(validation.isValid, validation.summaryError)
        if (validation.isValid && validation.startAyah != null && validation.endAyah != null) {
            if (validation.startAyah != startAyah || validation.endAyah != endAyah) {
                onValidRangeChanged(validation.startAyah, validation.endAyah)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Start Ayah Field + Steppers
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Start Ayah (1–${surah.totalAyahs})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StepperButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Decrease start Ayah",
                        enabled = (startText.toIntOrNull() ?: startAyah) > 1,
                        onClick = {
                            val current = (startText.toIntOrNull() ?: startAyah).coerceIn(1, surah.totalAyahs)
                            val nextStart = (current - 1).coerceAtLeast(1)
                            startText = nextStart.toString()
                            val currentEnd = (endText.toIntOrNull() ?: endAyah).coerceIn(nextStart, surah.totalAyahs)
                            endText = currentEnd.toString()
                            onValidRangeChanged(nextStart, currentEnd)
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { raw ->
                            val digitsOnly = raw.filter { it.isDigit() }.take(3)
                            startText = digitsOnly
                        },
                        isError = validation.startError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    StepperButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Increase start Ayah",
                        enabled = (startText.toIntOrNull() ?: startAyah) < surah.totalAyahs,
                        onClick = {
                            val current = (startText.toIntOrNull() ?: startAyah).coerceIn(1, surah.totalAyahs)
                            val nextStart = (current + 1).coerceAtMost(surah.totalAyahs)
                            startText = nextStart.toString()
                            val currentEnd = (endText.toIntOrNull() ?: endAyah).coerceAtLeast(nextStart).coerceAtMost(surah.totalAyahs)
                            endText = currentEnd.toString()
                            onValidRangeChanged(nextStart, currentEnd)
                        }
                    )
                }
            }

            // End Ayah Field + Steppers
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "End Ayah (1–${surah.totalAyahs})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StepperButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Decrease end Ayah",
                        enabled = (endText.toIntOrNull() ?: endAyah) > (startText.toIntOrNull() ?: 1),
                        onClick = {
                            val safeStart = (startText.toIntOrNull() ?: startAyah).coerceIn(1, surah.totalAyahs)
                            val current = (endText.toIntOrNull() ?: endAyah).coerceIn(safeStart, surah.totalAyahs)
                            val nextEnd = (current - 1).coerceAtLeast(safeStart)
                            endText = nextEnd.toString()
                            onValidRangeChanged(safeStart, nextEnd)
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { raw ->
                            val digitsOnly = raw.filter { it.isDigit() }.take(3)
                            endText = digitsOnly
                        },
                        isError = validation.endError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    StepperButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Increase end Ayah",
                        enabled = (endText.toIntOrNull() ?: endAyah) < surah.totalAyahs,
                        onClick = {
                            val safeStart = (startText.toIntOrNull() ?: startAyah).coerceIn(1, surah.totalAyahs)
                            val current = (endText.toIntOrNull() ?: endAyah).coerceIn(1, surah.totalAyahs)
                            val nextEnd = (current + 1).coerceAtMost(surah.totalAyahs).coerceAtLeast(safeStart)
                            endText = nextEnd.toString()
                            onValidRangeChanged(safeStart, nextEnd)
                        }
                    )
                }
            }
        }

        // Validation Error Banner OR Summary Pill
        Spacer(modifier = Modifier.height(8.dp))
        AnimatedVisibility(visible = !validation.isValid && validation.summaryError != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = validation.summaryError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (validation.isValid && validation.startAyah != null && validation.endAyah != null) {
            val count = validation.endAyah - validation.startAyah + 1
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "۝", fontSize = 14.sp, color = accentColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$count Ayah${if (count == 1) "" else "s"} • ${surah.nameEnglish} ${validation.startAyah}–${validation.endAyah} (of ${surah.totalAyahs})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Reusable empty state card with consistent Islamic minimalist styling.
 */
@Composable
fun HifziEmptyStateCard(
    icon: ImageVector,
    title: String,
    arabicTitle: String,
    message: String,
    modifier: Modifier = Modifier,
    actionButton: (@Composable () -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = arabicTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionButton != null) {
                Spacer(modifier = Modifier.height(14.dp))
                actionButton()
            }
        }
    }
}

