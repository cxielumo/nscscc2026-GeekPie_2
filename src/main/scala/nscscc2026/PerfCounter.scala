package nscscc2026

import spinal.core._

/** Performance event counters (perf_counter.v). Each counter increments while
  * its event strobe is high; synchronous active-high reset clears all to 0.
  */
case class PerfCounter() extends Component {
  setDefinitionName("perf_counter")
  noIoPrefix()
  val io = new Bundle {
    val dcache_miss  = in Bool ()
    val icache_miss  = in Bool ()
    val commit_inst  = in Bool ()
    val commit_inst2 = in Bool ()
    val br_inst      = in Bool ()
    val mem_inst     = in Bool ()
    val br_pre       = in Bool ()
    val br_pre_error = in Bool ()
  }

  val dcache_miss_counter  = Reg(UInt(32 bits)) init 0
  val icache_miss_counter  = Reg(UInt(32 bits)) init 0
  val commit_inst_counter  = Reg(UInt(32 bits)) init 0
  val br_inst_counter      = Reg(UInt(32 bits)) init 0
  val mem_inst_counter     = Reg(UInt(32 bits)) init 0
  val br_pre_counter       = Reg(UInt(32 bits)) init 0
  val br_pre_error_counter = Reg(UInt(32 bits)) init 0

  when(io.dcache_miss)  { dcache_miss_counter  := dcache_miss_counter  + 1 }
  when(io.icache_miss)  { icache_miss_counter  := icache_miss_counter  + 1 }
  when(io.commit_inst || io.commit_inst2)  {
    commit_inst_counter := commit_inst_counter + io.commit_inst.asUInt.resize(32) + io.commit_inst2.asUInt.resize(32)
  }
  when(io.br_inst)      { br_inst_counter      := br_inst_counter      + 1 }
  when(io.mem_inst)     { mem_inst_counter     := mem_inst_counter     + 1 }
  when(io.br_pre)       { br_pre_counter       := br_pre_counter       + 1 }
  when(io.br_pre_error) { br_pre_error_counter := br_pre_error_counter + 1 }
}
