SRC_DIR   := src
TEST_DIR  := test
BUILD_DIR := bin
TEST_BIN  := bin-test
MAIN      := Main
SOURCES   := $(shell find $(SRC_DIR) -name "*.java")
TESTS     := $(shell find $(TEST_DIR) -name "*.java")

.PHONY: all build run run-gui run-cli test clean

all: build

## build   : compile semua file .java di src/ ke folder bin/
build:
	@mkdir -p $(BUILD_DIR)
	javac -d $(BUILD_DIR) $(SOURCES)
	@echo "Build selesai -> $(BUILD_DIR)/"

## run     : build lalu jalankan versi GUI (default)
run: build
	java -cp $(BUILD_DIR) $(MAIN)

run-gui: run

## run-cli : build lalu jalankan versi CLI
run-cli: build
	java -cp $(BUILD_DIR) $(MAIN) --cli

## test    : compile src + test lalu jalankan TestRunner
test:
	@mkdir -p $(TEST_BIN)
	javac -d $(TEST_BIN) $(SOURCES) $(TESTS)
	java -Djava.awt.headless=true -cp $(TEST_BIN) TestRunner

## clean   : hapus hasil compile
clean:
	rm -rf $(BUILD_DIR) $(TEST_BIN)
	@echo "Folder $(BUILD_DIR)/ dan $(TEST_BIN)/ dihapus"
