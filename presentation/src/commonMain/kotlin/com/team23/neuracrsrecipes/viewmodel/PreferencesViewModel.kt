package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.preference.model.TranslationPreferences
import com.team23.domain.preference.usecase.GetTranslationPreferencesUseCase
import com.team23.domain.preference.usecase.SetTranslationPreferencesUseCase
import com.team23.domain.user.usecase.GetUserNicknameUseCase
import com.team23.domain.user.usecase.SetUserNicknameUseCase
import com.team23.neuracrsrecipes.extension.getLocalLanguageDisplayName
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PreferencesViewModel(
    getUserNicknameUseCase: GetUserNicknameUseCase,
    // private val getExistingNicknamesUseCase: GetExistingNicknamesUseCase,
    private val setUserNicknameUseCase: SetUserNicknameUseCase,
    getTranslationPreferencesUseCase: GetTranslationPreferencesUseCase,
    private val setTranslationPreferencesUseCase: SetTranslationPreferencesUseCase,
    private val viewModelScope: CoroutineScope,
) {
    val nickname: StateFlow<String?> = getUserNicknameUseCase.invoke()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val deviceLanguageName: String = getLocalLanguageDisplayName()

    private val _translationPreferences = MutableStateFlow(
        getTranslationPreferencesUseCase.invoke().toUiModel()
    )
    val translationPreferences: StateFlow<TranslationPreferencesUiModel> = _translationPreferences

    fun onChangeLocalNickname(nickname: String) {
        viewModelScope.launch(Dispatchers.IO) {
            setUserNicknameUseCase.invoke(nickname)
        }
    }

    fun onChangeTranslationPreferences(preferences: TranslationPreferencesUiModel) {
        _translationPreferences.value = preferences
        viewModelScope.launch(Dispatchers.IO) {
            setTranslationPreferencesUseCase.invoke(preferences.toDomainModel())
        }
    }
}

private fun TranslationPreferences.toUiModel(): TranslationPreferencesUiModel = when (this) {
    TranslationPreferences.Raw -> TranslationPreferencesUiModel.Raw
    is TranslationPreferences.WithLocale -> when (locale) {
        TranslationPreferences.WithLocale.Locale.Device -> TranslationPreferencesUiModel.Device
        TranslationPreferences.WithLocale.Locale.English -> TranslationPreferencesUiModel.English
        TranslationPreferences.WithLocale.Locale.French -> TranslationPreferencesUiModel.French
    }
}

private fun TranslationPreferencesUiModel.toDomainModel(): TranslationPreferences = when (this) {
    TranslationPreferencesUiModel.Raw -> TranslationPreferences.Raw
    TranslationPreferencesUiModel.Device -> TranslationPreferences.WithLocale(
        TranslationPreferences.WithLocale.Locale.Device
    )
    TranslationPreferencesUiModel.English -> TranslationPreferences.WithLocale(
        TranslationPreferences.WithLocale.Locale.English
    )
    TranslationPreferencesUiModel.French -> TranslationPreferences.WithLocale(
        TranslationPreferences.WithLocale.Locale.French
    )
}
