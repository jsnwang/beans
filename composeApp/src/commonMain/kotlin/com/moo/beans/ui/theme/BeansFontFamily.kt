package com.moo.beans.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import beans.composeapp.generated.resources.Res
import beans.composeapp.generated.resources.figtree_black
import beans.composeapp.generated.resources.figtree_bold
import beans.composeapp.generated.resources.figtree_extrabold
import beans.composeapp.generated.resources.figtree_medium
import beans.composeapp.generated.resources.figtree_regular
import beans.composeapp.generated.resources.figtree_semibold
import org.jetbrains.compose.resources.Font

/**
 * Figtree — a clean, geometric sans-serif with friendly rounded terminals.
 * It provides the same warmth as Nunito/Rubik but with much better horizontal balance
 * and weight distribution, especially in bold weights.
 */
@Composable
fun beansFontFamily(): FontFamily = FontFamily(
    Font(Res.font.figtree_regular, weight = FontWeight.Normal),
    Font(Res.font.figtree_medium, weight = FontWeight.Medium),
    Font(Res.font.figtree_semibold, weight = FontWeight.SemiBold),
    Font(Res.font.figtree_bold, weight = FontWeight.Bold),
    Font(Res.font.figtree_extrabold, weight = FontWeight.ExtraBold),
    Font(Res.font.figtree_black, weight = FontWeight.Black),
)
