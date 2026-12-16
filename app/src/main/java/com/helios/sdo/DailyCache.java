package com.helios.sdo;

import android.content.Context;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.cache.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.net.Uri;

@UnstableApi
final class DailyCache {
    private static DailyCache instance;
    private final android.content.SharedPreferences prefs;
    private final Object[] locks = new Object[8];
    private final File tempDir;
    private static final java.util.List<String> WAVES=java.util.Arrays.asList("0193","0304","0171","0211","0131","0335","0094","HMIIC");
    final SimpleCache cache;
    final CacheDataSource.Factory factory;
    private DailyCache(Context context) {
        Context c = context.getApplicationContext();
        tempDir = c.getCacheDir();
        prefs = c.getSharedPreferences("solar_versions", Context.MODE_PRIVATE);
        for(int i=0;i<locks.length;i++) locks[i]=new Object();
        cache = new SimpleCache(new File(c.getFilesDir(), "solar-cache"),
                new NoOpCacheEvictor(), new StandaloneDatabaseProvider(c));
        factory = new CacheDataSource.Factory().setCache(cache)
                .setUpstreamDataSourceFactory(null)
                .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE);
    }
    static synchronized DailyCache get(Context c) {
        if (instance == null) instance = new DailyCache(c);
        return instance;
    }
    static String day() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    static String url(String wave) { return "https://sdo.gsfc.nasa.gov/assets/img/latest/mpeg/latest_512_" + wave + ".mp4"; }
    static String key(String wave, String day) { return "512/" + wave + "/" + day; }
    boolean complete(String key) {
        if (key == null) return false;
        long length = ContentMetadata.getContentLength(cache.getContentMetadata(key));
        return length > 0 && cache.isCached(key, 0, length);
    }
    String previous(String wave) {
        String saved=prefs.getString(wave+".key",null);
        if(complete(saved)) return saved;
        String best = null;
        for (String k : cache.getKeys()) {
            if (k.startsWith("512/" + wave + "/") && !k.contains("/version-") && complete(k) && (best == null || k.compareTo(best) > 0)) best = k;
        }
        return best;
    }
    private static final String TAG = "Helios";
    private static final class Remote {
        final String validator; final long length;
        Remote(java.net.HttpURLConnection c) {
            String e=c.getHeaderField("ETag"), m=c.getHeaderField("Last-Modified");
            validator=e!=null&&!e.isEmpty()?"etag:"+e:m!=null&&!m.isEmpty()?"modified:"+m:"";
            long n=-1; try { n=Long.parseLong(c.getHeaderField("Content-Length")); } catch(Exception ignored) {}
            length=n;
        }
    }
    private java.net.HttpURLConnection connect(String wave,String method) throws java.io.IOException {
        java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(url(wave)).openConnection();
        c.setRequestMethod(method); c.setConnectTimeout(15000); c.setReadTimeout(30000);
        c.setUseCaches(false); c.setRequestProperty("Cache-Control","no-cache, max-age=0");
        c.setRequestProperty("Pragma","no-cache"); c.setRequestProperty("Accept-Encoding","identity");
        return c;
    }
    private Remote head(String wave) throws java.io.IOException {
        java.net.HttpURLConnection c=connect(wave,"HEAD");
        try { if(c.getResponseCode()!=200) throw new java.io.IOException("HEAD HTTP "+c.getResponseCode()); return new Remote(c); }
        finally { c.disconnect(); }
    }
    interface DownloadControl { boolean cancelled(); void setWriter(CacheWriter writer); }
    String update(String wave, String playing, DownloadControl control) throws Exception {
        synchronized(locks[WAVES.indexOf(wave)]) {
            if(control.cancelled()) return null;
            String old=previous(wave);
            // Keep both the current playback and the last committed version.
            if(old!=null) prune(wave,old,playing);
            for(int attempt=1;attempt<=3 && !control.cancelled();attempt++) {
                String target=key(wave,"version-"+java.util.UUID.randomUUID());
                boolean committed=false; File temp=null;
                try {
                    android.util.Log.i(TAG,wave+" HEAD attempt "+attempt+"/3");
                    Remote before=head(wave);
                    if(!before.validator.isEmpty() && complete(old) && old.equals(prefs.getString(wave+".key",null)) && before.validator.equals(prefs.getString(wave+".validator",null))) {
                        android.util.Log.i(TAG,wave+" unchanged "+before.validator); return old;
                    }
                    if(control.cancelled()) return null;
                    temp=File.createTempFile("helios-", ".mp4", tempDir);
                    java.net.HttpURLConnection c=connect(wave,"GET");
                    Remote actual; long count=0;
                    try {
                        if(c.getResponseCode()!=200) throw new java.io.IOException("GET HTTP "+c.getResponseCode());
                        actual=new Remote(c);
                        if(!before.validator.isEmpty()&&!before.validator.equals(actual.validator)) throw new java.io.IOException("HEAD/GET validator mismatch: "+before.validator+" / "+actual.validator);
                        if(before.length>0&&actual.length>0&&before.length!=actual.length) throw new java.io.IOException("HEAD/GET size mismatch");
                        android.util.Log.i(TAG,wave+" downloading "+actual.validator+" bytes="+actual.length);
                        try(java.io.InputStream in=c.getInputStream(); java.io.OutputStream out=new java.io.FileOutputStream(temp)) {
                            byte[] buf=new byte[65536]; int n;
                            while((n=in.read(buf))!=-1) { if(control.cancelled()||Thread.currentThread().isInterrupted()) return null; out.write(buf,0,n); count+=n; }
                        }
                    } finally { c.disconnect(); }
                    if(count<=0||(actual.length>0&&count!=actual.length)||(before.length>0&&count!=before.length)) throw new java.io.IOException("Incomplete download: "+count);
                    if(control.cancelled()) return null;
                    CacheDataSource.Factory local=new CacheDataSource.Factory().setCache(cache)
                        .setUpstreamDataSourceFactory(()->new androidx.media3.datasource.FileDataSource()).setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE);
                    CacheWriter job=new CacheWriter(local.createDataSource(),new DataSpec.Builder().setUri(Uri.fromFile(temp)).setKey(target).build(),null,null);
                    control.setWriter(job); if(control.cancelled()) return null; job.cache();
                    if(control.cancelled()) return null;
                    if(!complete(target)||ContentMetadata.getContentLength(cache.getContentMetadata(target))!=count) throw new java.io.IOException("Cache verification failed");
                    committed=prefs.edit().putString(wave+".key",target).putString(wave+".validator",actual.validator).commit();
                    if(!committed) throw new java.io.IOException("Metadata commit failed");
                    android.util.Log.i(TAG,wave+" cache updated bytes="+count); return target;
                } catch(Exception e) {
                    if(control.cancelled()||Thread.currentThread().isInterrupted()) return null;
                    android.util.Log.w(TAG,wave+" update attempt "+attempt+" failed",e);
                } finally { control.setWriter(null); if(!committed) cache.removeResource(target); if(temp!=null) temp.delete(); }
                if(attempt<3 && !control.cancelled()) {
                    android.util.Log.i(TAG,wave+" retrying in background");
                    try { Thread.sleep(attempt*5000L); } catch(InterruptedException e) { Thread.currentThread().interrupt(); return null; }
                }
            }
            android.util.Log.w(TAG,wave+" retaining previous cache"); return old;
        }
    }
    MediaItem item(String wave, String key) {
        return new MediaItem.Builder().setUri(url(wave)).setCustomCacheKey(key).build();
    }
    CacheWriter writer(String wave, String key) {
        return new CacheWriter(factory.createDataSource(), new DataSpec.Builder()
                .setUri(Uri.parse(url(wave))).setKey(key).build(), null, null);
    }
    void prune(String wave, String keep, String pending) {
        for (String k : cache.getKeys()) {
            if (k.startsWith("512/" + wave + "/") && !k.equals(keep) && !k.equals(pending)) cache.removeResource(k);
            if ("HMIIC".equals(wave) && (k.startsWith("1024/HMIIC/") || k.startsWith("512/1600/"))) cache.removeResource(k);
        }
    }
}
