package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AreWarinAiRouter
import com.example.core.signOutUser
import com.example.data.AreWarinRepository
import com.example.model.ChatModule
import com.example.ui.components.DreamyBackdrop
import com.example.ui.components.StatusBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatWorkspaceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DepthOnboardingScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.screens.TeachingStudioScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.theme.AcademicSerifFontFamily
import com.example.viewmodel.CoreLearningViewModel
import com.example.viewmodel.DataLoadState
import com.example.viewmodel.StudioAndPlanningViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppDestination(
    val route: String,
    val labelTh: String,
    val iconFilled: ImageVector,
    val iconOutlined: ImageVector
) {
    DASHBOARD("dashboard", "หน้าหลัก", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    ASSISTANT("assistant", "AI แชต", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    BIOLOGY("biology", "Biology AI", Icons.Rounded.Biotech, Icons.Outlined.Biotech),
    STUDIO("studio", "ห้องเรียน", Icons.Rounded.School, Icons.Outlined.School),
    PLANNER("planner", "แผนเรียน", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    TIMETABLE("timetable", "ตารางเวลา", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    MEMORY("memory", "ความจำ", Icons.Rounded.Psychology, Icons.Outlined.Psychology),
    SETTINGS("settings", "ตั้งค่า", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun AreWarinApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedAreWarinShell(
                currentUserId = uid,
                fallbackDisplayName = currentUser?.displayName?.ifBlank { "ผู้เรียน" } ?: "ผู้เรียน",
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAreWarinShell(
    currentUserId: String,
    fallbackDisplayName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(currentUserId) { AreWarinRepository(context) }
    val aiRouter = remember(currentUserId) { AreWarinAiRouter() }

    val coreVm: CoreLearningViewModel = viewModel(
        key = "core_$currentUserId",
        factory = CoreLearningViewModel.factory(repository, aiRouter)
    )
    val studioVm: StudioAndPlanningViewModel = viewModel(
        key = "studio_$currentUserId",
        factory = StudioAndPlanningViewModel.factory(repository, aiRouter)
    )

    val profileState by coreVm.profileState.collectAsStateWithLifecycle()
    val conversationsState by coreVm.conversationsState.collectAsStateWithLifecycle()
    val memoriesState by coreVm.memoriesState.collectAsStateWithLifecycle()
    val lessonsState by studioVm.lessonsState.collectAsStateWithLifecycle()
    val plansState by studioVm.studyPlansState.collectAsStateWithLifecycle()
    val schedulesState by studioVm.schedulesState.collectAsStateWithLifecycle()

    val providerStatus by coreVm.providerStatus.collectAsStateWithLifecycle()
    val activeConversationId by coreVm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by coreVm.activeMessages.collectAsStateWithLifecycle()
    val selectedModule by coreVm.selectedModule.collectAsStateWithLifecycle()
    val selectedBioDomain by coreVm.selectedBioDomain.collectAsStateWithLifecycle()
    val selectedDepth by coreVm.selectedDepth.collectAsStateWithLifecycle()
    val selectedAnswerMode by coreVm.selectedAnswerMode.collectAsStateWithLifecycle()
    val citeResearchEnabled by coreVm.citeResearchEnabled.collectAsStateWithLifecycle()
    val streamingReply by coreVm.streamingReply.collectAsStateWithLifecycle()
    val streamingStatusText by coreVm.streamingStatusText.collectAsStateWithLifecycle()
    val isSending by coreVm.isSending.collectAsStateWithLifecycle()
    val generatingVisualForMsgId by coreVm.generatingVisualForMsgId.collectAsStateWithLifecycle()
    val fetchingCitationsForMsgId by coreVm.fetchingCitationsForMsgId.collectAsStateWithLifecycle()
    val inlineIllustrations by coreVm.inlineIllustrations.collectAsStateWithLifecycle()
    val generatingIllustrationForMsgId by coreVm.generatingIllustrationForMsgId.collectAsStateWithLifecycle()
    val illustrationErrorsByMsgId by coreVm.illustrationErrorsByMsgId.collectAsStateWithLifecycle()
    val sessionAttachedImages by coreVm.sessionAttachedImages.collectAsStateWithLifecycle()
    val illustrationState by coreVm.illustrationState.collectAsStateWithLifecycle()
    val coreError by coreVm.bannerError.collectAsStateWithLifecycle()
    val coreInfo by coreVm.bannerInfo.collectAsStateWithLifecycle()
    val exportedJson by coreVm.exportedJson.collectAsStateWithLifecycle()

    val activeLessonId by studioVm.activeLessonId.collectAsStateWithLifecycle()
    val isCreatingLesson by studioVm.isCreatingLesson.collectAsStateWithLifecycle()
    val isAnsweringSideQ by studioVm.isAnsweringSideQuestion.collectAsStateWithLifecycle()
    val isGeneratingPlan by studioVm.isGeneratingPlan.collectAsStateWithLifecycle()
    val studioError by studioVm.errorMessage.collectAsStateWithLifecycle()
    val studioInfo by studioVm.statusMessage.collectAsStateWithLifecycle()

    // Gate first-launch profile (First Name, Last Name, Nickname) & 5-level depth onboarding
    when (val pState = profileState) {
        is DataLoadState.Loading -> {
            DreamyBackdrop {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            return
        }
        is DataLoadState.Success -> {
            val profile = pState.data
            if (profile != null && profile.needsProfileOnboarding()) {
                DepthOnboardingScreen(
                    displayName = profile.displayName.ifBlank { fallbackDisplayName },
                    initialFirstName = profile.firstName,
                    initialLastName = profile.lastName,
                    initialNickname = profile.nickname,
                    initialDepth = profile.depthEnum(),
                    onComplete = { first, last, nick, depth, subjects ->
                        coreVm.completeOnboarding(first, last, nick, depth, subjects)
                    }
                )
                return
            }
        }
        is DataLoadState.Error -> Unit
    }

    val profile = (profileState as? DataLoadState.Success)?.data
    val conversations = (conversationsState as? DataLoadState.Success)?.data ?: emptyList()
    val memories = (memoriesState as? DataLoadState.Success)?.data ?: emptyList()
    val lessons = (lessonsState as? DataLoadState.Success)?.data ?: emptyList()
    val plans = (plansState as? DataLoadState.Success)?.data ?: emptyList()
    val schedules = (schedulesState as? DataLoadState.Success)?.data ?: emptyList()

    var currentDestination by remember { mutableStateOf(AppDestination.DASHBOARD) }

    // System back button returns to Dashboard (or exits active lesson first)
    BackHandler(enabled = currentDestination != AppDestination.DASHBOARD || activeLessonId != null) {
        if (currentDestination == AppDestination.STUDIO && activeLessonId != null) {
            studioVm.openLesson(null)
        } else {
            currentDestination = AppDestination.DASHBOARD
        }
    }

    val compactBottomDestinations = listOf(
        AppDestination.DASHBOARD,
        AppDestination.BIOLOGY,
        AppDestination.STUDIO,
        AppDestination.PLANNER,
        AppDestination.MEMORY
    )

    val combinedError = coreError ?: studioError ?: (profileState as? DataLoadState.Error)?.message
    val combinedInfo = coreInfo ?: studioInfo

    DreamyBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        ),
                        title = {
                            Text(
                                text = "AreWarin AI",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = AcademicSerifFontFamily
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        actions = {
                            if (!useRail) {
                                IconButton(
                                    onClick = { currentDestination = AppDestination.TIMETABLE },
                                    modifier = Modifier.testTag("topbar_timetable_button")
                                ) {
                                    Icon(
                                        imageVector = if (currentDestination == AppDestination.TIMETABLE)
                                            Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                                        contentDescription = "Smart Timetable",
                                        tint = if (currentDestination == AppDestination.TIMETABLE)
                                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { currentDestination = AppDestination.SETTINGS },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = if (currentDestination == AppDestination.SETTINGS)
                                            Icons.Rounded.Settings else Icons.Outlined.Settings,
                                        contentDescription = "ตั้งค่าและโควตา",
                                        tint = if (currentDestination == AppDestination.SETTINGS)
                                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        ) {
                            compactBottomDestinations.forEach { dest ->
                                val selected = currentDestination == dest ||
                                    (dest == AppDestination.BIOLOGY && currentDestination == AppDestination.ASSISTANT)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest == AppDestination.BIOLOGY) {
                                            coreVm.selectModule(ChatModule.BIOLOGY)
                                        }
                                        currentDestination = dest
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                            contentDescription = dest.labelTh
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (dest == AppDestination.BIOLOGY) "AI & Bio" else dest.labelTh,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        when (dest) {
                                            AppDestination.ASSISTANT -> coreVm.selectModule(ChatModule.ASSISTANT)
                                            AppDestination.BIOLOGY -> coreVm.selectModule(ChatModule.BIOLOGY)
                                            else -> Unit
                                        }
                                        currentDestination = dest
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                            contentDescription = dest.labelTh
                                        )
                                    },
                                    label = { Text(dest.labelTh, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (!combinedError.isNullOrBlank() || !combinedInfo.isNullOrBlank()) {
                            StatusBanner(
                                errorText = combinedError,
                                infoText = combinedInfo,
                                onDismiss = {
                                    coreVm.clearBanners()
                                    studioVm.clearMessages()
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentDestination) {
                                AppDestination.DASHBOARD -> DashboardScreen(
                                    profile = profile,
                                    providerStatus = providerStatus,
                                    conversations = conversations,
                                    lessons = lessons,
                                    studyPlans = plans,
                                    schedules = schedules,
                                    memories = memories,
                                    onQuickAsk = { prompt, mod ->
                                        coreVm.startNewConversation(mod)
                                        coreVm.sendChatMessage(context, prompt, null, mod)
                                        currentDestination = if (mod == ChatModule.ASSISTANT) AppDestination.ASSISTANT else AppDestination.BIOLOGY
                                    },
                                    onOpenBiology = {
                                        coreVm.selectModule(ChatModule.BIOLOGY)
                                        currentDestination = AppDestination.BIOLOGY
                                    },
                                    onOpenResearch = {
                                        coreVm.selectModule(ChatModule.RESEARCH)
                                        currentDestination = AppDestination.BIOLOGY
                                    },
                                    onResumeLesson = { lesson ->
                                        studioVm.openLesson(lesson.id)
                                        currentDestination = AppDestination.STUDIO
                                    },
                                    onOpenStudio = { currentDestination = AppDestination.STUDIO },
                                    onOpenPlanner = { currentDestination = AppDestination.PLANNER },
                                    onOpenTimetable = { currentDestination = AppDestination.TIMETABLE },
                                    onOpenMemory = { currentDestination = AppDestination.MEMORY },
                                    onOpenConversation = { conv ->
                                        coreVm.openConversation(conv)
                                        currentDestination = AppDestination.BIOLOGY
                                    }
                                )

                                AppDestination.ASSISTANT, AppDestination.BIOLOGY -> ChatWorkspaceScreen(
                                    selectedModule = selectedModule,
                                    selectedBioDomain = selectedBioDomain,
                                    selectedDepth = selectedDepth,
                                    selectedAnswerMode = selectedAnswerMode,
                                    citeResearchEnabled = citeResearchEnabled,
                                    providerStatus = providerStatus,
                                    conversations = conversations,
                                    activeConversationId = activeConversationId,
                                    messages = activeMessages,
                                    streamingReply = streamingReply,
                                    streamingStatusText = streamingStatusText,
                                    isSending = isSending,
                                    generatingVisualForMsgId = generatingVisualForMsgId,
                                    fetchingCitationsForMsgId = fetchingCitationsForMsgId,
                                    inlineIllustrations = inlineIllustrations,
                                    generatingIllustrationForMsgId = generatingIllustrationForMsgId,
                                    illustrationErrorsByMsgId = illustrationErrorsByMsgId,
                                    sessionAttachedImages = sessionAttachedImages,
                                    illustrationState = illustrationState,
                                    onSelectModule = { coreVm.selectModule(it) },
                                    onSelectBioDomain = { coreVm.selectBioDomain(it) },
                                    onSelectDepth = { coreVm.selectDepth(it) },
                                    onSelectAnswerMode = { coreVm.selectAnswerMode(it) },
                                    onToggleCiteResearch = { coreVm.toggleCiteResearch(it) },
                                    onStartNewChat = { coreVm.startNewConversation() },
                                    onOpenConversation = { coreVm.openConversation(it) },
                                    onDeleteConversation = { coreVm.deleteConversation(it) },
                                    onSendMessage = { txt, uri ->
                                        coreVm.sendChatMessage(context, txt, uri)
                                    },
                                    onGenerateVisual = { msg -> coreVm.generateVisualForMessage(msg) },
                                    onFetchCitations = { msg -> coreVm.fetchCitationsForMessage(msg) },
                                    onGenerateInlineIllustration = { msg ->
                                        coreVm.generateInlineIllustrationForMessage(msg.id, msg.text.take(280))
                                    },
                                    onExpandIllustration = { topic, bmp ->
                                        coreVm.openIllustrationPreview(topic, bmp)
                                    },
                                    onDismissIllustration = { coreVm.dismissIllustration() }
                                )

                                AppDestination.STUDIO -> TeachingStudioScreen(
                                    lessons = lessons,
                                    activeLessonId = activeLessonId,
                                    defaultDepth = selectedDepth,
                                    isCreatingLesson = isCreatingLesson,
                                    isAnsweringSideQuestion = isAnsweringSideQ,
                                    illustrationState = illustrationState,
                                    onCreateLesson = { prompt, depth ->
                                        studioVm.createTeachingLesson(
                                            topicPrompt = prompt,
                                            depthLevel = depth,
                                            memories = memories,
                                            memoryEnabled = profile?.memoryEnabled ?: true,
                                            profile = profile
                                        )
                                    },
                                    onOpenLesson = { studioVm.openLesson(it) },
                                    onNavigateStep = { l, idx -> studioVm.navigateLessonStep(l, idx) },
                                    onMarkCompleted = { studioVm.markLessonCompleted(it) },
                                    onAskSideQuestion = { l, q -> studioVm.askLessonSideQuestion(l, q, profile) },
                                    onGenerateStepIllustration = { topic -> coreVm.generateAiIllustration(topic) },
                                    onDismissIllustration = { coreVm.dismissIllustration() },
                                    onDeleteLesson = { studioVm.deleteLesson(it) }
                                )

                                AppDestination.PLANNER -> StudyPlannerScreen(
                                    plans = plans,
                                    isGeneratingPlan = isGeneratingPlan,
                                    onGeneratePlan = { goal ->
                                        studioVm.generateStudyPlanWithAi(goal, selectedDepth, profile)
                                    },
                                    onToggleItem = { plan, itemId -> studioVm.toggleStudyPlanItem(plan, itemId) },
                                    onAutoRebalance = { studioVm.autoRebalancePlan(it) },
                                    onSendToTimetable = { plan, item -> studioVm.schedulePlanItemToTimetable(plan, item) },
                                    onDeletePlan = { studioVm.deleteStudyPlan(it) },
                                    onOpenTimetable = { currentDestination = AppDestination.TIMETABLE }
                                )

                                AppDestination.TIMETABLE -> TimetableScreen(
                                    schedules = schedules,
                                    onSaveSchedule = { id, title, cat, date, dow, start, end, notes, rem, planId, itemId ->
                                        studioVm.addOrUpdateSchedule(id, title, cat, date, dow, start, end, notes, rem, planId, itemId)
                                    },
                                    onToggleReminder = { studioVm.toggleScheduleReminder(it) },
                                    onDeleteSchedule = { studioVm.deleteSchedule(it) }
                                )

                                AppDestination.MEMORY -> MemoryScreen(
                                    memories = memories,
                                    conversations = conversations,
                                    memoryEnabled = profile?.memoryEnabled ?: true,
                                    onToggleMemoryEnabled = { enabled ->
                                        coreVm.updatePreferences(memoryEnabled = enabled)
                                    },
                                    onAddMemory = { l, c, t, content, rev ->
                                        coreVm.addManualMemory(l, c, t, content, rev)
                                    },
                                    onUpdateMemory = { id, l, c, t, content, rev ->
                                        coreVm.updateMemory(id, l, c, t, content, rev)
                                    },
                                    onDeleteMemory = { coreVm.deleteMemory(it) },
                                    onOpenConversation = { conv ->
                                        coreVm.openConversation(conv)
                                        currentDestination = AppDestination.BIOLOGY
                                    }
                                )

                                AppDestination.SETTINGS -> SettingsScreen(
                                    profile = profile,
                                    providerStatus = providerStatus,
                                    exportedJson = exportedJson,
                                    onUpdatePreferences = { first, last, nick, depth, mode, memOn ->
                                        coreVm.updatePreferences(
                                            firstName = first,
                                            lastName = last,
                                            nickname = nick,
                                            depth = depth,
                                            answerMode = mode,
                                            memoryEnabled = memOn
                                        )
                                    },
                                    onExportData = { coreVm.exportUserData() },
                                    onClearExport = { coreVm.clearExportPreview() },
                                    onDeleteAllData = {
                                        coreVm.deleteAllMyData {
                                            signOutUser(credentialManager, scope, onSignedOut)
                                        }
                                    },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
