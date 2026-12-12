package com.h2.wellspend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.h2.wellspend.data.AppDatabase
import com.h2.wellspend.data.WellSpendRepository
import com.h2.wellspend.ui.components.OnboardingScreen
import com.h2.wellspend.ui.theme.WellSpendTheme
import com.h2.wellspend.ui.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(this)
        val repository = WellSpendRepository(database)
        val viewModelFactory = MainViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[MainViewModel::class.java]

        setContent {
            val startupState by viewModel.startupState.collectAsState()
            val themeMode by viewModel.themeMode.collectAsState()
            val dynamicColor by viewModel.dynamicColor.collectAsState()
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
            val accounts by viewModel.accounts.collectAsState()

            val effectiveThemeMode = when (startupState) {
                is MainViewModel.StartupState.Ready -> themeMode
                MainViewModel.StartupState.Loading -> "SYSTEM"
            }
            val effectiveDynamicColor = when (startupState) {
                is MainViewModel.StartupState.Ready -> dynamicColor
                MainViewModel.StartupState.Loading -> true
            }

            val darkTheme = when (effectiveThemeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            WellSpendTheme(
                darkTheme = darkTheme,
                dynamicColor = effectiveDynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (val ready = startupState) {
                        MainViewModel.StartupState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        is MainViewModel.StartupState.Ready -> {
                            val isOnboarded = onboardingCompleted || ready.initialOnboardingCompleted
                            if (isOnboarded) {
                                val updateViewModel: UpdateViewModel = viewModel(
                                    factory = UpdateViewModel.Factory(applicationContext)
                                )
                                LaunchedEffect(Unit) {
                                    updateViewModel.checkForUpdates()
                                }
                                MainScreen(viewModel = viewModel, updateViewModel = updateViewModel)
                            } else {
                                OnboardingScreen(
                                    onComplete = { viewModel.completeOnboarding() },
                                    onThemeChange = { viewModel.updateThemeMode(it) },
                                    onDynamicColorChange = { viewModel.updateDynamicColor(it) },
                                    onCurrencyChange = { viewModel.updateCurrency(it) },
                                    onImportData = { uri ->
                                        viewModel.importData(uri, contentResolver) { _, _ -> }
                                    },
                                    onCreateAccount = { acc ->
                                        viewModel.saveAccount(acc, emptyList(), null)
                                    },
                                    onCategoriesSelected = { categories ->
                                        viewModel.addCategories(categories)
                                    },
                                    existingAccounts = accounts,
                                    initialTheme = themeMode,
                                    initialDynamicColor = dynamicColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
