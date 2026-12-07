package com.bhrikuty.dokodocs.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhrikuty.dokodocs.core.l10n.LocalAppStrings
import com.bhrikuty.dokodocs.theme.AppleBlue
import com.bhrikuty.dokodocs.theme.AppleGreen
import com.bhrikuty.dokodocs.theme.AppleOrange
import com.bhrikuty.dokodocs.theme.ApplePurple
import com.bhrikuty.dokodocs.theme.PrimaryLight
import com.bhrikuty.dokodocs.viewmodel.MainViewModel

data class ToolItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    viewModel: MainViewModel,
    onNavigateToSignatures: () -> Unit,
    onNavigateToQrScanner: () -> Unit,
    onNavigateToDocument: (Long) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val allDocs by viewModel.allDocuments.collectAsState()

    var showMergeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var isProcessingTool by remember { mutableStateOf(false) }

    if (showMergeDialog) {
        var selectedMergeIds by remember { mutableStateOf(listOf<Long>()) }
        var mergeTitle by remember { mutableStateOf("Merged_${System.currentTimeMillis() % 10000}") }

        AlertDialog(
            onDismissRequest = { if (!isProcessingTool) showMergeDialog = false },
            title = { Text(strings.toolMergeTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.selectDocsToMerge,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mergeTitle,
                        onValueChange = { mergeTitle = it },
                        label = { Text(strings.newTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        items(allDocs, key = { it.id }) { doc ->
                            val isSelected = doc.id in selectedMergeIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedMergeIds = if (isSelected) {
                                            selectedMergeIds - doc.id
                                        } else {
                                            selectedMergeIds + doc.id
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedMergeIds = if (checked) {
                                            selectedMergeIds + doc.id
                                        } else {
                                            selectedMergeIds - doc.id
                                        }
                                    }
                                )
                                Text(
                                    text = "${doc.title} (${doc.pageCount})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isProcessingTool && selectedMergeIds.size >= 2 && mergeTitle.isNotBlank(),
                    onClick = {
                        isProcessingTool = true
                        viewModel.mergeDocuments(selectedMergeIds, mergeTitle.trim()) { newDocId ->
                            isProcessingTool = false
                            showMergeDialog = false
                            if (newDocId != null) {
                                onNavigateToDocument(newDocId)
                            }
                        }
                    }
                ) {
                    if (isProcessingTool) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                    } else {
                        Text(strings.mergeNow)
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !isProcessingTool, onClick = { showMergeDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showSplitDialog) {
        val multiPageDocs = allDocs.filter { it.pageCount >= 1 }
        var selectedDocId by remember { mutableStateOf(multiPageDocs.firstOrNull()?.id) }
        var pageRangeText by remember { mutableStateOf("1") }
        var splitTitle by remember { mutableStateOf("Split_${System.currentTimeMillis() % 10000}") }

        AlertDialog(
            onDismissRequest = { if (!isProcessingTool) showSplitDialog = false },
            title = { Text(strings.toolSplitTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.selectDocToSplit,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                    ) {
                        items(multiPageDocs, key = { it.id }) { doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDocId = doc.id }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedDocId == doc.id,
                                    onClick = { selectedDocId = doc.id }
                                )
                                Text(
                                    text = "${doc.title} (${doc.pageCount} ${strings.pagesUnit})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pageRangeText,
                        onValueChange = { pageRangeText = it },
                        label = { Text(strings.splitPageRangeHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = splitTitle,
                        onValueChange = { splitTitle = it },
                        label = { Text(strings.newTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val parsedPages = parsePageRangeSpec(pageRangeText)
                Button(
                    enabled = !isProcessingTool && selectedDocId != null && parsedPages.isNotEmpty() && splitTitle.isNotBlank(),
                    onClick = {
                        val docId = selectedDocId ?: return@Button
                        isProcessingTool = true
                        viewModel.splitDocument(docId, parsedPages, splitTitle.trim()) { newDocId ->
                            isProcessingTool = false
                            showSplitDialog = false
                            if (newDocId != null) {
                                onNavigateToDocument(newDocId)
                            }
                        }
                    }
                ) {
                    if (isProcessingTool) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                    } else {
                        Text(strings.splitNow)
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !isProcessingTool, onClick = { showSplitDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val tools = listOf(
        ToolItem(
            id = "signature",
            title = strings.toolSignatureTitle,
            description = strings.toolSignatureDesc,
            icon = Icons.Default.Draw,
            iconColor = AppleBlue
        ),
        ToolItem(
            id = "qr_scanner",
            title = strings.toolQrTitle,
            description = strings.toolQrDesc,
            icon = Icons.Default.QrCodeScanner,
            iconColor = AppleGreen
        ),
        ToolItem(
            id = "merge",
            title = strings.toolMergeTitle,
            description = strings.toolMergeDesc,
            icon = Icons.AutoMirrored.Filled.CallMerge,
            iconColor = AppleOrange
        ),
        ToolItem(
            id = "split",
            title = strings.toolSplitTitle,
            description = strings.toolSplitDesc,
            icon = Icons.AutoMirrored.Filled.CallSplit,
            iconColor = ApplePurple
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.toolsTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
        ) {
            items(tools) { tool ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(0.5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .border(
                            0.5.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            when (tool.id) {
                                "signature" -> onNavigateToSignatures()
                                "qr_scanner" -> onNavigateToQrScanner()
                                "merge" -> showMergeDialog = true
                                "split" -> showSplitDialog = true
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Apple Squircle App Icon Badge
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tool.iconColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column {
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tool.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parsePageRangeSpec(spec: String): List<Int> {
    val result = mutableListOf<Int>()
    spec.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
        if (part.contains("-")) {
            val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
            if (bounds.size == 2 && bounds[0] <= bounds[1]) {
                for (p in bounds[0]..bounds[1]) result.add(p)
            }
        } else {
            part.toIntOrNull()?.let { result.add(it) }
        }
    }
    return result.distinct().filter { it >= 1 }
}
