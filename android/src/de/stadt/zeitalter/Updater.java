package de.stadt.zeitalter;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.regex.*;
/** Laedt neue Spielversionen und merkt sich, ob sie starten. Reines Java, damit es ohne Handy testbar ist. */
class Updater {
  private static final int MAX = 20 * 1024 * 1024;
  private final File dir; private final String base; private final int builtin;
  Updater(File dir, String base, int builtin) { this.dir = dir; this.base = base; this.builtin = builtin; }

  private File html(int v) { return new File(dir, "spiel-" + v + ".html"); }
  private int num(String name) {
    try { return Integer.parseInt(new String(read(new FileInputStream(new File(dir, name)), 64), "UTF-8").trim()); } catch (Exception e) { return 0; }
  }
  private void num(String name, int v) {
    try { OutputStream o = new FileOutputStream(new File(dir, name)); try { o.write(String.valueOf(v).getBytes("UTF-8")); } finally { o.close(); } } catch (IOException e) { }
  }
  private static byte[] read(InputStream in, int max) throws IOException {
    try {
      ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n;
      while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > max) throw new IOException("zu gross"); }
      return o.toByteArray();
    } finally { in.close(); }
  }
  /** Geladene Version, oder die eingebaute, wenn es keine neuere gibt. */
  synchronized int current() { int v = num("version"); return v > builtin && html(v).isFile() ? v : builtin; }

  /** Vor dem Start: Datei der neuesten Version, null = eingebaute. Zwei Fehlstarts sperren eine Version. */
  synchronized File start() {
    int v = current(); if (v == builtin) return null;
    int f = num("fehlstarts");
    if (f >= 2) { num("gesperrt", v); num("version", 0); num("fehlstarts", 0); html(v).delete(); return null; }
    num("fehlstarts", f + 1); return html(v);
  }
  synchronized void started() {
    num("fehlstarts", 0); int v = current(); File[] l = dir.listFiles();
    if (l != null) for (File f : l) if (f.getName().startsWith("spiel-") && !f.equals(html(v))) f.delete();
  }
  private byte[] get(String name) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(base + name).openConnection();
    c.setConnectTimeout(8000); c.setReadTimeout(20000); c.setUseCaches(false);
    try { if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode()); return read(c.getInputStream(), MAX); } finally { c.disconnect(); }
  }
  /** true, wenn eine neue Version vollstaendig geladen und geprueft wurde. */
  boolean check() {
    try {
      String j = new String(get("version.json"), "UTF-8");
      Matcher a = Pattern.compile("\"version\"\\s*:\\s*(\\d{1,9})").matcher(j), b = Pattern.compile("\"sha256\"\\s*:\\s*\"([0-9a-f]{64})\"").matcher(j);
      if (!a.find() || !b.find()) return false;
      int v = Integer.parseInt(a.group(1));
      if (v <= current() || v == num("gesperrt")) return false;
      byte[] d = get("index.html"); StringBuilder h = new StringBuilder();
      for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) h.append(String.format("%02x", x & 255));
      if (!h.toString().equals(b.group(1))) return false;
      File t = new File(dir, "laden.tmp"); FileOutputStream o = new FileOutputStream(t);
      try { o.write(d); o.getFD().sync(); } finally { o.close(); }
      synchronized (this) { if (!t.renameTo(html(v))) return false; num("fehlstarts", 0); num("version", v); }
      return true;
    } catch (Exception e) { return false; }
  }
}
