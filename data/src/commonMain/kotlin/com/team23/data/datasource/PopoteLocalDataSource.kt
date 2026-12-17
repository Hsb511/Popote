package com.team23.data.datasource

import com.team23.data.dao.FavoriteDao
import com.team23.data.dao.GroceryListDao
import com.team23.data.dao.IngredientDao
import com.team23.data.dao.InstructionDao
import com.team23.data.dao.PreferenceDao
import com.team23.data.dao.BaseRecipeDao
import com.team23.data.dao.SummarizedRecipeDao
import com.team23.data.dao.TagDao
import com.team23.data.dao.UserDao
import com.team23.data.models.FullRecipeDataModel
import data.AppDatabase


internal class PopoteLocalDataSource(private val database: AppDatabase) {
    private val dbQueries = database.appDatabaseQueries

    fun <T> transaction(block: () -> T): T = database.transactionWithResult { block() }

    internal val favoriteDao = FavoriteDao(dbQueries)
    internal val groceryListDao = GroceryListDao(dbQueries)
    internal val ingredientDao = IngredientDao(dbQueries)
    internal val instructionDao = InstructionDao(dbQueries)
    internal val preferenceDao = PreferenceDao(dbQueries)
    internal val baseRecipeDao = BaseRecipeDao(dbQueries)
    internal val summarizedRecipeDao = SummarizedRecipeDao(dbQueries)
    internal val tagDao = TagDao(dbQueries)
    internal val userDao = UserDao(dbQueries)

    fun getFullRecipeById(recipeId: String): FullRecipeDataModel? = transaction {
        baseRecipeDao.findBaseRecipeById(recipeId)?.let { baseRecipe ->
            FullRecipeDataModel(
                recipe = baseRecipe,
                tags = tagDao.getTagsByRecipeId(recipeId),
                ingredients = ingredientDao.getAllByRecipeId(recipeId),
                instructions = instructionDao.getAllByRecipeId(recipeId),
            )
        }
    }
}
