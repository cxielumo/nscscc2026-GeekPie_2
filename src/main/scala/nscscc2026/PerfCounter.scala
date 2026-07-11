package nscscc2026

import spinal.core._

case class PerfCounter() extends Component {
  setDefinitionName("perf_counter")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val dcache_miss = in Bool ()
      val icache_miss = in Bool ()
      val commit_inst = in Bool ()
      val commit_inst2 = in Bool ()
      val br_inst = in Bool ()
      val mem_inst = in Bool ()
      val br_pre = in Bool ()
      val br_pre_error = in Bool ()
    }

    val output = new Bundle {
    }
  }

  val dcache_miss_counter  = Reg(UInt(32 bits)) init 0
  val icache_miss_counter  = Reg(UInt(32 bits)) init 0
  val commit_inst_counter  = Reg(UInt(32 bits)) init 0
  val br_inst_counter      = Reg(UInt(32 bits)) init 0
  val mem_inst_counter     = Reg(UInt(32 bits)) init 0
  val br_pre_counter       = Reg(UInt(32 bits)) init 0
  val br_pre_error_counter = Reg(UInt(32 bits)) init 0

  when(io.input.dcache_miss)  { dcache_miss_counter  := dcache_miss_counter  + 1 }
  when(io.input.icache_miss)  { icache_miss_counter  := icache_miss_counter  + 1 }
  when(io.input.commit_inst || io.input.commit_inst2)  {
    commit_inst_counter := commit_inst_counter +  io.input.commit_inst.asUInt.resize(32) + io.input.commit_inst2.asUInt.resize(32)
  }
  when(io.input.br_inst)      { br_inst_counter      := br_inst_counter      + 1 }
  when(io.input.mem_inst)     { mem_inst_counter     := mem_inst_counter     + 1 }
  when(io.input.br_pre)       { br_pre_counter       := br_pre_counter       + 1 }
  when(io.input.br_pre_error) { br_pre_error_counter := br_pre_error_counter + 1 }
}

