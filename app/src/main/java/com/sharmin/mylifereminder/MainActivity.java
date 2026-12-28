package com.sharmin.mylifereminder;
import android.app.*;import android.content.*;import android.database.*;import android.database.sqlite.*;import android.os.*;import android.provider.Settings;import android.graphics.Color;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import java.text.*;import java.util.*;
public class MainActivity extends Activity{
 LinearLayout root,list; Db db; boolean showAll=false; int teal=Color.rgb(36,135,120);
 @Override protected void onResume(){super.onResume();if(db!=null){Scheduler.restore(this);}}\n public void onCreate(Bundle b){super.onCreate(b); db=new Db(this);db.seedRoutine(this);AlarmService.createChannels(this); if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(true);getWindow().setStatusBarColor(0xFFF8F8FF);getWindow().setNavigationBarColor(0xFFF8F8FF);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},11);showHome();}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(8,10,8,10);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 GradientDrawable rounded(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(30);return d;}
 void add(LinearLayout x,View v){x.addView(v,new LinearLayout.LayoutParams(-1,-2));}

 int ink=0xFF24314F,muted=0xFF6B7694;
 GradientDrawable gradient(int a,int b,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(radius);return d;}
 void gap(LinearLayout l,int dp){View space=new View(this);l.addView(space,new LinearLayout.LayoutParams(1,dp));}
 void showHome(){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(22,34,22,40);root.setBackgroundColor(0xFFF8F8FE);scroll.addView(root);setContentView(scroll);
 LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setPadding(24,24,24,24);hero.setBackground(gradient(0xFF6555D5,0xFF278CD1,34));add(root,hero);
 add(hero,text("MY LIFE  ✦  REMINDER",14,0xFFDEF4FF,true));add(hero,text("Make every day count",27,Color.WHITE,true));
 add(hero,text(new SimpleDateFormat("EEEE, dd MMMM",Locale.getDefault()).format(new Date()),17,0xFFEAF0FF,false));
 List<Reminder> all=db.all();int today=0;for(Reminder a:all){Calendar date=Calendar.getInstance();date.setTimeInMillis(a.nextAt);Calendar now=Calendar.getInstance();if(a.active&&date.get(Calendar.YEAR)==now.get(Calendar.YEAR)&&date.get(Calendar.DAY_OF_YEAR)==now.get(Calendar.DAY_OF_YEAR))today++;}
 add(hero,text("TODAY  •  "+today+" upcoming      TOTAL  •  "+all.size(),16,Color.WHITE,true));
 gap(root,18);
 Button create=new Button(this);create.setText("＋  Create a new reminder");create.setTextSize(18);create.setAllCaps(false);create.setTextColor(Color.WHITE);create.setBackground(gradient(0xFF19A98D,0xFF12B3BC,26));add(root,create);create.setOnClickListener(v->form(null));
 gap(root,13);
 LinearLayout categorySection=new LinearLayout(this);categorySection.setOrientation(LinearLayout.VERTICAL);add(root,categorySection);
 String[] labs={"Health","Work","Personal","Study"};int[] cols={0xFFE1F8EC,0xFFE7F0FE,0xFFFFEEDA,0xFFEEE8FB};String[] syms={"✦ ","▣ ","☀ ","☾ "};
 for(int rowN=0;rowN<2;rowN++){LinearLayout catRow=new LinearLayout(this);catRow.setOrientation(LinearLayout.HORIZONTAL);categorySection.addView(catRow,new LinearLayout.LayoutParams(-1,-2));for(int colN=0;colN<2;colN++){final int index=rowN*2+colN;TextView chip=text(syms[index]+labs[index],16,ink,true);chip.setGravity(Gravity.CENTER);chip.setMinHeight((int)(55*getResources().getDisplayMetrics().density));chip.setPadding(8,12,8,12);chip.setBackground(rounded(cols[index]));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.rightMargin=colN==0?10:0;cp.bottomMargin=10;catRow.addView(chip,cp);chip.setOnClickListener(v->formWithCategory(labs[index]));}}
 gap(root,20);
 add(root,text("UPCOMING REMINDERS",18,ink,true));add(root,text("Keep your plans in one beautiful place.",14,muted,false));
 list=new LinearLayout(this);list.setOrientation(1);add(root,list);refresh();
 LinearLayout tools=new LinearLayout(this);tools.setOrientation(LinearLayout.HORIZONTAL);add(root,tools);Button cal=new Button(this);cal.setText("Calendar");cal.setAllCaps(false);tools.addView(cal,new LinearLayout.LayoutParams(0,(int)(56*getResources().getDisplayMetrics().density),1));cal.setOnClickListener(v->calendar());Button hist=new Button(this);hist.setText("History");hist.setAllCaps(false);tools.addView(hist,new LinearLayout.LayoutParams(0,(int)(56*getResources().getDisplayMetrics().density),1));hist.setOnClickListener(v->history());
 gap(root,14);
 Button perms=new Button(this);perms.setText("⚙  Notification & lock-screen setup");perms.setTextColor(ink);perms.setAllCaps(false);perms.setBackground(rounded(0xFFECEAFF));add(root,perms);perms.setOnClickListener(v->permissions());
 Button test=new Button(this);test.setText("Test lock screen in 45 seconds");test.setAllCaps(false);add(root,test);test.setOnClickListener(v->testReminder());
 Button preview=new Button(this);preview.setText("Preview colorful reminder screen");preview.setAllCaps(false);add(root,preview);preview.setOnClickListener(v->{List<Reminder> rows=db.all();if(rows.isEmpty()){form(null);return;}Intent i=new Intent(this,AlarmActivity.class);i.putExtra("id",rows.get(0).id);startActivity(i);});
 }
 void formWithCategory(String category){Reminder r=new Reminder();r.category=category;form(r);}

 void calendar(){Calendar when=Calendar.getInstance();new DatePickerDialog(this,(picker,y,m,d)->{Calendar day=Calendar.getInstance();day.set(y,m,d,0,0,0);day.set(Calendar.MILLISECOND,0);long start=day.getTimeInMillis();long end=start+86400000L;StringBuilder msg=new StringBuilder();for(Reminder r:db.all()){if(r.nextAt>=start&&r.nextAt<end){msg.append(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(new Date(r.nextAt))).append(" • ").append(r.title).append("\\n\\n");}}
 new AlertDialog.Builder(this).setTitle(new SimpleDateFormat("EEE, dd MMM yyyy",Locale.getDefault()).format(day.getTime())).setMessage(msg.length()==0?"No upcoming reminders for this date.":msg.toString()).setPositiveButton("Close",null).show();
 },when.get(Calendar.YEAR),when.get(Calendar.MONTH),when.get(Calendar.DAY_OF_MONTH)).show();}
 void history(){StringBuilder m=new StringBuilder();for(Reminder r:db.all())if(!r.active){m.append("✓  ").append(r.title).append("  •  ").append(new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(r.nextAt))).append("\\n\\n");}
 new AlertDialog.Builder(this).setTitle("Past one-time reminders").setMessage(m.length()==0?"No history yet.":m.toString()).setPositiveButton("Close",null).show();}
 void testReminder(){Reminder r=new Reminder();r.title="Lock screen test";r.details="Screen should wake and show your colorful reminder.\\nPhone default notification sound should play once.";r.category="Personal";r.repeat="once";r.sound=true;r.fullScreen=true;r.vibration=true;r.nextAt=System.currentTimeMillis()+45000L;r.id=db.save(r);if(Scheduler.schedule(this,r)){new AlertDialog.Builder(this).setTitle("Test scheduled").setMessage("Lock your phone now. This test reminder is scheduled in 45 seconds. If no full-screen screen appears, check the permission status.").setPositiveButton("OK",null).show();}else{openExactAccess();}}
 void refresh(){list.removeAllViews();List<Reminder> all=db.all();int shown=0;if(all.isEmpty()){TextView empty=text("No reminders yet. Tap Create to add your first one.",17,muted,false);empty.setPadding(20,42,20,42);empty.setBackground(rounded(0xFFFFFFFF));add(list,empty);}for(Reminder r:all){if(!showAll&&shown>=5)break;shown++;LinearLayout card=new LinearLayout(this);card.setPadding(18,14,18,16);card.setOrientation(1);int shade=r.category.equals("Health")?0xFFE1F8EC:r.category.equals("Work")?0xFFE5F0FC:r.category.equals("Study")?0xFFEEE8FB:0xFFFFEEDC;card.setBackground(rounded(shade));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=12;list.addView(card,lp);
 String when=new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date(r.nextAt));add(card,text(r.category.toUpperCase(Locale.getDefault())+"   •   "+r.repeat.toUpperCase(Locale.getDefault()),13,teal,true));add(card,text(r.title,22,ink,true));add(card,text("◷   "+when,15,0xFF475975,true));if(!r.details.trim().isEmpty()){TextView preview=text(r.details,15,muted,false);preview.setMaxLines(3);add(card,preview);}
 LinearLayout actions=new LinearLayout(this);card.addView(actions);Button edit=new Button(this);edit.setText("Edit");edit.setAllCaps(false);actions.addView(edit);edit.setOnClickListener(v->form(r));Button delete=new Button(this);delete.setText("Delete");delete.setAllCaps(false);actions.addView(delete);delete.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Delete this reminder?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{Scheduler.cancel(this,r.id);db.delete(r.id);showHome();}).show());}if(!showAll&&all.size()>5){Button more=new Button(this);more.setText("View all "+all.size()+" reminders");more.setAllCaps(false);more.setTextColor(ink);more.setBackground(rounded(0xFFECE9FD));add(list,more);more.setOnClickListener(v->{showAll=true;refresh();});}else if(showAll&&all.size()>5){Button less=new Button(this);less.setText("Show fewer");less.setAllCaps(false);add(list,less);less.setOnClickListener(v->{showAll=false;refresh();});}}

 void permissions(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);boolean allow=Build.VERSION.SDK_INT<34||nm.canUseFullScreenIntent();boolean notifications=Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0;AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);boolean exact=Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();String message="Notifications: "+(notifications?"Allowed":"Permission needed")+"\nFull-screen alerts: "+(allow?"Allowed":"Permission needed")+"\nExact reminders: "+(exact?"Allowed":"Permission needed")+"\n\nEnable lock-screen notifications in OPPO phone settings and allow background activity. Android decides whether a full-screen window can appear when locked. The default notification tone follows phone sound settings.";
 new AlertDialog.Builder(this).setTitle("Reminder permissions").setMessage(message).setPositiveButton("Full-screen access",(d,w)->openFullScreenAccess()).setNeutralButton("Exact alarms",(d,w)->openExactAccess()).setNegativeButton("Close",null).show();}
 void openFullScreenAccess(){try{if(Build.VERSION.SDK_INT>=34){Intent i=new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT");i.setData(android.net.Uri.parse("package:"+getPackageName()));startActivity(i);return;}}catch(Exception ignored){}openAppSettings();}
 void openExactAccess(){try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception ignored){openAppSettings();}}
 void openAppSettings(){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}
 void form(Reminder old){Reminder r=old==null?new Reminder():old;ScrollView scroll=new ScrollView(this);LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(18,14,18,14);scroll.addView(form);
 EditText title=new EditText(this);title.setHint("Reminder title");title.setSingleLine(true);title.setText(r.title);add(form,title);
 EditText details=new EditText(this);details.setHint("Details / Checklist (one item per line)");details.setMinLines(5);details.setGravity(Gravity.TOP);details.setText(r.details);add(form,details);
 Calendar when=Calendar.getInstance();if(old!=null)when.setTimeInMillis(r.nextAt);else when.add(Calendar.MINUTE,3);
 Button date=new Button(this);date.setText(new SimpleDateFormat("dd MMM yyyy",Locale.getDefault()).format(when.getTime()));add(form,date);date.setOnClickListener(v->{DatePickerDialog pick=new DatePickerDialog(this,(p,y,m,d)->{when.set(y,m,d);date.setText(new SimpleDateFormat("dd MMM yyyy",Locale.getDefault()).format(when.getTime()));},when.get(Calendar.YEAR),when.get(Calendar.MONTH),when.get(Calendar.DAY_OF_MONTH));pick.show();});
 Button time=new Button(this);time.setText(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(when.getTime()));add(form,time);time.setOnClickListener(v->new TimePickerDialog(this,(p,h,m)->{when.set(Calendar.HOUR_OF_DAY,h);when.set(Calendar.MINUTE,m);when.set(Calendar.SECOND,0);time.setText(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(when.getTime()));},when.get(Calendar.HOUR_OF_DAY),when.get(Calendar.MINUTE),false).show());
 add(form,text("Repeat",16,0xFF334455,true));Spinner repeat=new Spinner(this);String[] rules={"once","daily","weekdays","weekends","weekly","monthly","yearly","every 2 days","every 3 days","every 7 days","Mon-Wed-Fri","Tue-Thu"};repeat.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,rules));for(int i=0;i<rules.length;i++)if(rules[i].equals(r.repeat))repeat.setSelection(i);add(form,repeat);
 add(form,text("Category",16,0xFF334455,true));Spinner cat=new Spinner(this);String[] cats={"Personal","Health","Work","Study","Other"};cat.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,cats));for(int i=0;i<cats.length;i++)if(cats[i].equals(r.category))cat.setSelection(i);add(form,cat);
 CheckBox sound=new CheckBox(this);sound.setText("Phone default notification sound (once)");sound.setChecked(r.sound);add(form,sound);CheckBox vibrate=new CheckBox(this);vibrate.setText("Vibration");vibrate.setChecked(r.vibration);add(form,vibrate);CheckBox full=new CheckBox(this);full.setText("Wake screen + show full-screen reminder (if allowed)");full.setChecked(r.fullScreen);add(form,full);
 add(form,text("Snooze minutes",16,0xFF334455,true));EditText snooze=new EditText(this);snooze.setInputType(2);snooze.setText(String.valueOf(r.snoozeMin));add(form,snooze);
 AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old==null?"Create reminder":"Edit reminder").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
 dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(b->{if(title.getText().toString().trim().length()==0){title.setError("Please enter a title");return;}if(when.getTimeInMillis()<=System.currentTimeMillis()){new AlertDialog.Builder(this).setMessage("Please choose a future date and time.").setPositiveButton("OK",null).show();return;}
 if(old!=null)Scheduler.cancel(this,r.id);r.title=title.getText().toString().trim();r.details=details.getText().toString();r.category=cat.getSelectedItem().toString();r.repeat=repeat.getSelectedItem().toString();r.nextAt=when.getTimeInMillis();r.sound=sound.isChecked();r.vibration=vibrate.isChecked();r.fullScreen=full.isChecked();r.active=true;try{r.snoozeMin=Math.max(1,Integer.parseInt(snooze.getText().toString()));}catch(Exception e){r.snoozeMin=10;}
 r.id=db.save(r);if(!Scheduler.schedule(this,r)){permissions();}dialog.dismiss();showHome();}));
 dialog.show();}
}
class Reminder{long id,nextAt;String title="",details="",category="Personal",repeat="once";boolean sound=true,vibration=true,fullScreen=true,active=true;int snoozeMin=10;}
class Db extends SQLiteOpenHelper{
 Db(Context c){super(c,"life_reminders.db",null,1);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE reminders(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT,details TEXT,category TEXT,rule TEXT,nextAt INTEGER,sound INTEGER,vibration INTEGER,fullScreen INTEGER,active INTEGER,snooze INTEGER)");}

 void seedRoutine(Context c){
  android.content.SharedPreferences prefs=c.getSharedPreferences("routine_setup",Context.MODE_PRIVATE);
  if(prefs.getBoolean("daily_v03_seeded",false))return;
  addRoutine(c,"06:00","ফজরের নামাজ ও সকাল শুরু","ফজরের নামাজ আদায়। স্থানীয় নামাজের সময় অনুযায়ী Reminder Edit করো। প্রয়োজন হলে নামাজের পর বিশ্রাম।","Personal");
  addRoutine(c,"10:00","ঘুম থেকে ওঠা ও Fresh হওয়া","বিছানা গুছানো। ব্রাশ ও Fresh হওয়া। পানি পান। দিনের প্রথম ৩০ মিনিটে অকারণ স্ক্রলিং নয়।","Personal");
  addRoutine(c,"10:10","শ্বাস-প্রশ্বাস ও Gentle Stretch","৫ মিনিট গভীর শ্বাস-প্রশ্বাস। ৫ মিনিট হালকা Freehand / Gentle Stretching। ব্যথা বা চিকিৎসার নিষেধ থাকলে বিশ্রাম।","Health");
  addRoutine(c,"10:20","Ginger Tea ও সকালের আলো","চিনি ছাড়া Ginger Tea। ৫ মিনিট প্রাকৃতিক আলো। আরাম করে দিন শুরু।","Health");
  addRoutine(c,"10:25","Breakfast Preparation","সকালের নাস্তা প্রস্তুত। ডাল-সবজির চাপড়ি / ডিম-রুটি / ওটস / সবজি পালা করে রাখো।","Health");
  addRoutine(c,"10:45","Healthy Breakfast","প্রোটিন + সবজি + পরিমিত শস্য। বৃহস্পতিবার: মসুর ডাল ও সবজির চাপড়ি + সেদ্ধ ডিম। অন্যদিন ডিম/রুটি/ওটস/সবজি। সঙ্গে পানি।","Health");
  addRoutine(c,"11:00","Remote SEO Work · Session 1","আজকের সবচেয়ে জরুরি SEO Task দিয়ে শুরু। কাজের মধ্যে পানি ও ছোট বিরতি।","Work");
  addRoutine(c,"12:15","Fruit Snack ও পানি","পেয়ারা / আপেল / কলা / মৌসুমি ফল। এক গ্লাস পানি।","Health");
  addRoutine(c,"13:30","Lunch ও যোহরের নামাজ","ভাত + মাছ/মুরগি/ডাল + সবজি। বৃহস্পতিবার: রুই মাছ + লাউ + মসুর ডাল। যোহরের নামাজ স্থানীয় সময় অনুযায়ী।","Health");
  addRoutine(c,"14:15","বিশ্রাম ও Recharge","২০–৪৫ মিনিট বিশ্রাম। প্রয়োজন হলে হালকা হাঁটা।","Personal");
  addRoutine(c,"15:00","Remote SEO Work · Session 2","দ্বিতীয় কাজের সেশন। অসমাপ্ত কাজ, রিপোর্ট, Content/SEO Tasks। মাঝে পানি ও ছোট বিরতি।","Work");
  addRoutine(c,"17:15","Green Tea ও Evening Snack","চিনি ছাড়া Green Tea। টকদই / বাদাম / ফলের ছোট পরিমাণ। ৫–১০ মিনিট হালকা হাঁটা।","Health");
  addRoutine(c,"17:30","Cooking / Meal Preparation","দুই দিনের রান্না Batch করে নেওয়া / রাতের খাবার প্রস্তুতি। রান্না না থাকলে Free Time বা Hobby।","Personal");
  addRoutine(c,"19:30","Reading, Quran ও Journal","Quran/Surah অথবা ২–৫ পৃষ্ঠা বই পড়া। ৫ মিনিট Journaling। চাইলে Islamic History পড়া।","Personal");
  addRoutine(c,"20:15","Dinner ও Family Time","পরিমিত Healthy Dinner। বৃহস্পতিবার: আটার রুটি + মুরগি-সবজি। পরিবারের সঙ্গে সময়। মাগরিব/ইশার নামাজ স্থানীয় সময় অনুযায়ী।","Health");
  addRoutine(c,"21:00","৩০ মিনিট Low-impact Exercise","৩০ মিনিট Walking Pad / হালকা হাঁটা। শরীর খারাপ বা চিকিৎসকের নিষেধ থাকলে বাদ দিয়ে Rest। অতিরিক্ত চাপ নয়।","Health");
  addRoutine(c,"21:30","Relaxation ও Family Time","হালকা Relaxation, পরিবারের সঙ্গে কথা এবং দিনের চাপ কমানো।","Personal");
  addRoutine(c,"21:45","আগামীকালের পরিকল্পনা","আগামীকালের ১–৩টি গুরুত্বপূর্ণ কাজ লিখে রাখো। ফোনে অকারণ স্ক্রলিং কমাও।","Work");
  addRoutine(c,"22:00","Digital Detox ও Self-care","ফোন দূরে রাখা। ব্রাশ, Skincare, শান্ত পরিবেশে বিশ্রাম।","Health");
  addRoutine(c,"22:45","Bedtime Routine","ঘুমের প্রস্তুতি। ফোন বিছানা থেকে দূরে রাখো। রাত ১১টার মধ্যে ঘুমের লক্ষ্য।","Health");
  prefs.edit().putBoolean("daily_v03_seeded",true).apply();
 }
 void addRoutine(Context c,String hhmm,String title,String details,String category){
  Calendar cal=Calendar.getInstance();
  String[] p=hhmm.split(":");
  cal.set(Calendar.HOUR_OF_DAY,Integer.parseInt(p[0]));cal.set(Calendar.MINUTE,Integer.parseInt(p[1]));cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
  if(cal.getTimeInMillis()<=System.currentTimeMillis())cal.add(Calendar.DAY_OF_YEAR,1);
  Reminder r=new Reminder();r.title=title;r.details=details;r.category=category;r.repeat="daily";r.nextAt=cal.getTimeInMillis();r.sound=true;r.fullScreen=true;r.vibration=true;r.active=true;r.id=save(r);Scheduler.schedule(c,r);
 }
 public void onUpgrade(SQLiteDatabase d,int a,int b){}
 long save(Reminder r){ContentValues v=new ContentValues();v.put("title",r.title);v.put("details",r.details);v.put("category",r.category);v.put("rule",r.repeat);v.put("nextAt",r.nextAt);v.put("sound",r.sound?1:0);v.put("vibration",r.vibration?1:0);v.put("fullScreen",r.fullScreen?1:0);v.put("active",r.active?1:0);v.put("snooze",r.snoozeMin);if(r.id>0){getWritableDatabase().update("reminders",v,"id=?",new String[]{""+r.id});return r.id;}return getWritableDatabase().insert("reminders",null,v);}
 Reminder get(long id){Cursor c=getReadableDatabase().rawQuery("SELECT * FROM reminders WHERE id=?",new String[]{""+id});try{return c.moveToFirst()?read(c):null;}finally{c.close();}}
 List<Reminder> all(){Cursor c=getReadableDatabase().rawQuery("SELECT * FROM reminders ORDER BY nextAt",null);List<Reminder> list=new ArrayList<>();try{while(c.moveToNext())list.add(read(c));}finally{c.close();}return list;}
 void delete(long id){getWritableDatabase().delete("reminders","id=?",new String[]{""+id});}
 Reminder read(Cursor c){Reminder r=new Reminder();r.id=c.getLong(0);r.title=c.getString(1);r.details=c.getString(2);r.category=c.getString(3);r.repeat=c.getString(4);r.nextAt=c.getLong(5);r.sound=c.getInt(6)!=0;r.vibration=c.getInt(7)!=0;r.fullScreen=c.getInt(8)!=0;r.active=c.getInt(9)!=0;r.snoozeMin=c.getInt(10);return r;}
}
class Scheduler{
 static PendingIntent receiver(Context c,long id,boolean snooze){Intent i=new Intent(c,AlarmReceiver.class);i.setAction(snooze?"SNOOZE":"ALARM");i.putExtra("id",id);i.putExtra("snooze",snooze);return PendingIntent.getBroadcast(c,(int)(id*2+(snooze?1:0)),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static boolean set(Context c,long id,long when,boolean snooze){AlarmManager m=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(Build.VERSION.SDK_INT>=31&&!m.canScheduleExactAlarms())return false;Intent show=new Intent(c,AlarmActivity.class);show.putExtra("id",id);PendingIntent open=PendingIntent.getActivity(c,(int)id,show,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);try{m.setAlarmClock(new AlarmManager.AlarmClockInfo(when,open),receiver(c,id,snooze));return true;}catch(SecurityException e){return false;}}
 static boolean schedule(Context c,Reminder r){return set(c,r.id,r.nextAt,false);}
 static void cancel(Context c,long id){AlarmManager m=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);m.cancel(receiver(c,id,false));m.cancel(receiver(c,id,true));}
 static long next(long base,String rule,long after){Calendar c=Calendar.getInstance();c.setTimeInMillis(base);int cycles=0;do{if("yearly".equals(rule))c.add(Calendar.YEAR,1);else if("monthly".equals(rule))c.add(Calendar.MONTH,1);else if("weekly".equals(rule))c.add(Calendar.WEEK_OF_YEAR,1);else if(rule.startsWith("every ")){int n=1;try{n=Integer.parseInt(rule.split(" ")[1]);}catch(Exception ignored){}c.add(Calendar.DAY_OF_YEAR,n);}else{do{c.add(Calendar.DAY_OF_YEAR,1);}while(!validDay(c,rule));}}while(c.getTimeInMillis()<=after&&cycles++<20000);return c.getTimeInMillis();}
 static boolean validDay(Calendar c,String rule){int d=c.get(Calendar.DAY_OF_WEEK);if("weekdays".equals(rule))return d!=Calendar.SATURDAY&&d!=Calendar.SUNDAY;if("weekends".equals(rule))return d==Calendar.SATURDAY||d==Calendar.SUNDAY;if("Mon-Wed-Fri".equals(rule))return d==Calendar.MONDAY||d==Calendar.WEDNESDAY||d==Calendar.FRIDAY;if("Tue-Thu".equals(rule))return d==Calendar.TUESDAY||d==Calendar.THURSDAY;return true;}
 static void restore(Context c){Db db=new Db(c);for(Reminder r:db.all()){if(!r.active)continue;if(r.nextAt<System.currentTimeMillis()){if("once".equals(r.repeat)){r.active=false;db.save(r);continue;}r.nextAt=next(r.nextAt,r.repeat,System.currentTimeMillis());db.save(r);}schedule(c,r);}}
}
