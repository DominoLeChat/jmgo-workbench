<p align="center">
  <img src="docs/setting-pro.svg" width="900" alt="JMGO Setting Pro for the N5S Ultra Max">
</p>
<p align="center">
  <a href="https://github.com/DominoLeChat/jmgo-settings-pro/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/DominoLeChat/jmgo-settings-pro?color=16867e"></a>
  <a href="https://github.com/DominoLeChat/jmgo-settings-pro/actions/workflows/release.yml"><img alt="Android build" src="https://github.com/DominoLeChat/jmgo-settings-pro/actions/workflows/release.yml/badge.svg"></a>
</p>
<p align="center">
  <strong><a href="https://github.com/DominoLeChat/jmgo-settings-pro/releases/latest">Download the latest APK</a></strong> ·
  <a href="#installation">Installation</a> · <a href="#updates">Updates</a> ·
  <a href="#home-assistant">Home Assistant</a> · <a href="#building">Build from source</a>
</p>

**JMGO Setting Pro** is an upgraded, fully English version of the settings app of the Chinese **JMGO N5S Ultra Max**. It keeps your focus sharp as the lens warms up, watches the health of the projector, and lets you control it from your phone or Home Assistant. It installs next to JMGO's original Settings app, which stays in place.

Built for **KD11CN running firmware 1.1.52.6**. Other models, international editions and firmware versions are unverified. Not every feature has been tried on a projector yet: the [release notes](https://github.com/DominoLeChat/jmgo-settings-pro/releases) say what was tested.

## ✨ What it adds

Only what JMGO's own settings app does not offer is listed here.

**Picture and focus**

- 🎯 **Focus that follows the lens temperature.** The focus is corrected after a start and while the lens warms up. [How it works](#focus-tracking)
- 🌗 **Dynamic iris unlocked.** JMGO built it but hides it on this model. Experimental.
- 🎞️ **Blu-ray 3D (Frame Packing)** always selectable, even when the firmware hides it.
- ⚫ **AI DBL that stays on.** The app restores AI Dynamic Black Level after VRR or low latency turned it off, and shows the state reported by the DLP chip.
- 🎨 **White point for each AI DBL state**, remembered in each picture mode.
- 📐 **Guided SDR calibration**, focus charts and an experimental [HCFR](#hcfr-generator-experimental-sdr) pattern generator.

**Gaming**

- 🎮 **Gaming mode in one press:** VRR, ALLM, high frame rate and low latency together, then AI DBL again when the picture settings allow it.
- 📈 **Measured VRR rate** in JMGO's gaming bar, and JMGO's hidden FPS overlay.

**Projector health**

- 🌡️ **Temperatures and fan speeds**, with alerts before the firmware dims the picture or shuts down.
- 🧹 **Dust detection, laser hours and iris wear.** [Details](#laser-hours-and-dust-detection)
- 🔍 **DLP diagnostics** with a plain verdict, a stability log and recording tools.

**Control**

- 📱 **Phone page** for picture, focus, iris, health, files and a menu remote. No app to install.
- 🏠 **[Home Assistant](#home-assistant)** discovery over MQTT, with live status and optional controls.
- 🎛️ **Remote buttons** can open apps or run actions such as Gaming mode, [freeze, black screen or a shutdown timer](#remote-shortcuts).

**System**

- 🔤 **Full English translation**, including the pages added by the app.
- 🗂️ **App management:** open, uninstall or clear the data of installed apps.
- 🔒 **Less tracking:** the crash reporter and the request that sent the serial number are removed. [Privacy](#privacy)
- 🔄 **App updates** from GitHub, directly on the projector.

<a id="installation"></a>
## ⬇️ Installation

1. Check the model and firmware in the projector’s system information. Take a photo of your current picture settings and keep a copy of your MQTT configuration.
2. Open [Releases](https://github.com/DominoLeChat/jmgo-settings-pro/releases/latest) and download the **JMGO-Setting-Pro-…apk** asset. Skip the source archives and any file labelled **unsigned**.
3. Copy the APK to a USB drive, open it in the projector’s file manager and confirm installation. If prompted, allow that file manager to install apps.
4. Open **JMGO Setting Pro** from the launcher. Keep the original JMGO Settings app installed.

| Currently installed | What to do |
|---|---|
| JMGO Setting Pro 1.0.0 through 1.3.4 | Install 1.3.5 directly over it. Your app data should stay in place. |
| Settings+ L13 | Save your preferences and remove only the old clone, `com.jmgo.setting.clone`. It uses a different signing key. |
| Another Settings+ build | Check its package and signing certificate first. Removing the clone clears its local data. |

<details>
<summary>Install with ADB or verify the APK on a computer</summary>

Download the APK and `SHA256SUMS` from the same release into an empty folder. With Android build tools installed and your projector already authorised, run the following for 1.3.5.

```bash
sha256sum -c --ignore-missing SHA256SUMS
apksigner verify --verbose --print-certs JMGO-Setting-Pro-1.3.5.apk
adb install -r JMGO-Setting-Pro-1.3.5.apk
```

The JMGO Setting Pro **signing certificate** has the following SHA-256 fingerprint. The APK checksum changes with each build.

```text
bd7d6ea3bb80a4b4210435a20ca95f7862d167036fd930c1b21eb31c17b675c1
```

Android can reject downgrades. Keep your previous APK and record settings before uninstalling any version.

</details>

<a id="updates"></a>
## 🔄 App updates

**If you use 1.0.0 or 1.0.1, install 1.3.5 manually.** The repository was renamed, so 1.0.1 may reject the new download URL. Opening the settings panel or dashboard checks GitHub for a newer stable release at most once a day after a successful check. If GitHub is unreachable, the app stays quiet and can retry on a later opening after an hour.

To check immediately, go to **System → Check for app updates**, at the top of **System**. Choose **Download** or **Later**. Downloads started from 1.0.4 show the percentage and megabytes received, followed by a verification step. **Hide** or **Back** closes the window while the transfer continues in the app process. Open **Check for app updates** again to see progress. The app checks the download size, SHA-256, package name, version and signing certificate before handing the APK to Android. Confirm installation on the projector. Android may ask you to allow installations from JMGO Setting Pro.

The check contacts GitHub without a GitHub account or token. It only updates this app. JMGO firmware updates remain separate. If the installer is unavailable, download the signed APK from the release page and use the USB instructions above.

## 📖 Guides

<a id="focus-tracking"></a>
### Focus that follows the lens temperature

**Projection → Focus → Follow lens temperature**, on by default. The lens is made of resin and its focus point moves as it warms up. JMGO's autofocus knows this, but firmware 1.1.52.6 rarely starts it for that reason: its check compares two readings only 20 seconds apart, so it misses a slow warm-up.

- **When it acts.** About a minute after a start, then about every two degrees of the lens, with at least two minutes between corrections. The lens moves for a moment. There is no test pattern and no keystone change.
- **People in front of the screen.** Corrections reuse the distance of your last autofocus, so someone in front cannot change it. The distance is measured after a start, usually once. A shorter distance is never used, and nothing moves while JMGO's eye protection dims the picture for someone.
- **JMGO's Autofocus switch.** Turning the option on yourself turns that switch off, and turning the option off puts it back. When the option is on by default, the switch is left alone. If yours is on, JMGO can still refocus at a start on someone standing in front.
- **Focus by hand** is kept until the next autofocus or start.
- **Motor zero.** JMGO positions the lens by counting motor steps, and sends it to its end stop every 80 autofocuses to start counting again. The app does this at a start from 60, so that it does not happen during a film. The picture should blur for a moment.
- **After moving the projector**, run Autofocus once with nobody in front.

Move to the option to see the last correction, or why one is waiting. The first version of this correction kept the picture sharp for an hour and a half on a projector. The finer steps of 1.3.4 have not been tested yet.

### Everyday use

**System → Management** holds projector health, MQTT, HCFR and DLP diagnostics. **Check for app updates** is at the top of System, **Stock layout** at the end, and **Applications** is the first entry in General.

- **Connecting a phone** — On the projector, open **System → Web control → On**. Wait for the URL shown on the **Address** row and enter it exactly, including `http://` and `:8787`. The app looks for a private Wi-Fi or Ethernet address even with a VPN active. A local connection check only verifies reachability from the projector. If the panel still says “Waiting for browser”, check LAN access on the phone, client isolation, address and routing. A changed IP requires a new session.
- **File transfer** — File manager defaults on inside Web control. Read only allows browsing and downloads. Turn it off to upload or delete. Go to **More → Projector files** on the page. Upload, download and delete operate on Setting Pro’s private transfer directory. Files remain between sessions until deleted or app data is cleared. Each name needs a letter or digit first, up to 70 letters, digits, underscores or hyphens before a single extension. JPG, JPEG, PNG, WebP, PDF, TXT, MP3 and MP4 are allowed. No overwrite. Limits are 12 MiB each, 64 MiB total and 64 items. Only transfer trusted files. Files are sent in clear text.
- **Manual focus** opens on the live input without changing the HDMI port. The app removes its dimming and hides its controls after 1.8 seconds. Up/Down still controls the motor. Right selects rings (2), a line target (3), then transferred photos. Left goes back. The third view requests UHD with a window fallback. The buffer dimensions cannot establish physical resolution. For an independent focus check, display JMGO-Focus-UHD.png from a 3840 × 2160 HDMI source at 1:1. The firmware may still show its own focus icon.
- **Picture → Calibration → Guided calibration** is for SDR. Up/Down moves between steps. Left/Right changes the selected value immediately. OK switches between a chart and the live source with different guidance. Back opens options. Hide guide removes labels until the next key.
- **Use before / Use after** switches one control between its starting value and its last confirmed edit. Changes are real. Closing or five idle minutes keeps the active value. No A/B means no confirmed pair is available. Contrast and colour clipping share the same control. Reopen after changing source, format, picture mode, gaming or DBL. The last step lists the most recent setting readings. Press OK to review live content and OK again to finish.
- Start with comfortable light output. OK on step 1 exits to the stock Brightness control when available. Reopen the guide and press Down to set Black level. This uses the firmware Black Level API (getBright/setBright). It does not control laser output. Verify the effect on actual source content. An Android chart may bypass video processing. Read back only confirms a setting value. If there is no visible effect on the source, undo before moving on.
- Use manual colour for the optional white point steps. Skip if unsure. The guide cannot measure colour accuracy or set HDMI range, HDR or Dolby Vision. Use HCFR with a meter for precision.
- **Region Guard** — On first menu opening, the app requests Android VPN consent where necessary. An explicit off setting is preserved. An active VPN takes precedence. The existing boot and update receiver restarts enabled, authorised sessions. Hide legacy dialog remains opt-in because it edits an Android system rule.
- **General → Applications** extends the existing native permissions page. Choose a downloaded app to open it, request uninstall, clear its data or adjust supported permissions. Some apps also provide their own storage management screen. The separate System apps list is for inspection and launch. The JMGO service provides **Clear all app caches** globally. This affects every app and is separate from **Clear data**, which removes the selected app’s local files and sign-in state. Each destructive request opens a confirmation with Cancel selected. A submitted request does not verify completion. Reopen Applications to check. No dependency on an external Android Settings screen.
- **General → Outdoor weather** uses a native city search and a native list of providers. **Sound → AI sound** groups the existing options in a native page. Update, movement and text entry prompts use JMGO's common dialog. Added pages, dialogs and diagnostics panels follow the JMGO theme (white, dark, gray or blue).
- **Projection** asks before opening automatic positioning, alignment and picture recall through supported menu and dashboard actions. Cancel has initial focus. Firmware automation and external controls remain independent. Picture groups Extreme Speed MEMC with Motion compensation. 
- **DMD alert** — A fresh sample within 5 °C of the reported shutdown temperature triggers a brief on-screen message. It can repeat after 15 minutes or on escalation. This uses the existing monitor and depends on its availability. It does not replace hardware protection.

### Management and calibration

- **Projector health** is a native page in Management that updates while it is open. It reads the existing monitor and the published MCU version and LSR flag attributes. Controller replies are reused for 15 minutes across web, MQTT and Management, temperatures for 25 seconds. Commands can trigger targeted state checks. A missing reply, an invalid reply and a working reply have separate labels. A working reply does not verify physical movement. Margins use the limits reported by the firmware. Stale readings do not generate margins.
- **Home Assistant** keeps the existing device and gaming topic. Health entities include the MCU status and firmware versions, an invalid reply indicator, thermal freshness, DMD shutdown margin, laser dimming and shutdown margins, hottest laser, aperture and the reported LSR flag. Health messages expire after twice the configured interval plus 15 seconds. The Advanced page has a separate opt-in for sharpness, saturation, Kelvin and DUV commands. Choose manual colour first. The DUV range is ±0.032 in increments of 0.002.
- **System → Web control** starts off. Enable it and open the displayed HTTP address on port 8787. Pair with the six-digit code within five minutes. Read only starts on. Switching it off enables controls including the iris and file writes if File manager is on. Access is remembered for 30 days per mode. Select **New pairing code** for another client. **Forget paired devices** revokes all modes. Web control stops on detected sleep and attempts to resume on wake while enabled. Turn it off to stop listening. On iPhone, open the page in Safari and choose **Share → Add to Home Screen** for a full-screen app. The icon keeps its own access, so it asks for a pairing code once.
- **Only use an isolated trusted LAN.** HTTP exposes the pairing code, device tokens and controls to interception and tampering. Never forward the port or use shared Wi-Fi. Browser storage must be enabled for automatic reconnection. Credentials for MQTT stay on the projector.
- **The phone page has five tabs at the bottom.** It follows the light or dark setting of the phone and uses the JMGO colours.
  - **Home:** source and signal, Gaming mode, volume, picture mode and the two temperatures that matter, with the distance to shutdown.
  - **Picture:** focus, levels, iris, black level and light, colour, HDR, motion and refresh rate. The iris is set to Dynamic or to a fixed position from F/2 to F/7, as in the projector menu, with at least five seconds between two changes. Focus has small and large steps and Autofocus, with the same calls as the projector menu; after a step by hand, temperature tracking waits for the next autofocus or start. A control that cannot change now says why.
  - **Remote:** arrows, OK, Open and Back for the Setting Pro menus, the lines of the current page with the selected one highlighted, and a search in the list of settings. Open shows the main menu. Quick taps are sent one after the other. It only acts on an open Setting Pro window, not on the home screen or other apps. If Android blocks opening the menu in the background, open All Settings on the projector. Pairing, motor confirmations, resets and Android dialogs need the projector remote.
  - **Health:** temperatures, fans, dust, laser hours, iris wear, controllers and processor. The notch on each scale is the temperature where the projector shows its alert. Charts cover the time the page has been open.
  - **More:** projector files, export, forget this phone, connection and versions.
- Switches and choices act immediately. Sliders write on release, and several taps on − or + are sent as one change. Undo restores the previous confirmed value in the same picture context. The page refreshes every 26 seconds while it is visible, takes the last sample of the existing monitor and adds no hardware reading. It reconnects by itself after a lost connection. In read only mode, values stay visible and controls and the remote are hidden. It does not mirror the projector screen.

### HCFR generator (experimental SDR)

**Direct mode (no Python or web control required)**

1. On a trusted private LAN, connect the PC and projector to the same subnet. Open **System → Management → HCFR direct** and enter the **PC's** private IPv4 address. The IP filter limits incoming patterns to that computer. The protocol is unencrypted and has no authentication.
2. Wait for **Ready**. In HCFR for Windows, select **Raspberry Pi** under Generator configuration. Disable **rPi user pattern** and **Display triplets**. Start displaying SDR patches. HCFR discovers the receiver over UDP 1977 and connects on TCP 85. Test red, green and grey before starting measurements. Stop if the sequence stalls or colours do not match.
3. Press Back to close the listener. It also closes after five idle minutes or detected sleep. The app accepts centred 8-bit RGB rectangles. The meter stays on the PC.

**If Relay appears** the direct listener could not start. On the same Windows PC, download [hcfr-relay.ps1](scripts/hcfr-relay.ps1) from the release, check SHA256SUMS and run `./hcfr-relay.ps1 192.168.0.99` in PowerShell from its folder, using the projector address. Keep the projector on HCFR direct and choose Raspberry Pi in HCFR. The relay accepts discovery and TCP from this PC only and forwards TCP to port 8788. No pairing or Python required. Stop with Ctrl+C and Back. If local policy prevents scripts or discovery fails, use the paired bridge below.

**Fallback if port 85 or broadcast discovery is unavailable on Android**

Enable **System → Web control**, turn **Read only** off, and select **New pairing code**. Open **System → Management → HCFR bridge**. Download [hcfr.py](scripts/hcfr.py) from the release. On the same Windows PC as HCFR, run `py hcfr.py 192.168.0.99` with the projector address and enter the code. Use the same Raspberry Pi settings above. Press Ctrl+C to exit and revoke the bridge token. Press Back on the projector. Turn off Web control if no longer needed.

The app draws on an Android surface. Output range, resampling, colour management and timing need on-device verification. This path cannot establish HDMI levels or HDR and Dolby Vision accuracy. The bridge controls patches only. HCFR handles measurements. Protocol reference for interoperability — [dogegen](https://github.com/ledoge/dogegen).

## 🔍 DLP diagnostics

Choose **All Settings → System → Management → DLP diagnostics**. Use **Up / Down** to scroll, **Left / Right** to select an action and **OK** to confirm. **Back** returns to the previous page, then closes the panel.

The first line says whether temperatures and fans are normal, or names the problem. Six cards follow: AI DBL, lasers, DMD chip, fans, iris and brightness. A green dot means a recent reading within its limits, a triangle asks for attention, and a hollow dot means that the value is missing, old or cannot be judged. The limits are the ones used by the alerts below. The page updates by itself from data that the app already holds and adds no reading on the projector. Readings older than 30 seconds are not shown as current.

The technical values are below the cards. **Tools** opens **Iris / DBL**, **RGB trace**, **Wake log** and **LSR**. This layout has not been tested on a projector.

The values come from the cached monitor data. This includes the DLP model and version, SoC, input and Android display timings, brightness, estimated light level, RGB current, thermal limits and fans where available. A dash means no value was supplied. The Android display rate may differ from the actual projection cadence.

**Read DLP** is a manual snapshot for KD11CN on 1.1.52.6. Allow about seven seconds. The app asks the JMGO service for twelve values, with at least 500 ms between calls and a minute between starts in this process. It stops on panel closure, sleep, a pending wake cycle or a failed core integer transport. No register sweep, automatic retries or new polling. It ends with the AI DBL chip check described below, which can send one correction. Service values can reflect saved policy. Physical iris movement remains unverified.

| JMGO service getter | Meaning |
| --- | --- |
| 0x380, 0x214, 0x3b1 | AI DBL, dynamic iris, auto contrast |
| 0x20a, 0x3b3 | Anti-rainbow, high-speed MEMC |
| 0x200, 0x64 | Brightness and raw mode (−1 can be valid) |
| 0x213, 0x212 | Reported aperture in hundredths and raw gear list |
| 0x205 | FPGA version string, if available |
| 0x202, 0x207 | Experimental LSR enable and wheel speed, raw values only |

The two LSR identifiers come from JMGO's bundled JmGOOSConfig. An unsupported getter can return zero. Neither the speed unit nor the meaning of zero is established on KD11CN. There is no wheel control. **Driver nodes** lists names visible in the driver's sysfs directory without opening unknown files.

### Heat and fan alerts

The temperature monitor now starts with the app and runs while the screen is on. It no longer waits for the quick panel. This has not been tested on a projector.

- **Lasers:** a first alert appears 2.5 °C before the firmware reduces brightness (55.5 °C on most KD11CN units), then a second one at 1.5 °C. An alert that is already due at the first reading is no longer ignored.
- **Fans:** an alert appears when a fan that should be turning reads zero three times in a row, which takes about a minute. The firmware itself only reports a stopped fan above 30 % duty.
- **Banner:** laser, DMD and fan banners are on by default. Your earlier choice is kept, and the existing banner switch still turns them all off. Processor banners only appear if you turned the banner on yourself.
- **Fan speed:** the driver reports RPM directly, and the app shows that value.
- **Lens temperature** is read every 30 seconds, because each reading triggers five measurements.

These alerts only inform you. They never change brightness, fans or any other setting. Stock layout still turns the monitor off.

### Laser speckle reduction

Select **Tools → LSR** on KD11CN firmware 1.1.52.6. Compare the JMGO flag with the driver flag. Two ON values indicate an enabled setting. They cannot verify vibration or optical performance. The four colour patches help inspect visible grain. A missing or conflicting flag blocks activation.

Only two confirmed OFF values offer **Test ON · 10s**. This optional experiment is untested on hardware. **STOP** or **Back** requests early restoration to OFF. Software cannot guarantee a hardware stop. Keep the panel open until the result appears. After interruption reopen LSR to verify the flags. See [trial limitations and recovery](docs/LSR.md). There is no speed control.

### RGB history

**Tools → RGB trace** shows up to 90 seconds of raw RGB driver values already read by the monitor from `/sys/class/jmgo_dlp/brightness`. No new polling. Values are driver codes, not measured current or luminance. DBL is the saved preference. Aperture is the reported gear. Minima and maxima are independent per channel. Last wake and successful command pair are timing markers. No hardware DBL state is inferred from them.

For a comparison, play the same moving SDR sequence twice at identical brightness, picture mode and aperture settings, once with DBL off and once on. Close the menu during playback to avoid changing picture brightness. Open **Tools → RGB trace** immediately afterwards and press **Refresh**. Keep the projector settings unchanged during each run. A single sample cannot establish modulation. The trace stays in RAM and is excluded from MQTT.


Press **Mark** after reading to keep a fresh monitor sample and any service report up to 30 seconds old. Every value that changes afterwards shows the marked one in parentheses. For the service values, press **Read DLP** again after the cooldown. **Clear mark** removes the mark. Samples live only in process memory.

### White point for each AI DBL state

On KD11CN firmware 1.1.52.6, use the same manual colour temperature and DUV controls as before. Set the white point once with AI DBL on, then once with it off. A new profile starts with the current firmware values. The app remembers both values together for each DBL state within each picture mode. Reset or undo in the editor updates the active pair.

Allow about two seconds after switching before adjusting the values. Gaming selects the other pair only when it changes the saved AI DBL flag. A short off/on cycle during wake is filtered out. The chip check is not used here. Automatic colour temperature suspends restoration. The gamma curve is unchanged.

To verify on the projector, close the editor, switch DBL, then reopen it and check both numbers. Switch back and repeat after restarting the app. Hardware validation is pending.

### Laser hours and dust detection

**Projector health** and Home Assistant show how long the lasers have been on: the total and the time at each power level (75–100 %, 50–75 %, 25–50 % and below 25 % of full driver level). Time asleep, or with the screen turned off, is not counted. Counting needs the temperature monitor, so it stops in Stock layout.

The firmware has a place for a lifetime counter, but nothing in it ever fills it. For the time before this app began to count, the app therefore uses the **screen-on time that Android has kept since the first setup** or the last factory reset. The app reads it once, about 90 seconds after a start, and adds it to the total and to the 75–100 % level, because its real power is unknown. It is close to the laser time, with two differences: it includes time with the lasers off and sound on, and it misses the last session before a full shutdown. JMGO makes such a shutdown once every 30 times you turn the projector off.

To read this value, the app uses the JMGO service that already sets its other permissions to give itself usage access and the `DUMP` permission. Both stay on the projector.

**Cooling check** looks for dust. Once per evening it measures how much the lasers heat up for their power and fan speed:

- It needs a start after at least three hours off. The coolest lens or laser sensor then gives an estimate of the room temperature.
- After 30 minutes it waits for ten minutes in which laser power, temperature and fan speed are stable. An evening without such a period gives no measurement.
- The first ten measurements in each brightness mode are the reference (**Learning 3 of 10**). Later ones are compared only with reference evenings that had a similar room temperature and laser power, and the remaining difference is deducted.
- **Dust suspected** turns on when the last five comparable measurements, on at least three days, show a rise of about 20 %. A message then appears one minute after a start, at most once a week, never in the middle of a film.

**Extra cooling effort** is the rise in percent. It also rises when the projector moves to a tighter place or an air vent is covered. The reference is the state of the projector when the app starts to learn, so dust that is already there is not detected. After cleaning or moving the projector, choose **Reset cooling reference** at the bottom of Projector health. Laser hours are kept.

The count and the cooling check use the samples that the monitor already takes. They read nothing more from the projector and never change the fans or the lasers. The method was checked with simulated seasons, not yet on a projector.

### Iris and AI DBL recording

**DLP diagnostics → Tools → Iris / DBL** shows the positions that the JMGO service stored for both iris motors, the dynamic iris setting, the laser groups and the firmware's own dark or bright scene flag. **Record 60s** then reads the driver's RGB levels and the lens iris position four times a second for one minute, after a delay of five seconds to close the menu. A message announces the end.

The last four recordings stay on the page until the app restarts. Each one gives the lowest, average and highest level, the biggest step between two samples, how often the level changes direction, the average RGB values per level with the red and blue drift from the brightest level, and the time spent at each aperture. To compare, play the same scene with AI DBL on and off.

Recording only reads. It does not use the driver selector shared with the DMD temperature, never moves the iris and never changes the lasers. It stops when the projector sleeps, when the AI DBL or dynamic iris setting changes, or when the levels cannot be read. All-zero samples are counted apart, because the driver can also print zeros after a failed read. Values are driver codes, not measured light, and the TI guide says that they stay readable while AI DBL controls the lasers. This has not been tested on a projector.

### AI DBL chip check

On KD11CN firmware 1.1.52.6, the app compares the saved AI DBL choice with the state reported by the DLP chip, 30 seconds after boot, 12 seconds after wake, after each change and at the end of **Read DLP**. If they differ, it sends the normal command once and reads the chip again. The top of **DLP diagnostics** shows the requested state, the last state read from the chip, its age, how it was read and any failure cause. **Wake log** keeps the history. The automatic check starts enabled. Switch it with **DBL check** in **Wake log**.

The OFF reading was confirmed on a projector. The ON reading and the correction still need confirmation. If the chip cannot be read, the log says so and nothing is sent.

- **Heat comes first.** Turning AI DBL on makes the firmware set brightness to 100, which would cancel its own thermal reduction. The app never turns AI DBL on by itself unless every laser is at or below 55 °C and the DMD at or below 70 °C. A missing temperature counts as hot. This also applies to the restart below, the Gaming mode helper and the automatic restore, which additionally wait for brightness 100. The normal switch is not affected.
- **Turning on** also requires brightness 100, brightness mode −1, a reported aperture of F/2 to F/5 and Auto Contrast off. Otherwise the difference is only reported.
- **Reads are rare on purpose.** The driver uses one shared selector for this state and for the DMD temperature. A badly timed read can hide one temperature sample from the firmware, which then shows a sensor warning for about five seconds. Two in a row could shut the projector down, so the app selects the DBL state at most once a minute, never retries and does not poll. Please do not poll `/sys/class/jmgo_dlp/function_param` from other tools.

### Optional AI DBL restart

On KD11CN firmware 1.1.52.6, press **DBL restart** in **System → Management → DLP diagnostics → Tools → Wake log** to enable or disable this experimental workaround. It starts disabled. Leave the normal AI DBL switch on if you want it to run. Enabling this feature does not immediately change your picture.

The existing thermal monitor now also reports its sleep and resume transitions to the same wake handler. A public JMGO power broadcast alone cannot trigger a write. After a boot broadcast (30 seconds) or wake event (12 seconds), the app checks the saved preference again. If it is on, the app requests OFF and ON about 250 ms apart. The worker skips the cycle when settings change during the wait, the screen is off, readings are missing, brightness is below 100, brightness mode differs from −1, the reported aperture is outside F/2–F/5, Auto Contrast is on or the projector is not known to be cool. When enabled, this restart replaces the automatic chip check for that event and logs the chip state afterwards. The dynamic iris switch itself is left alone. There is no polling or repeated retry. Events within a minute of the last attempt are suppressed.

You may notice a brief brightness change. Firmware rules can disable the anti-rainbow option and affect brightness or aperture when DBL turns on. If the device shuts down or the service fails between requests, check the normal switch. Android must deliver the event and keep the process alive through the delay. The Gaming mode helper is separate.

### Capture a wake report

Open **DLP diagnostics → Tools → Wake log** once after installing. Confirm AI DBL and either **DBL check** or **DBL restart** are enabled. Allow at least a minute since the last attempt. Put the projector in standby, wake it, wait 20 seconds and press **Refresh** in **Wake log**. After a cold boot wait 35 seconds. Photograph the top of the panel including the latest log entries. Scroll down for older events. Press **Back** twice for the picture values. Refresh only redraws the panel from local state.

- **Worker**, **receivers** and **interactive** describe the app and Android at refresh time. **Asleep** is cumulative deep sleep since boot. **DBL edits** counts calls to the normal setter in this process.
- The newest 12 events are kept locally across app restarts. Process init after a scheduled event without a result can indicate an interrupted timer. **Observed only** means the original app receiver saw a broadcast. That path never starts a DBL cycle.
- **Checks** lists values in read order. Light is brightness, iris is aperture × 100, AC is auto contrast and ? indicates a missing reading or acknowledgement. Checks stop at the first blocker. **Sent** describes the request. **Chip** is the state reported by the DLP chip, when it could be read.
- A later Android screen-on can recover from a missed screen-off after 60 seconds. A repeated STR ON without an intervening OFF also requires evidence of deep sleep. The one-minute cooldown still applies.

<a id="remote-shortcuts"></a>
## 🎛️ Remote shortcuts: freeze, black screen, shutdown timer

Three actions can be assigned to the remote buttons, next to Gaming mode, apps and the others. Nothing changes until you assign one. **None of them has been tried on a projector yet.**

- **Freeze picture** holds the current image. The firmware refuses it in 3D.
- **Black screen** blacks out the picture while the sound continues. The laser stays on, so this is not a way to save power.
- **Shutdown timer** uses the same timer as JMGO's General page. The first press starts 30 minutes, or shows the time left when a timer is running. Press again within four seconds for 1, 2 or 3 hours, then off. JMGO shows a ten-second countdown before switching off and **Back** cancels it.

While the picture is frozen or black, menus cannot be seen. The next key therefore only brings the picture back. Volume, playback and power keys keep working as usual. The picture also comes back by itself after sleep. If it ever stays frozen or black, switch the projector off and on.

The first two need KD11CN on 1.1.52.6. Remote buttons need the Setting Pro accessibility service.

<a id="home-assistant"></a>
## 🏠 Home Assistant

1. Configure the MQTT integration in Home Assistant. Create a dedicated broker account on your trusted local network.
2. On the projector, open **System → Management → MQTT & Home Assistant**, enter the broker address, port and credentials, and match the Home Assistant discovery prefix.
3. Review command permissions, then enable MQTT. Check availability and a temperature sensor before trying any controls.

| Setting | Default or topic |
|---|---|
| Broker port | `1883` |
| Discovery prefix | `homeassistant` |
| Device prefix | `jmgo/<device-id>` |
| Availability | `<prefix>/status` |
| State | `<prefix>/<key>/state` |
| Commands where supported | `<prefix>/<key>/set` |

MQTT starts disabled. General commands default to enabled when you turn on the service. Hardware controls and sensitive data are off by default. The client uses plain MQTT over TCP with QoS 0 and ignores retained commands. Keep the broker off the public internet.

See the [entity definitions](java/com/jmgo/setting/mqtt/Ent.java) and [MQTT implementation notes](docs/reports/REPORT_L5.fr.md).

<a id="privacy"></a>
## 🔒 Privacy

Three inherited transmissions are gone from the app. **Tencent Bugly**, JMGO's crash reporter, started at every launch. The **Settings+ diagnostic report** could be sent to a private server from a row that this app already hid. The Settings+ event log and its crash entries stay in the app's private storage, limited to two files of about 192 KB. **JMGO's name request** sent the serial number, MAC addresses, model and system version to `content.holatek.cn` until a name was received or chosen. The projector keeps its current name, and you can still rename it in the menu.

The app still contacts these services for its own functions:

- **GitHub** for app updates.
- **Open-Meteo** and **MET Norway** for the outdoor weather and its city search.
- **JMGO** (`arwen.holatek.cn`) to find a default city when none is selected, and `www.jmgo.com` to detect Wi-Fi sign-in pages.

## 🧭 Troubleshooting

- **An option is missing.** Check the active HDMI source, signal format and picture mode. For 3D, verify that the player and receiver pass the requested format.
- **The iris and black-level settings interact.** Try each separately. Active iris or automatic contrast can prevent the gaming helper from restoring AI DBL.
- **A VPN prompt appears.** Region Guard is an optional local network filter. Leave it disabled if you do not need it. App updates do not require it.
- **An update fails.** Check connectivity and free space, then try the manual check. If the signature differs, verify the release before changing the installed app.

[Report an issue](https://github.com/DominoLeChat/jmgo-settings-pro/issues) with your exact model, firmware, app version, input format and steps to reproduce it. Remove credentials, device IDs and network details from logs.

<a id="building"></a>
## 🛠️ Building

Use Linux x86-64, a full JDK 17, Python 3.9+, Bash, GNU coreutils, tar, xz, zip and Android build tools with `aapt2`, `zipalign` and `apksigner` on your PATH.

```bash
git clone https://github.com/DominoLeChat/jmgo-settings-pro.git
cd jmgo-settings-pro
bash scripts/prepare.sh
bash scripts/build.sh
bash scripts/compare.sh
bash scripts/ci-check.sh
```

The output is an **unsigned** `work/JMGO-Setting-Pro.apk`. Sign personal builds with your own key. They cannot update official project builds in place. The original L13 signing helpers are historical tools.

<details>
<summary>Source layout, checks and firmware research</summary>

- `scripts/prepare.sh` verifies the input checksums, assembles the tool JARs and extracts the decoded source from `chunks/`. Commit edits in `overrides/` or the build scripts. Changes in `work/` are temporary.
- `scripts/brand.py` applies the app identity and update hooks to a disposable copy. The [updater](java/com/jmgo/setting/update) and [MQTT code](java/com/jmgo/setting/mqtt) compile into classes7.dex.
- The [release workflow](.github/workflows/release.yml) runs [update policy tests](tests/ReleaseTest.java), checks the package and label, and compares 3,728 APK entries with the L13 baseline. The build allows the seven original differences and one additional HTML asset. Existing static diagnostics are tracked against the baseline. The build rejects new linkage or type errors and missing manifest classes.
- The release workflow publishes signed APKs only on the upstream main branch. It checks the APK certificate before publication. Keep private keys, credentials and backups outside Git. New releases need a higher version code, a matching stable tag, version name and APK filename, and new [release notes](.github/release-notes.md), which become the text of the GitHub release.
- For deeper checks, set `JMGO_FWSMALI` and `SWITCH_REF` before running `bash scripts/check.sh`. The external framework and decoded L2 reference are separate from the standard build.

The original research is mostly in French. Start with the [firmware research index](docs/REPRISE.md), [HDR and iris study](docs/analysis/HDR_GAMING_IRIS_STUDY.fr.md), [firmware migration notes](docs/analysis/I1_NOTES.md), [L13 report](docs/reports/REPORT_L13.fr.md) and [backup checklist](docs/FIRMWARE.md).

</details>

## 🤝 Credits

Independent community project based on JMGO Settings and Settings+. Thanks to **Avlaak**, **rrrr44** and **Yurilla** for their earlier work. JMGO Setting Pro is unaffiliated with JMGO. Manufacturer components and third-party contributions retain their respective terms.
