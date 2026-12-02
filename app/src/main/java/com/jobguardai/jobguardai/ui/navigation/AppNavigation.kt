package com.jobguardai.jobguardai.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jobguardai.jobguardai.ui.components.BottomNavigationBar
import com.jobguardai.jobguardai.ui.components.TrendingAppBackground
import com.jobguardai.jobguardai.ui.screens.AIAnalysisProgressScreen
import com.jobguardai.jobguardai.ui.screens.AIHelpAssistantScreen
import com.jobguardai.jobguardai.ui.screens.AILearningRoadmapScreen
import com.jobguardai.jobguardai.ui.screens.AIResumeBuilderScreen
import com.jobguardai.jobguardai.ui.screens.ApplicationSubmittedScreen
import com.jobguardai.jobguardai.ui.screens.ApplicationTrackerScreen
import com.jobguardai.jobguardai.ui.screens.CareerPortalViewerScreen
import com.jobguardai.jobguardai.ui.screens.CompanyProfileScreen
import com.jobguardai.jobguardai.ui.screens.CourseDetailsScreen
import com.jobguardai.jobguardai.ui.screens.CreateAccountScreen
import com.jobguardai.jobguardai.ui.screens.CustomizedResumeScreen
import com.jobguardai.jobguardai.ui.screens.EducationDetailsScreen
import com.jobguardai.jobguardai.ui.screens.FreeCoursesScreen
import com.jobguardai.jobguardai.ui.screens.HomeDashboardScreen
import com.jobguardai.jobguardai.ui.screens.JobDetailsScreen
import com.jobguardai.jobguardai.ui.screens.JobFiltersScreen
import com.jobguardai.jobguardai.ui.screens.LoginScreen
import com.jobguardai.jobguardai.ui.screens.MainTabPagerScreen
import com.jobguardai.jobguardai.ui.screens.MyProfileScreen
import com.jobguardai.jobguardai.ui.screens.NotificationsScreen
import com.jobguardai.jobguardai.ui.screens.OnboardingScreen
import com.jobguardai.jobguardai.ui.screens.PersonalDetailsScreen
import com.jobguardai.jobguardai.ui.screens.PlacementDriveDetailsScreen
import com.jobguardai.jobguardai.ui.screens.PlacementOpportunitiesScreen
import com.jobguardai.jobguardai.ui.screens.ResetPasswordScreen
import com.jobguardai.jobguardai.ui.screens.ResumeAnalysisResultsScreen
import com.jobguardai.jobguardai.ui.screens.ReviewApplicationScreen
import com.jobguardai.jobguardai.ui.screens.SavedJobsScreen
import com.jobguardai.jobguardai.ui.screens.SearchJobsScreen
import com.jobguardai.jobguardai.ui.screens.SettingsPrivacyScreen
import com.jobguardai.jobguardai.ui.screens.SkillAssessmentScreen
import com.jobguardai.jobguardai.ui.screens.SkillGapAnalysisScreen
import com.jobguardai.jobguardai.ui.screens.SkillGuideScreen
import com.jobguardai.jobguardai.ui.screens.SkillsPreferencesScreen
import com.jobguardai.jobguardai.ui.screens.SplashScreen
import com.jobguardai.jobguardai.ui.screens.UploadResumeScreen
import com.jobguardai.jobguardai.ui.screens.VerifyEmailScreen

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    TrendingAppBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = {
                BottomNavigationBar(navController = navController)
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            NavHost(
                navController = navController,
                startDestination = ScreenRoutes.Splash.route
            ) {
                composable(ScreenRoutes.Splash.route) {
                    SplashScreen(navController = navController)
                }
                composable(ScreenRoutes.Onboarding.route) {
                    OnboardingScreen(navController = navController)
                }
                composable(ScreenRoutes.CreateAccount.route) {
                    CreateAccountScreen(navController = navController)
                }
                composable(ScreenRoutes.Login.route) {
                    LoginScreen(navController = navController)
                }
                composable(ScreenRoutes.VerifyEmail.route) {
                    VerifyEmailScreen(navController = navController)
                }
                composable(ScreenRoutes.ResetPassword.route) {
                    ResetPasswordScreen(navController = navController)
                }
                composable(ScreenRoutes.PersonalDetails.route) {
                    PersonalDetailsScreen(navController = navController)
                }
                composable(ScreenRoutes.EducationDetails.route) {
                    EducationDetailsScreen(navController = navController)
                }
                composable(ScreenRoutes.SkillsPreferences.route) {
                    SkillsPreferencesScreen(navController = navController)
                }
                composable(ScreenRoutes.UploadResume.route) {
                    UploadResumeScreen(navController = navController)
                }
                composable(ScreenRoutes.AIAnalysisProgress.route) {
                    AIAnalysisProgressScreen(navController = navController)
                }
                composable(ScreenRoutes.ResumeAnalysisResults.route) {
                    ResumeAnalysisResultsScreen(navController = navController)
                }
                composable(ScreenRoutes.HomeDashboard.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 0)
                }
                composable(ScreenRoutes.SearchJobs.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 1)
                }
                composable(ScreenRoutes.JobFilters.route) {
                    JobFiltersScreen(navController = navController)
                }
                composable(
                    route = ScreenRoutes.JobDetails.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: "1"
                    JobDetailsScreen(navController = navController, jobId = jobId)
                }
                composable(ScreenRoutes.SavedJobs.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 2)
                }
                composable(
                    route = ScreenRoutes.CompanyProfile.route,
                    arguments = listOf(navArgument("companyId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val companyId = backStackEntry.arguments?.getString("companyId") ?: "comp_1"
                    CompanyProfileScreen(navController = navController, companyId = companyId)
                }
                composable(ScreenRoutes.PlacementOpportunities.route) {
                    PlacementOpportunitiesScreen(navController = navController)
                }
                composable(
                    route = ScreenRoutes.PlacementDriveDetails.route,
                    arguments = listOf(navArgument("driveId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val driveId = backStackEntry.arguments?.getString("driveId") ?: "place_1"
                    PlacementDriveDetailsScreen(navController = navController, driveId = driveId)
                }
                composable(
                    route = ScreenRoutes.ReviewApplication.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: "1"
                    ReviewApplicationScreen(navController = navController, jobId = jobId)
                }
                composable(
                    route = ScreenRoutes.CustomizedResume.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: "1"
                    CustomizedResumeScreen(navController = navController, jobId = jobId)
                }
                composable(ScreenRoutes.ApplicationSubmitted.route) {
                    ApplicationSubmittedScreen(navController = navController)
                }
                composable(ScreenRoutes.ApplicationTracker.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 3)
                }
                composable(ScreenRoutes.SkillGapAnalysis.route) {
                    SkillGapAnalysisScreen(navController = navController)
                }
                composable(ScreenRoutes.AILearningRoadmap.route) {
                    AILearningRoadmapScreen(navController = navController)
                }
                composable(ScreenRoutes.FreeCourses.route) {
                    FreeCoursesScreen(navController = navController)
                }
                composable(
                    route = ScreenRoutes.CourseDetails.route,
                    arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val courseId = backStackEntry.arguments?.getString("courseId") ?: "course_1"
                    CourseDetailsScreen(navController = navController, courseId = courseId)
                }
                composable(
                    route = ScreenRoutes.SkillGuide.route,
                    arguments = listOf(navArgument("skillName") { type = NavType.StringType })
                ) { backStackEntry ->
                    val skillName = backStackEntry.arguments?.getString("skillName") ?: "Jetpack Compose"
                    SkillGuideScreen(navController = navController, skillName = skillName)
                }
                composable(
                    route = ScreenRoutes.SkillAssessment.route,
                    arguments = listOf(navArgument("skillName") { type = NavType.StringType })
                ) { backStackEntry ->
                    val skillName = backStackEntry.arguments?.getString("skillName") ?: "Jetpack Compose"
                    SkillAssessmentScreen(navController = navController, skillName = skillName)
                }
                composable(ScreenRoutes.AIResumeBuilder.route) {
                    AIResumeBuilderScreen(navController = navController)
                }
                composable(ScreenRoutes.Notifications.route) {
                    NotificationsScreen(navController = navController)
                }
                composable(ScreenRoutes.OfficeVault.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 4)
                }
                composable(ScreenRoutes.MyProfile.route) {
                    MainTabPagerScreen(navController = navController, initialTab = 5)
                }
                composable(ScreenRoutes.SettingsPrivacy.route) {
                    SettingsPrivacyScreen(navController = navController)
                }
                composable(ScreenRoutes.AIHelpAssistant.route) {
                    AIHelpAssistantScreen(navController = navController)
                }
                composable(ScreenRoutes.AdminScrapingStatus.route) {
                    com.jobguardai.jobguardai.ui.screens.AdminScrapingStatusScreen(navController = navController)
                }
                composable(
                    route = ScreenRoutes.CareerPortalViewer.route,
                    arguments = listOf(
                        navArgument("url") { type = NavType.StringType; defaultValue = "" },
                        navArgument("jobId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" },
                        navArgument("company") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { backStackEntry ->
                    val url = backStackEntry.arguments?.getString("url")?.let {
                        try { java.net.URLDecoder.decode(it, "UTF-8") } catch (_: Exception) { it }
                    } ?: ""
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                    val title = backStackEntry.arguments?.getString("title")?.let {
                        try { java.net.URLDecoder.decode(it, "UTF-8") } catch (_: Exception) { it }
                    } ?: ""
                    val company = backStackEntry.arguments?.getString("company")?.let {
                        try { java.net.URLDecoder.decode(it, "UTF-8") } catch (_: Exception) { it }
                    } ?: ""

                    CareerPortalViewerScreen(
                        navController = navController,
                        portalUrl = url,
                        jobId = jobId,
                        jobTitle = title,
                        companyName = company
                    )
                }
            }
        }
        }
    }
}
