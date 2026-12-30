package com.wereign.karteria.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wereign.karteria.LauncherIcon
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.PrimaryButton
import com.wereign.karteria.ui.SecondaryButton
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.Spacing
import com.wereign.karteria.ui.focusOutline

@Composable
internal fun IconSetting(icon: LauncherIcon) {
    var staysRed by remember(icon) { mutableStateOf(icon.staysRed) }
    var asking by rememberSaveable { mutableStateOf(false) }

    SwitchRow(
        title = "Keep the icon red",
        description = "Your phone's theme won't recolour it",
        checked = staysRed,
        onClick = { asking = true },
    )
    if (asking) {
        ChangeIconDialog(
            onCancel = { asking = false },
            onChange = {
                asking = false
                icon.change(!staysRed)
                staysRed = icon.staysRed
            },
        )
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onClick: () -> Unit) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusOutline(interactions, Shapes.card)
            .clip(Shapes.card)
            .background(colors.card)
            .toggleable(checked, interactions, indication = null, role = Role.Switch) { onClick() }
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = KarteriaTheme.type.body.copy(fontWeight = FontWeight.SemiBold))
            Text(description, color = colors.muted, style = KarteriaTheme.type.secondary)
        }
        // The row takes the taps, so the switch only shows the state.
        Switch(
            checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.strongLine,
                uncheckedTrackColor = colors.raisedCard,
                uncheckedBorderColor = colors.strongLine,
            ),
        )
    }
}

@Composable
private fun ChangeIconDialog(onCancel: () -> Unit, onChange: () -> Unit) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
            modifier = Modifier.clip(Shapes.card).background(KarteriaTheme.colors.card).padding(20.dp),
        ) {
            Text("Change the icon?", style = KarteriaTheme.type.h3, modifier = Modifier.semantics { heading() })
            Text("Your home screen may remove kartería when its icon changes. If it does, add it again from your apps.")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancel", onCancel, Modifier.weight(1f).heightIn(min = 56.dp))
                PrimaryButton("Change", onChange, Modifier.weight(1f))
            }
        }
    }
}
