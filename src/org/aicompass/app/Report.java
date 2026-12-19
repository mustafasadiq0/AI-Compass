package org.aicompass.app;

import org.aicompass.app.core.Assess;
import org.aicompass.app.core.Model;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Portfolio report (Arabic RTL HTML for printing to PDF) and CSV export for Excel. */
final class Report {
    private Report() {}

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", "<br>");
    }

    static String f0(double d) { return String.valueOf(Math.round(d)); }

    static List<Model.UseCase> ranked(List<Model.UseCase> l) {
        final List<Model.UseCase> r = new ArrayList<Model.UseCase>(l);
        Collections.sort(r, new Comparator<Model.UseCase>() {
            public int compare(Model.UseCase a, Model.UseCase b) {
                Assess.Result ra = Assess.evaluate(a), rb = Assess.evaluate(b);
                if (ra.complete != rb.complete) return ra.complete ? -1 : 1;
                return Double.compare(rb.priority, ra.priority);
            }
        });
        return r;
    }

    static String bar(double v, String color) {
        return "<div class='bar'><div style='width:" + f0(Math.max(0, Math.min(100, v))) + "%;background:" + color + "'></div></div>";
    }

    static final String[] QCOL = {"#2e7d32", "#1565c0", "#9a6b00", "#777", "#aaa"};

    static String html(String org, List<Model.UseCase> cases) {
        String date = new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date());
        StringBuilder b = new StringBuilder();
        b.append("<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'><title>محفظة حالات استخدام الذكاء الاصطناعي</title><style>")
         .append("body{font-family:sans-serif;color:#1b1f2a;margin:24px;line-height:1.55;font-size:13px}")
         .append("h1{font-size:22px;margin:0 0 4px;color:#283593}h2{font-size:17px;color:#283593;border-bottom:2px solid #c5cae9;padding-bottom:4px;margin-top:26px}")
         .append("h3{font-size:15px;margin:16px 0 4px}.muted{color:#666}table{border-collapse:collapse;width:100%;margin:8px 0}")
         .append("th,td{border:1px solid #d6d9e6;padding:5px 7px;text-align:right;vertical-align:top}th{background:#eef0fa}")
         .append(".bar{background:#eceef5;height:8px;border-radius:4px;width:90px;display:inline-block}.bar div{height:8px;border-radius:4px}")
         .append(".grid{display:grid;grid-template-columns:1fr 1fr;gap:8px;max-width:560px}.cell{border-radius:10px;padding:10px;color:#fff}")
         .append(".cell b{font-size:22px;display:block}.case{page-break-inside:avoid;border:1px solid #d6d9e6;border-radius:10px;padding:10px 12px;margin:10px 0}")
         .append(".tag{display:inline-block;border-radius:10px;padding:1px 8px;font-size:12px;color:#fff;margin-inline-start:6px}")
         .append("ul{margin:4px 0;padding-inline-start:20px}@media print{body{margin:10mm}h2{page-break-after:avoid}}</style></head><body>");
        b.append("<h1>محفظة حالات استخدام الذكاء الاصطناعي</h1>");
        b.append("<div class='muted'>").append(esc(org.isEmpty() ? "الجهة" : org)).append(" · ").append(date)
         .append(" · أُعدّ بتطبيق «بوصلة الذكاء الاصطناعي»</div>");

        int n = cases.size();
        int[] qc = Assess.quadrantCounts(cases);
        int highRisk = 0, simple = 0;
        for (Model.UseCase u : cases) {
            Assess.Result r = Assess.evaluate(u);
            if (r.complete && r.riskLevel == 2) highRisk++;
            Integer s = u.answers.get("f_simple");
            if (s != null && s == 2) simple++;
        }
        b.append("<h2>الملخص</h2><p>عدد الحالات المقترحة: <b>").append(n).append("</b>. المقيَّمة بالكامل: <b>").append(n - qc[4]).append("</b>.</p>");
        b.append("<div class='grid'>");
        int[] order = {Assess.QD_START, Assess.QD_STRATEGIC, Assess.QD_EASY, Assess.QD_DEFER};
        for (int q : order) b.append("<div class='cell' style='background:").append(QCOL[q]).append("'><b>").append(qc[q]).append("</b>").append(Assess.QUADRANTS[q]).append("</div>");
        b.append("</div>");
        if (qc[4] > 0) b.append("<p class='muted'>").append(qc[4]).append(" حالة تقييمها غير مكتمل ولم تُصنَّف.</p>");

        b.append("<h2>ملاحظات على جاهزية الشركة</h2><ul>");
        double paper = Assess.shareDataSourceAtMost(cases, 1), scattered = Assess.shareDataSourceAtMost(cases, 2);
        b.append("<li>").append(f0(paper * 100)).append("% من الحالات بياناتها ورقية أو غير موجودة، و").append(f0(scattered * 100))
         .append("% بياناتها ورقية أو في ملفات متفرقة: <b>رقمنة البيانات وتوحيدها شرط مسبق</b> لأغلب المشاريع.</li>");
        b.append("<li>متوسط المحاور: الأثر ").append(f0(Assess.avgDim(cases, Assess.D_IMPACT))).append("، جاهزية البيانات ")
         .append(f0(Assess.avgDim(cases, Assess.D_DATA))).append("، الجدوى ").append(f0(Assess.avgDim(cases, Assess.D_FEAS)))
         .append("، المخاطر ").append(f0(Assess.avgDim(cases, Assess.D_RISK))).append(" (من 100).</li>");
        if (highRisk > 0) b.append("<li>").append(highRisk).append(" حالة عالية المخاطر تحتاج تقييم مخاطر رسمياً وإبقاء الإنسان في حلقة القرار.</li>");
        if (simple > 0) b.append("<li>").append(simple).append(" حالة قد تُحل بتقرير أو قاعدة ثابتة دون ذكاء اصطناعي.</li>");
        b.append("</ul>");

        b.append("<h2>التوزيع على سلسلة القيمة</h2><table><tr><th>المرحلة</th><th>عدد الحالات</th><th>ابدأ الآن</th><th>استراتيجي</th><th>متوسط الأولوية</th></tr>");
        for (String[] st : Model.STAGES) {
            int cnt = 0, s0 = 0, s1 = 0;
            double pr = 0;
            int prn = 0;
            for (Model.UseCase u : cases) {
                if (!u.stage.equals(st[0])) continue;
                cnt++;
                Assess.Result r = Assess.evaluate(u);
                if (r.quadrant == Assess.QD_START) s0++;
                if (r.quadrant == Assess.QD_STRATEGIC) s1++;
                if (r.complete) { pr += r.priority; prn++; }
            }
            if (cnt == 0) continue;
            b.append("<tr><td>").append(st[1]).append("</td><td>").append(cnt).append("</td><td>").append(s0).append("</td><td>").append(s1)
             .append("</td><td>").append(prn == 0 ? "—" : f0(pr / prn)).append("</td></tr>");
        }
        b.append("</table>");

        List<Model.UseCase> r = ranked(cases);
        b.append("<h2>ترتيب الحالات حسب الأولوية</h2><table><tr><th>#</th><th>الحالة</th><th>القسم</th><th>المرحلة</th><th>الأولوية</th><th>الأثر</th><th>البيانات</th><th>الجدوى</th><th>المخاطر</th><th>التصنيف</th></tr>");
        int i = 1;
        for (Model.UseCase u : r) {
            Assess.Result x = Assess.evaluate(u);
            b.append("<tr><td>").append(i++).append("</td><td>").append(esc(u.title)).append("</td><td>").append(esc(u.department))
             .append("</td><td>").append(Model.stageName(u.stage)).append("</td><td><b>").append(x.complete ? f0(x.priority) : "—")
             .append("</b></td><td>").append(f0(x.dims[0])).append("</td><td>").append(f0(x.dims[1])).append("</td><td>").append(f0(x.dims[2]))
             .append("</td><td>").append(f0(x.dims[3])).append("</td><td>").append(Assess.QUADRANTS[x.quadrant]).append("</td></tr>");
        }
        b.append("</table>");

        b.append("<h2>تفاصيل الحالات</h2>");
        for (Model.UseCase u : r) {
            Assess.Result x = Assess.evaluate(u);
            b.append("<div class='case'><h3>").append(esc(u.title)).append("<span class='tag' style='background:").append(QCOL[x.quadrant]).append("'>")
             .append(Assess.QUADRANTS[x.quadrant]).append("</span></h3>");
            b.append("<div class='muted'>").append(esc(u.department)).append(" · ").append(Model.stageName(u.stage)).append(" · ")
             .append(Model.patternName(u.pattern)).append(" · الحالة: ").append(Model.STATUS[u.status]).append("</div>");
            if (!u.problem.isEmpty()) b.append("<p><b>المشكلة:</b> ").append(esc(u.problem)).append("</p>");
            if (!u.benefit.isEmpty()) b.append("<p><b>الفائدة المتوقعة:</b> ").append(esc(u.benefit)).append("</p>");
            if (!u.dataDesc.isEmpty()) b.append("<p><b>البيانات:</b> ").append(esc(u.dataDesc)).append("</p>");
            b.append("<table><tr>");
            String[] col = {"#2e7d32", "#1565c0", "#6a1b9a", "#c62828"};
            for (int d = 0; d < 4; d++) b.append("<td>").append(Assess.DIM_NAMES[d]).append(": <b>").append(f0(x.dims[d])).append("</b><br>").append(bar(x.dims[d], col[d])).append("</td>");
            b.append("</tr></table>");
            if (!x.flags.isEmpty()) { b.append("<b>تنبيهات:</b><ul>"); for (String fl : x.flags) b.append("<li>").append(esc(fl)).append("</li>"); b.append("</ul>"); }
            if (!x.steps.isEmpty()) { b.append("<b>الخطوة التالية:</b><ul>"); for (String st : x.steps) b.append("<li>").append(esc(st)).append("</li>"); b.append("</ul>"); }
            if (!u.unitNotes.isEmpty()) b.append("<p><b>ملاحظات الوحدة:</b> ").append(esc(u.unitNotes)).append("</p>");
            b.append("</div>");
        }
        b.append("<h2>منهجية التقييم</h2><p class='muted'>كل حالة تُقيَّم بأسئلة اختيار من متعدد في أربعة محاور (0 إلى 100): الأثر، وجاهزية البيانات، والجدوى التقنية، والمخاطر. ")
         .append("الأولوية = 0.4 × الأثر + 0.3 × البيانات + 0.3 × الجدوى، وتنخفض حتى 35% حسب المخاطر. التصنيف: الأثر ≥ 55 والجاهزية (متوسط البيانات والجدوى) ≥ 55 = ابدأ الآن؛ ")
         .append("أثر عالٍ وجاهزية أقل = استراتيجي؛ جاهزية عالية وأثر أقل = سهل لكن قيمته محدودة؛ غير ذلك = أجّل. ")
         .append("وتُضاف تنبيهات صريحة للتحكم الآلي بالمعدات، والبيانات السرية خارج الشركة، ومراقبة الأشخاص، والربط مع أنظمة التحكم الصناعي. ")
         .append("الأرقام أداة لترتيب النقاش، والقرار النهائي للجنة المختصة.</p>");
        b.append("</body></html>");
        return b.toString();
    }

    static String csvCell(String s) {
        String t = s == null ? "" : s.replace("\r", " ").replace("\n", " ");
        return "\"" + t.replace("\"", "\"\"") + "\"";
    }

    static String csv(List<Model.UseCase> cases) {
        StringBuilder b = new StringBuilder("﻿"); // BOM so Excel reads Arabic UTF-8
        b.append("الترتيب,العنوان,القسم,جهة الاتصال,المرحلة,نوع الحل,الحالة,الأولوية,الأثر,جاهزية البيانات,الجدوى,المخاطر,مستوى المخاطر,التصنيف,اكتمال التقييم %,المشكلة,الفائدة,البيانات,تنبيهات,الخطوات,ملاحظات الوحدة\r\n");
        int i = 1;
        for (Model.UseCase u : ranked(cases)) {
            Assess.Result x = Assess.evaluate(u);
            StringBuilder fl = new StringBuilder(), st = new StringBuilder();
            for (String f : x.flags) { if (fl.length() > 0) fl.append(" | "); fl.append(f); }
            for (String s : x.steps) { if (st.length() > 0) st.append(" | "); st.append(s); }
            b.append(i++).append(',').append(csvCell(u.title)).append(',').append(csvCell(u.department)).append(',').append(csvCell(u.contact)).append(',')
             .append(csvCell(Model.stageName(u.stage))).append(',').append(csvCell(Model.patternName(u.pattern))).append(',').append(csvCell(Model.STATUS[u.status])).append(',')
             .append(x.complete ? f0(x.priority) : "").append(',').append(f0(x.dims[0])).append(',').append(f0(x.dims[1])).append(',').append(f0(x.dims[2])).append(',')
             .append(f0(x.dims[3])).append(',').append(csvCell(Assess.RISK_LEVELS[x.riskLevel])).append(',').append(csvCell(Assess.QUADRANTS[x.quadrant])).append(',')
             .append(x.completion).append(',').append(csvCell(u.problem)).append(',').append(csvCell(u.benefit)).append(',').append(csvCell(u.dataDesc)).append(',')
             .append(csvCell(fl.toString())).append(',').append(csvCell(st.toString())).append(',').append(csvCell(u.unitNotes)).append("\r\n");
        }
        return b.toString();
    }

    /** Short plain-text summary of one case, for messaging. */
    static String caseText(Model.UseCase u) {
        Assess.Result x = Assess.evaluate(u);
        StringBuilder b = new StringBuilder();
        b.append("💡 مقترح ذكاء اصطناعي: ").append(u.title).append("\n");
        b.append("القسم: ").append(u.department).append(" · ").append(Model.stageName(u.stage)).append("\n");
        if (!u.problem.isEmpty()) b.append("المشكلة: ").append(u.problem).append("\n");
        if (x.complete) b.append("التقييم: ").append(Assess.QUADRANTS[x.quadrant]).append(" (أولوية ").append(f0(x.priority)).append("/100)\n");
        return b.toString();
    }
}
