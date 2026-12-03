package org.yuani.kinring.platform

import androidx.compose.runtime.Composable

/**
 * This platform's file dialogs, remembered for the composition.
 *
 * A composable rather than part of [PlatformServices] because Android's
 * system picker answers through an activity result, and the launchers for
 * it have to be registered from the composition. Elsewhere it is simply
 * [PlatformServices.files].
 */
@Composable
expect fun rememberFileAccess(services: PlatformServices): FileAccess?
