package com.tavern.ui.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Home : Screen("home")
    data object Chat : Screen("chat")
    data object Admin : Screen("admin")

    // Forum
    data object ForumHome : Screen("forum/home")
    data object ForumMessages : Screen("forum/messages")
    data object ForumProfile : Screen("forum/profile/{userId}") {
        fun createRoute(userId: String) = "forum/profile/$userId"
    }
    data object ForumPost : Screen("forum/post/{postId}") {
        fun createRoute(postId: String) = "forum/post/$postId"
    }
    data object ForumConfig : Screen("forum/config")
    data object ForumPublish : Screen("forum/publish")
    data object ForumSearch : Screen("forum/search")

    fun withArgs(vararg args: Pair<String, String>): String {
        var result = route
        args.forEach { (key, value) ->
            result = result.replace("{$key}", value)
        }
        return result
    }
}
