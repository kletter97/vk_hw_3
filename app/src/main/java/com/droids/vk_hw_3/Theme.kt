package com.droids.vk_hw_3

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import com.droids.vk_hw_3.ui.Inter
import com.droids.vk_hw_3.ui.dimen

internal val inter = Inter

internal val ink @Composable get() = colorResource(R.color.fg_main)
internal val paper @Composable get() = colorResource(R.color.bg_main)
internal val gray @Composable get() = colorResource(R.color.bg_tertiary)
internal val fieldOutline @Composable get() = colorResource(R.color.fg_secondary)
internal val negative @Composable get() = colorResource(R.color.fg_negative)
internal val errorBackground @Composable get() = colorResource(R.color.bg_negative)
internal val errorHint @Composable get() = colorResource(R.color.fg_positive)
internal val toolbarBackground @Composable get() = colorResource(R.color.bg_secondary)

internal val controlSize @Composable get() = dimen(R.dimen.button)
internal val barHeight @Composable get() = dimen(R.dimen.floating)
internal val gridCellWidth @Composable get() = dimen(R.dimen.grid_cell_min)
internal val buttonRadius @Composable get() = dimen(R.dimen.corner_button)
internal val innerRadius @Composable get() = dimen(R.dimen.corner_slide)
internal val cardRadius @Composable get() = dimen(R.dimen.corner_panel)
internal val smallGap @Composable get() = dimen(R.dimen.s8)
internal val screenPadding @Composable get() = dimen(R.dimen.space_m)
internal val sectionGap @Composable get() = dimen(R.dimen.space_l)
internal val sheetGap @Composable get() = dimen(R.dimen.s48)

internal val kitButton @Composable get() = RoundedCornerShape(buttonRadius)
internal val round @Composable get() = RoundedCornerShape(cardRadius)
internal val captionSize @Composable get() = MaterialTheme.typography.labelSmall.fontSize
internal val captionLineHeight @Composable get() = MaterialTheme.typography.labelSmall.lineHeight
