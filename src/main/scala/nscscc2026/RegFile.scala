package nscscc2026

import spinal.core._

/** 32x32 register file: combinational read, synchronous write.
  * Reads forward the write data on a read-during-write hit (matching the
  * Verilog `((raddr==waddr) && we) ? wdata : rf[raddr]`), and register 0
  * always reads as zero. DIFFTEST_EN port (rf_o) omitted.
  */
case class RegFile() extends Component {
  setDefinitionName("regfile")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val raddr1 = in Bits (5 bits)
      val raddr2 = in Bits (5 bits)
      val raddr3 = in Bits (5 bits)
      val raddr4 = in Bits (5 bits)
      val we = in Bool ()
      val waddr = in Bits (5 bits)
      val wdata = in Bits (32 bits)
      val we2 = in Bool ()
      val waddr2 = in Bits (5 bits)
      val wdata2 = in Bits (32 bits)
      val we3 = in Bool ()
      val waddr3 = in Bits (5 bits)
      val wdata3 = in Bits (32 bits)
    }

    val output = new Bundle {
      val rdata1 = out Bits (32 bits)
      val rdata2 = out Bits (32 bits)
      val rdata3 = out Bits (32 bits)
      val rdata4 = out Bits (32 bits)
      val rf_o = out Vec(Bits(32 bits), 32)
    }
  }

  val rf = Vec(Reg(Bits(32 bits)), 32)

  // WRITE
  when(io.input.we) {
    rf(io.input.waddr.asUInt) := io.input.wdata
  }
  when(io.input.we2) {
    rf(io.input.waddr2.asUInt) := io.input.wdata2
  }
  when(io.input.we3) {
    rf(io.input.waddr3.asUInt) := io.input.wdata3
  }

  def readPort(addr: Bits): Bits = {
    Mux(addr === 0, B(0, 32 bits),
      Mux((addr === io.input.waddr3) && io.input.we3, io.input.wdata3,
      Mux((addr === io.input.waddr2) && io.input.we2, io.input.wdata2,
      Mux((addr === io.input.waddr) && io.input.we, io.input.wdata,
          rf(addr.asUInt)))))
  }

  // READ OUT 1
  io.output.rdata1 := readPort(io.input.raddr1)

  // READ OUT 2
  io.output.rdata2 := readPort(io.input.raddr2)
  io.output.rdata3 := readPort(io.input.raddr3)
  io.output.rdata4 := readPort(io.input.raddr4)

  for(i <- 0 until 32) {
    io.output.rf_o(i) := rf(i)
  }
}

