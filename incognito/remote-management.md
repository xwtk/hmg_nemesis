> Analysis was done against the kiasim unit tree. Paths like
> `tools/unit/tree/...` are relative to that tree; `make_stealth.py --tree`
> consumes the same layout.

# Remote management: what Kia can query and do

Static analysis of the shipped 2022 EV6 USA (Gen5W, `V015.012.260507`) firmware in
`tools/unit/tree` and the update tars. **No live DM or VCRM session was captured**;
everything below is from the APK/ODEX, assets, native libraries, and system files
unless explicitly marked otherwise.

## Verdict

- **Yes, the head unit has a remote management channel.** It is an OMA-DM client
  (Red Bend vDirect Mobile 11.2) plus a VCRM 2.0 log/diagnostic channel, both running
  as `android.uid.system`.
- **It cannot read arbitrary files or hash `/system`.** The DM session reports a fixed
  tree of version/ID strings and update state. It is not an attestation channel.
- **NEMESIS in its present form is not visible to that tree.** It patches system APKs,
  ODEX files and libraries, and adds `/data`-side packages; the DM client does not
  enumerate installed packages or check file hashes.
- **The stronger detection path is VCRM.** Kia can request AVN system/error logs,
  dropbox/TMOS logs, and vehicle diagnostics on demand. Crashes, ANRs or service
  restarts caused by the patched apps are the realistic exposure, not the DM inventory.
- **Kia can force a signed stock update** (FUMO/SCM) and can block the VIN/IMEI at the
  backend. The shipped LAWMO (remote lock/wipe) library is present but **not wired into
  this DM tree**, so there is no evidence of a remote command that bricks the unit.

## 1. Components

| Component | Package / file | Role |
|---|---|---|
| DM / OTA client | `com.hkmc.system.app.OTAClient` → `/system/app/HKMC_DMClient_OTA.apk` + `.odex` | Red Bend VDM engine, DM tree handlers, FUMO/SCOMO, LAWMO library (unused) |
| DM UI / CCU handler | `com.hkmc.system.app.DMClient` → `/system/app/HKMC_DMClient.apk` + `.odex` | update UI, MICOM/CCU transport, triggers the OTA client |
| Telematics service | `com.hkmc.telematics.service` → `/system/app/HKMC_TAppService.apk` + `.odex` | SMS, provisioning, Kia Connect commands, VCRM 2.0, MOF config owner |
| Telematics DB | `com.hkmc.telematics.common.db` → `/system/app/HKMC_TelematicsProvider.apk` | provisioning/VCRM/vehicle setting database |
| Modem FOTA | `com.android.HKMC_ModemFoTAService` | modem firmware update |

Both the OTA client and the telematics service declare
`android:sharedUserId="android.uid.system"`. They can reboot, write system files, read
telephony/SMS, and change phone state.

### Trust and transport

| Item | Evidence |
|---|---|
| DM server, US Kia | `res/raw/mofgen2_us_kia.conf`: `HTTP.host = prd.hatatms1.com`, `HTTP.port = 8005`, `HTTP.ssl = true`, `USER.id = tms`, `USER.pw = kmagen2`, `HTTP.request.from = TMU`, `HTTP.request.to = ISS` |
| DM server, US Hyundai | `mofgen2_us.conf`, same host, port `8002`, password `hmagen2` |
| DM server, KR | `prd.kr-connected.hyundai.com:8002` (production), `stg.kr-connected.hyundai.com` (staging) |
| Other regions | `basesbs.ccs.hmgics.com`, `india-connected.ccs.in-hmgmobility.com`, `ccs-connected.hyundaijapan.com`, `tmsmwg2.hyundaibluelink.com.cn`, `prd.hatatms1.com` |
| Runtime config | telematics service writes/reads `mofgen2.conf` under `/data/data/com.hkmc.telematics.service/files/` (or `/securedata/...` on UNECE builds), populated from its provisioning DB |
| Server trust | `KeyStoreLoader` loads `AndroidCAStore` and allow-lists root aliases; the private root is `f9f2320c.0` = `CN=HKMC_TMS_Certification_Authority` in `/system/etc/security/cacerts/` |
| OTA package trust | `/system/etc/security/otacerts.zip` → `daudio.x509.pem` (`O=Hyundai Mobis`); `otaagentd` verifies the package RSA signature |
| DM client auth | `getClientAuthName()` = `VIN:<VIN>_AVN` (`getDeviceId()` returns `AVN`); `getClientAuthSecret()` = `fota_<authName>_hmc`; SyncML `auth-md5`. `DevInfo/DevId` separately reports `IMEI:<...>` |
| DM account in tree | `./DMAcc/sptek/...`; default address in `assets/dm_tree.xml` is `http://prd.kr-connected.hyundai.com:8002/dm/message` |

### Triggers

The OTA client registers for `BOOT_COMPLETED`, `USER_LOGGED_IN`,
`IGN_ON_AND_ACC_ON`, `CMD_REQUEST`, `CMD_START_TRY_TO_OTA_UPDATE`,
`CMD_CANCEL_ACTIVE_SESSION`, `CMD_PAUSE_ACTIVE_SESSION`, `SWUPDATE_START_FOTA`,
`CMD_START_SCOMO_SESSION`, and `ota.remoteTask`. It also includes SMS handling
(`SMS-assembly`, `triggerNIADmSession`, `SMS : msgID/totalCount/seq`); the US MOF
config declares `SMS.headers = TID,VIN,From,To,Status,Reason,MsgID,Language,Offset,Version`.
On boot it logs `MSG_SEND_VERSION_CHECK_IF_BOOT_COMPLETED`, so a version check can be
client-initiated.

## 2. What the DM tree reports

The tree template is `assets/dm_tree.xml` (and `tree_neptune*.xml`). The runtime values
are filled by `OTAClientTreeIoHandler` and `OTAClientScomoTreeIoHandler`.

### DevInfo

| Node | Source |
|---|---|
| `DevInfo/Bearer` | `getDeviceBearer()`: `gsm.operator.alpha` / `gsm.operator.numeric` mapped to carrier |
| `DevInfo/DevId` | `getDeviceIMEI()` (`IMEI:<...>`) |
| `DevInfo/Man`, `Mod`, `DmV`, `Lang` | `MOBIS`, model string, DM version, locale |
| `DevInfo/Ext/ExtraDevInfo` | `ro.btaddr` as `MAC:<...>` |
| `DevInfo/Ext/PackageName` | composite of manufacturer/model/region/year/options, **not installed packages** |
| `DevInfo/Ext/NADID` | NAD/telematics ID |
| `DevInfo/Ext/UpdateHistory` | `OTA_Pref` key `ota_map_update_result_history`, parsed to result codes |
| `DevInfo/Ext/HKMC/Controller`, `ControllerDetail` | external controller information |

### DevDetail

| Node | Source |
|---|---|
| `DevDetail/Bearer`, `DevTyp`, `OEM`, `LrgObj` | network, `AV`, `HMC`/`KMC`/`GEN` |
| `DevDetail/FwV` | firmware/micom version (`fGetFwVersion`, default `1.2`; `getDeviceExtFWVersion`, default `micom 0.0`) |
| `DevDetail/SwV` | `getSWVersion()`: reads `ro.build.product2`, splits it, calls `getDeviceExtSWVersion()`, which also uses `ro.build.product`, `ro.product.locale.region`, `ro.product.sop_year`, `ro.build.date*`, brand/manufacturer/region/platform/option fields |
| `DevDetail/Ext/HKMC/Man`, `Mod`, `CarModel`, `ModelYear`, `Region` | `Mobis`, model, `ro.build.product`, `ro.product.sop_year`, region |
| `DevDetail/Ext/HKMC/Mod_Option1/2/3` | option fields (`***` default) |
| `DevDetail/Ext/HKMC/Category` | `sys.product.partnumber` (AVNT part number), default `95910CE000` |
| `DevDetail/Ext/HKMC/AreaCnt` | default `40` |
| `DevDetail/Ext/HKMC/Max_FUMO_Version`, `RequiredUSB` | update capability flags; `RequiredUSB` is hardcoded `false` in this build |
| `DevDetail/Ext/HKMC/DLRecovery`, `dmResult`, `UsbUpdateTime` | download recovery/result/USB update state |

### SCOMO / ECU inventory

`OTAClientScomoTreeIoHandler` exposes:

- `ECUINFO_AVNT_CAN_ID`, `ECUINFO_PAKAGE_TYPE`, `ECUINFO_MEM_TYPE`,
  `ECUINFO_RECOVERY_REQUIRE`, `ECUINFO_ECU_STATE`, `ECUINFO_AVNT_PART_NUMBER`,
  `ECUINFO_AVNT_SW_ID`, `ECUINFO_PARTITION`
- `ECUINFO_VESS_*`, `ECUINFO_EAMP_*`, `ECUINFO_ADP_*`, `ECUINFO_MKBD_*` (CAN ID, part
  number, SW ID)
- `CLIENT_AAUTHNAME_IO_HANDLER`, `CLIENT_AAUTHSECRET_IO_HANDLER`
- `DEVDETAIL_EXT_HKMC_MAX_FUMO_VER`, `REQUIRED_USB`, `AREA_CNT`, `CATEGORY`

The AVNT part number comes from `sys.product.partnumber`; VESS/EAMP/ADP/MKBD values
come from `/oem_data/integrated_unit3_version.json` and
`/oem_data/integrated_unit4_version.json` (or their defaults `96390KL000`,
`96370KL200`, `96375KL000`). Several SCOMO getters in this build return empty strings
or fixed values; the inventory is not a full package list.

### Update/FUMO/SCM

`assets/dm_tree.xml` gives the server ACL `Add/Delete/Get/Replace/Exec` on the root,
`SCM`, `ManagedObjects/FUMO`, `DevInfo`, and `DevDetail`. It can:

- `SCM/Download/*`: set `PkgID`, `PkgURL`, `Status`, and `Exec DownloadInstall`
- `SCM/Inventory/Deployed/*`: read/replace/delete component records
- `SCM/Ext/FwUpgrade`: set the FwUpgrade flag
- `ManagedObjects/FUMO/*`: `State`, `DownloadAndUpdate`, `Update`, `PkgVersion`,
  `PkgName`, `Ext/Usbupgrade`

The client accepts only packages that `otaagentd` verifies against the Mobis OTA
certificate. A server cannot push an unsigned package.

## 3. What is *not* reported

- No file hashes, `/system` digest, boot image digest, or verified-boot state.
- No installed-package enumeration: `getInstalledPackages` appears in the ODEX string
  pool but no code in the OTA client or telematics service calls it.
- No arbitrary file read, shell, `logcat`, or `dumpsys` command from the DM tree.
- No LAWMO node in the default tree, and no `VdmLawmo`/`LawmoHandler` instantiation was
  found in the OTA client. `libvdmlawmo.so` and the `LawmoHandler` interface are shipped
  but dead in this build. (The server could `Add` a node, but there is no handler to
  execute it.)

## 4. VCRM 2.0: the real log/diagnostic channel

The telematics service (`HKMC_TAppService`) implements VCRM 2.0. Cloud requests are
handled as `received_vcrm2_system_log_request`, `received_vcrm2_error_log_request`,
`received_vcrm2_log_end_request`; the unit sends `send_VCRM_system_log_to_center`,
`send_VCRM_error_log_to_center`, `send_VCRM_dmc_rule_error_to_center`.

Endpoints seen in the service:

| Endpoint | Purpose |
|---|---|
| `/vcrm/avn/userlog` | user log |
| `/vcrm/avn/stdlog` | standard log |
| `/vcrm/avn/fulllog` | full log |
| `/vcrm/avn/errlog` | error log |
| `/vcrm/avn/fulllogreq`, `/vcrm/avn/errlogreq` | request upload |
| `/vcrm/avn/logtrsconfirm` | upload confirmation |
| `/vcrm/drv/everylog`, `/vcrm/drv/info`, `/vcrm/drv/ecustate`, `/vcrm/drv/dtc` | driver/ECU/DTC diagnostics |
| `/vcrm/dmcRuleErr` | DMC rule error |
| `/infobigdata/snapshot` | big-data snapshot |

Local spools:

- `/data/system/dropbox/vcrm_log/` (`SystemLog`, `ErrorLog`, `Error_Log`, `System_Log`)
- `/storage/log/vcrm_log/` (`Error_Log/error_acn`, `error_remote`, `error_comm`,
  `error_vr`)
- `/storage/log/TMOS/`
- `/storage/log/backup_data/VehicleSetting.xml`

The cloud provisioning flags that enable collection are stored in the telematics DB:
`vehicleVcrmAllLog`, `vehicleVcrmAllDiag`, `vehicleVcrmStaInfo`,
`vehicleVcrmEcuStatus`, `vehicleVcrmDtc`, `vehicleVcrmGps`, `VCRMDmcRule`,
`VCRMDmcRuleCondition`. The cloud can turn them on or off. The unit also has
`com.hkmc.tmos.ReportRequest` with a `FilePath` extra.

This is the channel that can expose a patch indirectly: a crashing/restarting patched
app, an ANR, a service failure, or a log line left by a NEMESIS service.

## 5. Other remote capabilities

- **Kia Connect / Bluelink commands** in the telematics service:
  `TID_REMOTE_START`, `TID_REMOTE_STOP`, `TID_CHECK_VEHICLE_STATUS`,
  `TID_REMOTE_DOOR_OPEN/CLOSE`, `TID_FIND_MY_CAR`, `TID_FIND_MY_CAR_WITH_SVM`,
  `TID_REMOTE_HORN_LIGHT`, `TID_REMOTE_WINDOW_OPEN/CLOSE`,
  `TID_REMOTE_TAIL_HAZARD_LAMP`, `TID_SOS`, `TID_ACN`, `TID_TRACKING_START/STOP`.
- **FOTA lock/unlock**: `com.android.intent.action.fotalocked` / `fotaunlocked` and
  `SWUPDATE_START_FOTA` are registered by the telematics service.
- **Backend block**: the VIN is the client identity (`VIN:<VIN>_AVN`), with the IMEI
  reported separately in `DevInfo/DevId`; Kia can disable the account/vehicle
  server-side independently of the head unit.
- **Signed reflash**: FUMO/SCM can replace `/system` with a stock image. It does not
  need a working DM tree on the unit, only the update channel. A `/data` payload can
  survive unless the package wipes data.

## 6. NEMESIS visibility

`tools/unit/nemesis/nemesis-state.tar` shows what the current payload changes:

| Changed | Detail |
|---|---|
| `backup/wireless.carplay.bt/` | `HKMC_DiPO.apk/.odex`, `Iap2ServerApp.apk/.odex`, `libCarPlay*.so` |
| `backup/projection.tbt/` | `HKMC_GPM.apk/.odex`, `HKMC_DiPO.apk/.odex`, `Iap2ServerApp.apk/.odex` |
| `backup/wireless.carplay.aa/` | CarPlay/AA libs and props |
| `backup/tilepad/`, `tilepad-tweaks/` | tilepad app/config |
| `packages.db` | `usb-handler`, `nemesis.update-monitor`, `wireless.carplay.aa`, `tilepad` |
| `ota-finish.sh` | `rm -rf /storage/upgrade/*; sync; reboot` |
| `props` | `persist.sys.iap2.wifi`, `persist.iap2.iden.wireless` |
| `update-monitor` | tracks `1.16.9 -> 1.17.3` |

It does **not** show `build.prop`, `sys.product.partnumber`, `ro.build.product*`,
`ro.product.sop_year`, or `ro.build.date*` changes. Therefore a stock DM query would
still see the stock `SwV`, model, part number, and update history unless one of these
happened:

1. The patch was installed through a USB/OTA path that set
   `usbUpdateTrigger`/`ota_map_update_result_history` or left
   `/storage/upgrade/install_list.xml`/`_update_complete.cfg` behind. NEMESIS's
   `ota-finish.sh` clears `/storage/upgrade`, but **does not clear `OTA_Pref`**.
2. A patched app crashed/ANR'd or a NEMESIS service failed, and the telematics service
   uploaded the system/error log through VCRM.
3. A patched APK changed its `versionName`/`versionCode` and a future firmware adds
   package inventory to the DM tree (not present in this build).
4. Kia compares the reported `SwV` to its expected value and the patch changed one of
   the source props (it does not, in the current state).

## 7. Keeping the reported surface consistent

This is the practical "trick the query" design, ordered by risk.

### A. Do not change the reported properties

Leave these alone (or set them back to stock):

```
ro.build.product
ro.build.product2
ro.build.product3
ro.build.date
ro.build.date.releaze
ro.product.locale.language
ro.product.locale.region
ro.product.sop_year
ro.product.model
ro.product.brand
ro.product.ota
ro.btaddr
sys.product.partnumber
tcc.gps.fwversion
```

NEMESIS already patches only APK/ODEX/SO files, so this is the current state.

### B. Sanitize local update records

NEMESIS clears `/storage/upgrade/*`, but the DM history lives in shared preferences:

`/data/data/com.hkmc.system.app.OTAClient/shared_prefs/otapreference_name.xml`

Keys seen in `c/b.smali`: `ota_map_update_result_history`, `usbUpdateTrigger`,
`ota_exec_command`, `ota_system_version_of_source_version`,
`ota_system_version_of_target_version`, `scomo_update_status`,
`ota_dl_update_status`, `ota_target_version`, `ota_install_time`,
`ota_navi_version`, `ota_map_update_retry_count`. Clear the history keys after a manual
install, or keep them stock.

Also clear the VCRM spools and dropbox if they contain patch-related failures:

```
/storage/log/vcrm_log/
/data/system/dropbox/vcrm_log/
/storage/log/TMOS/
/storage/log/backup_data/VehicleSetting.xml
```

### C. Disable or redirect VCRM

The VCRM flags are cloud-provisioned in the telematics DB; setting them off locally
stops collection until the next provisioning. The log endpoints are on the same
telematics/MOF host, so a firewall rule can drop `/vcrm/*` while leaving the rest of
Kia Connect alone. This is the lowest-effort way to remove the log-based exposure; it
does not spoof the DM inventory, it just removes the stronger channel.

### D. Block the DM/MOF hosts

Drop traffic to the MOF/DM hosts and the OTA CDN from the unit:

```
prd.hatatms1.com:8002/8005
prd.kr-connected.hyundai.com:8002
basesbs.ccs.hmgics.com:8002
*.vdm.hyundai.com
```

The unit then looks offline to the DM server. This is easy but visible: no inventory,
no update status, and Kia Connect may show the car as unreachable. It is not a spoof.

### E. Spoof the DM reporter

Two options:

1. **Patch the reporter.** Replace the OTA client code so it returns stock values and
   ignores FUMO/SCM commands. It runs as `android.uid.system`, so a `/system` patch is
   possible. Risks: the APK signature/shared UID, the ODEX checksum, and the next
   signed update overwriting it. This is simpler than implementing SyncML.
2. **MITM the DM server.** `KeyStoreLoader` allow-lists the HKMC TMS CA
   (`f9f2320c.0`) plus public roots. To intercept you would need a server certificate
   chaining to one of those, or replace the CA file with your own under the same alias.
   The client auth is `VIN:<VIN>_AVN` / `fota_<...>_hmc` with an MD5 nonce, so the
   proxy must use the car's credentials and handle the SyncML session, not just replay
   a static response. This is a project, not a one-line hosts entry.

Patching the reporter is the only way to answer every query with a coherent stock
inventory without running a SyncML server.

**Implemented stealth patch:** `incognito/` keeps
`com.hkmc.system.app.OTAClient` enabled and answering the DM tree, and makes the
FUMO/SCOMO download/install path a no-op:

- `HKMC_DMClient_OTA.odex` → `a/g.confirmDownload` and `confirmUpdate` return
  `false`; `executeUpdate` returns `null`; `executeFwUpdate` returns.
- `libvdmscomo.so` → `VdmScomoDpProxy.resumeDLSession` and `executeInstall` are
  `bx lr`.
- `libvdmfumo.so` → `VdmFumoProxy.resumeDLSession` and `executeFwUpdate` are
  `bx lr`.

The DM read handlers (`DevInfo`/`DevDetail`/SCOMO inventory) are untouched, so the
server still gets stock `SwV`, part number, and update history. A pushed package is
accepted at the protocol level but never downloads or installs. `incognito/dm-stealth.sh on`
applies the files and force-stops the OTA client; `off` restores the `.orig` backups;
`purge` clears the OTA prefs and VCRM spools. The server may see a declined/failed
update, but not a jailbreak. A signed full update replaces the odex/libs; re-run `on`
from `ota-finish.sh`.

### F. Do not disable the telematics service

`com.hkmc.telematics.service` handles SOS/ACN, remote start, door/window, tracking, and
VCRM provisioning. Disabling it removes safety features and makes the car obviously
offline. Disabling only `com.hkmc.system.app.OTAClient` stops DM/OTA but leaves the
telematics service and VCRM intact; the cloud still sees the car but no DM inventory.

`incognito/dm-guard.sh on` does that last part: it disables only the OTA/DM package, so
the DM query and the FUMO/SCM package path are dead while SOS and Kia Connect keep
running. `off` restores it for dealer service. `purge` clears the OTA history prefs and
the VCRM spools after the client is disabled. The guard does **not** cover VCRM log
uploads, which live in the telematics service.

## 8. What Kia can do if it decides to act

| Action | Evidence | Effect |
|---|---|---|
| Query DM inventory | DM tree, `DevInfo`/`DevDetail`/SCOMO | sees version props, part numbers, update history, no hashes |
| Pull VCRM logs/diagnostics | `/vcrm/*`, VCRM flags | sees system/error logs, DTC/ECU/GPS data |
| Push signed stock update | FUMO/SCM, `otacerts.zip` | overwrites `/system`; may remove the patch |
| Lock FOTA | `fotalocked`/`fotaunlocked` | stops further updates, not a brick |
| Block VIN/IMEI server-side | client auth identity | disables Bluelink/remote services |
| Remote vehicle commands | TIDs in telematics service | start/stop, doors, windows, horn, tracking |
| LAWMO lock/wipe | library shipped, not wired | not reachable in this build |

Kia cannot prove a file-level patch from the DM tree alone. They can prove a version
mismatch if one of the reported props changed; they can see failures if the patch
causes logs; and they can replace the whole `/system` with a signed update.

## 9. Verification plan

To turn the static claims into a live capture without a car:

1. Boot the stock unit in the lab.
2. Point `mofgen2.conf` at a local TLS proxy (or a local HTTP server if `HTTP.ssl` is
   temporarily set false) and capture the SyncML request from the OTA client.
3. Assert the request contains the DM tree paths and the `SwV`/`DevInfo` values from
   the table above.
4. Run the same query after applying NEMESIS and diff the reported values and the
   VCRM spools. The expected result is: no DM diff, but possible VCRM log entries.

For a pure static check, compare `build.prop` and `sys.product.partnumber` before and
after the patch; those are the only props the DM tree trusts. Then inspect
`otapreference_name.xml` and the VCRM spools.

## References

- `tools/unit/tree/app/HKMC_DMClient_OTA.apk` → `assets/dm_tree.xml`,
  `assets/tree_neptune*.xml`, `res/raw/mofgen2_*.conf`, `assets/RootCA_USERTrust.crt`
- `tools/unit/tree/app/HKMC_DMClient_OTA.odex` → `OTAClientTreeIoHandler`,
  `OTAClientScomoTreeIoHandler`, `OTAClientDevUtil`, `mof/MofHandler`,
  `mof/TAppService`, `KeyStoreLoader`
- `tools/unit/tree/app/HKMC_TAppService.odex` → VCRM, provisioning, Kia Connect TIDs
- `tools/unit/tree/app/HKMC_TelematicsProvider.odex` → telematics DB
- `tools/unit/tree/etc/security/cacerts/f9f2320c.0` → HKMC TMS CA
- `tools/unit/tree/etc/security/otacerts.zip` → Mobis OTA cert
- `tools/unit/nemesis/nemesis-state.tar` → current NEMESIS changes
