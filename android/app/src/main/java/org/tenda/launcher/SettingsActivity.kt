package org.tenda.launcher

import android.app.Activity
import android.os.Bundle
import android.widget.*
import android.view.View
import android.view.WindowInsets
import android.provider.Settings
import android.content.Intent
import org.tenda.launcher.platform.WorkspaceStore

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = WorkspaceStore(this)
        val loaded = store.loadWithDiagnostics()
        var state = loaded.state
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,24) }
        layout.setOnApplyWindowInsetsListener { v, ins ->
            if (android.os.Build.VERSION.SDK_INT >= 30) { val b = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()); v.setPadding(24+b.left,24+b.top,24+b.right,24+b.bottom) }; ins
        }
        layout.addView(TextView(this).apply { text="Tenda settings"; textSize=26f })
        val columns = TextView(this).apply { text="Grid columns: ${state.columns}" }; layout.addView(columns)
        layout.addView(SeekBar(this).apply { max=3; progress=state.columns-3; contentDescription="Grid columns"; setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) { state=state.copy(columns=progress+3); columns.text="Grid columns: ${state.columns}"; store.save(state) }
            override fun onStartTrackingTouch(bar: SeekBar?)=Unit
            override fun onStopTrackingTouch(bar: SeekBar?)=Unit
        }) })
        fun toggle(label:String, checked:Boolean, change:(Boolean)->Unit) { layout.addView(Switch(this).apply { text=label; isChecked=checked; setOnCheckedChangeListener { _, value -> change(value); store.save(state) } }) }
        toggle("Lite search-first mode", state.lite) { state=state.copy(lite=it) }
        toggle("Light workspace", state.light) { state=state.copy(light=it) }
        toggle("Show home icon labels", state.labels) { state=state.copy(labels=it) }
        layout.addView(Button(this).apply { text="Choose default launcher"; setOnClickListener { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } })
        layout.addView(Button(this).apply { text="Done"; setOnClickListener { finish() } })
        if (loaded.readOnlyFutureSchema) {
            layout.addView(TextView(this).apply { text = "Newer workspace schema detected — changes are read-only." })
        }
        layout.addView(TextView(this).apply { text = "Developer preview 0.2.0 · Offline · Personal profile only" })
        setContentView(ScrollView(this).apply { addView(layout) }); layout.requestApplyInsets()
    }
}
