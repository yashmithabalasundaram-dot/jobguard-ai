package com.jobguardai.jobguardai.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.MintGreenHighlight
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.utils.CustomWebTabHelper
import com.jobguardai.jobguardai.viewmodel.ApplicationViewModel
import com.jobguardai.jobguardai.viewmodel.ResumeViewModel
import com.jobguardai.jobguardai.viewmodel.VaultViewModel
import org.json.JSONObject
import java.io.File

private const val AUTOFILL_JS = """
(function() {
  if (!window.__jgInjected) {
    window.__jgInjected = true;
    function getLabelText(el) {
      var lbl = '';
      if (el.id) {
        var l = document.querySelector('label[for="' + el.id + '"]');
        if (l) lbl = l.innerText || '';
      }
      if (!lbl && el.closest) {
        var parentLbl = el.closest('label');
        if (parentLbl) lbl = parentLbl.innerText || '';
      }
      return (lbl + ' ' + (el.name || '') + ' ' + (el.id || '') + ' ' + (el.placeholder || '') + ' ' + (el.getAttribute('aria-label') || '') + ' ' + (el.autocomplete || '')).toLowerCase();
    }
    function classify(el) {
      if (!el) return 'other';
      if (el.type === 'file') return 'resume';
      var t = getLabelText(el);
      if (t.indexOf('resume') >= 0 || t.indexOf('cv') >= 0) return 'resume';
      if (t.indexOf('email') >= 0 || el.type === 'email') return 'email';
      if (t.indexOf('phone') >= 0 || t.indexOf('mobile') >= 0 || el.type === 'tel') return 'phone';
      if (t.indexOf('first') >= 0 && t.indexOf('name') >= 0) return 'first_name';
      if (t.indexOf('last') >= 0 && t.indexOf('name') >= 0) return 'last_name';
      if (t.indexOf('name') >= 0) return 'full_name';
      if (t.indexOf('age') >= 0 || t.indexOf('birth') >= 0) return 'age';
      if (t.indexOf('location') >= 0 || t.indexOf('city') >= 0 || t.indexOf('address') >= 0) return 'location';
      if (t.indexOf('cover') >= 0 || t.indexOf('summary') >= 0 || t.indexOf('why') >= 0 || el.tagName === 'TEXTAREA') return 'cover_letter';
      return 'other';
    }
    document.addEventListener('focusin', function(e) {
      var el = e.target;
      if (el && (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' || el.tagName === 'SELECT')) {
        window.__jgLastEl = el;
        var kind = classify(el);
        if (window.JobGuardAutofill) {
          window.JobGuardAutofill.onFieldFocused(kind, getLabelText(el).slice(0, 60));
        }
      }
    }, true);
    window.__jgSetNativeValue = function(el, val) {
      if (!el || val === undefined || val === null) return;
      var proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
      var desc = Object.getOwnPropertyDescriptor(proto, 'value');
      if (desc && desc.set) desc.set.call(el, val);
      else el.value = val;
      el.dispatchEvent(new Event('input', { bubbles: true }));
      el.dispatchEvent(new Event('change', { bubbles: true }));
    };
    window.__jgFillFocused = function(val) {
      var el = window.__jgLastEl || document.activeElement;
      window.__jgSetNativeValue(el, val);
    };
    window.__jgFillAll = function(data) {
      var els = document.querySelectorAll('input, textarea');
      var filled = 0;
      var missingMap = {};
      var hasFile = false;
      for (var i = 0; i < els.length; i++) {
        var el = els[i];
        if (el.type === 'hidden' || el.type === 'submit' || el.type === 'button' || el.disabled) continue;
        if (el.type === 'file') { hasFile = true; continue; }
        var kind = classify(el);
        if (kind === 'first_name') {
          if (data.first_name) { window.__jgSetNativeValue(el, data.first_name); filled++; }
          else missingMap['first_name'] = true;
        } else if (kind === 'last_name') {
          if (data.last_name) { window.__jgSetNativeValue(el, data.last_name); filled++; }
          else missingMap['last_name'] = true;
        } else if (kind === 'full_name') {
          if (data.full_name) { window.__jgSetNativeValue(el, data.full_name); filled++; }
          else missingMap['full_name'] = true;
        } else if (kind === 'email') {
          if (data.email) { window.__jgSetNativeValue(el, data.email); filled++; }
          else missingMap['email'] = true;
        } else if (kind === 'phone') {
          if (data.phone) { window.__jgSetNativeValue(el, data.phone); filled++; }
          else missingMap['phone'] = true;
        } else if (kind === 'age') {
          if (data.age) { window.__jgSetNativeValue(el, data.age); filled++; }
          else missingMap['age'] = true;
        } else if (kind === 'location') {
          if (data.location) { window.__jgSetNativeValue(el, data.location); filled++; }
          else missingMap['location'] = true;
        } else if (kind === 'cover_letter') {
          if (data.cover_letter) { window.__jgSetNativeValue(el, data.cover_letter); filled++; }
          else missingMap['cover_letter'] = true;
        }
      }
      if (window.JobGuardAutofill && window.JobGuardAutofill.onAutoFillReport) {
        window.JobGuardAutofill.onAutoFillReport(filled, JSON.stringify(Object.keys(missingMap)), hasFile);
      }
    };
  }
})();
"""

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun CareerPortalViewerScreen(
    navController: NavController,
    portalUrl: String,
    jobId: String,
    jobTitle: String = "",
    companyName: String = "",
    applicationViewModel: ApplicationViewModel = viewModel(),
    resumeViewModel: ResumeViewModel = viewModel(),
    vaultViewModel: VaultViewModel = viewModel()
) {
    val context = LocalContext.current
    val session = remember { SessionManager.getInstance(context) }
    val cleanUrl = remember(portalUrl, jobTitle, companyName) {
        resolveRoleSpecificPortalUrl(
            CustomWebTabHelper.normalizeUrl(portalUrl),
            jobTitle,
            companyName
        )
    }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var fullName by remember { mutableStateOf(session.getUserName().ifBlank { "Applicant" }) }
    val firstName = remember(fullName) { fullName.substringBefore(" ").ifBlank { fullName } }
    val lastName = remember(fullName) { fullName.substringAfter(" ", "").ifBlank { "" } }
    var email by remember { mutableStateOf(session.getUserEmail()) }
    var phone by remember { mutableStateOf(session.getUserPhone()) }
    var age by remember { mutableStateOf(session.getUserAge()) }
    var location by remember { mutableStateOf(session.getUserLocation()) }
    var draftCoverLetter by remember { mutableStateOf(session.getDraftCoverLetter()) }

    var missingFormFields by remember { mutableStateOf<List<String>>(emptyList()) }
    var showMissingFieldsDialog by remember { mutableStateOf(false) }
    var showAutoFilledConfirmDialog by remember { mutableStateOf(false) }
    var autoFilledFieldCount by remember { mutableStateOf(0) }
    var lastAutoFilledUrl by remember { mutableStateOf("") }

    val resume by resumeViewModel.selectedResume.collectAsState()
    val vaultDocs by vaultViewModel.documents.collectAsState()

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(cleanUrl) }
    var pageTitle by remember { mutableStateOf(jobTitle.ifBlank { "Official Career Portal" }) }
    var loadProgress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    // Smart Keyboard Suggestion state
    var focusedFieldType by remember { mutableStateOf("full_name") }
    var showResumePickerDialog by remember { mutableStateOf(false) }
    var pendingFileIntent by remember { mutableStateOf<Intent?>(null) }

    // Auto-detection state
    var showSubmissionDetectedDialog by remember { mutableStateOf(false) }
    var showManualConfirmationDialog by remember { mutableStateOf(false) }
    var submissionRecorded by remember { mutableStateOf(false) }

    val applications by applicationViewModel.applications.collectAsState()
    val targetApp = remember(applications, jobId) {
        applications.find { it.jobId == jobId || it.id == jobId }
    }

    var fileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uriResult = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            fileUploadCallback?.onReceiveValue(uriResult)
        } else {
            fileUploadCallback?.onReceiveValue(null)
        }
        fileUploadCallback = null
    }

    fun fillFocusedField(value: String) {
        if (value.isBlank()) {
            Toast.makeText(context, "No saved value yet — update it in Review & Apply or Profile", Toast.LENGTH_SHORT).show()
            return
        }
        val quoted = JSONObject.quote(value)
        webViewInstance?.evaluateJavascript("window.__jgFillFocused && window.__jgFillFocused($quoted);", null)
    }

    fun fillAllFields() {
        val json = JSONObject().apply {
            put("full_name", fullName)
            put("first_name", firstName)
            put("last_name", lastName)
            put("email", email)
            put("phone", phone)
            put("age", age)
            put("location", location)
            put("cover_letter", draftCoverLetter)
        }.toString()
        webViewInstance?.evaluateJavascript("window.__jgFillAll && window.__jgFillAll($json);", null)
        Toast.makeText(context, "Auto-filled your verified details!", Toast.LENGTH_SHORT).show()
    }

    fun attachSavedResumeToWebView() {
        val cb = fileUploadCallback
        if (cb == null) {
            // Trigger website's file input click if user tapped the Resume chip before clicking Attach on the page
            webViewInstance?.evaluateJavascript(
                "(function(){var f=document.querySelector('input[type=\"file\"]');if(f){f.click();}else{alert('Tap the Attach/Upload Resume button on the page first.');}})();",
                null
            )
            return
        }
        try {
            val r = resume
            val uriToAttach: Uri? = when {
                r != null && (r.fileUri.startsWith("content://") || r.fileUri.startsWith("file://")) -> {
                    Uri.parse(r.fileUri)
                }
                else -> {
                    val dir = File(context.cacheDir, "vault_docs").apply { mkdirs() }
                    val safeName = (r?.fileName ?: "JobGuard_Resume.txt").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val outFile = File(dir, safeName)
                    val content = r?.parsedText?.takeIf { it.isNotBlank() }
                        ?: "Resume: $fullName\nEmail: $email\nPhone: $phone\nLocation: $location\n\n$draftCoverLetter"
                    outFile.writeText(content)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }
            }
            if (uriToAttach != null) {
                cb.onReceiveValue(arrayOf(uriToAttach))
                fileUploadCallback = null
                showResumePickerDialog = false
                Toast.makeText(context, "Attached ${r?.fileName ?: "Saved Resume"}!", Toast.LENGTH_SHORT).show()
            } else {
                cb.onReceiveValue(null)
                fileUploadCallback = null
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Could not attach saved resume: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        } else {
            navController.popBackStack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            fileUploadCallback?.onReceiveValue(null)
            webViewInstance?.stopLoading()
            webViewInstance?.destroy()
            webViewInstance = null
        }
    }

    fun markApplicationAsSubmitted(notes: String = "Application completed on official employer portal") {
        val appId = targetApp?.id ?: jobId
        applicationViewModel.updateStatus(
            applicationId = appId,
            status = "Applied",
            statusNotes = notes
        ) { success, _ ->
            submissionRecorded = true
            if (success) {
                Toast.makeText(context, "Application tracked as Applied!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (pageTitle.isNotBlank()) pageTitle else "Official Career Portal",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (companyName.isNotBlank()) companyName else (Uri.parse(currentUrl).host ?: "Verified Portal"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (webViewInstance?.canGoBack() == true) {
                            webViewInstance?.goBack()
                        } else {
                            navController.popBackStack()
                        }
                    }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        hasError = false
                        webViewInstance?.reload()
                    }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                    IconButton(onClick = { CustomWebTabHelper.openCustomTab(context, currentUrl) }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in Chrome", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepTealPrimary)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                // Smart Keyboard Suggestion Bar (sits right above the keyboard when typing!)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFF1F5FF),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary context suggestion chip for the currently focused input box
                        when (focusedFieldType) {
                            "first_name" -> SuggestionChip("👤 First: $firstName") { fillFocusedField(firstName) }
                            "last_name" -> if (lastName.isNotBlank()) SuggestionChip("👤 Last: $lastName") { fillFocusedField(lastName) }
                            "full_name" -> SuggestionChip("👤 Name: $fullName") { fillFocusedField(fullName) }
                            "email" -> if (email.isNotBlank()) SuggestionChip("✉️ $email") { fillFocusedField(email) }
                            "phone" -> if (phone.isNotBlank()) SuggestionChip("📞 $phone") { fillFocusedField(phone) }
                            "age" -> if (age.isNotBlank()) SuggestionChip("🎂 Age: $age") { fillFocusedField(age) }
                            "location" -> if (location.isNotBlank()) SuggestionChip("📍 $location") { fillFocusedField(location) }
                            "cover_letter" -> if (draftCoverLetter.isNotBlank()) SuggestionChip("📝 Fill Cover Letter") { fillFocusedField(draftCoverLetter) }
                            else -> SuggestionChip("👤 $fullName") { fillFocusedField(fullName) }
                        }

                        // Always show quick Resume Attach chip + Auto-Fill All chip
                        SuggestionChip("📄 Resume: ${resume?.fileName ?: "Attach PDF"}", highlight = true) {
                            attachSavedResumeToWebView()
                        }
                        SuggestionChip("✨ Auto-Fill All") { fillAllFields() }

                        if (email.isNotBlank() && focusedFieldType != "email") {
                            SuggestionChip("✉️ $email") { fillFocusedField(email) }
                        }
                        if (phone.isNotBlank() && focusedFieldType != "phone") {
                            SuggestionChip("📞 $phone") { fillFocusedField(phone) }
                        }
                        if (age.isNotBlank() && focusedFieldType != "age") {
                            SuggestionChip("🎂 Age: $age") { fillFocusedField(age) }
                        }
                    }
                }

                // Persistent bottom confirmation bar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showManualConfirmationDialog = true },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (submissionRecorded) "Application Confirmed" else "I Submitted on Portal",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { CustomWebTabHelper.openCustomTab(context, currentUrl) },
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = "Open Chrome", fontSize = 11.sp, color = DeepTealPrimary)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.WHITE)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            allowFileAccess = true
                            allowContentAccess = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36 JobGuardAI/1.1"
                        }

                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onFieldFocused(fieldType: String, label: String) {
                                mainHandler.post {
                                    focusedFieldType = fieldType
                                }
                            }

                            @JavascriptInterface
                            fun onAutoFillReport(filledCount: Int, missingJson: String, hasFile: Boolean) {
                                mainHandler.post {
                                    autoFilledFieldCount = filledCount
                                    val missingList = mutableListOf<String>()
                                    try {
                                        val arr = org.json.JSONArray(missingJson)
                                        for (idx in 0 until arr.length()) {
                                            val k = arr.optString(idx)
                                            if (k.isNotBlank()) missingList.add(k)
                                        }
                                    } catch (_: Exception) { }
                                    missingFormFields = missingList
                                    if (missingList.isNotEmpty() && !showMissingFieldsDialog) {
                                        showMissingFieldsDialog = true
                                    } else if (filledCount > 0 && !showAutoFilledConfirmDialog && !submissionRecorded) {
                                        showAutoFilledConfirmDialog = true
                                    }
                                }
                            }
                        }, "JobGuardAutofill")

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                hasError = false
                                url?.let { currentUrl = it }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                view?.evaluateJavascript(AUTOFILL_JS, null)
                                url?.let {
                                    currentUrl = it
                                    if (it != lastAutoFilledUrl) {
                                        lastAutoFilledUrl = it
                                        mainHandler.postDelayed({ fillAllFields() }, 650L)
                                    }
                                    val lower = it.lowercase()
                                    val isSubmitted = lower.contains("thank") ||
                                            lower.contains("confirmation") ||
                                            lower.contains("success") ||
                                            lower.contains("submitted") ||
                                            lower.contains("application-received") ||
                                            lower.contains("apply/complete")

                                    if (isSubmitted && !submissionRecorded && !showSubmissionDetectedDialog) {
                                        showSubmissionDetectedDialog = true
                                        markApplicationAsSubmitted("Auto-detected submission completion on official career portal")
                                    }
                                }
                            }

                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    hasError = true
                                    errorMessage = error?.description?.toString() ?: "Failed to load page"
                                }
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val reqUrl = request?.url?.toString() ?: return false
                                return if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                                    false
                                } else {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(reqUrl)))
                                    } catch (_: Exception) { }
                                    true
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress / 100f
                                if (newProgress >= 100) isLoading = false
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                super.onReceivedTitle(view, title)
                                if (!title.isNullOrBlank() && !title.startsWith("http")) {
                                    pageTitle = title
                                }
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                fileUploadCallback?.onReceiveValue(null)
                                fileUploadCallback = filePathCallback
                                pendingFileIntent = try {
                                    fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                        type = "*/*"
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                    }
                                } catch (_: Exception) {
                                    Intent(Intent.ACTION_GET_CONTENT).apply {
                                        type = "*/*"
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                    }
                                }
                                showResumePickerDialog = true
                                return true
                            }
                        }

                        loadUrl(cleanUrl)
                        webViewInstance = this
                    }
                }
            )

            AnimatedVisibility(visible = isLoading, modifier = Modifier.align(Alignment.TopCenter)) {
                LinearProgressIndicator(
                    progress = { loadProgress },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = AccentGreen,
                    trackColor = Color.LightGray.copy(alpha = 0.3f)
                )
            }

            if (hasError) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "Portal Loading Notice", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = errorMessage.ifBlank { "The career portal took longer than expected to respond." }, fontSize = 13.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { hasError = false; webViewInstance?.reload() }, colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)) { Text("Retry") }
                            OutlinedButton(onClick = { CustomWebTabHelper.openCustomTab(context, currentUrl) }) { Text("Open in Chrome", color = DeepTealPrimary) }
                        }
                    }
                }
            }
        }
    }

    // 1-Tap Saved Resume & Office Vault Picker when user touches "Attach Resume" on the website
    if (showResumePickerDialog) {
        AlertDialog(
            onDismissRequest = {
                showResumePickerDialog = false
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = null
            },
            containerColor = Color.White,
            title = { Text("Attach Resume File", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tap your saved resume to attach it directly to the website:", fontSize = 12.sp, color = TextSecondary)

                    // Saved Profile Resume
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { attachSavedResumeToWebView() },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MintGreenHighlight),
                        border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.3f))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = EmeraldSecondary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(resume?.fileName ?: "Saved Profile Resume.pdf", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                Text("JobGuard AI Saved Resume • Tap to Attach", fontSize = 11.sp, color = EmeraldSecondary)
                            }
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = EmeraldSecondary)
                        }
                    }

                    // Office Vault Documents (if any)
                    vaultDocs.take(3).forEach { doc ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                vaultViewModel.downloadAndOpen(context, doc) { file, err ->
                                    if (file != null) {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        fileUploadCallback?.onReceiveValue(arrayOf(uri))
                                        fileUploadCallback = null
                                        showResumePickerDialog = false
                                        Toast.makeText(context, "Attached ${doc.title}!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, err ?: "Failed to attach", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                                    Text("Office Vault • ${doc.category}", fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                        }
                    }

                    // Browse Phone Storage fallback
                    OutlinedButton(
                        onClick = {
                            showResumePickerDialog = false
                            val intent = pendingFileIntent ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "*/*"
                                addCategory(Intent.CATEGORY_OPENABLE)
                            }
                            try {
                                filePickerLauncher.launch(intent)
                            } catch (_: Exception) {
                                fileUploadCallback?.onReceiveValue(null)
                                fileUploadCallback = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepTealPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse Device Storage", fontSize = 12.sp, color = DeepTealPrimary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showResumePickerDialog = false
                    fileUploadCallback?.onReceiveValue(null)
                    fileUploadCallback = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showSubmissionDetectedDialog) {
        AlertDialog(
            onDismissRequest = { showSubmissionDetectedDialog = false },
            icon = { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(36.dp)) },
            title = { Text(text = "Application Submission Detected!", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary) },
            text = {
                Text(
                    text = "JobGuard AI detected your application confirmation on ${companyName.ifBlank { "the official portal" }}. Your Application Tracker status has been updated to \"Applied\"!",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmissionDetectedDialog = false
                        navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                            popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) { Text("Go to Tracker") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSubmissionDetectedDialog = false }) { Text("Stay on Portal", color = DeepTealPrimary) }
            }
        )
    }

    if (showManualConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showManualConfirmationDialog = false },
            icon = { Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(36.dp)) },
            title = { Text(text = "Confirm Portal Submission", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary) },
            text = {
                Text(
                    text = "Did you complete and submit your application on ${companyName.ifBlank { "the official portal" }}? Confirming will update your progress in the Application Tracker to \"Applied\".",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showManualConfirmationDialog = false
                        markApplicationAsSubmitted("User manually confirmed submission on career portal")
                        navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                            popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) { Text("Yes, I Submitted") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showManualConfirmationDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showMissingFieldsDialog) {
        AlertDialog(
            onDismissRequest = { showMissingFieldsDialog = false },
            icon = { Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(34.dp)) },
            title = { Text(text = "AI Needs Missing Details", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This portal asks for details we don't have saved yet. Enter them below and AI will automatically fill them into the form:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    if (missingFormFields.any { it in listOf("full_name", "first_name", "last_name") }) {
                        androidx.compose.material3.OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ("email" in missingFormFields) {
                        androidx.compose.material3.OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ("phone" in missingFormFields) {
                        androidx.compose.material3.OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ("age" in missingFormFields) {
                        androidx.compose.material3.OutlinedTextField(
                            value = age,
                            onValueChange = { age = it },
                            label = { Text("Age", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ("location" in missingFormFields) {
                        androidx.compose.material3.OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("City / Location", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if ("cover_letter" in missingFormFields) {
                        androidx.compose.material3.OutlinedTextField(
                            value = draftCoverLetter,
                            onValueChange = { draftCoverLetter = it },
                            label = { Text("Cover Letter / Summary", fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        session.saveAutofillDetails(
                            fullName = fullName,
                            email = email,
                            phone = phone,
                            age = age,
                            location = location,
                            coverLetter = draftCoverLetter
                        )
                        showMissingFieldsDialog = false
                        fillAllFields()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) { Text("Save & AI Fill") }
            },
            dismissButton = {
                TextButton(onClick = { showMissingFieldsDialog = false }) {
                    Text("Later", color = TextSecondary)
                }
            }
        )
    }

    if (showAutoFilledConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showAutoFilledConfirmDialog = false },
            icon = { Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(34.dp)) },
            title = { Text(text = "AI Auto-Filled Your Form", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary) },
            text = {
                Text(
                    text = "JobGuard AI automatically filled $autoFilledFieldCount field(s) with your verified details. Please review the form on the page, submit it, and tap Confirm & Apply below.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAutoFilledConfirmDialog = false
                        markApplicationAsSubmitted("User confirmed AI auto-filled application")
                        navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                            popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) { Text("Confirm & Apply") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAutoFilledConfirmDialog = false }) {
                    Text("Review on Page", color = DeepTealPrimary)
                }
            }
        )
    }
}

@Composable
private fun SuggestionChip(
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (highlight) EmeraldSecondary else Color.White,
        border = BorderStroke(1.dp, if (highlight) EmeraldSecondary else BorderColor),
        shadowElevation = 1.dp
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) Color.White else DeepTealPrimary,
            maxLines = 1
        )
    }
}

private fun resolveRoleSpecificPortalUrl(rawUrl: String, jobTitle: String, companyName: String): String {
    val lower = rawUrl.lowercase()
    val query = Uri.encode(jobTitle.ifBlank { companyName }.trim())
    return when {
        lower.contains("careers.microsoft.com") && !lower.contains("/job/") && !lower.contains("q=") ->
            "https://jobs.careers.microsoft.com/global/en/search?q=$query"
        lower.contains("careers.google.com") && !lower.contains("q=") && !lower.contains("/jobs/results/") ->
            "https://www.google.com/about/careers/applications/jobs/results/?q=$query"
        lower.contains("automattic.com/work-with-us") && !lower.contains("#") ->
            "https://automattic.com/work-with-us/#open-positions"
        lower.contains("amazon.jobs") && !lower.contains("/jobs/") && !lower.contains("base_query=") ->
            "https://www.amazon.jobs/en/search?base_query=$query"
        lower.contains("metacareers.com") && !lower.contains("/jobs/") && !lower.contains("q=") ->
            "https://www.metacareers.com/jobs?q=$query"
        lower.contains("jobs.apple.com") && !lower.contains("/details/") && !lower.contains("search=") ->
            "https://jobs.apple.com/en-us/search?search=$query"
        else -> rawUrl
    }
}
