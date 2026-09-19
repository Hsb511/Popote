package com.team23.data.repository

import com.team23.data.datasource.PopoteLocalDataSource
import com.team23.data.mappers.PreferenceMapper
import com.team23.data.models.PreferenceLabel.DISPLAY_TYPE
import com.team23.data.models.PreferenceLabel.TRANSLATION
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PreferenceDataRepository(
    popoteLocalDataSource: PopoteLocalDataSource,
    private val preferenceMapper: PreferenceMapper,
) : PreferenceRepository {
	private val preferenceDao = popoteLocalDataSource.preferenceDao

	override suspend fun setDisplayType(displayType: PreferenceDomainModel.DisplayType) {
		preferenceMapper.toDataDisplayType(displayType).also { preferenceDisplayType ->
			preferenceDao.deleteByLabel(preferenceDisplayType.label)
			preferenceDao.insertOrReplace(preferenceDisplayType)
		}
	}

	override fun getDisplayType(): Flow<PreferenceDomainModel.DisplayType> = preferenceDao.getPreferenceByLabel(DISPLAY_TYPE)
		.map { it.toInt() }
		.map(preferenceMapper::toDomainDisplayType)

	override suspend fun setTranslationPreferences(
		preferences: PreferenceDomainModel.Translation,
	) {
		preferenceMapper.toDataTranslation(preferences).also { translationPreference ->
			preferenceDao.deleteByLabel(translationPreference.label)
			preferenceDao.insertOrReplace(translationPreference)
		}
	}

	override fun getTranslationPreferences(): Flow<PreferenceDomainModel.Translation> =
		preferenceDao.getPreferenceByLabel(TRANSLATION)
			.map { it.toInt() }
			.map(preferenceMapper::toDomainTranslation)
}
