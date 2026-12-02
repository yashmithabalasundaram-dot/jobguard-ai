package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.R
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.repository.JobRepository
import com.jobguardai.jobguardai.ui.components.TrendingAppBackground
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(navController: NavController) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        // Warm up jobs cache during splash so Home & Search render immediately
        launch(Dispatchers.IO) {
            try {
                JobRepository().getJobs().collect {}
            } catch (_: Exception) {}
        }
        delay(1200)
        val session = SessionManager.getInstance(context)
        if (session.isLoggedIn()) {
            navController.navigate(ScreenRoutes.HomeDashboard.route) {
                popUpTo(ScreenRoutes.Splash.route) { inclusive = true }
            }
        } else {
            navController.navigate(ScreenRoutes.Onboarding.route) {
                popUpTo(ScreenRoutes.Splash.route) { inclusive = true }
            }
        }
    }

    TrendingAppBackground {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(20.dp, RoundedCornerShape(32.dp), ambientColor = Color(0xFF4F46E5), spotColor = Color(0xFF818CF8))
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF070D22),
                                    Color(0xFF151942),
                                    Color(0xFF231F5E)
                                )
                            )
                        )
                        .border(1.5.dp, Color(0x55A5B4FC), RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "JobGuard AI Logo",
                        modifier = Modifier.size(112.dp)
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "JobGuard AI",
                    color = TextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Smart & Safe Career Platform",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreview() {
    JobguardAiTheme {
        SplashScreen(rememberNavController())
    }
}
