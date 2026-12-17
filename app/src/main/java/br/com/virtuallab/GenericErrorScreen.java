package br.com.virtuallab;

import android.app.Activity;
import android.os.Build;
import android.view.*;
import android.widget.*;

/** Loading/failure UI for an experimental copied-app run, not the installed original. */
final class GenericErrorScreen {
    private GenericErrorScreen() { }
    static void loading(Activity activity, String appLabel) {
        LinearLayout body = screen(activity);
        text(activity, body, "EXECUÇÃO EXPERIMENTAL", 12, UiTheme.ACCENT, true);
        text(activity, body, "Preparando aplicativo", 28, UiTheme.TEXT, true);
        text(activity, body, label(appLabel), 20, UiTheme.TEXT, true);
        LinearLayout state = card(activity); body.addView(state);
        ProgressBar progress = new ProgressBar(activity); progress.setIndeterminate(true);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(UiTheme.ACCENT));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 40));
        size.setMargins(0, dp(activity, 8), 0, dp(activity, 16)); state.addView(progress, size);
        text(activity, state, "Preparando o conjunto de APKs e seus recursos para o teste.", 16, UiTheme.MUTED, false);
        back(activity, body);
        text(activity, body, "O aplicativo instalado no celular não será aberto por este teste.", 14, UiTheme.MUTED, false);
    }
    static void show(Activity activity, String appLabel, String summary, String details) {
        LinearLayout body = screen(activity);
        text(activity, body, "EXECUÇÃO EXPERIMENTAL", 12, UiTheme.ACCENT, true);
        text(activity, body, "Não foi possível abrir", 28, UiTheme.TEXT, true);
        text(activity, body, label(appLabel), 20, UiTheme.TEXT, true);
        text(activity, body, summary == null ? "O teste encontrou uma falha ao preparar este aplicativo." : summary, 16, UiTheme.MUTED, false);
        LinearLayout report = card(activity); body.addView(report);
        text(activity, report, "Detalhes do teste", 18, UiTheme.TEXT, true);
        TextView technical = text(activity, report, details == null ? "Sem detalhes adicionais." : details, 14, UiTheme.MUTED, false);
        technical.setTextIsSelectable(true); technical.setMaxLines(6);
        Button expand = new Button(activity); expand.setText("Ver detalhes"); UiTheme.button(expand, UiTheme.SECONDARY);
        report.addView(expand, new LinearLayout.LayoutParams(-1, -2));
        expand.setOnClickListener(view -> {
            boolean expanded = technical.getMaxLines() == Integer.MAX_VALUE;
            technical.setMaxLines(expanded ? 6 : Integer.MAX_VALUE); expand.setText(expanded ? "Ver detalhes" : "Recolher detalhes");
        });
        back(activity, body);
        text(activity, body, "A compatibilidade varia por aplicativo. Este resultado não valida GameGuardian nem Play Integrity.", 14, UiTheme.WARNING, false);
    }
    private static LinearLayout screen(Activity activity) {
        activity.getWindow().setStatusBarColor(UiTheme.BACKGROUND); activity.getWindow().setNavigationBarColor(UiTheme.BACKGROUND);
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(true); scroll.setBackgroundColor(UiTheme.BACKGROUND);
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else scroll.setFitsSystemWindows(true);
        LinearLayout body = new LinearLayout(activity); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(activity, 24), dp(activity, 24), dp(activity, 24), dp(activity, 24)); scroll.addView(body);
        activity.setContentView(scroll); return body;
    }
    private static LinearLayout card(Activity activity) {
        LinearLayout result = new LinearLayout(activity); result.setOrientation(LinearLayout.VERTICAL);
        result.setPadding(dp(activity, 16), dp(activity, 16), dp(activity, 16), dp(activity, 16));
        result.setBackground(UiTheme.shape(activity, UiTheme.SURFACE, 20, false)); return result;
    }
    private static void back(Activity activity, LinearLayout parent) {
        Button back = new Button(activity); back.setText("Voltar à biblioteca"); UiTheme.button(back, UiTheme.PRIMARY);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2); layout.setMargins(0, dp(activity, 20), 0, dp(activity, 10));
        parent.addView(back, layout); back.setOnClickListener(view -> activity.finish());
    }
    private static TextView text(Activity activity, LinearLayout parent, String value, int size, int color, boolean strong) {
        TextView result = new TextView(activity); result.setText(value); UiTheme.text(result, size, color, strong);
        result.setPadding(0, dp(activity, 6), 0, dp(activity, 12)); parent.addView(result); return result;
    }
    private static String label(String value) { return value == null || value.isEmpty() ? "Aplicativo da biblioteca" : value; }
    private static int dp(Activity activity, int value) { return UiTheme.dp(activity, value); }
}
