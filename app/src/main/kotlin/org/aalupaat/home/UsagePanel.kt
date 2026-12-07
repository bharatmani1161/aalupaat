package org.aalupaat.home

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun UsagePanel(owner: androidx.lifecycle.LifecycleOwner, openSettings: () -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    var days by remember { mutableIntStateOf(1) }
    var totals by remember { mutableStateOf<List<Pair<String, Long>>?>(null) }
    var permitted by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) revision++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(days,revision) {
        totals = null
        failed = false
        try {
            val ops=context.getSystemService(AppOpsManager::class.java)
            permitted=ops?.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),context.packageName)==AppOpsManager.MODE_ALLOWED
            if (permitted) totals=withContext(Dispatchers.IO) {
                val start=LocalDate.now().minusDays((days-1).toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val manager=context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                manager.queryAndAggregateUsageStats(start,System.currentTimeMillis()).values
                    .filter { it.totalTimeInForeground > 0 }.sortedByDescending { it.totalTimeInForeground }
                    .take(5).map { it.packageName to it.totalTimeInForeground }
            }
        } catch(e: CancellationException) { throw e }
        catch(e: Exception) { failed=true }
    }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.usage_title),style=MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.usage_hint))
        if(failed) Text(stringResource(R.string.unknown))
        if(permitted) {
            TextButton(onClick={days=if(days==1) 7 else 1}) { Text(stringResource(if(days==1) R.string.show_week else R.string.show_today)) }
            Text(stringResource(if(days==1) R.string.today else R.string.week))
            totals?.let { rows ->
                if(rows.isEmpty()) Text(stringResource(R.string.no_usage))
                rows.forEach { (pkg,time) -> Text(stringResource(R.string.usage_row,pkg,time/60000),modifier=Modifier.fillMaxWidth()) }
            }
        }
        OutlinedButton(onClick=openSettings) { Text(stringResource(R.string.usage_settings)) }
    }
}
