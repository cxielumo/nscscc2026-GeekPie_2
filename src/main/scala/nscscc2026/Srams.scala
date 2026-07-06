package nscscc2026

import spinal.core._

/** Cache SRAMs, ported from the behavioral models in dcache.v (`ifdef SIMU`),
  * replacing the Xilinx .xcix IPs. Single-port, synchronous read with output
  * hold (douta keeps its value while writing or disabled), byte write mask on
  * the data banks. Vivado will infer BRAM from these.
  */
case class DataBankSram() extends Component {
  setDefinitionName("data_bank_sram")
  noIoPrefix()
  val io = new Bundle {
    val addra = in  Bits (8 bits)
    val dina  = in  Bits (32 bits)
    val douta = out Bits (32 bits)
    val ena   = in  Bool ()
    val wea   = in  Bits (4 bits)
  }
  val mem = Mem(Bits(32 bits), 256)
  mem.write(
    address = io.addra.asUInt,
    data    = io.dina,
    enable  = io.ena && io.wea.orR,
    mask    = io.wea
  )
  io.douta := mem.readSync(io.addra.asUInt, enable = io.ena && !io.wea.orR)
}

case class TagvSram() extends Component {
  setDefinitionName("tagv_sram")
  noIoPrefix()
  val io = new Bundle {
    val addra = in  Bits (8 bits)
    val dina  = in  Bits (21 bits)
    val douta = out Bits (21 bits)
    val ena   = in  Bool ()
    val wea   = in  Bool ()
  }
  val mem = Mem(Bits(21 bits), 256)
  mem.write(
    address = io.addra.asUInt,
    data    = io.dina,
    enable  = io.ena && io.wea
  )
  io.douta := mem.readSync(io.addra.asUInt, enable = io.ena && !io.wea)
}

/** 8-bit LFSR from dcache.v/icache.v, random_val = top two bits. */
case class Lfsr() extends Component {
  setDefinitionName("lfsr")
  noIoPrefix()
  val io = new Bundle {
    val random_val = out Bits (2 bits)
  }
  val r = Reg(Bits(8 bits)) init 1
  r(0) := r(7)
  r(1) := r(0)
  r(2) := r(1)
  r(3) := r(2)
  r(4) := r(3) ^ r(7)
  r(5) := r(4) ^ r(7)
  r(6) := r(5) ^ r(7)
  r(7) := r(6)
  io.random_val := r(7 downto 6)
}
