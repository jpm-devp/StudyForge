package com.studyforge.app.domain.usecase

import android.net.Uri
import com.studyforge.app.data.pdf.PdfParser
import com.studyforge.app.data.repository.DocumentRepository
import com.studyforge.app.data.repository.FlashcardRepository
import com.studyforge.app.data.repository.QuizRepository
import com.studyforge.app.domain.model.Document
import com.studyforge.app.domain.model.Flashcard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ImportResult(
    val documentId: Long,
    val flashcardCount: Int,
    val quizQuestionCount: Int,
    val pageCount: Int
)

class ImportPdfUseCase @Inject constructor(
    private val pdfParser: PdfParser,
    private val documentRepository: DocumentRepository,
    private val flashcardRepository: FlashcardRepository,
    private val quizRepository: QuizRepository
) {
    /**
     * Imports a PDF from the given URI:
     * 1. Creates a Document record
     * 2. Parses the PDF for quiz questions + flashcard text pairs
     * 3. Persists all extracted data
     * 4. Updates document counts
     */
    suspend operator fun invoke(uri: Uri, displayName: String): ImportResult =
        withContext(Dispatchers.IO) {
            // Create and save the document record first to get an ID
            val document = Document(
                name = displayName,
                filePath = uri.toString()
            )
            val documentId = documentRepository.insert(document)

            // Parse the PDF
            val parseResult = pdfParser.parsePdf(uri, documentId)

            // Save quiz questions
            if (parseResult.quizQuestions.isNotEmpty()) {
                quizRepository.insertAll(parseResult.quizQuestions)
            }

            // Extract and save flashcards from raw text
            val flashcardPairs = pdfParser.extractFlashcardPairs(parseResult.rawText)
            val flashcards = flashcardPairs.map { (term, definition) ->
                Flashcard(
                    question = term,
                    answer = definition,
                    documentId = documentId
                )
            }
            if (flashcards.isNotEmpty()) {
                flashcardRepository.insertAll(flashcards)
            }

            // Update counts on the document
            documentRepository.updateFlashcardCount(documentId, flashcards.size)
            documentRepository.updateQuizQuestionCount(documentId, parseResult.quizQuestions.size)

            // Update page count by re-fetching and updating
            val savedDoc = documentRepository.getDocumentById(documentId)
            if (savedDoc != null) {
                documentRepository.update(savedDoc.copy(pageCount = parseResult.pageCount))
            }

            ImportResult(
                documentId = documentId,
                flashcardCount = flashcards.size,
                quizQuestionCount = parseResult.quizQuestions.size,
                pageCount = parseResult.pageCount
            )
        }
}
