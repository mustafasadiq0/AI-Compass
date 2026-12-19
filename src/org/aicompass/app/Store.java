package org.aicompass.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.aicompass.app.core.Model;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Local-only storage of use cases (private JSON file) and settings. */
final class Store {
    static final String K_THEME = "theme", K_TEXT = "text_size", K_SECURE = "block_screens", K_ORG = "org", K_DEPT = "my_dept";
    private static final String FILE = "cases.json";
    static final String APP_TAG = "AICompass";

    private final Context ctx;
    private final SharedPreferences p;

    Store(Context c) {
        ctx = c.getApplicationContext();
        p = ctx.getSharedPreferences("aicompass", Context.MODE_PRIVATE);
    }

    int getInt(String k, int d) { return p.getInt(k, d); }
    void putInt(String k, int v) { p.edit().putInt(k, v).apply(); }
    boolean getBool(String k, boolean d) { return p.getBoolean(k, d); }
    void putBool(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
    String getStr(String k, String d) { return p.getString(k, d); }
    void putStr(String k, String v) { p.edit().putString(k, v).apply(); }

    static String newId() { return UUID.randomUUID().toString(); }

    // ---------------------------------------------------------------- JSON

    static JSONObject toJson(Model.UseCase u) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", u.id);
        o.put("title", u.title);
        o.put("department", u.department);
        o.put("contact", u.contact);
        o.put("stage", u.stage);
        o.put("pattern", u.pattern);
        o.put("problem", u.problem);
        o.put("current", u.currentProcess);
        o.put("benefit", u.benefit);
        o.put("data", u.dataDesc);
        o.put("notes", u.notes);
        o.put("unitNotes", u.unitNotes);
        o.put("status", u.status);
        JSONObject a = new JSONObject();
        for (java.util.Map.Entry<String, Integer> e : u.answers.entrySet()) a.put(e.getKey(), e.getValue());
        o.put("answers", a);
        o.put("created", u.created);
        o.put("updated", u.updated);
        o.put("origin", u.origin);
        return o;
    }

    static Model.UseCase fromJson(JSONObject o) {
        Model.UseCase u = new Model.UseCase();
        u.id = o.optString("id", newId());
        if (u.id.isEmpty()) u.id = newId();
        u.title = o.optString("title", "");
        u.department = o.optString("department", "");
        u.contact = o.optString("contact", "");
        u.stage = o.optString("stage", "production");
        u.pattern = o.optString("pattern", "unknown");
        u.problem = o.optString("problem", "");
        u.currentProcess = o.optString("current", "");
        u.benefit = o.optString("benefit", "");
        u.dataDesc = o.optString("data", "");
        u.notes = o.optString("notes", "");
        u.unitNotes = o.optString("unitNotes", "");
        u.status = Math.max(0, Math.min(Model.STATUS.length - 1, o.optInt("status", 0)));
        JSONObject a = o.optJSONObject("answers");
        if (a != null) {
            Iterator<String> it = a.keys();
            while (it.hasNext()) {
                String k = it.next();
                int v = a.optInt(k, -1);
                if (v >= 0 && v < 10) u.answers.put(k, v);
            }
        }
        u.created = o.optLong("created");
        u.updated = o.optLong("updated");
        u.origin = o.optString("origin", "local");
        return u;
    }

    // ---------------------------------------------------------------- cases

    synchronized List<Model.UseCase> all() {
        List<Model.UseCase> out = new ArrayList<Model.UseCase>();
        try {
            FileInputStream in = ctx.openFileInput(FILE);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            JSONArray arr = new JSONArray(new String(bo.toByteArray(), "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(fromJson(o));
            }
        } catch (Exception ignored) {}
        return out;
    }

    synchronized void saveAll(List<Model.UseCase> l) {
        try {
            JSONArray a = new JSONArray();
            for (Model.UseCase u : l) a.put(toJson(u));
            byte[] b = a.toString().getBytes("UTF-8");
            FileOutputStream out = ctx.openFileOutput(FILE + ".tmp", Context.MODE_PRIVATE);
            out.write(b);
            out.close();
            if (!ctx.getFileStreamPath(FILE + ".tmp").renameTo(ctx.getFileStreamPath(FILE))) {
                FileOutputStream o2 = ctx.openFileOutput(FILE, Context.MODE_PRIVATE);
                o2.write(b);
                o2.close();
            }
        } catch (Exception ignored) {}
    }

    Model.UseCase find(String id) {
        for (Model.UseCase u : all()) if (u.id.equals(id)) return u;
        return null;
    }

    void upsert(Model.UseCase u) {
        List<Model.UseCase> l = all();
        boolean f = false;
        for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(u.id)) { l.set(i, u); f = true; }
        if (!f) l.add(u);
        saveAll(l);
    }

    void delete(String id) {
        List<Model.UseCase> l = all();
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id.equals(id)) l.remove(i);
        saveAll(l);
    }

    // ---------------------------------------------------------------- exchange

    String exportJson(List<Model.UseCase> cases) throws Exception {
        JSONObject o = new JSONObject();
        o.put("app", APP_TAG);
        o.put("version", 1);
        o.put("org", getStr(K_ORG, ""));
        o.put("exported", System.currentTimeMillis());
        JSONArray a = new JSONArray();
        for (Model.UseCase u : cases) a.put(toJson(u));
        o.put("cases", a);
        return o.toString(1);
    }

    /** Returns {added, updated} or null if not a valid file. Existing unit notes and status are kept when a department re-sends. */
    int[] importJson(String json) {
        try {
            String t = json.trim();
            int s = t.indexOf('{');
            int e = t.lastIndexOf('}');
            if (s < 0 || e <= s) return null;
            JSONObject o = new JSONObject(t.substring(s, e + 1));
            if (!APP_TAG.equals(o.optString("app"))) return null;
            JSONArray a = o.getJSONArray("cases");
            List<Model.UseCase> l = all();
            int added = 0, updated = 0;
            for (int i = 0; i < a.length() && i < 2000; i++) {
                JSONObject x = a.optJSONObject(i);
                if (x == null) continue;
                Model.UseCase u = fromJson(x);
                u.origin = "imported";
                boolean found = false;
                for (int k = 0; k < l.size(); k++) {
                    Model.UseCase old = l.get(k);
                    if (old.id.equals(u.id)) {
                        if (u.unitNotes.isEmpty()) u.unitNotes = old.unitNotes;
                        if (u.status == Model.ST_NEW && old.status != Model.ST_NEW) u.status = old.status;
                        l.set(k, u);
                        found = true;
                        updated++;
                    }
                }
                if (!found) { l.add(u); added++; }
            }
            saveAll(l);
            return new int[]{added, updated};
        } catch (Exception ex) {
            return null;
        }
    }

    void clearAll() {
        ctx.deleteFile(FILE);
        p.edit().clear().apply();
    }
}
