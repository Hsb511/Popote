package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.preference.repository.PreferenceRepository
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
    private val preferenceRepository: PreferenceRepository,
    private val setUserNicknameUseCase: SetUserNicknameUseCase,
    private val translationPreferencesUiMapper: TranslationPreferencesUiMapper,
    private val viewModelScope: CoroutineScope,
) {
    val deviceLanguageName: String = getLocalLanguageDisplayName()
    val deviceLanguageCode: String = getLocalLanguage()

    val preferences: StateFlow<PreferencesUiModel> = combine(
        getUserNicknameUseCase.invoke(),
        preferenceRepository.getTranslationPreferences(),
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
            preferenceRepository.setTranslationPreferences(
                translationPreferencesUiMapper.toDomainModel(preferences)
            )
        }
    }
}
