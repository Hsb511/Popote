package com.team23.view.mapper

import androidx.compose.ui.unit.Dp
import com.team23.neuracrsrecipes.model.action.CellAction
import com.team23.neuracrsrecipes.model.property.CellProperty
import com.team23.neuracrsrecipes.model.property.ColorProperty
import com.team23.neuracrsrecipes.model.property.DisplayType
import com.team23.neuracrsrecipes.model.property.IconProperty
import com.team23.neuracrsrecipes.model.uimodel.SummarizedRecipeUiModel
import com.team23.view.Res
import com.team23.view.ic_local_smartphone
import com.team23.view.ic_translate
import com.team23.view.locally_saved_button_content_description
import com.team23.view.recipe_translate_button_content_description

class RecipeUiMapper {
    private val localPhoneUiMapper = LocalPhoneUiMapper()
    private val favoriteUiMapper = FavoriteUiMapper()
    private val groceryListUiMapper = GroceryListUiMapper()

    fun toCellProperty(
        recipe: SummarizedRecipeUiModel,
        displayType: DisplayType,
        maxHeight: Dp? = null,
    ): CellProperty = CellProperty(
        id = recipe.id,
        displayType = displayType,
        imageProperty = recipe.imageProperty,
        title = recipe.title,
        cuisineFlag = recipe.cuisineFlag,
        languageFlag = recipe.languageFlag,
        showLanguageFlag = recipe.showLanguageFlag,
        isTranslated = recipe.isTranslated,
        translation = createTranslationIcon(),
        isLocallySaved = recipe.isLocallySaved,
        localPhone = localPhoneUiMapper.toLocalPhoneProperty(),
        favorite = CellProperty.Favorite(
            iconProperty = favoriteUiMapper.toFavoriteIconProperty(recipe.isFavorite),
        ),
        groceryList = CellProperty.GroceryList(
            iconProperty = groceryListUiMapper.toGroceryListIconProperty(recipe.isInGroceryList),
        ),
        maxHeight = maxHeight,
    )

    private fun createTranslationIcon() = CellProperty.Translation(
        iconProperty = IconProperty.Resource(
            drawableResource = Res.drawable.ic_translate,
            contentDescription = Res.string.recipe_translate_button_content_description,
            tint = ColorProperty.DefaultIcon,
        ),
    )
}
