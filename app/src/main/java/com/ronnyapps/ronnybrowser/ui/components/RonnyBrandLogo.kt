package com.ronnyapps.ronnybrowser.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ronnyapps.ronnybrowser.R

@Composable
fun RonnyBrandBadge(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ronny_logo),
        contentDescription = "Ronny Browser Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
