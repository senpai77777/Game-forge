package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScriptFile
import com.example.data.model.ScriptLanguage
import com.example.ui.components.StudioBadge
import com.example.ui.theme.AmberForge
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint

private val CODE_KEYWORDS = setOf(
    "func", "var", "const", "let", "if", "else", "elif", "return", "extends", "export",
    "class", "public", "private", "fun", "val", "def", "import", "from", "void", "for",
    "while", "true", "false", "null", "None", "and", "or", "not", "in", "new", "async", "await"
)

@Composable
fun CodeEditorPanel(
    scripts: List<ScriptFile>,
    selectedScriptId: String?,
    onSelectScript: (String) -> Unit,
    onUpdateContent: (String, String) -> Unit,
    onAddScript: (String, ScriptLanguage) -> Unit,
    onDeleteScript: (String) -> Unit,
    onSaveNow: () -> Unit,
    onToast: (String) -> Unit,
) {
    val activeScript = scripts.firstOrNull { it.id == selectedScriptId } ?: scripts.firstOrNull()
    val clipboard = LocalClipboardManager.current

    var localText by remember(activeScript?.id) { mutableStateOf(activeScript?.content.orEmpty()) }
    val undoStack = remember(activeScript?.id) { mutableStateListOf<String>() }
    val redoStack = remember(activeScript?.id) { mutableStateListOf<String>() }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(activeScript?.id, activeScript?.content) {
        if (activeScript != null && activeScript.content != localText && undoStack.isEmpty()) {
            localText = activeScript.content
        }
    }

    val warnings = remember(localText) {
        computeBasicDiagnostics(localText)
    }

    val matchCount = remember(localText, searchQuery) {
        if (searchQuery.isBlank()) 0
        else Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(localText).count()
    }

    val lines = remember(localText) { localText.split('\n').size.coerceAtLeast(1) }

    val highlightTransformation = remember(searchQuery) {
        VisualTransformation { text ->
            TransformedText(highlightCode(text.text, searchQuery), OffsetMapping.Identity)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // File Explorer Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scripts.forEach { sc ->
                    val selected = sc.id == activeScript?.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricPurple.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (selected) ElectricPurple else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable { onSelectScript(sc.id) }
                    ) {
                        Text(
                            sc.fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ElectricPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "New Script", tint = ElectricBlue)
            }
        }

        if (activeScript == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No scripts in this project yet.", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showAddDialog = true }) { Text("Create Script") }
                }
            }
            return
        }

        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StudioBadge(activeScript.language.label.uppercase(), ElectricBlue)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearch = !showSearch }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                }
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(localText)
                            localText = undoStack.removeAt(undoStack.lastIndex)
                            onUpdateContent(activeScript.id, localText)
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(localText)
                            localText = redoStack.removeAt(redoStack.lastIndex)
                            onUpdateContent(activeScript.id, localText)
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                IconButton(onClick = {
                    clipboard.setText(AnnotatedString(localText))
                    onToast("Copied ${activeScript.fileName}")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                }
                IconButton(onClick = {
                    onUpdateContent(activeScript.id, localText)
                    onSaveNow()
                    onToast("Saved ${activeScript.fileName}")
                }) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save", tint = NeonMint)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralError)
                }
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Find in file...") },
                suffix = { if (searchQuery.isNotBlank()) Text("$matchCount hits", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Honest editing/export label
        Text(
            "Editing & export mode — scripts are syntax-highlighted for review and exported in ZIP (not executed natively on device).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Code Surface with line numbers gutter
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF090C14),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .padding(end = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    for (i in 1..lines) {
                        Text(
                            text = i.toString(),
                            style = TextStyle(
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                color = Color(0xFF475569)
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    BasicTextField(
                        value = localText,
                        onValueChange = { next ->
                            if (undoStack.size >= 25) undoStack.removeAt(0)
                            undoStack.add(localText)
                            redoStack.clear()
                            localText = next
                            onUpdateContent(activeScript.id, next)
                        },
                        textStyle = TextStyle(
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFFE2E8F0)
                        ),
                        cursorBrush = SolidColor(ElectricBlue),
                        visualTransformation = highlightTransformation,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Static Diagnostics Bar
        if (warnings.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AmberForge.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberForge.copy(alpha = 0.45f))
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberForge, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(warnings.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = AmberForge)
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("gameplay") }
        var lang by remember { mutableStateOf(ScriptLanguage.GDSCRIPT) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Script File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("File name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Language", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScriptLanguage.entries.forEach { l ->
                            FilterChip(
                                selected = l == lang,
                                onClick = { lang = l },
                                label = { Text(l.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddScript(name, lang)
                    showAddDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm && activeScript != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${activeScript.fileName}?") },
            text = { Text("This script file will be removed from the project.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteScript(activeScript.id)
                    showDeleteConfirm = false
                }) { Text("Delete", color = CoralError) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

private fun highlightCode(source: String, search: String): AnnotatedString = buildAnnotatedString {
    append(source)
    // Highlight comments
    Regex("(#|//)[^\\n]*").findAll(source).forEach { m ->
        addStyle(SpanStyle(color = Color(0xFF64748B)), m.range.first, m.range.last + 1)
    }
    // Highlight strings
    Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(source).forEach { m ->
        addStyle(SpanStyle(color = Color(0xFF34D399)), m.range.first, m.range.last + 1)
    }
    // Highlight numbers
    Regex("\\b\\d+(\\.\\d+)?\\b").findAll(source).forEach { m ->
        addStyle(SpanStyle(color = Color(0xFFFBBF24)), m.range.first, m.range.last + 1)
    }
    // Highlight keywords
    Regex("\\b[A-Za-z_][A-Za-z0-9_]*\\b").findAll(source).forEach { m ->
        if (m.value in CODE_KEYWORDS) {
            addStyle(SpanStyle(color = Color(0xFFA78BFA), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
    }
    // Highlight search hits
    if (search.isNotBlank()) {
        Regex(Regex.escape(search), RegexOption.IGNORE_CASE).findAll(source).forEach { m ->
            addStyle(SpanStyle(background = Color(0xFF0284C7), color = Color.White), m.range.first, m.range.last + 1)
        }
    }
}

private fun computeBasicDiagnostics(code: String): List<String> {
    val issues = mutableListOf<String>()
    if (code.isBlank()) {
        issues.add("File is empty")
        return issues
    }
    val openParen = code.count { it == '(' }
    val closeParen = code.count { it == ')' }
    if (openParen != closeParen) issues.add("Unbalanced parentheses ($openParen vs $closeParen)")
    val openBrace = code.count { it == '{' }
    val closeBrace = code.count { it == '}' }
    if (openBrace != closeBrace) issues.add("Unbalanced braces ($openBrace vs $closeBrace)")
    return issues
}
