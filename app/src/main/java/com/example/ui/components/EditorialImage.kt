package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R

fun resolveLocalDrawableRes(imageKey: String): Int? = when (imageKey.trim()) {
    "drawable:img_hero_editorial" -> R.drawable.img_hero_editorial
    "drawable:img_collection_women" -> R.drawable.img_collection_women
    "drawable:img_collection_men" -> R.drawable.img_collection_men
    "drawable:img_collection_accessories" -> R.drawable.img_collection_accessories
    "drawable:ic_maison_noir_mark" -> R.drawable.ic_maison_noir_mark
    "drawable:img_demo_emerald_hoodie" -> R.drawable.img_demo_emerald_hoodie
    "drawable:img_demo_fearless_hoodie" -> R.drawable.img_demo_fearless_hoodie
    "drawable:img_demo_destiny_sweatshirt" -> R.drawable.img_demo_destiny_sweatshirt
    "drawable:img_demo_quarterzip_sweatshirt" -> R.drawable.img_demo_quarterzip_sweatshirt
    else -> null
}

@Composable
fun EditorialImage(
    imageSource: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val localRes = resolveLocalDrawableRes(imageSource)
    when {
        localRes != null -> {
            Image(
                painter = painterResource(id = localRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        imageSource.isNotBlank() -> {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageSource)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Checkroom,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
