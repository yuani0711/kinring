package org.yuani.kinring.platform

import androidx.compose.runtime.Composable

@Composable
actual fun rememberFileAccess(services: PlatformServices): FileAccess? = services.files
