package br.com.virtuallab;

import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.text.style.CharacterStyle;
import android.text.style.UpdateAppearance;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.OverScroller;
import java.util.Arrays;
import java.util.concurrent.*;

/** Lua or plain text area with line numbers, colors, undo and momentum scrolling. Starts read-only. DESIGN.md "Scripts, editor .lua e um aviso por vez". */
final class CodeEditor extends EditText {
    interface Listener { void onTextEdited(); void onSaveShortcut(); }

    private static final class Colored extends CharacterStyle implements UpdateAppearance {
        final int color; final boolean strong;
        Colored(int color, boolean strong) { this.color = color; this.strong = strong; }
        // Fake bold keeps the width of each character, so coloring never moves the text.
        @Override public void updateDrawState(TextPaint paint) { paint.setColor(color); if (strong) paint.setFakeBoldText(true); }
    }

    private final boolean lua;
    private static final int MARGIN_LINES = 60;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final EditHistory history = new EditHistory();
    private final Paint numbers = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint();
    private final OverScroller scroller;
    private final GestureDetector gestures;
    private Listener listener;
    private String content = "";
    private int[] lineStarts = {0};
    private int lineCount = 1, gutter;
    private LuaHighlighter.Tokens tokens;
    private int coloredFrom, coloredTo;
    private boolean ready, editing, wrap, highlight, applying;
    private int changeStart; private String changeBefore = "";
    private final Runnable scan = this::scanNow;

    CodeEditor(Context context, boolean lua) {
        super(context); this.lua = lua;
        setSaveEnabled(false); // up to 256 KB: the state bundle would overflow; the activity keeps a draft
        setBackgroundColor(UiTheme.BACKGROUND); setTextColor(UiTheme.TEXT); setHighlightColor(UiTheme.SYNTAX_SELECTION);
        setTypeface(Typeface.MONOSPACE); setTextSize(14); setLineSpacing(0, 1.3f); setFontFeatureSettings("liga 0, calt 0");
        setGravity(Gravity.TOP | Gravity.START); setIncludeFontPadding(false);
        setTextDirection(TEXT_DIRECTION_LTR); setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE); setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        setVerticalScrollBarEnabled(true); setHorizontalScrollBarEnabled(false); setOverScrollMode(OVER_SCROLL_NEVER);
        setHorizontallyScrolling(true);
        numbers.setTypeface(Typeface.MONOSPACE); numbers.setTextAlign(Paint.Align.RIGHT);
        numbers.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        scroller = new OverScroller(context);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float x, float y) {
                if (hasSelection() && editing) return false;
                scroller.fling(getScrollX(), getScrollY(), wrap ? 0 : (int) -x, (int) -y, 0, maxScrollX(), 0, maxScrollY());
                postInvalidateOnAnimation(); return false;
            }
        });
        gestures.setIsLongpressEnabled(false);
        addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                if (ready && !applying) { changeStart = start; changeBefore = s.subSequence(start, start + count).toString(); }
            }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (ready && !applying) history.add(changeStart, changeBefore, s.subSequence(start, start + count).toString(), SystemClock.uptimeMillis());
            }
            @Override public void afterTextChanged(Editable s) { if (ready) changed(s); }
        });
        setKeyListener(null); setCursorVisible(false);
        ready = true;
    }

    void setListener(Listener value) { listener = value; }

    /** Replaces everything; not an undo step. */
    void load(String text) {
        applying = true;
        highlight = lua && !LuaHighlighter.longLines(text);
        setText(text, BufferType.EDITABLE); setSelection(0);
        applying = false;
    }
    /** Lua shown without colors because of its long lines. */
    boolean colorsOff() { return lua && !highlight; }
    /** Current text, already as a String. */
    String content() { return content; }
    boolean editing() { return editing; }
    boolean canUndo() { return editing && history.canUndo(); }
    boolean canRedo() { return editing && history.canRedo(); }

    void startEditing() {
        if (editing) return;
        editing = true;
        Layout layout = getLayout();
        int at = hasSelection() || layout == null || getScrollY() == 0 ? getSelectionStart() : layout.getLineStart(layout.getLineForVertical(getScrollY()) + 1 < layout.getLineCount() ? layout.getLineForVertical(getScrollY()) + 1 : 0);
        setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        setTypeface(Typeface.MONOSPACE); setHorizontallyScrolling(!wrap);
        setCursorVisible(true); setSelection(Math.max(0, Math.min(at, length())));
        invalidate();
    }

    void setWrap(boolean value) {
        if (wrap == value) return;
        int anchor = 0; Layout layout = getLayout();
        if (layout != null) anchor = layout.getLineStart(layout.getLineForVertical(getScrollY()));
        wrap = value; scroller.forceFinished(true); setHorizontallyScrolling(!value); scrollTo(0, getScrollY());
        final int position = anchor;
        post(() -> { Layout now = getLayout(); if (now != null) scrollTo(0, Math.min(maxScrollY(), now.getLineTop(now.getLineForOffset(Math.min(position, length()))))); color(true); });
    }

    void undo() { if (canUndo()) step(history.undo(), true); }
    void redo() { if (canRedo()) step(history.redo(), false); }
    private void step(EditHistory.Edit edit, boolean back) {
        String from = back ? edit.after : edit.before, to = back ? edit.before : edit.after;
        applying = true;
        try { getText().replace(edit.start, edit.start + from.length(), to); } finally { applying = false; }
        setSelection(Math.min(length(), edit.start + to.length()));
        if (listener != null) listener.onTextEdited();
    }

    void close() { worker.shutdownNow(); main.removeCallbacksAndMessages(null); }

    private void changed(Editable text) {
        // Enter repeats the indentation of the line above. Not in text files: a script may read those spaces.
        if (lua && !applying && editing && changeBefore.isEmpty() && changeStart < text.length() && text.length() == content.length() + 1 && text.charAt(changeStart) == '\n') {
            int start = changeStart; while (start > 0 && text.charAt(start - 1) != '\n') start--;
            int end = start; while (end < changeStart && (text.charAt(end) == ' ' || text.charAt(end) == '\t')) end++;
            if (end > start) { content = text.toString(); int at = changeStart + 1; text.insert(at, text.subSequence(start, end).toString()); return; }
        }
        content = text.toString(); indexLines(); tokens = null;
        main.removeCallbacks(scan);
        if (highlight) main.postDelayed(scan, applying && history.canUndo() ? 200 : applying ? 0 : 200);
        if (!applying && listener != null) listener.onTextEdited();
    }

    private void indexLines() {
        int count = 1; if (lineStarts.length == 0) lineStarts = new int[1]; lineStarts[0] = 0;
        for (int i = content.indexOf('\n'); i >= 0; i = content.indexOf('\n', i + 1)) {
            if (count == lineStarts.length) lineStarts = Arrays.copyOf(lineStarts, count * 2);
            lineStarts[count++] = i + 1;
        }
        lineCount = count; measureGutter();
    }
    private void measureGutter() {
        int side = UiTheme.dp(getContext(), 8);
        int width = (int) Math.ceil(numbers.measureText("0") * Math.max(2, String.valueOf(lineCount).length())) + side * 2;
        if (width == gutter) return;
        gutter = width; setPadding(gutter + side, side, UiTheme.dp(getContext(), 12), side);
    }

    private void scanNow() {
        String text = content;
        try {
            worker.execute(() -> { LuaHighlighter.Tokens found = LuaHighlighter.scan(text);
                main.post(() -> { if (text == content) { tokens = found; color(true); } }); }); // same object: nothing typed since
        } catch (RejectedExecutionException closed) { /* screen closed */ }
    }

    /** Colors what is visible plus a margin; the rest waits until it is scrolled to. */
    private void color(boolean force) {
        Layout layout = getLayout(); Editable text = getText();
        if (layout == null || tokens == null || text.length() != content.length()) return;
        int first = layout.getLineForVertical(getScrollY()), last = layout.getLineForVertical(getScrollY() + getHeight());
        if (!force && layout.getLineStart(first) >= coloredFrom && layout.getLineEnd(last) <= coloredTo) return;
        int from = layout.getLineStart(Math.max(0, first - MARGIN_LINES)), to = layout.getLineEnd(Math.min(layout.getLineCount() - 1, last + MARGIN_LINES));
        for (Colored span : text.getSpans(0, text.length(), Colored.class)) text.removeSpan(span);
        for (int i = tokens.from(from); i < tokens.count && tokens.start[i] < to; i++) {
            int kind = tokens.kind[i];
            int color = kind == LuaHighlighter.KEYWORD ? UiTheme.SYNTAX_KEYWORD : kind == LuaHighlighter.GG ? UiTheme.SYNTAX_GG
                : kind == LuaHighlighter.STRING ? UiTheme.SYNTAX_STRING : kind == LuaHighlighter.NUMBER ? UiTheme.SYNTAX_NUMBER : UiTheme.SYNTAX_COMMENT;
            text.setSpan(new Colored(color, kind == LuaHighlighter.GG), Math.max(from, tokens.start[i]), Math.min(to, tokens.end[i]), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        coloredFrom = from; coloredTo = to;
    }

    private int maxScrollY() { Layout layout = getLayout(); return layout == null ? 0 : Math.max(0, layout.getHeight() - (getHeight() - getPaddingTop() - getPaddingBottom())); }
    private int maxScrollX() {
        Layout layout = getLayout(); if (layout == null || wrap) return 0;
        float widest = 0; int last = layout.getLineForVertical(getScrollY() + getHeight());
        for (int line = layout.getLineForVertical(getScrollY()); line <= last; line++) widest = Math.max(widest, layout.getLineMax(line));
        return Math.max(0, (int) Math.ceil(widest) - (getWidth() - getPaddingLeft() - getPaddingRight()));
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) scroller.forceFinished(true);
        boolean handled = super.onTouchEvent(event); gestures.onTouchEvent(event); return handled;
    }
    @Override public void computeScroll() {
        super.computeScroll();
        if (scroller != null && scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrX(), Math.min(scroller.getCurrY(), maxScrollY())); postInvalidateOnAnimation();
        }
    }
    @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) { super.onScrollChanged(x, y, oldX, oldY); if (ready && y != oldY) color(false); }
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        post(() -> { if (editing && isFocused() && getSelectionEnd() >= 0) bringPointIntoView(getSelectionEnd()); else if (getScrollY() > maxScrollY()) scrollTo(getScrollX(), maxScrollY()); color(false); });
    }

    @Override protected void onDraw(Canvas canvas) {
        Layout layout = getLayout(); int left = getScrollX(), top = getExtendedPaddingTop();
        int current = -1;
        if (editing && layout != null && isFocused() && !hasSelection() && getSelectionStart() >= 0) {
            current = logicalLine(getSelectionStart());
            int end = current + 1 < lineCount ? lineStarts[current + 1] - 1 : length();
            fill.setColor(UiTheme.SURFACE);
            canvas.drawRect(left, top + layout.getLineTop(layout.getLineForOffset(lineStarts[current])), left + getWidth(),
                top + layout.getLineBottom(layout.getLineForOffset(Math.max(lineStarts[current], end))), fill);
        }
        super.onDraw(canvas);
        if (layout == null) return;
        fill.setColor(UiTheme.LINE); int line = UiTheme.dp(getContext(), 1);
        canvas.drawRect(left + gutter - line, getScrollY(), left + gutter, getScrollY() + getHeight(), fill);
        int last = layout.getLineForVertical(getScrollY() + getHeight());
        for (int row = layout.getLineForVertical(Math.max(0, getScrollY() - top)); row <= last; row++) {
            int start = layout.getLineStart(row), logical = logicalLine(start);
            if (lineStarts[logical] != start) continue; // continuation of a wrapped line
            numbers.setColor(logical == current ? UiTheme.TEXT : UiTheme.SYNTAX_COMMENT);
            canvas.drawText(String.valueOf(logical + 1), left + gutter - UiTheme.dp(getContext(), 8), top + layout.getLineBaseline(row), numbers);
        }
    }
    private int logicalLine(int offset) { int found = Arrays.binarySearch(lineStarts, 0, lineCount, offset); return found >= 0 ? found : -found - 2; }

    @Override protected void onSelectionChanged(int start, int end) { super.onSelectionChanged(start, end); if (editing) invalidate(); }
    @Override public boolean onTextContextMenuItem(int id) {
        if (id == android.R.id.undo) { undo(); return true; }
        if (id == android.R.id.redo) { redo(); return true; }
        // Colors and fonts of other apps must not come along with pasted code.
        return super.onTextContextMenuItem(id == android.R.id.paste ? android.R.id.pasteAsPlainText : id);
    }
    @Override public boolean onKeyShortcut(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_S && event.isCtrlPressed()) { if (listener != null) listener.onSaveShortcut(); return true; }
        if (code == KeyEvent.KEYCODE_Z && event.isCtrlPressed()) { if (event.isShiftPressed()) redo(); else undo(); return true; }
        return super.onKeyShortcut(code, event);
    }
}
