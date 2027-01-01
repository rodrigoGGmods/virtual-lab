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
    private final Button add, file, retry, sendError;
    private final LinearLayout crashCard, obbCard, gmsCard, overlayCard, updateCard, backgroundCard, list;
    private final ExecutorService updates = Executors.newSingleThreadExecutor();
    /** Builds error reports apart from the engine worker, so a stuck operation never blocks the report. */
    private final ExecutorService reports = Executors.newSingleThreadExecutor();
    /** Error currently on the status line, for "Enviar erro ao desenvolvedor". */
    private String shownError;
    private final List<VirtualSpace.App> apps = new ArrayList<>();
    private boolean ready, busy, closed, ggOnPhone;

    VirtualSpacePanel(Activity activity, Runnable pickApk, Runnable openTools) {
        super(activity);
        this.activity = activity; this.pickApk = pickApk; this.openTools = openTools;
        setOrientation(VERTICAL);
        setPadding(0, dp(12), 0, 0);

        LinearLayout statusRow = new LinearLayout(activity); statusRow.setGravity(Gravity.CENTER_VERTICAL);
        progress = new ProgressBar(activity);
        progress.setIndeterminateTintList(ColorStateList.valueOf(UiTheme.ACCENT));
        LinearLayout.LayoutParams progressLayout = new LinearLayout.LayoutParams(dp(24), dp(24));
        progressLayout.rightMargin = dp(10); statusRow.addView(progress, progressLayout);
        status = new TextView(activity); UiTheme.text(status, 14, UiTheme.MUTED, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setMaxLines(12);
        statusRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        addView(statusRow);
        retry = new Button(activity); retry.setText(R.string.retry); UiTheme.button(retry, UiTheme.SECONDARY);
        retry.setVisibility(GONE); retry.setOnClickListener(v -> refresh());
        addView(retry, margins(-1, 8, 0));
        // Point 2 of DESIGN.md "relatório de erro": only while an action error is on the status line.
        sendError = new Button(activity); sendError.setText(R.string.send_error); UiTheme.button(sendError, UiTheme.QUIET);
        sendError.setTextSize(14); sendError.setMaxLines(2); sendError.setContentDescription(G(R.string.status_send_desc));
        sendError.setVisibility(GONE);
        sendError.setOnClickListener(v -> { String error = shownError; if (error != null)
            prepareReport(sendError, R.string.send_error, ErrorReport.Type.ACTION, error, null); });
        LinearLayout.LayoutParams sendErrorLayout = margins(-2, 4, 0); sendErrorLayout.gravity = Gravity.START;
        addView(sendError, sendErrorLayout);

        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout actions = new LinearLayout(activity); actions.setOrientation(stack ? VERTICAL : HORIZONTAL);
        add = new Button(activity); add.setText(R.string.add_app); UiTheme.button(add, UiTheme.PRIMARY);
        add.setContentDescription(G(R.string.add_app_desc));
        add.setOnClickListener(v -> pickInstalled());
        file = new Button(activity); file.setText(R.string.apk_file); UiTheme.button(file, UiTheme.SECONDARY);
        file.setContentDescription(G(R.string.apk_file_desc));
        file.setOnClickListener(v -> { if (ready && !busy) pickApk.run(); });
        LinearLayout.LayoutParams first = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams second = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        if (stack) second.topMargin = dp(8); else second.leftMargin = dp(8);
        actions.addView(add, first); actions.addView(file, second);
        addView(actions, margins(-1, 14, 0));
        Button scripts = new Button(activity); scripts.setText(R.string.scripts); UiTheme.button(scripts, UiTheme.SECONDARY);
        scripts.setContentDescription(G(R.string.scripts_open_desc));
        scripts.setOnClickListener(v -> activity.startActivity(new Intent(activity, ScriptsActivity.class)));
        addView(scripts, margins(-1, 8, 14));

        // One notice at a time, always in the same place: renderCards() decides which.
        crashCard = card(this); obbCard = card(this); gmsCard = card(this); overlayCard = card(this); updateCard = card(this); backgroundCard = card(this);
        crash = ErrorReport.pendingCrash(activity);
        android.content.SharedPreferences known = updatePrefs();
        offerUpdate(known.getString("version", ""), known.getString("page", ""));
        renderCards(true);

        label(this, G(R.string.vs_list_title), 20, UiTheme.TEXT, true).setPadding(0, dp(10), 0, dp(4));
        count = label(this, "", 14, UiTheme.MUTED, false); count.setPadding(0, 0, 0, dp(12));
        list = new LinearLayout(activity); list.setOrientation(VERTICAL); addView(list);


        label(this, G(R.string.tools), 13, UiTheme.MUTED, false).setPadding(0, dp(18), 0, dp(6));
        Button tools = new Button(activity); tools.setText(R.string.lab_and_diagnostics); UiTheme.button(tools, UiTheme.SECONDARY);
        tools.setOnClickListener(v -> openTools.run());
        addView(tools, margins(-1, 0, 8));
        Button problem = new Button(activity); problem.setText(R.string.report_problem); UiTheme.button(problem, UiTheme.SECONDARY);
        problem.setContentDescription(G(R.string.report_problem_desc));
        problem.setOnClickListener(v -> prepareReport(problem, R.string.report_problem, ErrorReport.Type.USER, null, null));
        addView(problem, margins(-1, 0, 0));

        // Discreet support link, last item of the screen (DESIGN.md "Atualização, apoio ao canal e idiomas").
        Button support = new Button(activity); support.setText(R.string.support_channel); UiTheme.button(support, UiTheme.QUIET);
        support.setTextSize(14); support.setContentDescription(G(R.string.support_channel_desc));
        LinearLayout.LayoutParams supportLayout = margins(-2, 16, 8); supportLayout.gravity = Gravity.CENTER_HORIZONTAL;
        addView(support, supportLayout);
        TextView supportFailed = label(this, G(R.string.support_failed), 13, UiTheme.MUTED, false);
        supportFailed.setGravity(Gravity.CENTER); supportFailed.setTextIsSelectable(true);
        supportFailed.setPadding(0, dp(4), 0, 0); supportFailed.setVisibility(GONE);
        support.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE))); supportFailed.setVisibility(GONE); }
            catch (ActivityNotFoundException error) { supportFailed.setVisibility(VISIBLE); }
        });
        refresh();
        reports.execute(() -> ErrorReport.removeOldLogCopies(activity.getApplicationContext()));
    }

    static final String YOUTUBE = "https://www.youtube.com/@rodrigogg3019";
    private static final long UPDATE_INTERVAL_MS = 6L * 60 * 60 * 1000;

    private String G(int id, Object... args) { return activity.getString(id, args); }

    private static final long UPDATE_RETRY_MS = 10L * 60 * 1000;
    private boolean checkingUpdate;
    /** Newer release waiting for an answer, and whether its download page was already opened since the app started. */
    private UpdateChecker.Release update;
    private static boolean updateOpened;

    private android.content.SharedPreferences updatePrefs() { return activity.getSharedPreferences("updates", 0); }

    /** Every 6 h, or 10 minutes after a failed try; a failure keeps the version already known. Silent. Runs apart from the engine worker. */
    private void checkUpdate() {
        android.content.SharedPreferences prefs = updatePrefs(); long now = System.currentTimeMillis();
        long checked = prefs.getLong("checked", 0), tried = prefs.getLong("tried", 0);
        if (checkingUpdate || now >= checked && now - checked < UPDATE_INTERVAL_MS || now >= tried && now - tried < UPDATE_RETRY_MS) return;
        checkingUpdate = true;
        updates.execute(() -> {
            UpdateChecker.Release latest = UpdateChecker.latest();
            if (latest == null) prefs.edit().putLong("tried", now).apply();
            else prefs.edit().putLong("checked", now).remove("tried").putString("version", latest.version).putString("page", latest.page).apply();
            ui(() -> { checkingUpdate = false; if (latest != null) { offerUpdate(latest.version, latest.page); renderCards(false); } });
        });
    }

    private void offerUpdate(String version, String page) {
        String dismissed = updatePrefs().getString("dismissed", "");
        boolean offer = !version.isEmpty() && UpdateChecker.compare(version, UpdateChecker.installedVersion(activity)) > 0
            && (dismissed.isEmpty() || UpdateChecker.compare(version, dismissed) > 0);
        update = offer ? new UpdateChecker.Release(version, page.isEmpty() ? UpdateChecker.RELEASES_PAGE : page) : null;
    }

    private static final int NONE = 0, UPDATE = 1, OVERLAY = 2, CRASH = 3, OBB = 4, GMS = 5, BACKGROUND = 6;
    private int shownCard = NONE;
    private String crash;
    /** An app inside the space that closed by itself. */
    private GuestExits.Exit guestExit;
    private String shownCrash;
    private String crashKey() { return crash != null ? "own" : guestExit == null ? "" : guestExit.packageName + guestExit.time; }

    /** Android may take a moment to write down why a process ended, so it asks twice. */
    private void checkGuestExits() {
        Runnable check = () -> reports.execute(() -> {
            GuestExits.Exit found = ready ? GuestExits.pending(activity.getApplicationContext()) : null;
            ui(() -> { guestExit = found; renderCards(false); });
        });
        check.run(); postDelayed(check, 4000);
    }

    private boolean pending(int card) {
        switch (card) {
            case UPDATE: return update != null && !updateOpened;
            case OVERLAY: return ready && ggInside() && !Settings.canDrawOverlays(activity);
            case CRASH: return crash != null || guestExit != null;
            case OBB: return obbPending();
            case GMS: return gmsPending();
            case BACKGROUND: return backgroundPending();
            default: return false;
        }
    }

    /**
     * The only place that shows or hides a card. A visible one that still waits for an answer is not replaced
     * under the person's finger; the order is applied again when they come back to the screen.
     */
    private void renderCards(boolean reorder) {
        if (busy && ready) return;
        int next = NONE;
        if (!reorder && pending(shownCard)) next = shownCard;
        else for (int card = UPDATE; card <= BACKGROUND && next == NONE; card++) if (pending(card)) next = card;
        LinearLayout[] cards = {null, updateCard, overlayCard, crashCard, obbCard, gmsCard, backgroundCard};
        for (int card = UPDATE; card <= BACKGROUND; card++) if (card != next) cards[card].setVisibility(GONE);
        if (next != NONE && (next != shownCard || cards[next].getVisibility() != VISIBLE || next == UPDATE && !update.version.equals(shownUpdate) || next == CRASH && !crashKey().equals(shownCrash))) {
            cards[next].removeAllViews();
            if (next == UPDATE) showUpdate(); else if (next == OVERLAY) showOverlay(); else if (next == CRASH) showCrash(); else if (next == OBB) showObb(); else if (next == GMS) showGms(); else showBackground();
            cards[next].setVisibility(VISIBLE);
        }
        shownCard = next;
    }
    private String shownUpdate;

    private void showUpdate() {
        String newer = update.version, installed = UpdateChecker.installedVersion(activity), link = update.page; shownUpdate = newer;
        label(updateCard, G(R.string.update_label), 13, UiTheme.MUTED, false);
        label(updateCard, G(R.string.update_title), 16, UiTheme.TEXT, true).setPadding(0, dp(2), 0, 0);
        label(updateCard, G(R.string.update_text, newer, installed), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout buttons = new LinearLayout(activity); buttons.setOrientation(stack ? VERTICAL : HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        Button download = new Button(activity); download.setText(R.string.update_download); UiTheme.button(download, UiTheme.SECONDARY);
        download.setContentDescription(G(R.string.update_download_desc, newer));
        Button later = new Button(activity); later.setText(R.string.update_not_now); UiTheme.button(later, UiTheme.QUIET);
        later.setContentDescription(G(R.string.update_hide_desc, newer));
        LinearLayout.LayoutParams first = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams second = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(-2, -2);
        if (stack) second.topMargin = dp(4); else second.leftMargin = dp(8);
        buttons.addView(download, first); buttons.addView(later, second);
        LinearLayout.LayoutParams buttonsLayout = new LinearLayout.LayoutParams(-1, -2); buttonsLayout.topMargin = dp(12);
        updateCard.addView(buttons, buttonsLayout);
        TextView failed = label(updateCard, G(R.string.update_browser_failed), 13, UiTheme.WARNING, false);
        failed.setTextIsSelectable(true); failed.setPadding(0, dp(8), 0, 0); failed.setVisibility(GONE);
        download.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); failed.setVisibility(GONE); updateOpened = true; }
            catch (ActivityNotFoundException error) { failed.setVisibility(VISIBLE); }
        });
        later.setOnClickListener(v -> { updatePrefs().edit().putString("dismissed", newer).apply(); update = null; renderCards(false); });
    }

    void onResume() {
        if (shownCard == OVERLAY && Settings.canDrawOverlays(activity)) say(G(R.string.overlay_allowed), UiTheme.SUCCESS);
        if (restartForObb()) return;
        renderCards(true); checkUpdate(); checkGuestExits();
    }

    /** Battery optimization hint (DESIGN.md "Abertura confiável e uso contínuo"); one request on screen at a time. */
    private boolean backgroundPending() {
        android.os.PowerManager power = (android.os.PowerManager) activity.getSystemService(android.content.Context.POWER_SERVICE);
        return ready && !apps.isEmpty() && !activity.getSharedPreferences("background", 0).getBoolean("dismissed", false)
            && power != null && !power.isIgnoringBatteryOptimizations(activity.getPackageName());
    }
    private void showBackground() {
        label(backgroundCard, G(R.string.background_label), 13, UiTheme.MUTED, false);
        label(backgroundCard, G(R.string.background_title), 16, UiTheme.TEXT, true).setPadding(0, dp(2), 0, 0);
        label(backgroundCard, G(R.string.background_text), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        if ("xiaomi".equalsIgnoreCase(Build.MANUFACTURER))
            label(backgroundCard, G(R.string.background_xiaomi), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout buttons = new LinearLayout(activity); buttons.setOrientation(stack ? VERTICAL : HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        Button settings = new Button(activity); settings.setText(R.string.background_open_settings); UiTheme.button(settings, UiTheme.SECONDARY);
        settings.setContentDescription(G(R.string.background_open_settings_desc));
        Button later = new Button(activity); later.setText(R.string.update_not_now); UiTheme.button(later, UiTheme.QUIET);
        later.setContentDescription(G(R.string.background_dismiss_desc));
        LinearLayout.LayoutParams first = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams second = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(-2, -2);
        if (stack) second.topMargin = dp(4); else second.leftMargin = dp(8);
        buttons.addView(settings, first); buttons.addView(later, second);
        LinearLayout.LayoutParams buttonsLayout = new LinearLayout.LayoutParams(-1, -2); buttonsLayout.topMargin = dp(12);
        backgroundCard.addView(buttons, buttonsLayout);
        TextView failed = label(backgroundCard, G(R.string.background_open_failed), 13, UiTheme.WARNING, false);
        failed.setPadding(0, dp(8), 0, 0); failed.setVisibility(GONE);
        settings.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); failed.setVisibility(GONE); }
            catch (ActivityNotFoundException | SecurityException error) { failed.setVisibility(VISIBLE); }
        });
        later.setOnClickListener(v -> { activity.getSharedPreferences("background", 0).edit().putBoolean("dismissed", true).apply(); renderCards(false); });
    }

    /** Point 1: card for the latest unexpected close of our own processes, until dismissed or sent. */
    private void showCrash() {
        shownCrash = crashKey();
        if (crash == null) { showGuestExit(); return; }
        label(crashCard, G(R.string.crash_label), 13, UiTheme.MUTED, false);
        label(crashCard, G(R.string.crash_title), 16, UiTheme.TEXT, true).setPadding(0, dp(2), 0, 0);
        label(crashCard, G(R.string.crash_text), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        Button send = new Button(activity); send.setText(R.string.send_error); UiTheme.button(send, UiTheme.SECONDARY);
        send.setContentDescription(G(R.string.crash_send_desc));
        send.setOnClickListener(v -> prepareReport(send, R.string.send_error, ErrorReport.Type.CRASH, crash, () -> {
            ErrorReport.markCrashHandled(activity); ownCrashAnswered(); }));
        crashCard.addView(send, margins(-1, 12, 0));
        Button dismiss = new Button(activity); dismiss.setText(R.string.crash_dismiss); UiTheme.button(dismiss, UiTheme.QUIET);
        dismiss.setContentDescription(G(R.string.crash_dismiss_desc));
        dismiss.setOnClickListener(v -> { ErrorReport.markCrashHandled(activity); ownCrashAnswered(); });
        crashCard.addView(dismiss, margins(-1, 4, 0));
    }

    /** When the engine fell, the app's close is the same problem: one card is enough. */
    private void ownCrashAnswered() {
        crash = null;
        if (guestExit != null && guestExit.kind == ExitPolicy.Kind.ENGINE) { GuestExits.handled(activity, guestExit); guestExit = null; }
        renderCards(false);
    }

    /** DESIGN.md "0.23.0": an app inside the space closed by itself. */
    private void showGuestExit() {
        GuestExits.Exit exit = guestExit;
        VirtualSpace.App app = null;
        for (VirtualSpace.App each : apps) if (each.packageName.equals(exit.packageName)) app = each;
        boolean license = app != null && app.playLicense;
        int reason = exit.kind == ExitPolicy.Kind.ANR ? R.string.guest_crash_anr : exit.kind == ExitPolicy.Kind.MEMORY ? R.string.guest_crash_memory
            : exit.kind == ExitPolicy.Kind.EARLY_EXIT ? R.string.guest_crash_early : exit.kind == ExitPolicy.Kind.ENGINE ? R.string.guest_crash_engine : R.string.guest_crash_error;
        label(crashCard, G(R.string.crash_label), 13, UiTheme.MUTED, false);
        label(crashCard, G(R.string.guest_crash_title, app == null ? G(R.string.guest_crash_unnamed) : app.label), 16, UiTheme.TEXT, true).setPadding(0, dp(2), 0, 0);
        label(crashCard, G(license ? R.string.license_notice : reason), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        Runnable answered = () -> { GuestExits.handled(activity, exit); guestExit = null; renderCards(false); };
        if (!license) {
            Button send = new Button(activity); send.setText(R.string.send_error); UiTheme.button(send, UiTheme.SECONDARY);
            send.setContentDescription(G(R.string.crash_send_desc));
            send.setOnClickListener(v -> prepareReport(send, R.string.send_error, ErrorReport.Type.CRASH,
                "App inside the space closed by itself: " + exit.packageName + "\nKind: " + exit.kind, answered));
            crashCard.addView(send, margins(-1, 12, 0));
        }
        Button dismiss = new Button(activity); dismiss.setText(R.string.crash_dismiss); UiTheme.button(dismiss, UiTheme.QUIET);
        dismiss.setContentDescription(G(R.string.crash_dismiss_desc));
        dismiss.setOnClickListener(v -> answered.run());
        crashCard.addView(dismiss, margins(-1, license ? 12 : 4, 0));
    }

    /** Collects the report on a worker ("Preparando o relatório…" on the button), then opens the preview. */
    private void prepareReport(Button trigger, int title, ErrorReport.Type type, String error, Runnable onEmailOpen) {
        if (!trigger.isEnabled()) return;
        CharSequence normal = trigger.getText();
        trigger.setEnabled(false); trigger.setText(R.string.report_preparing);
        reports.execute(() -> {
            String report = ErrorReport.build(activity.getApplicationContext(), type, error);
            ui(() -> { trigger.setEnabled(true); trigger.setText(normal);
                ReportDialog.show(activity, title, type, error, report, onEmailOpen); });
        });
    }

    /** APK copy waiting for the user's answer to the license warning. */
    private File pendingCopy;

    void close() {
        closed = true; worker.shutdownNow(); updates.shutdownNow(); reports.shutdownNow(); main.removeCallbacksAndMessages(null);
        File copy = pendingCopy; pendingCopy = null;
        //noinspection ResultOfMethodCallIgnored
        if (copy != null) copy.delete();
    }

    /** Shared warning before adding an app protected by Google Play license checks (DESIGN.md). */
    static void confirmPlayLicense(Activity activity, String label, Runnable add, Runnable cancel) {
        boolean named = label != null && !label.trim().isEmpty();
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(named ? activity.getString(R.string.license_dialog_title_named, label) : activity.getString(R.string.license_dialog_title))
            .setMessage(R.string.license_dialog_message)
            .setPositiveButton(R.string.add_anyway, (d, w) -> add.run())
            .setNegativeButton(R.string.cancel, (d, w) -> { if (cancel != null) cancel.run(); })
            .setOnCancelListener(d -> { if (cancel != null) cancel.run(); })
            .create();
        dialog.setCancelable(true); dialog.setCanceledOnTouchOutside(true);
        dialog.show(); UiTheme.dialog(dialog);
    }

    /** Loads (or reloads) the engine state and the app list. */
    void refresh() {
        ready = false; setBusy(true);
        progress.setVisibility(VISIBLE); retry.setVisibility(GONE);
        say(G(apps.isEmpty() ? R.string.preparing : R.string.updating), UiTheme.MUTED);
        worker.execute(() -> {
            try {
                List<VirtualSpace.App> loaded = VirtualSpace.list(activity.getApplicationContext());
                boolean gg = false;
                for (InstalledApps.Item item : InstalledApps.list(activity.getApplicationContext()))
                    if (VirtualSpace.isGameGuardian(item.packageName, item.label)) gg = true;
                final boolean phoneGg = gg;
                ui(() -> { apps.clear(); apps.addAll(loaded); ggOnPhone = phoneGg; ready = true; setBusy(false);
                    progress.setVisibility(GONE); say("", UiTheme.MUTED); render(); checkGuestExits(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); add.setEnabled(false); file.setEnabled(false);
                    sayError(G(R.string.engine_not_started, message(error)), UiTheme.DANGER, error); retry.setVisibility(VISIBLE); });
            }
        });
    }

    /** Called by the activity with an APK chosen in the document picker. */
    void addApk(Uri uri) {
        if (!ready || busy) return;
        setBusy(true); progress.setVisibility(VISIBLE); say(G(R.string.reading_file), UiTheme.MUTED);
        worker.execute(() -> {
            File copy = new File(activity.getCacheDir(), "espaco-virtual-import.apk");
            try {
                if (importObb(uri)) return;
                try (InputStream input = activity.getContentResolver().openInputStream(uri);
                     OutputStream output = new FileOutputStream(copy)) {
                    if (input == null) throw new java.io.IOException(G(R.string.file_unavailable));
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
                        say(label != null ? G(R.string.not_added_named, label) : G(R.string.not_added_file), UiTheme.MUTED);
                    });
                });
            } catch (Exception error) {
                //noinspection ResultOfMethodCallIgnored
                copy.delete();
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    if (error instanceof VirtualSpace.KnownLimit) say(G(R.string.add_file_failed, message(error)), UiTheme.WARNING); else sayError(G(R.string.add_file_failed, message(error)), UiTheme.DANGER, error); });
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
        say(label != null ? G(R.string.adding_named, label) : G(R.string.adding_file), UiTheme.MUTED);
        worker.execute(() -> {
            try {
                String name = VirtualSpace.addFile(activity.getApplicationContext(), copy);
                String shown = label != null ? label : name;
                ui(() -> { offerCardsAgain(); say(G(R.string.added_named, shown), UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    if (error instanceof VirtualSpace.KnownLimit) say(G(R.string.add_file_failed, message(error)), UiTheme.WARNING); else sayError(G(R.string.add_file_failed, message(error)), UiTheme.DANGER, error); });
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
        say(G(R.string.adding_named, label), UiTheme.MUTED);
        worker.execute(() -> {
            try {
                VirtualSpace.addInstalled(packageName);
                Runnable copied = copyObb(packageName, label);
                ui(() -> { offerCardsAgain(); say(G(R.string.added_named, label), UiTheme.SUCCESS); if (copied != null) copied.run(); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    if (error instanceof VirtualSpace.KnownLimit) say(G(R.string.add_failed_named, label, message(error)), UiTheme.WARNING); else sayError(G(R.string.add_failed_named, label, message(error)), UiTheme.DANGER, error); });
            }
        });
    }

    private void reloadList() {
        worker.execute(() -> {
            try {
                List<VirtualSpace.App> loaded = VirtualSpace.list(activity.getApplicationContext());
                ui(() -> { apps.clear(); apps.addAll(loaded); progress.setVisibility(GONE); setBusy(false); render(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); sayError(message(error), UiTheme.DANGER, error); });
            }
        });
    }

    // --- Big game files (DESIGN.md "0.23.0", 5) ---

    /** A new app may need what the person declined for the others. */
    private void offerCardsAgain() {
        gmsPrefs().edit().remove("dismissed").apply();
        activity.getSharedPreferences("obb", 0).edit().remove("dismissed").apply();
    }

    private void sayCopying(String label, int percent) {
        ui(() -> {
            if (!busy) { setBusy(true); progress.setVisibility(VISIBLE); }
            status.setAccessibilityLiveRegion(percent > 0 ? ACCESSIBILITY_LIVE_REGION_NONE : ACCESSIBILITY_LIVE_REGION_POLITE); // not every percent aloud
            say(percent < 0 ? G(R.string.adding_file) : G(R.string.obb_copying, label, percent), UiTheme.MUTED);
            status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        });
    }

    /** A game from the phone is here and its OBB folder cannot be read yet. Whether it has such files is unknown until then. */
    private boolean obbPending() {
        if (!ready || ObbFiles.allowed(activity) || activity.getSharedPreferences("obb", 0).getBoolean("dismissed", false)) return false;
        for (VirtualSpace.App app : apps) if (!app.gameGuardian && onPhone(app.packageName)) return true;
        return false;
    }
    private boolean onPhone(String packageName) {
        try { activity.getPackageManager().getPackageInfo(packageName, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    /** The person has just allowed the access: this process still cannot use it, a new one can. Once, never in a loop. */
    private boolean restartForObb() {
        if (!ready || busy || !ObbFiles.allowed(activity)) return false;
        android.content.SharedPreferences prefs = activity.getSharedPreferences("obb", 0);
        if (ObbFiles.readable(activity)) { if (prefs.contains("restarted")) prefs.edit().remove("restarted").apply(); return false; }
        if (prefs.getBoolean("restarted", false)) return false;
        prefs.edit().putBoolean("restarted", true).commit();
        RestartActivity.restart(activity);
        return true;
    }

    private void showObb() {
        label(obbCard, G(R.string.obb_card_title), 16, UiTheme.TEXT, true);
        label(obbCard, G(R.string.obb_card_text), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        Button allow = new Button(activity); allow.setText(R.string.obb_allow); UiTheme.button(allow, UiTheme.SECONDARY);
        allow.setContentDescription(G(R.string.obb_allow_desc));
        allow.setOnClickListener(v -> askObbAccess());
        Button later = new Button(activity); later.setText(R.string.update_not_now); UiTheme.button(later, UiTheme.QUIET);
        later.setContentDescription(G(R.string.obb_dismiss_desc));
        later.setOnClickListener(v -> { activity.getSharedPreferences("obb", 0).edit().putBoolean("dismissed", true).apply(); renderCards(false); });
        obbCard.addView(allow, margins(-1, 12, 0)); obbCard.addView(later, margins(-1, 4, 0));
    }

    /** Storage first, then Android's own screen for "install unknown apps": only with both it opens Android/obb. */
    private void askObbAccess() {
        if (!ObbFiles.storageAllowed(activity)) {
            activity.requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, MainActivity.OBB_STORAGE);
            return;
        }
        if (!ObbFiles.installAllowed(activity)) openSettings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
    }
    void onObbStorageAnswer() {
        if (ObbFiles.storageAllowed(activity)) { askObbAccess(); renderCards(false); }
        else if (!activity.shouldShowRequestPermissionRationale(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)) openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
    }
    private void openSettings(String action) {
        try { activity.startActivity(new Intent(action, Uri.parse("package:" + activity.getPackageName()))); }
        catch (ActivityNotFoundException | SecurityException error) { say(G(R.string.obb_open_failed), UiTheme.WARNING); }
    }

    /** On a worker. Copies what the space lacks; a failure never stops the game from being added or opened. Returns how to tell the result, to run on the screen after the app was added or opened, or null. */
    private Runnable copyObb(String packageName, String label) {
        try {
            int copied = ObbFiles.sync(activity.getApplicationContext(), packageName, percent -> sayCopying(label, percent));
            return copied == 0 ? null : () -> say(G(R.string.obb_done, label), UiTheme.SUCCESS);
        } catch (ObbFiles.NoSpace full) {
            return () -> say(G(R.string.obb_no_space, label, android.text.format.Formatter.formatFileSize(activity, full.needed)), UiTheme.WARNING);
        } catch (java.io.IOException | RuntimeException error) {
            android.util.Log.w("VirtualLab", "OBB of " + packageName + " not copied", error);
            return () -> sayError(G(R.string.obb_failed, label, message(error)), UiTheme.WARNING, error);
        }
    }

    /** On a worker. True when the picked file is an OBB, whatever became of it. */
    private boolean importObb(Uri uri) throws Exception {
        String name = null; long length = -1;
        try (android.database.Cursor cursor = activity.getContentResolver().query(uri, new String[]{android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) { name = cursor.getString(0); if (!cursor.isNull(1)) length = cursor.getLong(1); }
        } catch (RuntimeException ignored) { }
        if (name == null || !name.toLowerCase(java.util.Locale.ROOT).endsWith(".obb")) return false;
        String packageName = ObbFiles.packageOf(name), text; int color = UiTheme.WARNING;
        if (packageName == null) text = G(R.string.obb_bad_name);
        else if (!VirtualSpace.contains(packageName)) text = G(R.string.obb_no_game, packageName);
        else {
            String label = packageName;
            for (VirtualSpace.App app : apps) if (app.packageName.equals(packageName)) label = app.label;
            final String shown = label;
            try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException(G(R.string.file_unavailable));
                ObbFiles.importFile(in, name, length, percent -> sayCopying(shown, percent));
                text = G(R.string.obb_imported, shown); color = UiTheme.SUCCESS;
            } catch (ObbFiles.NoSpace full) { text = G(R.string.obb_no_space, shown, android.text.format.Formatter.formatFileSize(activity, full.needed)); }
        }
        final String said = text; final int tone = color;
        ui(() -> { progress.setVisibility(GONE); setBusy(false); say(said, tone); });
        return true;
    }

    private void open(VirtualSpace.App app, Button button) {
        if (busy) return;
        button.setEnabled(false); button.setText(R.string.opening);
        worker.execute(() -> {
            try {
                Runnable copied = copyObb(app.packageName, app.label);
                VirtualSpace.launch(app.packageName);
                ui(() -> { progress.setVisibility(GONE); setBusy(false); button.setEnabled(true); button.setText(R.string.open); say("", UiTheme.MUTED); if (copied != null) copied.run(); });
            } catch (VirtualSpace.OriginalMissing missing) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); button.setEnabled(true); button.setText(R.string.open);
                    say(G(R.string.open_original_missing, app.label), UiTheme.WARNING);
                    status.requestRectangleOnScreen(new android.graphics.Rect(0, 0, status.getWidth(), status.getHeight()), false); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false); button.setEnabled(true); button.setText(R.string.open);
                    sayError(G(R.string.open_failed, app.label, message(error)), UiTheme.WARNING, error); });
            }
        });
    }

    private void confirmRemove(VirtualSpace.App app) {
        if (busy) return;
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(G(R.string.remove_title, app.label))
            .setMessage(R.string.remove_message)
            .setPositiveButton(R.string.remove, (d, w) -> remove(app))
            .setNegativeButton(R.string.cancel, null)
            .create();
        dialog.show(); UiTheme.dialog(dialog);
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positive != null) positive.setTextColor(UiTheme.DANGER);
    }

    private void remove(VirtualSpace.App app) {
        setBusy(true); progress.setVisibility(VISIBLE); say(G(R.string.removing, app.label), UiTheme.MUTED);
        worker.execute(() -> {
            try {
                VirtualSpace.remove(app.packageName);
                ui(() -> { say(G(R.string.removed, app.label), UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    sayError(G(R.string.remove_failed, app.label, message(error)), UiTheme.DANGER, error); });
            }
        });
    }

    private void render() {
        list.removeAllViews();
        count.setText(getResources().getQuantityString(R.plurals.app_count, apps.size(), apps.size()));
        if (apps.isEmpty()) {
            LinearLayout empty = card(list);
            label(empty, G(R.string.empty_title), 20, UiTheme.TEXT, true).setPadding(0, 0, 0, dp(8));
            label(empty, G(R.string.empty_text), 14, UiTheme.MUTED, false);
        }
        if (ggOnPhone && !ggInside()) {
            Button addGg = new Button(activity); addGg.setText(R.string.add_gameguardian); UiTheme.button(addGg, UiTheme.PRIMARY);
            addGg.setOnClickListener(v -> addGameGuardian());
            list.addView(addGg, margins(-1, 0, 14));
        }
        for (VirtualSpace.App app : apps) list.addView(appCard(app));
        renderCards(false);
    }

    private boolean ggInside() { for (VirtualSpace.App app : apps) if (app.gameGuardian) return true; return false; }

    private android.content.SharedPreferences gmsPrefs() { return activity.getSharedPreferences("gms", 0); }

    /** A guest game is present, the space lacks Google Play Services and the offer was not dismissed. */
    private boolean gmsPending() {
        boolean hasGame = false;
        for (VirtualSpace.App app : apps) if (!app.gameGuardian) hasGame = true;
        return ready && hasGame && !gmsPrefs().getBoolean("dismissed", false) && VirtualSpace.gmsSupported() && !VirtualSpace.gmsInstalled();
    }

    /** Offer to install Google Play Services (DESIGN.md "Cartão Google Play Services"). */
    private void showGms() {
        label(gmsCard, G(R.string.gms_card_title), 16, UiTheme.TEXT, true);
        label(gmsCard, G(R.string.gms_card_text), 14, UiTheme.MUTED, false).setPadding(0, dp(6), 0, 0);
        Button install = new Button(activity); install.setText(R.string.gms_install); UiTheme.button(install, UiTheme.SECONDARY);
        install.setContentDescription(G(R.string.gms_install_desc));
        install.setOnClickListener(v -> confirmInstallGms());
        Button later = new Button(activity); later.setText(R.string.update_not_now); UiTheme.button(later, UiTheme.QUIET);
        later.setContentDescription(G(R.string.gms_dismiss_desc));
        later.setOnClickListener(v -> { gmsPrefs().edit().putBoolean("dismissed", true).apply(); renderCards(false); });
        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout buttons = new LinearLayout(activity); buttons.setOrientation(stack ? VERTICAL : HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams first = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams second = stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(-2, -2);
        if (stack) second.topMargin = dp(4); else second.leftMargin = dp(8);
        buttons.addView(install, first); buttons.addView(later, second);
        LinearLayout.LayoutParams buttonsLayout = new LinearLayout.LayoutParams(-1, -2); buttonsLayout.topMargin = dp(12);
        gmsCard.addView(buttons, buttonsLayout);
    }

    private void confirmInstallGms() {
        if (!ready || busy) return;
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(R.string.gms_dialog_title)
            .setMessage(R.string.gms_dialog_message)
            .setPositiveButton(R.string.gms_do_install, (d, w) -> installGms())
            .setNegativeButton(R.string.cancel, null)
            .create();
        dialog.show(); UiTheme.dialog(dialog);
    }

    private void installGms() {
        setBusy(true); progress.setVisibility(VISIBLE); gmsCard.setVisibility(GONE);
        say(G(R.string.gms_installing), UiTheme.MUTED);
        worker.execute(() -> {
            try {
                VirtualSpace.installGms();
                ui(() -> { say(G(R.string.gms_done), UiTheme.SUCCESS); reloadList(); });
            } catch (Exception error) {
                ui(() -> { progress.setVisibility(GONE); setBusy(false);
                    sayError(G(R.string.gms_failed, message(error)), UiTheme.DANGER, error); render(); });
            }
        });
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
                ui(() -> sayError(message(error), UiTheme.DANGER, error));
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
            TextView warning = new TextView(activity); warning.setText(R.string.license_notice);
            UiTheme.text(warning, 14, UiTheme.WARNING, false);
            LinearLayout.LayoutParams warningLayout = new LinearLayout.LayoutParams(-1, -2); warningLayout.topMargin = dp(12);
            card.addView(warning, warningLayout);
        }
        if (app.gameGuardian) {
            TextView notice = new TextView(activity); notice.setText(R.string.gg_space_notice); UiTheme.text(notice, 13, UiTheme.MUTED, false);
            LinearLayout.LayoutParams noticeLayout = new LinearLayout.LayoutParams(-1, -2); noticeLayout.topMargin = dp(12); card.addView(notice, noticeLayout);
        }
        Button open = new Button(activity); open.setText(R.string.open); UiTheme.button(open, app.playLicense ? UiTheme.SECONDARY : UiTheme.PRIMARY);
        open.setContentDescription(G(app.playLicense ? R.string.open_desc_license : R.string.open_desc, app.label));
        open.setOnClickListener(v -> open(app, open));
        Button remove = new Button(activity); remove.setText(R.string.remove); UiTheme.button(remove, UiTheme.QUIET_DANGER);
        remove.setContentDescription(G(R.string.remove_desc, app.label));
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

    private void showOverlay() {
        label(overlayCard, G(R.string.overlay_title), 20, UiTheme.TEXT, true).setPadding(0, 0, 0, dp(8));
        String text = G(R.string.overlay_text);
        if ("xiaomi".equalsIgnoreCase(Build.MANUFACTURER))
            text += "\n" + G(R.string.overlay_xiaomi);
        label(overlayCard, text, 14, UiTheme.MUTED, false).setPadding(0, 0, 0, dp(10));
        Button allow = new Button(activity); allow.setText(R.string.overlay_allow); UiTheme.button(allow, UiTheme.PRIMARY);
        allow.setOnClickListener(v -> {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName())));
            } catch (ActivityNotFoundException error) {
                say(G(R.string.overlay_manual), UiTheme.WARNING);
            }
        });
        overlayCard.addView(allow, new LinearLayout.LayoutParams(-1, -2));
    }

    private void setBusy(boolean value) {
        busy = value;
        add.setEnabled(!value && ready); file.setEnabled(!value && ready);
        if (!value && ready) renderCards(false);
    }
    private void say(String text, int color) {
        status.setText(text); status.setTextColor(color);
        status.setVisibility(text.isEmpty() ? GONE : VISIBLE);
        shownError = null; sendError.setVisibility(GONE);
    }
    /** An action error: also offers to send it (message shown + stack of the exception). */
    private void sayError(String text, int color, Throwable error) {
        say(text, color);
        shownError = text + "\n" + ErrorReport.stack(error);
        sendError.setVisibility(VISIBLE);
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
