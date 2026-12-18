package com.example.khaata.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import com.example.khaata.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
fun SiteOsWordmark(style: TextStyle, modifier: Modifier = Modifier) {
    val name = androidx.compose.ui.res.stringResource(R.string.app_name)
    val accent = MaterialTheme.colorScheme.primary
    val text = androidx.compose.runtime.remember(name, accent) {
        buildAnnotatedString {
            val o = name.indexOf('O')
            if (o < 0) append(name) else {
                append(name.substring(0, o))
                withStyle(SpanStyle(color = accent)) { append(name[o]) }
                append(name.substring(o + 1))
            }
        }
    }
    Text(text, modifier = modifier, style = style, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
fun DeleteIconButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Icon(painterResource(R.drawable.ic_delete_outline), contentDescription = label, tint = KhaataError, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun DeleteConfirmationDialog(title: String, message: String, enabled: Boolean, onCancel: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(onDismissRequest = { if (enabled) onCancel() }, containerColor = KhaataSheet, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = onDelete, enabled = enabled) { Text("Delete", color = KhaataError) } },
        dismissButton = { TextButton(onClick = onCancel, enabled = enabled) { Text("Cancel") } })
}

/** Shared visual building blocks for project and worker forms. */
@Composable
fun KhaataPageHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = KhaataInk)
        if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
    }
}

@Composable
fun KhaataPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = OnPrimary, disabledContainerColor = Tint, disabledContentColor = SecondaryText)) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun KhaataSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, KhaataStrongBorder), colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun KhaataStatusBadge(status: String) {
    val background = if (status == "Ongoing") KhaataPaleGreen else KhaataBackground
    Surface(shape = RoundedCornerShape(6.dp), color = background, contentColor = KhaataDeepGreen) {
        Text(status, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun KhaataSectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), color = KhaataSheet, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, KhaataBorder), shadowElevation = 1.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
            HorizontalDivider(thickness = 1.dp, color = KhaataBorder)
            content()
        }
    }
}

@Composable
fun KhaataInfoRow(label: String, value: String, emphasized: Boolean = false) {
    if (value.isNotBlank()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Text(label, modifier = Modifier.weight(0.42f), style = MaterialTheme.typography.labelMedium, color = KhaataSecondaryText)
            Text(value, modifier = Modifier.weight(0.58f), style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                color = if (emphasized) KhaataDeepGreen else KhaataInk)
        }
    }
}

@Composable
fun KhaataFormField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = KhaataSecondaryText)
        OutlinedTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = keyboardType), shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KhaataActionGreen, unfocusedBorderColor = KhaataStrongBorder,
            focusedContainerColor = KhaataSheet, unfocusedContainerColor = KhaataSheet,
            focusedLabelColor = KhaataNavy, unfocusedLabelColor = KhaataSecondaryText))
    }
}

@Composable
fun KhaataSearchField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("Search projects") }, shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KhaataActionGreen, unfocusedBorderColor = KhaataStrongBorder,
            focusedContainerColor = KhaataSheet, unfocusedContainerColor = KhaataSheet,
            focusedLabelColor = KhaataNavy, unfocusedLabelColor = KhaataSecondaryText))
}

/** A full-width, accessible single-choice control shared by selection lists. */
@Composable
fun KhaataChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) KhaataPaleGreen else KhaataSheet,
        border = BorderStroke(1.dp, if (selected) KhaataActionGreen else KhaataBorder),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = KhaataOrange, unselectedColor = KhaataSecondaryText))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = KhaataInk)
        }
    }
}
