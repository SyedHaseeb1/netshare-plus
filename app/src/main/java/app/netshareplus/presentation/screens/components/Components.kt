package app.netshareplus.presentation.screens.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FrostCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Column(Modifier.padding(14.dp), content = content) }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, CircleShape).padding(3.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            Text(
                label,
                Modifier.weight(1f).clip(CircleShape)
                    .background(if (i == selected) colors.primary else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 7.dp),
                color = if (i == selected) colors.onPrimary else colors.onSurfaceVariant,
                fontWeight = FontWeight.Bold, fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
fun WideButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) { Text(text, Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.Bold) }
}


/** A small, rounded, filled text field that matches the cards. */
@Composable
fun SoftField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    error: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val style = TextStyle(color = colors.onSurface, fontSize = 14.sp)
    Column(modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            // Names and passwords must be typed exactly.
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            textStyle = style,
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { field ->
                val fill = if (error != null) colors.error else colors.primary
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(fill.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    prefix?.let { Text(it, style = style, color = colors.onSurfaceVariant) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = style, color = colors.onSurfaceVariant)
                        field()
                    }
                }
            },
        )
        error?.let { Text(it, Modifier.padding(start = 14.dp, top = 2.dp), color = colors.error, fontSize = 11.sp) }
    }
}
