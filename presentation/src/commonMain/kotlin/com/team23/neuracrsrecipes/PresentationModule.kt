package com.team23.neuracrsrecipes

import com.team23.neuracrsrecipes.mapper.DateUiMapper
import com.team23.neuracrsrecipes.mapper.DisplayTypeUiMapper
import com.team23.neuracrsrecipes.mapper.ImageUiMapper
import com.team23.neuracrsrecipes.mapper.IngredientUiMapper
import com.team23.neuracrsrecipes.mapper.InstructionUiMapper
import com.team23.neuracrsrecipes.mapper.PromotedLaneUiMapper
import com.team23.neuracrsrecipes.mapper.RecipeUiMapper
import com.team23.neuracrsrecipes.mapper.SummarizedRecipeUiMapper
import com.team23.neuracrsrecipes.mapper.TagUiMapper
import com.team23.neuracrsrecipes.mapper.TranslationPreferencesUiMapper
import com.team23.neuracrsrecipes.mapper.GroceryListUiMapper
import com.team23.neuracrsrecipes.viewmodel.AddViewModel
import com.team23.neuracrsrecipes.viewmodel.FavoriteViewModel
import com.team23.neuracrsrecipes.viewmodel.HomeViewModel
import com.team23.neuracrsrecipes.viewmodel.RecipeViewModel
import com.team23.neuracrsrecipes.viewmodel.SearchViewModel
import com.team23.neuracrsrecipes.viewmodel.PreferencesViewModel
import com.team23.neuracrsrecipes.viewmodel.GroceryListViewModel
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.plus
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val presentationModule = module {
    includes(platformModule())

    // Coroutine scope
    factory { MainScope() + CoroutineName("user") }

    // Mapper
    factoryOf(::DateUiMapper)
    factoryOf(::DisplayTypeUiMapper)
    factoryOf(::ImageUiMapper)
    factoryOf(::IngredientUiMapper)
    factoryOf(::InstructionUiMapper)
    factoryOf(::RecipeUiMapper)
    factoryOf(::SummarizedRecipeUiMapper)
    factoryOf(::TagUiMapper)
    factoryOf(::PromotedLaneUiMapper)
    factoryOf(::GroceryListUiMapper)
    factoryOf(::TranslationPreferencesUiMapper)

    // View model
    factoryOf(::AddViewModel)
    factoryOf(::FavoriteViewModel)
    singleOf(::HomeViewModel)
    factoryOf(::RecipeViewModel)
    factoryOf(::SearchViewModel)
    factoryOf(::PreferencesViewModel)
    factoryOf(::GroceryListViewModel)
}

internal expect fun platformModule(): Module
