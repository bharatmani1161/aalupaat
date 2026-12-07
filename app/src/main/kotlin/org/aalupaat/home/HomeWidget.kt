package org.aalupaat.home

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** One explicitly chosen widget. The platform picker mediates widget binding. */
@Composable
internal fun HomeWidget() {
    val context=LocalContext.current
    val host=remember(context) { AppWidgetHost(context,1701) }
    val manager=remember { AppWidgetManager.getInstance(context) }
    val prefs=remember { context.getSharedPreferences("widget",0) }
    var active by remember { mutableIntStateOf(try { prefs.getInt("active",-1) } catch(e:ClassCastException){ -1 }) }
    var failed by remember { mutableStateOf(false) }
    fun discard(id:Int) {
        if(id>=0) try { host.deleteAppWidgetId(id) } catch(e:RuntimeException) { failed=true }
    }
    fun finish(success:Boolean) {
        val id=try { prefs.getInt("pending",-1) } catch(e:ClassCastException){ -1 }
        val valid=success && id>=0 && manager.getAppWidgetInfo(id)!=null
        if(valid) {
            prefs.edit().putInt("active",id).remove("pending").apply()
            discard(active)
            active=id
        } else {
            discard(id)
            prefs.edit().remove("pending").apply()
        }
    }
    val configure=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        try { finish(it.resultCode==Activity.RESULT_OK) } catch(e:RuntimeException){ failed=true }
    }
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val id=try { prefs.getInt("pending",-1) } catch(e:ClassCastException){ -1 }
            val provider=if(id>=0) manager.getAppWidgetInfo(id) else null
            if(result.resultCode!=Activity.RESULT_OK || provider==null) finish(false)
            else if(provider.configure==null) finish(true)
            else configure.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .setComponent(provider.configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id))
        } catch(e:RuntimeException){ failed=true; finish(false) }
    }
    DisposableEffect(host) {
        try { host.startListening() } catch(e:RuntimeException){ failed=true }
        onDispose { try { host.stopListening() } catch(e:RuntimeException){ android.util.Log.w("AALUPAAT","Widget host unavailable") } }
    }
    val info=remember(active) { try { if(active>=0) manager.getAppWidgetInfo(active) else null } catch(e:RuntimeException){null} }
    Column {
        if(info!=null) key(active) {
            AndroidView(factory={ ctx ->
                try { host.createView(ctx,active,info) }
                catch(e:RuntimeException) { android.widget.TextView(ctx).apply { setText(R.string.widget_error) } }
            },modifier=Modifier.fillMaxWidth().heightIn(min=80.dp,max=260.dp))
        }
        if(active>=0) TextButton(onClick={
            discard(active)
            active=-1
            prefs.edit().remove("active").apply()
        }) { Text(stringResource(R.string.remove_widget)) }
        else TextButton(onClick={
            try {
                failed=false
                discard(prefs.getInt("pending",-1))
                val id=host.allocateAppWidgetId()
                prefs.edit().putInt("pending",id).apply()
                pick.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id))
            } catch(e:RuntimeException){ failed=true; finish(false) }
        }) { Text(stringResource(R.string.add_widget)) }
        if(failed) Text(stringResource(R.string.widget_error))
    }
}
