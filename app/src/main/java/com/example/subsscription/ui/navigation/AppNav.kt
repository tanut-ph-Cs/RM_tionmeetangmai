package com.example.subsscription.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.subsscription.ui.AppViewModel
import com.example.subsscription.ui.screens.allservices.AllServicesScreen
import com.example.subsscription.ui.screens.auth.LoginScreen
import com.example.subsscription.ui.screens.auth.SignUpScreen
import com.example.subsscription.ui.screens.calendar.CalendarScreen
import com.example.subsscription.ui.screens.dashboard.DashboardScreen
import com.example.subsscription.ui.screens.detail.DetailScreen
import com.example.subsscription.ui.screens.editservice.EditServiceScreen
import com.example.subsscription.ui.screens.emailimport.EmailImportScreen
import com.example.subsscription.ui.screens.notifications.NotificationsScreen
import com.example.subsscription.ui.screens.onboarding.ConsentScreen
import com.example.subsscription.ui.screens.onboarding.SelectServicesScreen
import com.example.subsscription.ui.screens.onboarding.UsageAccessScreen
import com.example.subsscription.ui.screens.onboarding.WelcomeScreen
import com.example.subsscription.ui.screens.profile.ProfileScreen
import com.example.subsscription.ui.screens.settings.SettingsScreen
import com.example.subsscription.ui.screens.summary.SummaryScreen
import com.example.subsscription.ui.screens.survey.FollowUpScreen
import com.example.subsscription.ui.screens.survey.SurveyScreen
import com.example.subsscription.ui.screens.trend.TrendScreen

/**
 * แผนที่การนำทางของทั้งแอป — แต่ละหน้าสร้าง ViewModel ของตัวเอง (ดู ui/screens/<หน้า>/)
 * ไฟล์นี้รับผิดชอบแค่ว่าหน้าไหนไปหน้าไหน และการแสดง/ซ่อนเมนูล่าง
 */
@Composable
fun AppNav(
    vm: AppViewModel,
    sharedText: String?,
    onSharedConsumed: () -> Unit,
    openServiceId: Long?,
    onOpenConsumed: () -> Unit,
) {
    val session by vm.session.collectAsStateWithLifecycle()
    val s = session ?: return // รอโหลดค่าจาก DataStore/Firebase
    // เปลี่ยนผู้ใช้ = สร้างการนำทางใหม่ทั้งชุด หน้า/ฟอร์มที่ค้างของคนก่อนจึงไม่ถูกเรียกกลับมา
    key(s.profileKey) {
        AppNavContent(vm, authed = s.profileKey != null, done = s.onboarded, sharedText, onSharedConsumed, openServiceId, onOpenConsumed)
    }
}

@Composable
private fun AppNavContent(
    vm: AppViewModel,
    authed: Boolean,
    done: Boolean,
    sharedText: String?,
    onSharedConsumed: () -> Unit,
    openServiceId: Long?,
    onOpenConsumed: () -> Unit,
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val tab = when (route) {
        null, in Routes.noBar -> null
        Routes.CALENDAR -> Tab.CALENDAR
        Routes.TREND -> Tab.TREND
        Routes.ADD -> Tab.ADD
        else -> Tab.HOME
    }

    // เมนูล่างซ่อนเมื่อเลื่อนลง แสดงเมื่อเลื่อนขึ้น (ไม่ทับเนื้อหาระหว่างอ่าน)
    var barVisible by remember { mutableStateOf(true) }
    LaunchedEffect(route) { barVisible = true }
    val scrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) barVisible = false else if (available.y > 6f) barVisible = true
                return Offset.Zero
            }
        }
    }

    // ออกจากระบบ/ลบข้อมูล → กลับหน้าเข้าสู่ระบบ; ล็อกอินแล้วแต่ยังไม่ผ่านขั้นเริ่มต้น → ไปขั้นเริ่มต้น
    LaunchedEffect(authed, done) {
        val target = when {
            !authed -> Routes.LOGIN
            !done -> Routes.WELCOME
            else -> null
        }
        val cur = nav.currentDestination?.route
        if (target != null && cur != target && !(target == Routes.LOGIN && cur == Routes.SIGNUP) &&
            !(target == Routes.WELCOME && cur in setOf(Routes.CONSENT, Routes.PICK, Routes.USAGE))
        ) {
            nav.navigate(target) { popUpTo(0) { inclusive = true } }
        } else if (target == null && cur in setOf(Routes.LOGIN, Routes.SIGNUP)) {
            nav.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } }
        }
    }
    LaunchedEffect(sharedText, done, authed) { if (sharedText != null && done && authed) nav.navigate(Routes.SHARED) }
    LaunchedEffect(openServiceId, done, authed) {
        if (openServiceId != null && done && authed) { nav.navigate(Routes.detail(openServiceId)); onOpenConsumed() }
    }
    val idArg = listOf(navArgument("id") { type = NavType.LongType })
    val cycleArg = listOf(navArgument("cycleId") { type = NavType.LongType })
    val goHome: () -> Unit = { nav.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } } }
    val start = when {
        !authed -> Routes.LOGIN
        !done -> Routes.WELCOME
        else -> Routes.HOME
    }

    Box(Modifier.fillMaxSize().nestedScroll(scrollWatcher)) {
        NavHost(nav, startDestination = start) {
            // ---------- บัญชี ----------
            composable(Routes.LOGIN) { LoginScreen(onSignUp = { nav.navigate(Routes.SIGNUP) }) }
            composable(Routes.SIGNUP) { SignUpScreen(onBack = { nav.popBackStack() }) }

            // ---------- เริ่มต้น ----------
            composable(Routes.WELCOME) {
                WelcomeScreen(
                    onNext = { nav.navigate(Routes.consent(it)) },
                    onSkipResearch = { if (done) nav.popBackStack() else nav.navigate(Routes.PICK) },
                )
            }
            composable(Routes.CONSENT, arguments = listOf(navArgument("pid") { type = NavType.StringType })) { e ->
                ConsentScreen(e.arguments?.getString("pid").orEmpty(), onBack = { nav.popBackStack() }, onNext = {
                    if (done) nav.popBackStack(Routes.WELCOME, inclusive = true) else nav.navigate(Routes.PICK)
                })
            }
            composable(Routes.PICK) { SelectServicesScreen(onNext = { nav.navigate(Routes.USAGE) }) }
            composable(Routes.USAGE) { UsageAccessScreen(onBack = { nav.popBackStack() }, onDone = goHome) }

            // ---------- แท็บหลัก ----------
            composable(Routes.HOME) {
                DashboardScreen(
                    onOpen = { nav.navigate(Routes.detail(it)) },
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                    onNotifications = { nav.navigate(Routes.NOTIFS) },
                    onProfile = { nav.navigate(Routes.PROFILE) },
                    onCalendar = { nav.switchTab(Routes.CALENDAR) },
                    onAll = { nav.navigate(Routes.ALL) },
                    onSummary = { nav.navigate(Routes.SUMMARY) },
                    onAddPick = { nav.navigate(Routes.add(it)) },
                    onSurvey = { nav.navigate(Routes.survey(it)) },
                    onFollowUp = { nav.navigate(Routes.followUp(it)) },
                )
            }
            composable(Routes.CALENDAR) { CalendarScreen(onBack = null, onOpen = { nav.navigate(Routes.detail(it)) }) }
            composable(Routes.TREND) { TrendScreen(onOpen = { nav.navigate(Routes.detail(it)) }) }
            composable(Routes.ADD, arguments = listOf(navArgument("catalog") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                val catalog = e.arguments?.getString("catalog")
                EditServiceScreen(
                    serviceId = null, sharedReceiptText = null,
                    onBack = if (catalog != null) ({ nav.popBackStack() }) else null,
                    initialCatalogId = catalog,
                    onEmailImport = { nav.navigate(Routes.EMAIL_IMPORT) },
                    onSaved = { id -> nav.navigate(Routes.detail(id)) { popUpTo(Routes.ADD) { inclusive = true } } },
                )
            }
            composable(Routes.SHARED) {
                EditServiceScreen(
                    serviceId = null, sharedReceiptText = sharedText,
                    onBack = { onSharedConsumed(); nav.popBackStack() },
                    onSaved = { id -> onSharedConsumed(); nav.navigate(Routes.detail(id)) { popUpTo(Routes.SHARED) { inclusive = true } } },
                )
            }

            // ---------- หน้าย่อย ----------
            composable(Routes.EMAIL_IMPORT) { EmailImportScreen(onBack = { nav.popBackStack() }, onSaved = goHome) }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }, onProfile = { nav.navigate(Routes.PROFILE) }) }
            composable(Routes.NOTIFS) {
                NotificationsScreen(
                    onBack = { nav.popBackStack() },
                    onOpen = { nav.navigate(Routes.detail(it)) },
                    onSurvey = { nav.navigate(Routes.survey(it)) },
                    onFollowUp = { nav.navigate(Routes.followUp(it)) },
                )
            }
            composable(Routes.CALENDAR_SUB) { CalendarScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.detail(it)) }) }
            composable(Routes.ALL) {
                AllServicesScreen(onBack = { nav.popBackStack() }, onEdit = { nav.navigate(Routes.edit(it)) }, onAdd = { nav.switchTab(Routes.add()) })
            }
            composable(Routes.SUMMARY) { SummaryScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.detail(it)) }) }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { nav.popBackStack() },
                    onJoinResearch = { nav.navigate(Routes.WELCOME) },
                    onDeleted = { /* LaunchedEffect ด้านบนพากลับหน้าเข้าสู่ระบบ/เริ่มต้นเอง */ },
                    onSignIn = { vm.signOut() },
                )
            }
            composable(Routes.EDIT, arguments = idArg) { e ->
                val id = e.arguments!!.getLong("id")
                EditServiceScreen(
                    serviceId = id, sharedReceiptText = null, onBack = { nav.popBackStack() }, onSaved = { nav.popBackStack() },
                    onDeleted = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
                )
            }
            composable(Routes.DETAIL, arguments = idArg) { e ->
                val id = e.arguments!!.getLong("id")
                DetailScreen(
                    serviceId = id,
                    onBack = { if (!nav.popBackStack()) nav.switchTab(Routes.HOME) },
                    onEdit = { nav.navigate(Routes.edit(id)) },
                    onSurvey = { nav.navigate(Routes.survey(it)) },
                    onFollowUp = { nav.navigate(Routes.followUp(it)) },
                )
            }
            composable(Routes.SURVEY, arguments = cycleArg) { e ->
                SurveyScreen(e.arguments!!.getLong("cycleId"), onDone = { nav.popBackStack() })
            }
            composable(Routes.FOLLOWUP, arguments = cycleArg) { e ->
                FollowUpScreen(e.arguments!!.getLong("cycleId"), onDone = { nav.popBackStack() })
            }
        }

        AnimatedVisibility(
            visible = tab != null && barVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            FloatingTabBar(tab ?: Tab.HOME, onSettings = { nav.navigate(Routes.SETTINGS) }) { t ->
                when (t) {
                    Tab.HOME -> nav.switchTab(Routes.HOME)
                    Tab.CALENDAR -> nav.switchTab(Routes.CALENDAR)
                    Tab.ADD -> nav.switchTab(Routes.add())
                    Tab.TREND -> nav.switchTab(Routes.TREND)
                }
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
