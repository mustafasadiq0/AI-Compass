import org.aicompass.app.core.Assess;
import org.aicompass.app.core.Model;
import org.aicompass.app.core.Templates;
import java.util.ArrayList;
import java.util.List;

public class AssessTest {
    static int pass = 0, fail = 0;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static Model.UseCase uc(Object... kv) {
        Model.UseCase u = new Model.UseCase();
        for (int i = 0; i < kv.length; i += 2) u.answers.put((String) kv[i], (Integer) kv[i + 1]);
        return u;
    }

    static boolean hasFlag(Assess.Result r, String s) { for (String f : r.flags) if (f.contains(s)) return true; return false; }
    static boolean hasStep(Assess.Result r, String s) { for (String f : r.steps) if (f.contains(s)) return true; return false; }

    public static void main(String[] a) {
        // Ideal ESP case: high impact, historian data, mature, low risk -> START
        Model.UseCase esp = uc("i_area", 1, "i_size", 3, "i_freq", 4, "i_users", 2,
                "d_source", 4, "d_history", 3, "d_quality", 3, "d_labels", 1, "d_access", 2,
                "f_maturity", 2, "f_integration", 1, "f_compute", 1, "f_skills", 1, "f_simple", 0,
                "r_sensitivity", 1, "r_error", 2, "r_autonomy", 1, "r_hosting", 0, "r_people", 0);
        Assess.Result r = Assess.evaluate(esp);
        check("esp complete", r.complete);
        check("esp start", r.quadrant == Assess.QD_START);
        check("esp risk low", r.riskLevel == 0);
        check("esp pilot step", hasStep(r, "تجربة محدودة"));
        check("esp priority > 60", r.priority > 60);

        // High impact, paper data -> STRATEGIC + digitize step + no-data? (paper != none)
        Model.UseCase paper = uc("i_area", 0, "i_size", 4, "i_freq", 3, "i_users", 3,
                "d_source", 1, "d_history", 0, "d_quality", 0, "d_labels", 0, "d_access", 1,
                "f_maturity", 1, "f_integration", 0, "f_compute", 1, "f_skills", 2,
                "r_sensitivity", 1, "r_error", 1, "r_autonomy", 1, "r_hosting", 0, "r_people", 0);
        r = Assess.evaluate(paper);
        check("paper strategic", r.quadrant == Assess.QD_STRATEGIC);
        check("paper digitize", hasStep(r, "رقمنة"));
        check("paper labels step", hasStep(r, "سجّل النتائج"));
        check("paper partner step", hasStep(r, "شريكاً خارجياً"));

        // Low impact, easy -> EASY
        Model.UseCase easy = uc("i_area", 4, "i_size", 1, "i_freq", 1, "i_users", 0,
                "d_source", 3, "d_history", 3, "d_quality", 3, "d_labels", 2, "d_access", 3,
                "f_maturity", 2, "f_integration", 0, "f_compute", 0, "f_skills", 0,
                "r_sensitivity", 0, "r_error", 0, "r_autonomy", 0, "r_hosting", 0, "r_people", 0);
        r = Assess.evaluate(easy);
        check("easy quadrant", r.quadrant == Assess.QD_EASY);

        // Low everything -> DEFER, no data flag
        Model.UseCase weak = uc("i_area", 5, "i_size", 0, "i_freq", 0, "i_users", 0,
                "d_source", 0, "d_history", 0, "d_quality", 0, "d_labels", 0, "d_access", 0,
                "f_maturity", 0, "f_integration", 3, "f_compute", 3, "f_skills", 2,
                "r_sensitivity", 0, "r_error", 0, "r_autonomy", 0, "r_hosting", 0, "r_people", 0);
        r = Assess.evaluate(weak);
        check("weak defer", r.quadrant == Assess.QD_DEFER);
        check("no data flag", hasFlag(r, "لا توجد بيانات"));
        check("ot flag", hasFlag(r, "التحكم الصناعي"));

        // Gates
        Model.UseCase auto = uc("r_autonomy", 2, "r_error", 4); // executes after approval + life risk
        check("auto+danger flag", hasFlag(Assess.evaluate(auto), "الإنسان في حلقة"));
        check("auto+danger not control gate", !hasFlag(Assess.evaluate(auto), "تحكم آلي بالمعدات"));
        check("advice-only no flag", Assess.evaluate(uc("r_autonomy", 1, "r_error", 4)).flags.isEmpty());
        Model.UseCase ctl = new Model.UseCase(); ctl.answers.put("r_autonomy", 3);
        // option index 3 = "يتحكم بالمعدات تلقائياً" -> score 4
        check("control gate", hasFlag(Assess.evaluate(ctl), "تحكم آلي بالمعدات"));
        check("secret cloud gate", hasFlag(Assess.evaluate(uc("r_sensitivity", 3, "r_hosting", 2)), "غير مقبول"));
        check("confidential cloud warn", hasFlag(Assess.evaluate(uc("r_sensitivity", 2, "r_hosting", 2)), "سحابة خارجية"));
        check("people monitoring", hasFlag(Assess.evaluate(uc("r_people", 2)), "مراقبة الأشخاص"));
        check("simple flag", hasFlag(Assess.evaluate(uc("f_simple", 2)), "قد لا يحتاج"));

        // Incomplete
        Assess.Result inc = Assess.evaluate(uc("i_area", 0, "i_size", 4));
        check("incomplete", !inc.complete && inc.quadrant == Assess.QD_INCOMPLETE);
        check("incomplete step", hasStep(inc, "أكمل"));
        check("completion pct", inc.completion > 0 && inc.completion < 30);

        // Risk reduces priority
        Model.UseCase risky = uc("i_area", 1, "i_size", 3, "i_freq", 4, "i_users", 2,
                "d_source", 4, "d_history", 3, "d_quality", 3, "d_labels", 1, "d_access", 2,
                "f_maturity", 2, "f_integration", 1, "f_compute", 1, "f_skills", 1,
                "r_sensitivity", 3, "r_error", 4, "r_autonomy", 3, "r_hosting", 2, "r_people", 2);
        Assess.Result rr = Assess.evaluate(risky);
        check("risky high", rr.riskLevel == 2);
        check("risk lowers priority", rr.priority < Assess.evaluate(esp).priority - 15);
        check("risk framework step", hasStep(rr, "NIST"));

        // Bounds: all max / all min stay within 0..100
        Model.UseCase max = new Model.UseCase(), min = new Model.UseCase();
        for (Assess.Q q : Assess.QUESTIONS) {
            int best = 0, worst = 0;
            for (int i = 0; i < q.scores.length; i++) { if (q.scores[i] > q.scores[best]) best = i; if (q.scores[i] < q.scores[worst]) worst = i; }
            max.answers.put(q.id, best); min.answers.put(q.id, worst);
        }
        Assess.Result mx = Assess.evaluate(max), mn = Assess.evaluate(min);
        check("max dims 100", Math.abs(mx.dims[0] - 100) < 1e-9 && Math.abs(mx.dims[1] - 100) < 1e-9);
        check("min dims 0", mn.dims[0] >= 0 && mn.dims[2] >= 0 && mn.priority >= 0);
        check("priority <= 100", mx.priority <= 100);

        // Templates valid
        boolean tOk = Templates.ALL.length >= 12;
        for (String[] t : Templates.ALL) if (Model.stageName(t[0]).equals("غير محدد") || Model.patternName(t[1]).equals("غير محدد")) tOk = false;
        check("templates valid", tOk);

        // Portfolio helpers
        List<Model.UseCase> l = new ArrayList<Model.UseCase>();
        l.add(esp); l.add(paper); l.add(easy); l.add(weak);
        int[] qc = Assess.quadrantCounts(l);
        check("quadrant counts", qc[0] == 1 && qc[1] == 1 && qc[2] == 1 && qc[3] == 1);
        check("paper-or-less share", Math.abs(Assess.shareDataSourceAtMost(l, 1) - 0.5) < 1e-9);

        System.out.println("assess tests pass=" + pass + " fail=" + fail);
        System.exit(fail == 0 ? 0 : 1);
    }
}
