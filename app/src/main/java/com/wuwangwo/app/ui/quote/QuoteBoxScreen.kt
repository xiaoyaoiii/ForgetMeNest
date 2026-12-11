package com.wuwangwo.app.ui.quote

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.data.JsonCodec
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.ui.components.CartoonPillChip
import com.wuwangwo.app.ui.components.CozyNestIllustration
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.CreamSurfaceSubtle
import com.wuwangwo.app.ui.theme.DangerRed
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.ForgetBlueBorder
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.ForgetBlueSoft
import com.wuwangwo.app.ui.theme.InkMuted
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline
import com.wuwangwo.app.util.PostcardGenerator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PRESET_QUOTE_TAGS = listOf("温柔", "读书", "清醒", "电影", "歌词", "日常")

@Composable
fun QuoteBoxScreen(
    quotes: List<QuoteEntity>,
    prefs: UserPrefs,
    onBack: () -> Unit,
    onSaveQuote: (QuoteEntity) -> Unit,
    onDeleteQuote: (QuoteEntity) -> Unit,
    onToggleFavorite: (QuoteEntity) -> Unit,
    onPinQuoteToHome: (Long) -> Unit,
    onSetStarredOnlyCarousel: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, STAR, PINNED, tag:...
    var editingQuote by remember { mutableStateOf<QuoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deletingQuote by remember { mutableStateOf<QuoteEntity?>(null) }
    var postcardQuote by remember { mutableStateOf<QuoteEntity?>(null) }

    val allTags = remember(quotes) {
        quotes.sortedByDescending { it.createdAt }.flatMap { it.tags() }.distinct()
    }

    // 停留在「拾句盒」页面期间锁定卡片浏览顺序：点星标收藏或常驻原地亮起不跳动，退出重进后再按星标置前排序
    val sessionOrderIds = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    LaunchedEffect(quotes) {
        if (sessionOrderIds.isEmpty() && quotes.isNotEmpty()) {
            sessionOrderIds.addAll(quotes.map { it.id })
        } else {
            val currentIds = quotes.map { it.id }.toSet()
            sessionOrderIds.removeAll { it !in currentIds }
            // 新建的拾句插到最前
            val newIds = quotes.sortedByDescending { it.createdAt }
                .map { it.id }
                .filter { it !in sessionOrderIds }
            if (newIds.isNotEmpty()) {
                sessionOrderIds.addAll(0, newIds)
            }
        }
    }

    val sessionStableQuotes = remember(quotes, sessionOrderIds.toList()) {
        if (sessionOrderIds.isEmpty()) {
            quotes
        } else {
            val byId = quotes.associateBy { it.id }
            val ordered = sessionOrderIds.mapNotNull { byId[it] }
            val rest = quotes.filter { it.id !in sessionOrderIds }
            ordered + rest
        }
    }

    val filteredQuotes = remember(sessionStableQuotes, searchQuery, selectedFilter, prefs.pinnedQuoteId) {
        sessionStableQuotes.filter { q ->
            val matchFilter = when {
                selectedFilter == "ALL" -> true
                selectedFilter == "STAR" -> q.isFavorite
                selectedFilter == "PINNED" -> q.id == prefs.pinnedQuoteId
                selectedFilter.startsWith("TAG:") -> q.tags().contains(selectedFilter.removePrefix("TAG:"))
                else -> true
            }
            val query = searchQuery.trim()
            val matchSearch = query.isEmpty() ||
                q.content.contains(query, ignoreCase = true) ||
                q.author.contains(query, ignoreCase = true) ||
                q.source.contains(query, ignoreCase = true) ||
                q.note.contains(query, ignoreCase = true) ||
                q.tags().any { it.contains(query, ignoreCase = true) }
            matchFilter && matchSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 顶部栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = InkPrimary)
            }
            ForgetMeNotFlower(size = 20.dp)
            Spacer(Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "拾句盒",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "共收藏 ${quotes.size} 句心动好话",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }
            Button(
                onClick = {
                    editingQuote = null
                    showEditor = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("记一句", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // 搜索与轮播偏好条
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜句子、作者、出处或批注…", fontSize = 13.sp, color = InkMuted) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                    focusedBorderColor = ForgetBlue,
                    unfocusedBorderColor = WarmOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonPillChip(
                    text = "全部",
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" }
                )
                CartoonPillChip(
                    text = "★ 星标",
                    selected = selectedFilter == "STAR",
                    useApricotAccent = true,
                    onClick = { selectedFilter = "STAR" }
                )
                if (prefs.pinnedQuoteId > 0) {
                    CartoonPillChip(
                        text = "首页常驻",
                        selected = selectedFilter == "PINNED",
                        onClick = { selectedFilter = "PINNED" }
                    )
                }
                allTags.forEach { tag ->
                    CartoonPillChip(
                        text = "#$tag",
                        selected = selectedFilter == "TAG:$tag",
                        onClick = { selectedFilter = "TAG:$tag" }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (prefs.pinnedQuoteId > 0) {
                        "当前已锁定一句常驻首页纸签（可在卡片上取消常驻）"
                    } else {
                        "首页纸签仅随机轮播星标句子"
                    },
                    fontSize = 12.sp,
                    color = InkSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (prefs.pinnedQuoteId <= 0) {
                    Switch(
                        checked = prefs.quoteStarredOnly,
                        onCheckedChange = onSetStarredOnlyCarousel,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = WarmApricot
                        )
                    )
                }
            }
        }

        if (filteredQuotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CozyNestIllustration(size = 96.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("拾句盒还是空的", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "读到触动你的句子时，随手收进小窝，每次打开都能重逢。",
                        fontSize = 13.sp,
                        color = InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredQuotes, key = { it.id }) { quote ->
                    QuoteItemCard(
                        quote = quote,
                        isPinnedToHome = quote.id == prefs.pinnedQuoteId,
                        onToggleFavorite = { onToggleFavorite(quote) },
                        onTogglePinHome = {
                            if (quote.id == prefs.pinnedQuoteId) onPinQuoteToHome(-1L)
                            else onPinQuoteToHome(quote.id)
                        },
                        onCopy = {
                            val full = buildString {
                                append(quote.content)
                                val attr = quote.attributionText()
                                if (attr.isNotBlank()) append("\n").append(attr)
                            }
                            clipboard.setText(AnnotatedString(full))
                            Toast.makeText(context, "已复制句子到剪贴板", Toast.LENGTH_SHORT).show()
                        },
                        onPostcard = { postcardQuote = quote },
                        onEdit = {
                            editingQuote = quote
                            showEditor = true
                        },
                        onDelete = { deletingQuote = quote }
                    )
                }
                item { Spacer(Modifier.height(28.dp)) }
            }
        }
    }

    if (showEditor) {
        QuoteEditorDialog(
            initial = editingQuote,
            onDismiss = { showEditor = false },
            onConfirm = { saved ->
                onSaveQuote(saved)
                showEditor = false
            }
        )
    }

    deletingQuote?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingQuote = null },
            containerColor = CreamBg,
            title = { Text("移除这条拾句？") },
            text = { Text("“${target.content.take(36)}${if (target.content.length > 36) "…" else ""}”") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteQuote(target)
                    deletingQuote = null
                }) {
                    Text("删除", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingQuote = null }) {
                    Text("保留", color = InkSecondary)
                }
            }
        )
    }

    postcardQuote?.let { target ->
        QuotePostcardDialog(
            quote = target,
            prefs = prefs,
            onDismiss = { postcardQuote = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuoteItemCard(
    quote: QuoteEntity,
    isPinnedToHome: Boolean,
    onToggleFavorite: () -> Unit,
    onTogglePinHome: () -> Unit,
    onCopy: () -> Unit,
    onPostcard: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var noteExpanded by remember { mutableStateOf(false) }
    val dateText = remember(quote.createdAt) {
        SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(quote.createdAt))
    }

    StickerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = CardWhite,
        borderColor = if (isPinnedToHome) ForgetBlueBorder else WarmOutline,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPinnedToHome) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ForgetBlueSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("首页常驻", fontSize = 11.sp, color = ForgetBlueDark, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(6.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                quote.tags().forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CreamSurfaceSubtle)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("#$tag", fontSize = 11.sp, color = InkSecondary)
                    }
                }
            }
            Text(dateText, fontSize = 11.sp, color = InkMuted)
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "“${quote.content}”",
            fontSize = 15.5.sp,
            color = InkPrimary,
            lineHeight = 24.sp
        )

        val attr = quote.attributionText()
        if (attr.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = attr,
                fontSize = 12.5.sp,
                color = ForgetBlueDark,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }

        // 随手小批注（默认折叠，不喧宾夺主）
        if (quote.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CreamBg)
                    .clickable { noteExpanded = !noteExpanded }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (noteExpanded) "收起随手批注" else "查看随手批注",
                    fontSize = 11.5.sp,
                    color = InkSecondary,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = if (noteExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            AnimatedVisibility(visible = noteExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CreamBg)
                        .border(1.dp, WarmOutline, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = quote.note,
                        fontSize = 13.sp,
                        color = InkSecondary,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 底部轻量操作栏
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (quote.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "星标",
                        tint = if (quote.isFavorite) WarmApricot else InkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onTogglePinHome, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "常驻首页",
                        tint = if (isPinnedToHome) ForgetBlue else InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "复制",
                        tint = InkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onPostcard, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = "生成明信片",
                        tint = ForgetBlueDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "编辑",
                        tint = InkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "删除",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuoteEditorDialog(
    initial: QuoteEntity?,
    onDismiss: () -> Unit,
    onConfirm: (QuoteEntity) -> Unit
) {
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var author by remember { mutableStateOf(initial?.author.orEmpty()) }
    var source by remember { mutableStateOf(initial?.source.orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var isFavorite by remember { mutableStateOf(initial?.isFavorite ?: false) }
    var selectedTags by remember { mutableStateOf(initial?.tags()?.toSet() ?: emptySet()) }
    var customTagInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ForgetMeNotFlower(size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Text(if (initial == null) "拾一句好话" else "编辑拾句")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("优美句子正文 *") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = ForgetBlue,
                        unfocusedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("作者(选填)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardWhite,
                            unfocusedContainerColor = CardWhite,
                            focusedBorderColor = ForgetBlue,
                            unfocusedBorderColor = WarmOutline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text("出处/书影(选填)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardWhite,
                            unfocusedContainerColor = CardWhite,
                            focusedBorderColor = ForgetBlue,
                            unfocusedBorderColor = WarmOutline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("随手小批注 / 当时的心情（选填，默认折叠）") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = ForgetBlue,
                        unfocusedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("轻量标签", fontSize = 12.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                val allOptions = (PRESET_QUOTE_TAGS + selectedTags).distinct()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allOptions.forEach { tag ->
                        val chosen = selectedTags.contains(tag)
                        CartoonPillChip(
                            text = "#$tag",
                            selected = chosen,
                            onClick = {
                                selectedTags = if (chosen) selectedTags - tag else selectedTags + tag
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customTagInput,
                        onValueChange = { customTagInput = it },
                        placeholder = { Text("自定义标签", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardWhite,
                            unfocusedContainerColor = CardWhite,
                            focusedBorderColor = ForgetBlue,
                            unfocusedBorderColor = WarmOutline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val clean = customTagInput.trim().removePrefix("#")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customTagInput = ""
                            }
                        }
                    ) {
                        Text("+ 添加", color = ForgetBlueDark)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WarmApricotSoft)
                        .clickable { isFavorite = !isFavorite }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = WarmApricotDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("点亮星标（优先在首页轮播）", fontSize = 13.sp, color = WarmApricotDark)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = content.isNotBlank(),
                onClick = {
                    val base = initial ?: QuoteEntity(content = content.trim())
                    onConfirm(
                        base.copy(
                            content = content.trim(),
                            author = author.trim(),
                            source = source.trim(),
                            note = note.trim(),
                            tagsJson = JsonCodec.encodeStrings(selectedTags.toList()),
                            isFavorite = isFavorite
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue)
            ) {
                Text("收进拾句盒")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun QuotePostcardDialog(
    quote: QuoteEntity,
    prefs: UserPrefs,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var includeNote by remember { mutableStateOf(quote.note.isNotBlank()) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(quote, includeNote, prefs.fontStyle, prefs.customFontPath) {
        bitmap = PostcardGenerator.renderPostcard(
            quote = quote,
            includeNote = includeNote,
            fontStyle = prefs.fontStyle,
            customFontPath = prefs.customFontPath
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ForgetMeNotFlower(size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Text("微卡通拾句明信片")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val bmp = bitmap
                if (bmp == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ForgetBlue)
                    }
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "拾句明信片预览",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, WarmOutline, RoundedCornerShape(16.dp))
                    )
                }

                if (quote.note.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("在明信片中包含随手批注", fontSize = 13.sp, color = InkSecondary)
                        Switch(
                            checked = includeNote,
                            onCheckedChange = { includeNote = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CardWhite,
                                checkedTrackColor = ForgetBlue
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = bitmap != null,
                    onClick = {
                        val bmp = bitmap ?: return@OutlinedButton
                        scope.launch {
                            PostcardGenerator.sharePostcard(context, bmp)
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("分享")
                }
                Button(
                    enabled = bitmap != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                    onClick = {
                        val bmp = bitmap ?: return@Button
                        scope.launch {
                            PostcardGenerator.saveToGallery(context, bmp)
                                .onSuccess {
                                    Toast.makeText(context, "已保存至相册「Pictures/勿忘窝」", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                                .onFailure {
                                    Toast.makeText(context, "保存失败：${it.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                ) {
                    Text("存到相册")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = InkSecondary)
            }
        }
    )
}
