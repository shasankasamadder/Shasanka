package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.PostCategory
import com.example.model.PublicPost
import com.example.ui.components.PublicPostCard
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    posts: List<PublicPost>,
    selectedCategory: PostCategory?,
    searchQuery: String,
    onSelectCategory: (PostCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAdImpressionRecorded: (String) -> Unit,
    onGoToCreatePost: () -> Unit,
    onSecretOwnerTrigger: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val filteredPosts = remember(posts, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        posts.filter { post ->
            val catOk = selectedCategory == null || post.category == selectedCategory
            val qOk = q.isEmpty() ||
                post.title.lowercase().contains(q) ||
                post.description.lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                post.category.label.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Pure White Top Header with Hidden 3-second hold on SS Update logo for Owner Maintenance Login
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("feed_header_brand")
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var triggered = false
                                val job = scope.launch {
                                    delay(3_000L)
                                    triggered = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSecretOwnerTrigger()
                                }
                                waitForUpOrCancellation()
                                if (!triggered) job.cancel()
                            }
                        }
                        .padding(4.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon_emblem_1797091280081),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = CharcoalPrimary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrandBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BrandBlueContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "ONLINE LIVE FEED",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier
                        .testTag("feed_search_toggle")
                        .size(48.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoftCardSurface)
                            .border(1.dp, HairlineBorder, CircleShape),
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "Search posts",
                            tint = CharcoalPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (searchExpanded) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search titles, descriptions, creators…", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BrandBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_search_field"),
                )
            }
        }

        // Category Filter Tabs: All + Exact 5 Categories
        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CategoryPillTab(
                label = "All (${posts.size})",
                selected = selectedCategory == null,
                accentColor = BrandBlue,
                onClick = { onSelectCategory(null) },
                testTag = "category_tab_all",
            )
            PostCategory.entries.forEach { cat ->
                val count = posts.count { it.category == cat }
                CategoryPillTab(
                    label = "${cat.label} ($count)",
                    selected = selectedCategory == cat,
                    accentColor = cat.accentColor,
                    onClick = { onSelectCategory(cat) },
                    testTag = "category_tab_${cat.key}",
                )
            }
        }

        HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(top = 6.dp))

        // Public Posts Stream
        if (filteredPosts.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                        .padding(26.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(BrandBlueContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (posts.isEmpty()) {
                            stringResource(R.string.empty_feed_title)
                        } else {
                            "No Posts in ${selectedCategory?.label ?: "Search"}"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = CharcoalPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (posts.isEmpty()) {
                            stringResource(R.string.empty_feed_subtitle)
                        } else {
                            "Switch category tabs or publish a new image post right now."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onGoToCreatePost,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.testTag("empty_feed_create_button"),
                    ) {
                        Text(
                            text = "Publish First Image Post",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(filteredPosts, key = { it.id }) { post ->
                    PublicPostCard(
                        post = post,
                        onAdImpressionRecorded = { onAdImpressionRecorded(post.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPillTab(
    label: String,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .testTag(testTag)
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) accentColor else SoftCardSurface)
            .border(
                width = 1.dp,
                color = if (selected) accentColor else HairlineBorder,
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PureWhite else CharcoalPrimary,
        )
    }
}
