SBT ?= sbt
APP ?= nscscc2026.GenerateVerilog

CHIPLAB_HOME = $(CURDIR)/chiplab

.PHONY: chiplab-init compile build clean

chiplab-init:
	@git submodule update --init chiplab
	$(SBT) "runMain $(APP)"

compile:
	$(SBT) compile

build:
	$(SBT) "runMain $(APP)"

clean:
	$(SBT) clean
