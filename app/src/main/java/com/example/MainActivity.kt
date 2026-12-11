package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.history.HistoryViewModel
import com.example.ui.history.ProgressHistoryScreen
import com.example.ui.home.GuideHomeScreen
import com.example.ui.maneuvers.ManeuversScreen
import com.example.ui.session.ActiveSessionScreen
import com.example.ui.session.SessionStage
import com.example.ui.session.SessionViewModel
import com.example.ui.theme.CoolMistText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TealDeep
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.VertiGuideTheme

private enum class TopTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  GUIDE("guide", R.string.nav_guide, Icons.Rounded.Explore, Icons.Outlined.Explore),
  MANEUVERS(
    "maneuvers",
    R.string.nav_maneuvers,
    Icons.AutoMirrored.Rounded.MenuBook,
    Icons.AutoMirrored.Outlined.MenuBook,
  ),
  PROGRESS("progress", R.string.nav_progress, Icons.Rounded.Timeline, Icons.Outlined.Timeline),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(SlateSurface.toArgb()),
    )
    setContent {
      VertiGuideTheme {
        VertiGuideRoot()
      }
    }
  }
}

@Composable
fun VertiGuideRoot(
  sessionViewModel: SessionViewModel = viewModel(),
  historyViewModel: HistoryViewModel = viewModel(),
) {
  val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()
  val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: TopTab.GUIDE.route

  val inGuidedSession = sessionState.stage != SessionStage.SETUP

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!inGuidedSession && !useRail) {
          NavigationBar(containerColor = SlateSurface) {
            TopTab.entries.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = TealPrimary,
                  selectedTextColor = TealPrimary,
                  indicatorColor = TealDeep,
                  unselectedIconColor = CoolMistText,
                  unselectedTextColor = CoolMistText,
                ),
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      if (inGuidedSession) {
        ActiveSessionScreen(
          state = sessionState,
          onCalibrateNow = sessionViewModel::calibrateAndBegin,
          onStartHandsFreeCountdown = sessionViewModel::startHandsFreeCalibrationCountdown,
          onRecalibrate = sessionViewModel::recalibrateNow,
          onTogglePause = sessionViewModel::togglePause,
          onToggleVoice = sessionViewModel::toggleVoice,
          onPreviousStep = { sessionViewModel.goToStep(sessionState.currentStepIndex - 1) },
          onNextStep = { sessionViewModel.goToStep(sessionState.currentStepIndex + 1) },
          onEndEarly = sessionViewModel::endSessionEarly,
          onPostVertigoChange = sessionViewModel::setPostVertigoScore,
          onNotesChange = sessionViewModel::setSessionNotes,
          onSaveSession = {
            sessionViewModel.saveSessionAndExit {
              navController.navigate(TopTab.PROGRESS.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                  saveState = true
                }
                launchSingleTop = true
              }
            }
          },
          onDiscardSession = {
            sessionViewModel.discardAndExit {}
          },
          modifier = Modifier.padding(innerPadding),
        )
      } else {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail(containerColor = SlateSurface) {
              TopTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationRailItem(
                  selected = selected,
                  onClick = {
                    navController.navigate(tab.route) {
                      popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                      }
                      launchSingleTop = true
                      restoreState = true
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = TealPrimary,
                    selectedTextColor = TealPrimary,
                    indicatorColor = TealDeep,
                    unselectedIconColor = CoolMistText,
                    unselectedTextColor = CoolMistText,
                  ),
                  modifier = Modifier.testTag("rail_${tab.route}"),
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = TopTab.GUIDE.route,
            modifier = Modifier.weight(1f),
          ) {
            composable(TopTab.GUIDE.route) {
              GuideHomeScreen(
                state = sessionState,
                onSelectEar = sessionViewModel::selectEar,
                onSelectMount = sessionViewModel::selectMount,
                onSelectManeuver = sessionViewModel::selectManeuver,
                onPreVertigoChange = sessionViewModel::setPreVertigoScore,
                onToggleVoice = sessionViewModel::toggleVoice,
                onToggleChimes = sessionViewModel::toggleChimes,
                onStartGuidedSession = sessionViewModel::enterCalibration,
                onOpenManeuverPreview = { maneuver ->
                  sessionViewModel.selectManeuver(maneuver)
                  navController.navigate(TopTab.MANEUVERS.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
              )
            }
            composable(TopTab.MANEUVERS.route) {
              ManeuversScreen(
                selectedManeuver = sessionState.maneuverType,
                selectedEar = sessionState.affectedEar,
                onSelectManeuver = sessionViewModel::selectManeuver,
                onSelectEar = sessionViewModel::selectEar,
                onUseForSession = { maneuver, ear ->
                  sessionViewModel.selectEar(ear)
                  sessionViewModel.selectManeuver(maneuver)
                  navController.navigate(TopTab.GUIDE.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                  }
                },
              )
            }
            composable(TopTab.PROGRESS.route) {
              ProgressHistoryScreen(
                state = historyState,
                onDeleteSession = historyViewModel::deleteSession,
              )
            }
          }
        }
      }
    }
  }
}
