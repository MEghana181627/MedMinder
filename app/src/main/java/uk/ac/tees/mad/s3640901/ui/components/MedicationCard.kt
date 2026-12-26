package uk.ac.tees.mad.s3640901.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.ac.tees.mad.s3640901.data.DoseStatus
import uk.ac.tees.mad.s3640901.data.MedicationDoseOutcomeEntity
import uk.ac.tees.mad.s3640901.data.MedicationEntity
import uk.ac.tees.mad.s3640901.ui.theme.MedMinderTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedicationDoseCard(
    medication: MedicationEntity,
    scheduledAt: Long,
    currentStatus: String?,
    onStatusSelected: (String) -> Unit,
    onEdit: () -> Unit,
    onDeactivate: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                MedicationThumbnail(
                    photoPath = medication.photoPath,
                    modifier = Modifier
                        .width(58.dp)
                        .height(58.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )

                    Text("Dosage: ${medication.dosage}")

                    Text(
                        text = "Schedule: ${medication.scheduleType}"
                    )

                    Text(
                        text = medication.scheduleValue,
                        maxLines = 2
                    )

                    Text(
                        text = "Next: ${formatDoseTime(scheduledAt)}",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Status: ${formatStatus(currentStatus)}",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                MedicationActionMenu(
                    onEdit = onEdit,
                    onDeactivate = onDeactivate,
                    onDelete = onDelete,
                    onShare = onShare
                )
            }

            MedicationStatusButtons(
                onStatusSelected = onStatusSelected,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun MissedMedicationCard(
    medication: MedicationEntity,
    outcome: MedicationDoseOutcomeEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDeactivate: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )

                    Text("Dosage: ${medication.dosage}")

                    Text(
                        text = "Scheduled: ${
                            formatDoseTime(outcome.scheduledAt)
                        }"
                    )

                    Text(
                        text = "Status: Missed",
                        fontWeight = FontWeight.Bold
                    )
                }

                MedicationActionMenu(
                    onEdit = onEdit,
                    onDeactivate = onDeactivate,
                    onDelete = onDelete,
                    onShare = onShare
                )
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(
                    horizontal = 14.dp
                )
            ) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun MedicationActionMenu(
    onEdit: () -> Unit,
    onDeactivate: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Box {
        Button(
            onClick = {
                expanded = true
            },
            modifier = Modifier
                .width(42.dp)
                .height(38.dp),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = "⋮",
                fontSize = 22.sp
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
            }
        ) {
            DropdownMenuItem(
                text = {
                    Text("Edit")
                },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )

            DropdownMenuItem(
                text = {
                    Text("Share")
                },
                onClick = {
                    expanded = false
                    onShare()
                }
            )

            DropdownMenuItem(
                text = {
                    Text("Deactivate")
                },
                onClick = {
                    expanded = false
                    onDeactivate()
                }
            )

            DropdownMenuItem(
                text = {
                    Text("Delete")
                },
                onClick = {
                    expanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun MedicationThumbnail(
    photoPath: String?,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photoPath) {
        photoPath
            ?.takeIf { it.isNotBlank() }
            ?.let { BitmapFactory.decodeFile(it) }
            ?.asImageBitmap()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Medication photo",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(
                RoundedCornerShape(8.dp)
            )
        )
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No photo",
                    modifier = Modifier.padding(5.dp),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

fun formatDoseTime(
    timeMillis: Long
): String {
    return SimpleDateFormat(
        "EEE, dd MMM yyyy HH:mm",
        Locale.getDefault()
    ).format(Date(timeMillis))
}

fun formatStatus(
    status: String?
): String {
    return status
        ?.lowercase(Locale.getDefault())
        ?.replaceFirstChar {
            it.titlecase(Locale.getDefault())
        }
        ?: "Pending"
}

@Preview(showBackground = true)
@Composable
private fun MedicationDoseCardPreview() {
    val medication = MedicationEntity(
        id = 1L,
        name = "Paracetamol",
        dosage = "500 mg",
        instructions = "Take after food",
        scheduleType = "Daily",
        scheduleValue = "Every day at 09:00",
        isActive = true,
        photoPath = null
    )

    MedMinderTheme {
        MedicationDoseCard(
            medication = medication,
            scheduledAt = System.currentTimeMillis(),
            currentStatus = DoseStatus.TAKEN,
            onStatusSelected = {},
            onEdit = {},
            onDeactivate = {},
            onDelete = {},
            onShare = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MissedMedicationCardPreview() {
    val medication = MedicationEntity(
        id = 1L,
        name = "Paracetamol",
        dosage = "500 mg",
        instructions = "Take after food",
        scheduleType = "Daily",
        scheduleValue = "Every day at 09:00",
        isActive = true,
        photoPath = null
    )

    val outcome = MedicationDoseOutcomeEntity(
        medicationId = 1L,
        scheduledAt = System.currentTimeMillis(),
        status = DoseStatus.MISSED,
        recordedAt = System.currentTimeMillis()
    )

    MedMinderTheme {
        MissedMedicationCard(
            medication = medication,
            outcome = outcome,
            onDismiss = {},
            onEdit = {},
            onDeactivate = {},
            onDelete = {},
            onShare = {}
        )
    }
}