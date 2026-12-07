package com.bhrikuty.dokodocs.ui.scan

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhrikuty.dokodocs.core.image.ImageProcessor
import com.bhrikuty.dokodocs.core.l10n.LocalAppStrings
import com.bhrikuty.dokodocs.core.pdf.PageSizeFormat
import com.bhrikuty.dokodocs.core.redact.RedactionProcessor
import com.bhrikuty.dokodocs.core.redact.RedactionRect
import com.bhrikuty.dokodocs.theme.AppleBlue
import com.bhrikuty.dokodocs.theme.AppleGreen
import com.bhrikuty.dokodocs.theme.AppleOrange
import com.bhrikuty.dokodocs.theme.ApplePurple
import com.bhrikuty.dokodocs.theme.PrimaryLight
import com.bhrikuty.dokodocs.viewmodel.ScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FilterOption(val id: String, val name: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReviewScreen(
    viewModel: ScanViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCrop: (Int) -> Unit,
    onNavigateToCamera: () -> Unit,
    onDocumentSaved: (Long) -> Unit
) {
    val scannedPages by viewModel.scannedPages.collectAsState()
    val savedPageIndex by viewModel.currentReviewPageIndex.collectAsState()
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()

    if (scannedPages.isEmpty()) {
        LaunchedEffect(Unit) {
            onNavigateBack()
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = savedPageIndex.coerceIn(0, scannedPages.lastIndex),
        pageCount = { scannedPages.size }
    )
    val currentPageIndex = pagerState.currentPage.coerceIn(0, scannedPages.lastIndex)
    val currentPage = scannedPages[currentPageIndex]

    LaunchedEffect(pagerState.currentPage) {
        viewModel.setCurrentReviewPageIndex(pagerState.currentPage)
    }

    LaunchedEffect(savedPageIndex, scannedPages.size) {
        val target = savedPageIndex.coerceIn(0, scannedPages.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    var isRedactionMode by remember { mutableStateOf(false) }

    val filters = listOf(
        FilterOption("magic_color", "✨ Magic Color (Auto)"),
        FilterOption("bw", "🖨️ Crisp B&W Scan"),
        FilterOption("shadow_remove", "📄 Whiten & Clean"),
        FilterOption("high_contrast", "⚡ High Contrast"),
        FilterOption("grayscale", "🩶 Grayscale"),
        FilterOption("original", "📷 Original Photo"),
        FilterOption("lighten", "☀️ Lighten"),
        FilterOption("warm", "🕯️ Warm")
    )

    var showSaveDialog by remember { mutableStateOf(false) }
    var docTitle by remember {
        val categoryPrefix = currentPage.classification?.category?.nameEn ?: "Scan"
        mutableStateOf("$categoryPrefix ${SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())}")
    }
    var selectedPageFormat by remember {
        val defaultFormat = if (scannedPages.size == 2 && currentPage.classification?.isDoubleSidedExpected == true) {
            PageSizeFormat.ID_2UP_A4
        } else {
            PageSizeFormat.A4
        }
        mutableStateOf(defaultFormat)
    }
    var isSaving by remember { mutableStateOf(false) }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = {
                Text(
                    "Save Document",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = docTitle,
                        onValueChange = { docTitle = it },
                        label = { Text("Document Name") },
                        placeholder = { Text("e.g. Citizenship, Bill, Passport") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving && docTitle.isNotBlank(),
                    onClick = {
                        isSaving = true
                        viewModel.saveDocument(
                            title = docTitle.trim(),
                            pageSizeFormat = selectedPageFormat,
                            onSuccess = { docId ->
                                isSaving = false
                                showSaveDialog = false
                                onDocumentSaved(docId)
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryLight),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    } else {
                        Text("Save PDF", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isSaving) {
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Page ${currentPageIndex + 1} of ${scannedPages.size}" + (currentPage.sideLabel?.let { " ($it)" } ?: ""),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        currentPage.classification?.let {
                            Text(
                                text = "${it.category.nameEn} • ${it.category.nameNe}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { showSaveDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryLight),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save PDF", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quality Report Card Banner
            currentPage.qualityReport?.let { report ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (report.grade) {
                            "A" -> AppleGreen.copy(alpha = 0.12f)
                            "B" -> AppleBlue.copy(alpha = 0.12f)
                            "C" -> AppleOrange.copy(alpha = 0.15f)
                            else -> Color(0xFFFFEBEE)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (report.score >= 75) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (report.score >= 75) AppleGreen else AppleOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Scan Quality: ${report.score}/100 (Grade ${report.grade})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (report.score >= 75) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                            )
                            if (report.issues.isNotEmpty()) {
                                Text(
                                    text = report.issues.first().messageEn,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Swipeable Multi-Page Pager Preview
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isRedactionMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) { pageIdx ->
                val pageItem = scannedPages.getOrNull(pageIdx)
                var pagePreview by remember(pageIdx, pageItem?.filter, pageItem?.quad, pageItem?.redactions?.size) {
                    mutableStateOf<Bitmap?>(null)
                }

                LaunchedEffect(pageIdx, pageItem?.filter, pageItem?.quad, pageItem?.redactions?.size) {
                    if (pageItem != null) {
                        withContext(Dispatchers.Default) {
                            val warped = if (pageItem.quad != null) {
                                ImageProcessor.warpPerspective(pageItem.bitmap, pageItem.quad!!)
                            } else {
                                pageItem.bitmap
                            }
                            val filtered = ImageProcessor.applyFilter(warped, pageItem.filter)
                            val redacted = if (pageItem.redactions.isNotEmpty()) {
                                RedactionProcessor.applyRedactions(filtered, pageItem.redactions)
                            } else {
                                filtered
                            }
                            pagePreview = redacted
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (pagePreview != null) {
                        Image(
                            bitmap = pagePreview!!.asImageBitmap(),
                            contentDescription = "Preview page ${pageIdx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .pointerInput(isRedactionMode, pageIdx) {
                                    if (isRedactionMode) {
                                        detectTapGestures { offset ->
                                            val normX = (offset.x / size.width).coerceIn(0.1f, 0.9f)
                                            val normY = (offset.y / size.height).coerceIn(0.1f, 0.9f)
                                            val rect = android.graphics.RectF(
                                                normX - 0.15f,
                                                normY - 0.05f,
                                                normX + 0.15f,
                                                normY + 0.05f
                                            )
                                            viewModel.addRedaction(pageIdx, RedactionRect(rect))
                                        }
                                    }
                                }
                        )
                    } else {
                        CircularProgressIndicator(color = PrimaryLight)
                    }
                }
            }

            // Controls & Filters Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Multi-Page Thumbnails Navigation Strip (When multiple pages exist)
                if (scannedPages.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        itemsIndexed(scannedPages) { index, item ->
                            val isSelected = currentPageIndex == index
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 62.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 0.5.dp,
                                        color = if (isSelected) PrimaryLight else Color.LightGray,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        viewModel.setCurrentReviewPageIndex(index)
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    }
                            ) {
                                Image(
                                    bitmap = item.bitmap.asImageBitmap(),
                                    contentDescription = "Thumb ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(if (isSelected) PrimaryLight else Color.Black.copy(alpha = 0.6f))
                                        .padding(vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons Row (Crop, Redact, Add Page, Delete) with clear labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onNavigateToCrop(currentPageIndex) },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = strings.cropAction, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(strings.cropAction, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Redact Privacy Masking Toggle
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { isRedactionMode = !isRedactionMode },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (isRedactionMode) ApplePurple else MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Redact",
                                tint = if (isRedactionMode) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            if (strings.languageCode == "ne") "छोप्नुहोस्" else "Mask",
                            fontSize = 10.sp,
                            color = if (isRedactionMode) ApplePurple else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onNavigateToCamera,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.addPageAction, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(strings.addPageAction, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                viewModel.removePage(currentPageIndex)
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = strings.deletePageAction, tint = MaterialTheme.colorScheme.error)
                        }
                        Text(strings.deletePageAction, fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                    }
                }

                if (isRedactionMode) {
                    Text(
                        text = "🔒 Redaction Mode: Tap on document to mask sensitive numbers/photos",
                        fontSize = 11.sp,
                        color = ApplePurple,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Choices
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(filters) { filter ->
                        val isSelected = currentPage.filter == filter.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                viewModel.updatePageFilter(currentPageIndex, filter.id)
                            },
                            label = { Text(filter.name, fontSize = 12.sp) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }
    }
}
