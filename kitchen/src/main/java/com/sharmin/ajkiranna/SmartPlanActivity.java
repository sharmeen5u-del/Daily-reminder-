package com.sharmin.ajkiranna;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import java.io.InputStreamReader;
import java.util.*;

public class SmartPlanActivity extends Activity {
    private final int ink=0xFF283247,muted=0xFF637087,cream=0xFFFFF7F1,green=0xFF328E77,orange=0xFFE77A4F;
    private LinearLayout root; private Switch second;
    private GroupForm[] forms=new GroupForm[2];
    private SharedPreferences prefs;
    private static class GroupForm{
        LinearLayout box;EditText name,custom;Spinner diet,style,staple,budget,time;Switch carry;Button exclusion;int mask;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setStatusBarColor(cream);getWindow().setNavigationBarColor(cream);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().getDecorView().setFitsSystemWindows(true);prefs=PlanStore.prefs(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        root=col(cream,0,16);scroll.addView(root);setContentView(scroll);
        LinearLayout hero=col(0xFFDFF2EA,22,18);add(root,hero);
        add(hero,text("✨ নতুন মেনু তৈরি",27,green,true));space(hero,6);
        add(hero,text("নিজের পছন্দ থেকে ৪ সপ্তাহের মেনু",18,ink,true));space(hero,5);
        add(hero,text("অফলাইন • ১ বা ২টি খাবারের গ্রুপ",13,muted,false));
        space(root,14);
        second=new Switch(this);second.setText("আরেকজন/আলাদা খাবারের গ্রুপ যোগ করো");second.setTextSize(15);second.setTextColor(ink);
        second.setChecked(prefs.getInt("personal_group_count",2)==2);padding(second,6,8);add(root,second);space(root,10);
        forms[0]=group(0);forms[1]=group(1);
        forms[1].box.setVisibility(second.isChecked()?View.VISIBLE:View.GONE);
        second.setOnCheckedChangeListener((v,on)->forms[1].box.setVisibility(on?View.VISIBLE:View.GONE));
        LinearLayout note=col(0xFFF8EAD5,16,13);add(root,note);
        add(note,text("খেয়াল রাখো",15,ink,true));space(note,5);
        add(note,text("নির্বাচিত উপকরণ ডেটাবেজ থেকে বাদ দেওয়া হবে। অ্যালার্জির জন্য প্যাকেটের লেবেল, আসল রেসিপি ও রান্নার সময় অন্য উপকরণের সংস্পর্শ যাচাই করো। এটি চিকিৎসা বা অ্যালার্জি নিরাপত্তার নিশ্চয়তা নয়।",13,muted,false));
        space(note,5);add(note,text("খরচ ও রান্নার সময় আনুমানিক। ডাল/ছোলা আগে ভিজিয়ে বা সেদ্ধ করা থাকলে সময় মিলবে।",13,muted,false));
        space(root,15);
        Button generate=button("✨  ৪ সপ্তাহের মেনু তৈরি করো",green,0xFFFFFFFF);add(root,generate);generate.setOnClickListener(v->generate());
        space(root,8);Button cancel=button("ফিরে যাও",0xFFF0E5DD,ink);add(root,cancel);cancel.setOnClickListener(v->finish());space(root,25);
    }
    private GroupForm group(int i){
        GroupForm f=new GroupForm();f.box=col(i==0?0xFFFFFFFF:0xFFFFF0E4,20,15);add(root,f.box);space(root,12);
        add(f.box,text(i==0?"🥗  প্রথম খাবারের গ্রুপ":"🍛  দ্বিতীয় খাবারের গ্রুপ",19,ink,true));space(f.box,7);
        add(f.box,text("নাম / লেবেল",13,muted,true));
        f.name=new EditText(this);f.name.setSingleLine(true);f.name.setTextSize(16);f.name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});f.name.setText(prefs.getString("personal_label_"+i,i==0?"Me":"Husband"));add(f.box,f.name);
        f.diet=selector(f.box,"খাবারের ধরন",RulePlanner.DIETS,prefs.getInt("personal_diet_"+i,0));
        f.style=selector(f.box,"ঝাল ও তেল",RulePlanner.STYLES,prefs.getInt("personal_style_"+i,i==0?0:1));
        f.staple=selector(f.box,"দুপুর ও রাতের প্রধান খাবার",RulePlanner.STAPLES,prefs.getInt("personal_staple_"+i,i==1?1:0));
        f.carry=new Switch(this);f.carry.setText("রাতের রান্না পরের দিন দুপুরে");f.carry.setTextSize(14);f.carry.setTextColor(ink);
        f.carry.setChecked(prefs.getBoolean("personal_carry_"+i,i==1));add(f.box,f.carry);
        f.budget=selector(f.box,"খাবারের বাজেট (আনুমানিক)",RulePlanner.BUDGETS,Math.max(0,prefs.getInt("personal_budget_"+i,i==1?3:2)-1));
        int t=prefs.getInt("personal_time_"+i,i==1?60:40);f.time=selector(f.box,"রান্নার সময় (আনুমানিক)",RulePlanner.TIMES,t<=20?0:t<=40?1:2);
        space(f.box,8);add(f.box,text("যে উপকরণগুলো বাদ দিতে চাও",13,muted,true));
        f.mask=prefs.getInt("personal_exclude_"+i,0);
        f.exclusion=button(exclusionText(f.mask),0xFFF0F2F5,ink);add(f.box,f.exclusion);f.exclusion.setOnClickListener(v->chooseExclusions(f));
        space(f.box,8);add(f.box,text("অন্য উপকরণ (ঐচ্ছিক, কমা দিয়ে লিখো)",13,muted,true));
        f.custom=new EditText(this);f.custom.setTextSize(15);f.custom.setMinLines(1);f.custom.setMaxLines(3);f.custom.setHint("যেমন: বেগুন, খাসির মাংস");f.custom.setText(prefs.getString("personal_custom_"+i,""));add(f.box,f.custom);
        return f;
    }
    private Spinner selector(LinearLayout parent,String caption,String[] values,int index){
        space(parent,9);add(parent,text(caption,13,muted,true));
        Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);s.setSelection(Math.max(0,Math.min(index,values.length-1)));
        s.setMinimumHeight(dp(46));padding(s,8,6);s.setBackground(bg(0xFFF5F2F1,10));add(parent,s);return s;
    }
    private String exclusionText(int mask){
        if(mask==0)return "উপকরণ নির্বাচন করো";
        List<String> included=new ArrayList<>();
        for(int i=0;i<RulePlanner.EXCLUSION_LABELS.length;i++)if((mask&(1<<i))!=0)included.add(RulePlanner.EXCLUSION_LABELS[i]);
        return included.size()+"টি বাদ: "+String.join(", ",included);
    }
    private void chooseExclusions(GroupForm f){
        boolean[] checked=new boolean[RulePlanner.EXCLUSION_LABELS.length];
        for(int i=0;i<checked.length;i++)checked[i]=(f.mask&(1<<i))!=0;
        new AlertDialog.Builder(this).setTitle("বাদ দেওয়ার উপকরণ").setMultiChoiceItems(RulePlanner.EXCLUSION_LABELS,checked,(d,i,on)->checked[i]=on)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{int mask=0;for(int i=0;i<checked.length;i++)if(checked[i])mask|=1<<i;f.mask=mask;f.exclusion.setText(exclusionText(mask));}).show();
    }
    private RulePlanner.Preference preference(GroupForm f,int i){
        String name=f.name.getText().toString().trim();if(name.isEmpty())name=i==0?"Me":"Family";
        return new RulePlanner.Preference(name,f.diet.getSelectedItemPosition(),f.style.getSelectedItemPosition(),
            f.staple.getSelectedItemPosition(),f.budget.getSelectedItemPosition()+1,RulePlanner.TIME_VALUES[f.time.getSelectedItemPosition()],
            f.mask,f.custom.getText().toString().trim(),f.carry.isChecked());
    }
    private void generate(){
        try{
            RulePlanner.Preference[] selected=second.isChecked()?new RulePlanner.Preference[]{preference(forms[0],0),preference(forms[1],1)}:new RulePlanner.Preference[]{preference(forms[0],0)};
            List<RulePlanner.Dish> catalog=RulePlanner.read(new InputStreamReader(getAssets().open("dishes.txt"),"UTF-8"));
            RulePlanner.Result result=RulePlanner.generate(catalog,selected,System.currentTimeMillis());
            preview(result,catalog.size());
        }catch(IllegalArgumentException e){
            new AlertDialog.Builder(this).setTitle("মেনু তৈরি হয়নি").setMessage(e.getMessage()).setPositiveButton("অপশন ঠিক করি",null).show();
        }catch(Exception e){
            new AlertDialog.Builder(this).setTitle("মেনু তৈরি হয়নি").setMessage("খাবারের তালিকা পড়তে সমস্যা হয়েছে। আগের কোনো মেনু পরিবর্তন হয়নি।").setPositiveButton("ঠিক আছে",null).show();
        }
    }
    private void preview(RulePlanner.Result result,int count){
        LinearLayout body=col(cream,0,14);ScrollView scroll=new ScrollView(this);scroll.addView(body);
        add(body,text("২৮ দিন • ৩ বেলা • "+result.preferences.length+" গ্রুপ",19,green,true));space(body,6);
        add(body,text(count+"টি মূল খাবার থেকে তোমার নির্বাচনের সঙ্গে মিলিয়ে মেনু তৈরি হয়েছে। কোনো নিষেধ শিথিল করা হয়নি। সীমিত অপশনে কিছু খাবার পুনরাবৃত্তি হতে পারে।",13,muted,false));
        space(body,7);add(body,text("নতুন মেনু সেভ করলে বর্তমান ৪ সপ্তাহের মেনু, এডিট ও বাজারের তালিকা বদলে যাবে। রিমাইন্ডারের সময় ও On/Off অপরিবর্তিত থাকবে।",14,orange,true));
        space(body,10);
        String[] names={"সকালের নাস্তা","দুপুরের খাবার","রাতের খাবার"};
        for(int meal=0;meal<3;meal++){
            LinearLayout card=col(0xFFFFFFFF,15,12);add(body,card);add(card,text(names[meal],15,ink,true));space(card,4);
            for(int i=0;i<result.preferences.length;i++){add(card,text(result.preferences[i].label+": "+result.menus[0][meal*2+i],15,ink,false));space(card,3);}
            space(body,8);
        }
        add(body,text("নিচের বাটন দিয়ে বর্তমান মেনু বদলাতে পারো। Cancel করলে আগের মেনু ঠিক থাকবে।",13,muted,false));
        new AlertDialog.Builder(this).setTitle("প্রথম দিনের নমুনা").setView(scroll).setNegativeButton("Cancel",null)
            .setPositiveButton("মেনু বদলাও",(d,w)->{
                if(PlanStore.save(this,result)){setResult(RESULT_OK);finish();}
                else new AlertDialog.Builder(this).setTitle("Save হয়নি").setMessage("আবার চেষ্টা করো।").setPositiveButton("ঠিক আছে",null).show();
            }).show();
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private void padding(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private LinearLayout col(int color,int radius,int spacing){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setBackground(bg(color,radius));padding(l,spacing,spacing);return l;}
    private TextView text(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(true);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private Button button(String name,int color,int fg){Button b=new Button(this);b.setText(name);b.setTextSize(15);b.setTextColor(fg);b.setAllCaps(false);b.setMinHeight(dp(48));b.setBackground(bg(color,14));padding(b,10,9);return b;}
    private void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void space(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
}
