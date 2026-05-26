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
