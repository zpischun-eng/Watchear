package com.zpischun.watchear.caption;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 확정된 자막 목록과 현재 말하는 중인 자막을 보관한다.
 * 메모리에만 있고 파일로 저장하지 않는다. 앱을 닫으면 사라진다.
 */
public final class CaptionBuffer {

    private static final int MAX_KEPT = 100;

    private final List<CaptionEvent> finals = new ArrayList<>();
    private CaptionEvent pending;
    private long nextId = 1;

    public synchronized void setPending(String text) {
        if (text == null || text.isEmpty()) {
            pending = null;
            return;
        }
        long id = pending != null ? pending.id : nextId++;
        pending = new CaptionEvent(id, CaptionEvent.SPEAKER_UNKNOWN, text, CaptionStatus.PENDING, 0, 0);
    }

    public synchronized void addFinal(String text, long startMs, long endMs) {
        long id = pending != null ? pending.id : nextId++;
        pending = null;
        finals.add(new CaptionEvent(id, CaptionEvent.SPEAKER_UNKNOWN, text, CaptionStatus.FINAL, startMs, endMs));
        while (finals.size() > MAX_KEPT) {
            finals.remove(0);
        }
    }

    public synchronized void clear() {
        finals.clear();
        pending = null;
    }

    /** 화면에 보일 줄: 마지막 확정 자막 (visibleLines - 1)개 + 말하는 중인 자막, 또는 확정 자막 visibleLines개. */
    public synchronized List<CaptionEvent> visible(int visibleLines) {
        int finalCount = pending != null ? visibleLines - 1 : visibleLines;
        finalCount = Math.max(0, Math.min(finalCount, finals.size()));
        List<CaptionEvent> out = new ArrayList<>(finals.subList(finals.size() - finalCount, finals.size()));
        if (pending != null) {
            out.add(pending);
        }
        return Collections.unmodifiableList(out);
    }

    public synchronized boolean isEmpty() {
        return finals.isEmpty() && pending == null;
    }
}
