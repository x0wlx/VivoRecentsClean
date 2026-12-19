package io.github.x0wlx.vivorecentsclean

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class MainActivity : AppCompatActivity() {

    @SuppressLint("ApplySharedPref")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.root_container)
        val topBar = findViewById<View>(R.id.top_bar)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topBar.updatePadding(top = bars.top)
            root.updatePadding(bottom = bars.bottom)
            insets
        }

        val (prefs, worldReadable) = Prefs.open(this)

        val switchHideArrow = findViewById<SwitchCompat>(R.id.switch_hide_arrow)
        val switchHideClearAll = findViewById<SwitchCompat>(R.id.switch_hide_clear_all)
        val statusHint = findViewById<TextView>(R.id.tv_module_status)

        switchHideArrow.isChecked = prefs.getBoolean(Prefs.KEY_HIDE_ARROW, Prefs.DEFAULT_HIDE_ARROW)
        switchHideClearAll.isChecked = prefs.getBoolean(Prefs.KEY_HIDE_CLEAR_ALL, Prefs.DEFAULT_HIDE_CLEAR_ALL)

        // 使用 commit() 立即落盘，配合 LSPosed 新版 XSharedPreferences 热重载即时生效
        switchHideArrow.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(Prefs.KEY_HIDE_ARROW, isChecked).commit()
        }

        switchHideClearAll.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(Prefs.KEY_HIDE_CLEAR_ALL, isChecked).commit()
        }

        statusHint.visibility = if (worldReadable) View.GONE else View.VISIBLE
    }
}
