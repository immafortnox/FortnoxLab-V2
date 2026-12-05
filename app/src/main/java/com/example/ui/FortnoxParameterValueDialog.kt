package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.TextSecondary
import java.math.BigDecimal

@Composable
internal fun ParameterValueDialog(
    label: String,
    displayedValue: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    inputAsPercent: Boolean,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: (Float) -> Unit
) {
    fun display(number: Float): String {
        val decimal = BigDecimal(number.toString())
        return (if (inputAsPercent) decimal.movePointRight(2) else decimal)
            .stripTrailingZeros().toPlainString().replace('.', ',')
    }
    var input by rememberSaveable(label) { mutableStateOf(display(value)) }
    val parsed = input.trim().replace(',', '.').replace('−', '-').toDoubleOrNull()?.let {
        (if (inputAsPercent) it / 100.0 else it).toFloat()
    }
    val valid = parsed != null && parsed.isFinite() && parsed in range
    val apply = { if (valid) onApply(parsed) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().imePadding()
                .studioPane(MaterialTheme.shapes.extraLarge)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(label, style = MaterialTheme.typography.titleLarge)
            Text("Текущее значение · $displayedValue", color = TextSecondary)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(if (inputAsPercent) "Значение, %" else "Значение параметра") },
                supportingText = { Text("Диапазон от ${display(range.start)} до ${display(range.endInclusive)}") },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                singleLine = true,
                isError = input.isNotBlank() && !valid,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (range.start < 0f) KeyboardType.Text else KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { apply() }),
                modifier = Modifier.fillMaxWidth().testTag("parameter_exact_input")
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onReset) { Text("Сбросить") }
                Button(onClick = apply, enabled = valid) { Text("Применить") }
            }
        }
    }
}
