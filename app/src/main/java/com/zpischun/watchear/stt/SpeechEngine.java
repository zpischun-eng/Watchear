package com.zpischun.watchear.stt;

/**
 * 음성 인식 엔진 인터페이스.
 * 엔진은 화면을 모른다. 문장(중간·확정)과 시간 정보만 Listener로 내보낸다.
 * 다른 엔진(Android 온디바이스 인식 등)으로 바꿀 때 이 인터페이스만 구현하면 된다.
 */
public interface SpeechEngine {

    interface Listener {
        /** 모델을 다 불러와 듣기를 시작할 수 있음. (작업 스레드에서 호출됨) */
        void onLoaded();

        /** 모델을 불러오지 못함. detail은 개발자용 설명. (작업 스레드에서 호출됨) */
        void onLoadFailed(String detail);

        /** 말하는 중인 문장(확정 전). (녹음 스레드에서 호출됨) */
        void onPartial(String text);

        /** 한 마디가 끝나 확정된 문장. 시간은 듣기 시작 시점부터의 밀리초. (녹음 스레드에서 호출됨) */
        void onFinal(String text, long startMs, long endMs);

        /** 마이크를 열지 못했거나 읽기에 실패함. (녹음 스레드 또는 호출 스레드에서 호출됨) */
        void onAudioError(String detail);
    }

    /** 모델을 백그라운드에서 불러온다. 끝나면 onLoaded 또는 onLoadFailed. */
    void load();

    boolean isLoaded();

    /** 마이크 듣기 시작. 이미 듣는 중이면 아무것도 하지 않는다. */
    void start();

    /** 듣기 멈춤. 말하던 중이던 문장은 확정해서 내보낸다. */
    void stop();

    boolean isRunning();

    /** 엔진 자원 해제. */
    void release();
}
