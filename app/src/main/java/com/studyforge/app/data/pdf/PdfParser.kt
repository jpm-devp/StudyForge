package com.studyforge.app.data.pdf

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.studyforge.app.domain.model.QuizQuestion
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses PDF files and extracts quiz questions + flashcards from the text content.
 *
 * Supported question formats:
 *   - "Q: What is ...?" or "Q1. What is ...?"
 *   - "1. What is ...?" or "1) What is ...?"
 *   Answer options: "A) ...", "B) ...", "C) ...", "D) ..."
 *   Answer indicator: "Answer: A", "Ans: B", "Correct: C"
 *   Explanation: "Explanation: ..."
 */
@Singleton
class PdfParser @Inject constructor(
    private val context: Context
) {

    // Regex patterns for question detection
    private val questionPatterns = listOf(
        Regex("""^(?:Q\d*[.:\)]?\s*|Question\s+\d+[.:\)]?\s*)(.+)""", RegexOption.IGNORE_CASE),
        Regex("""^(\d+)[.)]\s+(.+)""")
    )

    // Regex for MCQ option lines: "A) option text", "A. option text", "(A) option text"
    private val optionPattern = Regex("""^\(?([A-Da-d])[.)]\s*(.+)""")

    // Regex for answer lines: "Answer: A", "Ans: B", "Correct Answer: C"
    private val answerPattern = Regex(
        """^(?:Answer|Ans|Correct(?:\s+Answer)?)\s*[:\-]\s*([A-Da-d])""",
        RegexOption.IGNORE_CASE
    )

    // Regex for explanation lines
    private val explanationPattern = Regex(
        """^(?:Explanation|Reason|Note)\s*[:\-]\s*(.+)""",
        RegexOption.IGNORE_CASE
    )

    data class ParseResult(
        val quizQuestions: List<QuizQuestion>,
        val rawText: String,
        val pageCount: Int
    )

    /**
     * Parses a PDF from the given URI and extracts all detectable quiz questions.
     * Also returns the raw text for further processing (e.g. flashcard generation).
     */
    fun parsePdf(uri: Uri, documentId: Long): ParseResult {
        // Initialize PdfBox resources (fonts, etc.) — safe to call multiple times
        PDFBoxResourceLoader.init(context)

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return ParseResult(emptyList(), "", 0)

        return inputStream.use { stream ->
            val document = PDDocument.load(stream)
            document.use { doc ->
                val stripper = PDFTextStripper()
                val rawText = stripper.getText(doc)
                val pageCount = doc.numberOfPages
                val questions = extractQuizQuestions(rawText, documentId)
                ParseResult(questions, rawText, pageCount)
            }
        }
    }

    /**
     * Splits the text into lines and applies a state-machine parser to group
     * question + options + answer + explanation into QuizQuestion objects.
     */
    private fun extractQuizQuestions(text: String, documentId: Long): List<QuizQuestion> {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        val questions = mutableListOf<QuizQuestion>()

        // Parser state
        var currentQuestion: String? = null
        val options = mutableMapOf<String, String>() // "A" -> "option text"
        var correctAnswer = ""
        var explanation = ""

        fun flushQuestion() {
            val q = currentQuestion ?: return
            // Only save if we have at least some options (otherwise likely just a numbered list item)
            if (options.size >= 2) {
                questions.add(
                    QuizQuestion(
                        question = q,
                        optionA = options["A"] ?: options["a"] ?: "",
                        optionB = options["B"] ?: options["b"] ?: "",
                        optionC = options["C"] ?: options["c"] ?: "",
                        optionD = options["D"] ?: options["d"] ?: "",
                        correctAnswer = correctAnswer.uppercase().ifBlank { "A" },
                        explanation = explanation,
                        documentId = documentId
                    )
                )
            }
            currentQuestion = null
            options.clear()
            correctAnswer = ""
            explanation = ""
        }

        for (line in lines) {
            // Check if this line is a new question
            val isQuestion = questionPatterns.any { it.containsMatchIn(line) }
            val optionMatch = optionPattern.find(line)
            val answerMatch = answerPattern.find(line)
            val explanationMatch = explanationPattern.find(line)

            when {
                isQuestion -> {
                    // Save previous question before starting new one
                    flushQuestion()
                    // Extract question text (strip leading Q: / Q1. / 1. etc.)
                    currentQuestion = extractQuestionText(line)
                }

                optionMatch != null && currentQuestion != null -> {
                    val letter = optionMatch.groupValues[1].uppercase()
                    val optionText = optionMatch.groupValues[2].trim()
                    options[letter] = optionText
                }

                answerMatch != null && currentQuestion != null -> {
                    correctAnswer = answerMatch.groupValues[1].uppercase()
                }

                explanationMatch != null && currentQuestion != null -> {
                    explanation = explanationMatch.groupValues[1].trim()
                }

                currentQuestion != null && options.size in 1..3 && optionMatch == null -> {
                    // Could be a continuation of a question or option text — try to detect option
                    // by common patterns like "a." at start of line
                    val loosOption = Regex("""^([a-d])[.)]\s+(.+)""").find(line)
                    if (loosOption != null) {
                        options[loosOption.groupValues[1].uppercase()] =
                            loosOption.groupValues[2].trim()
                    }
                }
            }
        }

        // Don't forget the last question
        flushQuestion()

        return questions
    }

    /**
     * Strips leading question markers (Q:, Q1., 1), 1., "Question 3:") from a line
     * and returns just the question text.
     */
    private fun extractQuestionText(line: String): String {
        return line
            .replace(Regex("""^(?:Question\s+\d+|Q\d*)\s*[.:\)]\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\d+[.)]\s*"""), "")
            .trim()
    }

    /**
     * Generates simple flashcards from raw PDF text by splitting on sentence boundaries.
     * Returns pairs of (term, definition) extracted from definition-style sentences.
     *
     * Patterns detected:
     *   - "Term: definition"
     *   - "Term is defined as ..."
     *   - "Term — definition"
     */
    fun extractFlashcardPairs(rawText: String): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()

        // Pattern: "Word/Phrase: definition text"
        val definitionPattern = Regex(
            """^([A-Z][^:\n]{2,60})\s*:\s+([A-Z].{10,300})""",
            RegexOption.MULTILINE
        )

        // "Term is defined as..." / "Term refers to..."
        val isDefinedPattern = Regex(
            """([A-Z][A-Za-z\s]{2,40})\s+(?:is defined as|refers to|is a|is the)\s+(.{10,300})""",
            RegexOption.IGNORE_CASE
        )

        definitionPattern.findAll(rawText).forEach { match ->
            val term = match.groupValues[1].trim()
            val definition = match.groupValues[2].trim().take(300)
            if (term.split(" ").size <= 6) { // reasonably short term
                pairs.add(term to definition)
            }
        }

        isDefinedPattern.findAll(rawText).forEach { match ->
            val term = match.groupValues[1].trim()
            val definition = match.groupValues[2].trim().take(300)
            pairs.add(term to definition)
        }

        return pairs.distinctBy { it.first }.take(200) // cap at 200 flashcards per doc
    }
}
