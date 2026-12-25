package io.github.anmirror.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class HomeTabs(val label: String, val icon: String) {
    HOME("Home", PocketIcons.HOME),
    CONTROLS("Controls", PocketIcons.SLIDERS),
    SETTINGS("Settings", PocketIcons.GEAR),
}

/** The Mac and how it is doing, on the logo's blue; grey while it is not connected. */
@Composable
fun MacHero(name: String, status: String, connected: Boolean, action: String?, onAction: () -> Unit) {
    val colors = if (connected) listOf(Color(0xFF2B7BF0), Color(0xFF0F4BB0)) else listOf(Color(0xFF6B7688), Color(0xFF3E4756))
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(colors))) {
        PocketMark(
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 14.dp).size(150.dp),
            pocket = if (connected) PocketColors.DeepBlue else Color(0xFF2B323D),
        )
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 196.dp).padding(start = 22.dp, top = 22.dp, end = 150.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (connected) Color(0xFF7CF0A5) else Color(0xFFFFC27A)))
                Text(if (connected) "Connected" else "Not connected", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                name,
                color = Color.White,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!connected) {
                Text(
                    status,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (action != null) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF2B323D)),
                ) { Text(action, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

/** One big coloured thing to do. */
@Composable
fun ActionTile(title: String, line: String, icon: String, tint: Color, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val fill = if (enabled) tint else PocketColors.Slate
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(26.dp), color = fill, contentColor = Color.White, modifier = modifier) {
        Column(modifier = Modifier.heightIn(min = 132.dp).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) { PathIcon(icon, Color.White, 26.dp, width = 2f) }
            Column(modifier = Modifier.padding(top = 14.dp)) {
                Text(title, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                Text(line, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
    }
}

/** A round switch: filled in its colour when on. */
@Composable
fun RoundToggle(label: String, icon: String, tint: Color, on: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).toggleable(value = on, role = Role.Switch, onValueChange = onToggle).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(if (on) tint else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { PathIcon(icon, if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, 27.dp, width = 2f) }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
fun BottomTabs(selected: HomeTabs, onSelect: (HomeTabs) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(modifier = Modifier.fillMaxWidth().selectableGroup().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            HomeTabs.entries.forEach { t ->
                val on = t == selected
                val color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(t) }).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    ) { PathIcon(t.icon, color, 25.dp, width = if (on) 2.1f else 1.8f) }
                    Text(t.label, color = color, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}
