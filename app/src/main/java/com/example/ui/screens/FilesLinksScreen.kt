package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.LinkEntity
import com.example.ui.components.AssistantCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FileTypeBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SearchBarField
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesLinksScreen(
    attachments: List<AttachmentEntity>,
    links: List<LinkEntity>,
    onBack: () -> Unit,
    onAttachLocalFile: (Long, Uri) -> Unit,
    onAddManualDocument: (Uri) -> Unit
) {
    val context = LocalContext.current
    val design = LocalAppDesignStyle.current
    var activeTab by remember { mutableStateOf("FILES") } // FILES, LINKS
    var typeFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var targetAttachmentId by remember { mutableStateOf<Long?>(null) }

    val linkFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val targetId = targetAttachmentId
            if (targetId != null) {
                onAttachLocalFile(targetId, uri)
            } else {
                onAddManualDocument(uri)
            }
        }
        targetAttachmentId = null
    }

    val filteredFiles = remember(attachments, typeFilter, searchQuery) {
        attachments.filter { a ->
            val matchType = typeFilter == "ALL" || a.fileType.equals(typeFilter, ignoreCase = true)
            val matchQ = searchQuery.isBlank() ||
                a.filename.contains(searchQuery, ignoreCase = true) ||
                a.groupName.contains(searchQuery, ignoreCase = true) ||
                a.senderName.contains(searchQuery, ignoreCase = true)
            matchType && matchQ
        }
    }

    val filteredLinks = remember(links, typeFilter, searchQuery) {
        links.filter { l ->
            val matchType = typeFilter == "ALL" || l.linkType.equals(typeFilter, ignoreCase = true)
            val matchQ = searchQuery.isBlank() ||
                l.url.contains(searchQuery, ignoreCase = true) ||
                l.groupName.contains(searchQuery, ignoreCase = true) ||
                l.title.contains(searchQuery, ignoreCase = true)
            matchType && matchQ
        }
    }

    val timeFmt = SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Files & Links",
                onBack = onBack,
                testTag = "files_topbar",
                actions = {
                    IconButton(onClick = {
                        targetAttachmentId = null
                        linkFileLauncher.launch(arrayOf("*/*"))
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Link local file via Storage Access Framework")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Tabs matching Screen 6 in collage: Files (N) | Links (N)
            Surface(
                shape = design.buttonShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    val filesSelected = activeTab == "FILES"
                    Surface(
                        shape = design.buttonShape,
                        color = if (filesSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(design.buttonShape)
                            .clickable {
                                activeTab = "FILES"
                                typeFilter = "ALL"
                            }
                            .testTag("tab_files")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = "Files (${attachments.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (filesSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val linksSelected = activeTab == "LINKS"
                    Surface(
                        shape = design.buttonShape,
                        color = if (linksSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(design.buttonShape)
                            .clickable {
                                activeTab = "LINKS"
                                typeFilter = "ALL"
                            }
                            .testTag("tab_links")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = "Links (${links.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (linksSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = if (activeTab == "FILES") "Search PDFs, docs, images..." else "Search URLs, meeting links, maps...",
                testTag = "files_search_field"
            )

            val chips = if (activeTab == "FILES") {
                listOf("ALL", "PDF", "DOC", "PPT", "XLS", "IMG", "VID", "AUD", "ARC")
            } else {
                listOf("ALL", "MEET", "MAP", "URL")
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { chip ->
                    FilterChip(
                        selected = typeFilter == chip,
                        onClick = { typeFilter = chip },
                        label = { Text(chip) }
                    )
                }
            }

            if (activeTab == "FILES") {
                if (filteredFiles.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.AttachFile,
                        title = "No Shared Files Indexed",
                        subtitle = "Filenames exposed in WhatsApp notifications appear here. You can link any local document via Android Storage Access Framework to inspect PDFs.",
                        actionLabel = "Select Local Document",
                        onAction = {
                            targetAttachmentId = null
                            linkFileLauncher.launch(arrayOf("application/pdf", "text/*", "*/*"))
                        }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredFiles, key = { it.id }) { att ->
                            AssistantCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FileTypeBadge(att.fileType)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.filename,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${att.groupName} • ${att.sizeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${att.senderName} • ${timeFmt.format(Date(att.timestamp))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        att.extractedTextPreview?.let { preview ->
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (att.isLocallyAccessible && att.fileUri != null) {
                                                val parsedUri = Uri.parse(att.fileUri)
                                                val mimeType = context.contentResolver.getType(parsedUri) ?: "*/*"
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(parsedUri, mimeType)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(intent, "Open ${att.filename}"))
                                                }
                                            } else {
                                                targetAttachmentId = att.id
                                                linkFileLauncher.launch(arrayOf("*/*"))
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (att.isLocallyAccessible) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.FolderOpen,
                                            contentDescription = if (att.isLocallyAccessible) "Open linked file" else "Link local file via SAF"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredLinks.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Link,
                        title = "No Shared Links Captured",
                        subtitle = "URLs, Google Meet/Zoom invites, and Maps links from notifications are indexed here automatically."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredLinks, key = { it.id }) { link ->
                            AssistantCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FileTypeBadge(link.linkType)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(link.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = link.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${link.groupName} • ${link.senderName} • ${timeFmt.format(Date(link.timestamp))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open link")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
