package org.aicompass.app.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Use-case proposal and its assessment. Pure Java. */
public final class Model {
    private Model() {}

    public static final String[] STATUS = {"مقترح جديد", "قيد التقييم", "مقبول للتجربة", "قيد التنفيذ", "مكتمل", "مؤجل", "مرفوض"};
    public static final int ST_NEW = 0, ST_REVIEW = 1, ST_PILOT = 2, ST_BUILD = 3, ST_DONE = 4, ST_DEFER = 5, ST_REJECT = 6;

    /** Upstream value chain + support functions. */
    public static final String[][] STAGES = {
            {"explore", "الاستكشاف والجيوفيزياء"},
            {"reservoir", "هندسة المكامن"},
            {"drilling", "الحفر واستصلاح الآبار"},
            {"production", "الإنتاج وتشغيل الآبار"},
            {"facilities", "المعالجة والمنشآت السطحية"},
            {"pipelines", "خطوط الأنابيب والنقل"},
            {"maintenance", "الصيانة والموثوقية"},
            {"hse", "الصحة والسلامة والبيئة"},
            {"cyber_it", "تقنية المعلومات والأمن السيبراني"},
            {"supply", "المخازن والمشتريات"},
            {"admin", "الإدارة والموارد البشرية"},
            {"finance", "المالية والعقود"},
    };

    public static final String[][] PATTERNS = {
            {"vision", "رؤية حاسوبية (صور وفيديو)"},
            {"documents", "قراءة وفهم الوثائق والنصوص"},
            {"forecast", "التنبؤ بالسلاسل الزمنية"},
            {"anomaly", "كشف الشذوذ والأعطال"},
            {"optimize", "التحسين والجدولة"},
            {"assistant", "مساعد لغوي (إجابة من الوثائق)"},
            {"classify", "تصنيف وتوقّع من البيانات الجدولية"},
            {"analytics", "تحليلات ولوحات مؤشرات (قد لا يحتاج AI)"},
            {"unknown", "لا أعرف بعد"},
    };

    public static String stageName(String id) {
        for (String[] s : STAGES) if (s[0].equals(id)) return s[1];
        return "غير محدد";
    }

    public static String patternName(String id) {
        for (String[] s : PATTERNS) if (s[0].equals(id)) return s[1];
        return "غير محدد";
    }

    public static final class UseCase {
        public String id = "";
        public String title = "", department = "", contact = "", stage = "production", pattern = "unknown";
        public String problem = "", currentProcess = "", benefit = "", dataDesc = "", notes = "", unitNotes = "";
        public int status = ST_NEW;
        /** Answers: question id -> option index (absent = unanswered). */
        public final Map<String, Integer> answers = new LinkedHashMap<String, Integer>();
        public long created, updated;
        public String origin = "local"; // local | imported
    }
}
