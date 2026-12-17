package br.com.virtuallab;

import android.app.Activity;
import android.os.Build;
import android.view.*;
import android.widget.*;

/** Guest bootstrap failure screen, never presents a failed launch as virtualization. */
final class GuestErrorScreen {
    private GuestErrorScreen() { }
    static void show(Activity activity, String error) {
        activity.getWindow().setStatusBarColor(UiTheme.BACKGROUND);
        activity.getWindow().setNavigationBarColor(UiTheme.BACKGROUND);
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(true); scroll.setBackgroundColor(UiTheme.BACKGROUND);
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else scroll.setFitsSystemWindows(true);
        LinearLayout body = new LinearLayout(activity); body.setOrientation(LinearLayout.VERTICAL);
        int padding = UiTheme.dp(activity, 24); body.setPadding(padding, padding, padding, padding); scroll.addView(body);
        text(activity, body, "LABORATÓRIO", 12, UiTheme.ACCENT, true);
        text(activity, body, "O teste não abriu", 28, UiTheme.TEXT, true);
        text(activity, body, "O carregador encontrou uma falha ao preparar o nosso APK. A sua biblioteca permanece disponível.", 16, UiTheme.MUTED, false);
        TextView detail = text(activity, body, error == null ? "Sem detalhes adicionais." : error, 14, UiTheme.MUTED, false);
        detail.setTextIsSelectable(true); detail.setPadding(padding, padding, padding, padding);
        detail.setBackground(UiTheme.shape(activity, UiTheme.SURFACE, 18, false));
        Button back = new Button(activity); back.setText("Voltar ao laboratório"); UiTheme.button(back, UiTheme.PRIMARY);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2); layout.topMargin = UiTheme.dp(activity, 20); body.addView(back, layout);
        back.setOnClickListener(view -> activity.finish());
        text(activity, body, "Carregamento experimental. Este resultado não indica compatibilidade com outros aplicativos.", 14, UiTheme.WARNING, false);
        activity.setContentView(scroll);
    }
    private static TextView text(Activity activity, LinearLayout parent, String value, int size, int color, boolean strong) {
        TextView result = new TextView(activity); result.setText(value); UiTheme.text(result, size, color, strong);
        int space = UiTheme.dp(activity, 8); result.setPadding(0, space, 0, space); parent.addView(result); return result;
    }
}
