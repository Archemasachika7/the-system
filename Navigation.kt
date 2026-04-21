package com.thesystem.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink

// ─────────────────────────────────────────────────────────────────────────────
// ROUTES — single source of truth for all navigation destinations
// ─────────────────────────────────────────────────────────────────────────────

sealed class Screen(val route: String) {

    // Auth flow
    object Splash       : Screen("splash")
    object Login        : Screen("login")
    object ProfileSetup : Screen("profile_setup")

    // Main flow
    object Dashboard    : Screen("dashboard")
    object QuestBoard   : Screen("quest_board")
    object QuestDetail  : Screen("quest_detail/{questId}") {
        fun withId(id: String) = "quest_detail/$id"
    }
    object CreateQuest  : Screen("create_quest")
    object RoadmapList  : Screen("roadmap_list")
    object RoadmapDetail: Screen("roadmap_detail/{roadmapId}") {
        fun withId(id: String) = "roadmap_detail/$id"
    }
    object SkillTrees   : Screen("skill_trees")
    object Profile      : Screen("profile")
    object EditProfile  : Screen("edit_profile")
    object Heatmap      : Screen("heatmap")
    object Seasons      : Screen("seasons")
    object DailyDebrief : Screen("daily_debrief")
    object Notifications: Screen("notifications")
    object Settings     : Screen("settings")

    // AI flows
    object SummarySubmit: Screen("summary_submit/{questId}") {
        fun withId(id: String) = "summary_submit/$id"
    }
    object MicroQuests  : Screen("micro_quests")
}

// Deep link base URI — matches NotificationEntity.deepLink format
const val DEEP_LINK_URI = "thesystem://app"

// ─────────────────────────────────────────────────────────────────────────────
// NAV HOST
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SystemNavHost(
    navController: NavHostController = rememberNavController(),
    isLoggedIn: Boolean,
    hasCompletedSetup: Boolean
) {
    val startDestination = when {
        !isLoggedIn          -> Screen.Login.route
        !hasCompletedSetup   -> Screen.ProfileSetup.route
        else                 -> Screen.Dashboard.route
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // ── Splash ──
        composable(Screen.Splash.route) {
            // SplashScreen(navController) — implemented in Issue #2
        }

        // ── Auth ──
        composable(Screen.Login.route) {
            // LoginScreen(navController) — Issue #2
        }

        composable(Screen.ProfileSetup.route) {
            // ProfileSetupScreen(navController) — Issue #2
        }

        // ── Main ──
        composable(
            route = Screen.Dashboard.route,
            deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_URI/dashboard" })
        ) {
            // DashboardScreen(navController) — Issue #9
        }

        composable(Screen.QuestBoard.route) {
            // QuestBoardScreen(navController) — Issue #9
        }

        composable(
            route = Screen.QuestDetail.route,
            arguments = listOf(navArgument("questId") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_URI/quest/{questId}" })
        ) { backStack ->
            val questId = backStack.arguments?.getString("questId") ?: return@composable
            // QuestDetailScreen(questId, navController) — Issue #9
        }

        composable(Screen.CreateQuest.route) {
            // CreateQuestScreen(navController)
        }

        composable(Screen.RoadmapList.route) {
            // RoadmapListScreen(navController)
        }

        composable(
            route = Screen.RoadmapDetail.route,
            arguments = listOf(navArgument("roadmapId") { type = NavType.StringType })
        ) { backStack ->
            val roadmapId = backStack.arguments?.getString("roadmapId") ?: return@composable
            // RoadmapDetailScreen(roadmapId, navController)
        }

        composable(Screen.SkillTrees.route) {
            // SkillTreesScreen(navController)
        }

        composable(
            route = Screen.Profile.route,
            deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_URI/profile" })
        ) {
            // ProfileScreen(navController) — Issue #10
        }

        composable(Screen.EditProfile.route) {
            // EditProfileScreen(navController) — Issue #10
        }

        composable(Screen.Heatmap.route) {
            // HeatmapScreen(navController) — Issue #11
        }

        composable(Screen.Seasons.route) {
            // SeasonsScreen(navController) — Issue #14
        }

        composable(Screen.DailyDebrief.route) {
            // DailyDebriefScreen(navController) — Issue #8
        }

        composable(
            route = Screen.Notifications.route,
            deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_URI/notifications" })
        ) {
            // NotificationsScreen(navController)
        }

        composable(Screen.Settings.route) {
            // SettingsScreen(navController)
        }

        // ── AI flows ──
        composable(
            route = Screen.SummarySubmit.route,
            arguments = listOf(navArgument("questId") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_URI/submit/{questId}" })
        ) { backStack ->
            val questId = backStack.arguments?.getString("questId") ?: return@composable
            // SummarySubmitScreen(questId, navController) — Issue #7
        }

        composable(Screen.MicroQuests.route) {
            // MicroQuestsScreen(navController) — Issue #8
        }
    }
}
