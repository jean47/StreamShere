package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Category
import com.streamshere.app.data.Creator
import com.streamshere.app.data.MockData
import com.streamshere.app.data.Trend
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.LiveTag
import com.streamshere.app.ui.components.NameWithBadge
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SearchPill
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun ExploreScreen(state: StreamShereState, onOpenProfile: () -> Unit) {
    var filter by remember { mutableStateOf("Tout") }
    val filters = listOf("Tout", "Streamers", "Jeux", "Communautés", "Actualités", "Événements")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Explorer",
                subtitle = "Découvre le contenu qui te correspond",
                onProfile = onOpenProfile
            )
        }
        item { SearchPill("Rechercher sur StreamShere…") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item, fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceElevated,
                            labelColor = TextMuted,
                            selectedContainerColor = NeonViolet,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == item,
                            borderColor = OutlineSoft,
                            selectedBorderColor = NeonViolet
                        )
                    )
                }
            }
        }
        item { SectionHeader("Créateurs recommandés", "Voir tout") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(MockData.creators, key = { it.id }) { creator ->
                    CreatorCard(
                        creator = creator,
                        following = creator.id in state.followed,
                        onFollow = { state.toggleFollow(creator.id) }
                    )
                }
            }
        }
        item { SectionHeader("Catégories populaires", "Voir tout") }
        item { CategoryGrid(MockData.categories) }
        item { SectionHeader("Tendances") }
        items(MockData.trends) { trend -> TrendRow(trend) }
    }
}

@Composable
private fun CreatorCard(creator: Creator, following: Boolean, onFollow: () -> Unit) {
    Surface(
        modifier = Modifier.width(152.dp),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, OutlineSoft)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                GradientAvatar(creator, 64.dp, ring = true)
                if (creator.live) {
                    LiveTag(modifier = Modifier.align(Alignment.BottomCenter).offset(y = 6.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            NameWithBadge(creator, style = MaterialTheme.typography.titleSmall)
            Text("${creator.followers} abonnés", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onFollow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (following) SurfaceElevated else NeonViolet,
                    contentColor = if (following) TextPrimary else Color.White
                )
            ) {
                Text(if (following) "Suivi" else "Suivre", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CategoryGrid(categories: List<Category>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { category ->
                    CategoryCard(category, Modifier.weight(1f))
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, OutlineSoft)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(listOf(NeonViolet, CyanAccent)),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(category.emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(category.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Text(category.members, color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun TrendRow(trend: Trend) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(trend.tag, color = VioletBright, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(trend.posts, color = TextMuted, fontSize = 11.sp)
        }
        Icon(
            Icons.Filled.TrendingUp,
            contentDescription = null,
            tint = VioletBright,
            modifier = Modifier.size(18.dp)
        )
    }
}
