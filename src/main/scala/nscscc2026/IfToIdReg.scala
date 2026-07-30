package nscscc2026

import spinal.core._

case class IfToIdPayload() extends Bundle {
  val id_slot1_valid = Bool()
  val id_btb_target  = Bits(32 bits)
  val id_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id_btb_taken   = Bool()
  val id_btb_en      = Bool()
  val id_icache_miss = Bool()
  val id_excp        = Bool()
  val id_excp_num    = Bits(4 bits)
  val id_inst        = Bits(32 bits)
  val id_pc          = Bits(32 bits)

  val id1_btb_target  = Bits(32 bits)
  val id1_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id1_btb_taken   = Bool()
  val id1_btb_en      = Bool()
  val id1_icache_miss = Bool()
  val id1_excp        = Bool()
  val id1_excp_num    = Bits(4 bits)
  val id1_inst        = Bits(32 bits)
  val id1_pc          = Bits(32 bits)
}

case class IfToIdReg() extends Component {
  val io = new Bundle {
    val input = new Bundle {
      val flush          = in Bool()
      val id_advance     = in Bool()
      val if_to_id_valid = in Bool()

      val id_slot1_valid = in Bool()
      val id_btb_target  = in Bits(32 bits)
      val id_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken   = in Bool()
      val id_btb_en      = in Bool()
      val id_icache_miss = in Bool()
      val id_excp        = in Bool()
      val id_excp_num    = in Bits(4 bits)
      val id_inst        = in Bits(32 bits)
      val id_pc          = in Bits(32 bits)

      val id1_btb_target  = in Bits(32 bits)
      val id1_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = in Bool()
      val id1_btb_en      = in Bool()
      val id1_icache_miss = in Bool()
      val id1_excp        = in Bool()
      val id1_excp_num    = in Bits(4 bits)
      val id1_inst        = in Bits(32 bits)
      val id1_pc          = in Bits(32 bits)
    }

    val output = new Bundle {
      val id_allowin     = out Bool()
      val id_valid       = out Bool()
      val id_slot1_valid = out Bool()
      val id_btb_target  = out Bits(32 bits)
      val id_btb_index   = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken   = out Bool()
      val id_btb_en      = out Bool()
      val id_icache_miss = out Bool()
      val id_excp        = out Bool()
      val id_excp_num    = out Bits(4 bits)
      val id_inst        = out Bits(32 bits)
      val id_pc          = out Bits(32 bits)

      val id1_btb_target  = out Bits(32 bits)
      val id1_btb_index   = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = out Bool()
      val id1_btb_en      = out Bool()
      val id1_icache_miss = out Bool()
      val id1_excp        = out Bool()
      val id1_excp_num    = out Bits(4 bits)
      val id1_inst        = out Bits(32 bits)
      val id1_pc          = out Bits(32 bits)
    }
  }

  val payload = Vec(
    Reg(IfToIdPayload()).initZero(),
    Reg(IfToIdPayload())
  )
  val readPtr   = Reg(Bool()) init False
  val writePtr  = Reg(Bool()) init False
  val occupancy = Reg(UInt(2 bits)) init 0

  val incoming = IfToIdPayload()
  incoming.id_slot1_valid := io.input.id_slot1_valid
  incoming.id_btb_target  := io.input.id_btb_target
  incoming.id_btb_index   := io.input.id_btb_index
  incoming.id_btb_taken   := io.input.id_btb_taken
  incoming.id_btb_en      := io.input.id_btb_en
  incoming.id_icache_miss := io.input.id_icache_miss
  incoming.id_excp        := io.input.id_excp
  incoming.id_excp_num    := io.input.id_excp_num
  incoming.id_inst        := io.input.id_inst
  incoming.id_pc          := io.input.id_pc

  incoming.id1_btb_target  := io.input.id1_btb_target
  incoming.id1_btb_index   := io.input.id1_btb_index
  incoming.id1_btb_taken   := io.input.id1_btb_taken
  incoming.id1_btb_en      := io.input.id1_btb_en
  incoming.id1_icache_miss := io.input.id1_icache_miss
  incoming.id1_excp        := io.input.id1_excp
  incoming.id1_excp_num    := io.input.id1_excp_num
  incoming.id1_inst        := io.input.id1_inst
  incoming.id1_pc          := io.input.id1_pc

  val head = IfToIdPayload()
  head := payload(0)
  when(readPtr) {
    head := payload(1)
  }

  val headValid = occupancy =/= 0
  // Deliberately do not anticipate a same-cycle pop while full.  This keeps
  // downstream ready signals out of the IF request timing path.
  val pushReady = occupancy =/= 2
  val push = io.input.if_to_id_valid && pushReady
  val pop  = headValid && io.input.id_advance

  when(io.input.flush) {
    readPtr   := False
    writePtr  := False
    occupancy := 0
  } otherwise {
    when(push) {
      when(writePtr) {
        payload(1) := incoming
      } otherwise {
        payload(0) := incoming
      }
      writePtr := !writePtr
    }

    when(pop) {
      readPtr := !readPtr
    }

    switch(pop ## push) {
      is(B"2'b01") {
        occupancy := occupancy + 1
      }
      is(B"2'b10") {
        occupancy := occupancy - 1
      }
    }
  }

  io.output.id_allowin     := pushReady
  io.output.id_valid       := headValid
  io.output.id_slot1_valid := head.id_slot1_valid
  io.output.id_btb_target  := head.id_btb_target
  io.output.id_btb_index   := head.id_btb_index
  io.output.id_btb_taken   := head.id_btb_taken
  io.output.id_btb_en      := head.id_btb_en
  io.output.id_icache_miss := head.id_icache_miss
  io.output.id_excp        := head.id_excp
  io.output.id_excp_num    := head.id_excp_num
  io.output.id_inst        := head.id_inst
  io.output.id_pc          := head.id_pc

  io.output.id1_btb_target  := head.id1_btb_target
  io.output.id1_btb_index   := head.id1_btb_index
  io.output.id1_btb_taken   := head.id1_btb_taken
  io.output.id1_btb_en      := head.id1_btb_en
  io.output.id1_icache_miss := head.id1_icache_miss
  io.output.id1_excp        := head.id1_excp
  io.output.id1_excp_num    := head.id1_excp_num
  io.output.id1_inst        := head.id1_inst
  io.output.id1_pc          := head.id1_pc
}
