package br.com.virtuallab;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private static final int VIRTUAL_APK = 1, EXPORT = 2;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView deviceView, isolationView, accessView;
    private VirtualSpacePanel virtualPanel;
    private LaboratoryPanel laboratoryPanel;
    private Button accessButton;
    private AccessProbe accessProbe;
    private String accessReport = "Ainda não testado. Leitura apenas entre processos próprios.";
    private Button probeButton;
    private String isolation = "Ainda não testado.";
    private boolean bound;
    private ServiceConnection connection;
    private final Runnable timeout = () -> finishProbe("Sem resposta do processo isolado. Tente novamente.");

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        accessReport = getPreferences(0).getString("accessReport", accessReport);
        getWindow().setStatusBarColor(UiTheme.BACKGROUND);
        getWindow().setNavigationBarColor(UiTheme.BACKGROUND);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(UiTheme.BACKGROUND);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else root.setFitsSystemWindows(true);
        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(dp(20), dp(16), dp(20), dp(4));
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.logo_mark); logo.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams logoLayout = new LinearLayout.LayoutParams(dp(28), dp(28)); logoLayout.rightMargin = dp(10);
        brand.addView(logo, logoLayout);
        TextView brandName = new TextView(this); brandName.setText(R.string.app_name);
        UiTheme.text(brandName, 20, UiTheme.TEXT, true);
        brand.addView(brandName, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = new TextView(this); version.setText(UpdateChecker.installedVersion(this));
        UiTheme.text(version, 12, UiTheme.MUTED, false);
        version.setPadding(dp(10), dp(6), dp(10), dp(6));
        version.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 8, false)); brand.addView(version);
        root.addView(brand);
        LinearLayout navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL); navigation.setPadding(dp(4), dp(4), dp(4), dp(4));
        navigation.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 16, false));
        LinearLayout.LayoutParams navLayout = new LinearLayout.LayoutParams(-1, -2);
        navLayout.setMargins(dp(20), dp(12), dp(20), dp(16));
        boolean largeNavigation = getResources().getConfiguration().fontScale > 1.25f;
        if (largeNavigation) {
            HorizontalScrollView navigationViewport = new HorizontalScrollView(this);
            navigationViewport.setHorizontalScrollBarEnabled(false);
            navigationViewport.setFillViewport(true);
            navigationViewport.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 16, false));
            navigationViewport.addView(navigation, new HorizontalScrollView.LayoutParams(-2, -2));
            root.addView(navigationViewport, navLayout);
            toolsNavigation = navigationViewport;
        } else { root.addView(navigation, navLayout); toolsNavigation = navigation; }
        toolsNavigation.setVisibility(View.GONE);
        Button libraryTab = new Button(this); libraryTab.setText(R.string.tab_virtual_space);
        Button laboratoryTab = new Button(this); laboratoryTab.setText(R.string.tab_laboratory);
        Button diagnosticsTab = new Button(this); diagnosticsTab.setText(R.string.tab_diagnostics);
        UiTheme.button(libraryTab, UiTheme.TAB); UiTheme.button(laboratoryTab, UiTheme.TAB); UiTheme.button(diagnosticsTab, UiTheme.TAB);
        libraryTab.setTextSize(14); laboratoryTab.setTextSize(14); diagnosticsTab.setTextSize(14);
        for (Button tab : new Button[]{libraryTab, laboratoryTab, diagnosticsTab}) {
            if (largeNavigation) tab.setSingleLine(true);
            navigation.addView(tab, new LinearLayout.LayoutParams(largeNavigation ? -2 : 0, -2, largeNavigation ? 0 : 1));
        }
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), 0, dp(20), dp(24)); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout brandSpacer = new LinearLayout(this); brandSpacer.setMinimumHeight(dp(12)); root.addView(brandSpacer, 1);
        virtualPanel = new VirtualSpacePanel(this, () -> {
            Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            picker.setType("*/*"); picker.addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(picker, VIRTUAL_APK); }
            catch (ActivityNotFoundException error) { showError(getString(R.string.file_picker_unavailable)); }
        }, () -> showTools(scroll, laboratoryTab, diagnosticsTab, libraryTab));
        LinearLayout diagnosticContent = new LinearLayout(this);
        diagnosticContent.setOrientation(LinearLayout.VERTICAL); diagnosticContent.setVisibility(View.GONE);
        laboratoryPanel = new LaboratoryPanel(this); laboratoryPanel.setVisibility(View.GONE);
        content.addView(virtualPanel); content.addView(laboratoryPanel); content.addView(diagnosticContent);
        this.diagnosticContent = diagnosticContent;
        libraryTab.setContentDescription(getString(R.string.back_to_virtual_space));
        libraryTab.setOnClickListener(view -> showVirtualSpace(scroll));
        laboratoryTab.setOnClickListener(view -> {
            virtualPanel.setVisibility(View.GONE); laboratoryPanel.setVisibility(View.VISIBLE); diagnosticContent.setVisibility(View.GONE);
            libraryTab.setSelected(false); laboratoryTab.setSelected(true); diagnosticsTab.setSelected(false);
            laboratoryPanel.onResume(); scroll.scrollTo(0, 0);
        });
        diagnosticsTab.setOnClickListener(view -> {
            virtualPanel.setVisibility(View.GONE); laboratoryPanel.setVisibility(View.GONE); diagnosticContent.setVisibility(View.VISIBLE);
            libraryTab.setSelected(false); laboratoryTab.setSelected(false); diagnosticsTab.setSelected(true); scroll.scrollTo(0, 0);
        });
        content = diagnosticContent;
        label(content, "Diagnóstico", 28, UiTheme.TEXT);
        label(content, "Confira o aparelho e os testes já disponíveis.", 16, UiTheme.MUTED);
        deviceView = section(content, "Seu aparelho", deviceReport());
        section(content, "Ambiente Google", GoogleEnvironment.report(this));
        accessButton = button(content, "Testar acesso entre processos", v -> {
            accessButton.setEnabled(false);
            accessReport = "Teste em andamento.";
            getPreferences(0).edit().putString("accessReport", "Teste anterior interrompido; execute novamente.").apply();
            accessProbe = new AccessProbe(this, (report, done) -> {
                if (isDestroyed()) return;
                accessReport = report; accessView.setText(report);
                if (done) {
                    accessButton.setEnabled(true); accessProbe = null;
                    getPreferences(0).edit().putString("accessReport", report).apply();
                    worker.execute(() -> {
                        File folder = getExternalFilesDir(null);
                        if (folder != null) {
                            try (OutputStream output = new FileOutputStream(new File(folder, "p0-last.txt"))) {
                                String full = "Virtual GG " + UpdateChecker.installedVersion(this) + "\n\n" + deviceReport() + "\n\n" + report;
                                output.write(full.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                            } catch (IOException ignored) { }
                        }
                    });
                }
            });
            accessProbe.start();
        });
        UiTheme.button(accessButton, UiTheme.PRIMARY);
        accessButton.setContentDescription("Executar teste P0 de acesso entre processos");
        accessView = section(content, "Resultado do acesso", accessReport);
        label(content, "O teste usa apenas processos do Virtual GG. Um resultado positivo não confirma compatibilidade com GameGuardian.", 14, UiTheme.MUTED);
        isolationView = section(content, "Processo isolado", isolation);
        probeButton = button(content, "Testar processo isolado", v -> startProbe());
        button(content, "Salvar relatório", v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, "virtual-gg-relatorio.txt");
            try { startActivityForResult(intent, EXPORT); }
            catch (ActivityNotFoundException error) { showError("Não foi possível abrir o seletor."); }
        });
        label(content, "Execução experimental: alguns aplicativos podem não funcionar. GameGuardian e Play Integrity ainda não foram validados.", 14, UiTheme.MUTED);
        setContentView(root);
    }

    private View toolsNavigation;
    private LinearLayout diagnosticContent;

    private void showTools(ScrollView scroll, Button laboratoryTab, Button diagnosticsTab, Button virtualTab) {
        toolsNavigation.setVisibility(View.VISIBLE);
        virtualPanel.setVisibility(View.GONE); laboratoryPanel.setVisibility(View.VISIBLE); diagnosticContent.setVisibility(View.GONE);
        virtualTab.setSelected(false); laboratoryTab.setSelected(true); diagnosticsTab.setSelected(false);
        laboratoryPanel.onResume(); scroll.scrollTo(0, 0);
    }
    private void showVirtualSpace(ScrollView scroll) {
        toolsNavigation.setVisibility(View.GONE);
        virtualPanel.setVisibility(View.VISIBLE); laboratoryPanel.setVisibility(View.GONE); diagnosticContent.setVisibility(View.GONE);
        virtualPanel.onResume(); scroll.scrollTo(0, 0);
    }
    @Override public void onBackPressed() {
        if (toolsNavigation != null && toolsNavigation.getVisibility() == View.VISIBLE) {
            View content = (View) virtualPanel.getParent();
            if (content != null && content.getParent() instanceof ScrollView) { showVirtualSpace((ScrollView) content.getParent()); return; }
        }
        super.onBackPressed();
    }

    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density); }
    private TextView label(LinearLayout parent, String text, int size, int color) {
        TextView view = new TextView(this); view.setText(text);
        UiTheme.text(view, size, color, size >= 20);
        view.setPadding(0, dp(6), 0, dp(10));
        parent.addView(view); return view;
    }
    private TextView section(LinearLayout parent, String heading, String value) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(10));
        card.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 18, false));
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.setMargins(0, dp(10), 0, dp(14)); parent.addView(card, layout);
        label(card, heading, 20, UiTheme.TEXT);
        TextView view = label(card, value, 14, UiTheme.MUTED);
        view.setTextIsSelectable(true); view.setMaxLines(8);
        Button expand = button(card, "Ver detalhes", trigger -> {
            boolean expanded = view.getMaxLines() == Integer.MAX_VALUE;
            view.setMaxLines(expanded ? 8 : Integer.MAX_VALUE);
            ((Button)trigger).setText(expanded ? "Ver detalhes" : "Recolher detalhes");
        });
        expand.setContentDescription("Expandir ou recolher detalhes de " + heading);
        return view;
    }
    private Button button(LinearLayout parent, String text, View.OnClickListener click) {
        Button button = new Button(this); button.setText(text); button.setOnClickListener(click);
        UiTheme.button(button, UiTheme.SECONDARY);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.setMargins(0, dp(4), 0, dp(8)); parent.addView(button, layout);
        return button;
    }
    private String deviceReport() {
        ActivityManagerCompat memory = new ActivityManagerCompat(this);
        return "Modelo: " + Build.MANUFACTURER + " " + Build.MODEL
            + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
            + "\nPatch: " + Build.VERSION.SECURITY_PATCH
            + "\nABIs: " + String.join(", ", Build.SUPPORTED_ABIS)
            + "\nProcesso atual: " + (android.os.Process.is64Bit() ? "64 bits" : "32 bits")
            + "\nRAM total: " + memory.totalMb + " MB"
            + "\nUID principal: " + android.os.Process.myUid()
            + "\nTamanho de página: " + android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE) + " bytes"
            + "\nBuild sem depuração: " + ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0 ? "sim" : "não")
            + "\nCompatibilidade com GameGuardian: ainda não validada";
    }
    private void startProbe() {
        if (bound) return;
        probeButton.setEnabled(false);
        isolationView.setText("Iniciando processo isolado…");
        Messenger receiver = new Messenger(new Handler(Looper.getMainLooper(), message -> {
            int uid = message.getData().getInt("uid", -1);
            int pid = message.getData().getInt("pid", -1);
            boolean separate = uid >= 0 && uid != android.os.Process.myUid()
                && pid > 0 && pid != android.os.Process.myPid();
            finishProbe((separate ? "Isolamento do diagnóstico confirmado." : "Isolamento não confirmado.")
                + "\nUID isolado: " + uid + "\nPID isolado: " + pid
                + "\nEste teste executa apenas nosso diagnóstico; não é um motor de virtualização.");
            return true;
        }));
        connection = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                Message request = Message.obtain(null, 1);
                request.replyTo = receiver;
                try { new Messenger(binder).send(request); }
                catch (RemoteException error) { finishProbe("Falha na comunicação com o processo isolado."); }
            }
            @Override public void onServiceDisconnected(ComponentName name) {
                finishProbe("Processo isolado desconectado.");
            }
        };
        try {
            bound = bindService(new Intent(this, ProbeService.class), connection, BIND_AUTO_CREATE);
            if (!bound) finishProbe("O sistema recusou iniciar o diagnóstico isolado.");
            else main.postDelayed(timeout, 10000);
        } catch (RuntimeException error) { finishProbe("Falha ao iniciar: " + error.getClass().getSimpleName()); }
    }
    private void finishProbe(String result) {
        main.removeCallbacks(timeout);
        if (bound) { unbindService(connection); bound = false; }
        isolation = result;
        isolationView.setText(result);
        probeButton.setEnabled(true);
    }
    static final int OBB_STORAGE = 61;
    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == OBB_STORAGE && results.length > 0) virtualPanel.onObbStorageAnswer();
    }
    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (code == VIRTUAL_APK) {
            virtualPanel.addApk(uri);
        } else if (code == EXPORT) {
            final String report = "Virtual GG " + UpdateChecker.installedVersion(this) + "\n\n" + deviceReport()
                + "\n\nAMBIENTE GOOGLE\n" + GoogleEnvironment.report(this) + "\n\nACESSO P0\n"
                + accessReport + "\n\nISOLAMENTO\n" + isolation + "\n\n" + laboratoryPanel.summary();
            worker.execute(() -> {
                try (OutputStream stream = getContentResolver().openOutputStream(uri, "wt")) {
                    if (stream == null) throw new IOException("Arquivo indisponível");
                    stream.write(report.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    main.post(() -> { if (!isDestroyed()) Toast.makeText(this, "Relatório salvo", Toast.LENGTH_SHORT).show(); });
                } catch (Exception error) {
                    main.post(() -> { if (!isDestroyed()) showError("Falha ao salvar relatório."); });
                }
            });
        }
    }
    private void showError(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    @Override protected void onResume() {
        super.onResume();
        if (laboratoryPanel != null) laboratoryPanel.onResume();
        if (virtualPanel != null) virtualPanel.onResume();
    }
    @Override protected void onDestroy() {
        if (virtualPanel != null) virtualPanel.close();
        if (laboratoryPanel != null) laboratoryPanel.close();
        if (accessProbe != null) { accessProbe.cancel(); accessProbe = null; }
        main.removeCallbacks(timeout);
        if (bound) { unbindService(connection); bound = false; }
        worker.shutdownNow();
        super.onDestroy();
    }
    private static final class ActivityManagerCompat {
        final long totalMb;
        ActivityManagerCompat(Context context) {
            android.app.ActivityManager.MemoryInfo memory = new android.app.ActivityManager.MemoryInfo();
            ((android.app.ActivityManager) context.getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(memory);
            totalMb = memory.totalMem / (1024 * 1024);
        }
    }
}
