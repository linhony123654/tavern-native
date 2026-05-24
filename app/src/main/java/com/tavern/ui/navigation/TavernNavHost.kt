package com.tavern.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tavern.data.api.ApiClient
import com.tavern.ui.admin.AdminScreen
import com.tavern.ui.chat.ChatScreen
import com.tavern.ui.forum.ForumConfigScreen
import com.tavern.ui.forum.ForumHomeScreen
import com.tavern.ui.forum.ForumMessageScreen
import com.tavern.ui.forum.ForumPostScreen
import com.tavern.ui.forum.ForumProfileScreen
import com.tavern.ui.forum.ForumPublishScreen
import com.tavern.ui.forum.ForumSearchScreen
import com.tavern.ui.forum.ForumViewModel
import com.tavern.ui.home.HomeScreen
import com.tavern.ui.login.LoginScreen

@Composable
fun TavernNavHost(
    navController: NavHostController,
    onThemeModeChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val startDestination by produceState(initialValue = "") {
        val client = ApiClient.getInstance(context)
        val key = client.getSavedApiKey()
        value = if (key.isNotBlank()) Screen.Chat.route else Screen.Login.route
    }

    if (startDestination.isEmpty()) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(com.tavern.ui.theme.LocalTavernColors.current.bg)
        )
        return
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(initialOffsetX = { it }) + fadeIn()
        },
        exitTransition = {
            slideOutHorizontally(targetOffsetX = { -it / 2 }) + fadeOut()
        },
        popEnterTransition = {
            slideInHorizontally(initialOffsetX = { -it / 2 }) + fadeIn()
        },
        popExitTransition = {
            slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        }
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Chat.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onCharacterSelected = {
                    navController.navigate(Screen.Chat.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToAdmin = {
                    navController.navigate(Screen.Admin.route)
                }
            )
        }
        composable(Screen.Chat.route) {
            ChatScreen(
                onNavigateBack = {
                    navController.navigate(Screen.Home.route)
                },
                onNavigateToAdmin = {
                    navController.navigate(Screen.Admin.route)
                },
                onNavigateToForum = {
                    navController.navigate(Screen.ForumHome.route)
                },
                onThemeModeChange = onThemeModeChange
            )
        }
        composable(Screen.Admin.route) {
            AdminScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ========== Forum ==========
        composable(Screen.ForumHome.route) { entry ->
            val forumViewModel = viewModel<ForumViewModel>(entry)
            ForumHomeScreen(
                onPostClick = { postId ->
                    navController.navigate(Screen.ForumPost.createRoute(postId))
                },
                onMessagesClick = {
                    navController.navigate(Screen.ForumMessages.route)
                },
                onProfileClick = { userId ->
                    navController.navigate(Screen.ForumProfile.createRoute(userId))
                },
                onSearchClick = {
                    navController.navigate(Screen.ForumSearch.route)
                },
                onPublishClick = {
                    navController.navigate(Screen.ForumPublish.route)
                },
                onConfigClick = {
                    navController.navigate(Screen.ForumConfig.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
                viewModel = forumViewModel
            )
        }
        composable(
            route = Screen.ForumPost.route,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            val postId = backStackEntry.arguments?.getString("postId") ?: ""
            ForumPostScreen(
                postId = postId,
                onNavigateBack = { navController.popBackStack() },
                onUserClick = { userId ->
                    navController.navigate(Screen.ForumProfile.createRoute(userId))
                }
            )
        }
        composable(Screen.ForumMessages.route) {
            ForumMessageScreen(
                onNavigateBack = { navController.popBackStack() },
                onMessageClick = { /* TODO: navigate to related post or chat */ }
            )
        }
        composable(
            route = Screen.ForumProfile.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            ForumProfileScreen(
                userId = userId,
                onNavigateBack = { navController.popBackStack() },
                onEditProfile = { /* TODO */ },
                onPostClick = { postId ->
                    navController.navigate(Screen.ForumPost.createRoute(postId))
                }
            )
        }
        composable(Screen.ForumConfig.route) { entry ->
            val forumEntry = remember(entry) {
                navController.getBackStackEntry(Screen.ForumHome.route)
            }
            val forumViewModel = viewModel<ForumViewModel>(forumEntry)
            ForumConfigScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = forumViewModel
            )
        }
        composable(Screen.ForumPublish.route) {
            ForumPublishScreen(
                onNavigateBack = { navController.popBackStack() },
                onPublishSuccess = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.ForumSearch.route) {
            ForumSearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onPostClick = { postId ->
                    navController.navigate(Screen.ForumPost.createRoute(postId))
                }
            )
        }
    }
}
