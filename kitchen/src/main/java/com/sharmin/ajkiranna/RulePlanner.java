package com.sharmin.ajkiranna;

import java.io.*;
import java.text.Normalizer;
import java.util.*;

/** Pure Java, deterministic offline menu generator. No network or AI dependency. */
final class RulePlanner {
    static final String[] EXCLUSION_LABELS={"ডিম","দুধ ও দুগ্ধজাত","গম/আটা","মাছ","চিংড়ি","সয়া","বাদাম/চিনাবাদাম","তিল","সরিষা","টমেটো","মরিচ","পেঁয়াজ","রসুন","ডাল/ছোলা/বিনস"};
    static final String[][] EXCLUSION_TERMS={
      {"ডিম"},{"দুধ","দই","ছানা","পনির","ঘি","মাখন"},{"আটা","ময়দা","সুজি","পাউরুটি","গম"},
      {"মাছ"},{"চিংড়ি","কাঁকড়া"},{"সয়া","টোফু"},{"বাদাম"},{"তিল"},{"সরিষা"},{"টমেটো"},{"মরিচ"},{"পেঁয়াজ"},{"রসুন"},{"ডাল","ছোলা","রাজমা","বিনস"}
    };
    static final String[] DIETS={"সব খাবার","মাছ, ডিম, দুধ (মাংস নয়)","ডিম-দুধসহ নিরামিষ","শুধু উদ্ভিদজাত"};
    static final String[] STYLES={"কম ঝাল ও তেল","নিয়মিত রান্না"};
    static final String[] STAPLES={"ভাত ও রুটি দুটোই","ভাত","রুটি"};
    static final String[] BUDGETS={"সাশ্রয়ী","মাঝারি","সব ধরনের"};
    static final String[] TIMES={"২০ মিনিটের মধ্যে","৪০ মিনিটের মধ্যে","৬০ মিনিটের মধ্যে"};
    static final int[] TIME_VALUES={20,40,60};
    static final class Dish{
      final String meal,title,protein,style,family; final List<String> ingredients; final int budget,minutes;
      Dish(String meal,String title,List<String> ingredients,String protein,String style,int budget,int minutes,String family){
        this.meal=meal;this.title=title;this.ingredients=Collections.unmodifiableList(new ArrayList<>(ingredients));this.protein=protein;this.style=style;this.budget=budget;this.minutes=minutes;this.family=family;
      }
    }
    static final class Preference{
      final String label;final int diet,style,staple,budget,maxMinutes,excluded;final String custom; final boolean carryDinner;
      Preference(String label,int diet,int style,int staple,int budget,int maxMinutes,int excluded,String custom){
        this(label,diet,style,staple,budget,maxMinutes,excluded,custom,false);
      }
      Preference(String label,int diet,int style,int staple,int budget,int maxMinutes,int excluded,String custom,boolean carryDinner){
        this.carryDinner=carryDinner;this.label=label;this.diet=diet;this.style=style;this.staple=staple;this.budget=budget;this.maxMinutes=maxMinutes;this.excluded=excluded;this.custom=custom;
      }
    }
    static final class Pick{
      final Dish dish;final String title;final List<String> ingredients;final boolean spicy;
      Pick(Dish dish,String title,List<String> ingredients,boolean spicy){this.dish=dish;this.title=title;this.ingredients=Collections.unmodifiableList(new ArrayList<>(ingredients));this.spicy=spicy;}
    }
    static final class Result{
      final String[][] menus=new String[28][6]; final String[] groceries=new String[4];
      final Pick[][] picks=new Pick[28][6];final Preference[] preferences;final int[] breakfastCounts,mainCounts;
      Result(Preference[] p){preferences=p;breakfastCounts=new int[p.length];mainCounts=new int[p.length];}
    }
    static List<Dish> read(Reader reader)throws IOException{
      List<Dish> out=new ArrayList<>();try(BufferedReader r=new BufferedReader(reader)){
        String line;while((line=r.readLine())!=null){
          if(line.trim().isEmpty()||line.startsWith("#"))continue;
          String[] t=line.split("\\|",-1);
          if(t.length!=8)throw new IOException("Invalid food database row");
          List<String> ingredients=new ArrayList<>();for(String i:t[2].split(","))if(!i.trim().isEmpty())ingredients.add(i.trim());
          int cost=Integer.parseInt(t[5]),minutes=Integer.parseInt(t[6]);
          if(ingredients.isEmpty()||cost<1||cost>3||minutes<1||!Arrays.asList("B","M").contains(t[0])||!Arrays.asList("A","L","R").contains(t[4]))throw new IOException("Invalid food database value");
          out.add(new Dish(t[0],t[1],ingredients,t[3],t[4],cost,minutes,t[7]));
        }
      }return out;
    }
    private static String norm(String s){return Normalizer.normalize(s==null?"":s.trim(),Normalizer.Form.NFC).toLowerCase(Locale.ROOT);}
    private static String alias(String term){
      switch(norm(term)){
        case "egg":case "eggs":return "ডিম";case "milk":return "দুধ";case "dairy":return "দুগ্ধজাত";case "fish":return "মাছ";case "shrimp":case "prawn":return "চিংড়ি";case "wheat":return "গম";case "onion":return "পেঁয়াজ";case "garlic":return "রসুন";case "tomato":return "টমেটো";case "chicken":return "মুরগি";case "rice":return "চাল";case "soy":return "সয়া";case "nuts":case "nut":return "বাদাম";case "sesame":return "তিল";case "chili":case "chilli":return "মরিচ";default:return norm(term);
      }
    }
    static List<String> customTerms(String s){
      List<String> out=new ArrayList<>();if(s==null)return out;for(String raw:s.split("[,，;،\n]+")){String t=alias(raw);if(!t.isEmpty()&&!out.contains(t))out.add(t);}
      return out;
    }
    private static boolean contains(List<String> ingredients,String term){
      for(String ingredient:ingredients)if(norm(ingredient).contains(norm(term)))return true;return false;
    }
    private static boolean any(List<String> ingredients,String[] terms){for(String t:terms)if(contains(ingredients,t))return true;return false;}
    static boolean allowed(Pick candidate,Preference p){
      Dish d=candidate.dish;
      if(d.budget>p.budget||d.minutes>p.maxMinutes)return false;
      if(p.style==0&&(d.style.equals("R")||candidate.spicy))return false;
      if(p.diet>=1&&(d.protein.equals("chicken")||d.protein.equals("meat")))return false;
      if(p.diet>=2&&(d.protein.equals("fish")||d.protein.equals("shellfish")))return false;
      if(p.diet>=3&&(any(candidate.ingredients,EXCLUSION_TERMS[0])||any(candidate.ingredients,EXCLUSION_TERMS[1])))return false;
      for(int j=0;j<EXCLUSION_TERMS.length;j++)if((p.excluded&(1<<j))!=0&&any(candidate.ingredients,EXCLUSION_TERMS[j]))return false;
      for(String term:customTerms(p.custom)){
        if(customMatch(candidate.ingredients,term))return false;
      }
      return true;
    }
    private static boolean customMatch(List<String> ingredients,String term){
      if(term.equals("গম"))return any(ingredients,EXCLUSION_TERMS[2]);
      if(term.equals("দুগ্ধজাত"))return any(ingredients,EXCLUSION_TERMS[1]);
      return contains(ingredients,term);
    }
    private static void validateCustom(List<Dish> source,Preference p){
      List<String> universe=new ArrayList<>(Arrays.asList("চাল","আটা","মরিচ","জিরা","ধনে"));
      for(Dish d:source)universe.addAll(d.ingredients);
      for(String term:customTerms(p.custom)){
        boolean known=customMatch(universe,term);
        if(!known)throw new IllegalArgumentException(p.label+": '"+term+"' উপকরণটি ডেটাবেজে শনাক্ত হয়নি। পরিচিত নাম লিখুন অথবা অপশন থেকে নির্বাচন করুন।");
      }
    }
    static List<Pick> candidates(List<Dish> source,Preference p,boolean breakfast){
      List<Pick> out=new ArrayList<>();
      for(Dish d:source){
        if(breakfast!=d.meal.equals("B"))continue;
        String[] staples=breakfast?new String[]{""}:p.staple==1?new String[]{"ভাত"}:p.staple==2?new String[]{"রুটি"}:new String[]{"ভাত","রুটি"};
        for(String staple:staples){
          List<String> ingredients=new ArrayList<>(d.ingredients);String prefix="";
          if(!staple.isEmpty()){prefix=staple+" + ";ingredients.add(staple.equals("ভাত")?"চাল":"আটা");}
          String normal=prefix+d.title;
          if(p.style==0&&d.style.equals("A"))normal+=" (কম তেল-মসলা)";
          Pick basic=new Pick(d,normal,ingredients,d.style.equals("R"));
          if(allowed(basic,p))out.add(basic);
          if(!breakfast&&p.style==1&&d.style.equals("A")){
            List<String> spicy=new ArrayList<>(ingredients);spicy.add("মরিচ");spicy.add("জিরা");spicy.add("ধনে");
            Pick variation=new Pick(d,prefix+d.title+" (ঝাল মসলা)",spicy,true);
            if(allowed(variation,p))out.add(variation);
          }
        }
      }
      return out;
    }
    private static Pick choose(List<Pick> choices,Map<String,Integer> counts,Map<String,Integer> familyCounts,List<String> recent,String prevProtein,Pick shared,Preference p,Random rng){
      Pick best=null;double scoreBest=Double.MAX_VALUE;
      for(Pick c:choices){
        double value=counts.getOrDefault(c.title,0)*65.0+familyCounts.getOrDefault(c.dish.family,0)*7.0+rng.nextDouble()*10;
        int found=recent.lastIndexOf(c.title);if(found>=0)value+=160-(recent.size()-1-found)*16;
        if(c.dish.protein.equals(prevProtein))value+=19;
        if(shared!=null&&shared.dish.family.equals(c.dish.family))value-=35;
        if(p.style==1&&!c.spicy&&c.dish.style.equals("A"))value+=7;
        if(value<scoreBest){best=c;scoreBest=value;}
      }
      counts.put(best.title,counts.getOrDefault(best.title,0)+1);familyCounts.put(best.dish.family,familyCounts.getOrDefault(best.dish.family,0)+1);
      recent.add(best.title);if(recent.size()>6)recent.remove(0);return best;
    }
    static Result generate(List<Dish> source,Preference[] preferences,long seed){
      if(preferences.length<1||preferences.length>2)throw new IllegalArgumentException("একটি বা দুটি খাবারের গ্রুপ নির্বাচন করুন।");
      Result result=new Result(preferences);List<List<Pick>> breakfasts=new ArrayList<>(),mains=new ArrayList<>();
      List<Map<String,Integer>> counts=new ArrayList<>(),familyCounts=new ArrayList<>();List<List<String>> recent=new ArrayList<>();
      String[] prevProtein=new String[preferences.length];
      for(int i=0;i<preferences.length;i++){
        Preference p=preferences[i];validateCustom(source,p);
        List<Pick> b=candidates(source,p,true),m=candidates(source,p,false);
        if(b.isEmpty()||m.isEmpty())throw new IllegalArgumentException(p.label+"-এর জন্য "+(b.isEmpty()?"সকালের নাস্তা":"দুপুর/রাতের খাবার")+" মিলছে না। কোনো নিষেধ স্বয়ংক্রিয়ভাবে বাদ দেওয়া হয়নি। সময়, বাজেট বা খাবারের অপশন পর্যালোচনা করুন।");
        breakfasts.add(b);mains.add(m);result.breakfastCounts[i]=b.size();result.mainCounts[i]=m.size();counts.add(new HashMap<>());familyCounts.add(new HashMap<>());recent.add(new ArrayList<>());
      }
      Random rng=new Random(seed);
      List<LinkedHashSet<String>> shopping=new ArrayList<>();for(int w=0;w<4;w++)shopping.add(new LinkedHashSet<>());
      for(int row=0;row<28;row++){
        Arrays.fill(result.menus[row],"");
        for(int meal=0;meal<3;meal++){
          Pick shared=null;
          for(int person=0;person<preferences.length;person++){
            if(meal==1&&preferences[person].carryDinner)continue;
            Pick pick=choose(meal==0?breakfasts.get(person):mains.get(person),counts.get(person),familyCounts.get(person),recent.get(person),prevProtein[person],shared,preferences[person],rng);
            result.picks[row][meal*2+person]=pick;result.menus[row][meal*2+person]=pick.title;
            prevProtein[person]=pick.dish.protein;
            if(person==0)shared=pick;
          }
        }
      }
      // A linked lunch is exactly yesterday's dinner, across week/month-cycle boundaries.
      for(int row=0;row<28;row++)for(int person=0;person<preferences.length;person++){
        if(preferences[person].carryDinner){
          Pick dinner=result.picks[(row+27)%28][4+person];
          result.picks[row][2+person]=dinner;result.menus[row][2+person]=dinner.title;
        }
        for(int meal=0;meal<3;meal++)shopping.get(row/7).addAll(result.picks[row][meal*2+person].ingredients);
      }
      for(int w=0;w<4;w++)result.groceries[w]=String.join(", ",shopping.get(w));
      return result;
    }
}
