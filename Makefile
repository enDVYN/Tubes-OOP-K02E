SRC_DIR   := src
BUILD_DIR := bin
MAIN      := com.nangorblast.Main
SOURCES   := $(shell find $(SRC_DIR) -name "*.java")

.PHONY: all build run clean

all: build

## build : compile semua file .java di src/ ke folder bin/
build:
	@mkdir -p $(BUILD_DIR)
	javac -d $(BUILD_DIR) $(SOURCES)
	@echo "Build selesai -> $(BUILD_DIR)/"

## run   : build (jika perlu) lalu jalankan game
run: build
	java -cp $(BUILD_DIR) $(MAIN)

## clean : hapus hasil compile
clean:
	rm -rf $(BUILD_DIR)
	@echo "Folder $(BUILD_DIR)/ dihapus"