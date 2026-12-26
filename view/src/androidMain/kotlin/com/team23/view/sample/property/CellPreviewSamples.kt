package com.team23.view.sample.property

import com.team23.neuracrsrecipes.model.property.CellProperty
import com.team23.neuracrsrecipes.model.property.ColorProperty
import com.team23.neuracrsrecipes.model.property.DisplayType
import com.team23.neuracrsrecipes.model.property.FlagProperty
import com.team23.neuracrsrecipes.model.property.IconProperty
import com.team23.view.Res
import com.team23.view.ic_translate

fun getCellPropertySample(displayType: DisplayType = DisplayType.BigCard) = CellProperty(
	id = "",
	displayType = displayType,
	title = "bretzels",
	imageProperty = resourceImagePreviewSample,
	cuisineFlag = FlagProperty.NORMAN,
	languageFlag = FlagProperty.FRENCH,
	isTranslated = false,
	translation = CellProperty.Translation(
		iconProperty = IconProperty.Resource(
			drawableResource = Res.drawable.ic_translate,
			tint = ColorProperty.DefaultIcon,
		),
	),
	isLocallySaved = true,
	localPhone = CellProperty.LocalPhone(favoriteButtonLikedPreviewSample),
	favorite = CellProperty.Favorite(favoriteButtonPreviewSample),
	groceryList = CellProperty.GroceryList(groceryListCheckedButtonPreviewSample)
)
