package com.example.cinetv

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.cinetv.ui.detail.DetailScreen
import com.example.cinetv.ui.home.HomeScreen
import com.example.cinetv.ui.search.SearchScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = HomeDestination
    ) {
        composable<HomeDestination> {
            HomeScreen(
                onMovieClick = { movieId ->
                    navController.navigate(DetailDestination(movieId))
                },
                onSearchClick = {
                    navController.navigate(SearchDestination)
                }
            )
        }

        composable<SearchDestination> {
            SearchScreen(
                onMovieClick = { movieId ->
                    navController.navigate(DetailDestination(movieId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable<DetailDestination> { backStackEntry ->
            val dest: DetailDestination = backStackEntry.toRoute()
            DetailScreen(
                movieId = dest.movieId,
                onBack = { navController.popBackStack() },
                onSimilarMovieClick = { movieId ->
                    navController.navigate(DetailDestination(movieId))
                }
            )
        }
    }
}
