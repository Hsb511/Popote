package com.team23.view.widget.home

import androidx.compose.runtime.Composable
import io.kamel.core.config.KamelConfig
import io.kamel.image.config.LocalKamelConfig

@Composable
internal actual fun rememberPromotedImageConfig(): KamelConfig = LocalKamelConfig.current
