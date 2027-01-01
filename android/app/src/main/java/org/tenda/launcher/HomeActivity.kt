package org.tenda.launcher

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.widget.*
import org.tenda.launcher.core.LoadSource
import org.tenda.launcher.core.NativeSearch
import org.tenda.launcher.core.Workspace
import org.tenda.launcher.core.WorkspaceLoadResult
import org.tenda.launcher.platform.AndroidPlatform
import org.tenda.launcher.platform.AppEntry
import org.tenda.launcher.platform.CrashGuard
import org.tenda.launcher.platform.IconCache
import org.tenda.launcher.platform.WorkspaceStore
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

class HomeActivity : Activity() {
    private lateinit var platform: AndroidPlatform
    private lateinit var store: WorkspaceStore
    private lateinit var crashGuard: CrashGuard
    private val iconCache = IconCache()
    private var state = Workspace()
    private var loadNotice: String? = null
    private var safeMode = false
    private var apps = emptyList<AppEntry>()
    private var drawer = false
    private var query = ""
    private lateinit var root: LinearLayout
    private lateinit var grid: GridView
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var revision = 0
    private var dead = false
    private var callbackRegistered = false
    private var backCallback: Any? = null
    private var backCallbackRegistered = false
    private var homeRoleHeld = false
    private val effectiveLite get() = safeMode || state.lite

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) { iconCache.invalidatePackage(packageName); refreshApps() }
        override fun onPackageRemoved(packageName: String, user: UserHandle) { iconCache.invalidatePackage(packageName); refreshApps() }
        override fun onPackageChanged(packageName: String, user: UserHandle) { iconCache.invalidatePackage(packageName); refreshApps() }
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { packageNames.forEach(iconCache::invalidatePackage); refreshApps() }
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { packageNames.forEach(iconCache::invalidatePackage); refreshApps() }
    }
    private val fg get() = if (!safeMode && state.light) Color.rgb(20, 25, 31) else Color.rgb(239, 243, 247)
    private val bg get() = if (!safeMode && state.light) Color.rgb(246, 248, 250) else Color.rgb(17, 21, 27)
    private fun dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        platform = AndroidPlatform(this)
        store = WorkspaceStore(this)
        crashGuard = CrashGuard(this)
        safeMode = crashGuard.beginStart()
        applyLoad(store.loadWithDiagnostics())
        drawer = effectiveLite
        render()
        refreshApps()
        main.post { if (!dead) crashGuard.markHealthy() }
    }
    override fun onStart() {
        super.onStart()
        try { getSystemService(LauncherApps::class.java).registerCallback(launcherCallback, main); callbackRegistered = true } catch (_: SecurityException) { }
    }
    override fun onResume() {
        super.onResume()
        val loaded = store.loadWithDiagnostics()
        val next = loaded.state
        if (next != state) { applyLoad(loaded); drawer = effectiveLite; query = ""; render() }
        else if (homeRoleHeld != getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)) render()
        refreshApps()
    }
    override fun onStop() {
        if (callbackRegistered) { getSystemService(LauncherApps::class.java).unregisterCallback(launcherCallback); callbackRegistered = false }
        super.onStop()
    }
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) iconCache.clear()
    }
    override fun onLowMemory() {
        super.onLowMemory()
        iconCache.clear()
    }
    override fun onDestroy() {
        dead = true
        if (android.os.Build.VERSION.SDK_INT >= 33 && backCallbackRegistered) {
            (backCallback as? android.window.OnBackInvokedCallback)?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null; backCallbackRegistered = false
        }
        iconCache.clear()
        worker.shutdownNow(); main.removeCallbacksAndMessages(null); super.onDestroy()
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); showHome() }
    private fun handleBack(): Boolean = when {
        drawer && !effectiveLite -> { showHome(); true }
        query.isNotEmpty() -> { query = ""; render(); true }
        else -> false
    }
    private fun syncBackCallback() {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        val shouldIntercept = (drawer && !effectiveLite) || query.isNotEmpty()
        if (shouldIntercept && !backCallbackRegistered) {
            val cb = android.window.OnBackInvokedCallback { handleBack() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
            backCallback = cb; backCallbackRegistered = true
        } else if (!shouldIntercept && backCallbackRegistered) {
            (backCallback as? android.window.OnBackInvokedCallback)?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null; backCallbackRegistered = false
        }
    }
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    @android.annotation.SuppressLint("GestureBackNavigation")
    override fun onBackPressed() { if (!handleBack()) super.onBackPressed() }

    private fun applyLoad(result: WorkspaceLoadResult) {
        state = result.state
        loadNotice = when (result.source) {
            LoadSource.LAST_KNOWN_GOOD -> "Recovered last-known-good workspace"
            LoadSource.DEFAULT_CORRUPT -> "Workspace data was corrupt; loaded safe defaults"
            LoadSource.FUTURE_SCHEMA_READ_ONLY -> "Newer workspace schema detected (read-only)"
            else -> if (result.droppedForeignPins > 0) "Filtered ${result.droppedForeignPins} non-personal pin(s)" else null
        }
    }
    private fun refreshApps() {
        if (dead) return
        try { worker.execute {
            val result = try { platform.apps() } catch (_: RuntimeException) { null }
            main.post { if (!dead && result != null) { apps = result; updateGrid() } }
        } } catch (_: RejectedExecutionException) { }
    }
    private fun text(value: String, size: Float) = TextView(this).apply { text = value; textSize = size; setTextColor(fg) }
    private fun button(value: String, action: () -> Unit) = Button(this).apply { text = value; isAllCaps = false; setTextColor(fg); setOnClickListener { action() } }
    private fun showHome() { drawer = effectiveLite; query = ""; render() }
    private fun showDrawer() { drawer = true; query = ""; render() }
    private fun requestHomeRole() {
        val role = getSystemService(RoleManager::class.java)
        if (role.isRoleAvailable(RoleManager.ROLE_HOME) && !role.isRoleHeld(RoleManager.ROLE_HOME)) startActivityForResult(role.createRequestRoleIntent(RoleManager.ROLE_HOME), 9)
        else startActivity(platform.homeSettings())
    }
    private fun render() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(16),dp(12),dp(16),dp(12)) }
        // Handle enforced edge-to-edge on newer Android versions without hard-coded system bar heights.
        root.setOnApplyWindowInsetsListener { view, insets ->
            val left: Int; val top: Int; val right: Int; val bottom: Int
            if (android.os.Build.VERSION.SDK_INT >= 30) { val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()); left=bars.left; top=bars.top; right=bars.right; bottom=bars.bottom }
            else { left=insets.systemWindowInsetLeft; top=insets.systemWindowInsetTop; right=insets.systemWindowInsetRight; bottom=insets.systemWindowInsetBottom }
            view.setPadding(dp(16)+left,dp(12)+top,dp(16)+right,dp(12)+bottom); insets
        }
        window.decorView.systemUiVisibility = if (!safeMode && state.light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(text(if (drawer) "Library" else "Tenda", 28f), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(button("Settings") { startActivity(Intent(this, SettingsActivity::class.java)) })
        root.addView(top)
        if (safeMode) {
            root.addView(text("Safe mode active after repeated startup failures (Kotlin search only)", 13f))
            root.addView(button("Exit safe mode") { safeMode = false; drawer = effectiveLite; render() })
        }
        loadNotice?.let { notice ->
            val banner = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            banner.addView(text(notice, 12f), LinearLayout.LayoutParams(0, -2, 1f))
            banner.addView(button("Dismiss") { loadNotice = null; render() })
            root.addView(banner)
        }
        val role = getSystemService(RoleManager::class.java)
        homeRoleHeld = role.isRoleHeld(RoleManager.ROLE_HOME)
        if (!homeRoleHeld) root.addView(button("Set as default launcher") { requestHomeRole() })
        if (drawer) {
            val field = EditText(this).apply { hint = "Search apps"; setSingleLine(true); setTextColor(fg); setHintTextColor(if (!safeMode && state.light) Color.DKGRAY else Color.LTGRAY); setText(query); contentDescription = "Search applications"; addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s?.toString().orEmpty(); syncBackCallback(); updateGrid() }
                override fun afterTextChanged(s: Editable?) = Unit
            }) }
            root.addView(field)
        } else root.addView(text("Pinned apps · Long press in Library to add", 14f))
        grid = GridView(this).apply { numColumns = if (effectiveLite) 1 else state.columns; verticalSpacing = dp(8); horizontalSpacing = dp(4); stretchMode = GridView.STRETCH_COLUMN_WIDTH; gravity = Gravity.CENTER; isFocusableInTouchMode = true }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        if (!effectiveLite) root.addView(button(if (drawer) "Home" else "All apps") { if (drawer) showHome() else showDrawer() })
        setContentView(root); root.requestApplyInsets(); grid.requestFocus(); syncBackCallback(); updateGrid()
    }
    private fun updateGrid() {
        if (!::grid.isInitialized || dead) return
        val token = ++revision; val snapshot = apps; val q = query
        if (!drawer) { bindGrid(state.pins.mapNotNull { id -> snapshot.firstOrNull { it.id == id } }); return }
        if (q.isBlank()) { bindGrid(snapshot); return }
        // Debounce by discarding superseded work; never rank on the UI thread.
        try { worker.execute {
            val results = NativeSearch.rank(snapshot.map { it.label }, q, allowNative = !safeMode).map { snapshot[it] }
            main.post { if (!dead && token == revision) bindGrid(results) }
        } } catch (_: RejectedExecutionException) { }
    }
    private fun bindGrid(entries: List<AppEntry>) {
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = entries.size
            override fun getItem(position: Int) = entries[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup?): View {
                val entry = getItem(position)
                val cell = (convertView as? LinearLayout) ?: LinearLayout(this@HomeActivity).apply {
                    addView(ImageView(this@HomeActivity), LinearLayout.LayoutParams(dp(48), dp(48)))
                    addView(text("", 12f).apply { gravity = Gravity.CENTER; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }, LinearLayout.LayoutParams(-1, -2))
                    setPadding(dp(4),dp(8),dp(4),dp(8)); minimumHeight=dp(64)
                }
                cell.orientation = if (effectiveLite) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; cell.gravity = Gravity.CENTER
                val icon = cell.getChildAt(0) as ImageView; icon.setImageDrawable(iconCache.get(entry))
                val label = cell.getChildAt(1) as TextView; label.text = entry.label; label.visibility = if (state.labels || drawer) View.VISIBLE else View.GONE
                cell.contentDescription = entry.label
                return cell
            }
        }
        grid.setOnItemClickListener { _,_,position,_ ->
            if (!platform.launch(entries[position])) { Toast.makeText(this,"App unavailable",Toast.LENGTH_SHORT).show(); refreshApps() }
            else getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(grid.windowToken,0)
        }
        grid.setOnItemLongClickListener { _,_,position,_ ->
            val item = entries[position]; val pinned = item.id in state.pins
            val actions = if (pinned) arrayOf("Unpin from Home", "Move earlier", "Move later") else arrayOf("Pin to Home")
            AlertDialog.Builder(this).setTitle(item.label).setItems(actions) { _, which ->
                state = if (!pinned) state.pin(item.id) else when (which) { 0 -> state.unpin(item.id); 1 -> state.move(item.id,-1); else -> state.move(item.id,1) }
                store.save(state); updateGrid()
            }.show(); true
        }
    }
}
