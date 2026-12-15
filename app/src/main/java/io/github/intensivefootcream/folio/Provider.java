package io.github.intensivefootcream.folio;

import android.content.SharedPreferences;
import android.security.keystore.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/**
 * One user's credentials, bound to the exact HTTPS endpoint. No redirects or background requests.
 */
final class Provider {
  static final String[] NAMES = {"OpenAI", "Gemini", "Claude", "Custom · OpenAI compatible"};
  static final String[] URLS = {
    "https://api.openai.com/v1/chat/completions",
    "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
    "https://api.anthropic.com/v1/messages",
    ""
  };
  private static final String ALIAS = "folio-summary";
  private final int type;
  final String address, model;
  private final String secret;

  Provider(int type, String address, String model, String secret) {
    this.type = type;
    this.address = address;
    this.model = model;
    this.secret = secret;
  }

  static Provider get(SharedPreferences p) {
    return new Provider(
        p.getInt("provider", 0),
        p.getString("endpoint", ""),
        p.getString("model", ""),
        p.getString("token", ""));
  }

  static boolean valid(String endpoint) {
    try {
      URI u = new URI(endpoint);
      return "https".equals(u.getScheme())
          && u.getHost() != null
          && u.getRawUserInfo() == null
          && u.getRawFragment() == null
          && u.getRawQuery() == null
          && !u.getRawPath().isEmpty();
    } catch (Exception e) {
      return false;
    }
  }

  boolean configured() {
    return !model.isEmpty() && valid(address);
  }

  boolean savedKey() {
    return !secret.isEmpty();
  }

  private static KeyStore store() throws Exception {
    KeyStore s = KeyStore.getInstance("AndroidKeyStore");
    s.load(null);
    return s;
  }

  private static Key key(boolean create) throws Exception {
    Key k = store().getKey(ALIAS, null);
    if (k == null && create) {
      KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
      g.init(
          new KeyGenParameterSpec.Builder(
                  ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
              .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
              .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
              .build());
      k = g.generateKey();
    }
    return k;
  }

  private static String encode(byte[] bytes) {
    return Base64.encodeToString(bytes, Base64.NO_WRAP);
  }

  static void save(SharedPreferences p, int type, String endpoint, String model, String token)
      throws Exception {
    if (!valid(endpoint) || model.isEmpty() || type != 3 && !endpoint.equals(URLS[type]))
      throw new IllegalArgumentException();
    String encrypted = "";
    if (!token.isEmpty()) {
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, key(true));
      cipher.updateAAD(endpoint.getBytes(StandardCharsets.UTF_8));
      encrypted =
          encode(cipher.getIV())
              + "."
              + encode(cipher.doFinal(token.getBytes(StandardCharsets.UTF_8)));
    }
    p.edit()
        .putString("token", encrypted)
        .putString("endpoint", endpoint)
        .putInt("provider", type)
        .putString("model", model)
        .apply();
  }

  static void clear(SharedPreferences p) {
    p.edit().remove("provider").remove("endpoint").remove("model").remove("token").apply();
    try {
      store().deleteEntry(ALIAS);
    } catch (Exception ignored) {
    }
  }

  String decrypt() throws Exception {
    if (secret.isEmpty()) return "";
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    int i = secret.indexOf('.');
    cipher.init(
        Cipher.DECRYPT_MODE,
        key(false),
        new GCMParameterSpec(128, Base64.decode(secret.substring(0, i), Base64.NO_WRAP)));
    cipher.updateAAD(address.getBytes(StandardCharsets.UTF_8));
    return new String(
        cipher.doFinal(Base64.decode(secret.substring(i + 1), Base64.NO_WRAP)),
        StandardCharsets.UTF_8);
  }

  JSONObject request(String prompt) throws JSONException {
    JSONObject message = new JSONObject().put("role", "user").put("content", prompt);
    JSONObject data =
        new JSONObject().put("model", model).put("messages", new JSONArray().put(message));
    if (type == 2) data.put("max_tokens", 900);
    return data;
  }

  String parse(String response) throws JSONException {
    JSONObject data = new JSONObject(response);
    if (type == 2) {
      JSONArray parts = data.getJSONArray("content");
      StringBuilder text = new StringBuilder();
      for (int i = 0; i < parts.length(); i++) {
        JSONObject part = parts.getJSONObject(i);
        if ("text".equals(part.optString("type"))) text.append(part.getString("text")).append('\n');
      }
      return text.toString().trim();
    }
    JSONObject reply = data.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
    if (reply.isNull("content")) throw new JSONException("No content");
    return reply.getString("content").trim();
  }

  String ask(String prompt, String once) throws Exception {
    if (!configured()) throw new IllegalArgumentException();
    String token = once.isEmpty() ? decrypt() : once;
    HttpsURLConnection c = (HttpsURLConnection) new URL(address).openConnection();
    try {
      c.setInstanceFollowRedirects(false);
      c.setConnectTimeout(15000);
      c.setReadTimeout(60000);
      c.setRequestMethod("POST");
      c.setDoOutput(true);
      c.setUseCaches(false);
      c.setRequestProperty("Content-Type", "application/json");
      if (type == 2) {
        c.setRequestProperty("anthropic-version", "2023-06-01");
        c.setRequestProperty("x-api-key", token);
      } else if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
      byte[] payload = request(prompt).toString().getBytes(StandardCharsets.UTF_8);
      c.setFixedLengthStreamingMode(payload.length);
      try (OutputStream out = c.getOutputStream()) {
        out.write(payload);
      }
      int status = c.getResponseCode();
      if (status < 200 || status >= 300)
        return "Provider returned HTTP " + status + ". Check your endpoint, model, key and quota.";
      try (InputStream in = c.getInputStream();
          ByteArrayOutputStream data = new ByteArrayOutputStream()) {
        byte[] chunk = new byte[4096];
        int n;
        while ((n = in.read(chunk)) != -1) {
          if (data.size() + n > 524288) throw new IOException();
          data.write(chunk, 0, n);
        }
        String text = parse(data.toString("UTF-8"));
        return text.isEmpty() ? "The provider sent an empty reply." : text;
      }
    } finally {
      c.disconnect();
    }
  }
}
