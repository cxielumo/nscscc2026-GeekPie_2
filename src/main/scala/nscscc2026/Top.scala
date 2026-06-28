package nscscc2026

import spinal.core._

case class Top() extends Component {
  setDefinitionName("core_top")
  noIoPrefix()

  val io = new Bundle {
    val aclk    = in  Bool()
    val aresetn = in  Bool()
    val intrpt  = in  Bits(8 bits)

    val arid    = out Bits(4 bits)
    val araddr  = out Bits(32 bits)
    val arlen   = out Bits(8 bits)
    val arsize  = out Bits(3 bits)
    val arburst = out Bits(2 bits)
    val arlock  = out Bits(2 bits)
    val arcache = out Bits(4 bits)
    val arprot  = out Bits(3 bits)
    val arvalid = out Bool()
    val arready = in  Bool()

    val rid    = in  Bits(4 bits)
    val rdata  = in  Bits(32 bits)
    val rresp  = in  Bits(2 bits)
    val rlast  = in  Bool()
    val rvalid = in  Bool()
    val rready = out Bool()

    val awid    = out Bits(4 bits)
    val awaddr  = out Bits(32 bits)
    val awlen   = out Bits(8 bits)
    val awsize  = out Bits(3 bits)
    val awburst = out Bits(2 bits)
    val awlock  = out Bits(2 bits)
    val awcache = out Bits(4 bits)
    val awprot  = out Bits(3 bits)
    val awvalid = out Bool()
    val awready = in  Bool()

    val wid    = out Bits(4 bits)
    val wdata  = out Bits(32 bits)
    val wstrb  = out Bits(4 bits)
    val wlast  = out Bool()
    val wvalid = out Bool()
    val wready = in  Bool()

    val bid    = in  Bits(4 bits)
    val bresp  = in  Bits(2 bits)
    val bvalid = in  Bool()
    val bready = out Bool()

    val break_point = in  Bool()
    val infor_flag  = in  Bool()
    val reg_num     = in  Bits(5 bits)
    val ws_valid    = out Bool()
    val rf_rdata    = out Bits(32 bits)

    val debug0_wb_pc       = out Bits(32 bits)
    val debug0_wb_rf_wen   = out Bits(4 bits)
    val debug0_wb_rf_wnum  = out Bits(5 bits)
    val debug0_wb_rf_wdata = out Bits(32 bits)
  }

  val cpuClockDomain = ClockDomain(
    clock = io.aclk,
    reset = io.aresetn,
    config = ClockDomainConfig(
      clockEdge = RISING,
      resetKind = ASYNC,
      resetActiveLevel = LOW
    )
  )

  val area = new ClockingArea(cpuClockDomain) {
    val counter = Reg(UInt(32 bits)) init 0
    counter := counter + 1

    io.arid    := 0
    io.araddr  := 0
    io.arlen   := 0
    io.arsize  := 0
    io.arburst := 0
    io.arlock  := 0
    io.arcache := 0
    io.arprot  := 0
    io.arvalid := False
    io.rready  := True

    io.awid    := 0
    io.awaddr  := 0
    io.awlen   := 0
    io.awsize  := 0
    io.awburst := 0
    io.awlock  := 0
    io.awcache := 0
    io.awprot  := 0
    io.awvalid := False

    io.wid    := 0
    io.wdata  := 0
    io.wstrb  := 0
    io.wlast  := False
    io.wvalid := False
    io.bready := True

    io.ws_valid := False
    io.rf_rdata := 0

    io.debug0_wb_pc       := counter.asBits
    io.debug0_wb_rf_wen   := 0
    io.debug0_wb_rf_wnum  := 0
    io.debug0_wb_rf_wdata := 0
  }
}
