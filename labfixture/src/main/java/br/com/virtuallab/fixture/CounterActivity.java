package br.com.virtuallab.fixture;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

/** Ordinary Android Activity. No host dependency or custom plugin interface. */
public final class CounterActivity extends Activity {
    // Standalone fixture repeats approved tokens; it must not link host classes/resources.
    private static final int BG = 0xFF0B1220, SURFACE = 0xFF142237, RAISED = 0xFF1C2E46;
    private static final int TEXT = 0xFFF0F5FC, MUTED = 0xFFAEBED3, ACCENT = 0xFF66D3F5;
    private static final int ACCENT_INK = 0xFF072430, SUCCESS = 0xFF9CE6C3;
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView counterView, stateView;
    private Button save;
    private int counter;
    private SharedPreferences preferences;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        boolean applicationReady = ((LabApplication)getApplication()).ready();
        if (!applicationReady) throw new IllegalStateException("LabApplication.ready() retornou false");
        int seed = NativeSeed.value();
        preferences = getSharedPreferences("counter", 0);
        int stored = preferences.getInt("value", seed);
        counter = state == null ? stored : state.getInt("counter", stored);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else scroll.setFitsSystemWindows(true);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(28), dp(24), dp(24)); scroll.addView(content);
        text(content, getString(R.string.lab_eyebrow), 12, ACCENT, true);
        text(content, getString(R.string.lab_title), 28, TEXT, true);
        text(content, getString(R.string.lab_description), 16, MUTED, false);
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(20), dp(24), dp(20), dp(24)); card.setBackground(shape(SURFACE, 22));
        LinearLayout.LayoutParams cardLayout = new LinearLayout.LayoutParams(-1, -2); cardLayout.setMargins(0, dp(20), 0, dp(20)); content.addView(card, cardLayout);
        text(card, getString(R.string.lab_counter_label), 14, MUTED, false).setGravity(Gravity.CENTER);
        counterView = text(card, Integer.toString(counter), 80, TEXT, true); counterView.setGravity(Gravity.CENTER);
        counterView.setAutoSizeTextTypeUniformWithConfiguration(36, 80, 2, TypedValue.COMPLEX_UNIT_SP);
        counterView.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        text(card, getString(R.string.lab_proof, seed), 13, SUCCESS, false).setGravity(Gravity.CENTER);
        Button increment = button(content, R.string.lab_increment, true);
        increment.setOnClickListener(view -> {
            if (counter == Integer.MAX_VALUE) { Toast.makeText(this, R.string.lab_limit, Toast.LENGTH_SHORT).show(); return; }
            counter++; counterView.setText(Integer.toString(counter)); stateView.setText(R.string.lab_unsaved); stateView.setTextColor(MUTED);
        });
        save = button(content, R.string.lab_save, false);
        save.setOnClickListener(view -> {
            final int value = counter; save.setEnabled(false); stateView.setText(R.string.lab_saving);
            writer.execute(() -> {
                boolean saved = preferences.edit().putInt("value", value).commit();
                main.post(() -> {
                    if (isDestroyed()) return;
                    save.setEnabled(true);
                    stateView.setText(saved ? (counter == value ? R.string.lab_saved : R.string.lab_unsaved) : R.string.lab_save_failed);
                    stateView.setTextColor(saved && counter == value ? SUCCESS : MUTED);
                });
            });
        });
        stateView = text(content, getString(counter != stored ? R.string.lab_unsaved : preferences.contains("value") ? R.string.lab_restored : R.string.lab_initial), 14, MUTED, false);
        Button back = button(content, R.string.lab_back, false); back.setOnClickListener(view -> finish());
        text(content, getString(R.string.lab_note), 13, MUTED, false);
        setContentView(scroll);
    }
    @Override protected void onSaveInstanceState(Bundle state) { state.putInt("counter", counter); super.onSaveInstanceState(state); }
    @Override protected void onDestroy() { writer.shutdown(); main.removeCallbacksAndMessages(null); super.onDestroy(); }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable result = new GradientDrawable(); result.setColor(color); result.setCornerRadius(dp(radius)); return result;
    }
    private TextView text(LinearLayout parent, String value, int size, int color, boolean strong) {
        TextView result = new TextView(this); result.setText(value); result.setTextSize(size); result.setTextColor(color);
        result.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        result.setLineSpacing(dp(2), 1.08f); result.setPadding(0, dp(5), 0, dp(9)); result.setIncludeFontPadding(false);
        parent.addView(result); return result;
    }
    private Button button(LinearLayout parent, int text, boolean primary) {
        Button result = new Button(this); result.setText(text); result.setAllCaps(false); result.setTextSize(16);
        result.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        result.setMinHeight(dp(52)); result.setMinimumHeight(dp(52)); result.setPadding(dp(16), dp(12), dp(16), dp(12));
        result.setStateListAnimator(null); result.setBackgroundTintList(null);
        result.setTextColor(primary ? ACCENT_INK : TEXT);
        result.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2266D3F5), shape(primary ? ACCENT : RAISED, 13), shape(Color.WHITE, 13)));
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2); layout.bottomMargin = dp(10); parent.addView(result, layout);
        return result;
    }
}
