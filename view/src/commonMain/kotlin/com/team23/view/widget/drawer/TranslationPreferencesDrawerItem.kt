package com.team23.view.widget.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel
import com.team23.view.Res
import com.team23.view.drawer_translation_automatic
import com.team23.view.drawer_translation_device
import com.team23.view.drawer_translation_english
import com.team23.view.drawer_translation_french
import com.team23.view.drawer_translation_none
import com.team23.view.drawer_translation_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun TranslationPreferencesDrawerItem(
    preferences: TranslationPreferencesUiModel,
    deviceLanguageName: String,
    onChangePreferences: (TranslationPreferencesUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.drawer_translation_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        TranslationOption(
            label = stringResource(Res.string.drawer_translation_none),
            selected = preferences == TranslationPreferencesUiModel.Raw,
            onClick = { onChangePreferences(TranslationPreferencesUiModel.Raw) },
        )
        Text(
            text = stringResource(Res.string.drawer_translation_automatic),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        TranslationOption(
            label = stringResource(Res.string.drawer_translation_device, deviceLanguageName),
            selected = preferences == TranslationPreferencesUiModel.Device,
            onClick = { onChangePreferences(TranslationPreferencesUiModel.Device) },
            indented = true,
        )
        TranslationOption(
            label = stringResource(Res.string.drawer_translation_english),
            selected = preferences == TranslationPreferencesUiModel.English,
            onClick = { onChangePreferences(TranslationPreferencesUiModel.English) },
            indented = true,
        )
        TranslationOption(
            label = stringResource(Res.string.drawer_translation_french),
            selected = preferences == TranslationPreferencesUiModel.French,
            onClick = { onChangePreferences(TranslationPreferencesUiModel.French) },
            indented = true,
        )
    }
}

@Composable
private fun TranslationOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    indented: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(
                start = if (indented) 24.dp else 8.dp,
                end = 16.dp,
                top = 2.dp,
                bottom = 2.dp,
            ),
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
