package com.team23.view.navigation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.team23.neuracrsrecipes.model.action.FavoriteAction
import com.team23.neuracrsrecipes.model.event.FavoriteUiEvent
import com.team23.neuracrsrecipes.model.event.GroceryUiEvent
import com.team23.neuracrsrecipes.model.uistate.FavoriteUiState
import com.team23.neuracrsrecipes.viewmodel.FavoriteViewModel
import com.team23.view.LocalTitle
import com.team23.view.Res
import com.team23.view.ds.dialog.SimpleAlertDialog
import com.team23.view.favorite_delete_all_dialog_description
import com.team23.view.favorite_delete_all_dialog_title
import com.team23.view.navigation.AppNavigator
import com.team23.view.widget.favorite.FavoriteDataEmptyScreen
import com.team23.view.widget.favorite.FavoriteDataScreen
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject

internal data object FavoriteScreen : Screen {

    @Composable
    override fun Content() {
        val viewModel = koinInject<FavoriteViewModel>()
        val appNavigator = koinInject<AppNavigator>()
        val navigator = LocalNavigator.currentOrThrow
        val openDialog = remember { mutableStateOf(false) }

        LocalTitle.current.value = null

        FavoriteScreen(
            favoriteUiState = viewModel.uiState.collectAsState().value,
            onAction = viewModel::onAction,
        )

        SimpleAlertDialog(
            title = Res.string.favorite_delete_all_dialog_title,
            description = Res.string.favorite_delete_all_dialog_description,
            isVisible = openDialog,
            confirmButtonClick = { viewModel.onAction(FavoriteAction.RemoveAllConfirm) },
        )

        LaunchedEffect(true) {
            viewModel.uiEvent.collectLatest { event ->
                when(event) {
                    is FavoriteUiEvent.OpenRecipeDetail -> appNavigator.navigateToRecipe(navigator, event.recipeId)
                    is FavoriteUiEvent.OpenRemoveAllDialog -> openDialog.value = true
                }
            }
        }
    }
}

@Composable
fun FavoriteScreen(
    favoriteUiState: FavoriteUiState,
    modifier: Modifier = Modifier,
    onAction: (FavoriteAction) -> Unit = {},
) {
    when (favoriteUiState) {
        is FavoriteUiState.Data.WithFavorites -> FavoriteDataScreen(
            state = favoriteUiState,
            onAction = onAction,
            modifier = modifier,
        )

        is FavoriteUiState.Data.Empty -> FavoriteDataEmptyScreen(modifier = modifier)
        is FavoriteUiState.Loading -> {}
    }
}
