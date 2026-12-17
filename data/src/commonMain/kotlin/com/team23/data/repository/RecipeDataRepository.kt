package com.team23.data.repository

import com.team23.data.datasource.PopoteLocalDataSource
import com.team23.data.datasource.PopoteWebsiteDataSource
import com.team23.data.mappers.FullRecipeMapper
import com.team23.data.mappers.SourceMapper
import com.team23.data.mappers.SubtitleMapper
import com.team23.data.mappers.SummarizedRecipeMapper
import com.team23.data.models.FullRecipeDataModel
import com.team23.data.models.SummarizedRecipeDataModel
import com.team23.data.parsers.FullRecipeParser
import com.team23.data.parsers.SummarizedRecipeParser
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.recipe.usecase.TEMP_RECIPE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class RecipeDataRepository(
    private val popoteLocalDataSource: PopoteLocalDataSource,
    private val popoteWebsiteDataSource: PopoteWebsiteDataSource,
    private val summarizedRecipeParser: SummarizedRecipeParser,
    private val summarizedRecipeMapper: SummarizedRecipeMapper,
    private val fullRecipeMapper: FullRecipeMapper,
    private val fullRecipeParser: FullRecipeParser,
    private val sourceMapper: SourceMapper,
    private val subtitleMapper: SubtitleMapper,
) : RecipeRepository {
    private val baseRecipeDao = popoteLocalDataSource.baseRecipeDao
    private val favoriteDao = popoteLocalDataSource.favoriteDao
    private val groceryListDao = popoteLocalDataSource.groceryListDao
    private val ingredientDao = popoteLocalDataSource.ingredientDao
    private val instructionDao = popoteLocalDataSource.instructionDao
    private val summarizedRecipeDao = popoteLocalDataSource.summarizedRecipeDao
    private val tagDao = popoteLocalDataSource.tagDao
    private val loadingRecipeIds = MutableStateFlow(emptySet<String>())

    override suspend fun getAllSummarizedRecipes(): List<RecipeDomainModel.Summarized> {
        val summarizedRecipeDataModels = summarizedRecipeDao.getAll()
        val summarizedRecipeDomainModels =
            summarizedRecipeMapper.toSummarizedRecipeDomainModels(summarizedRecipeDataModels)
        return summarizedRecipeDomainModels.map(::enrichWithFavoriteAndGroceryList)
    }

    override suspend fun getCountSummarizedRecipes(): Int = summarizedRecipeDao.getCount().toInt()

    override suspend fun loadAllSummarizedRecipesIfNeeded() {
        if (getCountSummarizedRecipes() == 0) {
            val recipesElements = popoteWebsiteDataSource.getLatestPostsFromHome()
            val recipeDataModels =
                summarizedRecipeParser.toSummarizedRecipeDataModels(recipesElements)
            summarizedRecipeDao.insertAll(*recipeDataModels.toTypedArray())
        }
    }

    override suspend fun loadAllSummarizedRecipes() {
        val recipesElements = popoteWebsiteDataSource.getLatestPostsFromHome()
        val recipeDataModels =
            summarizedRecipeParser.toSummarizedRecipeDataModels(recipesElements)
        val existingRecipes = summarizedRecipeDao.getAll()
        val recipesToAdd = recipeDataModels.filter { recipe -> existingRecipes.none { recipe.href == it.href } }
        summarizedRecipeDao.insertAll(*recipesToAdd.toTypedArray())
    }

    override suspend fun loadFullRecipeByIdFromNeuracrIfNeeded(recipeId: String) {
        // Home prefetch and the detail screen can request the same recipe concurrently.
        while (true) {
            val active = loadingRecipeIds.first { recipeId !in it }
            if (loadingRecipeIds.compareAndSet(active, active + recipeId)) break
        }
        try {
            val cached = baseRecipeDao.findBaseRecipeById(recipeId)
            if (cached?.needsRefresh == false) return

            val recipe = try {
                val rawRecipe = popoteWebsiteDataSource.getRecipeById(recipeId)
                fullRecipeParser.toFullRecipeDataModel(recipeId, rawRecipe)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (cached != null) return
                throw e
            }
            popoteLocalDataSource.transaction {
                if (baseRecipeDao.findBaseRecipeById(recipeId)?.needsRefresh != false) {
                    replaceFullRecipe(recipe)
                }
            }
        } finally {
            loadingRecipeIds.update { it - recipeId }
        }
    }

    override suspend fun getFullRecipeById(recipeId: String): RecipeDomainModel.Full? =
        popoteLocalDataSource.getFullRecipeById(recipeId)?.let { fullRecipe ->
            fullRecipeMapper.toFullRecipeDomainModel(fullRecipe).copy(
                isFavorite = favoriteDao.isStored(recipeId),
                isInGroceryList = groceryListDao.isStored(recipeId),
            )
        }

    override fun getSummarizedRecipesBySearchText(searchText: String): Flow<List<RecipeDomainModel.Summarized>> =
        summarizedRecipeDao.searchBaseRecipeByTitle(searchText)
            .map(summarizedRecipeMapper::toSummarizedRecipeDomainModels)
            .map { it.map(::enrichWithFavoriteAndGroceryList) }

    override suspend fun updateRecipe(recipe: RecipeDomainModel.Full) {
        val fullRecipeDataModel = fullRecipeMapper.toFullRecipeDataModel(recipe)
        popoteLocalDataSource.transaction { replaceFullRecipe(fullRecipeDataModel) }
    }

    override suspend fun saveRecipe(recipeId: String) = popoteLocalDataSource.transaction {
        val recipeToSave =
            setRecipeIdAndIsTemp(popoteLocalDataSource.getFullRecipeById(TEMP_RECIPE_ID), recipeId, false)
                ?: return@transaction

        deleteDataByRecipeId(TEMP_RECIPE_ID)
        baseRecipeDao.deleteByRecipeId(TEMP_RECIPE_ID)

        replaceFullRecipe(recipeToSave)
        summarizedRecipeDao.insertAll(
            SummarizedRecipeDataModel(
                href = recipeToSave.recipe.href,
                imgSrc = recipeToSave.recipe.imgSrc,
                title = recipeToSave.recipe.title,
            )
        )
    }

    override suspend fun setRecipeBackToTemp(recipeId: String) = popoteLocalDataSource.transaction {
        val recipe = setRecipeIdAndIsTemp(popoteLocalDataSource.getFullRecipeById(recipeId), TEMP_RECIPE_ID, true)
            ?: return@transaction
        replaceFullRecipe(recipe)
        summarizedRecipeDao.deleteByRecipeId(recipeId)
    }

    override suspend fun deleteRecipe(recipeId: String) = popoteLocalDataSource.transaction {
        deleteDataByRecipeId(recipeId)
        baseRecipeDao.deleteByRecipeId(recipeId)
        summarizedRecipeDao.deleteByRecipeId(recipeId)
    }

    override suspend fun getAllAuthorsName(): List<String> = baseRecipeDao.getAllSubtitles()
        .map { subtitle -> subtitleMapper.toAuthorDomainModel(subtitle) }
        .distinct()

    private fun replaceFullRecipe(fullRecipeDataModel: FullRecipeDataModel) {
        deleteDataByRecipeId(fullRecipeDataModel.recipe.href)
        baseRecipeDao.insertOrReplace(fullRecipeDataModel.recipe)
        tagDao.insertOrReplace(fullRecipeDataModel.tags)
        ingredientDao.insertOrReplace(fullRecipeDataModel.ingredients)
        instructionDao.insertOrReplace(fullRecipeDataModel.instructions)
    }

    private fun deleteDataByRecipeId(recipeId: String) {
        tagDao.deleteAllByRecipeId(recipeId)
        ingredientDao.deleteAllByRecipeId(recipeId)
        instructionDao.deleteAllByRecipeId(recipeId)
    }

    private fun enrichWithFavoriteAndGroceryList(recipe: RecipeDomainModel.Summarized) =
        recipe.copy(
            isFavorite = favoriteDao.isStored(recipe.id),
            isInGroceryList = groceryListDao.isStored(recipe.id),
            source = sourceMapper.toDomainSource(
                baseRecipe = baseRecipeDao.findBaseRecipeById(
                    recipe.id
                )
            ),
        )

    private fun setRecipeIdAndIsTemp(
        fullRecipe: FullRecipeDataModel?,
        recipeId: String,
        isTemporary: Boolean
    ) =
        fullRecipe?.copy(
            recipe = fullRecipe.recipe.copy(
                href = recipeId,
                isTemporary = isTemporary,
            ),
            tags = fullRecipe.tags.map { it.copy(recipeId = recipeId) },
            ingredients = fullRecipe.ingredients.map { it.copy(recipeId = recipeId) },
            instructions = fullRecipe.instructions.map { it.copy(recipeId = recipeId) },
        )
}
