package com.sharmin.ajkiranna;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.*;
import java.util.*;
import java.time.LocalDate;
import android.provider.Settings;
import android.net.Uri;

public class KitchenActivity extends Activity {
  private final int ink=0xFF283247,secondary=0xFF637087,orange=0xFFE77A4F,cream=0xFFFFF7F1,green=0xFF328E77;
  private LinearLayout root, menuArea;
  private final String[] dayNames={"সোম","মঙ্গল","বুধ","বৃহস্পতি","শুক্র","শনি","রবি"};
  private final String[] labels={"সকালের নাস্তা","দুপুরের খাবার","রাতের খাবার"};
  private final String[] emojis={"☀","🍲","🌙"};
  private final String[] columns={"আমার জন্য (কম তেল-মসলা)","Husband-এর জন্য (Regular)"};
  private String[][] plan=new String[28][6];
  private String[] groceries=new String[4];
  private int week=0,day=0;
  private android.content.SharedPreferences prefs;
  private ScrollView screen;
  private TextView reminderStatus;
  private boolean lastExact;
  private static final int GENERATE_REQUEST=52;
  private final int NOTIFICATION_REQUEST=41;
  private void chooseDate(LocalDate date){int row=PlanStore.rowForDate(this,date);day=row%7;week=row/7;}
  private void selectIntentDate(Intent intent){
    LocalDate d=LocalDate.now();
    if(intent!=null && intent.hasExtra(KitchenReminder.DATE_EXTRA)){
      try{d=LocalDate.parse(intent.getStringExtra(KitchenReminder.DATE_EXTRA));}catch(Exception ignored){}
    }
    chooseDate(d);
  }

  @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(cream);getWindow().setNavigationBarColor(cream);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);getWindow().getDecorView().setFitsSystemWindows(true);prefs=getSharedPreferences(KitchenReminder.PREFS,MODE_PRIVATE);loadMenu();selectIntentDate(getIntent());KitchenReminder.channel(this);lastExact=KitchenReminder.exact(this);KitchenReminder.scheduleAll(this);build();askNotificationsOnce();}
  @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);loadMenu();selectIntentDate(intent);build();}
  @Override protected void onResume(){super.onResume();if(prefs!=null){boolean exact=KitchenReminder.exact(this);if(exact!=lastExact){lastExact=exact;KitchenReminder.scheduleAll(this);}updateReminderStatus();}}
  @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==NOTIFICATION_REQUEST){KitchenReminder.scheduleAll(this);updateReminderStatus();}}
  private void askNotificationsOnce(){
    if(Build.VERSION.SDK_INT>=33 && !KitchenReminder.notifications(this) && !prefs.getBoolean("notif_asked_v2",false)){
      prefs.edit().putBoolean("notif_asked_v2",true).apply();
      requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},NOTIFICATION_REQUEST);
    }
  }
  private String timeText(int h,int m){return String.format(java.util.Locale.US,"%d:%02d %s",h%12==0?12:h%12,m,h<12?"AM":"PM");}
  private void updateReminderStatus(){
    if(reminderStatus==null)return;
    java.util.ArrayList<String> times=new java.util.ArrayList<>();
    for(int i=0;i<3;i++)if(KitchenReminder.enabled(this,i))times.add(timeText(KitchenReminder.hour(this,i),KitchenReminder.minute(this,i)));
    String state="";
    state=times.isEmpty()?"সব রিমাইন্ডার বন্ধ":"সেট করা সময়: "+String.join("  •  ",times);
    if(!KitchenReminder.notifications(this))state+="\nNotification permission বন্ধ";
    else if(!KitchenReminder.exact(this))state+="\nব্যাটারি সেটিং অনুযায়ী সময় কিছুটা পিছাতে পারে";
    reminderStatus.setText(state);
  }
  private void notificationSettings(){
    try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  }
  private void exactSettings(){
    if(Build.VERSION.SDK_INT>=31&&!KitchenReminder.exact(this)){
      try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(this,"ফোনের Alarms & reminders সেটিং দেখো",Toast.LENGTH_LONG).show();}
    }else Toast.makeText(this,"ঠিক সময়ের অনুমতি চালু আছে",Toast.LENGTH_SHORT).show();
  }
  private void reminders(){
    final int[] hours=new int[3],minutes=new int[3];final boolean[] enabled=new boolean[3];
    ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);pad(body,16,12);scroll.addView(body);
    full(body,txt("দৈনিক রান্নার রিমাইন্ডার",16,ink,true));spacer(body,10);
    for(int i=0;i<3;i++){
      final int idx=i;hours[i]=KitchenReminder.hour(this,i);minutes[i]=KitchenReminder.minute(this,i);enabled[i]=KitchenReminder.enabled(this,i);
      LinearLayout item=new LinearLayout(this);item.setOrientation(LinearLayout.VERTICAL);item.setBackground(bg(0xFFF0F9F4,16));pad(item,12,10);full(body,item);
      Switch toggle=new Switch(this);toggle.setText(KitchenReminder.LABELS[i]);toggle.setTextColor(ink);toggle.setTextSize(15);toggle.setChecked(enabled[i]);full(item,toggle);
      Button time=button(timeText(hours[i],minutes[i]),0xFFFFFFFF,ink);full(item,time);
      time.setEnabled(enabled[i]);toggle.setOnCheckedChangeListener((b,isChecked)->{enabled[idx]=isChecked;time.setEnabled(isChecked);});
      time.setOnClickListener(v->new TimePickerDialog(this,(picker,h,m)->{hours[idx]=h;minutes[idx]=m;time.setText(timeText(h,m));},hours[idx],minutes[idx],false).show());
      spacer(body,10);
    }
    full(body,txt("ফোনের স্বাভাবিক notification sound ও vibration ব্যবহার হবে। ট্যাপ করলে সেই বেলার বিস্তারিত মেনু খুলবে।",13,secondary,false));spacer(body,8);
    if(!KitchenReminder.notifications(this)){
      Button permit=button("Notification চালু করো",0xFFFFE5CE,ink);full(body,permit);permit.setOnClickListener(v->notificationSettings());spacer(body,8);
    }
    if(Build.VERSION.SDK_INT>=31&&!KitchenReminder.exact(this)){
      Button exact=button("ঠিক সময়ে রিমাইন্ডারের অনুমতি",0xFFE8E2FA,ink);full(body,exact);exact.setOnClickListener(v->exactSettings());spacer(body,8);
    }
    Button test=button("একটি টেস্ট নোটিফিকেশন",0xFFE8EEF8,ink);full(body,test);
    test.setOnClickListener(v->{if(KitchenReminder.notifications(this))KitchenReminder.notifyMenu(this,0,LocalDate.now(),true);else notificationSettings();});
    new AlertDialog.Builder(this).setTitle("🔔 রিমাইন্ডার সেটিংস").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
      if(PlanStore.saveReminderSettings(this,hours,minutes,enabled)){
        KitchenReminder.scheduleAll(this);
        updateReminderStatus();Toast.makeText(this,"রিমাইন্ডার সেটিংস সেভ হয়েছে",Toast.LENGTH_SHORT).show();
      }else Toast.makeText(this,"সেটিংস সেভ হয়নি",Toast.LENGTH_SHORT).show();
    }).show();
  }

  private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
  private TextView txt(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(true);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
  private GradientDrawable bg(int a,int r){GradientDrawable d=new GradientDrawable();d.setColor(a);d.setCornerRadius(dp(r));return d;}
  private GradientDrawable grad(int a,int b,int r){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(r));return d;}
  private void spacer(LinearLayout parent,int n){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
  private void full(LinearLayout parent,View v){parent.addView(v,new LinearLayout.LayoutParams(-1,-2));}
  private void pad(View v,int h,int vspace){v.setPadding(dp(h),dp(vspace),dp(h),dp(vspace));}
  private String read(String asset){StringBuilder b=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(asset),"UTF-8"))){String line;while((line=r.readLine())!=null){b.append(line).append("\n");}}catch(Exception e){}return b.toString();}
  private void loadMenu(){
    PlanStore.ensureCarryState(this);
    for(int i=0;i<28;i++)plan[i]=PlanStore.meals(this,i);
    for(int i=0;i<4;i++)groceries[i]=PlanStore.grocery(this,i);
  }
  private void openGenerator(){startActivityForResult(new Intent(this,SmartPlanActivity.class),GENERATE_REQUEST);}
  @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);
    if(request==GENERATE_REQUEST&&result==RESULT_OK){loadMenu();chooseDate(LocalDate.now());KitchenReminder.scheduleAll(this);build();}
  }
  private Button button(String name,int color,int textColor){Button b=new Button(this);b.setAllCaps(false);b.setText(name);b.setTextSize(14);b.setMinHeight(dp(50));b.setPadding(dp(10),dp(9),dp(10),dp(9));b.setTextColor(textColor);b.setBackground(bg(color,16));return b;}

  private void build(){
   screen=new ScrollView(this);screen.setFillViewport(true);
   root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(cream);pad(root,16,20);screen.addView(root);setContentView(screen);
   LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);pad(hero,20,20);hero.setBackground(grad(0xFFF18F65,0xFFE65B7D,26));full(root,hero);
   TextView brand=txt("🍳  আজ কি রান্না করবো?",28,0xFFFFFFFF,true);full(hero,brand);spacer(hero,6);
   full(hero,txt(PlanStore.PLAN_NAME,18,0xFFFFF3EA,true));spacer(hero,8);
   full(hero,txt(PlanStore.groups(this)==2?"দুজনের পছন্দ • ৪ সপ্তাহের মেনু":"তোমার পছন্দ • ৪ সপ্তাহের মেনু",13,0xFFFFFFFF,true));
   spacer(root,14);
   LinearLayout reminderCard=new LinearLayout(this);reminderCard.setOrientation(LinearLayout.VERTICAL);reminderCard.setBackground(bg(0xFFE8F3EF,20));pad(reminderCard,14,12);full(root,reminderCard);
   LinearLayout reminderRow=new LinearLayout(this);reminderRow.setGravity(Gravity.CENTER_VERTICAL);full(reminderCard,reminderRow);
   TextView reminderTitle=txt("🔔 দৈনিক রিমাইন্ডার",15,green,true);reminderRow.addView(reminderTitle,new LinearLayout.LayoutParams(0,-2,1));
   Button configure=button("Edit",0xFFFFFFFF,green);reminderRow.addView(configure,new LinearLayout.LayoutParams(dp(68),-2));configure.setOnClickListener(v->reminders());
   reminderStatus=txt("",13,secondary,false);full(reminderCard,reminderStatus);updateReminderStatus();
   spacer(reminderCard,8);
   Button recent=button("🕘  সর্বশেষ রিমাইন্ডারের মেনু",0xFFFFFFFF,green);full(reminderCard,recent);
   recent.setOnClickListener(v->{
      Intent last=KitchenReminder.lastDetailIntent(this);
      if(last!=null)startActivity(last);
      else Toast.makeText(this,"এখনো কোনো দৈনিক রিমাইন্ডার আসেনি।",Toast.LENGTH_SHORT).show();
   });
   spacer(root,17);
   LinearLayout weekRow=new LinearLayout(this);weekRow.setGravity(Gravity.CENTER_VERTICAL);full(root,weekRow);
   TextView title=txt("৪ সপ্তাহের মেনু",20,ink,true);weekRow.addView(title,new LinearLayout.LayoutParams(0,-2,1));
   Button today=button("⌖ আজ",0xFFE4F5E9,green);weekRow.addView(today,new LinearLayout.LayoutParams(dp(74),-2));today.setOnClickListener(v->{chooseDate(LocalDate.now());build();});
   spacer(root,8);
   Button generate=button("✨  পছন্দ অনুযায়ী নতুন মেনু তৈরি",0xFFECE8FB,0xFF6555A0);full(root,generate);generate.setOnClickListener(v->openGenerator());
   spacer(root,9);
   LinearLayout weeks=new LinearLayout(this);weeks.setOrientation(LinearLayout.HORIZONTAL);full(root,weeks);
   for(int w=0;w<4;w++){final int ix=w;Button chip=button("Week "+(w+1),w==week?orange:0xFFF5E8DF,w==week?0xFFFFFFFF:ink);chip.setTextSize(13);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.rightMargin=w==3?0:dp(6);weeks.addView(chip,lp);chip.setOnClickListener(v->{week=ix;build();});}
   spacer(root,15);
   full(root,txt("দিন নির্বাচন করো",15,secondary,true));spacer(root,8);
   HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.setHorizontalScrollBarEnabled(false);full(root,hsv);LinearLayout days=new LinearLayout(this);days.setOrientation(LinearLayout.HORIZONTAL);hsv.addView(days);
   for(int d=0;d<7;d++){final int ix=d;Button b=button(dayNames[d],d==day?green:0xFFFFFFFF,d==day?0xFFFFFFFF:ink);b.setTextSize(14);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(73),dp(51));lp.rightMargin=dp(8);days.addView(b,lp);b.setOnClickListener(v->{day=ix;build();});}
   hsv.post(()->hsv.smoothScrollTo(Math.max(0,day*dp(81)-dp(81)),0));
   spacer(root,16);
   LinearLayout context=new LinearLayout(this);context.setOrientation(LinearLayout.VERTICAL);context.setBackground(bg(0xFFECE8FB,20));pad(context,16,12);full(root,context);
   TextView weekLabel=txt("Week "+(week+1)+"  •  "+dayNames[day]+"বার",17,0xFF6555A0,true);
   weekLabel.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_calendar_plain,0,0,0);
   weekLabel.setCompoundDrawablePadding(dp(8));full(context,weekLabel);
   full(context,txt("একই খাবারের মূল রান্না থেকে ভাগ করে মসলা আলাদা করা যায়।",13,secondary,false));
   if(PlanStore.linkedLunch(this,0)||PlanStore.linkedLunch(this,1)){
       spacer(context,4);full(context,txt("রাতে পরের দিনের দুপুরের জন্যও রান্না রাখো।",13,secondary,true));
   }
   spacer(root,16);
   menuArea=new LinearLayout(this);menuArea.setOrientation(LinearLayout.VERTICAL);full(root,menuArea);
   for(int meal=0;meal<3;meal++)mealCard(meal);
   spacer(root,6);
   Button shop=button("🛒  এই সপ্তাহের বাজারের তালিকা",0xFF395F90,0xFFFFFFFF);full(root,shop);shop.setOnClickListener(v->shopping());
   spacer(root,9);
   Button tips=button("✨  কম কষ্টে দুই ধরনের রান্নার টিপস",0xFFE8F3EF,green);full(root,tips);tips.setOnClickListener(v->tips());
   spacer(root,9);
   Button acidity=button("🌿  অ্যাসিডিটি হলে খাবারের টিপস",0xFFFBEBD8,ink);full(root,acidity);acidity.setOnClickListener(v->acidityTips());
   if(PlanStore.linkedLunch(this,0)||PlanStore.linkedLunch(this,1)){
       spacer(root,9);Button storage=button("❄️  রাতের রান্না নিরাপদে রাখার নিয়ম",0xFFE8F3EF,green);full(root,storage);
       storage.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("রাতের রান্না নিরাপদে রাখো").setMessage("পরের দিনের অংশ দ্রুত ছোট পাত্রে ভাগ করে ফ্রিজে রাখো (৪°C বা কম)। ভাত আদর্শভাবে ১ ঘণ্টার মধ্যে ঠান্ডা করে ফ্রিজে রাখো, ২৪ ঘণ্টার মধ্যে খাও এবং একবারই ভালোভাবে গরম করো। অন্য রান্না ২ ঘণ্টার মধ্যে ফ্রিজে রাখো (৩২°C-এর বেশি গরমে ১ ঘণ্টার মধ্যে)। খাওয়ার আগে পুরোটা ভালোভাবে গরম করো। সারারাত ঘরের তাপমাত্রায় রেখো না।\n\nসূত্র: USDA FoodSafety.gov ও UK Food Standards Agency.").setPositiveButton("ঠিক আছে",null).show());
   }
   spacer(root,18);
   TextView note=txt("সব মেনু Edit করা যাবে। রান্নার পরিকল্পনা ফোনেই সংরক্ষিত থাকে, Login বা Internet লাগে না। ঝাল, তেল ও খাবারের পরিমাণ তোমার সহনশীলতা অনুযায়ী ঠিক করো।",13,secondary,false);full(root,note);spacer(root,30);
  }
  private void mealCard(int meal){
   int row=(week*7)+day;int[] bgColors={0xFFFFF0DE,0xFFE9F4F2,0xFFEEE9F9};int[] accents={0xFFAD713C,0xFF378A78,0xFF7966B5};
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);pad(card,16,15);card.setBackground(bg(0xFFFFFFFF,21));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(13);menuArea.addView(card,cp);
   LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);full(card,heading);
   TextView icon=txt(emojis[meal],27,accents[meal],false);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(bgColors[meal],14));pad(icon,11,9);heading.addView(icon);
   TextView h=txt("  "+labels[meal],19,ink,true);heading.addView(h,new LinearLayout.LayoutParams(0,-2,1));
   spacer(card,12);
   for(int person=0;person<PlanStore.groups(this);person++){final int fMeal=meal,fPerson=person;int ix=meal*2+person;
    LinearLayout sub=new LinearLayout(this);sub.setOrientation(LinearLayout.VERTICAL);pad(sub,13,12);sub.setBackground(bg(person==0?0xFFF0F9F4:0xFFFFF4EC,16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(9);card.addView(sub,lp);
    LinearLayout labelRow=new LinearLayout(this);labelRow.setGravity(Gravity.CENTER_VERTICAL);full(sub,labelRow);
    TextView badge=txt((person==0?"🥗  ":"🍛  ")+PlanStore.label(this,person),12,person==0?green:orange,true);labelRow.addView(badge,new LinearLayout.LayoutParams(0,-2,1));
    boolean linked=meal==1&&PlanStore.linkedLunch(this,person);
    TextView edit=txt(linked?"✎ গত রাত":"✎ Edit",13,secondary,true);pad(edit,6,6);labelRow.addView(edit);edit.setOnClickListener(v->editMeal(row,fMeal,fPerson));
    spacer(sub,3);
    if(linked){full(sub,txt("গত রাতের রান্না",12,secondary,false));spacer(sub,3);}
    if(meal==2&&PlanStore.linkedLunch(this,person)){full(sub,txt("আগামীকালের দুপুরের জন্যও",12,secondary,false));spacer(sub,3);}
    TextView food=txt(plan[row][ix],16,ink,true);full(sub,food);food.setOnClickListener(v->editMeal(row,fMeal,fPerson));
   }
  }
  private void editMeal(int row,int meal,int person){
   boolean redirect=meal==1&&PlanStore.linkedLunch(this,person);
   final int editedRow=redirect?PlanStore.previousRow(row):row;
   final int editedMeal=redirect?2:meal;
   int index=editedMeal*2+person;EditText e=new EditText(this);e.setText(plan[editedRow][index]);e.setTextSize(17);e.setMinLines(2);e.setGravity(Gravity.TOP);e.setSelectAllOnFocus(true);
   LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);pad(body,18,8);full(body,txt(PlanStore.label(this,person),15,secondary,true));full(body,e);
   new AlertDialog.Builder(this).setTitle(redirect?"গত রাতের রান্না • "+dayNames[editedRow%7]:labels[meal]+" • "+dayNames[day]).setView(body)
    .setNegativeButton("Cancel",null)
    .setNeutralButton("Reset",(d,w)->{prefs.edit().remove(PlanStore.menuKey(editedRow,index)).apply();loadMenu();build();})
    .setPositiveButton("Save",(d,w)->{String v=e.getText().toString().trim();if(v.length()>0){prefs.edit().putString(PlanStore.menuKey(editedRow,index),v).apply();loadMenu();build();}}).show();
  }
  private void shopping(){
   LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);pad(box,18,12);
   full(box,txt("Week "+(week+1)+"  •  বাজারের তালিকা",18,ink,true));spacer(box,7);
   if(PlanStore.generated(this)){full(box,txt("মেনু থেকে তৈরি উপকরণের তালিকা। নিজের প্রয়োজন অনুযায়ী পরিমাণ ঠিক করো; মেনু হাতে বদলালে তালিকাও Edit করো।",13,secondary,false));spacer(box,7);}
   final EditText input=new EditText(this);input.setMinLines(6);input.setMaxLines(10);input.setVerticalScrollBarEnabled(true);input.setGravity(Gravity.TOP);input.setText(groceries[week].replace(", ","\n• ").replaceFirst("^","• "));full(box,input);
   new AlertDialog.Builder(this).setTitle("🛒  বাজারের তালিকা").setView(box).setNegativeButton("Close",null)
    .setNeutralButton("Share",(d,w)->{Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,"Week "+(week+1)+" shopping:\n"+input.getText());startActivity(Intent.createChooser(send,"Share market list"));})
    .setPositiveButton("Save",(d,w)->{String result=input.getText().toString().replace("• ","").replace("\n",", ");prefs.edit().putString(PlanStore.groceryKey(week),result).apply();groceries[week]=result;}).show();
  }
  private void acidityTips(){
   String tip="• কম তেল-মসলা, ভাপা ও পাতলা ঝোলের খাবার বেছে নাও।\n\n• অতিরিক্ত ঝাল, বেশি তেল, টমেটো, টক ফল, চকোলেট, পুদিনা ও ক্যাফেইনযুক্ত চা-কফি কারও কারও রিফ্লাক্স বাড়ায়। তোমার উপসর্গ দেখে কমাও; সব খাবার সবার জন্য বাদ দেওয়ার দরকার নেই।\n\n• দুধ বা দইয়ের বিকল্প কম চর্বির ও সহ্য হয় এমনটি নাও। ডাল, সবজি বা অন্য কোনো খাবারে ব্যক্তিগত অস্বস্তি হলে মেনু এডিট করো।\n\n• রাতে বা শোয়ার সময় সমস্যা হলে খাবার শেষ করে অন্তত তিন ঘণ্টা পরে শোও। পর্যাপ্ত ও নিয়মিত খাবার খাও।\n\n• উপসর্গ নিয়মিত হলে চিকিৎসকের পরামর্শ নাও। এটি চিকিৎসার বিকল্প নয়।\n\nতথ্য: NIDDK — Eating, Diet, & Nutrition for GER & GERD.";
   new AlertDialog.Builder(this).setTitle("অ্যাসিডিটি ও খাবার").setMessage(tip).setPositiveButton("ঠিক আছে",null).show();
  }
  private void tips(){
   String tip="১. একই পেঁয়াজ-আদা-রসুনের মূল রান্না কম তেল দিয়ে শুরু করো।\n\n২. তোমার অংশ ঝাল ও অতিরিক্ত মসলা দেওয়ার আগেই আলাদা করো।\n\n৩. Husband-এর অংশে পরে মরিচ, মসলার কষা বা ঝাল ভর্তা যোগ করো।\n\n৪. মাছ, ডাল, সবজি ও ভাতের বেস একসঙ্গে রান্না করে সময় বাঁচাও।\n\n৫. যেদিন খাবার আলাদা দরকার, ছোট Portion Batch Cook করো।\n\n৬. নিজের জন্য ভাজা খাবারের বদলে ঝোল, ভাপা বা স্টু বেছে নাও।\n\n৭. খুব কষ্ট হলে সহজ বিকল্প রাখো: ডাল, ডিম, সবজি, ভাত/রুটি।\n\nনোট: খাবারে ব্যক্তিগত Allergy বা চিকিৎসকের নির্দেশ থাকলে সেই নির্দেশ আগে মানবে।";
   new AlertDialog.Builder(this).setTitle("✨  Smart Cooking Tips").setMessage(tip).setPositiveButton("ঠিক আছে",null).show();
  }
}
