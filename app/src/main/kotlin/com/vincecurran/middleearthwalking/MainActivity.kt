package com.vincecurran.middleearthwalking

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val model by viewModels<JourneyViewModel>()
    private val fellowship by viewModels<FellowshipViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val state by model.state.collectAsStateWithLifecycle()
                val askForSteps = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract(),
                ) { model.refresh() }
                val askForBackground = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract(),
                ) { model.setAlerts(true) }
                val askForNotifications = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { askForBackground.launch(StepSource.BACKGROUND_PERMISSIONS) }
                val askForWidget = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract(),
                ) { model.refresh() }
                val saveBackup = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json"),
                ) { file -> file?.let(model::saveBackup) }
                val openBackup = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { file -> file?.let(model::openBackup) }
                val offered by model.offered.collectAsStateWithLifecycle()
                offered?.let {
                    val units = (state as? UiState.Walking)?.settings?.units ?: Units.MILES
                    RestoreDialog(it, units, onRestore = { model.restore(it) }, onDismiss = { model.offered.value = null })
                }
                val group by fellowship.state.collectAsStateWithLifecycle()
                // Each fresh reading goes to the group, which sends back where everyone else is.
                val walking = state as? UiState.Walking
                LaunchedEffect(walking) { walking?.let(fellowship::sync) }
                JourneyScreen(
                    state = state,
                    onAskPermission = { askForSteps.launch(StepSource.PERMISSIONS) },
                    onRetry = model::refresh,
                    onChooseRoute = model::chooseRoute,
                    onStepsPerMile = model::setStepsPerMile,
                    onHeight = model::setHeight,
                    onUnits = model::setUnits,
                    onRestart = model::restart,
                    onEnterProgress = model::enterProgress,
                    onAllowWidget = { askForWidget.launch(StepSource.BACKGROUND_PERMISSIONS) },
                    onSaveBackup = { saveBackup.launch("middle-earth-walking-${LocalDate.now()}.json") },
                    // Some file apps don't know what a .json file is, so this shows every file.
                    onOpenBackup = { openBackup.launch(arrayOf("*/*")) },
                    onAlerts = { on ->
                        when {
                            !on -> model.setAlerts(false)
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                                askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else -> askForBackground.launch(StepSource.BACKGROUND_PERMISSIONS)
                        }
                    },
                    friends = group.walkers.orEmpty(),
                    fellowship = if (!fellowship.available) null else { me ->
                        FellowshipScreen(
                            state = group,
                            me = me,
                            onCreate = { name, player -> fellowship.create(name, player, me) },
                            onJoin = { code, player -> fellowship.join(code, player, me) },
                            onRefresh = { fellowship.sync(me) },
                            onLeave = fellowship::leave,
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Scaffold { insets ->
                    Text(
                        "Middle-earth Walking reads your step count to work out how far along the route you are. " +
                            "It only reads steps, never writes them. Your steps stay on this phone.\n\n" +
                            "If you turn on stop notifications or let the widget update itself, it also reads your steps about every half hour " +
                            "while it is closed." +
                            if (FELLOWSHIPS) {
                                "\n\nIf you join a fellowship, the app sends its members the name you choose, your route, " +
                                    "how far you have walked and how many days you have been walking. This is stored online " +
                                    "with Google Firebase. Leaving the fellowship deletes it."
                            } else {
                                ""
                            },
                        Modifier.padding(insets).padding(24.dp),
                    )
                }
            }
        }
    }
}
