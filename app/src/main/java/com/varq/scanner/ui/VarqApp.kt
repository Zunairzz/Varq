package com.varq.scanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.varq.scanner.ui.components.BusyBar
import com.varq.scanner.ui.screens.DocumentScreen
import com.varq.scanner.ui.screens.FilesScreen
import com.varq.scanner.ui.screens.HomeScreen
import com.varq.scanner.ui.screens.IdCardScreen
import com.varq.scanner.ui.screens.MergeScreen
import com.varq.scanner.ui.screens.OcrScreen
import com.varq.scanner.ui.screens.PickDocScreen
import com.varq.scanner.ui.screens.SearchScreen
import com.varq.scanner.ui.screens.SettingsScreen
import com.varq.scanner.ui.screens.SignScreen
import com.varq.scanner.ui.screens.ToolsScreen
import com.varq.scanner.ui.screens.WelcomeScreen
import com.varq.scanner.ui.theme.Varq

/** Screen addresses. Arguments are part of the route so the back stack survives rotation. */
object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val FILES = "files"
    const val SEARCH = "search"
    const val TOOLS = "tools"
    const val MERGE = "merge"
    const val SETTINGS = "settings"
    const val ID_CARD = "idcard"
    fun doc(id: String, share: Boolean = false) = "doc/$id?share=$share"
    fun pick(tool: String) = "pick/$tool"
    fun ocr(id: String, page: Int = 0) = "ocr/$id/$page"
    fun sign(id: String, page: Int) = "sign/$id/$page"
}

/** What a tool does once the user has picked a document. */
object Tools {
    const val COMPRESS = "compress"
    const val TEXT = "text"
    const val SIGN = "sign"
    const val SPLIT = "split"
    const val MERGE = "merge"
}

@Composable
fun VarqApp(vm: VarqViewModel = viewModel()) {
    val nav = rememberNavController()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val start = remember { if (settings.onboarded) Routes.HOME else Routes.WELCOME }

    Box(
        Modifier
            .fillMaxSize()
            .background(Varq.colors.ground)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        NavHost(navController = nav, startDestination = start) {
            composable(Routes.WELCOME) {
                WelcomeScreen(onStart = {
                    vm.finishOnboarding()
                    nav.navigate(Routes.HOME) { popUpTo(Routes.WELCOME) { inclusive = true } }
                })
            }
            composable(Routes.HOME) { HomeScreen(vm, nav) }
            composable(Routes.FILES) { FilesScreen(vm, nav) }
            composable(Routes.SEARCH) { SearchScreen(vm, nav) }
            composable(Routes.TOOLS) { ToolsScreen(vm, nav) }
            composable(Routes.MERGE) { MergeScreen(vm, nav) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, nav) }
            composable(Routes.ID_CARD) { IdCardScreen(vm, nav) }
            composable(
                "doc/{id}?share={share}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("share") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val share = entry.arguments?.getBoolean("share") ?: false
                DocumentScreen(vm, nav, id, openShare = share)
            }
            composable("pick/{tool}") { entry ->
                PickDocScreen(vm, nav, entry.arguments?.getString("tool").orEmpty())
            }
            composable(
                "ocr/{id}/{page}",
                arguments = listOf(navArgument("page") { type = NavType.IntType }),
            ) { entry ->
                OcrScreen(vm, nav, entry.arguments?.getString("id").orEmpty(), entry.arguments?.getInt("page") ?: 0)
            }
            composable(
                "sign/{id}/{page}",
                arguments = listOf(navArgument("page") { type = NavType.IntType }),
            ) { entry ->
                SignScreen(vm, nav, entry.arguments?.getString("id").orEmpty(), entry.arguments?.getInt("page") ?: 0)
            }
        }
        Column { BusyBar(busy) }
    }
}

/** Opens a freshly saved document with its share sheet, replacing the screen we came from. */
fun NavHostController.openNewDoc(id: String) {
    navigate(Routes.doc(id, share = true)) { launchSingleTop = true }
}
