package com.team23.data

import com.team23.data.datasource.DatabaseDriverFactory
import com.team23.data.repository.TranslationDataRepository
import com.team23.domain.translation.TranslationRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual fun platformModule() = module {
    singleOf(::DatabaseDriverFactory)
    singleOf(::TranslationDataRepository) { bind<TranslationRepository>() }
}
