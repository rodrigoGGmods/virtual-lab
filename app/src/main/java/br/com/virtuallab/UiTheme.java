package br.com.virtuallab;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Shared visual tokens and controls. All new UI must follow DESIGN.md. */
final class UiTheme {
    static final int BACKGROUND = Color.rgb(11, 11, 12);
    static final int SURFACE = Color.rgb(28, 25, 26);
    static final int SURFACE_RAISED = Color.rgb(42, 37, 39);
    static final int TEXT = Color.rgb(246, 241, 241);
    static final int MUTED = Color.rgb(188, 178, 179);
    static final int ACCENT = Color.rgb(255, 77, 79);
    static final int ACCENT_INK = Color.rgb(20, 5, 6);
    static final int LINE = Color.rgb(67, 58, 61);
    static final int SUCCESS = Color.rgb(156, 230, 195);
    static final int WARNING = Color.rgb(239, 207, 148);
    static final int DANGER = Color.rgb(255, 177, 193);
    /** Script editor only (DESIGN.md "Scripts, editor .lua e um aviso por vez"). */
    static final int SYNTAX_KEYWORD = 0xFFFF8A8C, SYNTAX_GG = 0xFF7FD6E8, SYNTAX_STRING = 0xFF9CE6C3,
        SYNTAX_NUMBER = 0xFFEFCF94, SYNTAX_COMMENT = 0xFFA3999B, SYNTAX_SELECTION = 0xFF4A2529;
    static final int PRIMARY = 1, SECONDARY = 2, QUIET_DANGER = 3, TAB = 4, QUIET = 5;

    private UiTheme() { }
    static int dp(Context context, int value) {
        return (int)(value * context.getResources().getDisplayMetrics().density + .5f);
    }
    /** Bars, background and insets (keyboard included) of a full screen. Call before setContentView. */
    static void screen(android.app.Activity activity, View root) {
        android.view.Window window = activity.getWindow();
        window.setStatusBarColor(BACKGROUND); window.setNavigationBarColor(BACKGROUND); root.setBackgroundColor(BACKGROUND);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else root.setFitsSystemWindows(true);
    }
    static GradientDrawable shape(Context context, int fill, int radius, boolean border) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill); result.setCornerRadius(dp(context, radius));
        if (border) result.setStroke(dp(context, 1), LINE);
        return result;
    }
    static void text(TextView view, int size, int color, boolean strong) {
        view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        view.setLineSpacing(dp(view.getContext(), 2), 1.08f);
        view.setIncludeFontPadding(false);
        if (strong && Build.VERSION.SDK_INT >= 28) view.setAccessibilityHeading(true);
    }
    static void button(Button view, int kind) {
        Context context = view.getContext();
        view.setAllCaps(false); view.setTextSize(15);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setLetterSpacing(0); view.setGravity(android.view.Gravity.CENTER);
        view.setMinHeight(dp(context, 52)); view.setMinimumHeight(dp(context, 52));
        view.setPadding(dp(context, 16), dp(context, 12), dp(context, 16), dp(context, 12));
        view.setStateListAnimator(null); view.setBackgroundTintList(null);
        int normal = kind == PRIMARY ? ACCENT : kind == QUIET_DANGER || kind == QUIET ? Color.TRANSPARENT : SURFACE_RAISED;
        int foreground = kind == PRIMARY ? ACCENT_INK : kind == QUIET_DANGER ? DANGER : kind == QUIET ? MUTED : TEXT;
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled}, shape(context, SURFACE_RAISED, 13, false));
        if (kind == TAB) backgrounds.addState(new int[]{android.R.attr.state_selected}, shape(context, SURFACE_RAISED, 11, false));
        backgrounds.addState(new int[]{}, shape(context, kind == TAB ? Color.TRANSPARENT : normal, kind == TAB ? 11 : 13, kind == SECONDARY));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x1FFFFFFF), backgrounds, shape(context, Color.WHITE, 13, false)));
        if (kind == TAB) {
            view.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_selected},{}},new int[]{ACCENT,MUTED}));
        } else {
            view.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{MUTED,foreground}));
        }
    }
    static FrameLayout appIcon(Context context, int size) {
        FrameLayout slot = new FrameLayout(context);
        slot.setBackground(shape(context, SURFACE_RAISED, 13, false));
        slot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView fallback = new TextView(context); fallback.setText("APK");
        text(fallback, 12, ACCENT, true); fallback.setGravity(android.view.Gravity.CENTER);
        slot.addView(fallback, new FrameLayout.LayoutParams(-1, -1));
        ImageView image = new ImageView(context); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setPadding(dp(context, 4), dp(context, 4), dp(context, 4), dp(context, 4));
        image.setVisibility(View.GONE); slot.addView(image, new FrameLayout.LayoutParams(-1, -1));
        slot.setMinimumWidth(dp(context, size)); slot.setMinimumHeight(dp(context, size));
        return slot;
    }
    static void bindIcon(FrameLayout slot, Drawable drawable) {
        TextView fallback = (TextView)slot.getChildAt(0); ImageView image = (ImageView)slot.getChildAt(1);
        image.setImageDrawable(drawable);
        fallback.setVisibility(drawable == null ? View.VISIBLE : View.GONE);
        image.setVisibility(drawable == null ? View.GONE : View.VISIBLE);
    }
    static void dialog(AlertDialog dialog) {
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(shape(dialog.getContext(), SURFACE, 24, false));
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) text(message, 16, MUTED, false);
        for (int which : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            Button button = dialog.getButton(which);
            // Red brand accent only on the positive action; danger stays pink text (DESIGN.md, red and black identity).
            if (button != null) { button.setTextColor(which == AlertDialog.BUTTON_POSITIVE ? ACCENT : TEXT); button.setAllCaps(false); button.setMinHeight(dp(dialog.getContext(),48)); }
        }
    }
}
