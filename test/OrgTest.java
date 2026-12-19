import org.aicompass.app.core.Org;
public class OrgTest { public static void main(String[] a){
  int f=0; int n=Org.flat().size();
  String[][] c={{"قسم هندسة الحفر · هيئة الحقول","drilling"},{"قسم المكامن والجيولوجيا · هيئة تشغيل حقول ميسان","reservoir"},{"قسم HSE · هيئة تشغيل حقول ميسان","hse"},
   {"قسم الحاسبة وتقنية المعلومات · هيئة التخطيط والمتابعة","cyber_it"},{"قسم إنتاج النفط · هيئة الإنتاج","production"},{"قسم الصيانة · هيئة تشغيل حقول ميسان","maintenance"},
   {"قسم المخازن · هيئة المواد","supply"},{"قسم التكاليف والميزانية · الهيئة المالية","finance"},{"قسم الموارد البشرية · الهيئة الإدارية","admin"},
   {"قسم الخزن والتصريف · هيئة الإنتاج","facilities"},{"قسم المعالجة والخزن · هيئة تشغيل حقول ميسان","facilities"},{"قسم الغاز · مكتب معاون المدير الثاني","facilities"},
   {"قسم العدادات والقياسات · مكتب معاون المدير الثاني","production"},{"قسم البيئة · هيئة الصحة والسلامة والبيئة","hse"}};
  for(String[] x:c){String s=Org.suggestStage(x[0]); if(!x[1].equals(s)){f++;System.out.println("FAIL "+x[0]+" -> "+s);}}
  int miss=0; for(String[] d:Org.flat()) if(Org.suggestStage(Org.label(d[0],d[1]))==null){miss++;System.out.println("NO STAGE: "+d[1]);}
  System.out.println("org sections="+n+" stage fails="+f+" unmapped="+miss); System.exit(f==0?0:1);}}
