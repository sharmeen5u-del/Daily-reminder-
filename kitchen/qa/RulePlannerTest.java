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
   p.edit().putString("menu_0_0","MY CUSTOM PERSONAL MENU").putString("grocery_0","MY PERSONAL GROCERIES").putInt("rem_hour_0",9).commit();
   check(!PlanStore.activeSmart(c),"Existing install defaults to Personal Plan");
   check(PlanStore.meals(c,0,false)[0].equals("MY CUSTOM PERSONAL MENU"),"Existing edit read unchanged");
   check(PlanStore.save(c,couple)&&!PlanStore.activeSmart(c)&&PlanStore.viewSmart(c),"Smart plan saved as preview, Personal still followed");
   check(PlanStore.setView(c,false)&&!PlanStore.viewSmart(c)&&!PlanStore.activeSmart(c),"Personal preview changes only view");
   check(PlanStore.setView(c,true)&&PlanStore.viewSmart(c)&&!PlanStore.activeSmart(c),"Smart preview changes only view");
   check(PlanStore.saveReminderSettings(c,true,new int[]{11,17,20},new int[]{15,5,30},new boolean[]{false,true,false}),"Smart reminder settings saved independently");
   check(PlanStore.reminderHour(c,false,0)==9&&PlanStore.reminderEnabled(c,false,0),"Smart changes cannot change Personal time or enabled flag");
   check(PlanStore.reminderHour(c,true,0)==11&&PlanStore.reminderMinute(c,true,0)==15&&!PlanStore.reminderEnabled(c,true,0),"Smart time and enabled flag persisted");
   for(int i=0;i<3;i++)check(PlanStore.shouldDeliver(c,false,i)&&!PlanStore.shouldDeliver(c,true,i),"Only Personal alarms eligible during Smart preview");
   java.time.LocalDate anchor=java.time.LocalDate.parse(p.getString("smart_anchor_date",""));
   check(PlanStore.rowForDate(c,anchor,true)==0&&PlanStore.rowForDate(c,anchor.plusDays(27),true)==27&&PlanStore.rowForDate(c,anchor.plusDays(28),true)==0,"Smart calendar begins current week and cycles after 28 days");
   check(PlanStore.meals(c,0,false)[0].equals("MY CUSTOM PERSONAL MENU"),"Personal menu preserved");
   check(PlanStore.grocery(c,0,false).equals("MY PERSONAL GROCERIES"),"Personal shopping preserved");
   check(p.getInt("rem_hour_0",0)==9,"Reminder time preserved");
   p.edit().putString(PlanStore.menuKey(true,0,0),"SMART CUSTOM").commit();
   check(PlanStore.meals(c,0,true)[0].equals("SMART CUSTOM"),"Smart edit stored separately");
   PlanStore.setActive(c,false);check(!PlanStore.activeSmart(c)&&PlanStore.meals(c,0,false)[0].equals("MY CUSTOM PERSONAL MENU"),"Personal switch works");
   PlanStore.setActive(c,true);check(PlanStore.activeSmart(c)&&PlanStore.viewSmart(c)&&PlanStore.meals(c,0,true)[0].equals("SMART CUSTOM"),"Smart follow switch works");
   for(int i=0;i<3;i++)check(!PlanStore.shouldDeliver(c,false,i)&&PlanStore.shouldDeliver(c,true,i)==(i==1),"Only enabled followed Smart alarms eligible");
   PlanStore.setView(c,false);check(PlanStore.activeSmart(c)&&!PlanStore.viewSmart(c),"Personal preview does not change Smart follow");
   PlanStore.saveReminderSettings(c,false,new int[]{9,18,22},new int[]{0,0,0},new boolean[]{false,true,true});
   check(PlanStore.shouldDeliver(c,true,1)&&!PlanStore.shouldDeliver(c,false,1),"Inactive reminder edit cannot change Smart delivery");
   PlanStore.setActive(c,false);check(!PlanStore.shouldDeliver(c,false,0)&&PlanStore.shouldDeliver(c,false,1)&&!PlanStore.shouldDeliver(c,true,1),"Follow switch restores Personal-specific enabled flags");
   PlanStore.setActive(c,true);
   p.edit().remove(PlanStore.menuKey(true,0,0)).commit();
   check(PlanStore.meals(c,0,true)[0].equals(couple.menus[0][0]),"Smart reset returns to generated default");
   PlanStore.save(c,one);check(PlanStore.groups(c,true)==1&&PlanStore.activeSmart(c),"Single group saved without changing followed plan");
   check(PlanStore.meals(c,0,false)[0].equals("MY CUSTOM PERSONAL MENU")&&PlanStore.grocery(c,0,false).equals("MY PERSONAL GROCERIES"),"Regenerate never affects personal data");
   FakePrefs legacy=new FakePrefs();Context old=new Context(legacy,Files.readString(assets.resolve("menus.txt")),Files.readString(assets.resolve("groceries.txt")));
   legacy.edit().putBoolean("smart_ready_v1",true).putBoolean("smart_active_v1",true).putInt("rem_hour_0",11).putInt("rem_min_0",12).putBoolean("rem_enabled_0",false).putBoolean("rem_enabled_1",false).putBoolean("rem_enabled_2",false).putString("menu_0_0","OLD PERSONAL").putString("smart_base_menu_0_0","OLD SMART").commit();
   check(!PlanStore.activeSmart(old)&&!PlanStore.viewSmart(old),"Legacy test plan migration returns to Personal follow");
   for(int i=0;i<3;i++)check(PlanStore.reminderEnabled(old,false,i)&&!PlanStore.reminderEnabled(old,true,i),"Legacy shared OFF copied to Smart; Personal restored");
   check(PlanStore.reminderHour(old,true,0)==11&&PlanStore.reminderHour(old,false,0)==11&&PlanStore.reminderMinute(old,false,0)==12,"Legacy reminder times preserved");
   check(PlanStore.meals(old,0,false)[0].equals("OLD PERSONAL")&&PlanStore.meals(old,0,true)[0].equals("OLD SMART"),"Legacy menus unchanged");
   PlanStore.saveReminderSettings(old,false,new int[]{11,18,22},new int[]{12,0,0},new boolean[]{false,true,true});
   PlanStore.ensureState(old);check(!PlanStore.reminderEnabled(old,false,0),"Migration never resets saved preferences again");
   System.out.println("PASS: "+checks+" rule-based plan, grocery, diet/exclusion, strict failure, variety and preservation assertions; catalog="+catalog.size());
 }
}
