package me.mytkyaw.markit.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val dashColor = palette.borderHairline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                ),
                            )
                        }
                        .clickable { onOpenCategoryManager() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Create category",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkMuted,
                    )
                }

                if (categories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { cat ->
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
