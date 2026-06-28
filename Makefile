SBT ?= sbt
APP ?= nscscc2026.GenerateVerilog

CHIPLAB_HOME = $(CURDIR)/chiplab

.PHONY: chiplab-init compile build clean

chiplab-init: build
	@git submodule update --init chiplab
	@rm -rf "$(CHIPLAB_HOME)/IP/myCPU"
	@ln -sf "$(CURDIR)/generated" "$(CHIPLAB_HOME)/IP/myCPU"

compile:
	$(SBT) compile

build:
	$(SBT) "runMain $(APP)"

clean:
	$(SBT) clean
