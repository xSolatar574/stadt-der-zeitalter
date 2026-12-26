package de.stadt.zeitalter;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import java.io.*;
public class Main extends Activity {
  private static final String QUELLE = "https://raw.githubusercontent.com/xSolatar574/stadt-der-zeitalter/main/app/";
  private WebView w;
  private Updater up;
  private long last;
  private boolean busy, dead;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    randlos();
    File d = new File(getFilesDir(), "spiel"); d.mkdirs();
    up = new Updater(d, QUELLE, builtin());
    w = new WebView(this);
    w.setBackgroundColor(0xff1b8a9a);
    w.setOverScrollMode(View.OVER_SCROLL_NEVER);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true); // geladene Versionen liegen im privaten App-Ordner
    s.setTextZoom(100);
    s.setMediaPlaybackRequiresUserGesture(false);
    w.setWebChromeClient(new WebChromeClient());
    w.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
        if (url.startsWith("stadt://neustart")) play();
        return !url.startsWith("file:");
      }
      @Override public void onPageFinished(WebView v, String url) {
        abstand();
        v.evaluateJavascript("window.spielBereit===true", new ValueCallback<String>() {
          @Override public void onReceiveValue(String r) { if ("true".equals(r)) up.started(); }
        });
      }
    });
    setContentView(w);
    play();
  }
  /** Zeichnet bis unter die Kamera (ab Android 9). Das Feld fehlt im alten SDK, daher per Reflection. */
  private void randlos() {
    if (android.os.Build.VERSION.SDK_INT < 28) return;
    try {
      android.view.WindowManager.LayoutParams p = getWindow().getAttributes();
      p.getClass().getField("layoutInDisplayCutoutMode").setInt(p, 1);
      getWindow().setAttributes(p);
    } catch (Exception e) { }
  }
  /** Haelt die Leiste oben unter der Kamera, auch wenn die WebView den Abstand nicht selbst meldet. */
  private void abstand() {
    if (android.os.Build.VERSION.SDK_INT < 28) return;
    try {
      Object i = View.class.getMethod("getRootWindowInsets").invoke(w); if (i == null) return;
      Object c = i.getClass().getMethod("getDisplayCutout").invoke(i); if (c == null) return;
      int t = (Integer) c.getClass().getMethod("getSafeInsetTop").invoke(c);
      int px = Math.round(t / getResources().getDisplayMetrics().density);
      w.evaluateJavascript("document.documentElement.style.setProperty('--t','max(env(safe-area-inset-top,0px)," + px + "px)')", null);
    } catch (Exception e) { }
  }
  private int builtin() {
    try {
      BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("version.txt")));
      try { return Integer.parseInt(r.readLine().trim()); } finally { r.close(); }
    } catch (Exception e) { return 0; }
  }
  private void play() {
    File f = up.start();
    w.loadUrl(f == null ? "file:///android_asset/index.html" : "file://" + f.getAbsolutePath());
  }
  private void update() {
    long t = android.os.SystemClock.elapsedRealtime();
    if (busy || last != 0 && t - last < 1800000L) return;
    busy = true; last = t;
    new Thread(new Runnable() {
      @Override public void run() {
        final boolean neu = up.check();
        runOnUiThread(new Runnable() {
          @Override public void run() { busy = false; if (neu && !dead) w.evaluateJavascript("window.updateDa&&window.updateDa()", null); }
        });
      }
    }).start();
  }
  @Override public void onWindowFocusChanged(boolean f) {
    super.onWindowFocusChanged(f);
    if (f) abstand();
    if (f) w.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }
  @Override public void onBackPressed() {
    w.evaluateJavascript("window.zurueck?window.zurueck():false", new ValueCallback<String>() {
      @Override public void onReceiveValue(String v) { if (!"true".equals(v)) moveTaskToBack(true); }
    });
  }
  @Override protected void onPause() { super.onPause(); w.onPause(); }
  @Override protected void onResume() { super.onResume(); w.onResume(); update(); }
  @Override protected void onDestroy() { dead = true; w.destroy(); super.onDestroy(); }
}
