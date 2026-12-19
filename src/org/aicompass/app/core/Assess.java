package org.aicompass.app.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Assessment instrument and scoring for AI use cases.
 * Four dimensions (impact, data readiness, feasibility, risk), each from weighted multiple-choice questions scored 0–4.
 * Priority = 0.4·Impact + 0.3·Data + 0.3·Feasibility, reduced by up to 35% for risk. Gates raise explicit flags.
 */
public final class Assess {
    private Assess() {}

    public static final int D_IMPACT = 0, D_DATA = 1, D_FEAS = 2, D_RISK = 3;
    public static final String[] DIM_NAMES = {"الأثر", "جاهزية البيانات", "الجدوى التقنية", "المخاطر"};

    public static final class Q {
        public final String id, text, help;
        public final int dim;
        public final double weight;
        public final String[] options;
        public final int[] scores; // 0..4 per option

        Q(String id, int dim, double weight, String text, String help, String[] options, int[] scores) {
            this.id = id; this.dim = dim; this.weight = weight; this.text = text; this.help = help; this.options = options; this.scores = scores;
        }
    }

    public static final Q[] QUESTIONS = {
        // ---------------- impact
        new Q("i_area", D_IMPACT, 1.0, "ما المجال الرئيسي للأثر؟", null,
                new String[]{"السلامة وحماية الأرواح والبيئة", "زيادة الإنتاج أو تقليل التوقف", "خفض الكلفة", "الامتثال والتقارير الرسمية", "توفير وقت الموظفين", "أخرى"},
                new int[]{4, 4, 3, 3, 2, 1}),
        new Q("i_size", D_IMPACT, 1.5, "ما حجم الأثر المتوقع إذا نجح الحل؟", "قدّر بالمقارنة مع أهمية العمل للشركة.",
                new String[]{"لا يمكن تقديره الآن", "صغير", "متوسط", "كبير", "حرج للشركة"},
                new int[]{0, 1, 2, 3, 4}),
        new Q("i_freq", D_IMPACT, 1.0, "كم مرة تتكرر المشكلة أو المهمة؟", null,
                new String[]{"نادراً", "شهرياً", "أسبوعياً", "يومياً", "باستمرار (على مدار الساعة)"},
                new int[]{0, 1, 2, 3, 4}),
        new Q("i_users", D_IMPACT, 0.7, "كم شخصاً سيستفيد مباشرة؟", null,
                new String[]{"أقل من 5", "من 5 إلى 20", "من 20 إلى 100", "أكثر من 100 أو الشركة كلها"},
                new int[]{1, 2, 3, 4}),
        // ---------------- data
        new Q("d_source", D_DATA, 1.5, "أين توجد البيانات اللازمة اليوم؟", null,
                new String[]{"لا توجد بيانات", "ورقية فقط", "ملفات Excel أو Word متفرقة", "قاعدة بيانات أو نظام معلومات", "نظام آلي مستمر (SCADA أو Historian أو حساسات)"},
                new int[]{0, 1, 2, 3, 4}),
        new Q("d_history", D_DATA, 1.0, "كم سنة من البيانات التاريخية متوفرة؟", null,
                new String[]{"لا يوجد", "أقل من 6 أشهر", "من 6 أشهر إلى سنتين", "من 2 إلى 5 سنوات", "أكثر من 5 سنوات"},
                new int[]{0, 1, 2, 3, 4}),
        new Q("d_quality", D_DATA, 1.0, "ما جودة البيانات؟", null,
                new String[]{"غير معروفة", "ناقصة أو فيها أخطاء كثيرة", "مقبولة", "جيدة", "موثّقة ومنظّفة"},
                new int[]{1, 1, 2, 3, 4}),
        new Q("d_labels", D_DATA, 1.0, "هل النتائج أو الحالات المطلوب التنبؤ بها مسجّلة؟", "مثلاً: تاريخ كل عطل وسببه، أو تصنيف كل وثيقة.",
                new String[]{"لا", "جزئياً", "نعم بشكل منتظم", "لا ينطبق (الحل لا يحتاج أمثلة سابقة)"},
                new int[]{0, 2, 4, 3}),
        new Q("d_access", D_DATA, 1.0, "هل يمكن الوصول إلى البيانات؟", null,
                new String[]{"لا نعرف من يملكها", "تحتاج موافقة جهة خارجية (مقاول أو مشغّل أو وزارة)", "تحتاج موافقة قسم آخر داخل الشركة", "القسم المقترِح يملكها"},
                new int[]{0, 1, 2, 4}),
        // ---------------- feasibility
        new Q("f_maturity", D_FEAS, 1.2, "هل لهذا النوع من الحلول تطبيقات ناجحة في قطاع النفط؟", null,
                new String[]{"لا نعرف أو فكرة بحثية", "تجارب أولية فقط", "مثبتة ومستخدمة في شركات أخرى"},
                new int[]{1, 2, 4}),
        new Q("f_integration", D_FEAS, 1.0, "ما حجم الربط مع الأنظمة الحالية؟", null,
                new String[]{"مستقل تماماً", "يقرأ من نظام واحد", "يربط عدة أنظمة", "يربط مع أنظمة التحكم الصناعي (OT)"},
                new int[]{4, 3, 2, 1}),
        new Q("f_compute", D_FEAS, 0.8, "ما الحوسبة المتوقعة؟", null,
                new String[]{"هاتف أو حاسوب عادي", "خادم عادي", "خادم بمعالج رسوميات (GPU)", "حوسبة كبيرة أو تدريب نماذج ضخمة"},
                new int[]{4, 3, 2, 1}),
        new Q("f_skills", D_FEAS, 1.0, "هل المهارات اللازمة متوفرة؟", null,
                new String[]{"متوفرة في الوحدة", "تحتاج تدريباً", "تحتاج جهة خارجية"},
                new int[]{4, 2, 1}),
        new Q("f_simple", D_FEAS, 0.0, "هل يمكن حل المشكلة بتقرير أو قاعدة ثابتة أو لوحة مؤشرات دون ذكاء اصطناعي؟", "سؤال للفرز فقط: إن كانت الإجابة «نعم» فابدأ بالحل الأبسط.",
                new String[]{"لا", "ربما", "نعم"},
                new int[]{0, 0, 0}),
        // ---------------- risk (higher = riskier)
        new Q("r_sensitivity", D_RISK, 1.2, "ما تصنيف البيانات المستخدمة؟", null,
                new String[]{"عامة", "داخلية", "سرية", "سرية للغاية أو أمن وطني"},
                new int[]{0, 1, 3, 4}),
        new Q("r_error", D_RISK, 1.5, "ماذا يحدث إذا أخطأ النظام؟", null,
                new String[]{"إزعاج بسيط", "تأخير في العمل", "خسارة مالية", "ضرر بالمعدات", "خطر على الأرواح أو البيئة"},
                new int[]{0, 1, 2, 3, 4}),
        new Q("r_autonomy", D_RISK, 1.5, "ما دور النظام في القرار؟", null,
                new String[]{"يقدّم معلومة فقط", "يوصي والإنسان يقرر", "ينفّذ تلقائياً بعد موافقة الإنسان", "يتحكم بالمعدات تلقائياً"},
                new int[]{0, 1, 3, 4}),
        new Q("r_hosting", D_RISK, 1.0, "أين سيعمل الحل؟", null,
                new String[]{"داخل الشركة بالكامل", "لدى مزوّد محلي", "سحابة أو خدمة خارجية"},
                new int[]{0, 1, 3}),
        new Q("r_people", D_RISK, 1.0, "هل يعالج بيانات شخصية أو يراقب الأشخاص؟", null,
                new String[]{"لا", "بيانات شخصية للموظفين", "مراقبة الأشخاص (كاميرات، وجوه، مواقع)"},
                new int[]{0, 2, 4}),
    };

    public static Q question(String id) {
        for (Q q : QUESTIONS) if (q.id.equals(id)) return q;
        return null;
    }

    // ------------------------------------------------------------------ results

    public static final int QD_START = 0, QD_STRATEGIC = 1, QD_EASY = 2, QD_DEFER = 3, QD_INCOMPLETE = 4;
    public static final String[] QUADRANTS = {"ابدأ الآن", "استراتيجي: جهّز البيانات أولاً", "سهل لكن قيمته محدودة", "أجّل", "التقييم غير مكتمل"};
    public static final String[] RISK_LEVELS = {"منخفضة", "متوسطة", "عالية"};

    public static final class Result {
        public final double[] dims = new double[4];   // 0..100
        public final int[] answered = new int[4], total = new int[4];
        public double priority;                      // 0..100, risk-adjusted
        public int quadrant = QD_INCOMPLETE, riskLevel;
        public final List<String> flags = new ArrayList<String>();
        public final List<String> steps = new ArrayList<String>();
        public boolean complete;
        public int completion;                       // % of scored questions answered
    }

    static Integer ans(Model.UseCase u, String id) { return u.answers.get(id); }

    static int score(Model.UseCase u, String id) {
        Q q = question(id);
        Integer a = ans(u, id);
        if (q == null || a == null || a < 0 || a >= q.scores.length) return -1;
        return q.scores[a];
    }

    public static Result evaluate(Model.UseCase u) {
        Result r = new Result();
        double[] sum = new double[4], wsum = new double[4];
        int scoredQ = 0, scoredA = 0;
        for (Q q : QUESTIONS) {
            if (q.weight <= 0) continue;
            r.total[q.dim]++;
            scoredQ++;
            Integer a = ans(u, q.id);
            if (a == null || a < 0 || a >= q.scores.length) continue;
            r.answered[q.dim]++;
            scoredA++;
            sum[q.dim] += q.weight * q.scores[a];
            wsum[q.dim] += q.weight * 4;
        }
        for (int d = 0; d < 4; d++) r.dims[d] = wsum[d] > 0 ? 100.0 * sum[d] / wsum[d] : 0;
        r.completion = scoredQ == 0 ? 0 : (int) Math.round(100.0 * scoredA / scoredQ);
        // Complete enough to place: every dimension at least half answered
        r.complete = true;
        for (int d = 0; d < 4; d++) if (r.answered[d] * 2 < r.total[d]) r.complete = false;

        double base = 0.4 * r.dims[D_IMPACT] + 0.3 * r.dims[D_DATA] + 0.3 * r.dims[D_FEAS];
        r.priority = base * (1 - 0.35 * r.dims[D_RISK] / 100.0);
        r.riskLevel = r.dims[D_RISK] >= 60 ? 2 : (r.dims[D_RISK] >= 30 ? 1 : 0);

        double readiness = (r.dims[D_DATA] + r.dims[D_FEAS]) / 2;
        if (!r.complete) r.quadrant = QD_INCOMPLETE;
        else if (r.dims[D_IMPACT] >= 55 && readiness >= 55) r.quadrant = QD_START;
        else if (r.dims[D_IMPACT] >= 55) r.quadrant = QD_STRATEGIC;
        else if (readiness >= 55) r.quadrant = QD_EASY;
        else r.quadrant = QD_DEFER;

        // ---------------- gates / flags
        int autonomy = score(u, "r_autonomy"), error = score(u, "r_error"), sens = score(u, "r_sensitivity"),
                hosting = score(u, "r_hosting"), people = score(u, "r_people"), source = score(u, "d_source"),
                integ = score(u, "f_integration");
        Integer simple = ans(u, "f_simple");
        if (autonomy == 4) r.flags.add("⛔ تحكم آلي بالمعدات: لا يُنفَّذ إلا بوضع «يوصي والإنسان يقرر» أولاً، مع دراسة سلامة وموافقة قسم التشغيل.");
        else if (autonomy >= 3 && error >= 3) r.flags.add("⚠️ تنفيذ آلي في عمل قد يضر بالمعدات أو الأرواح: يجب إبقاء الإنسان في حلقة القرار ووجود طريقة إيقاف يدوية.");
        if (sens == 4 && hosting >= 1) r.flags.add("⛔ بيانات سرية للغاية مع استضافة خارج الشركة: غير مقبول. يجب أن يعمل الحل داخل الشركة بالكامل.");
        else if (sens >= 3 && hosting == 3) r.flags.add("⚠️ بيانات سرية على سحابة خارجية: يحتاج موافقة أمن المعلومات، والأفضل استضافة داخلية.");
        if (people == 4) r.flags.add("⚠️ مراقبة الأشخاص: يحتاج غطاءً إدارياً وقانونياً واضحاً، وإبلاغ الموظفين، وتقليل البيانات المحفوظة.");
        else if (people == 2) r.flags.add("ℹ️ بيانات شخصية للموظفين: قلّل البيانات إلى الحد الأدنى واحمِها.");
        if (integ == 1) r.flags.add("⚠️ ربط مع أنظمة التحكم الصناعي: يكون للقراءة فقط عبر منطقة معزولة (DMZ)، بالتنسيق مع فريق أمن OT.");
        if (simple != null && simple == 2) r.flags.add("💡 قد لا يحتاج ذكاءً اصطناعياً: ابدأ بتقرير أو قاعدة ثابتة أو لوحة مؤشرات، فهي أسرع وأرخص وأسهل في الصيانة.");
        if (source == 0) r.flags.add("📭 لا توجد بيانات: لا يمكن بناء نموذج الآن؛ المشروع الحقيقي هو جمع البيانات.");

        // ---------------- next steps (from weakest answers)
        if (!r.complete) r.steps.add("أكمل الإجابة عن الأسئلة (" + r.completion + "% مكتمل) ليظهر التصنيف.");
        if (simple != null && simple == 2) r.steps.add("نفّذ الحل البسيط (تقرير أو قاعدة أو لوحة) خلال أسابيع، ثم قيّم الحاجة إلى نموذج.");
        if (source >= 0 && source <= 1) r.steps.add("رقمنة البيانات أولاً: نموذج إدخال موحّد أو قراءة آلية للوثائق الورقية.");
        else if (source == 2) r.steps.add("توحيد ملفات Excel المتفرقة في قاعدة بيانات واحدة بقالب ثابت.");
        if (score(u, "d_history") >= 0 && score(u, "d_history") <= 1) r.steps.add("ابدأ تسجيل البيانات الآن؛ معظم النماذج تحتاج سنة على الأقل من التاريخ.");
        if (score(u, "d_labels") == 0) r.steps.add("سجّل النتائج (الأعطال وأسبابها، الحالات) بشكل منتظم؛ بدونها لا يتعلم النموذج.");
        if (score(u, "d_access") >= 0 && score(u, "d_access") <= 1) r.steps.add("حدّد مالك البيانات واحصل على موافقة مكتوبة للوصول إليها.");
        if (score(u, "d_quality") >= 0 && score(u, "d_quality") <= 1) r.steps.add("افحص جودة عيّنة من البيانات قبل أي التزام.");
        if (score(u, "f_skills") == 1) r.steps.add("حدّد شريكاً خارجياً، مع شرط نقل المعرفة إلى الوحدة وملكية الشركة للبيانات والنموذج.");
        else if (score(u, "f_skills") == 2) r.steps.add("خطّط تدريباً قصيراً لفريق الوحدة على هذا النوع من الحلول.");
        if (r.complete && r.quadrant == QD_START) r.steps.add("ابدأ تجربة محدودة (Pilot) لـ 8 إلى 12 أسبوعاً على موقع أو معدّة واحدة، بمؤشر نجاح محدد مسبقاً.");
        if (r.complete && r.quadrant == QD_STRATEGIC) r.steps.add("ضعه في خطة السنة: مرحلة جاهزية البيانات أولاً، ثم التجربة.");
        if (r.complete && r.quadrant == QD_DEFER) r.steps.add("أرشِف الفكرة وراجعها بعد تحسّن البيانات أو تغيّر الأولويات.");
        if (r.riskLevel == 2) r.steps.add("أجرِ تقييم مخاطر رسمياً (مثل NIST AI RMF أو ISO/IEC 42001) قبل التجربة.");
        return r;
    }

    // ------------------------------------------------------------------ portfolio helpers

    public static int[] quadrantCounts(List<Model.UseCase> list) {
        int[] c = new int[5];
        for (Model.UseCase u : list) c[evaluate(u).quadrant]++;
        return c;
    }

    /** Share (0..1) of assessed cases whose data source answer is at most the given score. */
    public static double shareDataSourceAtMost(List<Model.UseCase> list, int maxScore) {
        int n = 0, k = 0;
        for (Model.UseCase u : list) {
            int s = score(u, "d_source");
            if (s < 0) continue;
            n++;
            if (s <= maxScore) k++;
        }
        return n == 0 ? 0 : (double) k / n;
    }

    public static double avgDim(List<Model.UseCase> list, int dim) {
        double s = 0;
        int n = 0;
        for (Model.UseCase u : list) {
            Result r = evaluate(u);
            if (r.answered[dim] == 0) continue;
            s += r.dims[dim];
            n++;
        }
        return n == 0 ? 0 : s / n;
    }

    public static boolean answeredAll(Map<String, Integer> a) {
        for (Q q : QUESTIONS) if (!a.containsKey(q.id)) return false;
        return true;
    }
}
