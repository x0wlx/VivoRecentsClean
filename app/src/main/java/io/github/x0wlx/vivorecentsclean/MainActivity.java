package io.github.x0wlx.vivorecentsclean;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    @SuppressLint({"ApplySharedPref", "UseSwitchCompatOrMaterialCode"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.root_container);
        View topBar = findViewById(R.id.top_bar);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            topBar.setPadding(topBar.getPaddingLeft(), bars.top, topBar.getPaddingRight(), topBar.getPaddingBottom());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bars.bottom);
            return insets;
        });

        Prefs.PrefsResult result = Prefs.open(this);

        Switch switchHideArrow = findViewById(R.id.switch_hide_arrow);
        Switch switchHideClearAll = findViewById(R.id.switch_hide_clear_all);
        TextView statusHint = findViewById(R.id.tv_module_status);

        switchHideArrow.setChecked(result.prefs.getBoolean(Prefs.KEY_HIDE_ARROW, Prefs.DEFAULT_HIDE_ARROW));
        switchHideClearAll.setChecked(result.prefs.getBoolean(Prefs.KEY_HIDE_CLEAR_ALL, Prefs.DEFAULT_HIDE_CLEAR_ALL));

        // 使用 commit() 立即落盘，配合 LSPosed 新版 XSharedPreferences 热重载即时生效
        switchHideArrow.setOnCheckedChangeListener((buttonView, isChecked) ->
                result.prefs.edit().putBoolean(Prefs.KEY_HIDE_ARROW, isChecked).commit()
        );

        switchHideClearAll.setOnCheckedChangeListener((buttonView, isChecked) ->
                result.prefs.edit().putBoolean(Prefs.KEY_HIDE_CLEAR_ALL, isChecked).commit()
        );

        statusHint.setVisibility(result.worldReadable ? View.GONE : View.VISIBLE);
    }
}
