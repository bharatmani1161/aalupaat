package org.aalupaat.home

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private data class Entry(val id: String, val name: String, val mime: String, val size: Long?, val flags:Int)

@Composable
internal fun FilesPanel(close: () -> Unit) {
    val context = LocalContext.current
    var tree by rememberSaveable { mutableStateOf<String?>(null) }
    var path by rememberSaveable { mutableStateOf<List<String>>(arrayListOf()) }
    var query by rememberSaveable { mutableStateOf("") }
    var entries by remember { mutableStateOf(emptyList<Entry>()) }
    val scope=rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var proposed by remember { mutableStateOf("") }
    var changing by remember { mutableStateOf(false) }
    var copyEntry by remember { mutableStateOf<Entry?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            copyEntry = null
            tree = uri.toString()
            path = arrayListOf(DocumentsContract.getTreeDocumentId(uri))
            query = ""
        }
    }
    val parent = path.lastOrNull()
    fun back() {
        if (path.size <= 1) close() else path = ArrayList(path.dropLast(1))
        query = ""
    }
    BackHandler { back() }
    LaunchedEffect(tree, parent,revision) {
        val root = tree?.let(Uri::parse) ?: return@LaunchedEffect
        if (parent == null) return@LaunchedEffect
        entries = emptyList()
        error = false
        busy = true
        try {
            entries = withContext(Dispatchers.IO) {
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, parent)
                val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE,Document.COLUMN_FLAGS)
                val cursor = context.contentResolver.query(children, columns, null, null, null)
                    ?: throw java.io.IOException("Directory unavailable")
                cursor.use {
                    buildList {
                        while (it.moveToNext()) {
                            ensureActive()
                            val id = it.getString(0) ?: continue
                            add(Entry(id,it.getString(1) ?: id,it.getString(2) ?: "application/octet-stream",if(it.isNull(3)) null else it.getLong(3),it.getInt(4)))
                        }
                    }
                }.distinctBy { it.id }.sortedWith(compareBy<Entry> { it.mime != Document.MIME_TYPE_DIR }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = true }
        finally { busy = false }
    }
    editing?.let { file ->
        AlertDialog(onDismissRequest={if(!changing) editing=null},
            title={Text(stringResource(if(deleting) R.string.delete_file else R.string.rename_file))},
            text={
                if(deleting) Text(stringResource(R.string.delete_confirm,file.name))
                else OutlinedTextField(proposed,{proposed=it},label={Text(stringResource(R.string.file_name))},singleLine=true)
            },
            dismissButton={TextButton(enabled=!changing,onClick={editing=null}){Text(stringResource(R.string.dismiss))}},
            confirmButton={ TextButton(enabled=!changing && (deleting || (org.aalupaat.core.Storage.safeName(proposed) && proposed!=file.name)),onClick={
                val uri=DocumentsContract.buildDocumentUriUsingTree(Uri.parse(tree),file.id)
                changing=true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if(deleting) {
                                if(!DocumentsContract.deleteDocument(context.contentResolver,uri)) throw java.io.IOException("Delete declined")
                            } else {
                                // SAF providers own display-name uniqueness and conflict handling.
                                if(entries.any { it.id!=file.id && it.name.equals(proposed,true) }) throw java.io.IOException("Name conflict")
                                if(DocumentsContract.renameDocument(context.contentResolver,uri,proposed)==null) throw java.io.IOException("Rename declined")
                            }
                        }
                        copyEntry=null
                        revision++
                    } catch(e:CancellationException){throw e}
                    catch(e:Exception){error=true}
                    finally { changing=false; editing=null }
                }
            }) { Text(stringResource(if(deleting) R.string.delete_file else R.string.rename_file)) } })
    }
    Scaffold(bottomBar={
        copyEntry?.let { file ->
            Surface(tonalElevation=3.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=16.dp)) {
                    Text(file.name,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    key(tree,file.id) {
                        CopyFileButton(DocumentsContract.buildDocumentUriUsingTree(Uri.parse(tree),file.id),file.name,file.mime,file.size)
                    }
                    TextButton(onClick={copyEntry=null}) { Text(stringResource(R.string.dismiss)) }
                }
            }
        }
    }) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets).imePadding(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            item { TextButton(onClick={back()}) { Text(stringResource(R.string.back)) } }
            item { Text(stringResource(R.string.files),style=MaterialTheme.typography.headlineMedium) }
            item { Button(onClick={try { choose.launch(null) } catch(e:Exception){error=true}}) { Text(stringResource(R.string.choose_folder)) } }
            if(parent != null) item {
                OutlinedTextField(query,{query=it},label={Text(stringResource(R.string.search_files))},singleLine=true,modifier=Modifier.fillMaxWidth())
            }
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (error) item { Text(stringResource(R.string.file_error)) }
            val shown = entries.filter { it.name.contains(query,ignoreCase=true) }
            if (!busy && !error && parent!=null && shown.isEmpty()) item { Text(stringResource(R.string.no_files)) }
            items(shown,key={it.id}) { file ->
                val folder = file.mime == Document.MIME_TYPE_DIR
                fun open(share:Boolean) {
                    try {
                        val uri=DocumentsContract.buildDocumentUriUsingTree(Uri.parse(tree),file.id)
                        val intent=if(share) Intent(Intent.ACTION_SEND).setType(file.mime).putExtra(Intent.EXTRA_STREAM,uri)
                            else Intent(Intent.ACTION_VIEW).setDataAndType(uri,file.mime)
                        intent.clipData=android.content.ClipData.newRawUri("",uri)
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(if(share) Intent.createChooser(intent,null) else intent)
                    } catch(e:Exception){ error=true }
                }
                Column {
                    TextButton(onClick={ if(folder){path=ArrayList(path + file.id);query=""} else open(false) }) { Text(file.name) }
                    if(!folder) {
                        Text(file.mime + (file.size?.let { " · "+android.text.format.Formatter.formatFileSize(context,it) } ?: ""))
                        TextButton(onClick={copyEntry=file}) { Text(stringResource(R.string.copy)) }
                        TextButton(onClick={open(true)}) { Text(stringResource(R.string.share)) }
                        if(file.flags and Document.FLAG_SUPPORTS_RENAME != 0)
                            TextButton(onClick={editing=file;deleting=false;proposed=file.name}) { Text(stringResource(R.string.rename_file)) }
                        if(file.flags and Document.FLAG_SUPPORTS_DELETE != 0)
                            TextButton(onClick={editing=file;deleting=true}) { Text(stringResource(R.string.delete_file)) }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
