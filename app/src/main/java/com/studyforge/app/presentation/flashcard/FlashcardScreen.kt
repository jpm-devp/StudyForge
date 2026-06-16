package com.studyforge.app.presentation.flashcard

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyforge.app.domain.usecase.UpdateCardProgressUseCase
import com.studyforge.app.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    documentId: Long? = null,
    onNavigateBack: () -> Unit,
    viewModel: FlashcardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(documentId) {
        viewModel.loadCards(documentId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Flashcards") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!uiState.isLoading && !uiState.sessionComplete) {
                        IconButton(onClick = { viewModel.restartSession() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Restart")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.cards.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎉", fontSize = 64.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No cards to study!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Import a PDF from the Library to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }

                uiState.sessionComplete -> {
                    SessionCompleteContent(
                        totalCards = uiState.cards.size,
                        correctCount = uiState.correctCount,
                        onRestart = { viewModel.restartSession() },
                        onExit = onNavigateBack
                    )
                }

                else -> {
                    FlashcardStudyContent(
                        uiState = uiState,
                        onFlip = { viewModel.flipCard() },
                        onGrade = { grade -> viewModel.gradeCard(grade) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardStudyContent(
    uiState: FlashcardUiState,
    onFlip: () -> Unit,
    onGrade: (UpdateCardProgressUseCase.Grade) -> Unit
) {
    val card = uiState.currentCard ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Progress bar
        LinearProgressIndicator(
            progress = { uiState.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = Purple500
        )
        Spacer(Modifier.height(8.dp))

        Text(
            text = "${uiState.currentIndex + 1} / ${uiState.cards.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(16.dp))

        // 3D flip card
        FlipCard(
            isFlipped = uiState.isFlipped,
            frontContent = {
                CardFace(
                    label = "Question",
                    text = card.question,
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    textColor = MaterialTheme.colorScheme.onSurface
                )
            },
            backContent = {
                CardFace(
                    label = "Answer",
                    text = buildString {
                        append(card.answer)
                        if (card.explanation.isNotBlank()) {
                            append("\n\n💡 ")
                            append(card.explanation)
                        }
                    },
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            },
            onClick = onFlip,
            onSwipeLeft = { onGrade(UpdateCardProgressUseCase.Grade.AGAIN) },
            onSwipeRight = { onGrade(UpdateCardProgressUseCase.Grade.EASY) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = if (uiState.isFlipped) "Tap card to flip back" else "Tap card to reveal answer",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f)
        )

        Spacer(Modifier.weight(1f))

        // Grade buttons — only show after card is flipped
        if (uiState.isFlipped) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GradeButton(
                    modifier = Modifier.weight(1f),
                    label = "Again",
                    emoji = "🔴",
                    color = AgainRed,
                    onClick = { onGrade(UpdateCardProgressUseCase.Grade.AGAIN) }
                )
                GradeButton(
                    modifier = Modifier.weight(1f),
                    label = "Hard",
                    emoji = "🟠",
                    color = HardOrange,
                    onClick = { onGrade(UpdateCardProgressUseCase.Grade.HARD) }
                )
                GradeButton(
                    modifier = Modifier.weight(1f),
                    label = "Easy",
                    emoji = "🟢",
                    color = EasyGreen,
                    onClick = { onGrade(UpdateCardProgressUseCase.Grade.EASY) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FlipCard(
    isFlipped: Boolean,
    frontContent: @Composable () -> Unit,
    backContent: @Composable () -> Unit,
    onClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    // Animate rotation around Y axis for 3D flip effect
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "card_flip"
    )

    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragAccumulator < -80f -> onSwipeLeft()
                            dragAccumulator > 80f -> onSwipeRight()
                        }
                        dragAccumulator = 0f
                    },
                    onDragCancel = { dragAccumulator = 0f }
                ) { _, dragAmount ->
                    dragAccumulator += dragAmount
                }
            }
    ) {
        if (rotation <= 90f) {
            // Show front
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .clickableNoRipple(interactionSource, onClick),
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                frontContent()
            }
        } else {
            // Show back (counter-rotate to un-mirror the text)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .clickableNoRipple(interactionSource, onClick),
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                backContent()
            }
        }
    }
}

@Composable
private fun CardFace(
    label: String,
    text: String,
    backgroundColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.5f),
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun GradeButton(
    modifier: Modifier = Modifier,
    label: String,
    emoji: String,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = emoji, fontSize = 16.sp)
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SessionCompleteContent(
    totalCards: Int,
    correctCount: Int,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🎉", fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Session Complete!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "$correctCount / $totalCards correct",
            style = MaterialTheme.typography.titleLarge,
            color = EasyGreen
        )
        val accuracy = if (totalCards > 0) correctCount * 100 / totalCards else 0
        Text(
            text = "Accuracy: $accuracy%",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
            Text("Study Again")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

// Extension: clickable without ripple effect (non-composable; uses null indication)
private fun Modifier.clickableNoRipple(interactionSource: MutableInteractionSource, onClick: () -> Unit): Modifier =
    this.clickable(
        indication = null,
        interactionSource = interactionSource,
        onClick = onClick
    )
