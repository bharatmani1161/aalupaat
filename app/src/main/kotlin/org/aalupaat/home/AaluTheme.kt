package org.aalupaat.home

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal object LayoutTokens {
    val page = 16.dp
    val gap = 12.dp
    val touch = 48.dp
    val panel = RoundedCornerShape(16.dp)
    val maxContent = 720.dp
}

@Composable
internal fun AaluTheme(dark:Boolean, content:@Composable ()->Unit) {
        val colors=if(dark) darkColorScheme(primary=Color(0xFFB7D5A7),onPrimary=Color(0xFF20371B),surface=Color(0xFF151B16),background=Color(0xFF151B16),surfaceContainer=Color(0xFF242D25),onSurface=Color(0xFFF0F3EB)) else lightColorScheme(primary=Color(0xFF365D35),onPrimary=Color.White,surface=Color(0xFFF8F8F2),background=Color(0xFFF8F8F2),surfaceContainer=Color(0xFFE9EDE3),onSurface=Color(0xFF20271F))
    MaterialTheme(colorScheme=colors,content=content)
}
