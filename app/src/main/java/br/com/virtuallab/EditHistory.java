package br.com.virtuallab;

import java.util.ArrayDeque;
import java.util.Deque;

/** Undo and redo for the script editor. Continuous typing or erasing is one step. */
final class EditHistory {
    static final int LIMIT = 100;
    static final class Edit {
        int start; String before, after; long time;
        Edit(int start, String before, String after, long time) { this.start = start; this.before = before; this.after = after; this.time = time; }
    }
    private final Deque<Edit> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();

    void add(int start, String before, String after, long time) {
        // Keyboards rewrite the whole word at each key: keep only what really changed.
        int head = 0, limit = Math.min(before.length(), after.length());
        while (head < limit && before.charAt(head) == after.charAt(head)) head++;
        int tail = 0;
        while (tail < limit - head && before.charAt(before.length() - 1 - tail) == after.charAt(after.length() - 1 - tail)) tail++;
        start += head; before = before.substring(head, before.length() - tail); after = after.substring(head, after.length() - tail);
        if (before.isEmpty() && after.isEmpty()) return;
        redo.clear();
        Edit last = undo.peekLast();
        if (last != null && time - last.time < 1000) {
            if (before.isEmpty() && last.before.isEmpty() && start == last.start + last.after.length() && (!last.after.endsWith("\n") || after.trim().isEmpty() && after.indexOf('\n') < 0)) { last.after += after; last.time = time; return; }
            if (after.isEmpty() && last.after.isEmpty() && start + before.length() == last.start) { last.before = before + last.before; last.start = start; last.time = time; return; }
        }
        undo.addLast(new Edit(start, before, after, time));
        if (undo.size() > LIMIT) undo.removeFirst();
    }
    boolean canUndo() { return !undo.isEmpty(); }
    boolean canRedo() { return !redo.isEmpty(); }
    /** The step to revert: put "before" where "after" is. */
    Edit undo() { Edit edit = undo.pollLast(); if (edit != null) { edit.time = 0; redo.addLast(edit); } return edit; }
    /** The step to repeat: put "after" where "before" is. */
    Edit redo() { Edit edit = redo.pollLast(); if (edit != null) undo.addLast(edit); return edit; }
}
