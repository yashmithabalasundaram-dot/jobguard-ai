package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.SnippetFolder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.data.remote.OfficeDocumentDto
import com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.MintGreenHighlight
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningRed
import com.jobguardai.jobguardai.viewmodel.VaultViewModel

private val vaultCategories = listOf(
    "All", "Offer Letter", "Payslip", "Experience Letter", "Other Documents", "ID / KYC", "Certificate", "Tax / PF"
)

@Composable
fun OfficeVaultScreen(
    navController: NavController,
    vaultViewModel: VaultViewModel = viewModel()
) {
    val context = LocalContext.current
    val documents by vaultViewModel.documents.collectAsState()
    val isLoading by vaultViewModel.isLoading.collectAsState()
    val isUploading by vaultViewModel.isUploading.collectAsState()
    val selectedCategory by vaultViewModel.selectedCategory.collectAsState()
    val errorMessage by vaultViewModel.errorMessage.collectAsState()

    var showUploadDialog by remember { mutableStateOf(false) }
    var docToDelete by remember { mutableStateOf<OfficeDocumentDto?>(null) }

    var pendingTitle by remember { mutableStateOf("") }
    var pendingCategory by remember { mutableStateOf("Offer Letter") }
    var pendingNotes by remember { mutableStateOf("") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            showUploadDialog = true
        }
    }

    val currentTab by MainTabCoordinator.currentTab.collectAsState()
    LaunchedEffect(currentTab) {
        if (currentTab == 4) {
            vaultViewModel.loadDocuments()
        }
    }

    val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
    val headerClr = if (isDark) androidx.compose.ui.graphics.Color.White else TextPrimary
    val subClr = if (isDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f) else TextSecondary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (!navController.popBackStack()) {
                        MainTabCoordinator.selectTab(0)
                    }
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = headerClr
                    )
                }
                Column {
                    Text(
                        text = "Office Document Vault",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = headerClr
                    )
                    Text(
                        text = "AES-256-GCM Encrypted Cloud Backup",
                        fontSize = 11.sp,
                        color = subClr
                    )
                }
            }
            IconButton(onClick = { vaultViewModel.loadDocuments() }) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = headerClr)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Security Banner + Upload Action
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(
                                            EmeraldSecondary.copy(alpha = 0.16f),
                                            com.jobguardai.jobguardai.ui.theme.FreshTealAccent.copy(alpha = 0.22f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SnippetFolder,
                                contentDescription = "Office Files",
                                tint = EmeraldSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Safe & Loss-Proof Backup", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Text("Store Offer Letters, Payslips & IDs encrypted", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        pendingTitle = ""
                        pendingNotes = ""
                        pendingUri = null
                        filePicker.launch(arrayOf("application/pdf", "image/*", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "*/*"))
                    },
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isUploading) "Encrypting & Saving..." else "Save New Office Document",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            vaultCategories.forEach { cat ->
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { vaultViewModel.selectCategory(cat) },
                    label = { Text(cat, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldSecondary,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading && documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else if (!errorMessage.isNullOrBlank() && documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = errorMessage!!,
                        color = Color(0xFFFCA5A5),
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { vaultViewModel.loadDocuments() },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                    ) {
                        Text("Retry")
                    }
                }
            }
        } else if (documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = "Your Office Vault is empty.\nTap \"Save New Office Document\" to back up files safely.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(documents, key = { it.id }) { doc ->
                    VaultDocumentCard(
                        doc = doc,
                        onOpen = {
                            Toast.makeText(context, "Decrypting document...", Toast.LENGTH_SHORT).show()
                            vaultViewModel.downloadAndOpen(context, doc) { file, err ->
                                if (file != null) {
                                    try {
                                        val contentUri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(contentUri, doc.mime_type.ifBlank { "*/*" })
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Open ${doc.title}"))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Saved decrypted file to cache: ${file.name}", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    Toast.makeText(context, err ?: "Failed to open", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onDelete = { docToDelete = doc }
                    )
                }
            }
        }
    }

    // Upload Metadata Confirmation Dialog
    if (showUploadDialog && pendingUri != null) {
        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            containerColor = Color.White,
            title = { Text("Save to Office Vault", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pendingTitle,
                        onValueChange = { pendingTitle = it },
                        label = { Text("Document Name (e.g. Offer Letter)") },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vaultCategories.drop(1).forEach { cat ->
                            FilterChip(
                                selected = pendingCategory == cat,
                                onClick = { pendingCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pendingNotes,
                        onValueChange = { pendingNotes = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = pendingUri ?: return@Button
                        showUploadDialog = false
                        vaultViewModel.uploadDocument(
                            context = context,
                            uri = uri,
                            title = pendingTitle.ifBlank { "Office Document" },
                            category = pendingCategory,
                            notes = pendingNotes
                        ) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) {
                    Text("Encrypt & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUploadDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    if (docToDelete != null) {
        AlertDialog(
            onDismissRequest = { docToDelete = null },
            containerColor = Color.White,
            title = { Text("Delete Document?", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("Permanently remove \"${docToDelete?.title}\" from your encrypted Office Vault?") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = docToDelete?.id ?: return@Button
                        docToDelete = null
                        vaultViewModel.deleteDocument(id) { ok ->
                            Toast.makeText(context, if (ok) "Deleted from Vault" else "Delete failed", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { docToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun VaultDocumentCard(
    doc: OfficeDocumentDto,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeLabel = when {
        doc.file_size >= 1024 * 1024 -> String.format("%.1f MB", doc.file_size / (1024.0 * 1024.0))
        doc.file_size >= 1024 -> "${doc.file_size / 1024} KB"
        else -> "${doc.file_size} B"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MintGreenHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dateTag = doc.created_at.take(10).takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                    Text(
                        text = "${doc.category} • $sizeLabel$dateTag",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = WarningRed)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AccentGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AES-256 Encrypted", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                }

                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("View / Restore", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DeepTealPrimary)
                }
            }
        }
    }
}
