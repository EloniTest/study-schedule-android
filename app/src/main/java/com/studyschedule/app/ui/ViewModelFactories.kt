package com.studyschedule.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.studyschedule.app.core.AppContainer
import com.studyschedule.app.ui.admin.AdminViewModel
import com.studyschedule.app.ui.auth.AuthViewModel
import com.studyschedule.app.ui.schedule.ScheduleViewModel
import com.studyschedule.app.ui.settings.SettingsViewModel
import com.studyschedule.app.ui.update.UpdateViewModel

fun scheduleViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            ScheduleViewModel(
                scheduleRepository = container.scheduleRepository,
                authRepository = container.authRepository,
                reminderManager = container.reminderManager,
            )
        }
    }

fun authViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AuthViewModel(container.authRepository)
        }
    }

fun settingsViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            SettingsViewModel(
                settingsRepository = container.settingsRepository,
                authRepository = container.authRepository,
                reminderManager = container.reminderManager,
            )
        }
    }

fun adminViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            AdminViewModel(
                adminRepository = container.adminRepository,
                authRepository = container.authRepository,
            )
        }
    }

fun updateViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            UpdateViewModel(container.updateRepository)
        }
    }
