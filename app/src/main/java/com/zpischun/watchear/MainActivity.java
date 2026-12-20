package com.zpischun.watchear;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zpischun.watchear.caption.CaptionBuffer;
import com.zpischun.watchear.stt.SherpaStreamingStt;
import com.zpischun.watchear.stt.SpeechEngine;
import com.zpischun.watchear.ui.EngineState;
import com.zpischun.watchear.ui.FontScale;
import com.zpischun.watchear.ui.PhoneScreenRenderer;

/**
 * S1 메인 자막 화면 (v0.10 기본형).
 * 앱을 켜면 모델을 불러온 뒤 바로 듣기 시작하고, 말한 내용을 큰 글씨로 보여 준다.
 */
public class MainActivity extends Activity implements SpeechEngine.Listener {

    private static final String TAG = "Watchear";
    private static final int REQ_MIC = 1;
    private static final int VISIBLE_LINES = 5;
    private static final String PREFS = "watchear";
    private static final String PREF_FONT = "font_scale";

    private SpeechEngine engine;
    private final CaptionBuffer captions = new CaptionBuffer();
    private PhoneScreenRenderer renderer;

    private View statusDot;
    private TextView statusText;
    private TextView messageText;
    private Button pauseButton;
    private Button fontButton;

    private FontScale fontScale = FontScale.LARGE;
    private EngineState state = EngineState.LOADING;
    /** 사용자가 '일시정지'를 누르지 않았으면 true — 준비되는 대로 듣는다. */
    private boolean wantListening = true;
    private boolean resumed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        statusDot = findViewById(R.id.status_dot);
        statusText = findViewById(R.id.status_text);
        messageText = findViewById(R.id.message_text);
        pauseButton = findViewById(R.id.btn_pause);
        fontButton = findViewById(R.id.btn_font);
        Button clearButton = findViewById(R.id.btn_clear);
        TextView versionText = findViewById(R.id.version_text);

        renderer = new PhoneScreenRenderer(this,
                (ScrollView) findViewById(R.id.caption_scroll),
                (LinearLayout) findViewById(R.id.caption_container));

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        fontScale = FontScale.fromKey(prefs.getString(PREF_FONT, null));

        versionText.setText(getString(R.string.version_label, appVersion()));

        pauseButton.setOnClickListener(v -> {
            if (state == EngineState.ERROR && engine.isLoaded()) {
                // 마이크 오류 뒤에는 이 버튼으로 다시 시도한다.
                state = EngineState.PAUSED;
                wantListening = true;
            } else {
                wantListening = !wantListening;
            }
            updateListening();
        });
        fontButton.setOnClickListener(v -> {
            fontScale = fontScale.next();
            prefs.edit().putString(PREF_FONT, fontScale.name()).apply();
            refreshButtons();
            refreshCaptions();
        });
        clearButton.setOnClickListener(v -> {
            captions.clear();
            refreshCaptions();
        });

        engine = new SherpaStreamingStt(getAssets(), this);
        setState(EngineState.LOADING);
        refreshButtons();
        refreshCaptions();
        engine.load();

        if (!hasMicPermission()) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        updateListening();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        // 화면을 벗어나면 마이크를 쓰지 않는다.
        engine.stop();
        if (engine.isLoaded() && state == EngineState.LISTENING) {
            setState(EngineState.PAUSED);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        engine.release();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC) {
            updateListening();
        }
    }

    private boolean hasMicPermission() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    /** 현재 조건(모델 준비, 권한, 화면 보임, 일시정지 여부)에 맞게 듣기를 켜거나 끈다. */
    private void updateListening() {
        if (state == EngineState.ERROR) {
            return;
        }
        if (!engine.isLoaded()) {
            setState(EngineState.LOADING);
        } else if (!hasMicPermission()) {
            engine.stop();
            setState(EngineState.NO_PERMISSION);
            showMessage(getString(R.string.msg_permission));
        } else if (wantListening && resumed) {
            engine.start();
            if (engine.isRunning()) {
                setState(EngineState.LISTENING);
                showMessage(null);
            }
        } else {
            engine.stop();
            setState(EngineState.PAUSED);
        }
        refreshButtons();
        refreshCaptions();
    }

    private void setState(EngineState s) {
        state = s;
        statusText.setText(s.labelRes);
        int color = getColor(s.colorRes);
        statusText.setTextColor(color);
        GradientDrawable dot = (GradientDrawable) statusDot.getBackground().mutate();
        dot.setColor(color);
    }

    private void refreshButtons() {
        pauseButton.setText(wantListening ? R.string.btn_pause : R.string.btn_resume);
        fontButton.setText(getString(R.string.btn_font, getString(fontScale.labelRes)));
    }

    private void refreshCaptions() {
        renderer.render(captions.visible(VISIBLE_LINES), fontScale, state == EngineState.LISTENING);
    }

    private void showMessage(String msg) {
        if (msg == null) {
            messageText.setVisibility(View.GONE);
        } else {
            messageText.setText(msg);
            messageText.setVisibility(View.VISIBLE);
        }
    }

    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    // ── SpeechEngine.Listener (작업 스레드에서 호출되므로 화면 갱신은 UI 스레드로 넘긴다) ──

    @Override
    public void onLoaded() {
        runOnUiThread(this::updateListening);
    }

    @Override
    public void onLoadFailed(String detail) {
        Log.e(TAG, "load failed: " + detail);
        runOnUiThread(() -> {
            setState(EngineState.ERROR);
            showMessage(getString(R.string.msg_load_failed, detail));
        });
    }

    @Override
    public void onPartial(String text) {
        runOnUiThread(() -> {
            captions.setPending(text);
            refreshCaptions();
        });
    }

    @Override
    public void onFinal(String text, long startMs, long endMs) {
        runOnUiThread(() -> {
            captions.addFinal(text, startMs, endMs);
            refreshCaptions();
        });
    }

    @Override
    public void onAudioError(String detail) {
        Log.e(TAG, "audio error: " + detail);
        runOnUiThread(() -> {
            setState(EngineState.ERROR);
            showMessage(getString(R.string.msg_audio_error, detail));
            refreshButtons();
        });
    }
}
