package org.aalupaat.home

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.*
import org.aalupaat.core.Storage
import org.aalupaat.core.Transfer
import java.io.IOException
import java.io.OutputStream

/** Copy into a newly created provider document, verify the readback, preserve the source. */
private suspend fun copyDocument(context: Context, source: Uri, folder: Uri, name: String, mime: String, size: Long?,
                                 progress: (Long)->Unit) = withContext(Dispatchers.IO) {
    require(Storage.safeName(name))
    val resolver=context.contentResolver
    val parent=DocumentsContract.buildDocumentUriUsingTree(folder,DocumentsContract.getTreeDocumentId(folder))
    val dest=DocumentsContract.createDocument(resolver,parent,mime,name) ?: throw IOException("Document creation failed")
    if (dest.authority == source.authority && DocumentsContract.getDocumentId(dest) == DocumentsContract.getDocumentId(source)) throw IOException("Provider returned the source document")
    try {
        val contextJob=currentCoroutineContext()
        val cancelled={ !contextJob.isActive }
        val limit=size ?: (1024L*1024*1024)
        val receipt=resolver.openInputStream(source)?.use { input ->
            resolver.openOutputStream(dest,"w")?.use { output ->
                var copied=0L
                val monitored=object:OutputStream() {
                    override fun write(b:Int) { output.write(b); copied++ }
                    override fun write(b:ByteArray,off:Int,len:Int) {
                        output.write(b,off,len)
                        copied+=len
                        progress(copied)
                    }
                    override fun flush()=output.flush()
                }
                Transfer.copy(input,monitored,limit,cancelled)
            }
        } ?: throw IOException("Document stream unavailable")
        if(size != null && receipt.bytes != size) throw IOException("Source size changed")
        val discard=object:OutputStream() {
            override fun write(b:Int)=Unit
            override fun write(b:ByteArray,off:Int,len:Int)=Unit
        }
        val checked=resolver.openInputStream(dest)?.use { Transfer.copy(it,discard,receipt.bytes,cancelled) }
        if(checked!=receipt) throw IOException("Destination verification failed")
    } catch (failure:Throwable) {
        try {
            if(!DocumentsContract.deleteDocument(resolver,dest)) throw IOException("Partial destination remains")
        } catch(cleanup:Exception) { failure.addSuppressed(cleanup) }
        throw failure
    }
}

@Composable
internal fun CopyFileButton(source:Uri, name:String, mime:String, size:Long?) {
    val context=androidx.compose.ui.platform.LocalContext.current
    val scope=rememberCoroutineScope()
    var task by remember { mutableStateOf<Job?>(null) }
    var result by remember { mutableIntStateOf(0) }
    var transferred by remember { mutableLongStateOf(0L) }
    val destination=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if(folder!=null) task=scope.launch {
            result=0
            transferred=0
            try {
                var updateAt=0L
                copyDocument(context,source,folder,name,mime,size) { bytes ->
                    if(bytes>=updateAt) { transferred=bytes; updateAt=bytes+1024*1024 }
                }
                result=R.string.copy_done
            } catch(e:CancellationException) { result=if(e.suppressed.isEmpty()) R.string.copy_cancelled else R.string.copy_error; throw e }
            catch(e:Exception) { result=R.string.copy_error }
            finally { task=null }
        }
    }
    if(task==null) TextButton(onClick={try { destination.launch(null) } catch(e:Exception){result=R.string.copy_error}}) { Text(stringResource(R.string.copy_to)) }
    else {
        Text(android.text.format.Formatter.formatFileSize(context,transferred))
        TextButton(onClick={task?.cancel()}) { Text(stringResource(R.string.cancel_copy)) }
    }
    if(result!=0) Text(stringResource(result))
}
