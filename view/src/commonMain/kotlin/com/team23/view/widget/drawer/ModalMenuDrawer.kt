package com.team23.view.widget.drawer

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.team23.neuracrsrecipes.model.uimodel.DrawerUiModel
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel
import com.team23.neuracrsrecipes.viewmodel.PreferencesViewModel
import com.team23.view.extension.BackHandler
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ModalMenuDrawer(
    drawerUiModel: DrawerUiModel,
    drawerState: DrawerState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val preferencesViewModel = koinInject<PreferencesViewModel>()
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch {
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        modifier = modifier,
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalMenuDrawerContent(
                nickname = preferencesViewModel.nickname.collectAsState().value,
                translationPreferences = preferencesViewModel.translationPreferences.collectAsState().value,
                deviceLanguageName = preferencesViewModel.deviceLanguageName,
                deviceLanguageCode = preferencesViewModel.deviceLanguageCode,
                versionName = drawerUiModel.versionName,
                onChangeNickname = preferencesViewModel::onChangeLocalNickname,
                onChangeTranslationPreferences = preferencesViewModel::onChangeTranslationPreferences,
            )
        },
        content = content,
    )
}

@Composable
private fun ModalMenuDrawerContent(
    nickname: String?,
    translationPreferences: TranslationPreferencesUiModel,
    deviceLanguageName: String,
    deviceLanguageCode: String,
    versionName: String,
    onChangeNickname: (String) -> Unit = {},
    onChangeTranslationPreferences: (TranslationPreferencesUiModel) -> Unit = {},
) {
    ModalDrawerSheet {
        Spacer(modifier = Modifier.height(64.dp)) // TopAppBar height
        NicknameDrawerItem(
            nickname = nickname,
            onChangeNickname = onChangeNickname,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .padding(top = 8.dp)
        )
        TranslationPreferencesDrawerItem(
            preferences = translationPreferences,
            deviceLanguageName = deviceLanguageName,
            deviceLanguageCode = deviceLanguageCode,
            onChangePreferences = onChangeTranslationPreferences,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
        Spacer(modifier = Modifier.weight(1f))
        DrawerFooter(versionName = versionName)
        Spacer(modifier = Modifier.height(56.dp)) // BottomBar height
    }
}
