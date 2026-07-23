package nscscc2026

import spinal.core._

case class ExeSlot3() extends Component {
  setDefinitionName("exe_slot3")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val exe_valid = in Bool()
      val exe_bru_op = in Bits(CpuDefs.BRU_OP_WD bits)
      val exe_pc = in Bits(32 bits)
      val exe_imm = in Bits(32 bits)
      val exe_rj_value = in Bits(32 bits)
      val exe_rkd_value = in Bits(32 bits)
      val exe_btb_en = in Bool()
      val exe_btb_taken = in Bool()
      val exe_btb_target = in Bits(32 bits)
      val exe_btb_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
    }

    val output = new Bundle {
      val br_inst = out Bool()
      val link_valid = out Bool()
      val link_result = out Bits(32 bits)
      val br_flush = out Bool()
      val br_flush_target = out Bits(32 bits)
      val btb_operate_en = out Bool()
      val btb_operate_pc = out Bits(32 bits)
      val btb_operate_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val btb_pop_ras = out Bool()
      val btb_push_ras = out Bool()
      val btb_add_entry = out Bool()
      val btb_delete_entry = out Bool()
      val btb_pre_error = out Bool()
      val btb_pre_right = out Bool()
      val btb_target_error = out Bool()
      val btb_right_orien = out Bool()
      val btb_right_target = out Bits(32 bits)
    }
  }

  val u_bru = Bru()
  u_bru.io.input.valid       := io.input.exe_valid
  u_bru.io.input.op          := io.input.exe_bru_op
  u_bru.io.input.pc          := io.input.exe_pc
  u_bru.io.input.imm         := io.input.exe_imm
  u_bru.io.input.rj_value    := io.input.exe_rj_value
  u_bru.io.input.rkd_value   := io.input.exe_rkd_value
  u_bru.io.input.pred_en     := io.input.exe_btb_en
  u_bru.io.input.pred_taken  := io.input.exe_btb_taken
  u_bru.io.input.pred_target := io.input.exe_btb_target
  u_bru.io.input.pred_index  := io.input.exe_btb_index

  io.output.br_inst          := u_bru.io.output.br_inst
  io.output.link_valid       := io.input.exe_valid && (io.input.exe_bru_op(7) || io.input.exe_bru_op(6))
  io.output.link_result      := (io.input.exe_pc.asUInt + U(4, 32 bits)).asBits
  io.output.br_flush         := u_bru.io.output.flush
  io.output.br_flush_target  := u_bru.io.output.flush_target
  io.output.btb_operate_en   := u_bru.io.output.btb_operate_en
  io.output.btb_operate_pc   := u_bru.io.output.btb_operate_pc
  io.output.btb_operate_index := u_bru.io.output.btb_operate_index
  io.output.btb_pop_ras      := u_bru.io.output.btb_pop_ras
  io.output.btb_push_ras     := u_bru.io.output.btb_push_ras
  io.output.btb_add_entry    := u_bru.io.output.btb_add_entry
  io.output.btb_delete_entry := u_bru.io.output.btb_delete_entry
  io.output.btb_pre_error    := u_bru.io.output.btb_pre_error
  io.output.btb_pre_right    := u_bru.io.output.btb_pre_right
  io.output.btb_target_error := u_bru.io.output.btb_target_error
  io.output.btb_right_orien  := u_bru.io.output.btb_right_orien
  io.output.btb_right_target := u_bru.io.output.btb_right_target
}
