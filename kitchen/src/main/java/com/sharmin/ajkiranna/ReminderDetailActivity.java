package com.sharmin.ajkiranna;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReminderDetailActivity extends Activity {
    private final int ink=0xFF283247,muted=0xFF637087,cream=0xFFFFF7F1,green=0xFF328E77,orange=0xFFE77A4F;
    private LocalDate date;
    private int slot,id;
    private final String[] mealNames={"সকালের নাস্তা","দুপুরের খাবার","রাতের খাবার"};
    private final String[] icons={"☀️","🍲","🌙"};
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(cream);
        getWindow().setNavigationBarColor(cream);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().getDecorView().setFitsSystemWindows(true);
        render(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);render(intent);}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int sp,int color,boolean bold){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(sp);v.setTextColor(color);v.setIncludeFontPadding(true);
        if(bold)v.setTypeface(null,Typeface.BOLD);return v;
    }
    private GradientDrawable bg(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private void padding(View v,int horizontal,int vertical){v.setPadding(dp(horizontal),dp(vertical),dp(horizontal),dp(vertical));}
    private void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void space(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    private LinearLayout col(int color,int radius,int padding){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setBackground(bg(color,radius));
        padding(l,padding,padding);return l;
    }
    private Button button(String name,int color,int fg){
        Button b=new Button(this);b.setText(name);b.setTextColor(fg);b.setTextSize(15);b.setAllCaps(false);
        b.setMinHeight(dp(50));b.setBackground(bg(color,15));padding(b,12,10);return b;
    }
    private void render(Intent intent){
        date=LocalDate.now();slot=0;id=-1;
        if(intent!=null){
            try{String value=intent.getStringExtra(KitchenReminder.DATE_EXTRA);if(value!=null)date=LocalDate.parse(value);}catch(Exception ignored){}
            slot=intent.getIntExtra(KitchenReminder.SLOT_EXTRA,0);id=intent.getIntExtra(KitchenReminder.NOTIFICATION_ID_EXTRA,-1);
        }
        if(slot<0||slot>2)slot=0;
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout content=col(cream,0,16);scroll.addView(content);
        LinearLayout header=col(0xFFFFE4CF,22,19);add(content,header);
        add(header,text("🍳  "+KitchenReminder.APP_NAME,23,ink,true));space(header,9);
        add(header,text(PlanStore.PLAN_NAME,14,green,true));space(header,4);
        add(header,text(KitchenReminder.title(slot),21,ink,true));space(header,4);
        add(header,text(date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy",new Locale("bn","BD"))),14,muted,false));
        space(content,16);
        boolean stale=intent!=null&&intent.hasExtra("plan_smart");
        String[] menus=intent==null||stale?null:intent.getStringArrayExtra(KitchenReminder.MENUS_EXTRA);
        String[] names=intent==null||stale?null:intent.getStringArrayExtra(KitchenReminder.LABELS_EXTRA);
        if(menus==null||menus.length!=6)menus=KitchenReminder.meals(this,date);
        if(names==null||names.length<1||names.length>2)names=KitchenReminder.labels(this);
        int[] selected=slot==0?new int[]{0,1}:slot==1?new int[]{2}:new int[]{0,1,2};
        for(int meal:selected){
            LinearLayout card=col(0xFFFFFFFF,20,15);add(content,card);
            add(card,text(icons[meal]+"  "+mealNames[meal],19,ink,true));space(card,10);
            for(int j=0;j<names.length;j++){
                LinearLayout plate=col(j==0?0xFFEAF5EE:0xFFFFEFE4,14,13);add(card,plate);
                add(plate,text(names[j],13,j==0?green:orange,true));space(plate,3);
                if(PlanStore.linkedLunch(this,j)&&meal!=0){add(plate,text(meal==1?"গত রাতের রান্না":"আগামীকালের দুপুরের জন্যও",12,muted,false));space(plate,3);}add(plate,text(menus[meal*2+j],17,ink,true));
                if(j+1<names.length)space(card,9);
            }
            space(content,13);
        }
        Button open=button("পুরো দিনের মেনু",green,0xFFFFFFFF);
        open.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_calendar_plain,0,0,0);
        open.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        open.setCompoundDrawablePadding(dp(6));add(content,open);
        open.setOnClickListener(v->{
            Intent main=new Intent(this,KitchenActivity.class).putExtra(KitchenReminder.DATE_EXTRA,date.toString())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(main);finish();
        });
        space(content,9);
        Button close=button("বন্ধ করো",0xFFF1E7DE,ink);add(content,close);close.setOnClickListener(v->finish());
        setContentView(scroll);
        // Only clear the notification when the detail screen has actually rendered.
        if(id==6999||(id>=6100&&id<=6102)){
            final int seen=id;
            scroll.post(()->getSystemService(NotificationManager.class).cancel(seen));
        }
    }
}
