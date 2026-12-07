package ru.uk01.studycards.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

@Composable
internal fun StudyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val input = remember { MutableInteractionSource() }
    Button(
        onClick = onClick, modifier = modifier.studyPress(input.collectIsPressedAsState().value),
        enabled = enabled, shape = shape, colors = colors, contentPadding = contentPadding,
        interactionSource = input, content = content
    )
}

@Composable
internal fun StudyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val input = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick, modifier = modifier.studyPress(input.collectIsPressedAsState().value),
        enabled = enabled, contentPadding = contentPadding, interactionSource = input, content = content
    )
}
