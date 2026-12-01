package hr.nugget.snooker;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.util.ArrayList;

/**
 * Nugget Snooker: the club scoreboard web app, bundled offline in a WebView.
 * Scores live in the WebView's localStorage on this device.
 * Voice input: the page uses the Web Speech API, which Android WebView lacks,
 * so a small JS shim (assets/index.html) forwards it to Android's SpeechRecognizer.
 */
public class MainActivity extends Activity {
    private static final int REQ_MIC = 1;
    private WebView web;
    private SpeechRecognizer recognizer;
    private String pendingLang;
    private boolean paused;
    private String resumeLang;
    private String lastLang;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // A scoreboard should not go dark in the middle of a frame.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(0x0a, 0x2c, 0x20));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        // Ignore Samsung's system font-size setting so the layout stays as designed.
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new SpeechBridge(), "AndroidSpeech");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
        });
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        paused = true;
        if (recognizer != null) recognizer.cancel();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        paused = false;
        if (resumeLang != null) { String l = resumeLang; resumeLang = null; startListening(l); }
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        web.destroy();
        super.onDestroy();
    }

    // ---- Speech ----

    private void emit(String type, String text, boolean isFinal) {
        final String js = "window.__androidSR&&window.__androidSR(" + JSONObject.quote(type) + ","
                + JSONObject.quote(text == null ? "" : text) + "," + isFinal + ")";
        runOnUiThread(new Runnable() { public void run() { web.evaluateJavascript(js, null); } });
    }

    private void startListening(String lang) {
        lastLang = lang;
        if (paused) { resumeLang = lang; return; }  // voice picks up again when the app is back in front
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            emit("error", "service-not-allowed", false);
            emit("end", "", false);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingLang = lang;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new Listener());
        } else {
            recognizer.cancel();
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        if (lang != null && lang.length() > 0) {
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        }
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        recognizer.startListening(i);
    }

    private void stopListening() {
        resumeLang = null;
        if (recognizer != null) recognizer.stopListening();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code != REQ_MIC) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startListening(pendingLang);
        } else {
            emit("error", "not-allowed", false);
            emit("end", "", false);
        }
        pendingLang = null;
    }

    private static String first(Bundle b) {
        if (b == null) return "";
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return (r == null || r.isEmpty()) ? "" : r.get(0);
    }

    private class Listener implements RecognitionListener {
        public void onReadyForSpeech(Bundle params) { emit("start", "", false); }
        public void onBeginningOfSpeech() { }
        public void onRmsChanged(float rmsdB) { }
        public void onBufferReceived(byte[] buffer) { }
        public void onEndOfSpeech() { }
        public void onEvent(int eventType, Bundle params) { }
        public void onPartialResults(Bundle b) {
            String t = first(b);
            if (t.length() > 0) emit("result", t, false);
        }
        public void onResults(Bundle b) {
            String t = first(b);
            if (t.length() > 0) emit("result", t, true);
            emit("end", "", false);
        }
        public void onError(int error) {
            if (paused) { resumeLang = lastLang; return; }
            String e;
            switch (error) {
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: e = "not-allowed"; break;
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: e = "no-speech"; break;
                case SpeechRecognizer.ERROR_NETWORK:
                case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                case SpeechRecognizer.ERROR_SERVER: e = "network"; break;
                case SpeechRecognizer.ERROR_AUDIO: e = "audio-capture"; break;
                default: e = "aborted";
            }
            emit("error", e, false);
            emit("end", "", false);
        }
    }

    /** Called from the page's JS (on a background thread), so hop to the UI thread. */
    private class SpeechBridge {
        @JavascriptInterface
        public void start(final String lang) {
            runOnUiThread(new Runnable() { public void run() { startListening(lang); } });
        }

        @JavascriptInterface
        public void stop() {
            runOnUiThread(new Runnable() { public void run() { stopListening(); } });
        }
    }
}
