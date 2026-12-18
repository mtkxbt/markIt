package me.mytkyaw.markit.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import me.mytkyaw.markit.data.SupabaseVaultRepository
import me.mytkyaw.markit.data.UrlUtils
import me.mytkyaw.markit.model.Bookmark
import me.mytkyaw.markit.model.BookmarkInput
import me.mytkyaw.markit.model.Category
import me.mytkyaw.markit.model.ReleaseUpdateInfo
import me.mytkyaw.markit.model.ToastMessage
import me.mytkyaw.markit.model.ToastTone
import me.mytkyaw.markit.ui.theme.InterFontFamily
import me.mytkyaw.markit.ui.theme.JetBrainsMonoFontFamily
import me.mytkyaw.markit.ui.theme.LocalMarkItColors

@Composable
fun BookmarkModal(
    editingBookmark: Bookmark?,
    initialUrl: String? = null,
    existingBookmarks: List<Bookmark>,
    categories: List<Category>,
    defaultCategoryId: String?,
    onDismiss: () -> Unit,
    onEditExisting: (Bookmark) -> Unit,
    onSave: suspend (BookmarkInput, String?) -> Unit,
) {
    val palette = LocalMarkItColors.current
    val scope = rememberCoroutineScope()
    val urlFocusRequester = remember { FocusRequester() }
    val titleFocusRequester = remember { FocusRequester() }

    var urlInput by remember(editingBookmark, initialUrl) {
        mutableStateOf(editingBookmark?.url ?: initialUrl.orEmpty())
    }
    var title by remember(editingBookmark, initialUrl) {
        mutableStateOf(editingBookmark?.title ?: "")
    }
    var note by remember(editingBookmark, initialUrl) {
        mutableStateOf(editingBookmark?.note ?: "")
    }
    var categoryId by remember(editingBookmark, initialUrl, defaultCategoryId) {
        mutableStateOf(
            if (editingBookmark != null) {
                editingBookmark.category_id.orEmpty()
            } else {
                defaultCategoryId.orEmpty()
            },
        )
    }
    var isFavorite by remember(editingBookmark, initialUrl) {
        mutableStateOf(editingBookmark?.is_favorite ?: false)
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember(editingBookmark, initialUrl) { mutableStateOf<String?>(null) }
    var categoryMenuExpanded by remember(editingBookmark, initialUrl) { mutableStateOf(false) }

    val duplicateIndex = remember(existingBookmarks) {
        UrlUtils.buildUrlDuplicateIndex(existingBookmarks)
    }
    val duplicateBookmark = remember(urlInput, duplicateIndex, editingBookmark?.id) {
        UrlUtils.findDuplicateBookmark(urlInput, duplicateIndex, editingBookmark?.id)
    }

    LaunchedEffect(editingBookmark?.id, initialUrl) {
        if (editingBookmark == null) {
            if (initialUrl.isNullOrBlank()) {
                urlFocusRequester.requestFocus()
            } else {
                titleFocusRequester.requestFocus()
            }
        }
    }

    fun handleSave() {
        if (saving) return
        error = null

        val parsed = UrlUtils.normalizeBookmarkUrl(urlInput)
        if (!parsed.valid) {
            error = parsed.error ?: "Please enter a valid URL."
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            error = "Please enter a title for this bookmark."
            return
        }

        saving = true
        scope.launch {
            try {
                onSave(
                    BookmarkInput(
                        url = parsed.url,
                        domain = parsed.domain,
                        title = cleanTitle.take(160),
                        note = note.trim().take(500),
                        category_id = categoryId.ifBlank { null },
                        tags = editingBookmark?.tags ?: emptyList(),
                        is_favorite = isFavorite,
                    ),
                    editingBookmark?.id,
                )
                onDismiss()
            } catch (err: Exception) {
                error = SupabaseVaultRepository.formatSupabaseError(err, "Failed to save bookmark.")
            } finally {
                saving = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 512.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (editingBookmark != null) "Edit Bookmark" else "Add Bookmark",
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.4.sp,
                        letterSpacing = (-0.37).sp,
                        color = palette.ink,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isFavorite) palette.accentSoft else Color.Transparent)
                                .clickable { isFavorite = !isFavorite },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Mark as favorite",
                                tint = if (isFavorite) palette.accent else palette.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)

                // Body
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (error != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.dangerSoft)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = error.orEmpty(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.5.sp,
                                color = palette.danger,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MarkItInputField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            placeholder = "URL",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSizeSp = 14,
                            focusRequester = urlFocusRequester,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next,
                            ),
                        )

                        if (duplicateBookmark != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.surfaceSubtle)
                                    .border(1.dp, palette.borderHairline, RoundedCornerShape(11.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Already saved as “${duplicateBookmark.title}”",
                                        fontSize = 12.sp,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "Edit existing",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onEditExisting(duplicateBookmark) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    MarkItInputField(
                        value = title,
                        onValueChange = { if (it.length <= 160) title = it },
                        placeholder = "Title",
                        focusRequester = titleFocusRequester,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )

                    MarkItCategoryDropdown(
                        selectedCategoryId = categoryId,
                        categories = categories,
                        expanded = categoryMenuExpanded,
                        onExpandedChange = { categoryMenuExpanded = it },
                        onSelectCategory = { selectedId ->
                            categoryId = selectedId
                            categoryMenuExpanded = false
                        },
                    )

                    MarkItInputField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        placeholder = "Note (Optional)",
                        singleLine = false,
                        minHeightDp = 76,
                    )
                }

                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    Surface(
                        onClick = onDismiss,
                        modifier = Modifier.height(40.dp),
                        shape = CircleShape,
                        color = palette.pearl,
                        border = BorderStroke(1.dp, palette.borderHairline),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkMuted,
                            )
                        }
                    }

                    Button(
                        onClick = { handleSave() },
                        enabled = !saving,
                        modifier = Modifier.height(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = palette.onAccent,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(
                                text = if (editingBookmark != null) "Save Changes" else "Save",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkItCategoryDropdown(
    selectedCategoryId: String,
    categories: List<Category>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectCategory: (String) -> Unit,
) {
    val palette = LocalMarkItColors.current
    val density = LocalDensity.current
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    val selectedOption = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "dropdown_chevron_rotation",
    )
    val gapPx = with(density) { 6.dp.roundToPx() }
    val positionProvider = remember(gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val spaceBelow = windowSize.height - anchorBounds.bottom - gapPx
                val spaceAbove = anchorBounds.top - gapPx
                val openUpward = spaceBelow < popupContentSize.height && spaceAbove > spaceBelow
                val y = if (openUpward) {
                    (anchorBounds.top - gapPx - popupContentSize.height).coerceAtLeast(gapPx)
                } else {
                    anchorBounds.bottom + gapPx
                }
                return IntOffset(x = anchorBounds.left, y = y)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                triggerWidthPx = coords.size.width
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.canvas.copy(alpha = 0.45f))
                .border(
                    width = 1.dp,
                    color = if (expanded) palette.focusRing else palette.borderHairline,
                    shape = RoundedCornerShape(11.dp),
                )
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = selectedOption?.name ?: "Category",
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = if (selectedOption != null) palette.ink else palette.inkMuted.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Select category",
                tint = palette.inkMuted,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        if (expanded && triggerWidthPx > 0) {
            val menuWidthDp = with(density) { triggerWidthPx.toDp() }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    modifier = Modifier
                        .width(menuWidthDp)
                        .heightIn(max = 224.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.borderHairline),
                    shadowElevation = 3.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(4.dp),
                    ) {
                        if (categories.isEmpty()) {
                            Text(
                                text = "No categories yet",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = palette.inkMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        } else {
                            categories.forEach { cat ->
                                val isSelected = cat.id == selectedCategoryId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) palette.accentSoft else Color.Transparent)
                                        .clickable { onSelectCategory(cat.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = cat.name,
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) palette.accent else palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryManagerModal(
    categories: List<Category>,
    categoryCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onCreate: suspend (String) -> Category,
    onRename: suspend (String, String) -> Unit,
    onDelete: suspend (String) -> Unit,
) {
    val palette = LocalMarkItColors.current
    val scope = rememberCoroutineScope()

    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun createCategory() {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || busy) return
        error = null
        busy = true
        scope.launch {
            try {
                onCreate(trimmed)
                newName = ""
            } catch (err: Exception) {
                error = SupabaseVaultRepository.formatSupabaseError(err, "Failed to create category.")
            } finally {
                busy = false
            }
        }
    }

    fun renameCategory(id: String) {
        val trimmed = editingName.trim()
        if (trimmed.isEmpty() || busy) return
        error = null
        busy = true
        scope.launch {
            try {
                onRename(id, trimmed)
                editingId = null
                editingName = ""
            } catch (err: Exception) {
                error = SupabaseVaultRepository.formatSupabaseError(err, "Failed to rename category.")
            } finally {
                busy = false
            }
        }
    }

    fun deleteCategory(id: String) {
        if (busy) return
        error = null
        busy = true
        scope.launch {
            try {
                onDelete(id)
            } catch (err: Exception) {
                error = SupabaseVaultRepository.formatSupabaseError(err, "Failed to delete category.")
            } finally {
                busy = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 512.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.heightIn(max = 560.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Manage Categories",
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.4.sp,
                        letterSpacing = (-0.37).sp,
                        color = palette.ink,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close category manager",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (error != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.dangerSoft)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = error.orEmpty(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.5.sp,
                                color = palette.danger,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MarkItInputField(
                            value = newName,
                            onValueChange = { if (it.length <= 40) newName = it },
                            placeholder = "New category",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { createCategory() }),
                        )

                        Button(
                            onClick = { createCategory() },
                            enabled = !busy && newName.trim().isNotEmpty(),
                            modifier = Modifier
                                .height(44.dp)
                                .alpha(if (!busy && newName.trim().isNotEmpty()) 1f else 0.5f),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                                disabledContainerColor = palette.accent,
                                disabledContentColor = palette.onAccent,
                            ),
                            border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                        ) {
                            Text("Add", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (categories.isEmpty()) {
                        val dashColor = palette.borderHairline
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .drawBehind {
                                    drawRoundRect(
                                        color = dashColor,
                                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                                        style = Stroke(
                                            width = 1.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                        ),
                                    )
                                }
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No categories yet.",
                                fontSize = 14.sp,
                                color = palette.inkMuted,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.dp, palette.borderHairline, RoundedCornerShape(11.dp)),
                        ) {
                            categories.forEachIndexed { index, cat ->
                                val count = categoryCounts[cat.id] ?: 0
                                val isEditing = editingId == cat.id

                                if (index > 0) {
                                    HorizontalDivider(color = palette.borderHairline, thickness = 1.dp)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    if (isEditing) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(palette.canvas.copy(alpha = 0.45f))
                                                    .border(1.dp, palette.focusRing, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                            ) {
                                                BasicTextField(
                                                    value = editingName,
                                                    onValueChange = { if (it.length <= 40) editingName = it },
                                                    singleLine = true,
                                                    textStyle = TextStyle(fontSize = 14.sp, color = palette.ink),
                                                    cursorBrush = SolidColor(palette.accent),
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(onDone = { renameCategory(cat.id) }),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                            IconButton(
                                                onClick = { renameCategory(cat.id) },
                                                enabled = !busy,
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Save category name",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { editingId = null },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Cancel rename",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = cat.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(palette.accentSoft)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 11.sp,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                    color = palette.accent,
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    editingId = cat.id
                                                    editingName = cat.name
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Rename ${cat.name}",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { deleteCategory(cat.id) },
                                                enabled = !busy,
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Delete ${cat.name}",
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
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    confirmLabel: String = "Delete",
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.37).sp,
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = CircleShape,
                        color = palette.pearl,
                        border = BorderStroke(1.dp, palette.borderHairline),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancel",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkMuted,
                            )
                        }
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.dangerFill,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    release: ReleaseUpdateInfo,
    isDownloading: Boolean,
    progress: Float?,
    onLater: () -> Unit,
    onUpdate: () -> Unit,
) {
    val palette = LocalMarkItColors.current

    Dialog(
        onDismissRequest = { if (!isDownloading) onLater() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderHairline),
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "v${release.versionName}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                        )
                    }
                    Text(
                        text = "Update available",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.37).sp,
                        color = palette.ink,
                    )
                }

                if (release.releaseNotes.isNotEmpty()) {
                    Text(
                        text = release.releaseNotes,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = palette.inkMuted,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = "A newer release of markIt (${release.releaseTitle}) is ready to install.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = palette.inkMuted,
                    )
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = palette.accent,
                                trackColor = palette.surfaceSubtle,
                            )
                            Text(
                                text = "Downloading APK (${(progress * 100).toInt()}%)",
                                fontSize = 12.sp,
                                color = palette.inkMuted,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = palette.accent,
                                trackColor = palette.surfaceSubtle,
                            )
                            Text(
                                text = "Downloading APK...",
                                fontSize = 12.sp,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = { if (!isDownloading) onLater() },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = CircleShape,
                        color = palette.pearl,
                        border = BorderStroke(1.dp, palette.borderHairline),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Later",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkMuted,
                            )
                        }
                    }

                    Button(
                        onClick = onUpdate,
                        enabled = !isDownloading,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        border = if (palette.isDark) BorderStroke(1.dp, palette.accentBorder) else null,
                    ) {
                        Text(
                            text = if (isDownloading) "Downloading..." else "Update",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToastStackOverlay(
    toasts: List<ToastMessage>,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMarkItColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.End,
    ) {
        toasts.forEach { toast ->
            val isError = toast.tone == ToastTone.ERROR
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, if (isError) palette.danger else palette.borderHairline),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Outlined.WarningAmber else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isError) palette.danger else palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = toast.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.ink,
                    )
                    IconButton(
                        onClick = { onDismiss(toast.id) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
