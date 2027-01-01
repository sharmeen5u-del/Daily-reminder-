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

  @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(cream);getWindow().setNavigationBarColor(cream);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);getWindow().getDecorView().setFitsSystemWindows(true);prefs=getSharedPreferences("kitchen_plan_v1",MODE_PRIVATE);loadMenu();Calendar c=Calendar.getInstance();day=(c.get(Calendar.DAY_OF_WEEK)+5)%7;week=Math.floorMod(c.get(Calendar.WEEK_OF_YEAR)-1,4);build();}

  private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
  private TextView txt(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(true);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
  private GradientDrawable bg(int a,int r){GradientDrawable d=new GradientDrawable();d.setColor(a);d.setCornerRadius(dp(r));return d;}
  private GradientDrawable grad(int a,int b,int r){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(r));return d;}
  private void spacer(LinearLayout parent,int n){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
  private void full(LinearLayout parent,View v){parent.addView(v,new LinearLayout.LayoutParams(-1,-2));}
  private void pad(View v,int h,int vspace){v.setPadding(dp(h),dp(vspace),dp(h),dp(vspace));}
  private String read(String asset){StringBuilder b=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(asset),"UTF-8"))){String line;while((line=r.readLine())!=null){b.append(line).append("\n");}}catch(Exception e){}return b.toString();}
  private void loadMenu(){String[] lines=read("menus.txt").split("\n");for(int i=0;i<28;i++){String[] v=i<lines.length?lines[i].split("\\|",-1):new String[0];for(int j=0;j<6;j++){String original=j<v.length?v[j]:"রান্নার পরিকল্পনা Edit করো";plan[i][j]=prefs.getString("menu_"+i+"_"+j,original);}}String[] g=read("groceries.txt").split("\n");for(int i=0;i<4;i++)groceries[i]=prefs.getString("grocery_"+i,i<g.length?g[i]:"চাল, ডাল, ডিম, মাছ, মুরগি, সবজি, ফল");}
  private Button button(String name,int color,int textColor){Button b=new Button(this);b.setAllCaps(false);b.setText(name);b.setTextSize(14);b.setMinHeight(dp(50));b.setPadding(dp(10),dp(9),dp(10),dp(9));b.setTextColor(textColor);b.setBackground(bg(color,16));return b;}

  private void build(){
   screen=new ScrollView(this);screen.setFillViewport(true);
   root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(cream);pad(root,16,20);screen.addView(root);setContentView(screen);
   LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);pad(hero,20,20);hero.setBackground(grad(0xFFF18F65,0xFFE65B7D,26));full(root,hero);
   TextView brand=txt("🍳  আজ কী রান্না?",28,0xFFFFFFFF,true);full(hero,brand);spacer(hero,6);
   full(hero,txt("একটা প্ল্যান, দুজনের পছন্দ",15,0xFFFFF3EA,false));spacer(hero,8);
   TextView small=txt("তোমার জন্য Light  •  Husband-এর জন্য Regular",13,0xFFFFFFFF,true);full(hero,small);
   spacer(root,17);
   LinearLayout weekRow=new LinearLayout(this);weekRow.setGravity(Gravity.CENTER_VERTICAL);full(root,weekRow);
   TextView title=txt("৪ সপ্তাহের মেনু",20,ink,true);weekRow.addView(title,new LinearLayout.LayoutParams(0,-2,1));
   Button today=button("⌖ আজ",0xFFE4F5E9,green);weekRow.addView(today,new LinearLayout.LayoutParams(dp(74),-2));today.setOnClickListener(v->{Calendar c=Calendar.getInstance();day=(c.get(Calendar.DAY_OF_WEEK)+5)%7;week=Math.floorMod(c.get(Calendar.WEEK_OF_YEAR)-1,4);build();});
   spacer(root,9);
   LinearLayout weeks=new LinearLayout(this);weeks.setOrientation(LinearLayout.HORIZONTAL);full(root,weeks);
   for(int w=0;w<4;w++){final int ix=w;Button chip=button("Week "+(w+1),w==week?orange:0xFFF5E8DF,w==week?0xFFFFFFFF:ink);chip.setTextSize(13);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(47),1);lp.rightMargin=w==3?0:dp(6);weeks.addView(chip,lp);chip.setOnClickListener(v->{week=ix;build();});}
   spacer(root,15);
   full(root,txt("দিন নির্বাচন করো",15,secondary,true));spacer(root,8);
   HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.setHorizontalScrollBarEnabled(false);full(root,hsv);LinearLayout days=new LinearLayout(this);days.setOrientation(LinearLayout.HORIZONTAL);hsv.addView(days);
   for(int d=0;d<7;d++){final int ix=d;Button b=button(dayNames[d],d==day?green:0xFFFFFFFF,d==day?0xFFFFFFFF:ink);b.setTextSize(14);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(73),dp(51));lp.rightMargin=dp(8);days.addView(b,lp);b.setOnClickListener(v->{day=ix;build();});}
   spacer(root,16);
   LinearLayout context=new LinearLayout(this);context.setOrientation(LinearLayout.VERTICAL);context.setBackground(bg(0xFFECE8FB,20));pad(context,16,12);full(root,context);
   full(context,txt("📅  Week "+(week+1)+"  •  "+dayNames[day]+"বার",17,0xFF6555A0,true));
   full(context,txt("একই খাবারের মূল রান্না থেকে ভাগ করে মসলা আলাদা করা যায়।",13,secondary,false));
   spacer(root,16);
   menuArea=new LinearLayout(this);menuArea.setOrientation(LinearLayout.VERTICAL);full(root,menuArea);
   for(int meal=0;meal<3;meal++)mealCard(meal);
   spacer(root,6);
   Button shop=button("🛒  এই সপ্তাহের বাজারের তালিকা",0xFF395F90,0xFFFFFFFF);full(root,shop);shop.setOnClickListener(v->shopping());
   spacer(root,9);
   Button tips=button("✨  কম কষ্টে দুই ধরনের রান্নার টিপস",0xFFE8F3EF,green);full(root,tips);tips.setOnClickListener(v->tips());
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
   for(int person=0;person<2;person++){final int fMeal=meal,fPerson=person;int ix=meal*2+person;
    LinearLayout sub=new LinearLayout(this);sub.setOrientation(LinearLayout.VERTICAL);pad(sub,13,12);sub.setBackground(bg(person==0?0xFFF0F9F4:0xFFFFF4EC,16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(9);card.addView(sub,lp);
    LinearLayout labelRow=new LinearLayout(this);labelRow.setGravity(Gravity.CENTER_VERTICAL);full(sub,labelRow);
    TextView badge=txt(person==0?"🥗  MY LIGHT PLATE":"🌶️  HUSBAND'S PLATE",12,person==0?green:orange,true);labelRow.addView(badge,new LinearLayout.LayoutParams(0,-2,1));
    TextView edit=txt("✎ Edit",13,secondary,true);pad(edit,6,6);labelRow.addView(edit);edit.setOnClickListener(v->editMeal(row,fMeal,fPerson));
    spacer(sub,3);
    TextView food=txt(plan[row][ix],16,ink,true);full(sub,food);food.setOnClickListener(v->editMeal(row,fMeal,fPerson));
   }
  }
  private void editMeal(int row,int meal,int person){
   int index=meal*2+person;EditText e=new EditText(this);e.setText(plan[row][index]);e.setTextSize(17);e.setMinLines(2);e.setGravity(Gravity.TOP);e.setSelectAllOnFocus(true);
   LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);pad(body,18,8);full(body,txt(columns[person],15,secondary,true));full(body,e);
   new AlertDialog.Builder(this).setTitle(labels[meal]+" • "+dayNames[day]).setView(body)
    .setNegativeButton("Cancel",null)
    .setNeutralButton("Reset",(d,w)->{prefs.edit().remove("menu_"+row+"_"+index).apply();loadMenu();build();})
    .setPositiveButton("Save",(d,w)->{String v=e.getText().toString().trim();if(v.length()>0){prefs.edit().putString("menu_"+row+"_"+index,v).apply();plan[row][index]=v;build();}}).show();
  }
  private void shopping(){
   LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);pad(box,18,12);
   full(box,txt("Week "+(week+1)+"  •  বাজারের তালিকা",18,ink,true));spacer(box,7);
   final EditText input=new EditText(this);input.setMinLines(6);input.setGravity(Gravity.TOP);input.setText(groceries[week].replace(", ","\n• ").replaceFirst("^","• "));full(box,input);
   new AlertDialog.Builder(this).setTitle("🛒  বাজারের তালিকা").setView(box).setNegativeButton("Close",null)
    .setNeutralButton("Share",(d,w)->{Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,"Week "+(week+1)+" shopping:\n"+input.getText());startActivity(Intent.createChooser(send,"Share market list"));})
    .setPositiveButton("Save",(d,w)->{String result=input.getText().toString().replace("• ","").replace("\n",", ");prefs.edit().putString("grocery_"+week,result).apply();groceries[week]=result;}).show();
  }
  private void tips(){
   String tip="১. একই পেঁয়াজ-আদা-রসুনের মূল রান্না কম তেল দিয়ে শুরু করো।\n\n২. তোমার অংশ ঝাল ও অতিরিক্ত মসলা দেওয়ার আগেই আলাদা করো।\n\n৩. Husband-এর অংশে পরে মরিচ, মসলার কষা বা ঝাল ভর্তা যোগ করো।\n\n৪. মাছ, ডাল, সবজি ও ভাতের বেস একসঙ্গে রান্না করে সময় বাঁচাও।\n\n৫. যেদিন খাবার আলাদা দরকার, ছোট Portion Batch Cook করো।\n\n৬. নিজের জন্য ভাজা খাবারের বদলে ঝোল, ভাপা বা স্টু বেছে নাও।\n\n৭. খুব কষ্ট হলে সহজ বিকল্প রাখো: ডাল, ডিম, সবজি, ভাত/রুটি।\n\nনোট: খাবারে ব্যক্তিগত Allergy বা চিকিৎসকের নির্দেশ থাকলে সেই নির্দেশ আগে মানবে।";
   new AlertDialog.Builder(this).setTitle("✨  Smart Cooking Tips").setMessage(tip).setPositiveButton("ঠিক আছে",null).show();
  }
}
