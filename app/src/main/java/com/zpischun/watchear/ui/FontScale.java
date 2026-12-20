package com.zpischun.watchear.ui;

import com.zpischun.watchear.R;

/** 글자 크기 내부 키. 화면 문구는 labelRes로만 바꿔 쓴다. */
public enum FontScale {
    NORMAL(28f, R.string.font_normal),
    LARGE(36f, R.string.font_large),
    XLARGE(46f, R.string.font_xlarge);

    public final float captionSp;
    public final int labelRes;

    FontScale(float captionSp, int labelRes) {
        this.captionSp = captionSp;
        this.labelRes = labelRes;
    }

    public FontScale next() {
        FontScale[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    /** 저장된 키 문자열에서 복원. 모르는 값이면 기본값 LARGE. */
    public static FontScale fromKey(String key) {
        if (key != null) {
            for (FontScale f : values()) {
                if (f.name().equals(key)) {
                    return f;
                }
            }
        }
        return LARGE;
    }
}
