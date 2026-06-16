package com.studyforge.app.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.studyforge.app.presentation.flashcard.FlashcardScreen
import com.studyforge.app.presentation.home.HomeScreen
import com.studyforge.app.presentation.library.LibraryScreen
import com.studyforge.app.presentation.progress.ProgressScreen
import com.studyforge.app.presentation.quiz.QuizResultScreen
import com.studyforge.app.presentation.quiz.QuizScreen
import com.studyforge.app.presentation.settings.SettingsScreen

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Flashcards : Screen("flashcards?documentId={documentId}", "Flashcards", Icons.Filled.School) {
        fun createRoute(documentId: Long? = null) =
            if (documentId != null) "flashcards?documentId=$documentId" else "flashcards"
    }
    object Quiz : Screen("quiz?documentId={documentId}", "Quiz", Icons.Filled.Quiz) {
        fun createRoute(documentId: Long? = null) =
            if (documentId != null) "quiz?documentId=$documentId" else "quiz"
    }
    object Progress : Screen("progress", "Progress", Icons.Filled.TrendingUp)
    object Library : Screen("library", "Library", Icons.Filled.LibraryBooks)
    object QuizResult : Screen("quiz_result/{score}/{total}", "Result", Icons.Filled.Quiz) {
        fun createRoute(score: Int, total: Int) = "quiz_result/$score/$total"
    }
    object Settings : Screen("settings", "Settings", Icons.Filled.Home)
}

private val bottomNavItems = listOf(
    Screen.Home,
    Screen.Flashcards,
    Screen.Quiz,
    Screen.Progress
)

@Composable
fun StudyForgeNavGraph() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any {
                            it.route?.startsWith(screen.route.substringBefore("?")) == true
                        } == true,
                        onClick = {
                            navController.navigate(
                                when (screen) {
                                    is Screen.Flashcards -> Screen.Flashcards.createRoute()
                                    is Screen.Quiz -> Screen.Quiz.createRoute()
                                    else -> screen.route
                                }
                            ) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToFlashcards = { navController.navigate(Screen.Flashcards.createRoute()) },
                    onNavigateToQuiz = { navController.navigate(Screen.Quiz.createRoute()) },
                    onNavigateToLibrary = { navController.navigate(Screen.Library.route) },
                    onNavigateToProgress = { navController.navigate(Screen.Progress.route) }
                )
            }

            composable(
                route = "flashcards?documentId={documentId}",
                arguments = listOf(
                    navArgument("documentId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val documentId = backStackEntry.arguments?.getLong("documentId")
                    ?.takeIf { it != -1L }
                FlashcardScreen(
                    documentId = documentId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "quiz?documentId={documentId}",
                arguments = listOf(
                    navArgument("documentId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val documentId = backStackEntry.arguments?.getLong("documentId")
                    ?.takeIf { it != -1L }
                QuizScreen(
                    documentId = documentId,
                    onQuizComplete = { score, total ->
                        navController.navigate(Screen.QuizResult.createRoute(score, total)) {
                            popUpTo("quiz?documentId=${documentId ?: -1}") { inclusive = true }
                        }
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "quiz_result/{score}/{total}",
                arguments = listOf(
                    navArgument("score") { type = NavType.IntType },
                    navArgument("total") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val score = backStackEntry.arguments?.getInt("score") ?: 0
                val total = backStackEntry.arguments?.getInt("total") ?: 0
                QuizResultScreen(
                    score = score,
                    total = total,
                    onRetry = { navController.navigate(Screen.Quiz.createRoute()) },
                    onNavigateHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Progress.route) {
                ProgressScreen()
            }

            composable(Screen.Library.route) {
                LibraryScreen(
                    onNavigateToFlashcards = { docId ->
                        navController.navigate(Screen.Flashcards.createRoute(docId))
                    },
                    onNavigateToQuiz = { docId ->
                        navController.navigate(Screen.Quiz.createRoute(docId))
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(onNavigateBack = { navController.popBackStack() })
            }
        }
    }
}
