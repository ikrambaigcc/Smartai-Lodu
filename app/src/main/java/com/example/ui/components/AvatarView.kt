package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.PlayerColor
import java.io.File

@Composable
fun AvatarView(
    name: String,
    color: PlayerColor,
    avatarPath: String?,
    isAi: Boolean,
    size: Dp = 44.dp,
    borderWidth: Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    val hasValidFile = !avatarPath.isNullOrBlank() && File(avatarPath).exists()
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (hasValidFile) color.lightTint else color.primaryColor)
                .border(borderWidth, if (hasValidFile) color.primaryColor else color.darkBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (hasValidFile) {
                AsyncImage(
                    model = File(avatarPath!!),
                    contentDescription = "$name avatar",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else if (isAi) {
                Icon(
                    imageVector = Icons.Rounded.SmartToy,
                    contentDescription = "$name AI avatar",
                    tint = color.onColor,
                    modifier = Modifier.size(size * 0.56f)
                )
            } else {
                val initials = name.trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { color.displayName.first().toString() }
                Text(
                    text = initials,
                    color = color.onColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        if (isAi) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size((size.value * 0.36f).coerceAtLeast(14f).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, color.primaryColor, CircleShape)
                    .padding(1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "AI",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = color.primaryColor
                )
            }
        }
    }
}
