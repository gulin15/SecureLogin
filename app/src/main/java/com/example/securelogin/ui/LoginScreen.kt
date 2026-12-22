package com.example.securelogin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.securelogin.LoginUiState
import com.example.securelogin.R
import java.util.Locale

private const val PERMISSION_NEEDED = "נדרשת הרשאה – לחץ כאן"

/** Wraps numbers in a left-to-right isolate so signs/units stay in place inside Hebrew text. */
private fun ltr(text: String) = "\u2066$text\u2069"

@Composable
fun LoginScreen(
    state: LoginUiState,
    onPasswordChange: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onLogin: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    text = "כניסה מאובטחת",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))

                PasswordField(value = state.password, onValueChange = onPasswordChange)

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ConditionRow(
                        text = "סיסמה דינמית (אחוז הסוללה ואחריו הדקה הנוכחית)",
                        checked = state.passwordOk,
                    )
                    ConditionRow(
                        text = "איש קשר בשם Kobi עם הספרות 777 במספר",
                        checked = state.contactOk,
                        helper = if (!state.contactsPermissionGranted) PERMISSION_NEEDED else null,
                        onHelperClick = if (!state.contactsPermissionGranted) onRequestContactsPermission else null,
                    )
                    ConditionRow(
                        text = "מצפן – המכשיר מכוון לצפון",
                        checked = state.compassOk,
                        helper = when {
                            !state.compassAvailable -> "חיישן מצפן לא זמין"
                            state.azimuth == null -> "אזימוט: …"
                            else -> "אזימוט: ${ltr("${state.azimuth.toInt()}°")}"
                        },
                    )
                    ConditionRow(
                        text = "מיקום – בתוך מכללת אפקה, תל אביב",
                        checked = state.locationOk,
                        helper = when {
                            !state.locationPermissionGranted -> PERMISSION_NEEDED
                            state.latitude == null || state.longitude == null -> "מיקום: ממתין…"
                            else -> "מיקום: " + ltr(
                                String.format(Locale.US, "%.5f, %.5f", state.latitude, state.longitude),
                            )
                        },
                        onHelperClick = if (!state.locationPermissionGranted) onRequestLocationPermission else null,
                    )
                    ConditionRow(
                        text = "מצב כהה (Dark Theme) פעיל",
                        checked = state.darkThemeOk,
                    )
                    ConditionRow(
                        text = "צירוף ווליום סודי (למעלה, למעלה, למטה)",
                        checked = state.volumeComboOk,
                    )
                    ConditionRow(
                        text = "הלוח (Clipboard) מכיל את המילה afeka",
                        checked = state.clipboardOk,
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onLogin,
                    enabled = state.allConditionsMet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("כניסה", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun PasswordField(value: String, onValueChange: (String) -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("סיסמה") },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painter = painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription = if (visible) "הסתר סיסמה" else "הצג סיסמה",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * One condition: text on the right (RTL start) and a read-only checkbox on the left (RTL end).
 * onCheckedChange = null makes the checkbox display-only.
 */
@Composable
private fun ConditionRow(
    text: String,
    checked: Boolean,
    helper: String? = null,
    onHelperClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Read-only checkbox: expose its state to accessibility services (TalkBack, UI tests).
            .semantics { toggleableState = ToggleableState(checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
            if (helper != null) {
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (onHelperClick != null) MaterialTheme.colorScheme.error else Color.Gray,
                    modifier = if (onHelperClick != null) {
                        Modifier
                            .clickable(onClick = onHelperClick)
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier.padding(top = 2.dp)
                    },
                )
            }
        }
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(start = 12.dp))
    }
    if (showDivider) HorizontalDivider()
}
