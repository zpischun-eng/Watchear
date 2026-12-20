package com.zpischun.watchear.stt;

import android.content.res.AssetManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.SystemClock;
import android.util.Log;

import com.k2fsa.sherpa.onnx.OnlineModelConfig;
import com.k2fsa.sherpa.onnx.OnlineRecognizer;
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OnlineStream;
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * sherpa-onnx 한국어 스트리밍 Zipformer 모델로 실시간 음성 인식.
 * 모든 처리는 기기 안에서 하며, 녹음된 소리는 메모리에서만 쓰고 저장하지 않는다.
 */
public final class SherpaStreamingStt implements SpeechEngine {

    private static final String TAG = "SherpaStreamingStt";

    public static final String MODEL_DIR = "sherpa-onnx-streaming-zipformer-korean-2024-06-16";
    private static final int SAMPLE_RATE = 16000;
    private static final float CHUNK_SECONDS = 0.1f;
    private static final float TAIL_PADDING_SECONDS = 0.5f;

    private final AssetManager assets;
    private final Listener listener;
    private final ExecutorService loader = Executors.newSingleThreadExecutor();

    private volatile OnlineRecognizer recognizer;
    private OnlineStream stream;
    private AudioRecord audioRecord;
    private Thread worker;
    private volatile boolean running = false;

    // 현재 말하는 중인 문장 상태 (녹음 스레드에서만 사용)
    private long listenStartMs = 0;
    private long segmentStartMs = 0;
    private String lastPartial = "";

    public SherpaStreamingStt(AssetManager assets, Listener listener) {
        this.assets = assets;
        this.listener = listener;
    }

    @Override
    public void load() {
        loader.execute(() -> {
            try {
                OnlineTransducerModelConfig transducer = new OnlineTransducerModelConfig();
                transducer.setEncoder(MODEL_DIR + "/encoder-epoch-99-avg-1.int8.onnx");
                transducer.setDecoder(MODEL_DIR + "/decoder-epoch-99-avg-1.onnx");
                transducer.setJoiner(MODEL_DIR + "/joiner-epoch-99-avg-1.int8.onnx");

                OnlineModelConfig model = new OnlineModelConfig();
                model.setTransducer(transducer);
                model.setTokens(MODEL_DIR + "/tokens.txt");
                model.setModelType("zipformer");
                model.setNumThreads(2);

                OnlineRecognizerConfig config = new OnlineRecognizerConfig();
                config.setModelConfig(model);
                config.setEnableEndpoint(true);

                recognizer = new OnlineRecognizer(assets, config);
                listener.onLoaded();
            } catch (Throwable t) {
                Log.e(TAG, "model load failed", t);
                listener.onLoadFailed(t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        });
    }

    @Override
    public boolean isLoaded() {
        return recognizer != null;
    }

    @Override
    public synchronized void start() {
        if (running || recognizer == null) {
            return;
        }
        AudioRecord record = openAudioRecord();
        if (record == null) {
            listener.onAudioError("AudioRecord init failed");
            return;
        }
        try {
            record.startRecording();
        } catch (IllegalStateException | SecurityException e) {
            record.release();
            listener.onAudioError(e.getClass().getSimpleName() + ": " + e.getMessage());
            return;
        }
        audioRecord = record;
        if (stream == null) {
            stream = recognizer.createStream("");
        }
        running = true;
        worker = new Thread(this::recordLoop, "watchear-stt");
        worker.start();
    }

    private AudioRecord openAudioRecord() {
        int minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int bufSize = Math.max(minBuf * 2, (int) (SAMPLE_RATE * CHUNK_SECONDS) * 4);
        // 음성 인식용 입력을 먼저 쓰고, 안 되면 일반 마이크로 바꾼다.
        int[] sources = {MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC};
        for (int source : sources) {
            try {
                AudioRecord r = new AudioRecord(source, SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize);
                if (r.getState() == AudioRecord.STATE_INITIALIZED) {
                    return r;
                }
                r.release();
            } catch (IllegalArgumentException | SecurityException e) {
                Log.w(TAG, "AudioRecord source " + source + " failed", e);
            }
        }
        return null;
    }

    private void recordLoop() {
        short[] buffer = new short[(int) (SAMPLE_RATE * CHUNK_SECONDS)];
        listenStartMs = SystemClock.elapsedRealtime();
        segmentStartMs = 0;
        lastPartial = "";
        try {
            while (running) {
                int n = audioRecord.read(buffer, 0, buffer.length);
                if (n < 0) {
                    listener.onAudioError("AudioRecord.read returned " + n);
                    break;
                }
                if (n == 0) {
                    continue;
                }
                float[] samples = new float[n];
                for (int i = 0; i < n; i++) {
                    samples[i] = buffer[i] / 32768.0f;
                }
                stream.acceptWaveform(samples, SAMPLE_RATE);
                decodeReady();

                String text = currentText();
                if (recognizer.isEndpoint(stream)) {
                    finishSegment(text);
                } else if (!text.equals(lastPartial)) {
                    if (lastPartial.isEmpty() && !text.isEmpty()) {
                        segmentStartMs = nowMs();
                    }
                    lastPartial = text;
                    listener.onPartial(text);
                }
            }
            // 멈출 때 말하던 문장이 있으면 마저 확정한다.
            if (!lastPartial.isEmpty()) {
                stream.acceptWaveform(new float[(int) (SAMPLE_RATE * TAIL_PADDING_SECONDS)], SAMPLE_RATE);
                decodeReady();
                finishSegment(currentText());
            }
        } catch (Throwable t) {
            Log.e(TAG, "record loop failed", t);
            listener.onAudioError(t.getClass().getSimpleName() + ": " + t.getMessage());
        } finally {
            running = false;
            try {
                audioRecord.stop();
            } catch (IllegalStateException ignored) {
                // 이미 멈춘 경우
            }
            audioRecord.release();
            audioRecord = null;
        }
    }

    private void decodeReady() {
        while (recognizer.isReady(stream)) {
            recognizer.decode(stream);
        }
    }

    private String currentText() {
        String text = recognizer.getResult(stream).getText();
        return text == null ? "" : text.trim();
    }

    private void finishSegment(String text) {
        if (!text.isEmpty()) {
            listener.onFinal(text, segmentStartMs, nowMs());
        } else if (!lastPartial.isEmpty()) {
            // 중간 결과만 있고 확정 결과가 비었으면 중간 결과를 지운다.
            listener.onPartial("");
        }
        recognizer.reset(stream);
        lastPartial = "";
        segmentStartMs = nowMs();
    }

    private long nowMs() {
        return SystemClock.elapsedRealtime() - listenStartMs;
    }

    @Override
    public void stop() {
        Thread t;
        synchronized (this) {
            if (!running) {
                return;
            }
            running = false;
            t = worker;
            worker = null;
        }
        if (t != null) {
            try {
                t.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void release() {
        stop();
        loader.shutdown();
        if (stream != null) {
            stream.release();
            stream = null;
        }
        if (recognizer != null) {
            recognizer.release();
            recognizer = null;
        }
    }
}
