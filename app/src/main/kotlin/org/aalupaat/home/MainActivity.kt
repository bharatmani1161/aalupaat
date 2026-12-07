package org.aalupaat.home

import android.content.*
import android.graphics.Bitmap
import android.os.*
import android.provider.Settings
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import org.aalupaat.core.*

private data class Launchable(val entry: AppEntry, val component: ComponentName)
private data class Health(val battery: Int? = null, val charging: Boolean = false, val thermal: Int? = null, val free: Long? = null)
class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<Launchable>>(emptyList())
    private var loading by mutableStateOf(false)
    private var error by mutableStateOf<Int?>(null)
    private var theme by mutableStateOf(ThemeChoice.SYSTEM)
    private var pins by mutableStateOf<Set<String>>(emptySet())
    private var health by mutableStateOf(Health())
    private val icons = android.util.LruCache<ComponentName, ImageBitmap>(48)
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        icons.evictAll()
    }
    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, contentResolver.getType(uri) ?: "application/octet-stream").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
            catch(e: Exception) { Log.w(TAG,"Document viewer unavailable"); error=R.string.error_document }
        }
    }
    private fun bootId(): Int? = try { Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT) } catch(e: Exception) { null }
    private var focusMode by mutableStateOf("custom")
    private fun saveFocus(end: Long?, mode:String="custom") {
        focusMode=mode
        focusEnd=end
        try { prefs.edit().putString("focus_mode",mode).putLong("focus_end",end ?: -1L).putInt("focus_boot",bootId() ?: -1).apply() }
        catch(e: Exception) { error=R.string.error_prefs }
    }
    private var focusEnd by mutableStateOf<Long?>(null)
    private var job: Job? = null
    private var healthJob: Job? = null
    private var registered = false
    private val prefs by lazy { getSharedPreferences("home", MODE_PRIVATE) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { readBattery(intent) }
    }
    private val thermalListener = PowerManager.OnThermalStatusChangedListener { status -> health = health.copy(thermal = status) }
    private var thermalRegistered = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            theme = Policy.theme(prefs.getString("theme", null))
            focusMode = prefs.getString("focus_mode","custom") ?: "custom"
            focusEnd = FocusRestore.restore(SystemClock.elapsedRealtime(),prefs.getLong("focus_end",-1L),prefs.getInt("focus_boot",-1),bootId())
            pins = prefs.getStringSet("pins", emptySet())?.toSet() ?: emptySet()
        } catch(e: Exception) { Log.w(TAG,"Preferences unavailable",e); error = R.string.error_prefs }
        setContent { HomeUi() }
    }
    override fun onStart() {
        super.onStart()
        try {
            val sticky = ContextCompat.registerReceiver(this,batteryReceiver,IntentFilter(Intent.ACTION_BATTERY_CHANGED),ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true; readBattery(sticky)
        } catch(e: Exception) { Log.w(TAG,"Battery reading unavailable",e) }
        try {
            health = health.copy(thermal = power?.currentThermalStatus)
            power?.let { it.addThermalStatusListener(mainExecutor,thermalListener); thermalRegistered = true }
        } catch(e: Exception) { Log.w(TAG,"Thermal reading unavailable",e) }
        healthJob = lifecycleScope.launch {
            val free = withContext(Dispatchers.IO) {
                try { StatFs(filesDir.absolutePath).availableBytes }
                catch(e: RuntimeException) { Log.w(TAG,"Storage reading unavailable"); null }
            }
            health = health.copy(free = free)
        }
    }
    override fun onResume() { super.onResume(); refresh() }
    override fun onStop() {
        job?.cancel(); job = null; loading = false
        healthJob?.cancel(); healthJob = null
        if (registered) { try { unregisterReceiver(batteryReceiver) } catch(e: IllegalArgumentException) { Log.w(TAG,"Receiver already removed") }; registered = false }
        if (thermalRegistered) { try { power?.removeThermalStatusListener(thermalListener) } catch(e: Exception) { Log.w(TAG,"Thermal cleanup failed",e) }; thermalRegistered = false }
        super.onStop()
    }
    private fun readBattery(intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE,-1)
        val percent = if (level >= 0 && scale > 0 && level <= scale) (level.toLong()*100/scale).toInt() else null
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS,-1)
        health = health.copy(battery=percent,charging=status==BatteryManager.BATTERY_STATUS_CHARGING || status==BatteryManager.BATTERY_STATUS_FULL)
    }
    private fun refresh() {
        job?.cancel(); icons.evictAll(); loading = true
        job = lifecycleScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    val pm = packageManager
                    pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
                        .filter { it.activityInfo.packageName != packageName }
                        .map { info ->
                            ensureActive()
                            val c=ComponentName(info.activityInfo.packageName,info.activityInfo.name)
                            val label=try { info.loadLabel(pm).toString().ifBlank { c.packageName } } catch(e: Exception) { c.packageName }
                            Launchable(AppEntry(c.flattenToString(),label),c)
                        }.distinctBy { it.entry.id }.sortedBy { it.entry.label.lowercase(java.util.Locale.ROOT) }
                }
                apps = list
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { Log.w(TAG,"Application listing failed",e); error=R.string.error_apps }
            finally { if (isActive) loading=false }
        }
    }
    @Composable private fun VisibleIcon(app: Launchable) {
        var icon by remember(app.component) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(app.component) {
            icon = withContext(Dispatchers.IO) {
                try { icons.get(app.component) ?: packageManager.getActivityIcon(app.component).toBitmap(96,96,Bitmap.Config.ARGB_8888).asImageBitmap().also { icons.put(app.component, it) } }
                catch(e: CancellationException) { throw e }
                catch(e: Exception) { null }
            }
        }
        if(icon != null) Image(icon!!,null,Modifier.size(48.dp))
        else Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center) { Text(app.entry.label.take(1)) }
    }
    private fun openApp(app: Launchable) {
        try { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)) }
        catch(e: Exception) { Log.w(TAG,"Application launch failed",e); error=R.string.error_launch }
    }
    private fun openSetting(vararg actions: String) {
        for (action in actions) {
            try {
                startActivity(Intent(action))
                return
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Settings action unavailable: $action", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Settings action denied: $action", e)
            }
        }
        error = R.string.error_settings
    }
    private fun persist(nextTheme:ThemeChoice=theme, nextPins:Set<String> = pins) {
        try {
            prefs.edit().putString("theme",nextTheme.name).putStringSet("pins",nextPins).apply()
            theme=nextTheme; pins=nextPins.toSet()
        } catch(e: Exception) { Log.w(TAG,"Preference write failed",e); error=R.string.error_prefs }
    }
    @Composable private fun HomeUi() {
        val dark=when(theme){ThemeChoice.DARK->true;ThemeChoice.LIGHT->false;ThemeChoice.SYSTEM->isSystemInDarkTheme()}
        SideEffect {
            val bars=androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
            bars.isAppearanceLightStatusBars=!dark
            bars.isAppearanceLightNavigationBars=!dark
        }
        AaluTheme(dark) {
            var filesOpen by rememberSaveable { mutableStateOf(false) }
            var tab by rememberSaveable { mutableIntStateOf(0) }
            var query by rememberSaveable { mutableStateOf("") }
            var confirmReset by rememberSaveable { mutableStateOf(false) }
            if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false}, title={Text(stringResource(R.string.reset_local))}, text={Text(stringResource(R.string.reset_confirm))}, confirmButton={TextButton(onClick={confirmReset=false; try { prefs.edit().clear().apply(); theme=ThemeChoice.SYSTEM; pins=emptySet(); focusEnd=null; error=null } catch(e: Exception) { error=R.string.error_prefs }}){Text(stringResource(R.string.reset_local))}}, dismissButton={TextButton(onClick={confirmReset=false}){Text(stringResource(R.string.dismiss))}})
            if(filesOpen) { FilesPanel { filesOpen=false }; return@AaluTheme }
            BackHandler(tab!=0) { tab=0; query="" }
            val labels=listOf(R.string.home,R.string.apps,R.string.care,R.string.settings)
            val shown=remember(apps,pins,tab,query) { if(tab==0) apps.filter{it.entry.id in pins} else if(tab==1) apps.filter { Policy.matches(it.entry,query) } else emptyList() }
            Scaffold { padding ->
                Box(Modifier.fillMaxSize().padding(padding),contentAlignment=Alignment.TopCenter) {
                LazyColumn(Modifier.widthIn(max=LayoutTokens.maxContent).fillMaxSize().imePadding(),contentPadding=PaddingValues(LayoutTokens.page),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    item { Text(stringResource(R.string.brand),style=MaterialTheme.typography.headlineMedium) }
                    item {
                        // Two rows remain readable with large fonts and narrow windows.
                        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            labels.chunked(2).forEachIndexed { row, pair -> Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                pair.forEachIndexed { col,id ->
                                    val index=row*2+col
                                    if(tab==index) Button(onClick={tab=index},modifier=Modifier.weight(1f).heightIn(min=LayoutTokens.touch)){Text(stringResource(id))}
                                    else OutlinedButton(onClick={tab=index},modifier=Modifier.weight(1f).heightIn(min=LayoutTokens.touch)){Text(stringResource(id))}
                                }
                            } }
                        }
                    }
                    error?.let { message -> item { Surface(color=MaterialTheme.colorScheme.errorContainer,shape=RoundedCornerShape(12.dp)) { Column(Modifier.padding(12.dp)) { Text(stringResource(message)); if(message==R.string.error_apps) TextButton(onClick={error=null;refresh()}){Text(stringResource(R.string.retry))}; TextButton(onClick={error=null}){Text(stringResource(R.string.dismiss))} } } } }
                    if(tab==0 || tab==1) {
                        if(tab==0) item { HomeWidget() }
                        if(tab==0) item { Text(stringResource(R.string.pinned),style=MaterialTheme.typography.titleLarge); Button(onClick={tab=1}){Text(stringResource(R.string.open_apps))} }
                        else item { OutlinedTextField(value=query,onValueChange={query=it.take(512)},label={Text(stringResource(R.string.search))},singleLine=true,modifier=Modifier.fillMaxWidth()); if(query.isNotEmpty()) TextButton(onClick={query=""}){Text(stringResource(R.string.clear))}; TextButton(onClick={refresh()}){Text(stringResource(R.string.refresh))} }
                        if(loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        if(shown.isEmpty()) item { Text(stringResource(if(loading)R.string.loading else if(tab==0)R.string.pin_hint else R.string.empty)) }
                        items(shown,key={it.entry.id}) { app -> AppRow(app) }
                    } else if(tab==2) {
                        item { Text(stringResource(R.string.health_hint)) }
                        item { Button(onClick={filesOpen=true}) { Text(stringResource(R.string.files)) } }
                        item { OutlinedButton(onClick={try { openDocument.launch(arrayOf("*/*")) } catch(e: Exception) { error=R.string.error_document }},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.browse_files))} }
                        item { UsagePanel(this@MainActivity) { openSetting(Settings.ACTION_USAGE_ACCESS_SETTINGS) } }
                        item { FocusPanel() }
                        val h=health
                        val b=when(Policy.battery(h.battery,h.charging)){BatteryState.UNKNOWN->R.string.unknown;BatteryState.CHARGING->R.string.charging;BatteryState.NORMAL->R.string.battery_ok;BatteryState.LOW->R.string.battery_low;BatteryState.CRITICAL->R.string.battery_critical}
                        val t=when(Policy.heat(h.thermal)){HeatState.UNKNOWN->R.string.unknown;HeatState.NORMAL->R.string.normal;HeatState.ELEVATED->R.string.warm;HeatState.HIGH->R.string.hot;HeatState.CRITICAL->R.string.critical}
                        item { HealthRow(stringResource(R.string.battery),h.battery?.let{"$it%"}?:stringResource(R.string.unknown),stringResource(b)) }
                        item { HealthRow(stringResource(R.string.thermal),stringResource(t),"") }
                        item { HealthRow(stringResource(R.string.storage),h.free?.let{String.format(java.util.Locale.getDefault(),"%.1f GB",it/1e9)}?:stringResource(R.string.unknown),if(Policy.lowStorage(h.free)) stringResource(R.string.low_storage) else "") }
                    } else {
                        item { Text(stringResource(R.string.theme),style=MaterialTheme.typography.titleLarge) }
                        items(3){i -> val choice=ThemeChoice.entries[i]; Row(Modifier.fillMaxWidth().clickable{persist(nextTheme=choice)}.heightIn(min=LayoutTokens.touch),verticalAlignment=Alignment.CenterVertically){RadioButton(selected=theme==choice,onClick=null);Spacer(Modifier.width(12.dp));Text(stringResource(listOf(R.string.system,R.string.light,R.string.dark)[i]))} }
                        item { Button(onClick={openSetting(Settings.ACTION_HOME_SETTINGS, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.choose_home))} }
                        item { OutlinedButton(onClick={openSetting(Settings.ACTION_INPUT_METHOD_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.keyboard))} }
                        item { OutlinedButton(onClick={openSetting(Settings.ACTION_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.system_settings))} }
                        item { OutlinedButton(onClick={confirmReset=true},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.reset_local))} }
                        item { OutlinedButton(onClick={openSetting(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.default_apps))} }
                        item { OutlinedButton(onClick={openSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.accessibility))} }
                        item { OutlinedButton(onClick={openSetting(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.internet_controls))} }
                        apps.firstOrNull { it.component.packageName=="com.termux" }?.let { terminal ->
                            item { OutlinedButton(onClick={openApp(terminal)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.terminal))} }
                        }
                        item { Text(stringResource(R.string.language_hint)); Text(stringResource(R.string.privacy),modifier=Modifier.padding(top=8.dp)) }
                    }
                }
                }
            }
        }
    }
    @Composable private fun FocusPanel() {
        var duration by rememberSaveable { mutableStateOf("") }
        var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
        LaunchedEffect(focusEnd) {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
              while (true) {
                now = SystemClock.elapsedRealtime()
                if (Focus.remaining(now, focusEnd) == 0L) break
                delay(1000)
              }
            }
        }
        val seconds = Focus.seconds(Focus.remaining(now, focusEnd))
        Surface(shape=LayoutTokens.panel, color=MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.focus_title), style=MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.focus_hint))
                val modes=listOf(Triple("study",R.string.study,25),Triple("work",R.string.work,50),Triple("sleep",R.string.sleep_mode,60),Triple("gaming",R.string.gaming,15))
                if (seconds > 0) {
                    modes.firstOrNull { it.first==focusMode }?.let { Text(stringResource(it.second)) }
                    Text(String.format(java.util.Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60), style=MaterialTheme.typography.headlineMedium)
                    OutlinedButton(onClick={saveFocus(null)}) { Text(stringResource(R.string.focus_stop)) }
                } else {
                    OutlinedTextField(
                        value=duration, onValueChange={ duration=it.filter(Char::isDigit).take(3) },
                        label={ Text(stringResource(R.string.custom_minutes)) }, singleLine=true,
                        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier=Modifier.fillMaxWidth()
                    )
                    val minutesInput=duration.toIntOrNull()
                    Button(enabled=minutesInput != null && minutesInput in 1..Focus.MAX_MINUTES, onClick={
                        now=SystemClock.elapsedRealtime()
                        minutesInput?.let { saveFocus(Focus.deadline(now,it)) }
                    }) { Text(stringResource(R.string.start_timer)) }
                    for ((key,label,minutes) in modes) {
                        OutlinedButton(onClick={now=SystemClock.elapsedRealtime(); saveFocus(Focus.deadline(now,minutes),key)}, modifier=Modifier.fillMaxWidth()) { Text(stringResource(R.string.mode_minutes,stringResource(label),minutes)) }
                    }
                }
            }
        }
    }
    @Composable private fun AppRow(app:Launchable) {
        Surface(shape=LayoutTokens.panel,color=MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min=LayoutTokens.touch).clickable{openApp(app)},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    VisibleIcon(app)
                    Text(app.entry.label,modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                }
                TextButton(onClick={
                    try {
                        val uri=android.net.Uri.fromParts("package",app.component.packageName,null)
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri))
                    } catch(e: ActivityNotFoundException) { error=R.string.error_settings }
                    catch(e: SecurityException) { error=R.string.error_settings }
                }) { Text(stringResource(R.string.app_info)) }
                TextButton(onClick={persist(nextPins=Policy.togglePin(pins,app.entry.id))},modifier=Modifier.heightIn(min=LayoutTokens.touch)){Text(stringResource(if(app.entry.id in pins)R.string.unpin else R.string.pin))}
            }
        }
    }
    @Composable private fun HealthRow(label:String,value:String,detail:String) {
        Surface(shape=LayoutTokens.panel,color=MaterialTheme.colorScheme.surfaceContainer) { Column(Modifier.fillMaxWidth().padding(16.dp)){Text(label,style=MaterialTheme.typography.labelLarge);Text(value,style=MaterialTheme.typography.headlineSmall);if(detail.isNotEmpty())Text(detail,style=MaterialTheme.typography.bodyMedium)} }
    }
    companion object { private const val TAG="AALUPAAT" }
}
