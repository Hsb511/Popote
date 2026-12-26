package com.team23.neuracrsrecipes.model.property

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import com.team23.neuracrsrecipes.model.action.CellAction

@Immutable
data class CellProperty(
	val id: String,
	val displayType: DisplayType,
	val imageProperty: ImageProperty,
	val title: String,
	val cuisineFlag: FlagProperty? = null,
	val languageFlag: FlagProperty,
	val showLanguageFlag: Boolean = true,
	val isTranslated: Boolean = false,
	val translation: Translation,
	val isLocallySaved: Boolean,
	val localPhone: LocalPhone,
	val favorite: Favorite,
	val groceryList: GroceryList,
	val maxHeight: Dp? = null,
) {

	@Immutable
	data class LocalPhone(
		val iconProperty: IconProperty,
		val action: CellAction = CellAction.LocalPhoneClick,
	)

	@Immutable
	data class Favorite(
		val iconProperty: IconProperty.Vector,
		val action: CellAction = CellAction.FavoriteClick,
	)

	@Immutable
	data class GroceryList(
		val iconProperty: IconProperty.Resource,
		val action: CellAction = CellAction.GroceryListClick,
	)

	@Immutable
	data class Translation(
		val iconProperty: IconProperty.Resource,
		val action: CellAction = CellAction.LocalPhoneClick, // TODO CHANGE THIS
	)
}
