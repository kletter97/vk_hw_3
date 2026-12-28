package ru.slidebook

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

val ink = Color.Black
val paper = Color.White
val gray = Color(0xffeaeaea)
val charis=FontFamily(Font(R.font.charis,FontWeight.Bold))
val inter=FontFamily(Font(R.font.inter))
val mono=FontFamily(Font(R.font.mono),Font(R.font.mono_italic,style=FontStyle.Italic))
val fieldOutline = Color(0xff7b7b7b)
val negative = Color(0xffc01d1d)
val errorBackground = Color(0xfffff6f6)
val errorHint = Color(0xffe58b8b)
val toolbarBackground = Color(0xffcfcfcf)
val markdownHeading = Color(0xff000080)
val markdownLink = Color.Blue
val markdownSeparator = Color(0xff6e6e6e)
val markdownAccent = Color(0xffff7800)

val controlSize = 36.dp
val barHeight = 44.dp
val gridCellWidth = 156.dp
val buttonRadius = 14.dp
val innerRadius = 6.dp
val cardRadius = 18.dp
val kitButton = RoundedCornerShape(buttonRadius)
val round = RoundedCornerShape(cardRadius)
val smallGap = 8.dp
val screenPadding = 16.dp
val sectionGap = 24.dp
val sheetGap = 48.dp
val titleSize = 28.sp
val titleLineHeight = 36.sp
val labelSize = 14.sp
val captionSize = 10.sp
val captionLineHeight = 12.sp

@Composable
fun SlidebookTheme(content: @Composable () -> Unit) {
    val base=Typography()
    MaterialTheme(typography=Typography(
        bodyLarge=base.bodyLarge.copy(fontFamily=inter,letterSpacing=0.sp),
        bodyMedium=base.bodyMedium.copy(fontFamily=inter,letterSpacing=0.sp),
        labelLarge=base.labelLarge.copy(fontFamily=charis,fontWeight=FontWeight.Bold,letterSpacing=0.sp)
    ),colorScheme=lightColorScheme(primary=ink,onPrimary=paper,outline=fieldOutline,
        error=negative,onSurfaceVariant=ink,surfaceVariant=gray,secondaryContainer=gray,
        surface=paper,background=paper,onSurface=ink)) {
        content()
    }
}
