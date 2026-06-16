package com.studyforge.app.presentation.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyforge.app.domain.model.SessionType
import com.studyforge.app.domain.model.StudySession
import com.studyforge.app.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Your Progress 📊",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Summary stat cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    emoji = "🃏",
                    value = "${uiState.totalCardsStudied}",
                    label = "Cards\nStudied",
                    color = Purple500
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    emoji = "🎯",
                    value = "${uiState.overallAccuracy}%",
                    label = "Overall\nAccuracy",
                    color = SuccessGreen
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    emoji = "🔥",
                    value = "${uiState.currentStreak}",
                    label = "Day\nStreak",
                    color = FireOrange
                )
            }
        }

        item {
            SummaryStatCard(
                modifier = Modifier.fillMaxWidth(),
                emoji = "⏱️",
                value = if (uiState.totalStudyMinutes >= 60)
                    "${uiState.totalStudyMinutes / 60}h ${uiState.totalStudyMinutes % 60}m"
                else
                    "${uiState.totalStudyMinutes}m",
                label = "Total Study Time",
                color = InfoBlue
            )
        }

        // Weekly bar chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "This Week",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(16.dp))

                    if (uiState.weeklyActivity.isEmpty()) {
                        Text(
                            text = "No activity this week yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    } else {
                        WeeklyBarChart(
                            days = uiState.weeklyActivity,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )
                    }
                }
            }
        }

        // Document progress
        if (uiState.documentProgress.isNotEmpty()) {
            item {
                Text(
                    text = "Document Mastery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(uiState.documentProgress) { dp ->
                DocumentMasteryCard(dp)
            }
        }

        // Recent sessions
        if (uiState.recentSessions.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Sessions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(uiState.recentSessions) { session ->
                SessionHistoryRow(session)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    emoji: String,
    value: String,
    label: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = emoji, fontSize = 24.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WeeklyBarChart(
    days: List<DayActivity>,
    modifier: Modifier = Modifier
) {
    val maxCards = days.maxOfOrNull { it.cardsStudied } ?: 1
    val barColor = ChartBar
    val dimColor = ChartBarDim
    val textSize = 10.sp

    Column(modifier = modifier) {
        Canvas(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
            val barCount = days.size
            val totalSpacing = size.width * 0.1f
            val barWidth = (size.width - totalSpacing) / barCount
            val spacing = totalSpacing / (barCount + 1)

            days.forEachIndexed { i, day ->
                val barHeight = if (maxCards == 0) 0f
                else (day.cardsStudied.toFloat() / maxCards) * (size.height - 8.dp.toPx())
                val x = spacing + i * (barWidth + spacing)
                val y = size.height - barHeight

                drawRoundRect(
                    color = if (day.hadSession) barColor else dimColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }

        // Day labels
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    text = day.dayLabel,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = if (day.hadSession)
                        MaterialTheme.colorScheme.onSurface
                    else
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
private fun DocumentMasteryCard(dp: DocumentProgress) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dp.document.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${dp.masteryPercent}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        dp.masteryPercent >= 80 -> SuccessGreen
                        dp.masteryPercent >= 50 -> WarningOrange
                        else -> ErrorRed
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { dp.masteryPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = when {
                    dp.masteryPercent >= 80 -> SuccessGreen
                    dp.masteryPercent >= 50 -> WarningOrange
                    else -> ErrorRed
                },
                trackColor = MaterialTheme.colorScheme.outline.copy(0.2f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${dp.masteredCards} / ${dp.totalCards} items mastered",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun SessionHistoryRow(session: StudySession) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val typeEmoji = when (session.sessionType) {
        SessionType.FLASHCARD -> "🃏"
        SessionType.QUIZ -> "📝"
        SessionType.EXAM -> "🎓"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = typeEmoji, fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${session.sessionType.name.lowercase().replaceFirstChar { it.uppercase() }} session",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = dateFormatter.format(Date(session.startTime)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${session.accuracyPercent}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (session.accuracyPercent >= 70) SuccessGreen else WarningOrange
            )
            Text(
                text = "${session.cardsStudied} cards · ${session.durationMinutes}m",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}
