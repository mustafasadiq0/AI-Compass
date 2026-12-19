package org.aicompass.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.aicompass.app.core.Assess;
import org.aicompass.app.core.Model;
import org.aicompass.app.core.Org;
import org.aicompass.app.core.Templates;
import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    static final String REPO = "https://github.com/mustafasadiq0/AI-Compass-App";
    static final int REQ_SAVE = 61, REQ_IMPORT = 62;
    static final String K_CUSTOM_DEPTS = "custom_depts";

    abstract static class Act implements View.OnClickListener, Runnable {
        public void onClick(View v) { run(); }
    }

    static final class Pal {
        int bg, card, text, sub, primary, onPrimary, red, redBg, amber, amberBg, green, greenBg, blue, blueBg, border, chip;
        boolean dark;
    }

    Store store;
    Pal c;
    float scale = 1f;
    LinearLayout root, body, nav;
    ScrollView scroll;
    TextView hTitle, hSub, hBack;
    int tab = 0;
    final ArrayList<Runnable> stack = new ArrayList<Runnable>();
    Runnable current;
    int quadFilter = -1;

    Model.UseCase edit;
    boolean editIsNew, stageTouched;
    EditText fTitle, fContact, fProblem, fCurrent, fBenefit, fData, fNotes;
    TextView fDept;
    String pendingSave, pendingMime;
    WebView printView;
    Object backCb;
    boolean backRegistered;

    // ================================================================ lifecycle

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        store = new Store(this);
        c = palette();
        int ts = store.getInt(Store.K_TEXT, 0);
        scale = ts == 2 ? 1.3f : (ts == 1 ? 1.15f : 1f);
        if (store.getBool(Store.K_SECURE, false)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        buildShell();
        if (saved != null) tab = saved.getInt("tab", 0);
        showTab(tab);
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); o.putInt("tab", tab); }
    @Override public void onBackPressed() { if (!goBack()) super.onBackPressed(); }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == REQ_SAVE && pendingSave != null) {
            try {
                OutputStream out = getContentResolver().openOutputStream(data.getData(), "w");
                out.write(pendingSave.getBytes("UTF-8"));
                out.close();
                toast("حُفظ الملف");
            } catch (Exception e) { toast("تعذّر الحفظ"); }
            pendingSave = null;
        } else if (req == REQ_IMPORT) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                long t = 0;
                while ((n = in.read(buf)) > 0 && t < 10_000_000) { bo.write(buf, 0, n); t += n; }
                in.close();
                doImport(new String(bo.toByteArray(), "UTF-8"));
            } catch (Exception e) { toast("تعذّرت قراءة الملف"); }
        }
    }

    // ================================================================ theme & shell

    Pal palette() {
        Pal p = new Pal();
        int mode = store.getInt(Store.K_THEME, 0);
        boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        p.dark = mode == 2 || (mode == 0 && sysDark);
        if (!p.dark) {
            p.bg = 0xFFF3F4FA; p.card = 0xFFFFFFFF; p.text = 0xFF181B2B; p.sub = 0xFF5D6275; p.primary = 0xFF3949AB; p.onPrimary = 0xFFFFFFFF;
            p.red = 0xFFC62828; p.redBg = 0xFFFDECEC; p.amber = 0xFF9A5B00; p.amberBg = 0xFFFFF3DC; p.green = 0xFF2E7D32; p.greenBg = 0xFFE8F5E9;
            p.blue = 0xFF1565C0; p.blueBg = 0xFFE3EEFB; p.border = 0xFFDCDFEC; p.chip = 0xFFE9EBF8;
        } else {
            p.bg = 0xFF0F111A; p.card = 0xFF1A1D2B; p.text = 0xFFE8EAF3; p.sub = 0xFF9EA3B8; p.primary = 0xFF8C9EFF; p.onPrimary = 0xFF0B0E1E;
            p.red = 0xFFFF6B6B; p.redBg = 0xFF3A1D20; p.amber = 0xFFFFB74D; p.amberBg = 0xFF3A2C14; p.green = 0xFF66BB6A; p.greenBg = 0xFF173022;
            p.blue = 0xFF64B5F6; p.blueBg = 0xFF15263A; p.border = 0xFF2A2E40; p.chip = 0xFF22263A;
        }
        return p;
    }

    void buildShell() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(c.bg));
        View decor = w.getDecorView();
        decor.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int vis = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (!c.dark) { vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; if (Build.VERSION.SDK_INT >= 26) vis |= 0x10; }
        decor.setSystemUiVisibility(vis);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Build.VERSION.SDK_INT >= 26 ? Color.TRANSPARENT : 0x55000000);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(c.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(10));
        hBack = tv("→", 24, c.primary, true);
        hBack.setPadding(0, 0, dp(14), 0);
        hBack.setContentDescription("رجوع");
        hBack.setOnClickListener(new Act() { public void run() { goBack(); } });
        header.addView(hBack);
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        hTitle = tv("", 21, c.text, true);
        hSub = tv("", 13, c.sub, false);
        ht.addView(hTitle);
        ht.addView(hSub);
        header.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(4), dp(14), dp(24));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        View line = new View(this);
        line.setBackgroundColor(c.border);
        root.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        nav = new LinearLayout(this);
        nav.setBackgroundColor(c.card);
        nav.setPadding(0, dp(4), 0, dp(4));
        String[][] items = {{"💡", "المقترحات"}, {"📊", "المحفظة"}, {"⚙️", "المزيد"}};
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            TextView t = tv(items[i][0] + "\n" + items[i][1], 13, c.sub, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(6), 0, dp(6));
            t.setBackground(ripple(Color.TRANSPARENT, 12));
            t.setOnClickListener(new Act() { public void run() { showTab(idx); } });
            nav.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(nav);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
                return in.consumeSystemWindowInsets();
            }
        });
        setContentView(root);
    }

    void updateNav() {
        for (int i = 0; i < nav.getChildCount(); i++) {
            TextView t = (TextView) nav.getChildAt(i);
            t.setTextColor(i == tab ? c.primary : c.sub);
            t.setTypeface(null, i == tab ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    // ================================================================ navigation

    void showTab(int t) {
        tab = t;
        stack.clear();
        Runnable s;
        if (t == 1) s = new Act() { public void run() { screenPortfolio(); } };
        else if (t == 2) s = new Act() { public void run() { screenMore(); } };
        else s = new Act() { public void run() { screenCases(); } };
        current = s;
        s.run();
        updateNav();
        updateBack();
    }

    void open(Runnable screen) {
        if (current != null) stack.add(current);
        current = screen;
        screen.run();
        updateBack();
    }

    /** Replace the current screen (no back entry). */
    void replace(Runnable screen) {
        current = screen;
        screen.run();
        updateBack();
    }

    boolean goBack() {
        hideKeyboard();
        if (!stack.isEmpty()) {
            current = stack.remove(stack.size() - 1);
            current.run();
            updateBack();
            return true;
        }
        if (tab != 0) { showTab(0); return true; }
        return false;
    }

    void updateBack() {
        hBack.setVisibility(stack.isEmpty() ? View.GONE : View.VISIBLE);
        boolean need = !stack.isEmpty() || tab != 0;
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            Object disp = Activity.class.getMethod("getOnBackInvokedDispatcher").invoke(this);
            Class<?> cb = Class.forName("android.window.OnBackInvokedCallback");
            Class<?> dc = Class.forName("android.window.OnBackInvokedDispatcher");
            if (backCb == null) {
                backCb = Proxy.newProxyInstance(cb.getClassLoader(), new Class<?>[]{cb}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method m, Object[] a) {
                        String n = m.getName();
                        if (n.equals("onBackInvoked")) { runOnUiThread(new Act() { public void run() { goBack(); } }); return null; }
                        if (n.equals("hashCode")) return System.identityHashCode(proxy);
                        if (n.equals("equals")) return a != null && a.length == 1 && proxy == a[0];
                        if (n.equals("toString")) return "AicBack";
                        return null;
                    }
                });
            }
            if (need && !backRegistered) { dc.getMethod("registerOnBackInvokedCallback", int.class, cb).invoke(disp, 0, backCb); backRegistered = true; }
            else if (!need && backRegistered) { dc.getMethod("unregisterOnBackInvokedCallback", cb).invoke(disp, backCb); backRegistered = false; }
        } catch (Throwable ignored) {}
    }

    LinearLayout begin(String title, String sub) {
        body.removeAllViews();
        hTitle.setText(title);
        hSub.setText(sub == null ? "" : sub);
        hSub.setVisibility(sub == null || sub.isEmpty() ? View.GONE : View.VISIBLE);
        scroll.scrollTo(0, 0);
        return body;
    }

    String org() { String o = store.getStr(Store.K_ORG, ""); return o.isEmpty() ? "شركة نفط ميسان" : o; }

    int qColor(int q) { return q == Assess.QD_START ? c.green : q == Assess.QD_STRATEGIC ? c.blue : q == Assess.QD_EASY ? c.amber : c.sub; }
    int qBg(int q) { return q == Assess.QD_START ? c.greenBg : q == Assess.QD_STRATEGIC ? c.blueBg : q == Assess.QD_EASY ? c.amberBg : c.chip; }
    int rColor(int r) { return r == 2 ? c.red : r == 1 ? c.amber : c.green; }

    // ================================================================ cases list

    void screenCases() {
        begin("🧭 بوصلة الذكاء الاصطناعي", "مقترحات " + org());
        List<Model.UseCase> all = Report.ranked(store.all());
        body.addView(button("➕ مقترح جديد", 1, new Act() { public void run() { open(new Act() { public void run() { screenNewChoice(); } }); } }));
        body.addView(space(10));
        if (all.isEmpty()) {
            LinearLayout e = card();
            e.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView ic = tv("🧭", 44, c.text, false);
            ic.setGravity(Gravity.CENTER);
            e.addView(ic);
            TextView t = tv("اجمع أفكار الذكاء الاصطناعي من الأقسام وقيّمها", 17, c.text, true);
            t.setGravity(Gravity.CENTER);
            e.addView(t);
            TextView s = tv("كل قسم يكتب مشكلته ويرسل المقترح ملفاً. الوحدة تقيّمه حسب الأثر وجاهزية البيانات والجدوى والمخاطر، فتظهر الأولويات وتقرير المحفظة.", 14, c.sub, false);
            s.setGravity(Gravity.CENTER);
            e.addView(s);
            e.addView(space(12));
            e.addView(button("📥 استيراد مقترحات وصلتني", 0, new Act() { public void run() { importMenu(); } }));
            body.addView(e);
            return;
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = row();
        chips.addView(filterChip("الكل (" + all.size() + ")", quadFilter == -1, -1));
        int[] qc = Assess.quadrantCounts(all);
        int[] order = {Assess.QD_START, Assess.QD_STRATEGIC, Assess.QD_EASY, Assess.QD_DEFER, Assess.QD_INCOMPLETE};
        for (int q : order) if (qc[q] > 0) chips.addView(filterChip(Assess.QUADRANTS[q] + " (" + qc[q] + ")", quadFilter == q, q));
        hs.addView(chips);
        body.addView(hs);
        body.addView(space(10));
        int rank = 1;
        for (final Model.UseCase u : all) {
            Assess.Result r = Assess.evaluate(u);
            if (quadFilter != -1 && r.quadrant != quadFilter) continue;
            body.addView(caseCard(u, r, rank++));
        }
    }

    View filterChip(String label, boolean sel, final int q) {
        TextView t = tv(label, 13, sel ? c.onPrimary : c.text, sel);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        t.setBackground(round(sel ? c.primary : c.chip, 18, sel ? 0 : c.border));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginEnd(dp(8));
        t.setLayoutParams(lp);
        t.setOnClickListener(new Act() { public void run() { quadFilter = q; screenCases(); } });
        return t;
    }

    View caseCard(final Model.UseCase u, Assess.Result r, int rank) {
        LinearLayout cd = card();
        cd.setBackground(ripple(c.card, 16));
        LinearLayout top = row();
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView pr = tv(r.complete ? String.valueOf(Math.round(r.priority)) : "—", 20, qColor(r.quadrant), true);
        pr.setGravity(Gravity.CENTER);
        pr.setBackground(round(qBg(r.quadrant), 12, 0));
        top.addView(pr, new LinearLayout.LayoutParams(dp(54), dp(54)));
        top.addView(gap());
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        TextView title = tv(u.title.isEmpty() ? "(بلا عنوان)" : u.title, 15, c.text, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(title);
        TextView d = tv(shortDept(u.department) + " · " + Model.stageName(u.stage), 12, c.sub, false);
        d.setMaxLines(1);
        d.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(d);
        LinearLayout tags = row();
        tags.setPadding(0, dp(4), 0, 0);
        tags.addView(tag(Assess.QUADRANTS[r.quadrant], qColor(r.quadrant)));
        tags.addView(tag(Model.STATUS[u.status], c.sub));
        if (r.complete && r.riskLevel == 2) tags.addView(tag("مخاطر عالية", c.red));
        if (!r.complete) tags.addView(tag(r.completion + "%", c.sub));
        t.addView(tags);
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        cd.addView(top);
        cd.setOnClickListener(new Act() { public void run() { final String id = u.id; open(new Act() { public void run() { screenDetail(id); } }); } });
        return cd;
    }

    static String shortDept(String d) {
        if (d == null || d.isEmpty()) return "قسم غير محدد";
        int i = d.indexOf(" · ");
        return i > 0 ? d.substring(0, i) : d;
    }

    TextView tag(String s, int col) {
        TextView t = tv(s, 11, col, true);
        t.setPadding(dp(8), dp(2), dp(8), dp(2));
        t.setBackground(round(Color.TRANSPARENT, 10, col));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginEnd(dp(6));
        t.setLayoutParams(lp);
        return t;
    }

    // ================================================================ new / templates

    void screenNewChoice() {
        begin("مقترح جديد", "ابدأ من فارغ أو من حالة استخدام شائعة");
        body.addView(menuItem("📝", "مقترح فارغ", "اكتب مشكلتك بنفسك", new Act() { public void run() { startEdit(null, null); } }));
        body.addView(section("أو ابدأ من قالب (" + Templates.ALL.length + ")"));
        for (final String[] t : Templates.ALL) {
            body.addView(menuItem(patternIcon(t[1]), t[2], Model.stageName(t[0]) + " · " + t[3], new Act() { public void run() { startEdit(null, t); } }));
        }
    }

    static String patternIcon(String p) {
        if (p.equals("vision")) return "📷";
        if (p.equals("documents")) return "📄";
        if (p.equals("forecast")) return "📈";
        if (p.equals("anomaly")) return "🚨";
        if (p.equals("optimize")) return "⚙️";
        if (p.equals("assistant")) return "💬";
        if (p.equals("classify")) return "🗂️";
        if (p.equals("analytics")) return "📊";
        return "❔";
    }

    void startEdit(Model.UseCase existing, String[] template) {
        if (existing == null) {
            edit = new Model.UseCase();
            edit.id = Store.newId();
            edit.department = store.getStr(Store.K_DEPT, "");
            String st = Org.suggestStage(edit.department);
            if (st != null) edit.stage = st;
            if (template != null) {
                edit.stage = template[0]; edit.pattern = template[1]; edit.title = template[2]; edit.problem = template[3]; edit.dataDesc = template[4];
            }
            editIsNew = true;
            stageTouched = template != null;
        } else {
            try { edit = Store.fromJson(Store.toJson(existing)); } catch (Exception e) { return; }
            editIsNew = false;
            stageTouched = true;
        }
        if (existing == null && template != null) replace(new Act() { public void run() { screenEdit(); } });
        else if (existing == null) replace(new Act() { public void run() { screenEdit(); } });
        else open(new Act() { public void run() { screenEdit(); } });
    }

    // ================================================================ edit info

    void captureEdit() {
        if (fTitle == null || edit == null) return;
        edit.title = fTitle.getText().toString().trim();
        edit.contact = fContact.getText().toString().trim();
        edit.problem = fProblem.getText().toString().trim();
        edit.currentProcess = fCurrent.getText().toString().trim();
        edit.benefit = fBenefit.getText().toString().trim();
        edit.dataDesc = fData.getText().toString().trim();
        edit.notes = fNotes.getText().toString().trim();
    }

    void screenEdit() {
        if (edit == null) { goBack(); return; }
        begin(editIsNew ? "مقترح جديد" : "تعديل المقترح", "الحقول المعلَّمة بـ * مطلوبة");
        LinearLayout a = card();
        a.addView(label("عنوان المقترح *"));
        fTitle = edit("مثلاً: التنبؤ بأعطال المضخات", false);
        fTitle.setText(edit.title);
        a.addView(fTitle);
        a.addView(space(10));
        a.addView(label("القسم المقترِح *"));
        fDept = tv("", 15, c.text, true);
        fDept.setPadding(dp(12), dp(12), dp(12), dp(12));
        fDept.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000), round(c.bg, 12, c.border), null));
        setDeptText();
        fDept.setOnClickListener(new Act() { public void run() { captureEdit(); open(new Act() { public void run() { screenDeptPicker(false); } }); } });
        a.addView(fDept);
        a.addView(space(10));
        a.addView(label("جهة الاتصال (اختياري)"));
        fContact = edit("الاسم أو الرقم الداخلي", false);
        fContact.setText(edit.contact);
        a.addView(fContact);
        body.addView(a);

        LinearLayout s = card();
        s.addView(label("مرحلة سلسلة القيمة"));
        if (!stageTouched && Org.suggestStage(edit.department) != null) s.addView(tv("اقترحناها من اسم القسم، ويمكنك تغييرها.", 11, c.sub, false));
        grid(s, Model.STAGES, edit.stage, 2, new Pick() { void pick(String id) { captureEdit(); edit.stage = id; stageTouched = true; keepScroll(); } });
        s.addView(space(8));
        s.addView(label("نوع الحل المتوقع"));
        grid(s, Model.PATTERNS, edit.pattern, 2, new Pick() { void pick(String id) { captureEdit(); edit.pattern = id; keepScroll(); } });
        body.addView(s);

        LinearLayout d = card();
        d.addView(label("ما المشكلة؟ *"));
        fProblem = edit("صف المشكلة أو الحاجة بلغة بسيطة", true);
        fProblem.setText(edit.problem);
        d.addView(fProblem);
        d.addView(space(10));
        d.addView(label("كيف تُنجَز اليوم؟"));
        fCurrent = edit("الطريقة الحالية: يدوي، Excel، خبرة شخص…", true);
        fCurrent.setText(edit.currentProcess);
        d.addView(fCurrent);
        d.addView(space(10));
        d.addView(label("ما الفائدة المتوقعة؟"));
        fBenefit = edit("وقت، كلفة، إنتاج، سلامة… بأرقام تقريبية إن أمكن", true);
        fBenefit.setText(edit.benefit);
        d.addView(fBenefit);
        d.addView(space(10));
        d.addView(label("ما البيانات المتوفرة؟"));
        fData = edit("نوعها، مكانها، منذ متى تُسجَّل، من يملكها", true);
        fData.setText(edit.dataDesc);
        d.addView(fData);
        d.addView(space(10));
        d.addView(label("ملاحظات (اختياري)"));
        fNotes = edit("", true);
        fNotes.setText(edit.notes);
        d.addView(fNotes);
        d.addView(tv("لا تكتب بيانات سرية أو أرقام حسابات في المقترح؛ يكفي وصف نوع البيانات.", 11, c.amber, false));
        body.addView(d);

        body.addView(button(editIsNew ? "حفظ والانتقال إلى أسئلة التقييم ←" : "💾 حفظ", 1, new Act() { public void run() { saveEdit(); } }));
    }

    void setDeptText() {
        boolean has = edit.department != null && !edit.department.isEmpty();
        fDept.setText("🏢  " + (has ? edit.department : "اختر القسم"));
        fDept.setTextColor(has ? c.text : c.sub);
    }

    void keepScroll() {
        final int y = scroll.getScrollY();
        current.run();
        scroll.post(new Act() { public void run() { scroll.scrollTo(0, y); } });
    }

    void saveEdit() {
        captureEdit();
        if (edit.title.isEmpty()) { toast("اكتب عنوان المقترح"); fTitle.requestFocus(); return; }
        if (edit.department.isEmpty()) { toast("اختر القسم"); return; }
        if (edit.problem.isEmpty()) { toast("صف المشكلة"); fProblem.requestFocus(); return; }
        long now = System.currentTimeMillis();
        if (editIsNew) edit.created = now;
        edit.updated = now;
        store.upsert(edit);
        hideKeyboard();
        final String id = edit.id;
        boolean wasNew = editIsNew;
        edit = null;
        if (wasNew) {
            stack.clear();
            current = new Act() { public void run() { screenCases(); } };
            open(new Act() { public void run() { screenDetail(id); } });
            open(new Act() { public void run() { screenAssess(id); } });
        } else {
            goBack();
        }
    }

    // ================================================================ department picker

    List<String> customDepts() {
        List<String> l = new ArrayList<String>();
        try {
            JSONArray a = new JSONArray(store.getStr(K_CUSTOM_DEPTS, "[]"));
            for (int i = 0; i < a.length(); i++) l.add(a.getString(i));
        } catch (Exception ignored) {}
        return l;
    }

    void addCustomDept(String d) {
        List<String> l = customDepts();
        if (l.contains(d)) return;
        l.add(0, d);
        JSONArray a = new JSONArray();
        for (String s : l) a.put(s);
        store.putStr(K_CUSTOM_DEPTS, a.toString());
    }

    /** forDefault: picking "my department" from settings instead of for the current proposal. */
    void screenDeptPicker(final boolean forDefault) {
        begin("اختر القسم", "الهيكل التنظيمي لـ " + org());
        final EditText search = edit("🔎 ابحث عن قسم أو هيئة", false);
        body.addView(search);
        body.addView(space(8));
        body.addView(button("✍️ قسم غير موجود؟ اكتب اسمه", 0, new Act() { public void run() { askCustomDept(forDefault); } }));
        body.addView(space(8));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        final Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = search.getText().toString().trim();
                List<String> cust = customDepts();
                boolean any = false;
                if (!cust.isEmpty()) {
                    List<String> hits = new ArrayList<String>();
                    for (String s : cust) if (q.isEmpty() || s.contains(q)) hits.add(s);
                    if (!hits.isEmpty()) {
                        list.addView(section("أقسام أضفتها"));
                        for (String s : hits) list.addView(deptRow(s, s, forDefault));
                        any = true;
                    }
                }
                for (String[] div : Org.MISSAN) {
                    boolean divHit = q.isEmpty() || div[0].contains(q);
                    List<String> secs = new ArrayList<String>();
                    for (int i = 1; i < div.length; i++) if (divHit || div[i].contains(q)) secs.add(div[i]);
                    if (secs.isEmpty() && !divHit) continue;
                    any = true;
                    TextView h = section(div[0]);
                    list.addView(h);
                    if (!div[0].equals(Org.DIRECTOR)) list.addView(deptRow("الهيئة كاملة", div[0], forDefault));
                    for (String s : secs) list.addView(deptRow(s, Org.label(div[0], s), forDefault));
                }
                if (!any) list.addView(tv("لا نتائج. استخدم «اكتب اسمه».", 14, c.sub, false));
            }
        };
        render.run();
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) {}
            public void afterTextChanged(Editable e) { render.run(); }
        });
    }

    View deptRow(String shown, final String value, final boolean forDefault) {
        TextView t = tv(shown, 15, c.text, false);
        t.setPadding(dp(14), dp(11), dp(14), dp(11));
        t.setBackground(ripple(c.card, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(4);
        t.setLayoutParams(lp);
        t.setOnClickListener(new Act() { public void run() { pickDept(value, forDefault); } });
        return t;
    }

    void pickDept(String value, boolean forDefault) {
        if (forDefault) {
            store.putStr(Store.K_DEPT, value);
            toast("حُفظ قسمك");
            goBack();
            return;
        }
        if (edit == null) { goBack(); return; }
        edit.department = value;
        if (!stageTouched) {
            String st = Org.suggestStage(value);
            if (st != null) edit.stage = st;
        }
        goBack();
    }

    void askCustomDept(final boolean forDefault) {
        final EditText e = edit("اسم القسم أو الوحدة", false);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this, dialogTheme()).setTitle("قسم غير موجود في القائمة").setView(box)
                .setPositiveButton("إضافة", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String v = e.getText().toString().trim();
                        if (v.length() < 2) return;
                        addCustomDept(v);
                        pickDept(v, forDefault);
                    }
                }).setNegativeButton("إلغاء", null).show();
    }

    // ================================================================ assessment

    LinearLayout assessSummary;

    void screenAssess(final String id) {
        final Model.UseCase u = store.find(id);
        if (u == null) { goBack(); return; }
        begin("أسئلة التقييم", u.title);
        assessSummary = new LinearLayout(this);
        assessSummary.setOrientation(LinearLayout.VERTICAL);
        body.addView(assessSummary);
        refreshAssessSummary(u);
        body.addView(tv("أجب بما تعرفه؛ يمكن للوحدة مراجعة الإجابات وتعديلها لاحقاً.", 12, c.sub, false));
        body.addView(space(8));
        int lastDim = -1;
        String[] icons = {"🎯", "🗄️", "🛠️", "⚠️"};
        for (final Assess.Q q : Assess.QUESTIONS) {
            if (q.dim != lastDim) {
                body.addView(section(icons[q.dim] + " " + Assess.DIM_NAMES[q.dim]));
                lastDim = q.dim;
            }
            LinearLayout cd = card();
            cd.addView(tv(q.text, 15, c.text, true));
            if (q.help != null) cd.addView(tv(q.help, 12, c.sub, false));
            cd.addView(space(6));
            final List<TextView> opts = new ArrayList<TextView>();
            for (int i = 0; i < q.options.length; i++) {
                final int idx = i;
                final TextView o = tv("", 14, c.text, false);
                o.setPadding(dp(12), dp(9), dp(12), dp(9));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = dp(5);
                o.setLayoutParams(lp);
                opts.add(o);
                o.setOnClickListener(new Act() { public void run() {
                    Integer cur = u.answers.get(q.id);
                    if (cur != null && cur == idx) u.answers.remove(q.id); else u.answers.put(q.id, idx);
                    if (u.status == Model.ST_NEW && Assess.evaluate(u).complete) u.status = Model.ST_REVIEW;
                    u.updated = System.currentTimeMillis();
                    store.upsert(u);
                    styleOptions(q, u, opts);
                    refreshAssessSummary(u);
                } });
                cd.addView(o);
            }
            styleOptions(q, u, opts);
            body.addView(cd);
        }
        body.addView(button("✔️ تم، اعرض النتيجة", 1, new Act() { public void run() { goBack(); } }));
    }

    void styleOptions(Assess.Q q, Model.UseCase u, List<TextView> opts) {
        Integer sel = u.answers.get(q.id);
        for (int i = 0; i < opts.size(); i++) {
            boolean on = sel != null && sel == i;
            TextView o = opts.get(i);
            o.setText((on ? "◉  " : "○  ") + q.options[i]);
            o.setTextColor(on ? c.onPrimary : c.text);
            o.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            o.setBackground(round(on ? c.primary : c.bg, 10, on ? 0 : c.border));
        }
    }

    void refreshAssessSummary(Model.UseCase u) {
        if (assessSummary == null) return;
        assessSummary.removeAllViews();
        Assess.Result r = Assess.evaluate(u);
        LinearLayout cd = card();
        cd.setBackground(round(qBg(r.quadrant), 16, 0));
        cd.addView(tv("اكتمال التقييم: " + r.completion + "%", 14, c.text, true));
        cd.addView(tv(r.complete ? "التصنيف الآن: " + Assess.QUADRANTS[r.quadrant] + " · الأولوية " + Math.round(r.priority) : "أجب عن نصف أسئلة كل محور على الأقل ليظهر التصنيف.", 13, qColor(r.quadrant), true));
        assessSummary.addView(cd);
    }

    // ================================================================ detail

    void screenDetail(final String id) {
        final Model.UseCase u = store.find(id);
        if (u == null) { goBack(); return; }
        Assess.Result r = Assess.evaluate(u);
        begin(u.title, shortDept(u.department));

        LinearLayout v = card();
        v.setBackground(round(qBg(r.quadrant), 18, 0));
        LinearLayout top = row();
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout pcol = new LinearLayout(this);
        pcol.setOrientation(LinearLayout.VERTICAL);
        pcol.setGravity(Gravity.CENTER);
        TextView big = tv(r.complete ? String.valueOf(Math.round(r.priority)) : "—", 32, qColor(r.quadrant), true);
        big.setGravity(Gravity.CENTER);
        pcol.addView(big);
        TextView pl = tv("الأولوية", 11, c.sub, false);
        pl.setGravity(Gravity.CENTER);
        pcol.addView(pl);
        top.addView(pcol, new LinearLayout.LayoutParams(dp(78), -2));
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.addView(tv(Assess.QUADRANTS[r.quadrant], 18, qColor(r.quadrant), true));
        tt.addView(tv("المخاطر: " + Assess.RISK_LEVELS[r.riskLevel] + " · اكتمال التقييم " + r.completion + "%", 13, c.text, false));
        top.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
        v.addView(top);
        v.addView(space(10));
        int[] dc = {c.green, c.blue, c.primary, c.red};
        for (int d = 0; d < 4; d++) v.addView(dimBar(Assess.DIM_NAMES[d], r.dims[d], dc[d], r.answered[d] == 0));
        body.addView(v);

        body.addView(button("📝 أسئلة التقييم (" + r.completion + "%)", r.complete ? 0 : 1, new Act() { public void run() {
            open(new Act() { public void run() { screenAssess(id); } }); } }));
        body.addView(space(10));

        if (!r.flags.isEmpty()) {
            LinearLayout f = card();
            f.setBackground(round(c.amberBg, 16, 0));
            f.addView(tv("تنبيهات", 15, c.text, true));
            for (String s : r.flags) f.addView(bulletPlain(s));
            body.addView(f);
        }
        if (!r.steps.isEmpty()) {
            LinearLayout s = card();
            s.addView(tv("الخطوة التالية المقترحة", 15, c.text, true));
            int i = 1;
            for (String st : r.steps) s.addView(numbered(i++, st));
            body.addView(s);
        }

        LinearLayout info = card();
        info.addView(kv("القسم", u.department));
        if (!u.contact.isEmpty()) info.addView(kv("جهة الاتصال", u.contact));
        info.addView(kv("المرحلة", Model.stageName(u.stage)));
        info.addView(kv("نوع الحل", Model.patternName(u.pattern)));
        info.addView(kv("الحالة", Model.STATUS[u.status]));
        if ("imported".equals(u.origin)) info.addView(kv("المصدر", "مستورد من ملف"));
        body.addView(info);
        textBlock("المشكلة", u.problem);
        textBlock("الطريقة الحالية", u.currentProcess);
        textBlock("الفائدة المتوقعة", u.benefit);
        textBlock("البيانات المتوفرة", u.dataDesc);
        textBlock("ملاحظات المقترِح", u.notes);
        textBlock("ملاحظات الوحدة", u.unitNotes);

        LinearLayout r1 = row();
        r1.addView(button("🔄 الحالة", 0, new Act() { public void run() { changeStatus(u); } }), new LinearLayout.LayoutParams(0, -2, 1));
        r1.addView(gap());
        r1.addView(button("🗒️ ملاحظات الوحدة", 0, new Act() { public void run() { editUnitNotes(u); } }), new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(r1);
        body.addView(space(8));
        LinearLayout r2 = row();
        r2.addView(button("✏️ تعديل", 0, new Act() { public void run() { startEdit(u, null); } }), new LinearLayout.LayoutParams(0, -2, 1));
        r2.addView(gap());
        r2.addView(button("📤 إرسال", 1, new Act() { public void run() { sendCases(listOf(u), u.title); } }), new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(r2);
        body.addView(space(8));
        body.addView(button("🗑️ حذف المقترح", 0, new Act() { public void run() {
            confirm("حذف «" + u.title + "»؟", "لا يمكن التراجع.", new Act() { public void run() { store.delete(id); goBack(); } });
        } }));
    }

    static List<Model.UseCase> listOf(Model.UseCase u) { List<Model.UseCase> l = new ArrayList<Model.UseCase>(); l.add(u); return l; }

    void textBlock(String title, String text) {
        if (text == null || text.trim().isEmpty()) return;
        LinearLayout cd = card();
        cd.addView(tv(title, 13, c.sub, true));
        TextView t = tv(text, 15, c.text, false);
        t.setTextIsSelectable(true);
        cd.addView(t);
        body.addView(cd);
    }

    View dimBar(String name, double v, int col, boolean empty) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(4), 0, dp(4));
        r.addView(tv(name, 13, c.text, false), new LinearLayout.LayoutParams(dp(110), -2));
        LinearLayout b = new LinearLayout(this);
        b.setBackground(round(c.border, 5, 0));
        b.setWeightSum(100);
        View fill = new View(this);
        fill.setBackground(round(col, 5, 0));
        int val = empty ? 0 : (int) Math.round(v);
        b.addView(fill, new LinearLayout.LayoutParams(0, dp(9), Math.max(0.01f, val)));
        b.addView(new View(this), new LinearLayout.LayoutParams(0, dp(9), Math.max(0, 100 - val)));
        r.addView(b, new LinearLayout.LayoutParams(0, dp(9), 1));
        TextView n = tv(empty ? "—" : String.valueOf(val), 13, c.text, true);
        n.setGravity(Gravity.END);
        r.addView(n, new LinearLayout.LayoutParams(dp(36), -2));
        return r;
    }

    void changeStatus(final Model.UseCase u) {
        new AlertDialog.Builder(this, dialogTheme()).setTitle("حالة المقترح")
                .setSingleChoiceItems(Model.STATUS, u.status, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        u.status = w; u.updated = System.currentTimeMillis(); store.upsert(u); d.dismiss(); current.run();
                    }
                }).setNegativeButton("إلغاء", null).show();
    }

    void editUnitNotes(final Model.UseCase u) {
        final EditText e = edit("قرار الوحدة، الشريك المقترح، مؤشر النجاح…", true);
        e.setText(u.unitNotes);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this, dialogTheme()).setTitle("ملاحظات الوحدة").setView(box)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { u.unitNotes = e.getText().toString().trim(); store.upsert(u); current.run(); }
                }).setNegativeButton("إلغاء", null).show();
    }

    // ================================================================ exchange

    void sendCases(final List<Model.UseCase> cases, final String name) {
        final String json;
        try { json = store.exportJson(cases); } catch (Exception e) { toast("تعذّر التجهيز"); return; }
        String[] opts = {"📱 مشاركة كرسالة (واتساب، تيليغرام، إيميل)", "💾 حفظ كملف", "📋 نسخ"};
        new AlertDialog.Builder(this, dialogTheme()).setTitle(cases.size() == 1 ? "إرسال المقترح" : "إرسال " + cases.size() + " مقترحات")
                .setItems(opts, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        StringBuilder txt = new StringBuilder();
                        if (cases.size() == 1) txt.append(Report.caseText(cases.get(0)));
                        else txt.append("💡 ").append(cases.size()).append(" مقترحات ذكاء اصطناعي من ").append(org()).append("\n");
                        txt.append("\nللاستيراد: افتح «بوصلة الذكاء الاصطناعي» ← المحفظة ← استيراد من الحافظة، بعد نسخ هذه الرسالة كاملة.\n\n").append(json);
                        if (w == 0) {
                            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, txt.toString());
                            try { startActivity(Intent.createChooser(i, "إرسال")); } catch (Exception e) { toast("لا يوجد تطبيق للمشاركة"); }
                        } else if (w == 1) {
                            saveFile(json, "application/json", "aicompass-" + safeName(name) + ".json");
                        } else {
                            copy(txt.toString());
                            toast("نُسخ؛ الصقه في أي رسالة");
                        }
                    }
                }).show();
    }

    static String safeName(String s) {
        String t = s == null ? "" : s.replaceAll("[^\\p{L}\\p{N} _-]", "").trim().replace(' ', '-');
        if (t.length() > 40) t = t.substring(0, 40);
        return t.isEmpty() ? "cases" : t;
    }

    void saveFile(String content, String mime, String fileName) {
        pendingSave = content;
        pendingMime = mime;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_TITLE, fileName);
        try { startActivityForResult(i, REQ_SAVE); } catch (Exception e) { toast("تعذّر فتح مدير الملفات"); }
    }

    void importMenu() {
        String[] opts = {"📁 من ملف", "📋 من الحافظة (رسالة منسوخة)"};
        new AlertDialog.Builder(this, dialogTheme()).setTitle("استيراد مقترحات").setItems(opts, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    try { startActivityForResult(i, REQ_IMPORT); } catch (Exception e) { toast("تعذّر فتح مدير الملفات"); }
                } else {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        ClipData cd = cm == null ? null : cm.getPrimaryClip();
                        CharSequence t = cd == null || cd.getItemCount() == 0 ? null : cd.getItemAt(0).coerceToText(MainActivity.this);
                        if (t == null) { toast("الحافظة فارغة"); return; }
                        doImport(t.toString());
                    } catch (Exception e) { toast("تعذّرت القراءة"); }
                }
            }
        }).show();
    }

    void doImport(String text) {
        int[] r = store.importJson(text);
        if (r == null) { toast("لم نجد مقترحات صالحة في هذا النص أو الملف"); return; }
        new AlertDialog.Builder(this, dialogTheme()).setTitle("تم الاستيراد")
                .setMessage("مقترحات جديدة: " + r[0] + "\nمقترحات محدَّثة: " + r[1])
                .setPositiveButton("حسناً", null).show();
        showTab(0);
    }

    // ================================================================ portfolio

    void screenPortfolio() {
        begin("📊 المحفظة", org());
        final List<Model.UseCase> all = store.all();
        if (all.isEmpty()) {
            body.addView(empty("📊", "لا توجد مقترحات بعد."));
            body.addView(button("📥 استيراد مقترحات", 0, new Act() { public void run() { importMenu(); } }));
            return;
        }
        int[] qc = Assess.quadrantCounts(all);
        LinearLayout m = card();
        m.addView(tv("مصفوفة الأولويات", 15, c.text, true));
        m.addView(tv("الأثر (أعلى) مقابل الجاهزية (يسار = أعلى)", 11, c.sub, false));
        m.addView(space(8));
        LinearLayout r1 = row(), r2 = row();
        r1.addView(quadCell(Assess.QD_START, qc), new LinearLayout.LayoutParams(0, -2, 1));
        r1.addView(gap());
        r1.addView(quadCell(Assess.QD_STRATEGIC, qc), new LinearLayout.LayoutParams(0, -2, 1));
        r2.addView(quadCell(Assess.QD_EASY, qc), new LinearLayout.LayoutParams(0, -2, 1));
        r2.addView(gap());
        r2.addView(quadCell(Assess.QD_DEFER, qc), new LinearLayout.LayoutParams(0, -2, 1));
        m.addView(r1);
        m.addView(space(8));
        m.addView(r2);
        if (qc[Assess.QD_INCOMPLETE] > 0) { m.addView(space(6)); m.addView(tv(qc[Assess.QD_INCOMPLETE] + " مقترح تقييمه غير مكتمل.", 12, c.sub, false)); }
        body.addView(m);

        LinearLayout ins = card();
        ins.addView(tv("ما تقوله الأرقام", 15, c.text, true));
        long paper = Math.round(Assess.shareDataSourceAtMost(all, 1) * 100), scat = Math.round(Assess.shareDataSourceAtMost(all, 2) * 100);
        ins.addView(bulletPlain(paper + "% من المقترحات بياناتها ورقية أو غير موجودة، و" + scat + "% ورقية أو في ملفات متفرقة."));
        ins.addView(bulletPlain("متوسط الأثر " + Math.round(Assess.avgDim(all, 0)) + "، جاهزية البيانات " + Math.round(Assess.avgDim(all, 1))
                + "، الجدوى " + Math.round(Assess.avgDim(all, 2)) + "، المخاطر " + Math.round(Assess.avgDim(all, 3)) + " (من 100)."));
        if (scat >= 50) ins.addView(bulletPlain("الاستنتاج: أكبر عائق هو البيانات، فمشاريع الرقمنة وتوحيد البيانات تأتي قبل النماذج."));
        body.addView(ins);

        LinearLayout st = card();
        st.addView(tv("حسب سلسلة القيمة", 15, c.text, true));
        for (String[] s : Model.STAGES) {
            int n = 0, go = 0;
            for (Model.UseCase u : all) if (u.stage.equals(s[0])) { n++; if (Assess.evaluate(u).quadrant == Assess.QD_START) go++; }
            if (n == 0) continue;
            st.addView(kv(s[1], n + (go > 0 ? " (ابدأ الآن: " + go + ")" : "")));
        }
        body.addView(st);

        body.addView(button("📄 تقرير المحفظة (طباعة أو PDF)", 1, new Act() { public void run() { printReport(all); } }));
        body.addView(space(8));
        LinearLayout ex = row();
        ex.addView(button("🌐 حفظ HTML", 0, new Act() { public void run() { saveFile(Report.html(org(), all), "text/html", "ai-portfolio-" + dateTag() + ".html"); } }), new LinearLayout.LayoutParams(0, -2, 1));
        ex.addView(gap());
        ex.addView(button("📊 تصدير Excel", 0, new Act() { public void run() { saveFile(Report.csv(all), "text/csv", "ai-portfolio-" + dateTag() + ".csv"); } }), new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(ex);
        body.addView(space(8));
        LinearLayout io = row();
        io.addView(button("📤 إرسال الكل", 0, new Act() { public void run() { sendCases(all, "all"); } }), new LinearLayout.LayoutParams(0, -2, 1));
        io.addView(gap());
        io.addView(button("📥 استيراد", 0, new Act() { public void run() { importMenu(); } }), new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(io);
    }

    static String dateTag() { return new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date()); }

    View quadCell(final int q, int[] qc) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(8), dp(12), dp(8), dp(12));
        l.setBackground(round(qBg(q), 14, 0));
        TextView n = tv(String.valueOf(qc[q]), 26, qColor(q), true);
        n.setGravity(Gravity.CENTER);
        l.addView(n);
        TextView t = tv(Assess.QUADRANTS[q], 12, qColor(q), true);
        t.setGravity(Gravity.CENTER);
        l.addView(t);
        l.setOnClickListener(new Act() { public void run() { quadFilter = q; showTab(0); } });
        return l;
    }

    void printReport(List<Model.UseCase> all) {
        final String html = Report.html(org(), all);
        printView = new WebView(this);
        printView.getSettings().setJavaScriptEnabled(false);
        printView.getSettings().setAllowFileAccess(false);
        printView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                try {
                    PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                    pm.print("محفظة الذكاء الاصطناعي", v.createPrintDocumentAdapter("ai-portfolio"), new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
                } catch (Exception e) { toast("تعذّرت الطباعة؛ جرّب «حفظ HTML»"); }
            }
        });
        printView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    // ================================================================ more

    void screenMore() {
        begin("⚙️ المزيد", null);
        LinearLayout o = card();
        o.addView(tv("الجهة", 15, c.text, true));
        o.addView(kv("اسم الجهة", org()));
        o.addView(kv("قسمي", store.getStr(Store.K_DEPT, "").isEmpty() ? "غير محدد" : shortDept(store.getStr(Store.K_DEPT, ""))));
        o.addView(space(8));
        LinearLayout r = row();
        r.addView(smallButton("✏️ اسم الجهة", new Act() { public void run() { editOrg(); } }));
        r.addView(gap());
        r.addView(smallButton("🏢 قسمي", new Act() { public void run() { open(new Act() { public void run() { screenDeptPicker(true); } }); } }));
        o.addView(r);
        o.addView(tv("«قسمي» يُملأ تلقائياً في كل مقترح جديد.", 11, c.sub, false));
        body.addView(o);

        body.addView(menuItem("📐", "منهجية التقييم", "كيف تُحسب الأولوية والتصنيف", new Act() { public void run() { open(new Act() { public void run() { screenMethod(); } }); } }));
        body.addView(menuItem("📚", "قوالب حالات الاستخدام", Templates.ALL.length + " حالة شائعة في قطاع الاستخراج", new Act() { public void run() { open(new Act() { public void run() { screenNewChoice(); } }); } }));
        body.addView(menuItem("🔒", "الخصوصية", "أين تُحفظ المقترحات", new Act() { public void run() { open(new Act() { public void run() { screenPrivacy(); } }); } }));

        LinearLayout a = card();
        a.addView(tv("🎨 المظهر", 15, c.text, true));
        a.addView(radios(new String[]{"حسب النظام", "فاتح", "داكن"}, store.getInt(Store.K_THEME, 0), new PickI() { void pick(int i) { store.putInt(Store.K_THEME, i); restart(); } }));
        a.addView(tv("حجم الخط", 14, c.text, true));
        a.addView(radios(new String[]{"عادي", "كبير", "كبير جداً"}, store.getInt(Store.K_TEXT, 0), new PickI() { void pick(int i) { store.putInt(Store.K_TEXT, i); restart(); } }));
        a.addView(toggle("منع لقطات الشاشة", "يحمي محتوى المقترحات", Store.K_SECURE, false, new Act() { public void run() { restart(); } }));
        body.addView(a);

        body.addView(menuItem("ℹ️", "عن التطبيق", "الإصدار والمطوّر", new Act() { public void run() { open(new Act() { public void run() { screenAbout(); } }); } }));
        body.addView(space(6));
        body.addView(button("🗑️ حذف كل البيانات", 0, new Act() { public void run() {
            confirm("حذف كل المقترحات والإعدادات؟", "لا يمكن التراجع. أرسل نسخة من المحفظة أولاً إن أردت.", new Act() { public void run() { store.clearAll(); restart(); } });
        } }));
    }

    void editOrg() {
        final EditText e = edit("شركة نفط ميسان", false);
        e.setText(store.getStr(Store.K_ORG, ""));
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this, dialogTheme()).setTitle("اسم الجهة").setView(box)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { store.putStr(Store.K_ORG, e.getText().toString().trim()); screenMore(); }
                }).setNegativeButton("إلغاء", null).show();
    }

    void screenMethod() {
        begin("📐 منهجية التقييم", null);
        LinearLayout cd = card();
        cd.addView(bulletPlain("كل مقترح يُقيَّم بـ " + Assess.QUESTIONS.length + " سؤالاً في أربعة محاور، ويُحوَّل كل محور إلى درجة من 0 إلى 100."));
        cd.addView(bulletPlain("الأولوية = 0.4 × الأثر + 0.3 × جاهزية البيانات + 0.3 × الجدوى، وتنخفض حتى 35% كلما زادت المخاطر."));
        cd.addView(bulletPlain("ابدأ الآن: الأثر 55 أو أكثر، والجاهزية (متوسط البيانات والجدوى) 55 أو أكثر."));
        cd.addView(bulletPlain("استراتيجي: أثر عالٍ وجاهزية أقل، فالبداية تكون بتجهيز البيانات."));
        cd.addView(bulletPlain("سهل لكن قيمته محدودة: جاهزية عالية وأثر أقل."));
        cd.addView(bulletPlain("أجّل: الاثنان أقل من 55."));
        cd.addView(bulletPlain("تنبيهات صريحة لا تخفيها الأرقام: التحكم الآلي بالمعدات، والبيانات السرية خارج الشركة، ومراقبة الأشخاص، والربط مع أنظمة التحكم الصناعي، والحالات التي لا تحتاج ذكاءً اصطناعياً أصلاً."));
        cd.addView(bulletPlain("لا يظهر التصنيف حتى يُجاب عن نصف أسئلة كل محور على الأقل."));
        body.addView(cd);
        LinearLayout n = card();
        n.setBackground(round(c.amberBg, 16, 0));
        n.addView(tv("الأوزان والعتبات اختيار تصميمي معقول لترتيب النقاش، وليست معياراً دولياً. القرار النهائي للجنة المختصة، ويمكن تعديل الأوزان في إصدار لاحق بعد التجربة.", 13, c.text, false));
        body.addView(n);
    }

    void screenPrivacy() {
        begin("🔒 الخصوصية", null);
        LinearLayout cd = card();
        cd.addView(bulletPlain("لا يملك التطبيق أي صلاحية، ولا حتى الإنترنت."));
        cd.addView(bulletPlain("المقترحات محفوظة داخل التطبيق فقط، ولا تدخل في النسخ الاحتياطي السحابي."));
        cd.addView(bulletPlain("المقترح لا يغادر الهاتف إلا حين تختار «إرسال» بنفسك. اختر قناة الإرسال حسب حساسية المحتوى، والأفضل البريد الرسمي أو الشبكة الداخلية."));
        cd.addView(bulletPlain("لا تكتب في المقترحات بيانات سرية؛ يكفي وصف نوع البيانات ومكانها."));
        body.addView(cd);
    }

    void screenAbout() {
        begin("ℹ️ عن التطبيق", null);
        String ver = "1.0";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        LinearLayout cd = card();
        cd.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ic = tv("🧭", 48, c.text, false);
        ic.setGravity(Gravity.CENTER);
        cd.addView(ic);
        TextView n = tv("بوصلة الذكاء الاصطناعي · AI Compass", 19, c.primary, true);
        n.setGravity(Gravity.CENTER);
        cd.addView(n);
        TextView d = tv("جمع حالات استخدام الذكاء الاصطناعي وتقييمها وترتيب أولوياتها", 14, c.sub, false);
        d.setGravity(Gravity.CENTER);
        cd.addView(d);
        cd.addView(space(10));
        cd.addView(kv("الإصدار", ver));
        cd.addView(kv("الجهة المطوِّرة", "وحدة الذكاء الاصطناعي والبحث والتطوير"));
        cd.addView(kv("التطوير", "م. مصطفى صادق الجميلي"));
        cd.addView(kv("الترخيص", "MIT"));
        body.addView(cd);
    }

    // ================================================================ UI kit

    int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    TextView tv(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLineSpacing(0, 1.12f);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return t;
    }

    TextView label(String s) { TextView t = tv(s, 13, c.sub, true); t.setPadding(0, 0, 0, dp(4)); return t; }

    GradientDrawable round(int color, float r, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    Drawable ripple(int color, float r) {
        int rc = c.dark ? 0x33FFFFFF : 0x22000000;
        return new RippleDrawable(ColorStateList.valueOf(rc), color == Color.TRANSPARENT ? null : round(color, r, c.dark ? 0 : c.border), round(Color.WHITE, r, 0));
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(c.card, 16, c.dark ? 0 : c.border));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        l.setLayoutParams(lp);
        return l;
    }

    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }
    View space(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h))); return v; }
    View gap() { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1)); return v; }

    TextView button(String label, int style, View.OnClickListener l) {
        TextView b = tv(label, 15, style == 1 ? c.onPrimary : c.primary, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(12), dp(12), dp(12));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(c.dark ? 0x44FFFFFF : 0x33000000), round(style == 1 ? c.primary : c.chip, 12, style == 1 ? 0 : c.border), null));
        b.setOnClickListener(l);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    TextView smallButton(String label, View.OnClickListener l) {
        TextView b = tv(label, 13, c.primary, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(7), dp(12), dp(7));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(c.dark ? 0x44FFFFFF : 0x33000000), round(c.chip, 10, c.border), null));
        b.setOnClickListener(l);
        return b;
    }

    TextView section(String s) { TextView t = tv(s, 16, c.text, true); t.setPadding(dp(4), dp(10), 0, dp(8)); return t; }

    View bulletPlain(String s) {
        LinearLayout r = row();
        r.setPadding(0, dp(4), 0, dp(4));
        r.addView(tv("•  ", 15, c.primary, true));
        r.addView(tv(s, 14, c.text, false), new LinearLayout.LayoutParams(0, -2, 1));
        return r;
    }

    View numbered(int n, String s) {
        LinearLayout r = row();
        r.setPadding(0, dp(6), 0, dp(4));
        TextView num = tv(String.valueOf(n), 13, c.onPrimary, true);
        num.setGravity(Gravity.CENTER);
        num.setBackground(round(c.primary, 11, 0));
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(dp(22), dp(22));
        nl.setMarginEnd(dp(10));
        r.addView(num, nl);
        r.addView(tv(s, 14, c.text, false), new LinearLayout.LayoutParams(0, -2, 1));
        return r;
    }

    View kv(String k, String v) {
        LinearLayout r = row();
        r.setPadding(0, dp(6), 0, 0);
        r.addView(tv(k, 14, c.sub, false), new LinearLayout.LayoutParams(dp(110), -2));
        r.addView(tv(v, 14, c.text, true), new LinearLayout.LayoutParams(0, -2, 1));
        return r;
    }

    View menuItem(String icon, String title, String sub, View.OnClickListener l) {
        LinearLayout cd = card();
        cd.setOrientation(LinearLayout.HORIZONTAL);
        cd.setGravity(Gravity.CENTER_VERTICAL);
        cd.setBackground(ripple(c.card, 16));
        cd.addView(tv(icon, 24, c.text, false));
        cd.addView(gap());
        cd.addView(gap());
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(tv(title, 15, c.text, true));
        TextView s = tv(sub, 12, c.sub, false);
        s.setMaxLines(2);
        s.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(s);
        cd.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        cd.addView(tv("‹", 22, c.sub, false));
        cd.setOnClickListener(l);
        return cd;
    }

    View empty(String icon, String msg) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(50), 0, dp(30));
        TextView i = tv(icon, 44, c.sub, false);
        i.setGravity(Gravity.CENTER);
        l.addView(i);
        TextView m = tv(msg, 15, c.sub, false);
        m.setGravity(Gravity.CENTER);
        l.addView(m);
        return l;
    }

    EditText edit(String hint, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(c.sub);
        e.setTextColor(c.text);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * scale);
        e.setBackground(round(c.bg, 12, c.border));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(2);
            e.setMaxLines(8);
            e.setGravity(Gravity.TOP | Gravity.START);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setSingleLine(true);
        }
        return e;
    }

    abstract static class Pick { abstract void pick(String id); }
    abstract static class PickI { abstract void pick(int i); }

    /** Chip grid of {id, label} options, `cols` per row. */
    void grid(LinearLayout parent, String[][] items, String selected, int cols, final Pick p) {
        LinearLayout r = null;
        for (int i = 0; i < items.length; i++) {
            if (i % cols == 0) { r = row(); r.setPadding(0, 0, 0, dp(6)); parent.addView(r); }
            final String id = items[i][0];
            boolean sel = id.equals(selected);
            TextView ch = tv(items[i][1], 13, sel ? c.onPrimary : c.text, sel);
            ch.setGravity(Gravity.CENTER);
            ch.setPadding(dp(6), dp(9), dp(6), dp(9));
            ch.setBackground(round(sel ? c.primary : c.bg, 10, sel ? 0 : c.border));
            ch.setOnClickListener(new Act() { public void run() { p.pick(id); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % cols != cols - 1) lp.setMarginEnd(dp(6));
            r.addView(ch, lp);
        }
        if (items.length % cols != 0 && r != null) for (int k = items.length % cols; k < cols; k++) r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
    }

    View radios(String[] labels, int sel, final PickI p) {
        RadioGroup g = new RadioGroup(this);
        for (int i = 0; i < labels.length; i++) {
            RadioButton b = new RadioButton(this);
            b.setId(1000 + i);
            b.setText(labels[i]);
            b.setTextColor(c.text);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * scale);
            b.setButtonTintList(ColorStateList.valueOf(c.primary));
            b.setPadding(dp(6), dp(6), 0, dp(6));
            g.addView(b);
        }
        g.check(1000 + sel);
        g.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            public void onCheckedChanged(RadioGroup group, int id) { p.pick(id - 1000); }
        });
        return g;
    }

    View toggle(String title, String sub, final String key, boolean def, final Runnable after) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(6), 0, 0);
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(tv(title, 15, c.text, true));
        t.addView(tv(sub, 12, c.sub, false));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(store.getBool(key, def));
        s.setThumbTintList(ColorStateList.valueOf(c.primary));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) { store.putBool(key, on); if (after != null) after.run(); }
        });
        r.addView(s);
        return r;
    }

    int dialogTheme() { return c.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert; }

    void confirm(String title, String msg, final Runnable yes) {
        new AlertDialog.Builder(this, dialogTheme()).setTitle(title).setMessage(msg)
                .setPositiveButton("نعم", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { yes.run(); } })
                .setNegativeButton("إلغاء", null).show();
    }

    void restart() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        finish();
        overridePendingTransition(0, 0);
        startActivity(i);
        overridePendingTransition(0, 0);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    void copy(String s) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("AICompass", s));
    }

    void hideKeyboard() {
        View f = getCurrentFocus();
        if (f != null) {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(f.getWindowToken(), 0);
            f.clearFocus();
        }
    }
}
