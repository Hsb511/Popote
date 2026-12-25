package com.team23.view.widget.recipe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.team23.view.Res
import com.team23.view.ds.button.ButtonTextDialog
import com.team23.view.ic_translate
import com.team23.view.recipe_translate_button_content_description
import com.team23.view.recipe_translate_dialog_active_body
import com.team23.view.recipe_translate_dialog_cancel
import com.team23.view.recipe_translate_dialog_confirm
import com.team23.view.recipe_translate_dialog_inactive_body
import com.team23.view.recipe_translate_dialog_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RecipeTranslateButton(
    isActive: Boolean,
    recipeLanguage: String,
    modifier: Modifier = Modifier,
    toggleTranslation: (Boolean) -> Unit = {},
) {

    var isDialogVisible by remember { mutableStateOf(false) }

    IconButton(
        onClick = { isDialogVisible = true },
        modifier = modifier,
    ) {
        Box {
            Icon(
                painter = painterResource(Res.drawable.ic_translate),
                contentDescription = stringResource(Res.string.recipe_translate_button_content_description),
            )
            if (!isActive) {
                InactiveCrossLine()
            }
        }
    }

    if (isDialogVisible) {
        TranslateDialog(
            isActive = isActive,
            originalLanguage = recipeLanguage,
            onDismiss = { isDialogVisible = false },
            onConfirm = { toggleTranslation(isActive) },
        )
    }
}

@Composable
private fun TranslateDialog(
    isActive: Boolean,
    originalLanguage: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(resource = Res.string.recipe_translate_dialog_title),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = stringResource(resource = if (isActive) Res.string.recipe_translate_dialog_active_body else Res.string.recipe_translate_dialog_inactive_body, originalLanguage),
                textAlign = TextAlign.Justify,
            )
        },
        confirmButton = {
            ButtonTextDialog(
                text = stringResource(Res.string.recipe_translate_dialog_confirm),
                onClick = {
                    onConfirm()
                    onDismiss()
                },
            )
        },
        dismissButton = {
            ButtonTextDialog(
                text = stringResource(Res.string.recipe_translate_dialog_cancel),
                onClick = onDismiss,
            )
        }
    )
}

@Composable
private fun InactiveCrossLine() {
    val contentColor = LocalContentColor.current
    val backgroundColor = MaterialTheme.colorScheme.background
    Canvas(modifier = Modifier.size(24.dp)) {
        val thickness = 2.dp.toPx()
        drawLine(
            color = contentColor,
            start = Offset.Zero,
            end = Offset(size.width, size.height),
            strokeWidth = thickness
        )
        drawLine(
            color = backgroundColor,
            start = Offset(x = thickness, y = 0f),
            end = Offset(size.width, size.height - thickness),
            strokeWidth = thickness
        )
    }
}
