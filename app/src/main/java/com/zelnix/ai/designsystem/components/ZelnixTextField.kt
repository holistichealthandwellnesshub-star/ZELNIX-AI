package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** Themed text field. With [secret] the text is hidden until the user taps the eye icon. */
@Composable
fun ZelnixTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    secret: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null
) {
    var revealed by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = maxLines,
        supportingText = supportingText?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (secret) {
            {
                IconButton(onClick = { revealed = !revealed }) {
                    Icon(
                        imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (revealed) "Hide key" else "Show key"
                    )
                }
            }
        } else {
            null
        },
        visualTransformation = if (secret && !revealed) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = if (secret) {
            KeyboardOptions(keyboardType = KeyboardType.Password)
        } else {
            KeyboardOptions.Default
        },
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ZelnixColors.TextPrimary,
            unfocusedTextColor = ZelnixColors.TextPrimary,
            disabledTextColor = ZelnixColors.Neutral,
            cursorColor = ZelnixColors.Cyan,
            focusedBorderColor = ZelnixColors.Cyan,
            unfocusedBorderColor = ZelnixColors.Border,
            disabledBorderColor = ZelnixColors.Border,
            focusedLabelColor = ZelnixColors.Cyan,
            unfocusedLabelColor = ZelnixColors.TextSecondary,
            focusedLeadingIconColor = ZelnixColors.Mint,
            unfocusedLeadingIconColor = ZelnixColors.TextSecondary,
            focusedTrailingIconColor = ZelnixColors.Mint,
            unfocusedTrailingIconColor = ZelnixColors.TextSecondary,
            focusedSupportingTextColor = ZelnixColors.TextSecondary,
            unfocusedSupportingTextColor = ZelnixColors.TextSecondary
        )
    )
}
