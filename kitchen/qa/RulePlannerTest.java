package com.sharmin.ajkiranna;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import android.content.*;

public final class RulePlannerTest{
 static int checks=0;
 static void check(boolean c,String message){checks++;if(!c)throw new AssertionError(message);}
 static RulePlanner.Preference pref(String name,int diet,int style,int staple,int budget,int time,int exclude,String custom){
   return new RulePlanner.Preference(name,diet,style,staple,budget,time,exclude,custom);
 }
 static void validate(RulePlanner.Result r){
   for(int row=0;row<28;row++)for(int meal=0;meal<3;meal++)for(int group=0;group<r.preferences.length;group++){
     int j=meal*2+group;RulePlanner.Pick p=r.picks[row][j];
     check(p!=null&&!r.menus[row][j].isEmpty(),"All meals filled");
     check(RulePlanner.allowed(p,r.preferences[group]),"Every selected dish respects all active restrictions");
     check(p.dish.meal.equals(meal==0?"B":"M"),"Correct meal category");
     Set<String> groceries=new HashSet<>(Arrays.asList(r.groceries[row/7].split(", ")));
     check(groceries.containsAll(p.ingredients),"Weekly grocery list includes selected ingredients");
   }
   if(r.preferences.length==1)for(String[] row:r.menus)check(row[1].isEmpty()&&row[3].isEmpty()&&row[5].isEmpty(),"Single group has no second plate");
 }
 static final class FakePrefs implements SharedPreferences{
   final Map<String,Object> map=new HashMap<>();
   public boolean getBoolean(String k,boolean d){return map.containsKey(k)?(Boolean)map.get(k):d;}
   public int getInt(String k,int d){return map.containsKey(k)?(Integer)map.get(k):d;}
   public String getString(String k,String d){return map.containsKey(k)?(String)map.get(k):d;}
   public Editor edit(){return new Editor(){
     final Map<String,Object> patch=new HashMap<>();final Set<String> remove=new HashSet<>();
     public Editor putBoolean(String k,boolean v){patch.put(k,v);return this;}
     public Editor putInt(String k,int v){patch.put(k,v);return this;}
     public Editor putString(String k,String v){patch.put(k,v);return this;}
     public Editor remove(String k){remove.add(k);return this;}
     public boolean commit(){for(String k:remove)map.remove(k);map.putAll(patch);return true;}
   };}
 }
 public static void main(String[] args)throws Exception{
   Path assets=Path.of(args[0]);List<RulePlanner.Dish> catalog=RulePlanner.read(Files.newBufferedReader(assets.resolve("dishes.txt")));
   check(catalog.size()>=110,"Catalog has at least 110 authored meal records");
   RulePlanner.Preference me=pref("Me",0,0,0,2,40,(1<<9)|(1<<10),"পেঁয়াজ");
   RulePlanner.Preference husband=pref("Husband",0,1,0,3,60,0,"");
   RulePlanner.Result couple=RulePlanner.generate(catalog,new RulePlanner.Preference[]{me,husband},42);
   validate(couple);
   check(Arrays.deepEquals(couple.menus,RulePlanner.generate(catalog,new RulePlanner.Preference[]{me,husband},42).menus),"Deterministic result");
   Set<String> unique=new HashSet<>();for(String[] row:couple.menus)unique.addAll(Arrays.asList(row));
   check(unique.size()>70,"Variety of generated menu");
   RulePlanner.Preference vegan=pref("Family",3,0,1,2,40,(1<<6)|(1<<7)|(1<<5),"গম,টমেটো");
   RulePlanner.Result one=RulePlanner.generate(catalog,new RulePlanner.Preference[]{vegan},5);validate(one);
   for(String[] row:one.menus)for(int i=0;i<6;i+=2){
     check(!row[i].contains("ডিম")&&!row[i].contains("দুধ")&&!row[i].contains("মাছ")&&!row[i].contains("মুরগি"),"Plant-only plan title has no animal products");
   }
   RulePlanner.Preference fishFree=pref("No fish",0,1,0,3,60,(1<<3)|(1<<4)|(1<<1),"wheat");
   validate(RulePlanner.generate(catalog,new RulePlanner.Preference[]{fishFree},6));
   // Strict constraints fail rather than silently permitting excluded ingredients.
   try{RulePlanner.generate(catalog,new RulePlanner.Preference[]{pref("Impossible",3,0,2,1,20,1<<2,"")},7);throw new AssertionError("Impossible plan should fail");}
   catch(IllegalArgumentException expected){checks++;}
   try{RulePlanner.generate(catalog,new RulePlanner.Preference[]{pref("Unknown",0,1,0,3,60,0,"unknown123")},7);throw new AssertionError("Unknown ingredient should be reported");}
   catch(IllegalArgumentException expected){checks++;}
   FakePrefs p=new FakePrefs();Context c=new Context(p,Files.readString(assets.resolve("menus.txt")),Files.readString(assets.resolve("groceries.txt")));
   p.edit().putString("menu_0_0","MY CUSTOM PERSONAL MENU").putString("grocery_0","MY PERSONAL GROCERIES").putInt("rem_hour_0",9).putInt("rem_min_0",45)
    .putBoolean("rem_enabled_1",false).putBoolean("smart_ready_v1",true).putBoolean("plan_follow_smart_v2",true).putBoolean("plan_view_smart_v2",true)
    .putString("smart_base_menu_0_0","TEST ONLY").putString("smart_grocery_0","TEST ONLY GROCERIES").putInt("smart_rem_hour_0",12).putBoolean("smart_rem_enabled_0",false)
    .putString("last_reminder_date","2027-01-01").commit();
   PlanStore.ensureState(c);
   check(!PlanStore.generated(c)&&PlanStore.groups(c)==2,"Single plan starts with existing Personal data");
   check(PlanStore.meals(c,0)[0].equals("MY CUSTOM PERSONAL MENU"),"Personal edit unchanged on upgrade even if Smart was followed");
   check(PlanStore.grocery(c,0).equals("MY PERSONAL GROCERIES"),"Personal shopping unchanged");
   check(PlanStore.reminderHour(c,0)==9&&PlanStore.reminderMinute(c,0)==45&&PlanStore.reminderEnabled(c,0)&&!PlanStore.reminderEnabled(c,1),"Personal reminder settings preserved and Smart toggles ignored");
   check(PlanStore.shouldDeliver(c,0)&&!PlanStore.shouldDeliver(c,1)&&!PlanStore.shouldDeliver(c,-1),"Only enabled single-plan slots eligible");
   check(p.getBoolean(PlanStore.CLEAR_STALE,false)&&p.getString("last_reminder_date",null)==null,"Old alert snapshot invalidated");
   check(PlanStore.rowForDate(c,java.time.LocalDate.now())==MenuDates.row(java.time.LocalDate.now()),"Original calendar retained");
   check(!p.map.containsKey("plan_follow_smart_v2")&&!p.map.containsKey("plan_view_smart_v2"),"Obsolete plan selection removed");
   check(PlanStore.meals(c,0)[0].equals("MY CUSTOM PERSONAL MENU"),"Generating without confirmed save never changes menu");
   check(PlanStore.save(c,couple)&&PlanStore.generated(c),"Confirmed generation replaces the one active menu");
   java.time.LocalDate anchor=java.time.LocalDate.parse(p.getString("personal_anchor_date",""));
   check(PlanStore.rowForDate(c,anchor)==0&&PlanStore.rowForDate(c,anchor.plusDays(27))==27&&PlanStore.rowForDate(c,anchor.plusDays(28))==0,"Generated calendar cycles every 28 days");
   check(Arrays.equals(PlanStore.meals(c,0),couple.menus[0])&&PlanStore.grocery(c,0).equals(couple.groceries[0]),"Generated meals and groceries are the sole current plan");
   check(PlanStore.label(c,0).equals("Me")&&PlanStore.label(c,1).equals("Husband"),"Generated labels preserved");
   check(PlanStore.reminderHour(c,0)==9&&PlanStore.reminderMinute(c,0)==45&&!PlanStore.reminderEnabled(c,1),"Generation never changes reminder settings");
   p.edit().putString(PlanStore.menuKey(0,0),"EDIT GENERATED").commit();
   check(PlanStore.meals(c,0)[0].equals("EDIT GENERATED"),"Generated menu is editable");
   p.edit().remove(PlanStore.menuKey(0,0)).commit();
   check(PlanStore.meals(c,0)[0].equals(couple.menus[0][0]),"Reset returns generated default");
   check(PlanStore.save(c,one)&&PlanStore.groups(c)==1&&PlanStore.meals(c,0)[1].isEmpty(),"One group generation supported");
   check(PlanStore.saveReminderSettings(c,new int[]{10,18,22},new int[]{0,30,0},new boolean[]{true,false,true}),"Shared single-plan reminder settings save");
   PlanStore.ensureState(c);check(PlanStore.reminderMinute(c,1)==30&&!PlanStore.shouldDeliver(c,1),"Migration does not run twice");
   FakePrefs clean=new FakePrefs();Context fresh=new Context(clean,Files.readString(assets.resolve("menus.txt")),Files.readString(assets.resolve("groceries.txt")));
   PlanStore.ensureState(fresh);check(PlanStore.groups(fresh)==2&&PlanStore.reminderHour(fresh,0)==10&&PlanStore.shouldDeliver(fresh,0),"New installation uses default menu and alarms");
   check(catalog.size()>=128,"Expanded database retained");
   for(int row=0;row<28;row++){
     String[] current=PlanStore.meals(fresh,row);
     check(current[3].equals(PlanStore.meals(fresh,(row+27)%28)[5]),"Default Husband lunch equals previous dinner including wraparound");
     check(current[5].startsWith("ভাত + ")&&!current[5].contains("রুটি"),"Every default Husband dinner has rice, not roti");
   }
   check(!PlanStore.linkedLunch(fresh,0)&&PlanStore.linkedLunch(fresh,1),"Only Husband linked by default");
   String originalMe=PlanStore.meals(fresh,0)[2];
   clean.edit().putString(PlanStore.menuKey(27,5),"ভাত + CUSTOM DINNER").commit();
   check(PlanStore.meals(fresh,0)[3].equals("ভাত + CUSTOM DINNER")&&PlanStore.meals(fresh,0)[2].equals(originalMe),"Dinner edit updates following lunch only");
   RulePlanner.Preference carry=new RulePlanner.Preference("Husband",0,1,1,3,60,0,"",true);
   RulePlanner.Result linked=RulePlanner.generate(catalog,new RulePlanner.Preference[]{me,carry},99);
   validate(linked);
   Set<String> proteins=new HashSet<>();
   for(int row=0;row<28;row++){
     check(linked.menus[row][3].equals(linked.menus[(row+27)%28][5]),"Generated lunch matches previous dinner");
     check(linked.menus[row][5].startsWith("ভাত + "),"Generated rice-only husband dinner");
     proteins.add(linked.picks[row][5].dish.protein);
   }
   check(proteins.size()>=4,"Generated dinner protein variety");
   check(PlanStore.save(fresh,linked)&&PlanStore.linkedLunch(fresh,1),"Generated carryover saved to current plan");
   clean.edit().putString(PlanStore.menuKey(6,5),"ভাত + EDITED WEEK BOUNDARY").commit();
   check(PlanStore.meals(fresh,7)[3].equals("ভাত + EDITED WEEK BOUNDARY"),"Generated edits propagate across weeks");
   PlanStore.ensureCarryState(fresh);check(PlanStore.reminderHour(fresh,0)==10,"Carry upgrade retains reminder times");
   FakePrefs upgrade=new FakePrefs();Context upgraded=new Context(upgrade,Files.readString(assets.resolve("menus.txt")),Files.readString(assets.resolve("groceries.txt")));
   upgrade.edit().putString("menu_5_5","রুটি + মুরগির ঝোল").putString("menu_5_4","MY DINNER").commit();
   PlanStore.ensureCarryState(upgraded);
   check(PlanStore.meals(upgraded,5)[5].equals("ভাত + মুরগির ঝোল")&&PlanStore.meals(upgraded,6)[3].equals("ভাত + মুরগির ঝোল"),"Existing Husband roti edit migrated to rice and linked lunch");
   check(PlanStore.meals(upgraded,5)[4].equals("MY DINNER"),"Me edits untouched on migration");
   System.out.println("PASS: "+checks+" rule-based plan, grocery, diet/exclusion, strict failure, variety and preservation assertions; catalog="+catalog.size());
 }
}
