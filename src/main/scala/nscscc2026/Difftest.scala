package nscscc2026

import spinal.core._

case class DifftestInstrCommit() extends BlackBox {
  setDefinitionName("DifftestInstrCommit")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val index = in Bits (8 bits)
      val valid = in Bool()
      val pc = in Bits (64 bits)
      val instr = in Bits (32 bits)
      val skip = in Bool()
      val is_TLBFILL = in Bool()
      val TLBFILL_index = in Bits (5 bits)
      val is_CNTinst = in Bool()
      val timer_64_value = in Bits (64 bits)
      val wen = in Bool()
      val wdest = in Bits (8 bits)
      val wdata = in Bits (64 bits)
      val csr_rstat = in Bool()
      val csr_data = in Bits (32 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestExcpEvent() extends BlackBox {
  setDefinitionName("DifftestExcpEvent")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val excp_valid = in Bool()
      val eret = in Bool()
      val intrNo = in Bits (32 bits)
      val cause = in Bits (32 bits)
      val exceptionPC = in Bits (64 bits)
      val exceptionInst = in Bits (32 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestTrapEvent() extends BlackBox {
  setDefinitionName("DifftestTrapEvent")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val valid = in Bool()
      val code = in Bits (3 bits)
      val pc = in Bits (64 bits)
      val cycleCnt = in Bits (64 bits)
      val instrCnt = in Bits (64 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestStoreEvent() extends BlackBox {
  setDefinitionName("DifftestStoreEvent")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val index = in Bits (8 bits)
      val valid = in Bits (8 bits)
      val storePAddr = in Bits (64 bits)
      val storeVAddr = in Bits (64 bits)
      val storeData = in Bits (64 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestLoadEvent() extends BlackBox {
  setDefinitionName("DifftestLoadEvent")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val index = in Bits (8 bits)
      val valid = in Bits (8 bits)
      val paddr = in Bits (64 bits)
      val vaddr = in Bits (64 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestCSRRegState() extends BlackBox {
  setDefinitionName("DifftestCSRRegState")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val crmd = in Bits (64 bits)
      val prmd = in Bits (64 bits)
      val euen = in Bits (64 bits)
      val ecfg = in Bits (64 bits)
      val estat = in Bits (64 bits)
      val era = in Bits (64 bits)
      val badv = in Bits (64 bits)
      val eentry = in Bits (64 bits)
      val tlbidx = in Bits (64 bits)
      val tlbehi = in Bits (64 bits)
      val tlbelo0 = in Bits (64 bits)
      val tlbelo1 = in Bits (64 bits)
      val asid = in Bits (64 bits)
      val pgdl = in Bits (64 bits)
      val pgdh = in Bits (64 bits)
      val save0 = in Bits (64 bits)
      val save1 = in Bits (64 bits)
      val save2 = in Bits (64 bits)
      val save3 = in Bits (64 bits)
      val tid = in Bits (64 bits)
      val tcfg = in Bits (64 bits)
      val tval = in Bits (64 bits)
      val ticlr = in Bits (64 bits)
      val llbctl = in Bits (64 bits)
      val tlbrentry = in Bits (64 bits)
      val dmw0 = in Bits (64 bits)
      val dmw1 = in Bits (64 bits)
    }

    val output = new Bundle {
    }
  }
}

case class DifftestGRegState() extends BlackBox {
  setDefinitionName("DifftestGRegState")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val clock = in Bool()
      val coreid = in Bits (8 bits)
      val gpr_0 = in Bits (64 bits)
      val gpr_1 = in Bits (64 bits)
      val gpr_2 = in Bits (64 bits)
      val gpr_3 = in Bits (64 bits)
      val gpr_4 = in Bits (64 bits)
      val gpr_5 = in Bits (64 bits)
      val gpr_6 = in Bits (64 bits)
      val gpr_7 = in Bits (64 bits)
      val gpr_8 = in Bits (64 bits)
      val gpr_9 = in Bits (64 bits)
      val gpr_10 = in Bits (64 bits)
      val gpr_11 = in Bits (64 bits)
      val gpr_12 = in Bits (64 bits)
      val gpr_13 = in Bits (64 bits)
      val gpr_14 = in Bits (64 bits)
      val gpr_15 = in Bits (64 bits)
      val gpr_16 = in Bits (64 bits)
      val gpr_17 = in Bits (64 bits)
      val gpr_18 = in Bits (64 bits)
      val gpr_19 = in Bits (64 bits)
      val gpr_20 = in Bits (64 bits)
      val gpr_21 = in Bits (64 bits)
      val gpr_22 = in Bits (64 bits)
      val gpr_23 = in Bits (64 bits)
      val gpr_24 = in Bits (64 bits)
      val gpr_25 = in Bits (64 bits)
      val gpr_26 = in Bits (64 bits)
      val gpr_27 = in Bits (64 bits)
      val gpr_28 = in Bits (64 bits)
      val gpr_29 = in Bits (64 bits)
      val gpr_30 = in Bits (64 bits)
      val gpr_31 = in Bits (64 bits)
    }

    val output = new Bundle {
    }
  }
}

