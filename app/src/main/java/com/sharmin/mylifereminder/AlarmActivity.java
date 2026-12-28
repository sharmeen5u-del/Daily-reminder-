package com.sharmin.mylifereminder;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.*;
import java.util.*;
public class AlarmActivity extends Activity{
 long id;Reminder r;
 GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 GradientDrawable blend(int a,int b,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(radius);return d;}
 TextView text(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setPadding(10,8,10,8);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
 @Override public void onCreate(Bundle b){super.onCreate(b);if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);id=getIntent().getLongExtra("id",-1L);r=new Db(this).get(id);if(r==null){finish();return;}draw();}
 void draw(){
  final int ink=0xFF293657,sub=0xFF66718B;
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
  LinearLayout page=new LinearLayout(this);page.setPadding(24,38,24,28);page.setOrientation(1);page.setBackgroundColor(0xFFF8F8FF);scroll.addView(page);setContentView(scroll);
  TextView eyebrow=text("✦  MY LIFE REMINDER",14,0xFF7862C6,true);add(page,eyebrow);
  LinearLayout header=new LinearLayout(this);header.setOrientation(1);header.setPadding(20,22,20,22);header.setBackground(blend(0xFF6E5DDD,0xFF289BC7,32));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=14;page.addView(header,hp);
  add(header,text(new SimpleDateFormat("EEEE, dd MMMM",Locale.getDefault()).format(new Date()),15,0xFFE7F0FF,true));
  TextView clock=text(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(new Date()),30,0xFFFFFFFF,true);add(header,clock);
  add(header,text("Your reminder is here",15,0xFFE2F1FF,false));
  LinearLayout title=new LinearLayout(this);title.setOrientation(1);title.setPadding(15,16,15,18);int shade=r.category.equals("Health")?0xFFE3F8EC:r.category.equals("Work")?0xFFE3F0FF:r.category.equals("Study")?0xFFEDE7FF:0xFFFFEDDA;title.setBackground(round(shade,26));LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=16;page.addView(title,tp);
  add(title,text(r.category.toUpperCase(Locale.getDefault())+"   •   REMINDER",13,0xFF4B8290,true));
  add(title,text(r.title,29,ink,true));
  add(page,text("YOUR CHECKLIST",16,0xFF6654BD,true));
  String[] tasks=r.details.split("\\r?\\n");int count=0;
  for(String raw:tasks){String task=raw.trim();if(task.length()==0)continue;count++;CheckBox check=new CheckBox(this);check.setText(task);check.setTextColor(ink);check.setTextSize(21);check.setPadding(18,16,18,16);check.setBackground(round(0xFFFFFFFF,24));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=10;page.addView(check,cp);}
  if(count==0){TextView empty=text("Read your reminder, then mark it done.",19,sub,false);empty.setPadding(22,25,22,25);empty.setBackground(round(0xFFFFFFFF,24));add(page,empty);}
  LinearLayout buttons=new LinearLayout(this);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=18;page.addView(buttons,bp);
  Button snooze=new Button(this);snooze.setAllCaps(false);snooze.setText("Snooze "+r.snoozeMin+" min");snooze.setTextSize(16);snooze.setTextColor(0xFF5144A9);snooze.setBackground(round(0xFFE9E5FF,24));buttons.addView(snooze,new LinearLayout.LayoutParams(0,150,1));
  Button done=new Button(this);done.setAllCaps(false);done.setText("Done");done.setTextSize(19);done.setTextColor(0xFFFFFFFF);done.setBackground(blend(0xFF19B18F,0xFF139AC8,24));LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(0,150,1);dp.leftMargin=12;buttons.addView(done,dp);
  snooze.setOnClickListener(v->{if(!Scheduler.set(this,id,System.currentTimeMillis()+r.snoozeMin*60000L,true)){new AlertDialog.Builder(this).setMessage("Exact alarm permission is needed for Snooze.").setPositiveButton("OK",null).show();return;}close();});
  done.setOnClickListener(v->close());
  add(page,text("You can check off items before dismissing. Phone settings control whether the screen wakes automatically.",13,sub,false));
 }
 void close(){((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(AlarmService.notificationId(id));finish();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setTitle("Reminder").setMessage("Choose Snooze or Done.").setPositiveButton("OK",null).show();}
}
