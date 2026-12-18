package com.toolbox.app.tools

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

data class ToolDescriptor(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any,
)
