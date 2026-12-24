package com.benkhelifafarouk.vocabsnap.ui

import android.content.res.Configuration
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.VocabSnapApplication
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.ui.components.AppTopBar
import com.benkhelifafarouk.vocabsnap.ui.icons.VocabIcons
import com.benkhelifafarouk.vocabsnap.ui.screens.HistoryScreen
import com.benkhelifafarouk.vocabsnap.ui.screens.HomeScreen
import com.benkhelifafarouk.vocabsnap.ui.screens.QuizScreen
import com.benkhelifafarouk.vocabsnap.ui.screens.SettingsScreen
import com.benkhelifafarouk.vocabsnap.ui.theme.Ink
import com.benkhelifafarouk.vocabsnap.ui.theme.Mint
import com.benkhelifafarouk.vocabsnap.ui.theme.OnMint
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceLow
import com.benkhelifafarouk.vocabsnap.ui.theme.TextPrimary
import com.benkhelifafarouk.vocabsnap.ui.theme.TextSecondary
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsController
import java.util.Locale

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ARG_FILTER = "filter"
    const val ARG_WORD_ID = "wordId"
    const val QUIZ = "quiz/{$ARG_FILTER}?$ARG_WORD_ID={$ARG_WORD_ID}"

    fun quiz(filter: QuizFilter, wordId: Long? = null): String =
        "quiz/${filter.route}" + (wordId?.let { "?$ARG_WORD_ID=$it" } ?: "")
}

/**
 * Applies the in-app language immediately without recreating the Activity:
 * localized resources come from a configuration context, and Arabic switches the
 * entire composition to RTL. Individual LTR words and RTL translations override
 * direction locally where needed.
 */
@Composable
fun LocalizedApp(
    languageTag: String,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localizedContext = remember(languageTag, configuration) {
        val locale = Locale.forLanguageTag(languageTag)
        val localizedConfiguration = Configuration(context.resources.configuration)
        localizedConfiguration.setLocale(locale)
        localizedConfiguration.setLayoutDirection(locale)
        context.createConfigurationContext(localizedConfiguration)
    }
    val direction = if (languageTag == Languages.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides direction,
        content = content,
    )
}

@Composable
fun VocabSnapRoot(
    viewModel: MainViewModel,
    state: MainUiState,
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as VocabSnapApplication
    val tts = remember { TtsController(app) }
    DisposableEffect(Unit) {
        onDispose { tts.shutdown() }
    }
    LaunchedEffect(viewModel) {
        viewModel.speakEvents.collect { request ->
            tts.speak(request.text, request.languageTag, request.slow)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute == null ||
        currentRoute == Routes.HOME ||
        currentRoute == Routes.HISTORY ||
        currentRoute == Routes.SETTINGS

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D1830), Ink, Color(0xFF050812)),
                ),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Mint.copy(alpha = 0.10f), Color.Transparent),
                        radius = 700f,
                    ),
                ),
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                if (showChrome) {
                    val shortLabel = stringResource(
                        when (state.settings.languageTag) {
                            Languages.GERMAN -> R.string.language_short_de
                            Languages.ARABIC -> R.string.language_short_ar
                            else -> R.string.language_short_en
                        },
                    )
                    AppTopBar(
                        languageShort = shortLabel,
                        selectedLanguage = state.settings.languageTag,
                        onLanguageSelect = viewModel::setLanguage,
                    )
                }
            },
            bottomBar = {
                if (showChrome) {
                    AppBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { route -> navigateTab(navController, route) },
                    )
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) },
                popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                popExitTransition = { fadeOut(animationSpec = tween(160)) },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        state = state,
                        tts = tts,
                        onQueryChange = viewModel::onQueryChange,
                        onSourceLanguageChange = viewModel::onSourceLanguageChange,
                        onSwapLanguages = viewModel::swapSourceLanguage,
                        onTranslate = viewModel::translate,
                        onToggleStar = viewModel::toggleStar,
                        onPracticeWord = { wordId ->
                            viewModel.onQuizStarted()
                            navController.navigate(Routes.quiz(QuizFilter.SMART, wordId))
                        },
                        onStartQuiz = {
                            viewModel.onQuizStarted()
                            navController.navigate(Routes.quiz(QuizFilter.SMART))
                        },
                        onDismissQuizPrompt = viewModel::dismissQuizPrompt,
                    )
                }

                composable(Routes.HISTORY) {
                    HistoryScreen(
                        words = state.words,
                        onPlayAudio = { word -> tts.speak(word.word, word.sourceLanguage, slow = false) },
                        onToggleStar = viewModel::toggleStar,
                        onDelete = viewModel::deleteWord,
                        onStartQuiz = { filter ->
                            viewModel.onQuizStarted()
                            navController.navigate(Routes.quiz(filter))
                        },
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = state.settings,
                        onLanguageChange = viewModel::setLanguage,
                        onThresholdChange = viewModel::setQuizThreshold,
                    )
                }

                composable(
                    route = Routes.QUIZ,
                    arguments = listOf(
                        navArgument(Routes.ARG_FILTER) {
                            type = NavType.StringType
                            defaultValue = QuizFilter.SMART.route
                        },
                        navArgument(Routes.ARG_WORD_ID) {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                    ),
                ) { entry ->
                    val filter = QuizFilter.fromRoute(entry.arguments?.getString(Routes.ARG_FILTER))
                    val wordId = entry.arguments?.getLong(Routes.ARG_WORD_ID)?.takeIf { it > 0L }
                    val quizViewModel: QuizViewModel = viewModel(
                        factory = QuizViewModel.factory(
                            vocabRepository = app.container.vocabRepository,
                            settingsRepository = app.container.settingsRepository,
                            filter = filter,
                            wordId = wordId,
                        ),
                    )
                    QuizScreen(
                        viewModel = quizViewModel,
                        tts = tts,
                        onClose = { navController.popBackStack() },
                        onGoHome = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        },
                        onGoHistory = {
                            navController.navigate(Routes.HISTORY) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onPracticeWrong = {
                            navController.navigate(Routes.quiz(QuizFilter.WRONG)) {
                                popUpTo(entry.destination.id) { inclusive = true }
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun navigateTab(navController: NavHostController, route: String) {
    val current = navController.currentBackStackEntry?.destination?.route
    if (current == route) return
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private data class BottomDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

@Composable
private fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    val destinations = listOf(
        BottomDestination(Routes.HOME, R.string.nav_translate, VocabIcons.Translate),
        BottomDestination(Routes.HISTORY, R.string.nav_history, Icons.AutoMirrored.Rounded.List),
        BottomDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
    )
    NavigationBar(
        containerColor = SurfaceLow.copy(alpha = 0.97f),
        tonalElevation = 0.dp,
    ) {
        destinations.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination.route) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                        modifier = Modifier.size(23.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(destination.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = OnMint,
                    selectedTextColor = Mint,
                    indicatorColor = Mint,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}
