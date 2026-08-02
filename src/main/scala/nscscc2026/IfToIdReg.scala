package nscscc2026

import spinal.core._

case class IfToIdPayload() extends Bundle {
  val id_slot1_valid = Bool()
  val id_btb_target  = Bits(32 bits)
  val id_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id_btb_taken   = Bool()
  val id_btb_en      = Bool()
  val id_excp        = Bool()
  val id_excp_num    = Bits(4 bits)
  val id_inst        = Bits(32 bits)
  val id_pc          = Bits(32 bits)

  val id1_btb_target  = Bits(32 bits)
  val id1_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id1_btb_taken   = Bool()
  val id1_btb_en      = Bool()
  val id1_excp        = Bool()
  val id1_inst        = Bits(32 bits)
  val id1_pc          = Bits(32 bits)
}

case class IfToIdInstruction() extends Bundle {
  val btb_target  = Bits(32 bits)
  val btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb_taken   = Bool()
  val btb_en      = Bool()
  val excp        = Bool()
  val excp_num    = Bits(4 bits)
  val inst        = Bits(32 bits)
  val pc          = Bits(32 bits)
}

case class IfToIdReg() extends Component {
  val io = new Bundle {
    val input = new Bundle {
      val flush          = in Bool()
      val id_pop_count   = in UInt(2 bits)
      val if_to_id_valid = in Bool()

      val id_slot1_valid = in Bool()
      val id_btb_target  = in Bits(32 bits)
      val id_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken   = in Bool()
      val id_btb_en      = in Bool()
      val id_excp        = in Bool()
      val id_excp_num    = in Bits(4 bits)
      val id_inst        = in Bits(32 bits)
      val id_pc          = in Bits(32 bits)

      val id1_btb_target  = in Bits(32 bits)
      val id1_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = in Bool()
      val id1_btb_en      = in Bool()
      val id1_excp        = in Bool()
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
      val id_excp        = out Bool()
      val id_excp_num    = out Bits(4 bits)
      val id_inst        = out Bits(32 bits)
      val id_pc          = out Bits(32 bits)

      val id1_btb_target  = out Bits(32 bits)
      val id1_btb_index   = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = out Bool()
      val id1_btb_en      = out Bool()
      val id1_excp        = out Bool()
      val id1_inst        = out Bits(32 bits)
      val id1_pc          = out Bits(32 bits)
    }
  }

  private val QueueDepth = 8
  private val PtrWidth = log2Up(QueueDepth)
  private val CountWidth = log2Up(QueueDepth + 1)

  val instructions = Vec.fill(QueueDepth)(Reg(IfToIdInstruction()).initZero())
  val readPtr   = Reg(UInt(PtrWidth bits)) init 0
  val writePtr  = Reg(UInt(PtrWidth bits)) init 0
  val occupancy = Reg(UInt(CountWidth bits)) init 0

  val incoming0 = IfToIdInstruction()
  incoming0.btb_target  := io.input.id_btb_target
  incoming0.btb_index   := io.input.id_btb_index
  incoming0.btb_taken   := io.input.id_btb_taken
  incoming0.btb_en      := io.input.id_btb_en
  incoming0.excp        := io.input.id_excp
  incoming0.excp_num    := io.input.id_excp_num
  incoming0.inst        := io.input.id_inst
  incoming0.pc          := io.input.id_pc

  val incoming1 = IfToIdInstruction()
  incoming1.btb_target  := io.input.id1_btb_target
  incoming1.btb_index   := io.input.id1_btb_index
  incoming1.btb_taken   := io.input.id1_btb_taken
  incoming1.btb_en      := io.input.id1_btb_en
  incoming1.excp        := io.input.id1_excp
  incoming1.excp_num    := 0
  incoming1.inst        := io.input.id1_inst
  incoming1.pc          := io.input.id1_pc

  val head0 = IfToIdInstruction()
  val head1 = IfToIdInstruction()
  head0 := instructions(readPtr)
  head1 := instructions((readPtr + 1).resized)

  val headValid = occupancy =/= 0
  val secondValid = occupancy >= U(2, CountWidth bits)
  // Reserve space for a complete two-instruction response. This deliberately
  // avoids a downstream-pop-to-IF-ready combinational path.
  val pushReady = occupancy <= U(QueueDepth - 2, CountWidth bits)
  val push = io.input.if_to_id_valid && pushReady
  val pushCount = UInt(CountWidth bits)
  pushCount := 0
  when(push) {
    pushCount := Mux(io.input.id_slot1_valid, U(2, CountWidth bits), U(1, CountWidth bits))
  }

  val requestedPopCount = io.input.id_pop_count.resize(CountWidth)
  val popCount = Mux(requestedPopCount > occupancy, occupancy, requestedPopCount)

  when(io.input.flush) {
    readPtr   := 0
    writePtr  := 0
    occupancy := 0
  } otherwise {
    when(push) {
      instructions(writePtr) := incoming0
      when(io.input.id_slot1_valid) {
        instructions((writePtr + 1).resized) := incoming1
      }
      writePtr := (writePtr + pushCount.resize(PtrWidth)).resized
    }

    when(popCount =/= 0) {
      readPtr := (readPtr + popCount.resize(PtrWidth)).resized
    }

    occupancy := (occupancy + pushCount - popCount).resized
  }

  io.output.id_allowin     := pushReady
  io.output.id_valid       := headValid
  io.output.id_slot1_valid := secondValid
  io.output.id_btb_target  := head0.btb_target
  io.output.id_btb_index   := head0.btb_index
  io.output.id_btb_taken   := head0.btb_taken
  io.output.id_btb_en      := head0.btb_en
  io.output.id_excp        := head0.excp
  io.output.id_excp_num    := head0.excp_num
  io.output.id_inst        := head0.inst
  io.output.id_pc          := head0.pc

  io.output.id1_btb_target  := head1.btb_target
  io.output.id1_btb_index   := head1.btb_index
  io.output.id1_btb_taken   := head1.btb_taken
  io.output.id1_btb_en      := head1.btb_en
  io.output.id1_excp        := head1.excp
  io.output.id1_inst        := head1.inst
  io.output.id1_pc          := head1.pc
}
