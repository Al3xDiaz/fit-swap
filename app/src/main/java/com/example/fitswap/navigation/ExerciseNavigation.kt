package com.example.fitswap.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.fitswap.ui.common.BackNavigationIcon
import com.example.fitswap.ui.common.MenuNavigationIcon
import com.example.fitswap.ui.screens.exercises.CardioSessionEditScreen
import com.example.fitswap.ui.screens.exercises.ExerciseCatalogScreen
import com.example.fitswap.ui.screens.exercises.ExerciseFormScreen
import com.example.fitswap.ui.screens.exercises.ExerciseCatalogViewModel
import com.example.fitswap.ui.screens.exercises.ExerciseDetailScreen
import com.example.fitswap.ui.screens.exercises.HistorySessionDetailScreen
import com.example.fitswap.ui.screens.exercises.NEW_EXERCISE_ID
import java.time.LocalDate

private const val CATALOG_EXERCISE_ID_ARG = "exerciseId"
private const val CARDIO_SESSION_ID_ARG = "sessionId"
private const val HISTORY_DATE_ARG = "date"
private const val EXERCISE_PICKER_ROUTE = "exercisePicker"

/** Clave del resultado que `exercisePickerScreen` deja en el backstack entry anterior (Editar rutina). */
const val PICKED_EXERCISE_ID_KEY = "pickedExerciseId"

private fun exerciseDetailRoute(exerciseId: String) = "exerciseDetail/$exerciseId"
private fun exerciseFormRoute(exerciseId: String) = "exerciseForm/$exerciseId"
private fun cardioSessionEditRoute(exerciseId: String, sessionId: String) = "cardioSessionEdit/$exerciseId/$sessionId"
private fun historySessionDetailRoute(exerciseId: String, date: LocalDate) = "historySessionDetail/$exerciseId/$date"

fun NavGraphBuilder.exerciseCatalogScreen(navController: NavHostController, onMenuClick: () -> Unit) {
    composable(Destination.Exercises.route) {
        ExerciseCatalogScreen(
            navigationIcon = { MenuNavigationIcon(onMenuClick = onMenuClick) },
            onExerciseClick = { exerciseId -> navController.navigate(exerciseDetailRoute(exerciseId)) },
            onAddExercise = { navController.navigate(exerciseFormRoute(NEW_EXERCISE_ID)) },
        )
    }
}

fun NavGraphBuilder.exerciseDetailScreen(navController: NavHostController) {
    composable(
        route = "exerciseDetail/{$CATALOG_EXERCISE_ID_ARG}",
        arguments = listOf(navArgument(CATALOG_EXERCISE_ID_ARG) { type = NavType.StringType })
    ) { backStackEntry ->
        val exerciseId = backStackEntry.arguments?.getString(CATALOG_EXERCISE_ID_ARG).orEmpty()
        // Lista (ya filtrada) de la que se viene, para que Anterior/Siguiente respeten la búsqueda.
        // Si la entrada del catálogo no está en el backstack se recorre el catálogo completo.
        val catalogEntry = remember(backStackEntry) {
            runCatching { navController.getBackStackEntry(Destination.Exercises.route) }.getOrNull()
        }
        val orderedIds = catalogEntry?.let {
            val catalogViewModel: ExerciseCatalogViewModel = hiltViewModel(it)
            val exercises by catalogViewModel.exercises.collectAsStateWithLifecycle()
            exercises.map { exercise -> exercise.id }
        }
        ExerciseDetailScreen(
            orderedIds = orderedIds,
            onBack = { navController.popBackStack() },
            onNavigateToExercise = { targetId ->
                // Reemplaza el detalle actual: "atrás" siempre vuelve a la lista.
                navController.navigate(exerciseDetailRoute(targetId)) {
                    popUpTo(backStackEntry.destination.id) { inclusive = true }
                }
            },
            onEdit = { navController.navigate(exerciseFormRoute(exerciseId)) },
            onEditCardioSession = { sessionId ->
                navController.navigate(cardioSessionEditRoute(exerciseId, sessionId))
            },
            onEditHistorySession = { date ->
                navController.navigate(historySessionDetailRoute(exerciseId, date))
            },
        )
    }
}

fun NavGraphBuilder.cardioSessionEditScreen(navController: NavHostController) {
    composable(
        route = "cardioSessionEdit/{$CATALOG_EXERCISE_ID_ARG}/{$CARDIO_SESSION_ID_ARG}",
        arguments = listOf(
            navArgument(CATALOG_EXERCISE_ID_ARG) { type = NavType.StringType },
            navArgument(CARDIO_SESSION_ID_ARG) { type = NavType.StringType },
        )
    ) {
        CardioSessionEditScreen(onClose = { navController.popBackStack() })
    }
}

fun NavGraphBuilder.historySessionDetailScreen(navController: NavHostController) {
    composable(
        route = "historySessionDetail/{$CATALOG_EXERCISE_ID_ARG}/{$HISTORY_DATE_ARG}",
        arguments = listOf(
            navArgument(CATALOG_EXERCISE_ID_ARG) { type = NavType.StringType },
            navArgument(HISTORY_DATE_ARG) { type = NavType.StringType },
        )
    ) {
        HistorySessionDetailScreen(onClose = { navController.popBackStack() })
    }
}

fun NavGraphBuilder.exerciseFormScreen(navController: NavHostController) {
    composable(
        route = "exerciseForm/{$CATALOG_EXERCISE_ID_ARG}",
        arguments = listOf(navArgument(CATALOG_EXERCISE_ID_ARG) { type = NavType.StringType })
    ) {
        ExerciseFormScreen(onClose = { navController.popBackStack() })
    }
}

/** Reusa el catálogo de M6 en modo "elegir" para "+ Agregar ejercicio" de Editar rutina (M8):
 * en vez de abrir el historial, devuelve el id elegido a la pantalla anterior y cierra. */
fun NavGraphBuilder.exercisePickerScreen(navController: NavHostController) {
    composable(EXERCISE_PICKER_ROUTE) {
        ExerciseCatalogScreen(
            navigationIcon = { BackNavigationIcon(onBack = { navController.popBackStack() }) },
            onExerciseClick = { exerciseId ->
                navController.previousBackStackEntry?.savedStateHandle?.set(PICKED_EXERCISE_ID_KEY, exerciseId)
                navController.popBackStack()
            },
        )
    }
}

fun openExercisePicker(navController: NavHostController) {
    navController.navigate(EXERCISE_PICKER_ROUTE)
}
