package com.streamshere.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.streamshere.app.data.Creator
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    onProfile: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    avatar: Creator = MockData.currentUser
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StreamShereLogo(36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.clickable { onProfile() }) {
            GradientAvatar(avatar, 38.dp, ring = true)
        }
    }
}

@Composable
fun SimpleHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
