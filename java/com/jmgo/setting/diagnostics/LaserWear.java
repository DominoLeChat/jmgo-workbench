package com.jmgo.setting.diagnostics;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Laser hours and dust detection. Uses only the samples that the temperature monitor already takes, so it reads nothing
 * more from the projector. Counting stops while the monitor is off, for example in Stock layout. The hours from before the
 * first count come from Android's own screen-on time, read once.
 */
public final class LaserWear {
    private static final String TAG="JMGO_LASER_WEAR";
    private static final long SAVE_EVERY=300000, REMIND=7, REMIND_AFTER=60000, BOOT=600000, READ_AFTER=90000;
    /** 2026-01-01. The clock can be wrong until the network is up. */
    private static final long CLOCK_OK=1767225600000L;

    private static SharedPreferences store;
    private static Context app;
    private static LaserHours hours;
    private static CoolingTrend trend;
    private static final CoolingSession session=new CoolingSession();
    /** Screen-on time before our first count, -1 while unknown. */
    private static long earlier=-1;
    private static long lastSample=-1, lastSave, awakeSince, wall;
    private LaserWear() {}

    /** Called from App.onCreate. */
    public static synchronized void start(Context c) {
        if (store!=null) return;
        try {
            // The agreement and sign-in screens run in their own processes. Count once.
            if (!c.getPackageName().equals(android.app.Application.getProcessName())) return;
            app=c.getApplicationContext()==null ? c : c.getApplicationContext();
            SharedPreferences p=app.getSharedPreferences("jmgo_laser_wear",Context.MODE_PRIVATE);
            long[] ms=new long[LaserHours.BANDS.length];
            for (int i=0;i<ms.length;i++) ms[i]=p.getLong("ms"+LaserHours.BANDS[i],0);
            hours=new LaserHours(ms);
            trend=CoolingTrend.parse(p.getString("cooling",""),p.getBoolean("dusty",false));
            wall=p.getLong("seen",0);
            earlier=p.getLong("earlier",-1);
            store=p;
            // Away from the start of the app, which is busy enough.
            if (!p.getBoolean("earlier_final",false)) new Handler(Looper.getMainLooper()).postDelayed(
                () -> new Thread(() -> ScreenTimeReader.run(app),"JMGO-ScreenTime").start(),READ_AFTER);
        } catch (RuntimeException e) { Log.w(TAG,"Laser hours not counted",e); }
    }

    /** Called with each sample of the monitor, on its thread. */
    static synchronized void sample(JSONObject data,int[] rgb) {
        if (store==null || data==null || data.has("error")) return;
        try {
            long now=SystemClock.elapsedRealtime(), clock=System.currentTimeMillis();
            // Time off: exact while the process lives, otherwise from the clock and only just after a boot.
            long away=lastSample>=0 ? now-lastSample : wall>0 && clock>wall && now<BOOT ? clock-wall : 0;
            if (lastSample<0 || away>LaserHours.GAP) awakeSince=now;
            if (away>=CoolingSession.COLD) session.coldStart(now);
            boolean slept=lastSample>=0 && away>LaserHours.GAP;
            lastSample=now;
            if (clock>=CLOCK_OK) wall=clock;

            double power=power(data,rgb);
            hours.add(now,power);
            JSONObject t=data.optJSONObject("thermal");
            if (t!=null) cooling(now,data,t,power);
            remind(now);
            if (slept || now-lastSave>=SAVE_EVERY) save(now);
        } catch (RuntimeException e) { Log.w(TAG,"Sample skipped",e); }
    }

    /** The app, or null in the processes that do not count. */
    static synchronized Context context() { return app; }

    /** @param complete false for a source that is known to miss some time: read again at the next start. */
    static synchronized void screenTime(long screen,boolean complete) {
        if (store==null) return;
        earlier=ScreenTime.earlier(earlier,screen,counted());
        store.edit().putLong("earlier",earlier).putBoolean("earlier_final",complete).apply();
        save(SystemClock.elapsedRealtime());
    }

    private static long counted() {
        long total=0;
        for (long ms:hours.times()) total+=ms;
        return total;
    }

    /** The projector goes to sleep. */
    static synchronized void sleep() {
        if (store!=null && lastSample>=0) save(SystemClock.elapsedRealtime());
    }

    /** Percent of the full driver values, 0 when the lasers are off. */
    private static double power(JSONObject data,int[] rgb) {
        // Screen off with sound on: the levels stay readable, but the JMGO service has turned the lasers off.
        if (rgb==null || !data.has("laser_current_pct") || "0".equals(property("jmgo.dlp.enable"))) return 0;
        return LightRecord.level(rgb);
    }

    private static void cooling(long now,JSONObject data,JSONObject t,double power) {
        double coolest=t.optDouble("lens",Double.NaN);
        JSONArray lasers=t.optJSONArray("lasers");
        for (int i=0;lasers!=null && i<lasers.length();i++) {
            double v=lasers.optDouble(i,Double.NaN);
            if (v>0 && !(coolest>0 && coolest<=v)) coolest=v;
        }
        double fan1=data.optDouble("fan1",0), fan2=data.optDouble("fan2",0);
        String mode=null;
        if ("PID".equals(t.optString("fan_mode")) && fan1>0 && fan2>0) {
            JSONObject target=data.optJSONObject("fan_ctl");
            mode=t.optInt("overlap_level")+"/"+(target==null ? -1 : target.optInt("now",-1));
        }
        CoolingPoint p=session.add(now,IrisWear.day(),coolest,mode,power,t.optDouble("laser_max",0),(fan1+fan2)/2);
        if (p==null) return;
        boolean before=trend.dusty();
        trend.add(p);
        // A film may be playing. The first message waits for the next start.
        if (trend.dusty()!=before) store.edit().putLong("reminded",0).apply();
        Log.i(TAG,"Cooling "+p+" · "+trend.status());
        save(now);
    }

    private static void remind(long now) {
        if (!trend.dusty() || now-awakeSince<REMIND_AFTER || now-awakeSince>2*REMIND_AFTER) return;
        long day=IrisWear.day();
        if (day-store.getLong("reminded",0)<REMIND) return;
        store.edit().putLong("reminded",day).apply();
        String text="JMGO cooling · dust likely"+(extra()==null ? "" : ", "+extra()+" % more effort than at the reference")+
            "\nClean the air vents, then reset the reference in Projector health";
        Context c=app;
        new Handler(Looper.getMainLooper()).post(() -> {
            try { Toast.makeText(c,text,Toast.LENGTH_LONG).show(); }
            catch (RuntimeException e) { Log.w(TAG,"Message not shown",e); }
        });
    }

    private static void save(long now) {
        lastSave=now;
        SharedPreferences.Editor e=store.edit().putLong("seen",wall)
            .putString("cooling",trend.toString()).putBoolean("dusty",trend.dusty());
        long[] ms=hours.times();
        for (int i=0;i<ms.length;i++) e.putLong("ms"+LaserHours.BANDS[i],ms[i]);
        e.apply();
    }

    /** The owner cleaned the projector or moved it. Laser hours are kept. */
    public static synchronized void resetCooling() {
        if (store==null) return;
        trend=new CoolingTrend();
        save(SystemClock.elapsedRealtime());
    }

    private static String format(long ms) { return String.format(Locale.US,"%.1f",ms/3600000.0); }

    /** Everything: the screen-on time before our count, then the measured laser time. */
    public static synchronized String total() { return store==null ? null : format(Math.max(0,earlier)+counted()); }
    /** @param band lower limit in percent. The time before our count is taken as full power. Null when nothing is counted. */
    public static synchronized String hours(int band) {
        if (store==null) return null;
        long[] ms=hours.times();
        long total=band==LaserHours.BANDS[0] ? Math.max(0,earlier) : 0;
        for (int i=0;i<ms.length;i++) if (LaserHours.BANDS[i]==band) total+=ms[i];
        return format(total);
    }
    public static synchronized String cooling() { return store==null ? null : trend.status(); }
    public static synchronized String dusty() { return store==null ? null : trend.dusty() ? "ON" : "OFF"; }
    public static synchronized String extra() {
        Double v=store==null ? null : trend.extra();
        return v==null ? null : Long.toString(Math.round(v));
    }

    static String property(String key) {
        try { return (String)Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,key); }
        catch (Exception | LinkageError e) { return ""; }
    }
}
