package me.mytkyaw.markit.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ScopeFilter
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.JetBrainsMonoFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors

@Composable
internal fun TaxonomyRailContent(
    showDrawerHeader: Boolean,
    totalCount: Int,
    favoritesCount: Int,
    uncategorizedCount: Int,
    categories: List<Category>,
    categoryCounts: Map<String, Int>,
    activeScope: ScopeFilter,
    selectedCategoryId: String?,
    onSelectScope: (ScopeFilter) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenCategoryManager: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = LocalMarkItColors.current
    var categoryQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, categoryQuery) {
        val q = categoryQuery.trim()
        if (q.isEmpty()) categories else categories.filter { it.name.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
            .navigationBarsPadding(),
    ) {
        if (showDrawerHeader) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "markIt",
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.38).sp,
                        color = palette.ink,
                    )
                }
                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScopeItemRow(
                    label = "Bookmarks",
                    count = totalCount,
                    selected = activeScope == ScopeFilter.ALL && selectedCategoryId == null,
                    onClick = {
                        onSelectScope(ScopeFilter.ALL)
                        onSelectCategory(null)
                    },
                )
                ScopeItemRow(
                    label = "Favorites",
                    count = favoritesCount,
                    selected = activeScope == ScopeFilter.FAVORITES,
                    onClick = {
                        onSelectScope(ScopeFilter.FAVORITES)
                        onSelectCategory(null)
                    },
                )
                ScopeItemRow(
                    label = "Uncategorized",
                    count = uncategorizedCount,
                    selected = activeScope == ScopeFilter.UNCATEGORIZED,
                    onClick = {
                        onSelectScope(ScopeFilter.UNCATEGORIZED)
                        onSelectCategory(null)
                    },
                )
            }

            HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val dashColor = palette.borderHairline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(palette.canvas.copy(alpha = 0.45f))
                            .border(
                                1.dp,
                                if (searchFocused) palette.focusRing else palette.borderHairline,
                                CircleShape,
                            )
                            .padding(start = 12.dp, end = if (categoryQuery.isNotEmpty()) 4.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (categoryQuery.isEmpty()) {
                                Text(
                                    text = "Search Category",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.inkMuted.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = categoryQuery,
                                onValueChange = { categoryQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.ink,
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused },
                            )
                        }
                        if (categoryQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { categoryQuery = "" },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear category search",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    MarkItTooltip(label = "Create category") {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .drawBehind {
                                    drawCircle(
                                        color = dashColor,
                                        style = Stroke(
                                            width = 1.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                        ),
                                    )
                                }
                                .clickable { onOpenCategoryManager() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create category",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                if (categories.isNotEmpty() && filteredCategories.isEmpty()) {
                    Text(
                        text = "No matching categories",
                        fontSize = 12.sp,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                } else if (filteredCategories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        filteredCategories.forEach { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            ScopeItemRow(
                                label = cat.name,
                                count = categoryCounts[cat.id] ?: 0,
                                selected = isSelected,
                                onClick = {
                                    onSelectScope(ScopeFilter.ALL)
                                    onSelectCategory(if (isSelected) null else cat.id)
                                },
                            )
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
            Box(modifier = Modifier.padding(16.dp)) {
                Surface(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(11.dp),
                    color = palette.pearl,
                    border = BorderStroke(1.dp, palette.borderHairline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sign out",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeItemRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) palette.accentSoft else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = count.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = if (selected) palette.accent else palette.inkMuted,
            )
        }
    }
}
