package nscscc2026

import spinal.core._

case class IfToIdReg() extends Component {
  val io = new Bundle {
    val input = new Bundle {
      val flush          = in Bool()
      val id_allowin     = in Bool()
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

  val id_valid       = Reg(Bool()) init False
  val id_slot1_valid = Reg(Bool()) init False
  val id_btb_target  = Reg(Bits(32 bits)) init 0
  val id_btb_index   = Reg(Bits(CpuDefs.BTB_INDEX_WD bits)) init 0
  val id_btb_taken   = Reg(Bool()) init False
  val id_btb_en      = Reg(Bool()) init False
  val id_icache_miss = Reg(Bool()) init False
  val id_excp        = Reg(Bool()) init False
  val id_excp_num    = Reg(Bits(4 bits)) init 0
  val id_inst        = Reg(Bits(32 bits)) init 0
  val id_pc          = Reg(Bits(32 bits)) init 0

  val id1_btb_target  = Reg(Bits(32 bits)) init 0
  val id1_btb_index   = Reg(Bits(CpuDefs.BTB_INDEX_WD bits)) init 0
  val id1_btb_taken   = Reg(Bool()) init False
  val id1_btb_en      = Reg(Bool()) init False
  val id1_icache_miss = Reg(Bool()) init False
  val id1_excp        = Reg(Bool()) init False
  val id1_excp_num    = Reg(Bits(4 bits)) init 0
  val id1_inst        = Reg(Bits(32 bits)) init 0
  val id1_pc          = Reg(Bits(32 bits)) init 0

  when(io.input.flush) {
    id_valid := False
  } otherwise {
    when(io.input.id_allowin) {
      id_valid := io.input.if_to_id_valid
    }
  }

  when(io.input.if_to_id_valid && io.input.id_allowin) {
    id_slot1_valid := io.input.id_slot1_valid
    id_btb_target  := io.input.id_btb_target
    id_btb_index   := io.input.id_btb_index
    id_btb_taken   := io.input.id_btb_taken
    id_btb_en      := io.input.id_btb_en
    id_icache_miss := io.input.id_icache_miss
    id_excp        := io.input.id_excp
    id_excp_num    := io.input.id_excp_num
    id_inst        := io.input.id_inst
    id_pc          := io.input.id_pc

    id1_btb_target  := io.input.id1_btb_target
    id1_btb_index   := io.input.id1_btb_index
    id1_btb_taken   := io.input.id1_btb_taken
    id1_btb_en      := io.input.id1_btb_en
    id1_icache_miss := io.input.id1_icache_miss
    id1_excp        := io.input.id1_excp
    id1_excp_num    := io.input.id1_excp_num
    id1_inst        := io.input.id1_inst
    id1_pc          := io.input.id1_pc
  }

  io.output.id_valid       := id_valid
  io.output.id_slot1_valid := id_slot1_valid
  io.output.id_btb_target  := id_btb_target
  io.output.id_btb_index   := id_btb_index
  io.output.id_btb_taken   := id_btb_taken
  io.output.id_btb_en      := id_btb_en
  io.output.id_icache_miss := id_icache_miss
  io.output.id_excp        := id_excp
  io.output.id_excp_num    := id_excp_num
  io.output.id_inst        := id_inst
  io.output.id_pc          := id_pc

  io.output.id1_btb_target  := id1_btb_target
  io.output.id1_btb_index   := id1_btb_index
  io.output.id1_btb_taken   := id1_btb_taken
  io.output.id1_btb_en      := id1_btb_en
  io.output.id1_icache_miss := id1_icache_miss
  io.output.id1_excp        := id1_excp
  io.output.id1_excp_num    := id1_excp_num
  io.output.id1_inst        := id1_inst
  io.output.id1_pc          := id1_pc
}

