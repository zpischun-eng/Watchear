package com.zpischun.watchear.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zpischun.watchear.R;
import com.zpischun.watchear.caption.CaptionEvent;
import com.zpischun.watchear.caption.CaptionStatus;

import java.util.List;

/**
 * 폰 화면 출력 어댑터.
 * 엔진이 만든 자막(CaptionEvent)을 받아, 표시하는 순간에만 글꼴·색·크기를 적용한다.
 * 나중에 안경용 출력 어댑터를 따로 만들면 엔진은 그대로 쓴다.
 */
public final class PhoneScreenRenderer {

    private final Context context;
    private final ScrollView scroll;
    private final LinearLayout container;

    public PhoneScreenRenderer(Context context, ScrollView scroll, LinearLayout container) {
        this.context = context;
        this.scroll = scroll;
        this.container = container;
    }

    public void render(List<CaptionEvent> lines, FontScale font, boolean showWaitingHint) {
        container.removeAllViews();
        if (lines.isEmpty()) {
            if (showWaitingHint) {
                TextView hint = makeText(context.getString(R.string.hint_waiting), font.captionSp * 0.7f);
                hint.setTextColor(context.getColor(R.color.text_dim));
                container.addView(hint);
            }
            return;
        }
        for (CaptionEvent e : lines) {
            container.addView(makeLine(e, font));
        }
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private View makeLine(CaptionEvent e, FontScale font) {
        TextView tv = makeText(e.text, font.captionSp);
        if (e.status == CaptionStatus.PENDING) {
            tv.setTextColor(context.getColor(R.color.text_pending));
        } else {
            tv.setTextColor(context.getColor(R.color.text_caption));
        }
        // 화자별 스타일은 v0.30(캐릭터)에서 speakerKey → 캐릭터 스타일로 바꿔 적용한다.
        tv.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        return tv;
    }

    private TextView makeText(String text, float sp) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setLineSpacing(0f, 1.15f);
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10,
                context.getResources().getDisplayMetrics());
        tv.setPadding(0, pad, 0, pad);
        return tv;
    }
}
