package com.example.subsscription.ui.screens.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.subsscription.R
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.ValueSurveyEntity
import com.example.subsscription.domain.Intention
import com.example.subsscription.domain.RenewalStatus
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.components.Likert
import com.example.subsscription.ui.components.RadioGroup
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.components.ScreenColumn
import com.example.subsscription.ui.components.ScreenTitle
import com.example.subsscription.ui.components.HeaderBack
import com.example.subsscription.ui.components.CtaButton
import com.example.subsscription.ui.theme.Ws
import com.example.subsscription.ui.label
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Spacing


@Composable
internal fun FormScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    ScreenColumn {
        HeaderBack(title, null, onBack)
        content()
    }
}

@Composable
internal fun rememberCycle(vm: SurveyViewModel, cycleId: Long): Pair<ServiceEntity, BillingCycleEntity>? {
    var data by remember { mutableStateOf<Pair<ServiceEntity, BillingCycleEntity>?>(null) }
    LaunchedEffect(cycleId) {
        data = vm.loadCycle(cycleId) ?: return@LaunchedEffect
    }
    return data
}
