package com.helios.sdo;
import android.content.Context;
import java.util.Arrays;
import java.util.HashSet;
final class LayoutOrder {
 private static final String[] DEFAULT={"0193","0304","0171","0211","0131","0335","0094","HMIIC"};
 static String label(String w){return w.equals("HMIIC")?"HMI Intensitygram":"AIA "+Integer.parseInt(w)+" Å";}
 static String[] defaults(){return DEFAULT.clone();}
 static String[] load(Context c){String[] a=c.getSharedPreferences("helios_layout",0).getString("order","").split(",");for(int i=0;i<a.length;i++)if(a[i].equals("1600"))a[i]="HMIIC";return a.length==8 && new HashSet<>(Arrays.asList(a)).equals(new HashSet<>(Arrays.asList(DEFAULT)))?a:defaults();}
 static void save(Context c,String[] a){c.getSharedPreferences("helios_layout",0).edit().putString("order",android.text.TextUtils.join(",",a)).apply();}
}
