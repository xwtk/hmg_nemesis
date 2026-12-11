# NEMESIS development framework (Linux ext4 tree)
NATIVE := native/nemesis
MANAGER := manager/NEMESIS.apk

.PHONY: all native porter manager packages examples test-emu test-hooks test-meta test-db test-log clean

all: native porter manager packages examples

native:
	$(MAKE) -C native

# porter.jar is the shared dex engine, installed with NEMESIS; porter-host.jar runs tools/porter.sh on a PC.
porter:
	bash tools/build_porter.sh

test-meta:
	mkdir -p out
	cc -Wall -Wextra -o out/meta_host_test tests/meta_host_test.c native/ini.c native/meta.c
	./out/meta_host_test

test-db:
	mkdir -p out
	cc -Wall -Wextra -o out/db_host_test tests/db_host_test.c native/db.c
	./out/db_host_test

test-log:
	mkdir -p out
	cc -Wall -Wextra -Itests/stub -o out/log_host_test tests/log_host_test.c native/util.c
	./out/log_host_test

manager:
	$(MAKE) -C manager

packages: native
	mkdir -p out examples/usb-stick-install/packages
	python3 tools/make_nemesis_package.py packages/usb-handler -o out/usb-handler.zip
	python3 tools/make_nemesis_package.py examples/package-hello -o out/hello.tool.zip
	python3 tools/make_nemesis_package.py examples/package-hello-v2 -o out/hello.tool-v2.zip
	python3 tools/make_nemesis_package.py packages/adb-tcp -o out/adb.tcp.zip
	python3 tools/make_nemesis_package.py packages/wireless-projection -o out/wireless.projection.zip
	cp -f out/hello.tool.zip examples/usb-stick-install/packages/hello.tool.zip
	# private packages (.gitignore), absent in a public clone
	if [ -d packages/busybox ]; then python3 tools/make_nemesis_package.py packages/busybox -o out/busybox.zip; \
	else echo "skip busybox (not in the public tree)"; fi
	if [ -d packages/voicehandler-vr-gates ]; then \
		python3 tools/make_nemesis_package.py packages/voicehandler-vr-gates -o out/voicehandler.vr-gates.zip && \
		mkdir -p examples/usb-stick-voicehandler-vr-gates/packages && \
		cp -f out/voicehandler.vr-gates.zip examples/usb-stick-voicehandler-vr-gates/packages/voicehandler.vr-gates.zip; \
	else echo "skip voicehandler-vr-gates (not in the public tree)"; fi
	mkdir -p examples/usb-stick-adb/packages examples/usb-stick-wireless/packages
	cp -f out/adb.tcp.zip examples/usb-stick-adb/packages/adb.tcp.zip
	cp -f out/wireless.projection.zip examples/usb-stick-wireless/packages/wireless.projection.zip

examples:
	mkdir -p examples/usb-stick-execute examples/usb-stick-install/packages examples/usb-stick-open
	cp -f examples/execute-hello/NEMESIS.data examples/usb-stick-execute/NEMESIS.data
	cp -f examples/execute-hello/NEMESIS.sh examples/usb-stick-execute/NEMESIS.sh
	cp -f examples/open-manager/NEMESIS.data examples/usb-stick-open/NEMESIS.data

# Needs the QEMU lab (system image + emulator), which is not part of the published sources.
test-emu: native packages
	@[ -d "$${NEMESIS_EMU_DIR:-}" ] || { echo "test-emu needs NEMESIS_EMU_DIR (the QEMU lab); not published"; exit 1; }
	python3 tests/emu_nemesis_flow.py

test-hooks:
	python3 tests/setup_press_test.py
	python3 tests/store_logic_test.py
	python3 tests/drawer_logic_test.py
	python3 tests/health_logic_test.py
	python3 tests/check_manager_apk.py
	bash tests/pkg_live_snapshot.sh
	python3 tests/pkg_livepatch_check.py
	@# head-unit toolbox mv takes no options: `mv -f` fails and moves nothing
	@! grep -rnE --include='*.sh' --include='*.py' --include=NEMESIS.data '(^|[^a-z_])mv -[a-z]' \
		usb_bundle boot packages tools "../USB package path" "../USB OTA troubleShooter path" || \
		{ echo "FAIL: mv with an option in a head-unit script"; exit 1; }

clean:
	$(MAKE) -C native clean
	$(MAKE) -C manager clean
	rm -f out/*.zip
