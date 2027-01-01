# NEMESIS development framework (Linux ext4 tree)
NATIVE := native/nemesis
MANAGER := manager/NEMESIS.apk

.PHONY: all native porter manager packages examples test-emu test-hooks test-meta test-zip test-db test-log test-verify test-update test-md5 test-space test-setting test-ota test-svc test-usb-install test-usb-handler test-wake test-try test-queue clean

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

test-zip:
	mkdir -p out
	cc -Wall -Wextra -o out/zip_host_test tests/zip_host_test.c native/zip.c native/ini.c native/meta.c -lz
	./out/zip_host_test

test-db:
	mkdir -p out
	cc -Wall -Wextra -o out/db_host_test tests/db_host_test.c native/db.c
	./out/db_host_test

test-log:
	mkdir -p out
	cc -Wall -Wextra -Itests/stub -o out/log_host_test tests/log_host_test.c native/util.c native/db.c
	./out/log_host_test

test-verify:
	mkdir -p out
	cc -Wall -Wextra -Itests/stub -o out/verify_host_test tests/verify_host_test.c native/verify.c
	./out/verify_host_test

test-update:
	mkdir -p out
	cc -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/update_host_test tests/update_host_test.c native/md5.c native/util.c native/db.c native/ini.c native/meta.c
	./out/update_host_test

test-md5:
	mkdir -p out
	cc -Wall -Wextra -o out/md5_host_test tests/md5_host_test.c native/md5.c
	./out/md5_host_test

test-space:
	mkdir -p out
	cc -Wall -Wextra -o out/space_host_test tests/space_host_test.c
	./out/space_host_test

test-setting:
	mkdir -p out
	cc -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/setting_host_test tests/setting_host_test.c native/util.c native/db.c native/ini.c native/meta.c
	./out/setting_host_test

test-ota:
	mkdir -p out
	cc -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/ota_host_test tests/ota_host_test.c native/util.c native/db.c
	./out/ota_host_test

test-svc:
	mkdir -p out
	cc -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/svc_host_test tests/svc_host_test.c native/wake.c native/db.c
	./out/svc_host_test

test-usb-install:
	mkdir -p out
	cc -Wall -Wextra -Wno-unused-parameter -Wno-format-truncation -Itests/stub -o out/usb_install_host_test tests/usb_install_host_test.c
	./out/usb_install_host_test

test-usb-handler:
	mkdir -p out
	cc -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/usb_handler_host_test tests/usb_handler_host_test.c native/ini.c native/meta.c
	./out/usb_handler_host_test

test-wake:
	mkdir -p out
	cc -D_GNU_SOURCE -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/wake_host_test tests/wake_host_test.c native/wake.c native/util.c native/db.c
	./out/wake_host_test

test-try:
	mkdir -p out
	cc -D_GNU_SOURCE -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/try_host_test tests/try_host_test.c $(filter-out native/livepatch.c native/main.c,$(wildcard native/*.c)) -lz -lm
	./out/try_host_test

test-queue:
	mkdir -p out
	cc -D_GNU_SOURCE -Wall -Wextra -Wno-format-truncation -Itests/stub -o out/queue_host_test tests/queue_host_test.c $(filter-out native/livepatch.c native/queue.c native/main.c,$(wildcard native/*.c)) -lz -lm
	./out/queue_host_test

# native/modem.c against tests/fake_iptables.py (the lab kernel has no netfilter, so host only)
test-modem:
	bash tests/modem_host_test.sh

manager:
	$(MAKE) -C manager

packages: native
	mkdir -p out examples/usb-stick-install/packages
	python3 tools/make_nemesis_package.py packages/usb-handler -o out/usb-handler.zip
	python3 tools/make_nemesis_package.py examples/package-hello -o out/hello.tool.zip
	python3 tools/make_nemesis_package.py examples/package-hello-v2 -o out/hello.tool-v2.zip
	python3 tools/make_nemesis_package.py examples/package-settings -o out/example.settings.zip
	cp -f out/hello.tool.zip examples/usb-stick-install/packages/hello.tool.zip
	# private packages (.gitignore), absent in a public clone
	if [ -d packages/busybox ]; then python3 tools/make_nemesis_package.py packages/busybox -o out/busybox.zip; \
	else echo "skip busybox (not in the public tree)"; fi
	if [ -d packages/voicehandler-vr-gates ]; then \
		python3 tools/make_nemesis_package.py packages/voicehandler-vr-gates -o out/voicehandler.vr-gates.zip && \
		mkdir -p examples/usb-stick-voicehandler-vr-gates/packages && \
		cp -f out/voicehandler.vr-gates.zip examples/usb-stick-voicehandler-vr-gates/packages/voicehandler.vr-gates.zip; \
	else echo "skip voicehandler-vr-gates (not in the public tree)"; fi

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
	python3 tests/package_state_test.py
	python3 tests/feedback_logic_test.py
	python3 tests/drawer_logic_test.py
	python3 tests/popups_test.py
	python3 tests/health_logic_test.py
	python3 tests/installed_logic_test.py
	python3 tests/check_manager_apk.py
	bash tests/pkg_live_snapshot.sh
	bash tests/troubleshooter_test.sh
	python3 tests/pkg_livepatch_check.py
	python3 tests/hu_script_check.py
	@# head-unit toolbox mv takes no options: `mv -f` fails and moves nothing
	@! grep -rnE --include='*.sh' --include='*.py' --include=NEMESIS.data '(^|[^a-z_])mv -[a-z]' \
		usb_bundle boot packages tools "../USB package path" "../USB OTA troubleShooter path" || \
		{ echo "FAIL: mv with an option in a head-unit script"; exit 1; }

clean:
	$(MAKE) -C native clean
	$(MAKE) -C manager clean
	rm -f out/*.zip
