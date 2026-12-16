package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AssetBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(96) {}
    fun get(path: String): ImageBitmap? = cache.get(path)
    fun put(path: String, bmp: ImageBitmap) {
        cache.put(path, bmp)
    }
}

@Composable
fun AssetImage(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    var bitmap by remember(assetPath) { mutableStateOf(AssetBitmapCache.get(assetPath)) }

    LaunchedEffect(assetPath) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(assetPath).use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                AssetBitmapCache.put(assetPath, loaded)
                bitmap = loaded
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Spacer(modifier = modifier)
    }
}

@Composable
fun RoyalLibraryBackground(
    assetPath: String = "backgrounds/bg_library_panel.jpg",
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AssetImage(
            assetPath = assetPath,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        content()
    }
}

@Composable
fun RoyalAssetFrameCard(
    modifier: Modifier = Modifier,
    frameAsset: String = "ui/frames/frame_card_mahogany.png",
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        AssetImage(
            assetPath = frameAsset,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun RoyalAssetButton(
    text: String,
    iconAsset: String? = null,
    isPrimaryGold: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "royal_asset_button_scale",
    )

    val bgAsset = when {
        isPrimaryGold && isPressed -> "ui/buttons/btn_primary_gold_pressed.png"
        isPrimaryGold -> "ui/buttons/btn_primary_gold_normal.png"
        isPressed -> "ui/buttons/btn_wood_secondary_pressed.png"
        else -> "ui/buttons/btn_wood_secondary_normal.png"
    }

    val textColor = if (isPrimaryGold) Color(0xFF1E140A) else Color(0xFFD4A373)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    AudioManager.playSfx(
                        if (isPrimaryGold) SfxEvent.BUTTON_PLAY_PRIMARY else SfxEvent.BUTTON_CLICK
                    )
                    onClick()
                },
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            assetPath = bgAsset,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds,
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (iconAsset != null) {
                AssetImage(
                    assetPath = iconAsset,
                    contentDescription = null,
                    modifier = Modifier.size(if (isPrimaryGold) 32.dp else 24.dp),
                )
            } else {
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = if (isPrimaryGold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                letterSpacing = if (isPrimaryGold) 2.sp else 1.2.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
