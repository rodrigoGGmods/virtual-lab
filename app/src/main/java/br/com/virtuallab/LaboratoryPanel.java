package br.com.virtuallab;

import android.app.Activity;
import android.view.*;
import android.widget.*;

/** Honest status of the experimental APK fixture loader, separate from GG support. */
final class LaboratoryPanel extends LinearLayout {
    private final Activity activity;
    private final TextView status, description, report;
    private final Button details;
    private String exported = "LABORATÓRIO\nAinda não testado.";
    private boolean attempted;

    LaboratoryPanel(Activity activity) {
        super(activity); this.activity = activity; setOrientation(VERTICAL);
        text(this, "Carregador de laboratório", 28, UiTheme.TEXT, true);
        text(this, "Teste nosso APK em um processo separado.", 16, UiTheme.MUTED, false);
        LinearLayout fixture = card(); addView(fixture);
        text(fixture, "Aplicativo de teste", 20, UiTheme.TEXT, true);
        text(fixture, "Uma Activity real, com contador, recursos próprios, Application e JNI.", 15, UiTheme.MUTED, false);
        Button run = new Button(activity); run.setText("Testar carregador"); UiTheme.button(run, UiTheme.PRIMARY);
        run.setContentDescription("Testar o carregador com o APK de laboratório próprio");
        LayoutParams runLayout = new LayoutParams(-1, -2); runLayout.setMargins(0, dp(12), 0, dp(4)); fixture.addView(run, runLayout);
        LinearLayout result = card(); LayoutParams resultLayout = new LayoutParams(-1, -2); resultLayout.topMargin = dp(16); addView(result, resultLayout);
        text(result, "Resultado do carregador", 18, UiTheme.TEXT, true);
        status = text(result, "Não testado", 20, UiTheme.MUTED, true);
        description = text(result, "Execute o aplicativo de laboratório para obter um resultado real.", 15, UiTheme.MUTED, false);
        report = text(result, "", 14, UiTheme.MUTED, false); report.setTextIsSelectable(true); report.setVisibility(GONE);
        details = new Button(activity); details.setText("Ver relatório"); UiTheme.button(details, UiTheme.SECONDARY);
        details.setVisibility(GONE); result.addView(details, new LayoutParams(-1, -2));
        details.setOnClickListener(view -> {
            boolean expanded = report.getVisibility() == VISIBLE;
            report.setVisibility(expanded ? GONE : VISIBLE); details.setText(expanded ? "Ver relatório" : "Recolher relatório");
        });
        run.setOnClickListener(view -> {
            attempted = true;
            status.setText("Abrindo teste…"); status.setTextColor(UiTheme.ACCENT);
            description.setText("O resultado será atualizado quando você voltar ao Virtual Lab.");
            try { LaboratoryRunner.launch(activity); }
            catch (RuntimeException error) {
                show(false, "Não foi possível abrir o teste.", error.getClass().getSimpleName() + ": " + error.getMessage());
            }
        });
        text(this, "Experimento limitado ao nosso APK. Este teste não comprova suporte a GameGuardian nem a outros jogos.", 14, UiTheme.WARNING, false);
    }
    void onResume() {
        LaboratoryRunner.Result result = LaboratoryRunner.lastResult(activity);
        if (result != null && result.running) {
            status.setText("Teste em andamento"); status.setTextColor(UiTheme.ACCENT);
            description.setText(result.summary); report.setText(result.details);
            details.setVisibility(VISIBLE);
            exported = "LABORATÓRIO\nTeste em andamento\n" + result.summary + "\n" + result.details;
        } else if (result != null) show(result.success, result.summary, result.details);
        else if (attempted) show(false, "Teste encerrado sem resultado.", "O carregador ainda não registrou uma conclusão para esta tentativa.");
    }
    private void show(boolean success, String summary, String technical) {
        status.setText(success ? "Passou no teste" : "Falhou no teste"); status.setTextColor(success ? UiTheme.SUCCESS : UiTheme.DANGER);
        description.setText(summary); report.setText(technical == null ? "Sem detalhes adicionais." : technical);
        report.setVisibility(GONE); details.setVisibility(VISIBLE); details.setText("Ver relatório");
        exported = "LABORATÓRIO\n" + status.getText() + "\n" + description.getText() + "\n" + report.getText();
    }
    String summary() { return exported; }
    void close() { }
    private LinearLayout card() {
        LinearLayout result = new LinearLayout(activity); result.setOrientation(VERTICAL);
        result.setPadding(dp(16), dp(16), dp(16), dp(16)); result.setBackground(UiTheme.shape(activity, UiTheme.SURFACE, 20, false)); return result;
    }
    private TextView text(LinearLayout parent, String value, int size, int color, boolean strong) {
        TextView result = new TextView(activity); result.setText(value); UiTheme.text(result, size, color, strong);
        result.setPadding(0, dp(6), 0, dp(10)); parent.addView(result); return result;
    }
    private int dp(int value) { return UiTheme.dp(activity, value); }
}
