package com.hiapps.hinotes.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A simple information dialog with one acknowledgement button. */
@Composable
fun AlertMessage(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
) {
    PickerDialog(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = confirmLabel,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
}
