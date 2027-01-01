package android.content;
public interface SharedPreferences{
 boolean getBoolean(String key,boolean d); int getInt(String key,int d);String getString(String key,String d);
 Editor edit();
 interface Editor{Editor putBoolean(String k,boolean v);Editor putInt(String k,int v);Editor putString(String k,String v);Editor remove(String k);boolean commit();}
}
