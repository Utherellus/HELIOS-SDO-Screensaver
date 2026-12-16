package com.helios.sdo;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.ui.PlayerView;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.datasource.cache.CacheWriter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import androidx.media3.common.util.UnstableApi;
@UnstableApi
public class SolarGrid extends LinearLayout {
 private final String[] WAVES;
 private final ExoPlayer[] players=new ExoPlayer[8];
 private final PlayerView[] views=new PlayerView[8];
 private final TextView[] labels=new TextView[8];
 private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean running;
 private DailyCache daily;
 private ExecutorService worker;
 private final String[] active = new String[8];
 private final String[] pending = new String[8];
 private final Task[] tasks = new Task[8];
 private static final class Task implements DailyCache.DownloadControl {
   private volatile boolean cancelled;
   private CacheWriter writer;
   public boolean cancelled(){return cancelled;}
   public synchronized void setWriter(CacheWriter w){writer=w;if(cancelled&&w!=null)w.cancel();}
   synchronized void cancel(){cancelled=true;if(writer!=null)writer.cancel();}
 }
 private int generation;
 private boolean switching;
 private boolean started;
 private int checks;
 private long scheduledUtc;
 private final Runnable scheduledCheck=new Runnable(){public void run(){
   if(!running)return;
   long remaining=scheduledUtc-System.currentTimeMillis();
   if(remaining>0){handler.postDelayed(this,remaining);return;}
   // Do not overlap passes or discard a pending, validated update.
   for(int i=0;i<8;i++)if(tasks[i]!=null||pending[i]!=null){handler.postDelayed(this,1000);return;}
   refreshOnce();
   scheduleDailyCheck();
 }};
 private void scheduleDailyCheck(){
   java.util.Calendar utc=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
   long now=utc.getTimeInMillis();
   utc.set(java.util.Calendar.HOUR_OF_DAY,15);utc.set(java.util.Calendar.MINUTE,0);
   utc.set(java.util.Calendar.SECOND,0);utc.set(java.util.Calendar.MILLISECOND,0);
   if(utc.getTimeInMillis()<=now)utc.add(java.util.Calendar.DAY_OF_YEAR,1);
   scheduledUtc=utc.getTimeInMillis();
   handler.postDelayed(scheduledCheck,Math.max(0,scheduledUtc-System.currentTimeMillis()));
 }
 private String label(int i){return LayoutOrder.label(WAVES[i]);}
 public SolarGrid(Context c){super(c);WAVES=LayoutOrder.load(c);setOrientation(VERTICAL);setBackgroundColor(Color.BLACK);setGravity(Gravity.CENTER);
 for(int r=0;r<2;r++){LinearLayout row=new LinearLayout(c);row.setOrientation(HORIZONTAL);addView(row,new LayoutParams(-1,0,1));
 for(int col=0;col<4;col++){int i=r*4+col;LinearLayout tile=new LinearLayout(c);tile.setOrientation(VERTICAL);tile.setGravity(Gravity.CENTER);row.addView(tile,new LayoutParams(0,-1,1));
 PlayerView view=new PlayerView(c);view.setUseController(false);view.setKeepContentOnPlayerReset(true);view.setShutterBackgroundColor(Color.BLACK);
 // Reserve the original weighted video slot, but measure its player as a
 // square and lay it out at the top rather than relying on Media3 gravity.
 FrameLayout slot=new FrameLayout(c){
   @Override protected void onMeasure(int widthSpec,int heightSpec){
     super.onMeasure(widthSpec,heightSpec);
     int side=Math.min(getMeasuredWidth(),getMeasuredHeight());
     int exact=android.view.View.MeasureSpec.makeMeasureSpec(side,android.view.View.MeasureSpec.EXACTLY);
     getChildAt(0).measure(exact,exact);
   }
   @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
     android.view.View child=getChildAt(0);
     int side=child.getMeasuredWidth();int left=(r-l-side)/2;
     child.layout(left,0,left+side,side);
   }
 };
 views[i]=view;slot.addView(view,new FrameLayout.LayoutParams(-1,-1));tile.addView(slot,new LayoutParams(-1,0,1));
 TextView text=new TextView(c);text.setText(label(i));text.setTextColor(Color.rgb(168,139,80));text.setTranslationY(-10f);text.setGravity(Gravity.CENTER);text.setTextSize(14);labels[i]=text;tile.addView(text,new LayoutParams(-1,-2));}}
 }
 public void start(){if(running)return;daily=DailyCache.get(getContext());running=true;checks=0;started=false;switching=false;generation++;worker=Executors.newFixedThreadPool(8);for(int i=0;i<8;i++)create(i);refreshOnce();scheduleDailyCheck();handler.post(sync);}
 private void select(int i, String key){active[i]=key;android.util.Log.i("Helios",WAVES[i]+" switching playback to "+key);ExoPlayer p=players[i];p.setMediaItem(daily.item(WAVES[i],key));p.prepare();}
 private void create(final int i){if(!running)return;
 try {ExoPlayer p=new ExoPlayer.Builder(getContext()).setMediaSourceFactory(new DefaultMediaSourceFactory(daily.factory)).setLoadControl(new DefaultLoadControl.Builder().setBufferDurationsMs(5000,15000,1500,2500).build()).build();players[i]=p;views[i].setPlayer(p);
 p.addListener(new Player.Listener(){ private boolean fallback;@Override public void onPlayerError(PlaybackException e){if(!running||players[i]!=p)return;if(!fallback && android.os.Build.VERSION.SDK_INT>=26 && Enhancement.enabled(getContext())) { fallback=true; try {p.setVideoEffects(java.util.Collections.emptyList());} catch(RuntimeException ignored){} } android.util.Log.w("Helios",WAVES[i]+" local playback error",e);if(active[i]==null)labels[i].setText(label(i)+" • retrying");handler.postDelayed(()->{if(running&&players[i]==p){p.prepare();}},15000);}
 @Override public void onPlaybackStateChanged(int state){if(state==Player.STATE_READY)labels[i].setText(label(i));}});
 String old=daily.previous(WAVES[i]);active[i]=old;if(old!=null)p.setMediaItem(daily.item(WAVES[i],old));if(android.os.Build.VERSION.SDK_INT>=26 && Enhancement.enabled(getContext())) {
 try { p.setVideoEffects(java.util.Collections.singletonList(new SolarSharpen(Enhancement.strength(getContext())/100f))); } catch(RuntimeException ex) { android.util.Log.w("Helios", "Enhancement unavailable", ex); }
 }
 p.setRepeatMode(Player.REPEAT_MODE_OFF);p.setVolume(0);p.setPlaybackSpeed(0.5f);if(active[i]!=null)p.prepare();
 }catch(RuntimeException e){labels[i].setText(label(i)+" • unavailable");if(players[i]!=null){views[i].setPlayer(null);players[i].release();players[i]=null;}final int token=generation;handler.postDelayed(()->{if(running&&generation==token&&players[i]==null)create(i);},15000);}}
 private void refreshOnce(){
   if(!running)return;
   checks++;
   android.util.Log.i("Helios","Update pass "+checks+" for activation "+generation);
   final int token=generation;
   for(int i=0;i<8;i++){
     final int index=i; final String playing=active[i]; final Task task=new Task();tasks[i]=task;pending[i]=null;
     worker.execute(()->{
       String result=null;
       try{result=daily.update(WAVES[index],playing,task);}catch(Exception e){android.util.Log.w("Helios","Update check failed: "+WAVES[index],e);}
       final String key=result;
       handler.post(()->{if(!running||generation!=token||tasks[index]!=task)return;
         tasks[index]=null;
         if(key!=null&&!key.equals(active[index])){pending[index]=key;android.util.Log.i("Helios",WAVES[index]+" queued for playback");}
       });
     });
   }
 }
 private final Runnable sync=new Runnable(){public void run(){if(!running)return;
   ExoPlayer anchor=null;
   boolean ended=false, changed=false;
   for(int i=0;i<8;i++){
     ExoPlayer p=players[i];if(p==null)continue;
     if(pending[i]!=null && active[i]==null){String key=pending[i];pending[i]=null;select(i,key);}
     if(pending[i]!=null)changed=true;
     if(active[i]==null)continue;
     if(p.getPlaybackState()==Player.STATE_READY && anchor==null)anchor=p;
     if(p.getPlaybackState()==Player.STATE_ENDED)ended=true;
   }
   // A failed or buffering tile must never pause healthy players.
   if(ended || (!started && changed)){
     for(int i=0;i<8;i++){
       ExoPlayer p=players[i];if(p==null)continue;
       if(pending[i]!=null){String key=pending[i];pending[i]=null;select(i,key);}
       else if(ended && active[i]!=null && (p.getPlaybackState()==Player.STATE_READY || p.getPlaybackState()==Player.STATE_ENDED))p.seekTo(0);
     }
     anchor=null;
   }
   if(anchor!=null)started=true;
   long position=anchor==null?0:anchor.getCurrentPosition();
   for(int i=0;i<8;i++){
     ExoPlayer p=players[i];if(p==null||active[i]==null)continue;
     if(p.getPlaybackState()==Player.STATE_READY){
       if(anchor!=null && p!=anchor && Math.abs(p.getCurrentPosition()-position)>350){long duration=p.getDuration();p.seekTo(duration>0?Math.min(position,duration-1):position);}
       p.play();
     }
   }
   handler.postDelayed(this,200);
 }};
 public void stop(){running=false;generation++;handler.removeCallbacksAndMessages(null);for(int i=0;i<8;i++){if(tasks[i]!=null){tasks[i].cancel();tasks[i]=null;}pending[i]=null;views[i].setPlayer(null);if(players[i]!=null){players[i].release();players[i]=null;}}if(worker!=null){worker.shutdownNow();worker=null;}}
}
