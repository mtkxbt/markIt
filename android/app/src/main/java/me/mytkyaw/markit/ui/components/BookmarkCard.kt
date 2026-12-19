package me.mytkyaw.markit.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import me.mytkyaw.markit.data.UrlUtils
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.JetBrainsMonoFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors

@Composable
internal fun BookmarkCard(
    bookmark: Bookmark,
    category: Category?,
    isExpanded: Boolean,
    isMenuOpen: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyLink: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val safeUrl = remember(bookmark.url) { UrlUtils.getSafeExternalUrl(bookmark.url) }
    val formattedDate = remember(bookmark.created_at) { UrlUtils.formatShortDateTime(bookmark.created_at) }
    val density = LocalDensity.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onToggleExpand() }
                .padding(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = bookmark.title,
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.4.sp,
                        letterSpacing = (-0.37).sp,
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (bookmark.is_favorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (bookmark.is_favorite) "Remove from favorites" else "Add to favorites",
                                tint = if (bookmark.is_favorite) palette.accent else palette.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Box {
                            IconButton(
                                onClick = onToggleMenu,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Actions for ${bookmark.title}",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            if (isMenuOpen) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, with(density) { 40.dp.roundToPx() }),
                                    onDismissRequest = onDismissMenu,
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.borderHairline),
                                        shadowElevation = 6.dp,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            IconButton(
                                                onClick = onCopyLink,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentCopy,
                                                    contentDescription = "Copy link",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = onEdit,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = onDelete,
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Delete",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (category != null) {
                        Text(
                            text = category.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSelectCategory(category.id) },
                        )
                    } else {
                        Text(
                            text = "Uncategorized",
                            fontSize = 12.sp,
                            color = palette.inkMuted.copy(alpha = 0.75f),
                        )
                    }

                    if (safeUrl != null) {
                        Text(
                            text = "·",
                            fontSize = 12.sp,
                            color = palette.inkMuted,
                        )
                        Text(
                            text = "Open",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onOpenUrl(safeUrl) },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {

                    if (bookmark.note.isNotEmpty()) {
                        Text(
                            text = bookmark.note,
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 22.75.sp,
                            color = palette.inkMuted,
                        )
                    }

                    Text(
                        text = formattedDate,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookmarkSkeletonCard() {
    val palette = LocalMarkItColors.current
    val pulse = rememberPulseAlpha()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceSubtle.copy(alpha = pulse)),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceSubtle.copy(alpha = pulse)),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
            )
        }
    }
}

internal fun openExternalBrowser(context: Context, safeUrl: String) {
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, Uri.parse(safeUrl))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        } catch (_: Exception) {
        }
    }
}
