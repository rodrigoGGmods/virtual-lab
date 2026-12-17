package br.com.virtuallab;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Local app picker: launcher-visible packages only, never launches installed apps. */
final class InstalledAppsDialog extends Dialog {
    private final Activity activity;
    private final Consumer<InstalledApps.Item> selected;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService icons = Executors.newFixedThreadPool(2);
    private final LruCache<String, Drawable.ConstantState> iconCache = new LruCache<>(64);
    private int iconGeneration;
    private final List<InstalledApps.Item> all = new ArrayList<>(), filtered = new ArrayList<>();
    private final AppAdapter adapter = new AppAdapter();
    private TextView count, empty;
    private boolean closed;
    /** Non-null in virtual-space mode: packages already inside the space. */
    private final Set<String> virtualAdded;

    InstalledAppsDialog(Activity activity, Consumer<InstalledApps.Item> selected) {
        this(activity, null, selected);
    }
    InstalledAppsDialog(Activity activity, Set<String> virtualAdded, Consumer<InstalledApps.Item> selected) {
        super(activity); this.activity = activity; this.selected = selected; this.virtualAdded = virtualAdded;
    }
    private boolean virtual() { return virtualAdded != null; }
    /** Virtual mode: packages whose manifest carries Google Play license protection. */
    private final Set<String> playLicense = new java.util.HashSet<>();
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(activity); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(16), dp(20), dp(16));
        LinearLayout header = new LinearLayout(activity); header.setGravity(Gravity.CENTER_VERTICAL); root.addView(header);
        TextView title = new TextView(activity); title.setText(virtual() ? "Adicionar app" : "Do celular"); UiTheme.text(title, 24, UiTheme.TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button close = new Button(activity); close.setText("Fechar"); UiTheme.button(close, UiTheme.SECONDARY);
        close.setOnClickListener(view -> dismiss()); header.addView(close);
        TextView description = new TextView(activity);
        description.setText(virtual()
            ? "Escolha um app instalado. No espaço virtual ele terá dados próprios; o app do celular continua como está."
            : "Escolha um aplicativo com tela inicial. O Android pode limitar quais apps aparecem aqui.");
        UiTheme.text(description, 14, UiTheme.MUTED, false); description.setPadding(0, dp(14), 0, dp(16)); root.addView(description);
        EditText search = new EditText(activity); search.setSingleLine(true); search.setHint("Buscar nome ou pacote");
        UiTheme.text(search, 16, UiTheme.TEXT, false); search.setHintTextColor(UiTheme.MUTED);
        search.setPadding(dp(14), dp(12), dp(14), dp(12)); search.setMinimumHeight(dp(52));
        search.setBackground(UiTheme.shape(activity, UiTheme.SURFACE_RAISED, 12, false));
        search.setImeOptions(EditorInfo.IME_ACTION_DONE);
        search.setContentDescription("Buscar aplicativos instalados por nome ou pacote"); root.addView(search);
        count = new TextView(activity); count.setText("Carregando aplicativos…"); UiTheme.text(count, 13, UiTheme.MUTED, false);
        count.setPadding(0, dp(12), 0, dp(12)); root.addView(count);
        FrameLayout resultArea = new FrameLayout(activity); root.addView(resultArea, new LinearLayout.LayoutParams(-1, 0, 1));
        ListView list = new ListView(activity); list.setDivider(null); list.setAdapter(adapter);
        list.setPadding(0, 0, 0, dp(4)); list.setClipToPadding(false); resultArea.addView(list, new FrameLayout.LayoutParams(-1, -1));
        empty = new TextView(activity); empty.setGravity(Gravity.CENTER); empty.setPadding(dp(20), dp(20), dp(20), dp(20));
        empty.setText("Carregando…"); UiTheme.text(empty, 16, UiTheme.MUTED, false);
        resultArea.addView(empty, new FrameLayout.LayoutParams(-1, -1)); list.setEmptyView(empty);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable value) { }
        });
        setContentView(root);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(UiTheme.shape(activity, UiTheme.SURFACE, 24, false));
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        worker.execute(() -> {
            try {
                List<InstalledApps.Item> items = new ArrayList<>(InstalledApps.list(activity.getApplicationContext()));
                if (virtual()) {
                    String self = activity.getPackageName();
                    items.removeIf(item -> self.equals(item.packageName));
                    Collections.sort(items, (a, b) -> Boolean.compare(!isGg(a), !isGg(b)));
                }
                Set<String> protectedApps = new java.util.HashSet<>();
                if (virtual()) for (InstalledApps.Item item : items)
                    if (VirtualSpace.hasPlayLicense(activity.getApplicationContext(), item.packageName)) protectedApps.add(item.packageName);
                main.post(() -> { if (!closed) { playLicense.addAll(protectedApps); all.addAll(items); filter(search.getText().toString()); } });
            } catch (Exception error) {
                main.post(() -> {
                    if (closed) return;
                    count.setText("Não foi possível ler a lista."); empty.setText("Feche e tente novamente. A biblioteca atual permanece intacta.");
                });
            }
        });
        setOnDismissListener(dialog -> release());
    }
    @Override public void show() {
        super.show();
        if (getWindow() != null) {
            int width = activity.getResources().getDisplayMetrics().widthPixels - dp(24);
            int height = (int)(activity.getResources().getDisplayMetrics().heightPixels * .82f);
            getWindow().setLayout(Math.min(width, dp(540)), height);
        }
    }
    private void filter(String query) {
        filtered.clear(); iconGeneration++; String match = normalize(query.trim());
        for (InstalledApps.Item item : all)
            if (normalize(item.label + " " + item.packageName).contains(match)) filtered.add(item);
        count.setText(filtered.size() + (filtered.size() == 1 ? " aplicativo" : " aplicativos"));
        empty.setText(match.isEmpty() ? "Nenhum aplicativo disponível nesta lista." : "Nenhum aplicativo encontrado. Tente outro nome ou pacote.");
        adapter.notifyDataSetChanged();
    }
    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
    private static boolean isGg(InstalledApps.Item item) { return VirtualSpace.isGameGuardian(item.packageName, item.label); }
    private void release() { closed = true; worker.shutdownNow(); icons.shutdownNow(); iconCache.evictAll(); main.removeCallbacksAndMessages(null); }
    @Override public void dismiss() { release(); super.dismiss(); }
    private int dp(int value) { return UiTheme.dp(activity, value); }

    private void requestIcon(FrameLayout slot, InstalledApps.Item item, int generation) {
        if (closed) return;
        String key = item.packageName + "@" + item.version;
        Drawable.ConstantState cached = iconCache.get(key);
        if (cached != null) { UiTheme.bindIcon(slot, cached.newDrawable(activity.getResources())); return; }
        icons.execute(() -> {
            Drawable drawable = null;
            try { drawable = InstalledApps.icon(activity.getApplicationContext(), item.packageName); }
            catch (Exception | LinkageError ignored) { }
            final Drawable icon = drawable;
            if (icon != null && icon.getConstantState() != null) iconCache.put(key, icon.getConstantState());
            main.post(() -> { if (!closed && generation == iconGeneration) UiTheme.bindIcon(slot, icon); });
        });
    }
    private final class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return filtered.size(); }
        @Override public InstalledApps.Item getItem(int position) { return filtered.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View reusable, android.view.ViewGroup parent) {
            InstalledApps.Item item = getItem(position);
            LinearLayout container = new LinearLayout(activity); container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(0, 0, 0, dp(10));
            LinearLayout card = new LinearLayout(activity); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12)); card.setBackground(UiTheme.shape(activity, UiTheme.SURFACE_RAISED, 15, false)); container.addView(card);
            LinearLayout identity = new LinearLayout(activity); identity.setGravity(Gravity.CENTER_VERTICAL); card.addView(identity);
            FrameLayout icon = UiTheme.appIcon(activity, 48);
            LinearLayout.LayoutParams iconLayout = new LinearLayout.LayoutParams(dp(48), dp(48)); iconLayout.rightMargin = dp(12); identity.addView(icon, iconLayout);
            requestIcon(icon, item, iconGeneration);
            LinearLayout label = new LinearLayout(activity); label.setOrientation(LinearLayout.VERTICAL);
            identity.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            TextView name = new TextView(activity); name.setText(item.label); UiTheme.text(name, 18, UiTheme.TEXT, true); label.addView(name);
            boolean gg = virtual() && isGg(item), added = virtual() && virtualAdded.contains(item.packageName);
            boolean licensed = virtual() && playLicense.contains(item.packageName);
            if (gg) {
                TextView badge = new TextView(activity); badge.setText("GameGuardian");
                UiTheme.text(badge, 13, UiTheme.ACCENT, false); badge.setPadding(0, dp(4), 0, 0); label.addView(badge);
            }
            TextView info = new TextView(activity); info.setText(item.packageName + "\nVersão " + item.version);
            UiTheme.text(info, 13, UiTheme.MUTED, false); info.setPadding(0, dp(6), 0, dp(8)); label.addView(info);
            TextView structure = new TextView(activity);
            structure.setText(item.split ? "Conjunto de APKs · " + (item.splitCount + 1) + " partes" : "APK único");
            UiTheme.text(structure, 13, UiTheme.MUTED, false); structure.setPadding(0, dp(6), 0, dp(8)); card.addView(structure);
            if (licensed) {
                TextView warning = new TextView(activity); warning.setText(VirtualSpacePanel.PLAY_LICENSE_NOTICE);
                UiTheme.text(warning, 13, UiTheme.WARNING, false); warning.setPadding(0, 0, 0, dp(8)); card.addView(warning);
            }
            if (added) {
                TextView already = new TextView(activity); already.setText("Já está no espaço virtual");
                UiTheme.text(already, 13, UiTheme.SUCCESS, false); already.setPadding(0, 0, 0, dp(8)); card.addView(already);
            }
            Button add = new Button(activity);
            add.setText(added ? "Adicionado" : virtual() ? "Adicionar ao espaço" : "Adicionar");
            UiTheme.button(add, gg && !added && !licensed ? UiTheme.PRIMARY : UiTheme.SECONDARY);
            add.setEnabled(!added);
            add.setContentDescription(!virtual() ? "Adicionar " + item.label + " à biblioteca"
                : "Adicionar " + item.label + " ao espaço virtual" + (licensed ? ". Atenção: fecha no espaço virtual." : ""));
            add.setOnClickListener(view -> {
                if (closed) return;
                dismiss();
                if (licensed) VirtualSpacePanel.confirmPlayLicense(activity, item.label, () -> selected.accept(item), null);
                else selected.accept(item);
            });
            card.addView(add, new LinearLayout.LayoutParams(-1, -2));
            return container;
        }
    }
}
