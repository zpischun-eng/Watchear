package com.zpischun.watchear.caption;

/** 자막 상태 내부 키. */
public enum CaptionStatus {
    /** 말하는 중 — 아직 확정되지 않은 문장 */
    PENDING,
    /** 한 마디가 끝나 확정된 문장 */
    FINAL
}
