package br.com.virtuallab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Home screen: apps inside the virtual space. Layout and copy follow DESIGN.md "Espaço virtual". */
final class VirtualSpacePanel extends LinearLayout {
    private final Activity activity;
    private final Runnable pickApk, openTools;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final TextView status, count;
    private final ProgressBar progress;
    private final Button add, file, retry;
    private final LinearLayout overlayCard, list;
    private final List<VirtualSpace.App> apps = new ArrayList<>();
    private boolean ready, busy, closed, ggOnPhone;

    VirtualSpacePanel(Activity activity, Runnable pickApk, Runnable openTools) {
        super(activity);
        this.activity = activity; this.pickApk = pickApk; this.openTools = openTools;
        setOrientation(VERTICAL);
        label(this, "Espaço virtual", 28, UiTheme.TEXT, true).setPadding(0, dp(6), 0, dp(8));
        label(this, "Apps adicionados aqui rodam juntos dentro do Virtual Lab. É assim que o GameGuardian consegue ver o jogo sem root.",
            16, UiTheme.MUTED, false).setPadding(0, 0, 0, dp(14));

        LinearLayout statusRow = new LinearLayout(activity); statusRow.setGravity(Gravity.CENTER_VERTICAL);
        progress = new ProgressBar(activity);
        progress.setIndeterminateTintList(ColorStateList.valueOf(UiTheme.ACCENT));
        LinearLayout.LayoutParams progressLayout = new LinearLayout.LayoutParams(dp(24), dp(24));
        progressLayout.rightMargin = dp(10); statusRow.addView(progress, progressLayout);
        status = new TextView(activity); UiTheme.text(status, 14, UiTheme.MUTED, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setMaxLines(6);
        statusRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        addView(statusRow);
        retry = new Button(activity); retry.setText("Tentar novamente"); UiTheme.button(retry, UiTheme.SECONDARY);
        retry.setVisibility(GONE); retry.setOnClickListener(v -> refresh());
        addView(retry, margins(-1, 8, 0));

        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout actions = new LinearLayout(activity); actions.setOrientation(stack ? VERTICAL : HORIZONTAL);
        add = new Button(activity); add.setText("Adicionar app"); UiTheme.button(add, UiTheme.PRIMARY);
        add.setContentDescription("Adicionar um app instalado ao espaço virtual");
        add.setOnClickListener(v -> pickInstalled());
        file = new Button(activity); file.setText("Arquivo APK"); UiTheme.button(file, UiTheme.SECONDARY);
        file.setContentDescription("Adicionar um arquivo APK ao espaço virtual");
        file.setOnClickListener(v -> { if (ready && !busy) pickApk.run(); });
        LinearLayout.LayoutParams first = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams second = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        if (stack) second.topMargin = dp(8); else second.leftMargin = dp(8);
        actions.addView(add, first); actions.addView(file, second);
        addView(actions, margins(-1, 14, 14));

        overlayCard = card(this); overlayCard.setVisibility(GONE);

        label(this, "No espaço virtual", 20, UiTheme.TEXT, true).setPadding(0, dp(10), 0, dp(4));
        count = label(this, "", 14, UiTheme.MUTED, false); count.setPadding(0, 0, 0, dp(12));
        list = new LinearLayout(activity); list.setOrientation(VERTICAL); addView(list);

        LinearLayout notice = card(this);
        label(notice, "Antes de usar", 20, UiTheme.TEXT, true).setPadding(0, 0, 0, dp(8));
        label(notice, "Jogos que detectam espaço virtual ou o GameGuardian podem se recusar a abrir. O Virtual Lab não esconde root nem contorna anti-cheat. Teste cada jogo.",
            14, UiTheme.MUTED, false);

        label(this, "Ferramentas", 13, UiTheme.MUTED, false).setPadding(0, dp(18), 0, dp(6));
        Button tools = new Button(activity); tools.setText("Laboratório e diagnóstico"); UiTheme.button(tools, UiTheme.SECONDARY);
        tools.setOnClickListener(v -> openTools.run());
        addView(tools, margins(-1, 0, 8));
        refresh();
    }

    void onResume() { if (ready) renderOverlay(); }

    static final String PLAY_LICENSE_NOTICE = "Usa a verificação de licença do Google Play e fecha no espaço virtual.";
    /** APK copy waiting for the user's answer to the license warning. */
    private File pendingCopy;

    void close() {
        closed = true; worker.shutdownNow(); main.removeCallbacksAndMessages(null);
        File copy = pendingCopy; pendingCopy = null;
        //noinspection ResultOfMethodCallIgnored
        if (copy != null) copy.delete();
    }

    /** Shared warning before adding an app protected by Google Play license checks (DESIGN.md). */
    static void confirmPlayLicense(Activity activity, String label, Runnable add, Runnable cancel) {
        boolean named = label != null && !label.trim().isEmpty();
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(named ? label + " fecha no espaço virtual" : "Este app fecha no espaço virtual")
            .setMessage("Este app usa a verificação de licença do Google Play. No espaço virtual essa verificação não passa, "
                + "então ele mostra uma tela de licença e fecha. O Virtual Lab não contorna essa proteção.\n\n"
                + "Adicione só se quiser testar mesmo assim.")
            .setPositiveButton("Adicionar mesmo assim", (d, w) -> add.run())
            .setNegativeButton("Cancelar", (d, w) -> { if (cancel != null) cancel.run(); })
            .setOnCancelListener(d -> { if (cancel != null) cancel.run(); })
            .create();
        dialog.setCancelable(true); dialog.setCanceledOnTouchOutside(true);
        dialog.show(); UiTheme.dialog(dialog);
    }

    /** Loads (or reloads) the engine state and the app list. */
    void refresh() {
        ready = false; setBusy(true);
        progress.setVisibility(VISIBLE); retry.setVisibility(GONE);
        say(apps.isEmpty() ? "Preparando o espaço virtual…" : "Atualizando…", UiTheme.MUTED);
        worker.execute(() -> {
            try {
                List<VirtualSpace.App> loaded = VirtualSpace.list(activity.getApplicationContext());
                boolean gg = false;
                for (InstalledApps.Item item : InstalledApps.list(activity.getApplicationContext()))
                    if (VirtualSpace.isGameGuardian(item.packageName, item.label)) gg = true;
                final boolean phoneGg = gg;
                ui(() -> { apps.clear(); apps.addAll(loaded); ggOnPhone = phoneGg; ready = true; setBusy(false);
                    progress.setVisibility(GONE); say("", UiTheme.MUTED); render(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); add.setEnabled(false); file.setEnabled(false);
                    say("O espaço virtual não iniciou\n" + message(error), UiTheme.DANGER); retry.setVisibility(VISIBLE); });
            }
        });
    }

    /** Called by the activity with an APK chosen in the document picker. */
    void addApk(Uri uri) {
        if (!ready || busy) return;
        setBusy(true); progress.setVisibility(VISIBLE); say("Lendo o arquivo…", UiTheme.MUTED);
        worker.execute(() -> {
            File copy = new File(activity.getCacheDir(), "espaco-virtual-import.apk");
            try {
                try (InputStream input = activity.getContentResolver().openInputStream(uri);
                     OutputStream output = new FileOutputStream(copy)) {
                    if (input == null) throw new java.io.IOException("Arquivo indisponível.");
                    byte[] buffer = new byte[64 * 1024]; int read;
                    while ((read = input.read(buffer)) > 0) output.write(buffer, 0, read);
                }
                String label = archiveLabel(copy);
                boolean licensed = VirtualSpace.hasPlayLicense(activity.getApplicationContext(), copy);
                ui(() -> {
                    if (!licensed) { installFile(copy, label); return; }
                    pendingCopy = copy; progress.setVisibility(GONE); say("", UiTheme.MUTED);
                    confirmPlayLicense(activity, label, () -> { pendingCopy = null; installFile(copy, label); }, () -> {
                        pendingCopy = null;
                        //noinspection ResultOfMethodCallIgnored
                        copy.delete();
                        setBusy(false);
                        say(label != null ? label + " não foi adicionado." : "O arquivo não foi adicionado.", UiTheme.MUTED);
                    });
                });
            } catch (Exception error) {
                //noinspection ResultOfMethodCallIgnored
                copy.delete();
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    say("Não foi possível adicionar o arquivo\n" + message(error), UiTheme.DANGER); });
            }
        });
    }

    private String archiveLabel(File apk) {
        try {
            PackageManager pm = activity.getPackageManager();
            PackageInfo info = pm.getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (info == null || info.applicationInfo == null) return null;
            info.applicationInfo.sourceDir = apk.getAbsolutePath();
            info.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            CharSequence label = info.applicationInfo.loadLabel(pm);
            return label == null || label.toString().trim().isEmpty() ? null : label.toString();
        } catch (RuntimeException e) { return null; }
    }

    private void installFile(File copy, String label) {
        progress.setVisibility(VISIBLE);
        say(label != null ? "Adicionando " + label + " ao espaço virtual…" : "Adicionando arquivo ao espaço virtual…", UiTheme.MUTED);
        worker.execute(() -> {
            try {
                String name = VirtualSpace.addFile(activity.getApplicationContext(), copy);
                String shown = label != null ? label : name;
                ui(() -> { say(shown + " foi adicionado ao espaço virtual.", UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    say("Não foi possível adicionar o arquivo\n" + message(error), UiTheme.DANGER); });
            } finally {
                //noinspection ResultOfMethodCallIgnored
                copy.delete();
            }
        });
    }

    private void pickInstalled() {
        if (!ready || busy) return;
        Set<String> inside = new HashSet<>();
        for (VirtualSpace.App app : apps) inside.add(app.packageName);
        new InstalledAppsDialog(activity, inside, item -> addInstalled(item.packageName, item.label)).show();
    }

    private void addInstalled(String packageName, String label) {
        if (!ready || busy) return;
        setBusy(true); progress.setVisibility(VISIBLE);
        say("Adicionando " + label + " ao espaço virtual…", UiTheme.MUTED);
        worker.execute(() -> {
            try {
                VirtualSpace.addInstalled(packageName);
                ui(() -> { say(label + " foi adicionado ao espaço virtual.", UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    say("Não foi possível adicionar " + label + "\n" + message(error), UiTheme.DANGER); });
            }
        });
    }

    private void reloadList() {
        worker.execute(() -> {
            try {
                List<VirtualSpace.App> loaded = VirtualSpace.list(activity.getApplicationContext());
                ui(() -> { apps.clear(); apps.addAll(loaded); progress.setVisibility(GONE); setBusy(false); render(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); say(message(error), UiTheme.DANGER); });
            }
        });
    }

    private void open(VirtualSpace.App app, Button button) {
        if (busy) return;
        button.setEnabled(false); button.setText("Abrindo…");
        worker.execute(() -> {
            try {
                VirtualSpace.launch(app.packageName);
                ui(() -> { button.setEnabled(true); button.setText("Abrir"); say("", UiTheme.MUTED); });
            } catch (Exception error) {
                ui(() -> { button.setEnabled(true); button.setText("Abrir");
                    say("Não foi possível abrir " + app.label + "\n" + message(error)
                        + "\nAlguns jogos recusam abrir em espaço virtual ou com o GameGuardian presente. O Virtual Lab não contorna essas proteções.",
                        UiTheme.WARNING); });
            }
        });
    }

    private void confirmRemove(VirtualSpace.App app) {
        if (busy) return;
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Remover " + app.label + " do espaço virtual?")
            .setMessage("Os dados desse app dentro do espaço virtual serão apagados, como progresso, configurações e logins. O app instalado no celular não muda.")
            .setPositiveButton("Remover", (d, w) -> remove(app))
            .setNegativeButton("Cancelar", null)
            .create();
        dialog.show(); UiTheme.dialog(dialog);
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positive != null) positive.setTextColor(UiTheme.DANGER);
    }

    private void remove(VirtualSpace.App app) {
        setBusy(true); progress.setVisibility(VISIBLE); say("Removendo " + app.label + "…", UiTheme.MUTED);
        worker.execute(() -> {
            try {
                VirtualSpace.remove(app.packageName);
                ui(() -> { say(app.label + " foi removido do espaço virtual.", UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    say("Não foi possível remover " + app.label + "\n" + message(error), UiTheme.DANGER); });
            }
        });
    }

    private void render() {
        list.removeAllViews();
        count.setText(apps.size() == 1 ? "1 app" : apps.size() + " apps");
        boolean ggInside = false;
        for (VirtualSpace.App app : apps) if (app.gameGuardian) ggInside = true;
        if (apps.isEmpty()) {
            LinearLayout empty = card(list);
            label(empty, "Nenhum app no espaço virtual", 20, UiTheme.TEXT, true).setPadding(0, 0, 0, dp(8));
            label(empty, "Adicione o GameGuardian e o jogo que você quer usar com ele. Os dois precisam estar aqui dentro.", 14, UiTheme.MUTED, false);
        }
        if (ggOnPhone && !ggInside) {
            Button addGg = new Button(activity); addGg.setText("Adicionar GameGuardian"); UiTheme.button(addGg, UiTheme.PRIMARY);
            addGg.setOnClickListener(v -> addGameGuardian());
            list.addView(addGg, margins(-1, 0, 14));
        }
        for (VirtualSpace.App app : apps) list.addView(appCard(app));
        renderOverlay();
    }

    private void addGameGuardian() {
        worker.execute(() -> {
            try {
                for (InstalledApps.Item item : InstalledApps.list(activity.getApplicationContext()))
                    if (VirtualSpace.isGameGuardian(item.packageName, item.label)) {
                        ui(() -> addInstalled(item.packageName, item.label));
                        return;
                    }
            } catch (Exception error) {
                ui(() -> say(message(error), UiTheme.DANGER));
            }
        });
    }

    private View appCard(VirtualSpace.App app) {
        LinearLayout card = new LinearLayout(activity); card.setOrientation(VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(12));
        card.setBackground(UiTheme.shape(activity, UiTheme.SURFACE, 20, false));
        LinearLayout identity = new LinearLayout(activity); identity.setGravity(Gravity.CENTER_VERTICAL); card.addView(identity);
        FrameLayout icon = UiTheme.appIcon(activity, 48);
        LinearLayout.LayoutParams iconLayout = new LinearLayout.LayoutParams(dp(48), dp(48)); iconLayout.rightMargin = dp(12);
        identity.addView(icon, iconLayout);
        worker.execute(() -> {
            Drawable drawable = VirtualSpace.icon(activity.getApplicationContext(), app.packageName);
            ui(() -> UiTheme.bindIcon(icon, drawable));
        });
        LinearLayout names = new LinearLayout(activity); names.setOrientation(VERTICAL);
        identity.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        if (app.gameGuardian) label(names, "GameGuardian", 13, UiTheme.ACCENT, false).setPadding(0, 0, 0, dp(2));
        label(names, app.label, 20, UiTheme.TEXT, true);
        label(names, app.packageName, 13, UiTheme.MUTED, false).setPadding(0, dp(4), 0, 0);
        LinearLayout buttons = new LinearLayout(activity); buttons.setGravity(Gravity.CENTER_VERTICAL);
        if (app.playLicense) {
            TextView warning = new TextView(activity); warning.setText(PLAY_LICENSE_NOTICE);
            UiTheme.text(warning, 14, UiTheme.WARNING, false);
            LinearLayout.LayoutParams warningLayout = new LinearLayout.LayoutParams(-1, -2); warningLayout.topMargin = dp(12);
            card.addView(warning, warningLayout);
        }
        Button open = new Button(activity); open.setText("Abrir"); UiTheme.button(open, app.playLicense ? UiTheme.SECONDARY : UiTheme.PRIMARY);
        open.setContentDescription("Abrir " + app.label + " no espaço virtual"
            + (app.playLicense ? ". Atenção: usa a verificação de licença do Google Play e fecha no espaço virtual." : ""));
        open.setOnClickListener(v -> open(app, open));
        Button remove = new Button(activity); remove.setText("Remover"); UiTheme.button(remove, UiTheme.QUIET_DANGER);
        remove.setContentDescription("Remover " + app.label + " do espaço virtual");
        remove.setOnClickListener(v -> confirmRemove(app));
        buttons.addView(open, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams removeLayout = new LinearLayout.LayoutParams(-2, -2); removeLayout.leftMargin = dp(8);
        buttons.addView(remove, removeLayout);
        LinearLayout.LayoutParams buttonsLayout = new LinearLayout.LayoutParams(-1, -2); buttonsLayout.topMargin = dp(12);
        card.addView(buttons, buttonsLayout);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2); layout.bottomMargin = dp(14);
        card.setLayoutParams(layout);
        return card;
    }

    private void renderOverlay() {
        overlayCard.removeAllViews();
        boolean ggInside = false;
        for (VirtualSpace.App app : apps) if (app.gameGuardian) ggInside = true;
        if (!ggInside) { overlayCard.setVisibility(GONE); return; }
        overlayCard.setVisibility(VISIBLE);
        if (Settings.canDrawOverlays(activity)) {
            label(overlayCard, "Sobreposição permitida ao Virtual Lab.", 13, UiTheme.SUCCESS, false);
            return;
        }
        label(overlayCard, "Permitir o botão do GameGuardian", 20, UiTheme.TEXT, true).setPadding(0, 0, 0, dp(8));
        String text = "O GameGuardian roda dentro do Virtual Lab, então a permissão de sobrepor a outros apps precisa ser dada ao Virtual Lab. Toque abaixo e ative Virtual Lab.";
        if ("xiaomi".equalsIgnoreCase(Build.MANUFACTURER))
            text += "\nNa Xiaomi, ative também \"Exibir janelas pop-up\" nas permissões do Virtual Lab.";
        label(overlayCard, text, 14, UiTheme.MUTED, false).setPadding(0, 0, 0, dp(10));
        Button allow = new Button(activity); allow.setText("Permitir sobreposição"); UiTheme.button(allow, UiTheme.PRIMARY);
        allow.setOnClickListener(v -> {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName())));
            } catch (ActivityNotFoundException error) {
                say("Abra Configurações > Apps > Virtual Lab e permita sobrepor a outros apps.", UiTheme.WARNING);
            }
        });
        overlayCard.addView(allow, new LinearLayout.LayoutParams(-1, -2));
    }

    private void setBusy(boolean value) {
        busy = value;
        add.setEnabled(!value && ready); file.setEnabled(!value && ready);
    }
    private void say(String text, int color) {
        status.setText(text); status.setTextColor(color);
        status.setVisibility(text.isEmpty() ? GONE : VISIBLE);
    }
    private void ui(Runnable action) { main.post(() -> { if (!closed && !activity.isDestroyed()) action.run(); }); }
    private static String message(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root && root.getMessage() == null) root = root.getCause();
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }
    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = new LinearLayout(activity); card.setOrientation(VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(UiTheme.shape(activity, UiTheme.SURFACE, 18, false));
        parent.addView(card, margins(-1, 4, 14)); return card;
    }
    private TextView label(LinearLayout parent, String text, int size, int color, boolean heading) {
        TextView view = new TextView(activity); view.setText(text); UiTheme.text(view, size, color, heading);
        parent.addView(view); return view;
    }
    private LinearLayout.LayoutParams margins(int width, int top, int bottom) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(width, -2);
        layout.topMargin = dp(top); layout.bottomMargin = dp(bottom); return layout;
    }
    private int dp(int value) { return UiTheme.dp(activity, value); }
}
