package me.mytkyaw.markit.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import me.mytkyaw.markit.data.SchemaSql
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors
import me.mytkyaw.markit.ui.theme.ThemeMode

@Composable
fun AuthLoadingSkeleton() {
    val palette = LocalMarkItColors.current
    val pulse = rememberPulseAlpha()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                )
            }
        }
    }
}

@Composable
fun VaultLoadingSkeleton(
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val pulse = rememberPulseAlpha()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        val isWideTablet = maxWidth >= 840.dp
        val gridColumns = when {
            maxWidth >= 1100.dp -> 3
            maxWidth >= 680.dp -> 2
            else -> 1
        }

        Column(modifier = Modifier.fillMaxSize()) {
            VaultTopBar(
                themeMode = themeMode,
                showDrawerButton = !isWideTablet,
                onToggleTheme = onToggleTheme,
                onOpenLibrary = {},
                onSelectAll = {},
            )

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isWideTablet) {
                    Row(modifier = Modifier.width(264.dp).fillMaxHeight()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(palette.surface)
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(palette.surfaceSubtle.copy(alpha = pulse)),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.borderHairline),
                        )
                    }
                }

                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(gridColumns),
                    userScrollEnabled = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 24.dp,
                        bottom = 72.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalItemSpacing = 20.dp,
                ) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = true)
                                    .widthIn(max = 384.dp)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceSubtle.copy(alpha = pulse)),
                            )
                        }
                    }

                    items(6) {
                        BookmarkSkeletonCard()
                    }
                }
            }
        }
    }
}

@Composable
internal fun VaultTopBar(
    themeMode: ThemeMode,
    showDrawerButton: Boolean,
    onToggleTheme: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSelectAll: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "markIt",
                fontFamily = InterFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.38).sp,
                color = palette.ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelectAll() }
                    .padding(vertical = 6.dp, horizontal = 2.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showDrawerButton) {
                    MarkItTooltip(label = "Open library") {
                        IconButton(
                            onClick = onOpenLibrary,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            Icon(
                                imageVector = PanelLeftVector,
                                contentDescription = "Open library",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                MarkItTooltip(label = if (themeMode == ThemeMode.DARK) "Light mode" else "Dark mode") {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (themeMode == ThemeMode.DARK) "Switch to light mode" else "Switch to dark mode",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
    }
}

@Composable
internal fun SearchAddBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = true)
                .widthIn(max = 384.dp)
                .height(44.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .border(
                    1.dp,
                    if (focused) palette.focusRing else palette.borderHairline,
                    CircleShape,
                )
                .padding(start = 14.dp, end = if (query.isNotEmpty()) 6.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = (-0.21).sp,
                        color = palette.inkMuted.copy(alpha = 0.7f),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        letterSpacing = (-0.21).sp,
                        color = palette.ink,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        MarkItTooltip(label = "Add bookmark") {
            Surface(
                onClick = onAddClick,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = palette.accent,
                border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Bookmark",
                        tint = palette.onAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ErrorAlertBanner(
    message: String,
    isPermissionError: Boolean,
    onCopyFixSql: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.dangerSoft,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = palette.danger,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss error",
                        tint = palette.danger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isPermissionError) {
                    Surface(
                        onClick = onCopyFixSql,
                        shape = CircleShape,
                        color = palette.accent,
                        border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                    ) {
                        Text(
                            text = "Copy Fix SQL",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }

                Surface(
                    onClick = onRetry,
                    shape = CircleShape,
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Text(
                        text = "Retry",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SchemaSetupCard(
    onCopySchemaSql: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2400)
            copied = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderHairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Database tables not initialized yet",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                )
                Text(
                    text = "You are signed in, and Supabase is connected—now run the schema in your Supabase SQL Editor to create the categories and bookmarks tables with Row Level Security and Realtime sync.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = palette.inkMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(SchemaSql.SUPABASE_SCHEMA_SQL))
                        copied = true
                        onCopySchemaSql()
                    },
                    modifier = Modifier.height(40.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                    contentPadding = PaddingValues(horizontal = 18.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (copied) "SQL Copied" else "Copy SQL Schema",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Surface(
                    onClick = onRetry,
                    modifier = Modifier.height(40.dp),
                    shape = CircleShape,
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "I’ve Run the SQL — Retry",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.ink,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberPulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    return alpha
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarkItTooltip(
    label: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalMarkItColors.current
    val tooltipState = rememberTooltipState(isPersistent = false)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderHairline),
                shadowElevation = 2.dp,
            ) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 14.sp,
                    color = palette.ink,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        },
        state = tooltipState,
        focusable = false,
    ) {
        Box(
            modifier = Modifier.pointerInput(tooltipState) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press && tooltipState.isVisible) {
                            tooltipState.dismiss()
                        }
                    }
                }
            },
        ) {
            content()
        }
    }
}

private val PanelLeftVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "PanelLeft",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = SolidColor(Color.Black),
            strokeAlpha = 1f,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
        ) {
            moveTo(5f, 3f)
            lineTo(19f, 3f)
            arcTo(2f, 2f, 0f, false, true, 21f, 5f)
            lineTo(21f, 19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            lineTo(5f, 21f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            lineTo(3f, 5f)
            arcTo(2f, 2f, 0f, false, true, 5f, 3f)
            close()
            moveTo(9f, 3f)
            lineTo(9f, 21f)
        }
    }.build()
}
