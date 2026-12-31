package com.example.subsscription.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.subsscription.AppContainer
import com.example.subsscription.WorthScoreApp
import com.example.subsscription.ui.screens.allservices.AllServicesViewModel
import com.example.subsscription.ui.screens.auth.AuthViewModel
import com.example.subsscription.ui.screens.calendar.CalendarViewModel
import com.example.subsscription.ui.screens.dashboard.DashboardViewModel
import com.example.subsscription.ui.screens.detail.DetailViewModel
import com.example.subsscription.ui.screens.editservice.EditServiceViewModel
import com.example.subsscription.ui.screens.emailimport.EmailImportViewModel
import com.example.subsscription.ui.screens.notifications.NotificationsViewModel
import com.example.subsscription.ui.screens.onboarding.OnboardingViewModel
import com.example.subsscription.ui.screens.profile.ProfileViewModel
import com.example.subsscription.ui.screens.settings.SettingsViewModel
import com.example.subsscription.ui.screens.summary.SummaryViewModel
import com.example.subsscription.ui.screens.survey.SurveyViewModel
import com.example.subsscription.ui.screens.trend.TrendViewModel

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WorthScoreApp).container

/** factory เดียวที่สร้าง ViewModel ได้ทุกหน้า ใช้คู่กับ viewModel(factory = AppViewModelFactory) */
val AppViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer { container().run { AppViewModel(settings, auth, profile, appScope) } }
    initializer { container().run { AuthViewModel(auth, settings, appScope) } }
    initializer { container().run { OnboardingViewModel(repository, profile, installed, appScope) } }
    initializer { container().run { DashboardViewModel(repository, settings, profile, appScope) } }
    initializer { container().run { NotificationsViewModel(repository, profile, appScope) } }
    initializer { container().run { CalendarViewModel(repository, appScope) } }
    initializer { container().run { AllServicesViewModel(repository, appScope) } }
    initializer { container().run { SummaryViewModel(repository, appScope) } }
    initializer { container().run { TrendViewModel(repository, appScope) } }
    initializer { container().run { DetailViewModel(repository, settings, driveQuota, appScope) } }
    initializer { container().run { EditServiceViewModel(repository, profile, installed, images, rates, appScope) } }
    initializer { container().run { EmailImportViewModel(repository, profile, installed, gmail, rates, appScope) } }
    initializer { container().run { SurveyViewModel(repository, appScope) } }
    initializer { container().run { SettingsViewModel(repository, settings, profile, appScope) } }
    initializer { container().run { ProfileViewModel(repository, settings, auth, profile, appScope) } }
}
