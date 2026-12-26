package com.jmgo.setting.mqtt;

import java.util.ArrayList;
import java.util.List;

/** One Home Assistant entity. {@code stage} = the delivery step that introduces it (B=2 ... G=7). */
final class Ent {
    static final int STAGE = 7;   // build stage: 2=B 3=C 4=D 5=E 6=F 7=G

    final String key, name, group;
    final int stage;
    String comp = "sensor";       // read-only component: sensor | binary_sensor
    String devClass, unit, stateClass, cat, icon;
    double thr = 0;               // publish when |new-last| >= thr (analog values)
    boolean rel;                  // thr is a percentage of the last value
    String ctl;                   // null | switch | select | number
    int level;                    // command level 1..3
    String[] options;
    double min, max, step=1;
    boolean sensitive;
    boolean webOnly;
    boolean once;                 // published once per connection (versions)
    // runtime
    int fails;
    boolean dead;
    String lastPub;
    double lastNum = Double.NaN;

    Ent(String key, String name, String group, int stage) { this.key = key; this.name = name; this.group = group; this.stage = stage; }

    Ent bin() { comp = "binary_sensor"; return this; }
    Ent dc(String v) { devClass = v; return this; }
    Ent unit(String v) { unit = v; return this; }
    Ent meas() { stateClass = "measurement"; return this; }
    Ent sum() { stateClass = "total_increasing"; return this; }
    Ent diag() { cat = "diagnostic"; return this; }
    Ent thr(double v) { thr = v; return this; }
    Ent relThr(double pct) { thr = pct; rel = true; return this; }
    Ent sw(int level) { ctl = "switch"; this.level = level; comp = "binary_sensor"; return this; }
    Ent sel(int level, String... o) { ctl = "select"; this.level = level; options = o; return this; }
    Ent num(int level, int lo, int hi) { ctl = "number"; this.level = level; min = lo; max = hi; return this; }
    Ent web() { webOnly=true; return this; }
    Ent range(double lo,double hi,double inc) { ctl="number"; level=1; min=lo; max=hi; step=inc; return this; }
    Ent sens() { sensitive = true; return this; }
    Ent once() { once = true; return this; }
    Ent icon(String v) { icon = v; return this; }

    boolean controllable() { return ctl != null; }

    static final List<Ent> ALL = new ArrayList<>();
    private static Ent add(Ent e) { ALL.add(e); return e; }

    static {
        // --- B: module counters (diagnostic) ---
        add(new Ent("mqtt_cpu_ms", "MQTT module CPU time", "diag", 2).unit("ms").meas().diag().icon("mdi:timer-outline"));
        add(new Ent("mqtt_publishes", "MQTT published messages", "diag", 2).meas().diag().icon("mdi:send"));
        add(new Ent("mqtt_reconnects", "MQTT reconnections", "diag", 2).meas().diag().icon("mdi:connection"));
        add(new Ent("mqtt_bytes", "MQTT traffic", "diag", 2).unit("B").dc("data_size").meas().diag());
        // --- C: gaming mode ---
        add(new Ent("gaming_mode", "Gaming mode", "state", 3).sw(1).icon("mdi:gamepad-variant"));
        // --- D: thermal group ---
        add(new Ent("system_temp", "System temperature", "thermal", 4).dc("temperature").unit("°C").meas().thr(1));
        add(new Ent("dmd_temp", "DMD temperature", "thermal", 4).dc("temperature").unit("°C").meas().thr(1));
        for (int i = 1; i <= 4; i++)
            add(new Ent("laser" + i + "_temp", "Laser " + i + " temperature", "thermal", 4).dc("temperature").unit("°C").meas().thr(1));
        add(new Ent("lens_temp", "Lens temperature", "thermal", 4).dc("temperature").unit("°C").meas().thr(1));
        add(new Ent("throttled", "CPU throttled", "thermal", 4).bin().dc("problem"));
        add(new Ent("cpu_usage", "CPU usage", "thermal", 4).unit("%").meas().thr(10).icon("mdi:cpu-64-bit"));
        add(new Ent("cpu_freq_pct", "CPU frequency", "thermal", 4).unit("%").meas().thr(10).diag());
        add(new Ent("fan_duty", "Fan duty", "thermal", 4).unit("%").meas().thr(5).icon("mdi:fan"));
        add(new Ent("fan1_rpm", "Fan 1 speed", "thermal", 4).unit("rpm").meas().relThr(5).icon("mdi:fan"));
        add(new Ent("fan2_rpm", "Fan 2 speed", "thermal", 4).unit("rpm").meas().relThr(5).icon("mdi:fan"));
        add(new Ent("fan_mode", "Fan mode", "thermal", 4).icon("mdi:fan-auto"));
        add(new Ent("laser_current", "Laser current", "thermal", 4).unit("%").meas().thr(5).icon("mdi:laser-pointer"));
        add(new Ent("memory_available", "Memory available", "thermal", 4).unit("MB").dc("data_size").meas().relThr(5));
        add(new Ent("memory_total", "Memory total", "thermal", 4).unit("MB").dc("data_size").diag().once());
        add(new Ent("storage_free", "Storage free", "thermal", 4).unit("GB").dc("data_size").meas().relThr(5));
        add(new Ent("boot_time", "Last boot", "thermal", 4).dc("timestamp").diag().once());
        // --- E: state group ---
        add(new Ent("power", "Display", "state", 5).bin().dc("power").icon("mdi:projector"));
        add(new Ent("input", "Input source", "state", 5).icon("mdi:video-input-hdmi"));
        add(new Ent("input_signal", "Input signal", "state", 5).icon("mdi:video-input-component"));
        add(new Ent("input_fps", "Input frame rate", "state", 5).unit("Hz").meas().thr(1));
        add(new Ent("vrr", "VRR", "state", 5).sw(1).icon("mdi:sync"));
        add(new Ent("allm", "ALLM", "state", 5).sw(1).icon("mdi:gamepad-round"));
        add(new Ent("high_refresh", "High refresh rate", "state", 5).sw(1).icon("mdi:refresh"));
        add(new Ent("low_latency", "Low latency", "state", 5).sel(1, "off", "normal", "ultra").icon("mdi:timer-sand"));
        add(new Ent("low_latency_active", "Low latency active", "state", 5).bin().diag());
        add(new Ent("ai_dbl", "AI Dynamic Black Level 2.0", "state", 5).sw(2).icon("mdi:contrast-box"));
        add(new Ent("ai_dbl_chip", "AI DBL reported by the DLP chip", "state", 5).icon("mdi:chip").diag());
        add(new Ent("iris", "Dynamic iris", "state", 5).sw(3).icon("mdi:camera-iris"));
        add(new Ent("iris_position", "Iris position", "state", 5).sel(3,"dynamic","2","3","4","5","6","7").web().icon("mdi:camera-iris"));
        add(new Ent("contrast_auto", "Contrast Auto", "state", 5).sw(2).icon("mdi:contrast-circle"));
        add(new Ent("picture_mode", "Picture mode", "state", 5).sel(1, "standard", "soft", "vivid", "office", "cinema", "movie").icon("mdi:image-filter-hdr"));
        add(new Ent("hdr_mode","HDR mode","state",5).sel(1,"off","auto","low","middle","high").web());
        add(new Ent("memc", "MEMC level", "state", 5).sel(1,"0","1","2","3").web().icon("mdi:motion-play"));
        add(new Ent("hdr_detected", "HDR detected", "state", 5).bin().icon("mdi:hdr"));
        add(new Ent("hdr_mapping", "HDR mapping level", "state", 5).icon("mdi:hdr"));
        add(new Ent("cct", "Color temperature", "state", 5).icon("mdi:thermometer-lines"));
        // --- E: automations ---
        add(new Ent("autorestore_memory", "AutoRestore AI DBL memory", "automation", 5).icon("mdi:restore"));
        add(new Ent("autorestore_pending", "AI DBL paused by a blocking condition", "automation", 5).bin().icon("mdi:pause-circle-outline"));
        add(new Ent("region_guard", "Region Guard", "automation", 5).bin().dc("running").icon("mdi:shield-lock-outline"));
        // --- F: picture levels / volume ---
        add(new Ent("brightness", "Brightness", "picture", 6).num(1,0,100).web().meas().thr(2).icon("mdi:brightness-6"));
        add(new Ent("contrast", "Contrast", "picture", 6).num(1,0,100).web().meas().thr(2).icon("mdi:contrast"));
        add(new Ent("volume", "Volume", "picture", 6).unit("%").meas().thr(1).num(1, 0, 100).icon("mdi:volume-high"));
        add(new Ent("mute", "Mute", "picture", 6).sw(1).web().icon("mdi:volume-off"));
        add(new Ent("source", "Source", "state", 6).sel(1, "HDMI", "HDMI2", "STORAGE").icon("mdi:import"));
        add(new Ent("saturation","Saturation","picture",6).num(1,0,100));
        add(new Ent("sharpness","Sharpness","picture",6).num(1,0,100));
        add(new Ent("white_kelvin","White point","picture",6).range(4000,19000,500).unit("K"));
        add(new Ent("white_duv","White point DUV","picture",6).range(-0.032,0.032,0.002));
        add(new Ent("sample_age","Health sample age","health",7).unit("s").diag());
        add(new Ent("thermal_fresh","Valid thermal sample","health",7).bin().diag());
        add(new Ent("dmd_margin","DMD margin to shutdown","health",7).unit("°C").meas().diag());
        add(new Ent("laser_margin","Laser margin to dimming","health",7).unit("°C").meas().diag());
        add(new Ent("laser_shutdown_margin","Laser margin to shutdown","health",7).unit("°C").meas().diag());
        add(new Ent("laser_max","Hottest laser","health",7).unit("°C").dc("temperature").meas().diag());
        add(new Ent("aperture_f","Reported aperture","health",7).diag());
        add(new Ent("iris_moves_today","Iris movements today","health",7).sum().diag().icon("mdi:camera-iris"));
        add(new Ent("iris_moves","Iris movements","health",7).sum().diag().icon("mdi:camera-iris"));
        add(new Ent("iris_steps","Iris motor steps","health",7).sum().diag().icon("mdi:camera-iris"));
        add(new Ent("laser_hours","Laser hours","health",7).unit("h").dc("duration").sum().diag().icon("mdi:timer-sand"));
        add(new Ent("laser_hours_75","Laser at 75–100 %","health",7).unit("h").dc("duration").sum().diag().icon("mdi:timer-sand"));
        add(new Ent("laser_hours_50","Laser at 50–75 %","health",7).unit("h").dc("duration").sum().diag().icon("mdi:timer-sand"));
        add(new Ent("laser_hours_25","Laser at 25–50 %","health",7).unit("h").dc("duration").sum().diag().icon("mdi:timer-sand"));
        add(new Ent("laser_hours_0","Laser below 25 %","health",7).unit("h").dc("duration").sum().diag().icon("mdi:timer-sand"));
        add(new Ent("cooling_check","Cooling check","health",7).diag().icon("mdi:fan-alert"));
        add(new Ent("cooling_extra","Extra cooling effort","health",7).unit("%").meas().diag().icon("mdi:fan-plus"));
        add(new Ent("cooling_dust","Dust suspected","health",7).bin().dc("problem").diag());
        add(new Ent("mcu_lsr_version","Iris / LSR MCU version","health",7).diag());
        add(new Ent("mcu_motor_version","Motor MCU version","health",7).diag());
        add(new Ent("mcu_lsr_status","Iris / LSR MCU","health",7).diag());
        add(new Ent("mcu_motor_status","Motor MCU","health",7).diag());
        add(new Ent("mcu_fault","Invalid MCU response","health",7).bin().dc("problem").diag());
        add(new Ent("lsr_reported","LSR flag","health",7).diag());
        // --- G: network, versions, sensitive ---
        add(new Ent("wifi_rssi", "Wi-Fi signal", "network", 7).dc("signal_strength").unit("dBm").meas().thr(5).diag());
        add(new Ent("firmware", "Firmware version", "versions", 7).diag().once());
        add(new Ent("dlp_version", "DLP version", "versions", 7).diag().once());
        add(new Ent("dlp_model", "DLP model", "versions", 7).diag().once());
        add(new Ent("apk_version", "JMGO Setting Pro version", "versions", 7).diag().once());
        add(new Ent("wifi_ssid", "Wi-Fi network", "network", 7).sens().diag());
        add(new Ent("wifi_bssid", "Wi-Fi access point", "network", 7).sens().diag());
        add(new Ent("ip_address", "IP address", "network", 7).sens().diag());
        add(new Ent("foreground_app", "Foreground app", "state", 7).sens().icon("mdi:application"));
    }

    static Ent find(String key) { for (Ent e : ALL) if (e.key.equals(key)) return e; return null; }
}
