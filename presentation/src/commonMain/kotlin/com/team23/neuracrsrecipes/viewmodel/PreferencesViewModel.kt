package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.preference.usecase.GetTranslationPreferencesUseCase
import com.team23.domain.preference.usecase.SetTranslationPreferencesUseCase
import com.team23.domain.user.usecase.GetUserNicknameUseCase
import com.team23.domain.user.usecase.SetUserNicknameUseCase
import com.team23.neuracrsrecipes.extension.getLocalLanguageDisplayName
import com.team23.neuracrsrecipes.extension.getLocalLanguage
import com.team23.neuracrsrecipes.mapper.TranslationPreferencesUiMapper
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
    private val translationPreferencesUiMapper: TranslationPreferencesUiMapper,
    private val viewModelScope: CoroutineScope,
) {
    val nickname: StateFlow<String?> = getUserNicknameUseCase.invoke()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val deviceLanguageName: String = getLocalLanguageDisplayName()
    val deviceLanguageCode: String = getLocalLanguage()

    private val _translationPreferences = MutableStateFlow(
        translationPreferencesUiMapper.toUiModel(getTranslationPreferencesUseCase.invoke())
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
            setTranslationPreferencesUseCase.invoke(
                translationPreferencesUiMapper.toDomainModel(preferences)
            )
        }
    }
}
