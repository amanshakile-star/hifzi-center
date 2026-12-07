package com.example.myapplication.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.TextSecondaryLight

private data class GuideTopic(
    val id: String,
    val chipLabel: String,
    val question: String,
    val answer: String
)

private data class GuideChatMessage(
    val isFromUser: Boolean,
    val title: String,
    val body: String
)

private val HifziGuideTopics = listOf(
    GuideTopic(
        id = "about",
        chipLabel = "What is Hifzi Center?",
        question = "What is Hifzi Center?",
        answer = "Hifzi Center is a complete Quran memorization and recitation management app built for Islamic learning centers. It brings together assigned daily Hifz tracking (Sabaq, Sabqi, Manzil), teacher audio reviews, academic oversight, and an independent Quran & Tafsir reader."
    ),
    GuideTopic(
        id = "who",
        chipLabel = "Who is it for?",
        question = "Who is this app designed for?",
        answer = "Hifzi Center serves four audiences:\n• Students memorizing and revising the Quran\n• Teachers setting targets and grading recitations\n• Teacher Managers overseeing approvals and halaqahs\n• Guest readers exploring the Quran & Tafsir without an account"
    ),
    GuideTopic(
        id = "students",
        chipLabel = "Student features",
        question = "What can students do?",
        answer = "Active students can view their teacher-assigned Sabaq, Sabqi, and Manzil limits, practice assigned Ayahs from memory with Hide-and-Reveal, record and submit recitations, set private personal study goals, track verified memorization analytics, and read the Quran with Tafsir."
    ),
    GuideTopic(
        id = "teachers",
        chipLabel = "Teacher tools",
        question = "What can teachers do?",
        answer = "Teachers review student recitation audio, mark Ayah-level Tajweed or memory mistakes, approve or request revision, configure each student's live daily Sabaq/Sabqi/Manzil targets, and send homework assignments."
    ),
    GuideTopic(
        id = "managers",
        chipLabel = "Teacher Managers",
        question = "What can Teacher Managers do?",
        answer = "Teacher Managers review and approve/reject pending student registrations, add new students directly, promote eligible users to Teacher, inspect active teacher counts, and manually assign or reassign students across active teachers."
    ),
    GuideTopic(
        id = "auth",
        chipLabel = "Register & Sign In",
        question = "How do registration and sign-in work?",
        answer = "Sign in with Email & Password or Continue with Google. New self-registered or first-time Google student accounts start as Pending Approval until reviewed by a Teacher Manager, while automatically linking to an active teacher if available."
    ),
    GuideTopic(
        id = "quran",
        chipLabel = "Quran & Offline",
        question = "How do I use the Quran reader & offline mode?",
        answer = "Anyone (including Guests) can open 'Read Quran & Tafsir'. Choose from Arabic Quran scripts, translations, and Tafsir editions sourced from Al-Quran Cloud, adjust Arabic font size, search Surahs or Juz, and download complete text editions for full offline reading."
    ),
    GuideTopic(
        id = "help",
        chipLabel = "Profile & Notifications",
        question = "Where are profile settings and alerts?",
        answer = "After signing in, tap the bell icon in the top bar for live notifications (lesson changes, new submissions, review results) and tap your avatar pill to update your name, phone number, or password."
    )
)

/**
 * Welcoming, offline-ready predefined guided assistant explaining Hifzi Center on the opening screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HifziGuideAssistantSheet(
    onDismiss: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(
            GuideChatMessage(
                isFromUser = false,
                title = "As-salamu Alaykum • مرحباً بكم",
                body = "I am your Hifzi Center guide. Choose any topic below to explore how students, teachers, managers, and guest readers use the app."
            )
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupportAgent,
                            contentDescription = "Hifzi Guide",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = "Hifzi Center Guide",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "دليل استخدام مركز الحفظ • Offline Help Assistant",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Guide")
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (msg.isFromUser) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = if (msg.isFromUser) null else BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = msg.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.isFromUser) Color.White else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (msg.isFromUser) Color.White.copy(alpha = 0.94f)
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Tap a question:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextSecondaryLight
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HifziGuideTopics.forEach { topic ->
                    AssistChip(
                        onClick = {
                            messages.add(
                                GuideChatMessage(
                                    isFromUser = true,
                                    title = "Question",
                                    body = topic.question
                                )
                            )
                            messages.add(
                                GuideChatMessage(
                                    isFromUser = false,
                                    title = topic.chipLabel,
                                    body = topic.answer
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(topic.chipLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close Assistant", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

