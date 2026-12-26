@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package uk.ac.tees.mad.s3640901.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uk.ac.tees.mad.s3640901.data.DoseStatus
import uk.ac.tees.mad.s3640901.data.MedicationDao
import uk.ac.tees.mad.s3640901.data.MedicationDoseOutcomeEntity
import uk.ac.tees.mad.s3640901.data.MedicationEntity
import uk.ac.tees.mad.s3640901.notifications.MedicationReminderScheduler
import uk.ac.tees.mad.s3640901.ui.components.formatDoseTime
import uk.ac.tees.mad.s3640901.ui.components.formatStatus
import uk.ac.tees.mad.s3640901.ui.theme.MedMinderTheme

private enum class HistoryFilter(
    val label: String,
    val status: String?
) {
    ALL("All", null),
    TAKEN("Taken", DoseStatus.TAKEN),
    MISSED("Missed", DoseStatus.MISSED),
    SKIPPED("Skipped", DoseStatus.SKIPPED)
}

private data class HistoryActivity(
    val medication: MedicationEntity,
    val outcome: MedicationDoseOutcomeEntity?,
    val isDeactivation: Boolean,
    val activityTime: Long
)

@Composable
fun HistoryScreen(
    medicationDao: MedicationDao,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val medications by medicationDao
        .observeAllMedications()
        .collectAsState(initial = emptyList())

    val outcomes by medicationDao
        .observeDoseOutcomes()
        .collectAsState(initial = emptyList())

    var selectedFilterName by rememberSaveable {
        mutableStateOf(HistoryFilter.ALL.name)
    }

    val selectedFilter =
        runCatching {
            HistoryFilter.valueOf(selectedFilterName)
        }.getOrDefault(HistoryFilter.ALL)

    val activities = remember(
        medications,
        outcomes,
        selectedFilter
    ) {
        val medicationById =
            medications.associateBy { it.id }

        val doseActivities = outcomes
            .filter { outcome ->
                selectedFilter.status == null ||
                        outcome.status == selectedFilter.status
            }
            .mapNotNull { outcome ->
                medicationById[outcome.medicationId]
                    ?.let { medication ->
                        HistoryActivity(
                            medication = medication,
                            outcome = outcome,
                            isDeactivation = false,
                            activityTime = outcome.recordedAt
                        )
                    }
            }

        val deactivationActivities =
            if (selectedFilter == HistoryFilter.ALL) {
                medications
                    .filter { medication ->
                        medication.deactivatedAt != null ||
                                !medication.isActive
                    }
                    .map { medication ->
                        HistoryActivity(
                            medication = medication,
                            outcome = null,
                            isDeactivation = true,
                            activityTime =
                                medication.deactivatedAt
                                    ?: medication.createdAt
                        )
                    }
            } else {
                emptyList()
            }

        (
                doseActivities + deactivationActivities
                )
            .sortedByDescending {
                it.activityTime
            }
    }

    fun activateMedication(
        medication: MedicationEntity
    ) {
        scope.launch {
            withContext(Dispatchers.IO) {
                medicationDao.activateMedication(
                    medicationId = medication.id
                )

                val activatedMedication =
                    medicationDao.getMedicationById(
                        medicationId = medication.id
                    )

                activatedMedication?.let {
                    MedicationReminderScheduler
                        .scheduleForMedication(
                            context = context,
                            medication = it
                        )
                }
            }
        }
    }

    HistoryContent(
        activities = activities,
        selectedFilter = selectedFilter,
        onFilterSelected = {
            selectedFilterName = it.name
        },
        onActivate = ::activateMedication,
        onBack = onBack
    )
}

@Composable
private fun HistoryContent(
    activities: List<HistoryActivity>,
    selectedFilter: HistoryFilter,
    onFilterSelected: (HistoryFilter) -> Unit,
    onActivate: (MedicationEntity) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("My History")
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBack
                    ) {
                        Text("Dashboard")
                    }
                }
            )
        }
    ) { paddingValues ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(
                            rememberScrollState()
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.values().forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = {
                                onFilterSelected(filter)
                            },
                            label = {
                                Text(filter.label)
                            }
                        )
                    }
                }
            }

            if (activities.isEmpty()) {
                item {
                    Text(
                        text = "No medication history found.",
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                items(
                    items = activities,
                    key = { activity ->
                        if (activity.isDeactivation) {
                            "deactivation_" +
                                    activity.medication.id +
                                    "_" +
                                    activity.activityTime
                        } else {
                            "dose_" +
                                    activity.medication.id +
                                    "_" +
                                    activity.outcome?.scheduledAt
                        }
                    }
                ) { activity ->

                    HistoryCard(
                        activity = activity,
                        onActivate = {
                            onActivate(activity.medication)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    activity: HistoryActivity,
    onActivate: () -> Unit
) {
    val medication = activity.medication

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = medication.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("Dosage: ${medication.dosage}")
            Text("Schedule: ${medication.scheduleType}")

            if (activity.isDeactivation) {
                Text(
                    text = "Activity: Medication deactivated",
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Deactivated: ${
                        formatDoseTime(activity.activityTime)
                    }"
                )
            } else {
                activity.outcome?.let { outcome ->
                    Text(
                        text = "Scheduled: ${
                            formatDoseTime(outcome.scheduledAt)
                        }"
                    )

                    Text(
                        text = "Status: ${
                            formatStatus(outcome.status)
                        }",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Recorded: ${
                            formatDoseTime(outcome.recordedAt)
                        }"
                    )

                    outcome.dismissedAt?.let { dismissedAt ->
                        Text(
                            text = "Dismissed: ${
                                formatDoseTime(dismissedAt)
                            }"
                        )
                    }
                }
            }

            if (!medication.isActive) {
                Text(
                    text = "Medication inactive",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedButton(
                    onClick = onActivate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Activate medication")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    val medication = MedicationEntity(
        id = 1L,
        name = "Paracetamol",
        dosage = "500 mg",
        instructions = "Take after food",
        scheduleType = "Daily",
        scheduleValue = "Every day at 09:00",
        isActive = false,
        deactivatedAt = System.currentTimeMillis()
    )

    MedMinderTheme {
        HistoryContent(
            activities = listOf(
                HistoryActivity(
                    medication = medication,
                    outcome = null,
                    isDeactivation = true,
                    activityTime = System.currentTimeMillis()
                )
            ),
            selectedFilter = HistoryFilter.ALL,
            onFilterSelected = {},
            onActivate = {},
            onBack = {}
        )
    }
}