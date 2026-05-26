.PHONY: build install clean lint wrapper help

GRADLEW := ./gradlew

build:
	$(GRADLEW) assembleDebug

install:
	$(GRADLEW) installDebug

clean:
	$(GRADLEW) clean

lint:
	$(GRADLEW) lint

wrapper:
	gradle wrapper --gradle-version=8.7

help:
	@echo "Usage:"
	@echo "  make wrapper   - Generate Gradle wrapper (requires local Gradle)"
	@echo "  make build     - Build debug APK"
	@echo "  make install   - Install debug APK on connected device"
	@echo "  make clean     - Clean build artifacts"
	@echo "  make lint      - Run lint checks"

run: build
	$(GRADLEW) uninstallDebug || true
	$(GRADLEW) installDebug
	adb shell monkey -p com.simapp 1

logcat:
	adb logcat -v time | grep -E "SimApp|SmsReceiver|SyncService"

uninstall:
	$(GRADLEW) uninstallDebug

apk:
	@cp app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/debug/simapp-v1.0.0-debug.apk
	@echo "APK copied to simapp-v1.0.0-debug.apk"

server:
	cd server && pip install -r requirements.txt -q && python main.py
release:
	$(GRADLEW) assembleRelease
