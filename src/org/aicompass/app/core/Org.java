package org.aicompass.app.core;

import java.util.ArrayList;
import java.util.List;

/** Built-in organizational structure (Missan Oil Company, from the chart provided; may be outdated) and stage suggestions. */
public final class Org {
    private Org() {}

    public static final String DIRECTOR = "مكتب المدير العام";

    /** {division, section, section, ...} */
    public static final String[][] MISSAN = {
        {DIRECTOR, "قسم البحوث", "قسم الفحص الهندسي", "قسم جولات التراخيص", "قسم الرقابة والتدقيق الداخلي", "قسم التدريب والتطوير", "القسم القانوني", "القسم التجاري"},
        {"هيئة تشغيل حقول ميسان", "قسم المكامن والجيولوجيا", "قسم تنسيق العمليات", "القسم الإداري", "قسم الصيانة", "قسم تشييد المنشآت", "قسم الإصلاح",
                "قسم الدعم اللوجستي", "قسم المعالجة والخزن", "قسم عمليات الإنتاج", "قسم توليد الطاقة الكهربائية", "قسم HSE", "قسم العقود والمشتريات",
                "القسم المالي", "قسم الحفر السطحية"},
        {"هيئة الحلفاية", "قسم المنشآت السطحية", "قسم الجيولوجيا والمكامن", "القسم الإداري والمالي", "قسم الدعم اللوجستي", "قسم الحفر والاستصلاح"},
        {"هيئة الإنتاج", "قسم إنتاج النفط", "قسم الخزن والتصريف", "قسم الصيانة والإدامة والمعدات"},
        {"مكتب معاون المدير الأول", "قسم إدارة الجودة", "قسم حماية المنشآت النفطية"},
        {"مكتب معاون المدير الثاني", "قسم الغاز", "قسم العدادات والقياسات"},
        {"هيئة الحقول", "قسم هندسة الحفر", "قسم هندسة النفط", "قسم العمليات الفنية", "قسم المكامن وتطوير الحقول", "قسم الجيولوجيا"},
        {"هيئة النقليات", "قسم الإحصاء والمتابعة", "قسم الآليات الثقيلة", "قسم الآليات الخفيفة"},
        {"هيئة المشاريع", "قسم التصاميم", "قسم الهندسة المدنية", "قسم الجهد الهندسي", "قسم إدارة المشاريع", "قسم التشييد"},
        {"الهيئة الهندسية", "قسم السيطرة والنظم", "قسم الخدمات الهندسية", "قسم الهندسة الميكانيكية", "قسم الهندسة الكهربائية"},
        {"هيئة التخطيط والمتابعة", "قسم المتابعة والإحصاء", "قسم التخطيط", "قسم الحاسبة وتقنية المعلومات", "وحدة الذكاء الاصطناعي والبحث والتطوير"},
        {"هيئة الصحة والسلامة والبيئة", "قسم السلامة والإطفاء", "قسم البيئة"},
        {"هيئة المواد", "قسم المخازن", "قسم الإخراج والاستلام", "قسم السيطرة المخزنية"},
        {"الهيئة الإدارية", "قسم الخدمات", "قسم الموارد البشرية"},
        {"الهيئة المالية", "قسم السيطرة النقدية", "قسم حسابات الخطة", "قسم حسابات الأفراد", "قسم التكاليف والميزانية", "قسم الحسابات العامة"},
    };

    /** Display label stored in the use case: "قسم الصيانة · هيئة تشغيل حقول ميسان". */
    public static String label(String division, String section) {
        if (section == null || section.isEmpty()) return division;
        return section + " · " + division;
    }

    public static List<String[]> flat() {
        List<String[]> out = new ArrayList<String[]>();
        for (String[] d : MISSAN) for (int i = 1; i < d.length; i++) out.add(new String[]{d[0], d[i]});
        return out;
    }

    /** Suggests a value-chain stage from a department name (keyword based). Returns null if no clear match. */
    public static String suggestStage(String dept) {
        if (dept == null) return null;
        String s = dept;
        String[][] map = {
            {"حفر", "drilling"}, {"استصلاح", "drilling"}, {"اصلاح", "drilling"}, {"إصلاح", "drilling"},
            {"مكامن", "reservoir"}, {"جيولوجيا", "reservoir"}, {"تراخيص", "explore"}, {"البحوث", "reservoir"},
            {"صيانة", "maintenance"}, {"فحص الهندسي", "maintenance"}, {"الهندسة الميكانيكية", "maintenance"}, {"الهندسة الكهربائية", "maintenance"},
            {"HSE", "hse"}, {"سلامة", "hse"}, {"البيئة", "hse"}, {"حماية المنشآت", "hse"},
            {"حاسبة", "cyber_it"}, {"تقنية المعلومات", "cyber_it"}, {"الذكاء الاصطناعي", "cyber_it"}, {"السيطرة والنظم", "facilities"},
            {"مخازن", "supply"}, {"المواد", "supply"}, {"مشتريات", "supply"}, {"الإخراج والاستلام", "supply"}, {"السيطرة المخزنية", "supply"},
            {"لوجستي", "supply"}, {"نقليات", "supply"}, {"الآليات", "supply"},
            {"مالي", "finance"}, {"حسابات", "finance"}, {"التكاليف", "finance"}, {"النقدية", "finance"}, {"العقود", "finance"}, {"التجاري", "finance"},
            {"خزن", "facilities"}, {"معالجة", "facilities"}, {"منشآت", "facilities"}, {"تشييد", "facilities"}, {"المشاريع", "facilities"},
            {"التصاميم", "facilities"}, {"المدنية", "facilities"}, {"الجهد الهندسي", "facilities"}, {"الغاز", "facilities"},
            {"توليد الطاقة", "facilities"}, {"الخدمات الهندسية", "facilities"},
            {"إنتاج", "production"}, {"الانتاج", "production"}, {"هندسة النفط", "production"}, {"العدادات", "production"},
            {"العمليات", "production"}, {"تصريف", "pipelines"},
            {"الموارد البشرية", "admin"}, {"الإداري", "admin"}, {"الادارية", "admin"}, {"الإدارية", "admin"}, {"الخدمات", "admin"},
            {"التدريب", "admin"}, {"القانوني", "admin"}, {"الجودة", "admin"}, {"الرقابة", "admin"}, {"التخطيط", "admin"}, {"المتابعة", "admin"},
            {"الإحصاء", "admin"},
        };
        // Prefer the section part (before " · ")
        String section = s.contains(" · ") ? s.substring(0, s.indexOf(" · ")) : s;
        for (String[] m : map) if (section.contains(m[0])) return m[1];
        for (String[] m : map) if (s.contains(m[0])) return m[1];
        return null;
    }
}
