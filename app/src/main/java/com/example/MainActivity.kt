package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DailyGoal
import com.example.data.DailyReflection
import com.example.ui.DayOverview
import com.example.ui.GoalViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.ui.UserStats

enum class AppTab {
    TODAY,
    MANAGE,
    INSIGHTS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request runtime permissions for Android 13+ (Post Notifications)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@Composable
fun MainAppScreen() {
    val context = LocalContext.current
    val viewModel: GoalViewModel = viewModel()
    
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val weeklyOverview by viewModel.weeklyOverview.collectAsStateWithLifecycle()
    val aiMotivation by viewModel.aiMotivation.collectAsStateWithLifecycle()
    val isGeneratingAI by viewModel.isGeneratingMotivation.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(AppTab.TODAY) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<DailyGoal?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("app_scaffold"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "User Account",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "My Daily Goals",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = {
                        Toast.makeText(context, "Motivation alert system active!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        bottomBar = {
            CustomBottomBar(
                activeTab = activeTab,
                onTabSelected = { activeTab = it }
            )
        },
        floatingActionButton = {
            if (activeTab == AppTab.MANAGE || activeTab == AppTab.TODAY) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("floating_add_goal_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Goal")
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                AppTab.TODAY -> TodayScreen(
                    goals = goals,
                    stats = stats,
                    aiMotivation = aiMotivation,
                    isGeneratingAI = isGeneratingAI,
                    viewModel = viewModel,
                    onRegenerateAI = { viewModel.generateMotivationQuote() },
                    onEditGoal = { goal -> editingGoal = goal },
                    modifier = Modifier.fillMaxSize()
                )
                AppTab.MANAGE -> ManageScreen(
                    goals = goals,
                    viewModel = viewModel,
                    onEditGoal = { goal -> editingGoal = goal },
                    modifier = Modifier.fillMaxSize()
                )
                AppTab.INSIGHTS -> InsightsScreen(
                    stats = stats,
                    weeklyOverview = weeklyOverview,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Add Dialog
            if (showAddDialog) {
                AddEditGoalDialog(
                    onDismiss = { showAddDialog = false },
                    onSave = { title, description, category, reminderTime, reminderEnabled ->
                        viewModel.addGoal(title, description, category, reminderTime, reminderEnabled)
                        showAddDialog = false
                        Toast.makeText(context, "New goal created!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Edit Dialog
            editingGoal?.let { goal ->
                AddEditGoalDialog(
                    goal = goal,
                    onDismiss = { editingGoal = null },
                    onSave = { title, description, category, reminderTime, reminderEnabled ->
                        viewModel.updateGoal(
                            goal.copy(
                                title = title,
                                description = description,
                                category = category,
                                reminderTime = reminderTime,
                                reminderEnabled = reminderEnabled
                            )
                        )
                        editingGoal = null
                        Toast.makeText(context, "Goal updated!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

// --- TODAY SCREEN COMPOSABLE ---
@Composable
fun TodayScreen(
    goals: List<DailyGoal>,
    stats: UserStats,
    aiMotivation: String,
    isGeneratingAI: Boolean,
    viewModel: GoalViewModel,
    onRegenerateAI: () -> Unit,
    onEditGoal: (DailyGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayDateStr = viewModel.getDateString(0)
    
    // Format today's date cleanly
    val todayReadable = remember {
        val format = java.text.SimpleDateFormat("EEEE, MMMM dd", java.util.Locale.getDefault())
        format.format(java.util.Date())
    }

    // Capture completion checklist reactively
    val completionsState by viewModel.completions.collectAsStateWithLifecycle()
    val completedGoalIds = remember(completionsState) {
        completionsState
            .filter { it.date == todayDateStr && it.isCompleted }
            .map { it.goalId }
            .toSet()
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Greeting
        item {
            Column {
                Text(
                    text = todayReadable,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Make Today Count",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Achieve consistency, build long-term routines.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }

        // Daily Progress Dashboard Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, shape = RoundedCornerShape(28.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(
                                text = "CURRENT STREAK",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${stats.currentStreak}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 48.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (stats.currentStreak == 1) "day" else "days",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }

                        // Circular Percentage Ring
                        Box(
                            modifier = Modifier.size(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val animatedPct by animateFloatAsState(
                                targetValue = stats.completionRate,
                                animationSpec = tween(durationMillis = 600)
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Background Ring
                                drawCircle(
                                    color = Color(0xFFD0BCFF),
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                                // Foreground Ring
                                drawArc(
                                    color = Color(0xFF6750A4),
                                    startAngle = -90f,
                                    sweepAngle = animatedPct * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${(stats.completionRate * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val tasksLeft = stats.totalToday - stats.completedToday
                    val tipText = when {
                        tasksLeft > 0 -> "You're $tasksLeft ${if (tasksLeft == 1) "task" else "tasks"} away from hitting your daily 100%! Keep going, Alex."
                        stats.totalToday > 0 -> "You've completed all of your goals for today! Epic job!"
                        else -> "No active goals yet. Add a habit in the Registry!"
                    }
                    Text(
                        text = tipText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // AI Motivation Quote Container
        if (com.example.service.GeminiService.isAiAvailable()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Spark",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Daily Goal Coach Idea",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = onRegenerateAI,
                                modifier = Modifier.size(24.dp)
                            ) {
                                if (isGeneratingAI) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "\"$aiMotivation\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Section Title: Today's Tasks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "TODAY'S HABITS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${completedGoalIds.size} Completed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Goals Checklist
        if (goals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = "No lists",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your daily goal chart is empty!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Create a recurring goal or habit to track progress here.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val isCompleted = completedGoalIds.contains(goal.id)
                GoalTodayItemCard(
                    goal = goal,
                    isCompleted = isCompleted,
                    onToggle = { completed ->
                        viewModel.toggleGoal(goal.id, todayDateStr, completed)
                    },
                    onTriggerTest = {
                        viewModel.triggerImmediateReminder(context, goal.title)
                        Toast.makeText(context, "Test reminder triggered!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // Evening Journal & Reflection Card
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "MINDFUL REFLECTION",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            
            // Collect reflection state of today
            val reflectionsState by viewModel.reflections.collectAsStateWithLifecycle()
            val todayReflection = remember(reflectionsState) { reflectionsState.firstOrNull { it.date == todayDateStr } }
            var reflectionText by remember(todayReflection) { mutableStateOf(todayReflection?.journalText ?: "") }
            val isAnalyzingMood by viewModel.isAnalyzingMood.collectAsStateWithLifecycle()

            Card(
                modifier = Modifier.fillMaxWidth().testTag("evening_reflection_card"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "End Your Day with Mindfulness",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Write down a few thoughts about today's progress, progress wins, or how you feel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = reflectionText,
                        onValueChange = { reflectionText = it },
                        modifier = Modifier.fillMaxWidth().testTag("reflection_input_field"),
                        placeholder = { Text("What did you learn today? Any wins to write down?", style = MaterialTheme.typography.bodyMedium) },
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (com.example.service.GeminiService.isAiAvailable() && todayReflection != null && todayReflection.moodTag.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Spark",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Today's Vibe: ",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = todayReflection.moodTag,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (com.example.service.GeminiService.isAiAvailable()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.saveReflection(todayDateStr, reflectionText, analyzeMood = true)
                                },
                                modifier = Modifier.weight(1.2f).testTag("analyze_sentiment_button"),
                                shape = RoundedCornerShape(10.dp),
                                enabled = !isAnalyzingMood && reflectionText.isNotBlank()
                            ) {
                                if (isAnalyzingMood) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Analyze Vibe", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.saveReflection(todayDateStr, reflectionText, analyzeMood = false)
                                    Toast.makeText(context, "Log saved successfully", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(0.8f).testTag("save_plain_journal_button"),
                                shape = RoundedCornerShape(10.dp),
                                enabled = !isAnalyzingMood && reflectionText.isNotBlank()
                            ) {
                                Text("Save Plain", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.saveReflection(todayDateStr, reflectionText, analyzeMood = false)
                                Toast.makeText(context, "Reflection saved successfully!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_reflection_button"),
                            shape = RoundedCornerShape(10.dp),
                            enabled = reflectionText.isNotBlank()
                        ) {
                            Text("Save Reflection", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalTodayItemCard(
    goal: DailyGoal,
    isCompleted: Boolean,
    onToggle: (Boolean) -> Unit,
    onTriggerTest: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_today_card_${goal.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isCompleted) {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox Area
            Checkbox(
                checked = isCompleted,
                onCheckedChange = { onToggle(it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.testTag("goal_checkbox_${goal.id}")
            )
            
            Spacer(modifier = Modifier.width(8.dp))

            // Body Area
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(category = goal.category)
                    if (goal.reminderEnabled && goal.reminderTime != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Alarm",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = goal.reminderTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else null
                    ),
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    }
                )

                if (goal.description.isNotEmpty()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        maxLines = 2
                    )
                }
            }

            // Quick Bell Reminder Test Action
            if (goal.reminderEnabled) {
                IconButton(
                    onClick = onTriggerTest,
                    modifier = Modifier.testTag("test_remind_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.CircleNotifications,
                        contentDescription = "Test Notification",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

// --- MANAGE SCREEN COMPOSABLE ---
@Composable
fun ManageScreen(
    goals: List<DailyGoal>,
    viewModel: GoalViewModel,
    onEditGoal: (DailyGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Habits Registry",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage your unlimited daily habits template and reminder configurations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }

        if (goals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPasteOff,
                        contentDescription = "Empty list",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No daily goals set yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Build a bulletproof routine! Create your recurring goal templates by tapping the '+' button below.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("manage_goal_card_${goal.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(category = goal.category)
                                if (goal.reminderEnabled && goal.reminderTime != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Notification On",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = goal.reminderTime,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (goal.description.isNotEmpty()) {
                                Text(
                                    text = goal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Right actions (Edit & Delete)
                        Row {
                            IconButton(
                                onClick = { onEditGoal(goal) },
                                modifier = Modifier.testTag("edit_goal_${goal.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Goal",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = {
                                    viewModel.deleteGoal(goal)
                                    Toast.makeText(context, "Goal deleted", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("delete_goal_${goal.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Goal",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- INSIGHTS SCREEN COMPOSABLE ---
@Composable
fun InsightsScreen(
    stats: UserStats,
    weeklyOverview: List<DayOverview>,
    viewModel: GoalViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Performance Insights",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Track your commitment consistency, streak records, and progress metrics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }

        // Streak Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Current Streak Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFF9800).copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Current Streak",
                            tint = Color(0xFFEF6C00),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${stats.currentStreak} Days",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "Current Streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE65100).copy(alpha = 0.8f)
                        )
                    }
                }

                // Best Streak Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFD54F).copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MilitaryTech,
                            contentDescription = "Best Streak",
                            tint = Color(0xFFF57F17),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${stats.bestStreak} Days",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "Longest Streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE65100).copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Additional Stats Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.totalCompletedAllTime}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "All-Time Claims",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val formattedCompletion = "${(stats.completionRate * 100).toInt()}%"
                        Text(
                            text = formattedCompletion,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Today's Rate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 14-Day Consistency Heatmap card (Idea 2: Visual Progress heatmap)
        item {
            val heatmapData by viewModel.heatmapOverview.collectAsStateWithLifecycle()
            val goalsList by viewModel.goals.collectAsStateWithLifecycle()
            val completionsList by viewModel.completions.collectAsStateWithLifecycle()
            var selectedDayDetails by remember { mutableStateOf<DayOverview?>(null) }

            Card(
                modifier = Modifier.fillMaxWidth().testTag("insights_heatmap_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "14-DAY CONSISTENCY HEATMAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Tips",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Touch any day's tile block to view exact habit records completed or missed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Layout 14 days in a grid: 2 rows of 7 days
                    val row1 = heatmapData.take(7)
                    val row2 = heatmapData.drop(7).take(7)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeatmapRow(days = row1) { selectedDayDetails = it }
                        HeatmapRow(days = row2) { selectedDayDetails = it }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Small color legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Less ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Box(modifier = Modifier.size(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(" More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
            }

            // Interactive Heatmap Detail Dialog
            selectedDayDetails?.let { day ->
                val dateStr = day.dateString
                
                // Find completed & missed habits
                val completedOnDay = goalsList.filter { goal ->
                    completionsList.any { it.date == dateStr && it.goalId == goal.id && it.isCompleted }
                }
                val missedOnDay = goalsList.filter { goal ->
                    goalsList.contains(goal) && completedOnDay.none { it.id == goal.id }
                }

                val readableDate = remember(dateStr) {
                    try {
                        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val formatter = SimpleDateFormat("EEEE, MMMM dd", Locale.getDefault())
                        parser.parse(dateStr)?.let { formatter.format(it) } ?: dateStr
                    } catch(e: Exception) { dateStr }
                }

                AlertDialog(
                    onDismissRequest = { selectedDayDetails = null },
                    confirmButton = {
                        TextButton(onClick = { selectedDayDetails = null }) {
                            Text("Close")
                        }
                    },
                    title = {
                        Text(
                            text = readableDate,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    text = {
                        Column {
                            val completedPct = (day.completionPercentage * 100).toInt()
                            Text(
                                text = "Daily Progress Score: $completedPct%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            
                            if (goalsList.isEmpty()) {
                                Text("No active habits are registered in the tracker yet.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                if (completedOnDay.isNotEmpty()) {
                                    Text("Completed Habits:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32)))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    completedOnDay.forEach { g ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = "Done", tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(g.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                
                                if (missedOnDay.isNotEmpty()) {
                                    Text("Missed Habits:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFFC62828)))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    missedOnDay.forEach { g ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Missed", tint = Color(0xFFD32F2F), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(g.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                                
                                if (completedOnDay.isEmpty() && missedOnDay.isEmpty()) {
                                    Text("No habits logged for this date.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        // Weekly Habits Commitments Graph (7 Days history)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, shape = RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "LAST 7 DAYS ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Draw our beautiful custom bar graph using Canvas
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyOverview.forEach { overview ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Animated raising progress bar
                                    val heightPercentage = overview.completionPercentage
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.5f)
                                            .fillMaxHeight(coerceHeight(heightPercentage))
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                                    )
                                                )
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                  Text(
                                    text = overview.dateLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(overview.completionPercentage * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Historical Mindful reflections (Idea 1: Reflections journal view)
        item {
            val reflectionsHistory by viewModel.reflections.collectAsStateWithLifecycle()
            
            Text(
                text = "MINDFUL JOURNAL HISTORY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (reflectionsHistory.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("empty_journal_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Journal Empty",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Evening Journals Yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Reflections and analyzed mood trends will catalog here once logged on the Today sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reflectionsHistory.forEach { ref ->
                        val prettyDate = try {
                            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            val formatter = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
                            parser.parse(ref.date)?.let { formatter.format(it) } ?: ref.date
                        } catch(e: Exception) { ref.date }

                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("reflection_history_item"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = prettyDate,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    
                                    // Mood chip
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = ref.moodTag,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                Text(
                                    text = ref.journalText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeatmapRow(
    days: List<DayOverview>,
    onDayClick: (DayOverview) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val pct = day.completionPercentage
            val bgColor = when {
                pct == 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                pct <= 0.35f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                pct <= 0.7f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                else -> MaterialTheme.colorScheme.primary
            }
            val textColor = if (pct > 0.5f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor)
                    .clickable { onDayClick(day) }
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = day.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    fontSize = 11.sp
                )
                Text(
                    text = "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = textColor.copy(alpha = 0.8f)
                )
            }
        }
    }
}

private fun coerceHeight(input: Float): Float {
    return if (input < 0.05f && input > 0f) 0.05f else if (input > 1f) 1f else input
}

// --- CATEGORY COLOR BADGE COMPOSABLE ---
@Composable
fun CategoryBadge(category: String) {
    val (badgeBg, badgeFg) = when (category.lowercase()) {
        "fitness" -> Color(0xFFFFE0B2) to Color(0xFFE65100)
        "mind" -> Color(0xFFE0F7FA) to Color(0xFF006064)
        "health" -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
        "work" -> Color(0xFFE8EAF6) to Color(0xFF1A237E)
        else -> Color(0xFFECEFF1) to Color(0xFF37474F)
    }

    Box(
        modifier = Modifier
            .background(badgeBg, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = category.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = badgeFg
        )
    }
}

// --- CUSTOM BOTTOM BAR COMPOSABLE ---
@Composable
fun CustomBottomBar(
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    val navBarColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = activeTab == AppTab.TODAY,
            onClick = { onTabSelected(AppTab.TODAY) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.TODAY) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = "Today List"
                )
            },
            label = { Text("Today") },
            colors = navBarColors,
            modifier = Modifier.testTag("tab_today")
        )

        NavigationBarItem(
            selected = activeTab == AppTab.MANAGE,
            onClick = { onTabSelected(AppTab.MANAGE) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.MANAGE) Icons.Filled.List else Icons.Outlined.List,
                    contentDescription = "Manage Habits"
                )
            },
            label = { Text("Registry") },
            colors = navBarColors,
            modifier = Modifier.testTag("tab_manage")
        )

        NavigationBarItem(
            selected = activeTab == AppTab.INSIGHTS,
            onClick = { onTabSelected(AppTab.INSIGHTS) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.INSIGHTS) Icons.Filled.TrendingUp else Icons.Outlined.TrendingUp,
                    contentDescription = "Insights"
                )
            },
            label = { Text("Insights") },
            colors = navBarColors,
            modifier = Modifier.testTag("tab_insights")
        )
    }
}

// --- ADD/EDIT DIALOG COMPOSABLE ---
@Composable
fun AddEditGoalDialog(
    goal: DailyGoal? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, category: String, reminderTime: String?, reminderEnabled: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(goal?.title ?: "") }
    var description by remember { mutableStateOf(goal?.description ?: "") }
    var category by remember { mutableStateOf(goal?.category ?: "General") }
    var reminderEnabled by remember { mutableStateOf(goal?.reminderEnabled ?: false) }
    
    // Split Hour & Minute for custom inputs
    val reminderParts = goal?.reminderTime?.split(":")
    var hourInput by remember { mutableStateOf(reminderParts?.getOrNull(0) ?: "08") }
    var minuteInput by remember { mutableStateOf(reminderParts?.getOrNull(1) ?: "00") }

    val categories = listOf("General", "Fitness", "Mind", "Health", "Work")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, shape = RoundedCornerShape(24.dp))
                .testTag("add_edit_dialog"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (goal == null) "Create Daily Goal" else "Edit Goal Chart",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title (e.g. Meditate)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_title_field")
                )

                // Description Input
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_description_field")
                )

                // Category Selection Spinner
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = category == cat
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { category = cat }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // AI SMART Goal Suggestions
                if (com.example.service.GeminiService.isAiAvailable()) {
                    val scope = rememberCoroutineScope()
                    var suggestions by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
                    var isGeneratingSuggestions by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Suggestions",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "AI SMART HABIT IDEAS",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (suggestions.isNotEmpty() && !isGeneratingSuggestions) {
                                TextButton(
                                    onClick = { suggestions = emptyList() },
                                    modifier = Modifier.height(24.dp).padding(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isGeneratingSuggestions) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Tailoring habits for $category...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (suggestions.isEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isGeneratingSuggestions = true
                                        suggestions = com.example.service.GeminiService.generateHabitSuggestions(category)
                                        isGeneratingSuggestions = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("get_smart_suggestions_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text("Get Inspired for $category", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                suggestions.forEachIndexed { idx, sugg ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("smart_suggestion_item_$idx")
                                            .clickable {
                                                title = sugg.first
                                                description = sugg.second
                                                suggestions = emptyList()
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = sugg.first,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = sugg.second,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }


                // Reminder Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Alarm, contentDescription = "Alarm Icon")
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Daily Alert Reminder",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Schedule notifications to keep discipline high",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.testTag("dialog_reminder_switch")
                    )
                }

                if (reminderEnabled) {
                    // Quick time inputs Hour:Minute
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedTextField(
                            value = hourInput,
                            onValueChange = { if (it.length <= 2) hourInput = it },
                            label = { Text("Hour") },
                            placeholder = { Text("08") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(64.dp).testTag("dialog_hour_field")
                        )
                        Text(
                            text = ":",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        OutlinedTextField(
                            value = minuteInput,
                            onValueChange = { if (it.length <= 2) minuteInput = it },
                            label = { Text("Min") },
                            placeholder = { Text("30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(64.dp).testTag("dialog_minute_field")
                        )
                    }
                }

                // Confirm Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.trim().isEmpty()) return@Button
                            val padHour = hourInput.padStart(2, '0')
                            val padMin = minuteInput.padStart(2, '0')
                            val finalTime = if (reminderEnabled) "$padHour:$padMin" else null
                            onSave(title, description, category, finalTime, reminderEnabled)
                        },
                        modifier = Modifier.testTag("dialog_save_button")
                    ) {
                        Text("Save Goal")
                    }
                }
            }
        }
    }
}
