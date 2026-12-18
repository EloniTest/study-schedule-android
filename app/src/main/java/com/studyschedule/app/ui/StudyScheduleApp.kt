package com.studyschedule.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.studyschedule.app.core.AppContainer
import com.studyschedule.app.ui.admin.AdminScreen
import com.studyschedule.app.ui.auth.LoginScreen
import com.studyschedule.app.ui.schedule.ScheduleScreen
import com.studyschedule.app.ui.schedule.ScheduleViewModel
import com.studyschedule.app.ui.settings.SettingsScreen
import com.studyschedule.app.ui.update.UpdateAvailableDialog
import com.studyschedule.app.ui.update.UpdateViewModel

@Composable
fun StudyScheduleApp(container: AppContainer) {
    val navController = rememberNavController()
    val scheduleViewModel: ScheduleViewModel = viewModel(
        factory = scheduleViewModelFactory(container),
    )
    val updateViewModel: UpdateViewModel = viewModel(
        factory = updateViewModelFactory(container),
    )
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Route.SCHEDULE,
        ) {
            composable(Route.SCHEDULE) {
                ScheduleScreen(
                    viewModel = scheduleViewModel,
                    onLogin = { navController.navigate(Route.LOGIN) },
                    onSettings = { navController.navigate(Route.SETTINGS) },
                    onAdmins = { navController.navigate(Route.ADMINS) },
                )
            }
            composable(Route.LOGIN) {
                LoginScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onLoggedIn = { navController.popBackStack() },
                )
            }
            composable(Route.SETTINGS) {
                SettingsScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Route.LOGIN) },
                )
            }
            composable(Route.ADMINS) {
                AdminScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }

    updateState.update?.let { update ->
        UpdateAvailableDialog(
            update = update,
            onLater = { updateViewModel.dismiss() },
            onNow = {
                updateViewModel.dismiss()
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)),
                    )
                }.onFailure {
                    Toast.makeText(
                        context,
                        "Не удалось открыть браузер. Попробуйте ещё раз.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            },
        )
    }
}

private object Route {
    const val SCHEDULE = "schedule"
    const val LOGIN = "login"
    const val SETTINGS = "settings"
    const val ADMINS = "admins"
}
