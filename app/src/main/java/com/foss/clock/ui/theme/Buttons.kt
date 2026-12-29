package com.foss.clock.ui.theme

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Shared semantic button color tokens so Material buttons and frosted-glass
 * pill controls follow one consistent visual hierarchy across Falarmy:
 * - Primary: theme accent for main forward / resume actions.
 * - Secondary: neutral surface for safe / reversible actions (e.g., Pause, Stop preview).
 * - Destructive tonal: muted error container for cancel / delete entry points and warnings.
 * - Destructive solid: reserved exclusively for final irreversible confirmation dialogs.
 */
object FalarmyButtons {

    @Composable
    fun primaryColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    )

    @Composable
    fun secondaryColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    @Composable
    fun destructiveTonalColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    )

    @Composable
    fun destructiveSolidColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError
    )

    @Composable
    fun destructiveTextColors(): ButtonColors = ButtonDefaults.textButtonColors(
        contentColor = MaterialTheme.colorScheme.error
    )

    @Composable
    fun destructiveTonalTint(): Color = MaterialTheme.colorScheme.errorContainer

    @Composable
    fun destructiveTonalContent(): Color = MaterialTheme.colorScheme.onErrorContainer
}
