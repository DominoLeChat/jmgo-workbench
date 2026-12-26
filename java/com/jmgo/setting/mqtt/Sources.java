package com.jmgo.setting.mqtt;

import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.SystemClock;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Read side. Every value comes from the same getter the Settings UI uses (or from the existing Monitor snapshot).
 * Firmware 1.1.52.6 indices: DLP 0x380 AI DBL 2.0, 0x214 dynamic iris, 0x3b1 Contrast Auto (1 = on);
 * TV values 0x540 low-latency auto mode (0 off/1 game devices/2 all HDMI), 0x541 level (1 normal/2 ultra),
 * 0x40f active low latency level, 0x570 game-mode low latency.
 */
final class Sources {
    private static final String TV = "com.jmgo.systemlibrary.tv.ApiTVManager";
    private static final String PIC = "com.jmgo.systemlibrary.tv.ApiPictureManager";
    private static final String DLP = "com.jmgo.systemlibrary.projector.ApiDlpManager";
    private static final String OEM = "com.jmgo.setting.recovery.OemSoundBinderClient";
    private static final String MON = "io.github.jmgotemp.Monitor";

    /** Seconds. The service measures about every 10 s and the shared sample lives 25 s. */
    private static final int FRESH = 90;

    private final Context c;
    private final MqttService svc;
    private JSONObject mon;          // per-cycle Monitor snapshot

    Sources(Context c, MqttService svc) { this.c = c; this.svc = svc; }

    void newCycle() { mon = null; }

    // ---------------- Monitor ----------------
    private static volatile JSONObject shared;
    private static volatile long sharedTime;
    private static final Object SAMPLING=new Object();
    /** The monitor runs with the app. Taking its last sample reads nothing more from the projector. */
    static boolean due() {return shared==null || SystemClock.elapsedRealtime()-sharedTime>=25000;}
    JSONObject monitor() {
        if (mon!=null) return mon;
        synchronized (SAMPLING) {
            if (!due()) return mon=shared;
            JSONObject result=collectMonitor();
            sharedTime=SystemClock.elapsedRealtime();
            shared=result;
            return result;
        }
    }
    private JSONObject collectMonitor() {
        if (mon != null) return mon;
        JSONObject out = new JSONObject();
        Object m = null, l = null;
        boolean acquired = false;
        try {
            m = Rf.scall(MON, "get", c);
            Object ready = Rf.call(m, "latest");
            if (ready instanceof JSONObject) {
                long age = System.currentTimeMillis() / 1000 - ((JSONObject) ready).optLong("ts", 0);
                if (age >= 0 && age <= 10 && !((JSONObject) ready).has("error")) return mon = (JSONObject) ready;
            }
            final CountDownLatch latch = new CountDownLatch(1);
            Class<?> li = Class.forName(MON + "$Listener");
            l = Proxy.newProxyInstance(li.getClassLoader(), new Class<?>[]{li}, new InvocationHandler() {
                public Object invoke(Object p, Method mm, Object[] a) {
                    String n = mm.getName();
                    if (n.equals("onUpdate")) latch.countDown();
                    else if (n.equals("hashCode")) return System.identityHashCode(p);
                    else if (n.equals("equals")) return p == (a == null ? null : a[0]);
                    else if (n.equals("toString")) return "MqttMonitorListener";
                    return null;
                }
            });
            Rf.call(m, "addListener", l);
            Rf.call(m, "acquire", Boolean.FALSE);
            acquired = true;
            latch.await(4, TimeUnit.SECONDS);
            Object lat = Rf.call(m, "latest");
            if (lat instanceof JSONObject) out = (JSONObject) lat;
        } catch (Throwable t) {
            svc.logOnce("monitor", "Monitor unavailable: " + t);
        } finally {
            try { if (acquired) Rf.call(m, "release", Boolean.FALSE); } catch (Throwable ignored) { }
            try { if (l != null) Rf.call(m, "removeListener", l); } catch (Throwable ignored) { }
        }
        mon = out;
        return out;
    }

    private static Object deep(JSONObject o, String key, int depth) {
        if (o == null) return null;
        if (o.has(key)) { Object v = o.opt(key); return v == JSONObject.NULL ? null : v; }
        if (depth <= 0) return null;
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            Object v = o.opt(it.next());
            if (v instanceof JSONObject) { Object r = deep((JSONObject) v, key, depth - 1); if (r != null) return r; }
        }
        return null;
    }

    private static String num(Object v, double mul) {
        if (!(v instanceof Number) && !(v instanceof String)) return null;
        try {
            double d = (v instanceof Number) ? ((Number) v).doubleValue() : Double.parseDouble((String) v);
            return fmt(d * mul);
        } catch (Exception e) { return null; }
    }

    static String fmt(double d) {
        if (Math.abs(d - Math.rint(d)) < 0.05) return Long.toString(Math.round(d));
        return String.format(Locale.US, "%.1f", d);
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    // ---------------- reads ----------------
    private static final java.util.Map<Integer,long[]> states=new java.util.HashMap<>();
    static synchronized void invalidate(String key) {
        switch(key){
            case "gaming_mode": case "picture_mode": case "source": states.clear();break;
            case "ai_dbl":states.remove(0x380);break;
            case "contrast_auto":states.remove(0x214);states.remove(0x3b1);break;
            // The firmware switches AI DBL together with the dynamic iris.
            case "iris":case "iris_position":states.remove(0x214);states.remove(0x3b1);states.remove(0x380);break;
        }
    }
    private int dlp(int idx) throws Exception {
        synchronized(Sources.class){
            long now=SystemClock.elapsedRealtime();
            long[] r=states.get(idx);
            if(r==null || now-r[0]>=(r[1]<0 ? 60000 : 900000)) {
                states.put(idx,new long[]{now,-1});
                r=new long[]{now,direct(idx)};
                states.put(idx,r);
            }
            return (int)r[1];
        }
    }
    private int direct(int idx) throws Exception { return Rf.i(Rf.call(Rf.single(DLP, c), "get", idx), -1); }
    private int tv(int idx) throws Exception { return Rf.i(Rf.scall(OEM, "getTvValue", idx, -1), -1); }

    /** @return payload, or null when the value is not available right now (counted as a failed read). */
    String read(Ent e) throws Exception {
        if ("health".equals(e.group)) {
            if (e.key.startsWith("mcu_") || e.key.equals("lsr_reported"))
                return com.jmgo.setting.diagnostics.DblWake.supported() ? Health.mcu().get(e.key) : null;
            switch(e.key) {
                case "iris_moves_today": return com.jmgo.setting.diagnostics.IrisWear.today();
                case "iris_moves": return com.jmgo.setting.diagnostics.IrisWear.total();
                case "iris_steps": return com.jmgo.setting.diagnostics.IrisWear.steps();
                case "laser_hours": return com.jmgo.setting.diagnostics.LaserWear.total();
                case "laser_hours_75": case "laser_hours_50": case "laser_hours_25": case "laser_hours_0":
                    return com.jmgo.setting.diagnostics.LaserWear.hours(Integer.parseInt(e.key.substring(12)));
                case "cooling_check": return com.jmgo.setting.diagnostics.LaserWear.cooling();
                case "cooling_extra": return com.jmgo.setting.diagnostics.LaserWear.extra();
                case "cooling_dust": return com.jmgo.setting.diagnostics.LaserWear.dusty();
            }
            JSONObject t=thermal(), limits=monitor().optJSONObject("limits");
            long age=System.currentTimeMillis()/1000-monitor().optLong("ts",0);
            if(e.key.equals("sample_age")) return age>=0 && monitor().optLong("ts",0)>0?Long.toString(age+t.optInt("age")):null;
            boolean fresh=age>=0 && age<=FRESH && t.optInt("age")<=FRESH && t.optBoolean("fresh") && !monitor().has("error");
            if (e.key.equals("thermal_fresh")) return onOff(fresh);
            if (e.key.equals("aperture_f")) return age>=0 && age<=FRESH ? num(monitor().opt("aperture"),1) : null;
            if (e.key.equals("laser_max")) return fresh ? num(t.opt("laser_max"),1) : null;
            boolean dmd=e.key.equals("dmd_margin");
            String limit=dmd ? "dmd_shutdown" : e.key.equals("laser_margin") ? "laser_derate" : "laser_shutdown";
            return limits==null ? null : Health.margin(fresh,limits.optDouble(limit),t.optDouble(dmd?"dmd":"laser_max"));
        }
        switch (e.key) {
            case "white_kelvin": case "white_duv": {
                Object pm=Rf.single(PIC,c);
                WhitePoint wp=WhitePoint.parse(Rf.call(pm,"getInt",0x584,0)+","+Rf.call(pm,"getString",0x585));
                return wp==null ? null : e.key.equals("white_duv") ? wp.duv : Integer.toString(wp.kelvin);
            }
            case "saturation": return num(Rf.call(Rf.single(PIC,c),"getSaturation"),1);
            case "sharpness": return num(Rf.call(Rf.single(PIC,c),"getSharpness"),1);
            case "mqtt_cpu_ms": return Long.toString(svc.cpuMs());
            case "mqtt_publishes": return Long.toString(svc.publishes);
            case "mqtt_reconnects": return Long.toString(svc.reconnects);
            case "mqtt_bytes": return Long.toString(svc.totalBytes());
            case "gaming_mode": return onOff(Boolean.TRUE.equals(Rf.scall("com.jmgo.setting.recovery.GamingMode", "isOn", c)));
            case "power": return onOff(svc.screenOn);

            // --- thermal (Monitor snapshot) ---
            case "system_temp": return num(monitor().opt("temp"), 1);
            case "dmd_temp": return num(thermal().opt("dmd"), 1);
            case "laser1_temp": case "laser2_temp": case "laser3_temp": case "laser4_temp": {
                JSONArray a = thermal().optJSONArray("lasers");
                int i = e.key.charAt(5) - '1';
                return a == null || i >= a.length() ? null : num(a.opt(i), 1);
            }
            case "lens_temp": return num(thermal().opt("lens"), 1);
            case "throttled": { Object v = monitor().opt("throttled"); return v instanceof Boolean ? onOff((Boolean) v) : null; }
            case "cpu_usage": return num(monitor().opt("cpu_usage"), 1);
            case "cpu_freq_pct": return num(deep(monitor(), "freq_pct", 2), 1);
            case "fan_duty": { JSONArray a = thermal().optJSONArray("fan_duty"); return a == null || a.length() == 0 ? null : num(a.opt(0), 1); }
            case "fan1_rpm": return num(monitor().opt("fan1"), 1);
            case "fan2_rpm": return num(monitor().opt("fan2"), 1);
            case "fan_mode": { String s = thermal().optString("fan_mode", ""); return s.length() == 0 ? null : s; }
            case "laser_current": return num(deep(monitor(), "laser_current_pct", 2), 1);
            case "memory_available": return num(monitor().opt("mem_avail"), 1.0 / 1024);
            case "memory_total": return num(monitor().opt("mem_total"), 1.0 / 1024);
            case "storage_free": return num(monitor().opt("storage_free_kb"), 1.0 / (1024 * 1024));
            case "boot_time": {
                long boot = (System.currentTimeMillis() - SystemClock.elapsedRealtime()) / 60000L * 60000L;
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'+00:00'", Locale.US);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                return f.format(new Date(boot));
            }

            // --- states ---
            case "input": case "source": return ((Enum<?>) Rf.call(Rf.single(TV, c), "getInputSource")).name();
            case "input_signal": { Object v = monitor().opt("input_rslt"); return v == null ? null : String.valueOf(v).trim(); }
            case "input_fps": return num(monitor().opt("input_fps"), 1);
            case "vrr": return onOff(Rf.i(Rf.call(Rf.single(TV, c), "getVrrMode"), 0) == 1);
            case "allm": return onOff(Rf.i(Rf.call(Rf.single(TV, c), "getAllmMode"), 0) == 1);
            case "high_refresh": return onOff(Rf.i(Rf.call(Rf.single(PIC, c), "getAutoHighRefreshRate"), 0) == 1);
            case "low_latency": {
                int mode = tv(0x540), level = tv(0x541);
                if (mode < 0) return null;
                return mode == 0 ? "off" : (level == 2 ? "ultra" : "normal");
            }
            case "low_latency_active": { int v = tv(0x40f); return v < 0 ? null : onOff(v > 0); }
            case "ai_dbl": { int v = dlp(0x380); return v < 0 ? null : onOff(v == 1); }
            case "iris": { int v = dlp(0x214); return v < 0 ? null : onOff(v == 1); }
            case "iris_position": {
                // The setting follows a change made with the remote at once, the cached reading does not.
                int on=android.provider.Settings.System.getInt(c.getContentResolver(),"dynamic_aperture_enabled",-1);
                if ((on<0?dlp(0x214):on)==1) return "dynamic";
                int gear=direct(0x213);
                return gear>0 && gear%100==0 ? Integer.toString(gear/100) : null;
            }
            case "contrast_auto": { int v = dlp(0x3b1); return v < 0 ? null : onOff(v == 1); }
            case "picture_mode": return ((Enum<?>) Rf.call(Rf.single(PIC, c), "getPictureMode")).name().toLowerCase(Locale.US);
            case "hdr_mode": {int x=tv(0x3f9);return x>=0 && x<5?e.options[x]:null;}
            case "memc": {int x=tv(0x3f7);return x>=0 && x<4?Integer.toString(x):null;}
            case "hdr_detected": return onOff(Rf.i(Rf.call(Rf.single(PIC, c), "getHdrStatus"), 0) > 0);
            case "hdr_mapping": return Integer.toString(Rf.i(Rf.call(Rf.single(PIC, c), "getHdrTmoLevel"), -1));
            case "cct": return ((Enum<?>) Rf.call(Rf.single(PIC, c), "getColorTemp")).name().toLowerCase(Locale.US);

            // --- automations ---
            case "ai_dbl_chip": return com.jmgo.setting.diagnostics.DblChip.report();
            case "autorestore_memory": {
                SharedPreferences p = c.getSharedPreferences("k6_autorestore_v1", Context.MODE_PRIVATE);
                int w = p.getInt("want", -1);
                return w == 1 ? "on" : (w == 0 ? "off" : "unknown");
            }
            case "autorestore_pending": return onOff(Boolean.TRUE.equals(Rf.scall("com.jmgo.setting.recovery.AutoRestore", "pausedOn")));
            case "region_guard": {
                SharedPreferences p = (SharedPreferences) Rf.scall("com.jmgo.setting.recovery.RegionGuardVpnService", "prefs", c);
                return onOff(p.getBoolean("region_guard_enabled", false));
            }

            // --- picture / volume ---
            case "brightness": return Integer.toString(Rf.i(Rf.call(Rf.single(PIC, c), "getBright"), -1));
            case "contrast": return Integer.toString(Rf.i(Rf.call(Rf.single(PIC, c), "getContrast"), -1));
            case "volume": {
                AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
                int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                return max <= 0 ? null : Integer.toString(Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f / max));
            }
            case "mute": return onOff(((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).isStreamMute(AudioManager.STREAM_MUSIC));

            // --- network / versions ---
            case "wifi_rssi": { WifiInfo w = wifi(); return w == null || w.getRssi() <= -127 ? null : Integer.toString(w.getRssi()); }
            case "wifi_ssid": { WifiInfo w = wifi(); return w == null ? null : w.getSSID().replace("\"", ""); }
            case "wifi_bssid": { WifiInfo w = wifi(); return w == null ? null : w.getBSSID(); }
            case "ip_address": {
                WifiInfo w = wifi();
                if (w == null) return null;
                int ip = w.getIpAddress();
                return (ip & 0xff) + "." + ((ip >> 8) & 0xff) + "." + ((ip >> 16) & 0xff) + "." + ((ip >> 24) & 0xff);
            }
            case "firmware": { String s = monitor().optString("firmware_version", ""); return s.length() > 0 ? s : Build.DISPLAY; }
            case "dlp_version": { String s = monitor().optString("dlp_version", ""); return s.length() > 0 ? s : null; }
            case "dlp_model": { String s = monitor().optString("dlp_model", ""); return s.length() > 0 ? s : null; }
            case "apk_version": {
                android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
                return pi.versionName + " (" + pi.versionCode + ")";
            }
            case "foreground_app": return foreground();
            default: return null;
        }
    }

    private JSONObject thermal() { JSONObject t = monitor().optJSONObject("thermal"); return t == null ? new JSONObject() : t; }

    private WifiInfo wifi() {
        WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        return wm == null ? null : wm.getConnectionInfo();
    }

    private String foreground() {
        UsageStatsManager u = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        if (u == null) return null;
        long now = System.currentTimeMillis();
        UsageEvents ev = u.queryEvents(now - 10 * 60000L, now);
        UsageEvents.Event e = new UsageEvents.Event();
        String last = null;
        while (ev != null && ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) last = e.getPackageName();
        }
        return last;
    }
}
