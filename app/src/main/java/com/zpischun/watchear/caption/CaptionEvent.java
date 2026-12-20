package com.zpischun.watchear.caption;

/**
 * 화면에 그릴 자막 한 줄.
 * speakerKey는 화자를 가리키는 내부 키(char_0001, guest_01, unknown)이며 화면 문구가 아니다.
 * v0.10은 화자 구분 전이라 모두 SPEAKER_UNKNOWN.
 */
public final class CaptionEvent {

    public static final String SPEAKER_UNKNOWN = "unknown";

    public final long id;
    public final String speakerKey;
    public final String text;
    public final CaptionStatus status;
    public final long startMs;
    public final long endMs;

    public CaptionEvent(long id, String speakerKey, String text, CaptionStatus status, long startMs, long endMs) {
        this.id = id;
        this.speakerKey = speakerKey;
        this.text = text;
        this.status = status;
        this.startMs = startMs;
        this.endMs = endMs;
    }
}
