package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.preference.usecase.GetTranslationPreferencesUseCase
import com.team23.domain.preference.usecase.SetTranslationPreferencesUseCase
import com.team23.domain.user.usecase.GetUserNicknameUseCase
import com.team23.domain.user.usecase.SetUserNicknameUseCase
import com.team23.neuracrsrecipes.extension.getLocalLanguage
import com.team23.neuracrsrecipes.extension.getLocalLanguageDisplayName
import com.team23.neuracrsrecipes.mapper.TranslationPreferencesUiMapper
import com.team23.neuracrsrecipes.model.uimodel.PreferencesUiModel
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PreferencesViewModel(
    getUserNicknameUseCase: GetUserNicknameUseCase,
    private val setUserNicknameUseCase: SetUserNicknameUseCase,
    getTranslationPreferencesUseCase: GetTranslationPreferencesUseCase,
    private val setTranslationPreferencesUseCase: SetTranslationPreferencesUseCase,
    private val translationPreferencesUiMapper: TranslationPreferencesUiMapper,
    private val viewModelScope: CoroutineScope,
) {
    val deviceLanguageName: String = getLocalLanguageDisplayName()
    val deviceLanguageCode: String = getLocalLanguage()

    val preferences: StateFlow<PreferencesUiModel> = combine(
        getUserNicknameUseCase.invoke(),
        getTranslationPreferencesUseCase.invoke(),
    ) { nickname, translationPreferences ->
        PreferencesUiModel(
            nickname = nickname,
            translationPreferences = translationPreferencesUiMapper.toUiModel(
                translationPreferences
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PreferencesUiModel(),
    )

    fun onChangeLocalNickname(nickname: String) {
        viewModelScope.launch(Dispatchers.IO) {
            setUserNicknameUseCase.invoke(nickname)
        }
    }

    fun onChangeTranslationPreferences(preferences: TranslationPreferencesUiModel) {
        viewModelScope.launch(Dispatchers.IO) {
            setTranslationPreferencesUseCase.invoke(
                translationPreferencesUiMapper.toDomainModel(preferences)
            )
        }
    }
}
