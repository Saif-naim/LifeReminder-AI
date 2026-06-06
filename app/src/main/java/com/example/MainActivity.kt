package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Reminder
import com.example.ui.ReminderViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.CardMidnight
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.SunsetOrange

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    DashboardScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: ReminderViewModel = viewModel()
) {
    val context = LocalContext.current
    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val todayLogs by viewModel.todayLogs.collectAsStateWithLifecycle()
    val waterToday by viewModel.todayWaterIntakeMl.collectAsStateWithLifecycle()
    val sleepToday by viewModel.todaySleepDurationHrs.collectAsStateWithLifecycle()
    val medsCount by viewModel.todayMedsCount.collectAsStateWithLifecycle()

    val aiSuggestions by viewModel.aiSuggestions.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
    val sparkTip by viewModel.motivationalTip.collectAsStateWithLifecycle()
    val isTipLoading by viewModel.isTipLoading.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("All") }

    // Forms states
    var dialogTitle by remember { mutableStateOf("") }
    var dialogCategory by remember { mutableStateOf("Food") }
    var dialogTime by remember { mutableStateOf("12:00") }
    var dialogDate by remember { mutableStateOf("Daily") }
    var dialogPriority by remember { mutableStateOf("Medium") }
    var dialogNotes by remember { mutableStateOf("") }
    var dialogFoodItems by remember { mutableStateOf("") }

    val categories = listOf("Food", "Sleep", "Medicine", "Meeting", "Appointment", "Exercise", "Custom")
    val priorities = listOf("Low", "Medium", "High")

    // Sort reminders so completed go to the bottom
    val filteredReminders = remember(reminders, selectedCategoryFilter) {
        val list = if (selectedCategoryFilter == "All") {
            reminders
        } else {
            reminders.filter { it.category == selectedCategoryFilter }
        }
        list.sortedWith(compareBy<Reminder> { it.isCompleted }.thenBy { it.time })
    }

    // Auto-fetch motivational spark if we haven't yet
    LaunchedEffect(Unit) {
        if (sparkTip.contains("Tap 'Get Daily Spark'")) {
            viewModel.fetchMotivationalTip()
        }
    }

    Box(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepMidnight, Color(0xFF161A29))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LifeReminder AI",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Healthy routine & wellness assistant",
                        fontSize = 14.sp,
                        color = Color.LightGray
                    )
                }

                IconButton(
                    onClick = {
                        viewModel.fetchMotivationalTip()
                        Toast.makeText(context, "Refreshing wellness spark...", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .background(CardMidnight, CircleShape)
                        .testTag("get_daily_spark_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Get Daily Spark",
                        tint = NeonOrchid
                    )
                }
            }

            // Daily Stats Progress Area
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = CardMidnight),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    // Title and Spark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Wellness Spark",
                            tint = NeonCyan,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Today's Wellness Spark",
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isTipLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.CenterHorizontally),
                            color = NeonCyan,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = sparkTip,
                            fontSize = 14.sp,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Row of stats trackers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Water Intake Tracker
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Water Intake",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${waterToday.toInt()} / 2000 ml",
                                fontSize = 14.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.addWaterLog(250.0) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A87)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("water_log_250_btn")
                                ) {
                                    Text("+250ml", fontSize = 10.sp, color = Color.White)
                                }
                                Button(
                                    onClick = { viewModel.addWaterLog(500.0) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00ACC1)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("water_log_500_btn")
                                ) {
                                    Text("+500ml", fontSize = 10.sp, color = Color.White)
                                }
                            }
                        }

                        // Sleep Goal Tracker
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Sleep Track",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${sleepToday} / 8.0 hrs",
                                fontSize = 14.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.addSleepLog(1.0) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF512DA8)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("sleep_log_btn")
                            ) {
                                Text("+1 hour", fontSize = 10.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            // AI Schedule Optimizer Area
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2236)),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "AI Routine Consultant",
                                tint = SunsetOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LifeReminder AI Insights",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                        }

                        Button(
                            onClick = { viewModel.fetchScheduleSuggestions() },
                            colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("get_ai_insights_btn")
                        ) {
                            if (isAiLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = Color.White,
                                    strokeWidth = 1.5.dp
                                )
                            } else {
                                Text("Ask Gemini AI", fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }

                    if (aiSuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF101524), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = aiSuggestions,
                                color = Color.White,
                                fontSize = 13.sp,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 12
                            )
                        }
                    }
                }
            }

            // Categories Filter Selector
            Text(
                text = "Your Routine Reminders",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Category scrolling buttons
            ScrollableTabRow(
                selectedTabIndex = if (selectedCategoryFilter == "All") 0 else categories.indexOf(selectedCategoryFilter) + 1,
                edgePadding = 0.dp,
                containerColor = Color.Transparent,
                contentColor = Color.White,
                divider = {},
                indicator = {}
            ) {
                Tab(
                    selected = selectedCategoryFilter == "All",
                    onClick = { selectedCategoryFilter = "All" },
                    text = {
                        Text(
                            "All",
                            color = if (selectedCategoryFilter == "All") NeonCyan else Color.Gray,
                            fontWeight = if (selectedCategoryFilter == "All") FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
                categories.forEach { category ->
                    Tab(
                        selected = selectedCategoryFilter == category,
                        onClick = { selectedCategoryFilter = category },
                        text = {
                            Text(
                                category,
                                color = if (selectedCategoryFilter == category) NeonCyan else Color.Gray,
                                fontWeight = if (selectedCategoryFilter == category) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Reminders List
            if (filteredReminders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "No reminders",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No reminders in this category",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap the + button below to add your routines!",
                            color = Color.DarkGray,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredReminders, key = { it.id }) { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            onToggleCompletion = { viewModel.toggleReminderCompletion(reminder) },
                            onDelete = {
                                viewModel.deleteReminder(reminder)
                                Toast.makeText(context, "Reminder removed", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        // Add Reminder Floating Action Button (FAB)
        FloatingActionButton(
            onClick = {
                dialogTitle = ""
                dialogCategory = "Food"
                dialogTime = "08:00"
                dialogDate = "Daily"
                dialogPriority = "Medium"
                dialogNotes = ""
                dialogFoodItems = ""
                showAddDialog = true
            },
            containerColor = NeonCyan,
            contentColor = Color.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_reminder_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Routine Reminder"
            )
        }

        // Add Dialog Setup
        if (showAddDialog) {
            Dialog(onDismissRequest = { showAddDialog = false }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardMidnight),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = "Schedule Routine",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Title Field
                        OutlinedTextField(
                            value = dialogTitle,
                            onValueChange = { dialogTitle = it },
                            label = { Text("Reminder Title", color = Color.Gray) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = Color.Gray
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Category Dropdown simulated
                        Text("Category", color = Color.Gray, fontSize = 12.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val categoriesSmall = listOf("Food", "Sleep", "Medicine", "Meeting", "Custom")
                            categoriesSmall.forEach { cat ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (dialogCategory == cat) NeonCyan else Color.DarkGray,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { dialogCategory = cat }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (dialogCategory == cat) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Time Input Format e.g. "08:30"
                        OutlinedTextField(
                            value = dialogTime,
                            onValueChange = { dialogTime = it },
                            label = { Text("Scheduled Time (HH:mm)", color = Color.Gray) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = Color.Gray
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Optional Food recommendation items
                        if (dialogCategory == "Food") {
                            OutlinedTextField(
                                value = dialogFoodItems,
                                onValueChange = { dialogFoodItems = it },
                                label = { Text("Food Items (Specific breakfast/dinner recommendations)", color = Color.Gray) },
                                textStyle = TextStyle(color = Color.White),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = Color.Gray
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Notes Field
                        OutlinedTextField(
                            value = dialogNotes,
                            onValueChange = { dialogNotes = it },
                            label = { Text("Brief health notes/details", color = Color.Gray) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = Color.Gray
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showAddDialog = false },
                                modifier = Modifier.testTag("cancel_reminder_button")
                            ) {
                                Text("Cancel", color = Color.LightGray)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (dialogTitle.isNotBlank()) {
                                        viewModel.addReminder(
                                            title = dialogTitle,
                                            category = dialogCategory,
                                            time = dialogTime,
                                            date = dialogDate,
                                            priority = dialogPriority,
                                            notes = dialogNotes,
                                            foodItems = dialogFoodItems
                                        )
                                        showAddDialog = false
                                        Toast.makeText(context, "Routine scheduled!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Title cannot be blank", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                modifier = Modifier.testTag("save_reminder_button")
                            ) {
                                Text("Save", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderCard(
    reminder: Reminder,
    onToggleCompletion: () -> Unit,
    onDelete: () -> Unit
) {
    // Select category accent color
    val colorAccent = when (reminder.category) {
        "Food" -> NeonCyan
        "Sleep" -> NeonOrchid
        "Medicine" -> Color(0xFFFF4081)
        "Meeting" -> SunsetOrange
        "Appointment" -> Color(0xFFFFEB3B)
        "Exercise" -> Color(0xFF00E676)
        else -> Color.White
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.isCompleted) Color(0xFF131722) else CardMidnight
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual accent category bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colorAccent)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Text data
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = reminder.time,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(colorAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = reminder.category,
                            color = colorAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = reminder.title,
                    fontSize = 15.sp,
                    color = if (reminder.isCompleted) Color.Gray else Color.White,
                    fontWeight = FontWeight.Medium,
                    style = if (reminder.isCompleted) MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                    ) else MaterialTheme.typography.bodyMedium
                )

                if (reminder.foodItems.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Food Recommendation: ${reminder.foodItems}",
                        fontSize = 12.sp,
                        color = Color(0xFFA0FFE0),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (reminder.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reminder.notes,
                        fontSize = 12.sp,
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Interactive Actions Area
            IconButton(
                onClick = onToggleCompletion,
                modifier = Modifier.testTag("reminder_checkbox_${reminder.id}")
            ) {
                Icon(
                    imageVector = if (reminder.isCompleted) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = "Toggle Complete",
                    tint = if (reminder.isCompleted) NeonCyan else Color.Gray,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("reminder_delete_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Reminder",
                    tint = Color.DarkGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
