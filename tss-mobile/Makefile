# Makefile for TSS Mobile Library

.PHONY: all clean build-android build-ios deps test

# Default target
all: deps build-android

# Download dependencies
deps:
	go mod tidy

# Build Android AAR
build-android:
	@echo "Building Android AAR..."
	gomobile bind -target=android -androidapi 24 -o tsslib.aar ./tsslib
	@echo "Done! Copy tsslib.aar to app/libs/"

# Build for specific Android architectures (faster)
build-android-fast:
	@echo "Building Android AAR (arm64 only)..."
	gomobile bind -target=android/arm64 -androidapi 24 -o tsslib.aar ./tsslib
	@echo "Done! Copy tsslib.aar to app/libs/"

# Build iOS framework (for future use)
build-ios:
	@echo "Building iOS Framework..."
	gomobile bind -target=ios -o Tsslib.xcframework ./tsslib
	@echo "Done!"

# Run tests
test:
	go test -v ./...

# Clean build artifacts
clean:
	rm -f tsslib.aar
	rm -f tsslib-sources.jar
	rm -rf Tsslib.xcframework

# Install to Android project
install-android: build-android
	@echo "Installing to Android project..."
	mkdir -p ../app/libs
	cp tsslib.aar ../app/libs/
	@echo "Done! Don't forget to add implementation(files(\"libs/tsslib.aar\")) to build.gradle.kts"

# Help
help:
	@echo "TSS Mobile Build System"
	@echo ""
	@echo "Targets:"
	@echo "  all              - Download deps and build Android AAR"
	@echo "  deps             - Download Go dependencies"
	@echo "  build-android    - Build Android AAR (all architectures)"
	@echo "  build-android-fast - Build Android AAR (arm64 only)"
	@echo "  build-ios        - Build iOS framework"
	@echo "  test             - Run Go tests"
	@echo "  clean            - Remove build artifacts"
	@echo "  install-android  - Build and copy to app/libs/"
	@echo "  help             - Show this help"
