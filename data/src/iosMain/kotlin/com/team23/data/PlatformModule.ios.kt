package com.team23.data

import com.team23.data.datasource.DatabaseDriverFactory
import com.team23.domain.preference.model.SupportedLocale
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.translation.TranslationRepository
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module


actual fun platformModule() = module {
    singleOf(::DatabaseDriverFactory)
    factory<HttpClientEngine> { Darwin.create() }
    // The iOS app has no native translation SDK configured.
    single<TranslationRepository> {
        object : TranslationRepository {
            override suspend fun translate(fullRecipe: RecipeDomainModel.Full, locale: SupportedLocale) = fullRecipe
        }
    }
}
