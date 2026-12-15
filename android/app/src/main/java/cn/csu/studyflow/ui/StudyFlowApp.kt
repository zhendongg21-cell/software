package cn.csu.studyflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cn.csu.studyflow.data.local.CorrectionState
import cn.csu.studyflow.data.local.rememberCorrectionState
import cn.csu.studyflow.data.mock.MockData
import cn.csu.studyflow.data.model.Scene
import cn.csu.studyflow.ui.components.StudyFlowTopBar
import cn.csu.studyflow.ui.screens.BridgeScreen
import cn.csu.studyflow.ui.screens.CourseHomeScreen
import cn.csu.studyflow.ui.screens.DataManagementScreen
import cn.csu.studyflow.ui.screens.HandwritingTestScreen
import cn.csu.studyflow.ui.screens.KernelWorkspaceScreen
import cn.csu.studyflow.ui.screens.LearningScreen
import cn.csu.studyflow.ui.screens.MaterialsScreen
import cn.csu.studyflow.ui.screens.OnboardingScreen
import cn.csu.studyflow.ui.screens.ProfileScreen
import cn.csu.studyflow.ui.screens.ReviewScreen
import cn.csu.studyflow.ui.screens.SearchScreen
import cn.csu.studyflow.ui.screens.StatsScreen
import cn.csu.studyflow.ui.state.PageState
import cn.csu.studyflow.ui.state.PageStateContent
import cn.csu.studyflow.ui.state.rememberTaskCompletionState
import cn.csu.studyflow.ui.theme.ThemeMode

/** 一级导航只承载学习主路径；章节、复习和实验能力均降为二级内容。 */
internal data class TopDest(val label: String, val icon: ImageVector, val route: String)

internal val topDests = listOf(
    TopDest("首页", Icons.Filled.Home, "home"),
    TopDest("学习", Icons.Filled.List, "learning"),
    TopDest("资料", Icons.Filled.Create, "library"),
    TopDest("统计", Icons.Filled.Star, "stats"),
    TopDest("我的", Icons.Filled.Person, "profile"),
)

@Composable
fun StudyFlowApp(
    windowSizeClass: WindowSizeClass,
    startRoute: String = "home",
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    reduceMotion: Boolean = false,
    onReduceMotionChange: (Boolean) -> Unit = {},
) {
    val navController = rememberNavController()
    // 修正和任务状态位于 NavHost 之上，一级 Tab 切换不会重建或丢失。
    val corrections: CorrectionState = rememberCorrectionState()
    val completionState = rememberTaskCompletionState()
    var sceneId by rememberSaveable { mutableStateOf(MockData.scenes.first().id) }

    // 冷启动向导
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("studyflow-prefs", android.content.Context.MODE_PRIVATE)
    var showOnboarding by rememberSaveable {
        mutableStateOf(!prefs.getBoolean("onboarding_done", false))
    }
    if (showOnboarding) {
        OnboardingScreen { scene, goal, slot ->
            prefs.edit()
                .putBoolean("onboarding_done", true)
                .putString("onboarding_scene", scene)
                .putString("onboarding_goal", goal)
                .putString("onboarding_slot", slot)
                .apply()
            sceneId = scene
            showOnboarding = false
        }
    }
    val resolvedScene = MockData.scenes.firstOrNull { it.id == sceneId }
        ?: MockData.scenes.first().also { sceneId = it.id }
    val scene = resolvedScene

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val wide = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val selectedTopRoute = currentRoute.selectedTopRoute()

    Scaffold(
        topBar = {
            if (currentRoute.showsCourseContext()) {
                Column {
                    StudyFlowTopBar(
                        scenes = MockData.scenes,
                        currentScene = scene,
                        onSceneSelect = { sceneId = it },
                        onHandwritingTest = { navController.navigateSmart("handwriting") },
                    )
                    // 采集工坊快捷入口（48dp 触碰区）
                    Surface(
                        onClick = { navController.navigateSmart("bridge") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(0.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "采集工坊",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                "采集工坊 · 拍照、文件、语音与剪藏",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!wide) {
                NavigationBar {
                    topDests.forEach { dest ->
                        NavigationBarItem(
                            selected = selectedTopRoute == dest.route,
                            onClick = { navController.navigateSmart(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        },
    ) { inner ->
        if (wide) {
            Row(Modifier.fillMaxSize().padding(inner)) {
                NavigationRail(Modifier.fillMaxHeight()) {
                    topDests.forEach { dest ->
                        NavigationRailItem(
                            selected = selectedTopRoute == dest.route,
                            onClick = { navController.navigateSmart(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
                VerticalDivider()
                StudyFlowNavHost(
                    navController = navController,
                    scene = scene,
                    corrections = corrections,
                    completionState = completionState,
                    wide = true,
                    startRoute = startRoute,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    reduceMotion = reduceMotion,
                    onReduceMotionChange = onReduceMotionChange,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            StudyFlowNavHost(
                navController = navController,
                scene = scene,
                corrections = corrections,
                completionState = completionState,
                wide = false,
                startRoute = startRoute,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                reduceMotion = reduceMotion,
                onReduceMotionChange = onReduceMotionChange,
                modifier = Modifier.padding(inner),
            )
        }
    }
}

@Composable
private fun StudyFlowNavHost(
    navController: NavHostController,
    scene: Scene,
    corrections: CorrectionState,
    completionState: cn.csu.studyflow.ui.state.TaskCompletionState,
    wide: Boolean,
    startRoute: String,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    reduceMotion: Boolean,
    onReduceMotionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = startRoute, modifier = modifier) {
        composable("home") {
            LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("library/materials") }) {
                CourseHomeScreen(
                    scene = it,
                    completionState = completionState,
                    onContinue = { navController.navigateSmart("learning/chapters") },
                    onOpenReview = { navController.navigateSmart("home/review") },
                    onOpenSearch = { navController.navigateSmart("search") },
                    onOpenMaterials = { navController.navigateSmart("library/materials") },
                    onOpenMistakes = { navController.navigateSmart("library/mistakes") },
                )
            }
        }
        // 每个二级 Tab 使用独立 destination，避免共用保存槽导致滚动位置互相覆盖。
        listOf("courses", "plan", "final-review", "assignment").forEach { sub ->
            composable("learning/$sub") {
                LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("library/materials") }) {
                    LearningScreen(
                        scene = it,
                        sub = sub,
                        wide = wide,
                        corrections = corrections,
                        onSubChange = { next -> navController.navigateSmart("learning/$next") },
                        onOpenSearch = { navController.navigateSmart("search") },
                    )
                }
            }
        }
        // 旧章节深链保留，但视觉与选中态归入“学习”的课程详情。
        composable("chapters") {
            LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("library/materials") }) {
                LearningScreen(
                    scene = it,
                    sub = "chapters",
                    wide = wide,
                    corrections = corrections,
                    onSubChange = { sub -> navController.navigateSmart("learning/$sub") },
                    onOpenSearch = { navController.navigateSmart("search") },
                )
            }
        }
        listOf("materials", "mistakes").forEach { sub ->
            composable("library/$sub") {
                LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("search") }) {
                    MaterialsScreen(
                        scene = it,
                        sub = sub,
                        corrections = corrections,
                        onSubChange = { next -> navController.navigateSmart("library/$next") },
                    )
                }
            }
        }
        composable("search") {
            LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("library/materials") }) {
                SearchScreen(scene = it, corrections = corrections)
            }
        }
        composable("stats") {
            val state = if (scene.points.isEmpty() && scene.mistakes.isEmpty() && scene.plan.isEmpty()) {
                PageState.Empty("还没有统计数据", "完成一次学习或复习后再来看看", "去学习")
            } else {
                PageState.Content(scene)
            }
            PageStateContent(
                state = state,
                onRetry = {},
                onEmptyAction = { navController.navigateSmart("learning") },
            ) {
                StatsScreen(scene = it, onOpenLearning = { navController.navigateSmart("learning") })
            }
        }
        composable("profile") {
            ProfileScreen(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                reduceMotion = reduceMotion,
                onReduceMotionChange = onReduceMotionChange,
                onOpenLab = { navController.navigateSmart("profile/lab") },
                onOpenDataManagement = { navController.navigateSmart("profile/data") },
            )
        }
        composable("profile/data") {
            DataManagementScreen(sceneId = scene.id)
        }
        composable("profile/lab") {
            KernelWorkspaceScreen(
                scene = scene,
                onOpenHandwriting = { navController.navigateSmart("handwriting") },
            )
        }
        composable("bridge") {
            BridgeScreen(onClose = { navController.popBackStack() })
        }
        composable("home/review") {
            LocalSceneContent(scene, onOpenMaterials = { navController.navigateSmart("library/materials") }) {
                ReviewScreen(scene = it, sub = "review", onSubChange = {}, showTabs = false)
            }
        }
        // 旧复习/计划深链继续可用；新主导航分别落在首页待办和学习计划。
        listOf("review", "plan").forEach { sub ->
            composable("review/$sub") {
                ReviewScreen(
                    scene = scene,
                    sub = sub,
                    onSubChange = { navController.navigateSmart("review/$it") },
                )
            }
        }
        composable("handwriting") {
            HandwritingTestScreen(onOpenKernel = { navController.navigateSmart("profile/lab") })
        }
        composable("kernel") {
            KernelWorkspaceScreen(
                scene = scene,
                onOpenHandwriting = { navController.navigateSmart("handwriting") },
            )
        }
    }
}

@Composable
private fun LocalSceneContent(
    scene: Scene,
    onOpenMaterials: () -> Unit,
    content: @Composable (Scene) -> Unit,
) {
    val state = if (scene.courseName.isBlank()) {
        PageState.Empty("还没有课程", "先选择课程或浏览已有资料", "浏览资料")
    } else {
        PageState.Content(scene)
    }
    PageStateContent(state = state, onRetry = {}, onEmptyAction = onOpenMaterials, content = content)
}

private fun String?.isOn(base: String): Boolean =
    this != null && (this == base || this.startsWith("$base/"))

internal fun String?.selectedTopRoute(): String? = when {
    this.isOn("home") || this == "search" ||
        (this.isOn("review") && this?.endsWith("/review") == true) -> "home"
    this.isOn("learning") || this == "chapters" || this.isOn("review") -> "learning"
    this.isOn("library") -> "library"
    this == "stats" -> "stats"
    this.isOn("profile") || this == "kernel" || this == "handwriting" -> "profile"
    else -> null
}

private fun String?.showsCourseContext(): Boolean =
    this == null || this.isOn("home") || this.isOn("learning") || this == "chapters" ||
        this.isOn("library") || this == "search" || this.isOn("review")

internal fun resolveRoute(route: String): String = when (route) {
    "library" -> "library/materials"
    "learning" -> "learning/courses"
    "review" -> "review/review"
    else -> route
}

private fun NavHostController.navigateSmart(route: String) {
    val resolved = resolveRoute(route)
    val base = resolved.substringBefore("/")
    val topLevelRoute = route in topDests.map { it.route }
    val currentRoute = currentDestination?.route
    navigate(resolved) {
        launchSingleTop = true
        restoreState = true
        if (topLevelRoute) {
            // 五个一级 Tab 各自保存/恢复 back stack、rememberSaveable 与 LazyListState。
            popUpTo("home") { inclusive = false; saveState = true }
        } else if (route != base && currentRoute?.startsWith("$base/") == true) {
            // 具体的二级 destination 各自保存，切换子 Tab 不叠加返回栈。
            popUpTo(currentRoute.orEmpty()) { inclusive = true; saveState = true }
        }
    }
}
