package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.HEIGHT_CM_RANGE
import com.vincecurran.middleearthwalking.journey.stepsPerMile
import kotlin.math.roundToInt

private const val CM_PER_INCH = 2.54

/** [inFeet] is how the walker entered it, so that it is shown the same way. */
data class Height(val cm: Double, val inFeet: Boolean) {
    val feet: Int get() = totalInches / 12
    val inches: Int get() = totalInches % 12
    private val totalInches get() = (cm / CM_PER_INCH).roundToInt()

    override fun toString() = if (inFeet) "$feet ft $inches in" else "${cm.roundToInt()} cm"
}

private fun number(typed: String): Double? = typed.trim().replace(',', '.').toDoubleOrNull()

internal fun readCm(typed: String): Height? = number(typed)?.takeIf { it in HEIGHT_CM_RANGE }?.let { Height(it, inFeet = false) }

/** Empty inches mean none. */
internal fun readFeet(feet: String, inches: String): Height? {
    val ft = feet.trim().toIntOrNull() ?: return null
    val inch = if (inches.isBlank()) 0.0 else number(inches) ?: return null
    if (inch < 0 || inch >= 12) return null
    return ((ft * 12 + inch) * CM_PER_INCH).takeIf { it in HEIGHT_CM_RANGE }?.let { Height(it, inFeet = true) }
}

@Composable
internal fun HeightForm(current: Height?, units: Units, onSave: (Height) -> Unit, onDismiss: () -> Unit) {
    var inFeet by rememberSaveable { mutableStateOf(current?.inFeet ?: false) }
    var cm by rememberSaveable { mutableStateOf(current?.cm?.roundToInt()?.toString().orEmpty()) }
    var feet by rememberSaveable { mutableStateOf(current?.feet?.toString().orEmpty()) }
    var inches by rememberSaveable { mutableStateOf(current?.inches?.toString().orEmpty()) }
    val height = if (inFeet) readFeet(feet, inches) else readCm(cm)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your height") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!inFeet, { inFeet = false }, { Text("Centimetres") })
                    FilterChip(inFeet, { inFeet = true }, { Text("Feet and inches") })
                }
                if (inFeet) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(feet, { feet = it }, "Feet", Modifier.weight(1f))
                        NumberField(inches, { inches = it }, "Inches", Modifier.weight(1f))
                    }
                } else {
                    NumberField(cm, { cm = it }, "Centimetres", Modifier.fillMaxWidth())
                }
                Text(height?.let { "About ${units.stride(stepsPerMile(it.cm))}" } ?: "Enter a height from ${range(inFeet)}.")
            }
        },
        confirmButton = { TextButton({ height?.let(onSave) }, enabled = height != null) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

private fun range(inFeet: Boolean) = if (inFeet) "3 ft 4 in to 8 ft 2 in" else "100 to 250 cm"

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value,
        onChange,
        modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}
