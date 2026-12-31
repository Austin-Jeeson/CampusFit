package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.CampusDate
import com.example.data.CampusFitRepository
import com.example.ui.CampusFitViewModel
import com.example.ui.CampusTab
import com.example.ui.ClearAllConfirmDialog
import com.example.ui.EditGoalDialog
import com.example.ui.LogActivityBottomSheet
import com.example.ui.TodayScreen
import com.example.ui.WeekScreen
import com.example.ui.theme.CampusFitTheme
import com.example.ui.theme.NotoSansMalayalamFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val repository = remember(context) { CampusFitRepository(context) }
            val viewModel: CampusFitViewModel = viewModel(
                factory = CampusFitViewModel.Factory(repository),
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            CampusFitTheme(useMalayalam = uiState.language == AppLanguage.MALAYALAM) {
                CampusFitApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusFitApp(viewModel: CampusFitViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val locale = remember(uiState.language) { Locale.forLanguageTag(uiState.language.code) }
    val localizedConfiguration = remember(baseConfiguration, locale) {
        Configuration(baseConfiguration).apply { setLocale(locale) }
    }
    val localizedContext = remember(baseContext, localizedConfiguration) {
        baseContext.createConfigurationContext(localizedConfiguration)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        LocalResources provides localizedContext.resources,
    ) {
        CampusFitAppContent(
            viewModel = viewModel,
            uiState = uiState,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampusFitAppContent(
    viewModel: CampusFitViewModel,
    uiState: com.example.ui.CampusFitUiState,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var showLogSheet by rememberSaveable { mutableStateOf(false) }
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    // Refresh local calendar date whenever the app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Automatically roll over date at local midnight while the app is open
    LaunchedEffect(uiState.todayKey) {
        while (true) {
            delay(CampusDate.millisUntilNextMidnight())
            viewModel.refreshDate()
        }
    }

    // Return to Today tab on system back from Week tab
    BackHandler(enabled = uiState.selectedTab == CampusTab.WEEK) {
        viewModel.selectTab(CampusTab.TODAY)
    }

    val undoLabel = stringResource(R.string.action_undo)
    val waterUndoneMessage = stringResource(R.string.today_water_undone)
    val clearedMessage = stringResource(R.string.clear_done_message)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                    actions = {
                        val switchCd = stringResource(R.string.language_switch_cd)
                        OutlinedButton(
                            onClick = { viewModel.toggleLanguage() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = switchCd }
                                .testTag("language_switch_button"),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.language_switch_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (uiState.language == AppLanguage.ENGLISH) {
                                        NotoSansMalayalamFontFamily
                                    } else {
                                        PlusJakartaSansFontFamily
                                    },
                                ),
                                maxLines = 1,
                            )
                        }

                        IconButton(
                            onClick = { showClearDialog = true },
                            enabled = uiState.hasAnyEntries,
                            modifier = Modifier.testTag("clear_all_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.action_clear_all_cd),
                                tint = if (uiState.hasAnyEntries) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                },
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 0.dp,
                    ) {
                        CampusTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tabLabelRes(tab)),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        CampusTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tabLabelRes(tab)),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (uiState.selectedTab) {
                    CampusTab.TODAY -> TodayScreen(
                        uiState = uiState,
                        onOpenLogSheet = { showLogSheet = true },
                        onOpenGoalDialog = { showGoalDialog = true },
                        onAddWater = { viewModel.addWaterDrink() },
                        onUndoWater = {
                            if (viewModel.undoLastWaterDrinkToday()) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = waterUndoneMessage,
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            }
                        },
                        onDeleteActivity = { entry ->
                            val removed = viewModel.deleteActivity(entry.id)
                            if (removed != null) {
                                val typeLabel = context.getString(removed.type.labelRes)
                                val msg = context.getString(
                                    R.string.today_entry_deleted,
                                    typeLabel,
                                    removed.minutes,
                                )
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = msg,
                                        actionLabel = undoLabel,
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoDeleteActivity()
                                    }
                                }
                            }
                        },
                    )

                    CampusTab.WEEK -> WeekScreen(
                        uiState = uiState,
                        onSelectDay = { viewModel.selectWeekDay(it) },
                    )
                }
            }
        }
    }

    if (showLogSheet) {
        LogActivityBottomSheet(
            onDismiss = { showLogSheet = false },
            onSave = { type, rawMinutes -> viewModel.logActivity(type, rawMinutes) },
        )
    }

    if (showGoalDialog) {
        EditGoalDialog(
            currentGoalMinutes = uiState.dailyGoalMinutes,
            onDismiss = { showGoalDialog = false },
            onSave = { rawMinutes -> viewModel.updateDailyGoal(rawMinutes) },
        )
    }

    if (showClearDialog) {
        ClearAllConfirmDialog(
            dailyGoalMinutes = uiState.dailyGoalMinutes,
            onDismiss = { showClearDialog = false },
            onConfirm = {
                viewModel.clearAllEntries()
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = clearedMessage,
                        duration = SnackbarDuration.Short,
                    )
                }
            },
        )
    }
}

private fun tabIcon(tab: CampusTab, selected: Boolean) = when (tab) {
    CampusTab.TODAY -> if (selected) Icons.Filled.Today else Icons.Outlined.Today
    CampusTab.WEEK -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
}

private fun tabLabelRes(tab: CampusTab): Int = when (tab) {
    CampusTab.TODAY -> R.string.tab_today
    CampusTab.WEEK -> R.string.tab_week
}
