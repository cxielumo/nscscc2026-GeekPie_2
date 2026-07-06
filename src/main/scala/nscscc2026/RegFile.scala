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
    // READ PORT 1
    val raddr1 = in  Bits (5 bits)
    val rdata1 = out Bits (32 bits)
    // READ PORT 2
    val raddr2 = in  Bits (5 bits)
    val rdata2 = out Bits (32 bits)
    // WRITE PORT
    val we    = in  Bool ()
    val waddr = in  Bits (5 bits)
    val wdata = in  Bits (32 bits)
    val rf_o  = out Vec(Bits(32 bits), 32)
  }

  val rf = Vec(Reg(Bits(32 bits)), 32)

  // WRITE
  when(io.we) {
    rf(io.waddr.asUInt) := io.wdata
  }

  // READ OUT 1
  io.rdata1 := Mux(io.raddr1 === 0, B(0, 32 bits),
               Mux((io.raddr1 === io.waddr) && io.we, io.wdata,
                   rf(io.raddr1.asUInt)))

  // READ OUT 2
  io.rdata2 := Mux(io.raddr2 === 0, B(0, 32 bits),
               Mux((io.raddr2 === io.waddr) && io.we, io.wdata,
                   rf(io.raddr2.asUInt)))

  for(i <- 0 until 32) {
    io.rf_o(i) := rf(i)
  }
}
