package com.zpischun.watchear.ui;

import com.zpischun.watchear.R;

/** 화면 상단 상태 표시의 내부 키. 문구와 색은 표시할 때만 리소스에서 꺼낸다. */
public enum EngineState {
    LOADING(R.string.state_loading, R.color.state_loading),
    LISTENING(R.string.state_listening, R.color.state_listening),
    PAUSED(R.string.state_paused, R.color.state_paused),
    NO_PERMISSION(R.string.state_no_permission, R.color.state_error),
    ERROR(R.string.state_error, R.color.state_error);

    public final int labelRes;
    public final int colorRes;

    EngineState(int labelRes, int colorRes) {
        this.labelRes = labelRes;
        this.colorRes = colorRes;
    }
}
