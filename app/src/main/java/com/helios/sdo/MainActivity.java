package com.helios.sdo;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
 private String[] order;
 private int selected=-1;
 private final LinearLayout[] tiles=new LinearLayout[8];
 private final ImageView[] images=new ImageView[8];
 private final TextView[] labels=new TextView[8];
 private final Map<String,Bitmap> photos=new HashMap<>();
 
 private TextView hint;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);return t;}
 @Override public void onCreate(Bundle b){super.onCreate(b);order=LayoutOrder.load(this);getWindow().getDecorView().setSystemUiVisibility(5894);
 LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(24),dp(10),dp(24),dp(10));root.setBackgroundColor(0xff181818);
 LinearLayout brand=new LinearLayout(this);brand.setGravity(Gravity.CENTER);ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.helios_icon);brand.addView(logo,new LinearLayout.LayoutParams(dp(42),dp(42)));brand.addView(text(getString(R.string.helios_name)+" v"+BuildConfig.VERSION_NAME,22));root.addView(brand);root.addView(text(getString(R.string.helios_tagline),14));hint=text("Select a wavelength, then select another to swap",14);root.addView(hint);
 for(int r=0;r<2;r++){LinearLayout row=new LinearLayout(this);root.addView(row,new LinearLayout.LayoutParams(-1,0,1));for(int col=0;col<4;col++){final int i=r*4+col;LinearLayout tile=new LinearLayout(this);tiles[i]=tile;tile.setId(View.generateViewId());tile.setOrientation(1);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(5),dp(4),dp(5),dp(4));tile.setFocusable(true);tile.setClickable(true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(tile,lp);
 ImageView im=new ImageView(this);images[i]=im;im.setScaleType(ImageView.ScaleType.FIT_CENTER);tile.addView(im,new LinearLayout.LayoutParams(-1,0,1));labels[i]=text("",16);tile.addView(labels[i]);tile.setOnFocusChangeListener((v,f)->paint(i));tile.setOnClickListener(v->choose(i));}}
 LinearLayout buttons=new LinearLayout(this);buttons.setGravity(Gravity.CENTER);Button reset=new Button(this);reset.setId(View.generateViewId());reset.setText("Reset layout");buttons.addView(reset);Button enhance=new Button(this);enhance.setText("Sharpening");enhance.setId(View.generateViewId());buttons.addView(enhance);enhance.setOnClickListener(v->Enhancement.show(this));Button activate=new Button(this);activate.setId(View.generateViewId());activate.setText("Set as default screensaver");buttons.addView(activate);activate.setOnClickListener(v->activateScreensaver());Button test=new Button(this);test.setId(View.generateViewId());test.setText("Test Screensaver");buttons.addView(test);for(Button button:new Button[]{reset,enhance,activate,test}) { styleButton(button); button.setSingleLine(true); button.setEllipsize(null); button.setAllCaps(true); button.setTextSize(11); button.setMinWidth(0); button.setMinimumWidth(0); button.setMinHeight(0); button.setMinimumHeight(0); button.setPadding(dp(8),dp(2),dp(8),dp(2)); LinearLayout.LayoutParams bp=(LinearLayout.LayoutParams)button.getLayoutParams(); bp.height=dp(36); bp.setMargins(dp(3),dp(3),dp(3),dp(3)); button.setLayoutParams(bp); }root.addView(buttons);reset.setOnClickListener(v->{order=LayoutOrder.defaults();selected=-1;LayoutOrder.save(this,order);render();});test.setOnClickListener(v->{selected=-1;render();startActivity(new Intent(this,PreviewActivity.class));});
 for(int i=0;i<8;i++){if(i%4>0)tiles[i].setNextFocusLeftId(tiles[i-1].getId());if(i%4<3)tiles[i].setNextFocusRightId(tiles[i+1].getId());if(i>=4)tiles[i].setNextFocusUpId(tiles[i-4].getId());tiles[i].setNextFocusDownId(i<4?tiles[i+4].getId():(new int[]{reset.getId(),enhance.getId(),activate.getId(),test.getId()}[i%4]));}reset.setNextFocusUpId(tiles[4].getId());enhance.setNextFocusUpId(tiles[5].getId());activate.setNextFocusUpId(tiles[6].getId());test.setNextFocusUpId(tiles[7].getId());setContentView(root);render();tiles[0].requestFocus();}
 private GradientDrawable buttonBackground(int fill,int border){
  GradientDrawable bg=new GradientDrawable();bg.setColor(fill);bg.setCornerRadius(dp(5));bg.setStroke(dp(2),border);return bg;
 }
 private void styleButton(Button button){
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},buttonBackground(0xffcc8f00,Color.WHITE));
  states.addState(new int[]{android.R.attr.state_focused},buttonBackground(0xffffb300,Color.WHITE));
  states.addState(new int[]{},buttonBackground(0xffffb300,0xffffb300));
  button.setBackgroundTintList(null);button.setBackground(states);button.setTextColor(Color.BLACK);
  button.setPadding(dp(12),dp(6),dp(12),dp(6));
  if(button.getParent() instanceof LinearLayout && button.getLayoutParams() instanceof LinearLayout.LayoutParams){
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)button.getLayoutParams();lp.setMargins(dp(4),dp(4),dp(4),dp(4));button.setLayoutParams(lp);
  }
 }
 private void activateScreensaver(){
  try { startActivity(new Intent(android.provider.Settings.ACTION_DREAM_SETTINGS)); }
  catch (android.content.ActivityNotFoundException | SecurityException e) {
   final String github = "https://github.com/Utherellus/HELIOS-SDO-Screensaver";
   TextView message = new TextView(this);
   message.setPadding(dp(24), dp(12), dp(24), dp(8));
   message.setTextSize(16);
   message.setText("Your TV does not expose the Android screensaver selection screen. You can still use Test Screensaver for manual playback. No special permissions are required for manual playback.\n\nAn optional ADB method for setting Helios as the default screensaver will be documented on our GitHub page:\n" + github);
   android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
       .setTitle("Screensaver settings unavailable")
       .setView(message)
       .setNeutralButton("Open GitHub", null)
       .setPositiveButton("OK", null).create();
   android.text.SpannableString link = new android.text.SpannableString(message.getText());
   link.setSpan(new android.text.style.ClickableSpan() {
    @Override public void onClick(View widget) { openGithub(github); }
   }, link.length()-github.length(), link.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
   message.setText(link);
   message.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
   dialog.show();
   styleButton(dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL));
   styleButton(dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE));
   dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> openGithub(github));
   dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).requestFocus();
  }
 }
 private void openGithub(String url){
  try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))); }
  catch (android.content.ActivityNotFoundException | SecurityException e) {
   new android.app.AlertDialog.Builder(this).setTitle("Browser unavailable")
    .setMessage("Open this address on your phone or computer:\n" + url)
    .setPositiveButton("OK", null).show();
  }
 }
 private void choose(int i){if(selected<0)selected=i;else{String tmp=order[i];order[i]=order[selected];order[selected]=tmp;selected=-1;LayoutOrder.save(this,order);}render();}
 private void paint(int i){GradientDrawable bg=new GradientDrawable();bg.setColor(0xff262626);bg.setCornerRadius(dp(8));bg.setStroke(dp(tiles[i].hasFocus()||selected==i?3:1),selected==i?0xffffb300:tiles[i].hasFocus()?Color.WHITE:0xff484848);tiles[i].setBackground(bg);}
 private void render(){hint.setText(selected<0?"Select a wavelength, then select another to swap":"Selected "+LayoutOrder.label(order[selected])+" — choose destination");for(int i=0;i<8;i++){String w=order[i];labels[i].setText(LayoutOrder.label(w)+(selected==i?" • Selected":""));tiles[i].setContentDescription(labels[i].getText());Bitmap b=photos.get(w);if(b==null){int id=getResources().getIdentifier("sun_"+w.toLowerCase(Locale.US),"drawable",getPackageName());if(id!=0){b=BitmapFactory.decodeResource(getResources(),id);photos.put(w,b);}}images[i].setImageBitmap(b!=null?b:placeholder(w));paint(i);}}
 private Bitmap placeholder(String w){Bitmap b=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);String[] waves=LayoutOrder.defaults();int[] colors={0xffff7950,0xffff2545,0xffffbf55,0xffd56bff,0xff38cce5,0xff397cff,0xff43d85d,0xffe8dca0};p.setColor(colors[Arrays.asList(waves).indexOf(w)]);c.drawCircle(64,64,54,p);return b;}
 @Override public void onBackPressed(){if(selected>=0){selected=-1;render();}else super.onBackPressed();}
 @Override protected void onDestroy(){super.onDestroy();}
}
