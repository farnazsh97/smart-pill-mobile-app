package com.example.smartpillapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.example.smartpillapp.ui.theme.SmartPillAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "smart_pill_database"
        ).build()

        setContent {
            SmartPillAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SmartPillApp(
                        db = db,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun SmartPillApp(
    db: AppDatabase,
    modifier: Modifier = Modifier
) {
    var currentScreen by remember { mutableStateOf("home") }
    val reminders = remember { mutableStateListOf<Reminder>() }
    var selectedReminder by remember { mutableStateOf<Reminder?>(null) }
    val scope = rememberCoroutineScope()

    fun loadReminders() {
        scope.launch {
            val savedReminders = db.reminderDao().getAllReminders()
            reminders.clear()
            reminders.addAll(savedReminders)
        }
    }

    LaunchedEffect(Unit) {
        loadReminders()
    }

    when (currentScreen) {
        "home" -> HomeScreen(
            modifier = modifier,
            onAddReminderClick = { currentScreen = "add" },
            onViewRemindersClick = {
                loadReminders()
                currentScreen = "view"
            },
            onDeviceEventsClick = { currentScreen = "events" }
        )

        "add" -> ReminderForm(
            initialReminder = null,
            onSave = { reminder ->
                scope.launch {
                    db.reminderDao().insertReminder(reminder)
                    loadReminders()
                    currentScreen = "view"
                }
            },
            onBack = { currentScreen = "home" }
        )

        "edit" -> {
            selectedReminder?.let { reminder ->
                ReminderForm(
                    initialReminder = reminder,
                    onSave = { updatedReminder ->
                        scope.launch {
                            db.reminderDao().updateReminder(updatedReminder)
                            loadReminders()
                            currentScreen = "view"
                        }
                    },
                    onBack = { currentScreen = "view" }
                )
            }
        }

        "view" -> ViewRemindersScreen(
            reminders = reminders,
            onDelete = { reminder ->
                scope.launch {
                    db.reminderDao().deleteReminder(reminder)
                    loadReminders()
                }
            },
            onEdit = { reminder ->
                selectedReminder = reminder
                currentScreen = "edit"
            },
            onBack = { currentScreen = "home" }
        )

        "events" -> DeviceEventsScreen(
            onBack = { currentScreen = "home" }
        )
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onAddReminderClick: () -> Unit,
    onViewRemindersClick: () -> Unit,
    onDeviceEventsClick: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Smart Pill App")
        Text(text = "Medication Reminder and Adherence Tracker")

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onAddReminderClick) {
            Text("Add Reminder")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onViewRemindersClick) {
            Text("View Reminders")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onDeviceEventsClick) {
            Text("Device Events")
        }
    }
}

@Composable
fun ReminderForm(
    initialReminder: Reminder?,
    onSave: (Reminder) -> Unit,
    onBack: () -> Unit
) {
    var medicineName by remember { mutableStateOf(initialReminder?.medicineName ?: "") }
    var dosage by remember { mutableStateOf(initialReminder?.dosage ?: "") }
    var time by remember { mutableStateOf(initialReminder?.time ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = if (initialReminder == null) "Add Reminder" else "Edit Reminder")

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = medicineName,
            onValueChange = { medicineName = it },
            label = { Text("Medicine Name") }
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = dosage,
            onValueChange = { dosage = it },
            label = { Text("Dosage") }
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = time,
            onValueChange = { time = it },
            label = { Text("Time (e.g. 08:00)") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (medicineName.isNotBlank() && dosage.isNotBlank() && time.isNotBlank()) {
                    onSave(
                        Reminder(
                            id = initialReminder?.id ?: 0,
                            medicineName = medicineName,
                            dosage = dosage,
                            time = time
                        )
                    )
                }
            }
        ) {
            Text(if (initialReminder == null) "Save Reminder" else "Update Reminder")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}

@Composable
fun ViewRemindersScreen(
    reminders: List<Reminder>,
    onDelete: (Reminder) -> Unit,
    onEdit: (Reminder) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(text = "Saved Reminders")

        Spacer(modifier = Modifier.height(16.dp))

        if (reminders.isEmpty()) {
            Text(text = "No reminders added yet")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(reminders) { reminder ->
                    Card(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = "Medicine: ${reminder.medicineName}")
                            Text(text = "Dosage: ${reminder.dosage}")
                            Text(text = "Time: ${reminder.time}")

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(onClick = { onEdit(reminder) }) {
                                Text("Edit")
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(onClick = { onDelete(reminder) }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}

@Composable
fun DeviceEventsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Device Events")
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "No device events yet")

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}