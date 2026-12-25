package com.team23.view.widget.recipe

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.team23.neuracrsrecipes.model.action.RecipeAction
import com.team23.neuracrsrecipes.model.uimodel.IngredientsUiModel
import com.team23.neuracrsrecipes.model.uimodel.InstructionsUiModel
import com.team23.neuracrsrecipes.model.uimodel.RecipeUiModel
import com.team23.view.Res
import com.team23.view.ds.button.ButtonGroceryList
import com.team23.view.ds.button.ButtonLike
import com.team23.view.ds.button.ButtonLocalPhone
import com.team23.view.ds.image.PopoteImage
import com.team23.view.extension.getCurrentScreenWidth
import com.team23.view.extension.getImageMaxHeight
import com.team23.view.extension.getTopScreenHeight
import com.team23.view.extension.horizontalGutterPadding
import com.team23.view.extension.topScreenHeight
import com.team23.view.mapper.FavoriteUiMapper
import com.team23.view.mapper.GroceryListUiMapper
import com.team23.view.mapper.LocalPhoneUiMapper
import com.team23.view.recipe_ingredients_title
import com.team23.view.recipe_instructions_title
import com.team23.view.recipe_written_by
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecipeContentData(
    recipeUiModel: RecipeUiModel,
    currentServingsAmount: String,
    scrollState: ScrollState,
    heightToBeFaded: MutableState<Float>,
    modifier: Modifier = Modifier,
    onTagClicked: (String) -> Unit,
    onUpdateLocalRecipe: () -> Unit,
    onDeleteLocalRecipe: () -> Unit,
    onAction: (RecipeAction) -> Unit = {},
) {
    Scaffold(
        floatingActionButton = {
            if (recipeUiModel.isLocallySaved) {
                RecipeModifyButton(onUpdateLocalRecipe, onDeleteLocalRecipe)
            }
        }
    ) { padding ->
        val density = LocalDensity.current
        val horizontalPadding = horizontalGutterPadding.value
        val imageHeight = getCurrentScreenWidth() * 3f / 4 - 64.dp
        var yPositionImage by remember { mutableStateOf(541f) }
        var yPositionBottomIngredients by remember { mutableStateOf(1375f) }
        var yPositionTopInstructions by remember { mutableStateOf(1557f) }
        val coeff = (1 - yPositionImage / (4 * horizontalPadding)).coerceIn(0f, 1f)
        val spaceToAddInPx = with(LocalDensity.current) { horizontalPadding.dp.toPx() } * 2
        val headerIngredientFraction =
            (yPositionBottomIngredients / (yPositionBottomIngredients - yPositionTopInstructions)).coerceIn(0f, 1f)

        val onFavoriteClick = { recipe: RecipeUiModel -> onAction(RecipeAction.ToggleFavorite(recipe)) }
        val onLocalPhoneClick = { onAction(RecipeAction.ShowLocalPhoneMessage) }
        val onGroceryListClick = { recipe: RecipeUiModel -> onAction(RecipeAction.ToggleGroceryList(recipe)) }

        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(padding)
                    .padding(horizontal = horizontalPadding.dp, vertical = 16.dp)
                    .background(color = MaterialTheme.colorScheme.background)
            ) {
                Spacer(modifier = Modifier.topScreenHeight())
                Text(
                    text = recipeUiModel.title,
                    style = MaterialTheme.typography.displaySmall,
                )
                HorizontalDivider(modifier = Modifier
                    .padding(top = 8.dp)
                    .onGloballyPositioned { layoutCoordinates ->
                        heightToBeFaded.value = layoutCoordinates.positionInRoot().y
                    }
                )
                RecipeDescription(
                    recipeUiModel = recipeUiModel,
                    toggleTranslation = { isActive -> onAction(RecipeAction.ToggleTranslation(isActive)) },
                )

                RecipeTagsSection(
                    tags = recipeUiModel.tags,
                    onTagClicked = onTagClicked,
                )
                RecipeImage(
                    recipeUiModel = recipeUiModel,
                    onFavoriteClick = onFavoriteClick,
                    onLocalPhoneClick = onLocalPhoneClick,
                    onGroceryListClick = onGroceryListClick,
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth()
                        .onGloballyPositioned { layoutCoordinates ->
                            yPositionImage = layoutCoordinates.positionInRoot().y
                        }
                        .graphicsLayer {
                            scaleX = (size.width + spaceToAddInPx * coeff) / size.width
                            scaleY = (size.height + spaceToAddInPx * coeff) / size.height
                            translationY = -with(density) { horizontalPadding.dp.toPx() } * coeff
                        }
                )

                Text(
                    text = stringResource(Res.string.recipe_ingredients_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
                RecipeIngredientsWidget(
                    ingredientsUiModel = IngredientsUiModel.FromRecipeScreen(
                        ingredients = recipeUiModel.ingredients,
                        currentServingsAmount = currentServingsAmount,
                        onValueChanged = { newValue -> onAction(RecipeAction.UpdateServingsAmount(newValue)) },
                        onAddOneServing = { onAction(RecipeAction.AddOneServing) },
                        onSubtractOneServing = { onAction(RecipeAction.SubtractOneServing) },
                    ),
                    modifier = Modifier.onGloballyPositioned { layoutCoordinates ->
                        yPositionBottomIngredients = layoutCoordinates.positionInRoot().y +
                            layoutCoordinates.size.height -
                            with(density) { (imageHeight + 24.dp).toPx() }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                Text(
                    text = recipeUiModel.description,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(Res.string.recipe_instructions_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 8.dp)
                        .onGloballyPositioned { layoutCoordinates ->
                            yPositionTopInstructions = layoutCoordinates.positionInRoot().y -
                                with(density) { (imageHeight + 24.dp).toPx() }
                        }
                )
                RecipeInstructionsWidget(
                    instructions = InstructionsUiModel.FromRecipeScreen(recipeUiModel.instructions),
                )
                Text(
                    text = recipeUiModel.conclusion,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Box {
                if (yPositionImage <= 0f) {
                    RecipeImage(
                        recipeUiModel = recipeUiModel,
                        onFavoriteClick = onFavoriteClick,
                        onLocalPhoneClick = onLocalPhoneClick,
                        onGroceryListClick = onGroceryListClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                            .blur(
                                radius = 8.dp * headerIngredientFraction,
                                edgeTreatment = BlurredEdgeTreatment(RoundedCornerShape(16.dp))
                            )
                            .padding(horizontal = horizontalPadding.dp)
                            .graphicsLayer {
                                scaleX = (size.width + spaceToAddInPx) / size.width
                                scaleY = (size.height + spaceToAddInPx) / size.height
                                translationY =
                                    -with(density) { horizontalPadding.dp.toPx() } * coeff
                            }
                    )
                }
                if (yPositionBottomIngredients <= 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(imageHeight + 16.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = headerIngredientFraction * 0.5f),
                                shape = RoundedCornerShape(16.dp),
                            )
                    )
                    RecipeIngredientsColumn(
                        ingredientsUiModel = IngredientsUiModel.FromRecipeScreen(
                            ingredients = recipeUiModel.ingredients,
                            currentServingsAmount = currentServingsAmount,
                            onValueChanged = { },
                            onAddOneServing = { },
                            onSubtractOneServing = { },
                        ),
                        modifier = Modifier
                            .padding(top = getTopScreenHeight(additionalHeight = 28.dp))
                            .height(imageHeight - getTopScreenHeight(additionalHeight = 12.dp))
                            .alpha(headerIngredientFraction)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeDescription(
    recipeUiModel: RecipeUiModel,
    toggleTranslation: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.height(24.dp)
    ) {
        Text(
            text = with(recipeUiModel) { "$date - ${stringResource(Res.string.recipe_written_by)} $author" },
            style = MaterialTheme.typography.labelLarge,
        )

        Spacer(modifier = Modifier.weight(1f))

        if (recipeUiModel.isTranslated) {
            RecipeTranslateButton(
                isActive = recipeUiModel.isTranslationActive,
                recipeLanguage = recipeUiModel.languageDisplayName,
                toggleTranslation = toggleTranslation,
                modifier = Modifier.offset(x = 8.dp)
            )
        }
    }
}

@Composable
private fun RecipeImage(
    recipeUiModel: RecipeUiModel,
    onFavoriteClick: (RecipeUiModel) -> Unit,
    onGroceryListClick: (RecipeUiModel) -> Unit,
    onLocalPhoneClick: () -> Unit,
    modifier: Modifier,
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier,
    ) {
        Box {
            PopoteImage(
                neuracrImageProperty = recipeUiModel.image,
                maxImageHeight = getImageMaxHeight(),
            )
            if (recipeUiModel.isLocallySaved) {
                ButtonLocalPhone(
                    localPhone = LocalPhoneUiMapper().toLocalPhoneProperty(),
                    onClick = onLocalPhoneClick,
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
            Column(
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                val groceryListUiMapper = remember { GroceryListUiMapper() }
                ButtonGroceryList(
                    iconProperty = groceryListUiMapper.toGroceryListIconProperty(recipeUiModel.isInGroceryList),
                    onGroceryListClick = { onGroceryListClick(recipeUiModel) },
                    modifier = Modifier.offset(y = 12.dp)
                )
                val favoriteUiMapper = remember { FavoriteUiMapper() }
                ButtonLike(
                    iconProperty = favoriteUiMapper.toFavoriteIconProperty(recipeUiModel.isFavorite),
                    onFavoriteClick = { onFavoriteClick(recipeUiModel) },
                )
            }

        }
    }
}
