package com.studyforge.app.presentation.quiz

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyforge.app.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    documentId: Long? = null,
    onQuizComplete: (score: Int, total: Int) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: QuizViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(documentId) {
        viewModel.loadQuestions(documentId)
    }

    // When quiz completes, navigate to result screen
    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onQuizComplete(uiState.score, uiState.questions.size)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quiz Mode") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    // Score display
                    Text(
                        text = "Score: ${uiState.score}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("😕", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = uiState.error!!,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onNavigateBack) { Text("Go Back") }
                    }
                }
            }

            uiState.currentQuestion != null -> {
                QuizContent(
                    uiState = uiState,
                    onSelectAnswer = viewModel::selectAnswer,
                    onNext = viewModel::nextQuestion,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun QuizContent(
    uiState: QuizUiState,
    onSelectAnswer: (String) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = uiState.currentQuestion ?: return

    val timerColor by animateColorAsState(
        targetValue = when {
            uiState.timerProgress > 0.5f -> SuccessGreen
            uiState.timerProgress > 0.25f -> WarningOrange
            else -> ErrorRed
        },
        label = "timer_color"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress bar
        LinearProgressIndicator(
            progress = { uiState.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = Purple500,
            trackColor = Purple500.copy(alpha = 0.2f)
        )

        // Question number + timer row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Question ${uiState.currentIndex + 1} of ${uiState.questions.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, null, tint = timerColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${uiState.timerSeconds}s",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = timerColor
                )
            }
        }

        // Timer progress bar
        LinearProgressIndicator(
            progress = { uiState.timerProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = timerColor,
            trackColor = timerColor.copy(alpha = 0.2f)
        )

        Spacer(Modifier.height(4.dp))

        // Question card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = question.question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(20.dp),
                textAlign = TextAlign.Start
            )
        }

        // Answer options
        listOf("A" to question.optionA, "B" to question.optionB,
               "C" to question.optionC, "D" to question.optionD).forEach { (letter, text) ->
            if (text.isNotBlank()) {
                AnswerOption(
                    letter = letter,
                    text = text,
                    isSelected = uiState.selectedAnswer == letter,
                    isRevealed = uiState.isAnswerRevealed,
                    isCorrect = question.correctAnswer.uppercase() == letter,
                    onClick = { onSelectAnswer(letter) }
                )
            }
        }

        // Explanation (shown after answer)
        if (uiState.isAnswerRevealed && question.explanation.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = InfoBlue.copy(alpha = 0.1f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "💡 Explanation",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfoBlue
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = question.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Next button
        if (uiState.isAnswerRevealed) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (uiState.isLastQuestion) "See Results 🎯" else "Next Question →",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AnswerOption(
    letter: String,
    text: String,
    isSelected: Boolean,
    isRevealed: Boolean,
    isCorrect: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isRevealed && isCorrect -> SuccessGreen.copy(alpha = 0.15f)
            isRevealed && isSelected && !isCorrect -> ErrorRed.copy(alpha = 0.15f)
            isSelected -> Purple500.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(300),
        label = "answer_bg_$letter"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isRevealed && isCorrect -> SuccessGreen
            isRevealed && isSelected && !isCorrect -> ErrorRed
            isSelected -> Purple500
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        },
        animationSpec = tween(300),
        label = "answer_border_$letter"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = !isRevealed, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Letter badge
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(borderColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontWeight = FontWeight.Bold,
                color = borderColor,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        // Correct/wrong icon
        if (isRevealed && isCorrect) Text("✅", style = MaterialTheme.typography.bodyLarge)
        if (isRevealed && isSelected && !isCorrect) Text("❌", style = MaterialTheme.typography.bodyLarge)
    }
}
