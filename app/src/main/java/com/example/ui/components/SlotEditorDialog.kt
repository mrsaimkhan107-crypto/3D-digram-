package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.ModelCategory
import com.example.ui.SlotEditorState
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusDanger

/**
 * Minimal offline dialog to Add or Replace a single registry slot
 * with id, name, category, and local/asset `.glb` path.
 */
@Composable
fun SlotEditorDialog(
    editor: SlotEditorState,
    onUpdate: ((SlotEditorState) -> SlotEditorState) -> Unit,
    onSave: () -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    // Zero-permission Android Storage Access Framework document picker for local .glb files.
    val pickGlbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onUpdate { it.copy(modelPath = uri.toString()) }
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BioTeal,
        unfocusedBorderColor = ObsidianOutline,
        focusedTextColor = IceWhite,
        unfocusedTextColor = IceWhite,
        focusedLabelColor = BioTeal,
        unfocusedLabelColor = SlateMuted,
        cursorColor = BioTeal,
        focusedContainerColor = ObsidianBase,
        unfocusedContainerColor = ObsidianBase,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slot_editor_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (editor.isReplacing) "Replace Model Slot" else "Add Model Slot",
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite,
                )
                Text(
                    text = "Saved offline in model_registry.json. Assets stay unloaded until opened.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )

                OutlinedTextField(
                    value = editor.id,
                    onValueChange = { value -> onUpdate { it.copy(id = value) } },
                    label = { Text("Slot ID") },
                    placeholder = { Text("cell_plant_01") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slot_editor_id"),
                )

                OutlinedTextField(
                    value = editor.name,
                    onValueChange = { value -> onUpdate { it.copy(name = value) } },
                    label = { Text("Name") },
                    placeholder = { Text("Plant Cell") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slot_editor_name"),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModelCategory.entries.forEach { cat ->
                            val selected = editor.category == cat
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.RadioButton) {
                                        onUpdate { it.copy(category = cat) }
                                    }
                                    .testTag("slot_editor_cat_${cat.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BioTealContainer else ObsidianBase,
                                border = BorderStroke(1.dp, if (selected) BioTeal else ObsidianOutline),
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) BioTeal else SlateLight,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = editor.modelPath,
                        onValueChange = { value -> onUpdate { it.copy(modelPath = value) } },
                        label = { Text("Local / Asset .glb Path") },
                        placeholder = { Text("models/plant_cell.glb") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slot_editor_path"),
                    )

                    OutlinedButton(
                        onClick = { pickGlbLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("slot_editor_pick_glb"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = BioTeal,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Pick local .glb file", color = SlateLight)
                    }
                }

                OutlinedTextField(
                    value = editor.description,
                    onValueChange = { value -> onUpdate { it.copy(description = value) } },
                    label = { Text("Short note (optional)") },
                    maxLines = 2,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (editor.error != null) {
                    Text(
                        text = editor.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onRemove != null) {
                        TextButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("slot_editor_remove"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = StatusDanger,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", color = StatusDanger)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("slot_editor_cancel"),
                        ) {
                            Text("Cancel", color = SlateLight)
                        }
                        Button(
                            onClick = onSave,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BioTeal,
                                contentColor = ObsidianVoid,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("slot_editor_save"),
                        ) {
                            Text(if (editor.isReplacing) "Save" else "Add")
                        }
                    }
                }
            }
        }
    }
}
