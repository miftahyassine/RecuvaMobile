package com.recuva.mobile.presentation.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.dashboard.DashboardScreen
import com.recuva.mobile.presentation.details.DetailsScreen
import com.recuva.mobile.presentation.onboarding.OnboardingScreen
import com.recuva.mobile.presentation.onboarding.SplashScreen
import com.recuva.mobile.presentation.permissions.PermissionsScreen
import com.recuva.mobile.presentation.preview.PreviewScreen
import com.recuva.mobile.presentation.restore.RestoreProgressScreen
import com.recuva.mobile.presentation.restore.RestoreResultScreen
import com.recuva.mobile.presentation.results.ResultsScreen
import com.recuva.mobile.presentation.scanner.ScanningScreen
import com.recuva.mobile.presentation.settings.AboutScreen
import com.recuva.mobile.presentation.settings.HistoryScreen
import com.recuva.mobile.presentation.settings.SettingsScreen
import com.recuva.mobile.utils.PermissionChecker

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val PERMISSIONS = "permissions"
    const val DASHBOARD = "dashboard"
    const val SCANNING = "scanning"
    const val RESULTS = "results/{tab}"
    const val PREVIEW = "preview/{id}"
    const val DETAILS = "details/{id}"
    const val RESTORING = "restoring"
    const val RESTORE_RESULT = "restore_result"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    fun results(tab: String = "ALL") = "results/$tab"
    fun preview(id: String) = "preview/$id"
    fun details(id: String) = "details/$id"
}

private fun NavController.goHome() {
    if (!popBackStack(Routes.DASHBOARD, false)) {
        navigate(Routes.DASHBOARD) { popUpTo(graph.findStartDestination().id) { inclusive = true } }
    }
}

@Composable
fun AppNavigation(vm: MainViewModel) {
    val nav = rememberNavController()
    val ctx = LocalContext.current

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NavHost(
            navController = nav, startDestination = Routes.SPLASH,
            enterTransition = { fadeIn(tween(220)) }, exitTransition = { fadeOut(tween(220)) },
            popEnterTransition = { fadeIn(tween(220)) }, popExitTransition = { fadeOut(tween(220)) }
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(vm) { onboarded ->
                    nav.navigate(if (onboarded) Routes.DASHBOARD else Routes.ONBOARDING) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinish = {
                    vm.setOnboarded()
                    nav.navigate(Routes.PERMISSIONS) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                })
            }
            composable(Routes.PERMISSIONS) { PermissionsScreen(onContinue = { nav.goHome() }) }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    vm = vm,
                    onScan = {
                        if (PermissionChecker.hasMedia(ctx)) {
                            vm.startScan(); nav.navigate(Routes.SCANNING)
                        } else nav.navigate(Routes.PERMISSIONS)
                    },
                    onCategory = { nav.navigate(Routes.results(it)) },
                    onOpenFile = { nav.navigate(Routes.preview(it)) },
                    onHistory = { nav.navigate(Routes.HISTORY) },
                    onSettings = { nav.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.SCANNING) {
                ScanningScreen(vm, onFinished = {
                    vm.clearScanFinished()
                    nav.navigate(Routes.results("ALL")) { popUpTo(Routes.SCANNING) { inclusive = true } }
                })
            }
            composable(Routes.RESULTS) { e ->
                ResultsScreen(
                    vm = vm, initialTab = e.arguments?.getString("tab") ?: "ALL",
                    onBack = { nav.popBackStack() },
                    onOpen = { nav.navigate(Routes.preview(it)) },
                    onRestoreStarted = { nav.navigate(Routes.RESTORING) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                    onScan = {
                        if (PermissionChecker.hasMedia(ctx)) {
                            vm.startScan(); nav.navigate(Routes.SCANNING)
                        } else nav.navigate(Routes.PERMISSIONS)
                    }
                )
            }
            composable(Routes.PREVIEW) { e ->
                PreviewScreen(vm, e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() },
                    onDetails = { nav.navigate(Routes.details(it)) })
            }
            composable(Routes.DETAILS) { e ->
                DetailsScreen(vm, e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
            }
            composable(Routes.RESTORING) {
                RestoreProgressScreen(vm, onFinished = {
                    nav.navigate(Routes.RESTORE_RESULT) { popUpTo(Routes.RESTORING) { inclusive = true } }
                })
            }
            composable(Routes.RESTORE_RESULT) {
                RestoreResultScreen(vm, onDone = { vm.resetRestore(); vm.clearSelection(); nav.goHome() })
            }
            composable(Routes.HISTORY) { HistoryScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Routes.SETTINGS) {
                SettingsScreen(vm, onBack = { nav.popBackStack() },
                    onAbout = { nav.navigate(Routes.ABOUT) }, onPermissions = { nav.navigate(Routes.PERMISSIONS) })
            }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
