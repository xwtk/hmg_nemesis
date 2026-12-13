# incognito

First pass at keeping the Gen5W head unit's remote-management surface looking
stock while NEMESIS is installed. Branch only; not merged, not wired into the
installer yet.

## Why this exists

Kia can query a Gen5W unit over OMA-DM (`DevInfo`, `DevDetail`, SCOMO inventory,
update history) and can push FUMO/SCOMO packages. The stock DM client does not
hash `/system` or enumerate installed packages, so NEMESIS's APK/ODEX patches
are not visible in the DM tree. The remaining risk is a pushed detector package
or a future inventory change.

This branch keeps the DM client enabled and answering stock values, and makes
the FUMO/SCOMO download and install path a no-op. Telematics, SOS, Kia Connect
and remote start are not touched.

## What it patches

- `HKMC_DMClient_OTA.odex`
  - `a/g.confirmDownload` and `confirmUpdate` return `false`
  - `a/g.executeUpdate` returns `null`
  - `a/g.executeFwUpdate` returns
- `libvdmscomo.so`
  - `VdmScomoDpProxy.resumeDLSession` and `executeInstall` are `bx lr`
- `libvdmfumo.so`
  - `VdmFumoProxy.resumeDLSession` and `executeFwUpdate` are `bx lr`

The DM read handlers are untouched, so a query still returns the stock `SwV`,
part number, and update history. A pushed package is accepted at the protocol
level but never downloads or installs.

`dm-guard.sh` is the blunt fallback: disable only
`com.hkmc.system.app.OTAClient`. It stops DM/OTA while leaving telematics alone.

## Layout

- `make_stealth.py` — regenerates the patched odex/libs from a unit tree
- `artifacts/` — generated patched files; gitignored, firmware-derived
- `dm-stealth.sh` — apply/restore/status/props/purge on the unit
- `dm-guard.sh` — hard-stop fallback
- `remote-management.md` — the full static analysis and evidence

## Generate

The patched files are not committed because they are firmware-derived. Generate
them from a unit tree with the same layout as the kiasim pull. Needs Python 3 and
`androguard` (`pip install androguard`):

```sh
python incognito/make_stealth.py --tree /path/to/tools/unit/tree
```

This writes `incognito/artifacts/HKMC_DMClient_OTA.odex`,
`libvdmscomo.so`, and `libvdmfumo.so`.

## Deploy

Push the whole `incognito/` folder, including `artifacts/`, to the unit, then
run as root:

```sh
sh /data/local/tmp/incognito/dm-stealth.sh on
sh /data/local/tmp/incognito/dm-stealth.sh status
sh /data/local/tmp/incognito/dm-stealth.sh props
```

`off` restores the `.orig` backups. `purge` clears the OTA history prefs and
the VCRM spools.

Re-run `on` from `ota-finish.sh` after any signed full update, since that
replaces the odex and the libraries.

## Caveats

- Static verification only. No live unit boot or pushed-package test yet.
- The runtime may reject the modified odex. The script backs up the originals
  as `.orig`; `off` restores them.
- The server may see the pushed package as declined or failed. It does not see
  a jailbreak, but the update anomaly is visible.
- VCRM log/diagnostic upload is handled by the telematics service and is not
  covered here. Keep NEMESIS services from crashing and clear the VCRM spools.
- A signed full update replaces the patched files. Reapply.
- Warranty/legal risk is yours. Blocking or spoofing safety-adjacent services is
  not part of this branch.
