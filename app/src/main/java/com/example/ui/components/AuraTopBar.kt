package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AuraPrimary
import com.example.ui.theme.AuraPrivacyGreen
import com.example.ui.theme.AuraSubtext

@Composable
fun AuraTopBar(
    onOpenMemorySheet: () -> Unit,
    onOpenPrivacyDialog: () -> Unit,
    onOpenSettingsDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar with subtle glow border
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.5.dp, AuraPrimary, CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.aura_avatar),
                contentDescription = "Aura Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Title and Status
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Aura",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AuraPrimary.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Companion & Mentor",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuraPrimary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AuraPrivacyGreen)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Local Sandbox • Private Space",
                    fontSize = 11.5.sp,
                    color = AuraSubtext
                )
            }
        }

        // Memory button
        IconButton(
            onClick = onOpenMemorySheet,
            modifier = Modifier.testTag("memory_icon_button")
        ) {
            Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = "Memories",
                tint = AuraPrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        // Overflow / Settings menu
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.testTag("menu_icon_button")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More Options",
                    tint = AuraSubtext,
                    modifier = Modifier.size(24.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Settings & Data") },
                    onClick = {
                        menuExpanded = false
                        onOpenSettingsDialog()
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AuraPrimary)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Privacy Architecture") },
                    onClick = {
                        menuExpanded = false
                        onOpenPrivacyDialog()
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = AuraPrivacyGreen)
                    }
                )
            }
        }
    }
}
