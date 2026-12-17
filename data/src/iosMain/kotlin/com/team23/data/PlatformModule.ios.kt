package com.team23.data

import com.team23.data.datasource.DatabaseDriverFactory
import com.team23.data.repository.MlKitTranslationEngine
import com.team23.data.translation.TranslationEngine
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module


actual fun platformModule() = module {
    singleOf(::DatabaseDriverFactory)
    singleOf(::MlKitTranslationEngine) { bind<TranslationEngine>() }
    factory<HttpClientEngine> { Darwin.create() }
}
