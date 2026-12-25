package com.team23.view.widget.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel
import com.team23.view.Res
import com.team23.view.dialog_confirm
import com.team23.view.dialog_dismiss
import com.team23.view.drawer_translation_description
import com.team23.view.drawer_translation_device
import com.team23.view.drawer_translation_disabled
import com.team23.view.drawer_translation_enabled
import com.team23.view.drawer_translation_english
import com.team23.view.drawer_translation_french
import com.team23.view.drawer_translation_none
import com.team23.view.drawer_translation_title
import com.team23.view.ds.button.ButtonTextDialog
import com.team23.view.ic_language
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TranslationPreferencesDrawerItem(
    preferences: TranslationPreferencesUiModel,
    deviceLanguageName: String,
    deviceLanguageCode: String,
    onChangePreferences: (TranslationPreferencesUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDialogVisible by remember { mutableStateOf(false) }
    val selectedLanguage = preferences.label(deviceLanguageName)
    val label = if (preferences == TranslationPreferencesUiModel.Raw) {
        stringResource(Res.string.drawer_translation_disabled)
    } else {
        stringResource(Res.string.drawer_translation_enabled, selectedLanguage)
    }

    NavigationDrawerItem(
        label = { Text(text = label) },
        icon = {
            Icon(
                painter = painterResource(Res.drawable.ic_language),
                contentDescription = null,
            )
        },
        selected = false,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        onClick = { isDialogVisible = true },
        modifier = modifier,
    )

    if (isDialogVisible) {
        TranslationPreferencesDialog(
            preferences = preferences,
            deviceLanguageName = deviceLanguageName,
            deviceLanguageCode = deviceLanguageCode,
            onChangePreferences = onChangePreferences,
            onDismissRequest = { isDialogVisible = false },
        )
    }
}

@Composable
private fun TranslationPreferencesDialog(
    preferences: TranslationPreferencesUiModel,
    deviceLanguageName: String,
    deviceLanguageCode: String,
    onChangePreferences: (TranslationPreferencesUiModel) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var selectedPreferences by remember(preferences, deviceLanguageCode) {
        mutableStateOf(preferences.forDeviceLanguage(deviceLanguageCode))
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(Res.string.drawer_translation_title)) },
        text = {
            Column {

                Text(
                    text = stringResource(Res.string.drawer_translation_description),
                    textAlign = TextAlign.Justify,
                )

                Spacer(modifier = Modifier.padding(vertical = 8.dp))

                TranslationPreferencesUiModel.entries
                    .filterNot { option ->
                        (option == TranslationPreferencesUiModel.English && deviceLanguageCode == "en") ||
                            (option == TranslationPreferencesUiModel.French && deviceLanguageCode == "fr")
                    }
                    .forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPreferences = option }
                                .padding(vertical = 4.dp),
                        ) {
                            RadioButton(
                                selected = selectedPreferences == option,
                                onClick = { selectedPreferences = option },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                            Text(text = option.label(deviceLanguageName))
                        }
                    }
            }
        },
        confirmButton = {
            ButtonTextDialog(
                text = stringResource(Res.string.dialog_confirm),
                onClick = {
                    onChangePreferences(selectedPreferences)
                    onDismissRequest()
                },
            )
        },
        dismissButton = {
            ButtonTextDialog(
                text = stringResource(Res.string.dialog_dismiss),
                onClick = onDismissRequest,
            )
        },
    )
}

@Composable
private fun TranslationPreferencesUiModel.label(deviceLanguageName: String): String = when (this) {
    TranslationPreferencesUiModel.Raw -> stringResource(Res.string.drawer_translation_none)
    TranslationPreferencesUiModel.Device -> stringResource(
        Res.string.drawer_translation_device,
        deviceLanguageName,
    )
    TranslationPreferencesUiModel.English -> stringResource(Res.string.drawer_translation_english)
    TranslationPreferencesUiModel.French -> stringResource(Res.string.drawer_translation_french)
}

private fun TranslationPreferencesUiModel.forDeviceLanguage(
    deviceLanguageCode: String,
): TranslationPreferencesUiModel = when {
    this == TranslationPreferencesUiModel.English && deviceLanguageCode == "en" ->
        TranslationPreferencesUiModel.Device
    this == TranslationPreferencesUiModel.French && deviceLanguageCode == "fr" ->
        TranslationPreferencesUiModel.Device
    else -> this
}
