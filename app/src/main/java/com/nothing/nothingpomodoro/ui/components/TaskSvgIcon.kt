package com.nothing.nothingpomodoro.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.request.ImageRequest

@Composable
fun TaskSvgIcon(
    svgData: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    imageLoader: ImageLoader?
) {
    if (svgData.isNullOrBlank() || imageLoader == null) return
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(Uri.parse(svgData))
            .crossfade(true)
            .build(),
        contentDescription = null,
        imageLoader = imageLoader,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(Color.White)
    )
}
