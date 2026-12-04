SRC_DIR   := src
BUILD_DIR := bin
MAIN      := Main
SOURCES   := $(shell find $(SRC_DIR) -name "*.java")

.PHONY: all build run gui clean

all: build

## build : compile semua file .java di src/ ke folder bin/
build:
	@mkdir -p $(BUILD_DIR)
	javac -d $(BUILD_DIR) $(SOURCES)
	@echo "Build selesai -> $(BUILD_DIR)/"

## run   : build lalu jalankan versi CLI (terminal)
run: build
	java -cp $(BUILD_DIR) $(MAIN)

## gui   : build lalu jalankan versi GUI (jendela)
gui: build
	java -cp $(BUILD_DIR) $(MAIN) --gui

## clean : hapus hasil compile
clean:
	rm -rf $(BUILD_DIR)
	@echo "Folder $(BUILD_DIR)/ dihapus"
