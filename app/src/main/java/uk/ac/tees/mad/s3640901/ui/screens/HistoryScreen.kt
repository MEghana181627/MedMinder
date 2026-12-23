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

private data class HistoryItem(
    val medication: MedicationEntity,
    val outcome: MedicationDoseOutcomeEntity?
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

    val historyItems = remember(
        medications,
        outcomes,
        selectedFilter
    ) {
        val medicationById =
            medications.associateBy { it.id }

        val outcomeItems = outcomes
            .filter { outcome ->
                selectedFilter.status == null ||
                        outcome.status == selectedFilter.status
            }
            .mapNotNull { outcome ->
                medicationById[outcome.medicationId]
                    ?.let { medication ->
                        HistoryItem(
                            medication = medication,
                            outcome = outcome
                        )
                    }
            }

        val medicationsWithoutOutcomes =
            if (selectedFilter == HistoryFilter.ALL) {
                medications
                    .filter { medication ->
                        !medication.isActive &&
                                outcomes.none {
                                    it.medicationId == medication.id
                                }
                    }
                    .map { medication ->
                        HistoryItem(
                            medication = medication,
                            outcome = null
                        )
                    }
            } else {
                emptyList()
            }

        (
                outcomeItems + medicationsWithoutOutcomes
                )
            .sortedWith(
                compareByDescending<HistoryItem> {
                    it.outcome?.recordedAt
                        ?: it.medication.createdAt
                }.thenByDescending {
                    it.outcome?.scheduledAt ?: 0L
                }
            )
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
        historyItems = historyItems,
        selectedFilter = selectedFilter,
        onFilterSelected = { filter ->
            selectedFilterName = filter.name
        },
        onActivate = ::activateMedication,
        onBack = onBack
    )
}

@Composable
private fun HistoryContent(
    historyItems: List<HistoryItem>,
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

            if (historyItems.isEmpty()) {
                item {
                    EmptyHistoryContent()
                }
            } else {
                items(
                    items = historyItems,
                    key = { item ->
                        val outcomeKey =
                            item.outcome?.let {
                                "${it.medicationId}_${it.scheduledAt}"
                            }

                        outcomeKey
                            ?: "inactive_${item.medication.id}"
                    }
                ) { item ->
                    HistoryCard(
                        item = item,
                        onActivate = {
                            onActivate(item.medication)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "No medication history found.",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Taken, missed and skipped doses will appear here.",
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun HistoryCard(
    item: HistoryItem,
    onActivate: () -> Unit
) {
    val medication = item.medication
    val outcome = item.outcome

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

            if (outcome == null) {
                Text(
                    text = "No dose activity recorded.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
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

            if (!medication.isActive) {
                Text(
                    text = "Medication inactive",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedButton(
                    onClick = onActivate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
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
        photoPath = null
    )

    val outcome = MedicationDoseOutcomeEntity(
        medicationId = 1L,
        scheduledAt = System.currentTimeMillis(),
        status = DoseStatus.TAKEN,
        recordedAt = System.currentTimeMillis()
    )

    MedMinderTheme {
        HistoryContent(
            historyItems = listOf(
                HistoryItem(
                    medication = medication,
                    outcome = outcome
                )
            ),
            selectedFilter = HistoryFilter.ALL,
            onFilterSelected = {},
            onActivate = {},
            onBack = {}
        )
    }
}