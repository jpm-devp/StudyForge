package com.studyforge.app.presentation.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyforge.app.domain.model.Document
import com.studyforge.app.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onNavigateToFlashcards: (Long) -> Unit,
    onNavigateToQuiz: (Long) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.importPdf(context, it) }
    }

    // Delete confirm dialog
    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteDialog,
            title = { Text("Delete Document") },
            text = {
                Text("Delete \"${uiState.documentToDelete?.name}\"? All flashcards and quiz questions from this document will also be removed.")
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::deleteDocument,
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteDialog) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My Library 📚") })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { pdfPicker.launch("application/pdf") },
                icon = { Icon(Icons.Filled.Add, "Import PDF") },
                text = { Text("Import PDF") },
                containerColor = Purple500,
                contentColor = androidx.compose.ui.graphics.Color.White
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val importing = uiState.importState is ImportState.Loading
            if (importing) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text("Parsing PDF…", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (uiState.documents.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📂", style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "No documents yet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Tap the + button to import your study guide or question bank PDF",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.documents, key = { it.id }) { doc ->
                        DocumentCard(
                            document = doc,
                            onFlashcards = { onNavigateToFlashcards(doc.id) },
                            onQuiz = { onNavigateToQuiz(doc.id) },
                            onDelete = { viewModel.showDeleteConfirmation(doc) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }

            // Success snackbar
            val successState = uiState.importState as? ImportState.Success
            successState?.let { s ->
                LaunchedEffect(s) {
                    kotlinx.coroutines.delay(3500)
                    viewModel.clearImportState()
                }
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    containerColor = SuccessGreen
                ) { Text(s.message, color = androidx.compose.ui.graphics.Color.White) }
            }

            // Error snackbar
            val errorState = uiState.importState as? ImportState.Error
            errorState?.let { e ->
                LaunchedEffect(e) {
                    kotlinx.coroutines.delay(4000)
                    viewModel.clearImportState()
                }
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    containerColor = ErrorRed
                ) { Text(e.message, color = androidx.compose.ui.graphics.Color.White) }
            }
        }
    }
}

@Composable
private fun DocumentCard(
    document: Document,
    onFlashcards: () -> Unit,
    onQuiz: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Imported ${dateFormatter.format(Date(document.importedAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, "Delete", tint = ErrorRed.copy(alpha = 0.7f))
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (document.flashcardCount > 0) {
                    AssistChip(onClick = {}, label = { Text("${document.flashcardCount} cards") },
                        leadingIcon = { Text("🃏") })
                }
                if (document.quizQuestionCount > 0) {
                    AssistChip(onClick = {}, label = { Text("${document.quizQuestionCount} Qs") },
                        leadingIcon = { Text("❓") })
                }
                if (document.pageCount > 0) {
                    AssistChip(onClick = {}, label = { Text("${document.pageCount} pages") },
                        leadingIcon = { Text("📄") })
                }
            }

            document.lastStudied?.let { ts ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Last studied: ${dateFormatter.format(Date(ts))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (document.flashcardCount > 0) {
                    OutlinedButton(
                        onClick = onFlashcards,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.School, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flashcards")
                    }
                }
                if (document.quizQuestionCount > 0) {
                    Button(
                        onClick = onQuiz,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Quiz, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Quiz")
                    }
                }
                if (document.flashcardCount == 0 && document.quizQuestionCount == 0) {
                    Text(
                        text = "Study guide imported (no questions detected)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
