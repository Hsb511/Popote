package com.team23.domain.favorite.usecase

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.tag.repository.TagRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transformLatest

class GetAllFavoritesUseCase(
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val tagRepository: TagRepository,
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun invoke(): Flow<List<RecipeDomainModel.Summarized>> = combine(
        favoriteRepository.getAllFavorites(),
        groceryListRepository.getGroceryListRecipeIds(),
    ) { favoriteRecipes, groceryListRecipeIds ->
            favoriteRecipes
                .sortedBy { it.title }
                .map { recipe ->
                    val isInGroceryList = groceryListRecipeIds.contains(recipe.id)
                    recipe.copy(isInGroceryList = isInGroceryList)
                }
    }.transformLatest { favoriteRecipes ->
            emit(favoriteRecipes)

            val enrichedRecipes = favoriteRecipes.map { recipe ->
                val cuisineRegion = tagRepository.getCuisineRegion(recipe.id)
                recipe.copy(cuisineRegion = cuisineRegion)
            }

            emit(enrichedRecipes)
        }
}
