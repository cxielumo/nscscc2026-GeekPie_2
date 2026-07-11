package nscscc2026

import spinal.core._

case class ExeSlot0() extends Component {
  setDefinitionName("exe_slot0")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val exe_alu_op = in Bits(14 bits)
      val exe_src1_is_pc = in Bool()
      val exe_src2_is_imm = in Bool()
      val exe_src2_is_4 = in Bool()
      val exe_res_from_csr = in Bool()
      val exe_csr_mask = in Bool()
      val exe_csr_data = in Bits(32 bits)
      val exe_imm = in Bits(32 bits)
      val exe_rj_value = in Bits(32 bits)
      val exe_rkd_value = in Bits(32 bits)
      val exe_pc = in Bits(32 bits)
      val exe_mem_size = in Bits(2 bits)
      val exe_load_op = in Bool()
      val exe_store_op = in Bool()
      val exe_tlbsrch = in Bool()
      val csr_vppn = in Bits(19 bits)
      val agu_req_en = in Bool()
      val bru_valid = in Bool()
      val exe_bru_op = in Bits(CpuDefs.BRU_OP_WD bits)
      val exe_btb_target = in Bits(32 bits)
      val exe_btb_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val exe_btb_taken = in Bool()
      val exe_btb_en = in Bool()
    }

    val output = new Bundle {
      val exe_alu_src1 = out Bits(32 bits)
      val exe_alu_src2 = out Bits(32 bits)
      val exe_result = out Bits(32 bits)
      val exe_csr_result = out Bits(32 bits)
      val access_mem = out Bool()
      val data_addr = out Bits(32 bits)
      val error_va = out Bits(32 bits)
      val excp_ale = out Bool()
      val data_valid = out Bool()
      val data_size = out Bits(3 bits)
      val data_wstrb = out Bits(4 bits)
      val data_wdata = out Bits(32 bits)
      val br_inst = out Bool()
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

  val exe_alu_src1 = Mux(io.input.exe_src1_is_pc, io.input.exe_pc, io.input.exe_rj_value)
  val exe_alu_src2 = Mux(io.input.exe_src2_is_imm, io.input.exe_imm,
                         Mux(io.input.exe_src2_is_4, B(4, 32 bits), io.input.exe_rkd_value))

  val u_alu = Alu()
  u_alu.io.input.alu_op   := io.input.exe_alu_op
  u_alu.io.input.alu_src1 := exe_alu_src1
  u_alu.io.input.alu_src2 := exe_alu_src2
  val exe_alu_result = u_alu.io.output.alu_result

  val csr_mask_result = (io.input.exe_rj_value & io.input.exe_rkd_value) |
                        (~io.input.exe_rj_value & io.input.exe_csr_data)

  val u_agu = Agu()
  u_agu.io.input.addr_src1  := exe_alu_src1
  u_agu.io.input.addr_src2  := exe_alu_src2
  u_agu.io.input.store_data := io.input.exe_rkd_value
  u_agu.io.input.mem_size   := io.input.exe_mem_size
  u_agu.io.input.load_op    := io.input.exe_load_op
  u_agu.io.input.store_op   := io.input.exe_store_op
  u_agu.io.input.tlbsrch    := io.input.exe_tlbsrch
  u_agu.io.input.csr_vppn   := io.input.csr_vppn
  u_agu.io.input.req_en     := io.input.agu_req_en

  val u_bru = Bru()
  u_bru.io.input.valid       := io.input.bru_valid
  u_bru.io.input.op          := io.input.exe_bru_op
  u_bru.io.input.pc          := io.input.exe_pc
  u_bru.io.input.imm         := io.input.exe_imm
  u_bru.io.input.rj_value    := io.input.exe_rj_value
  u_bru.io.input.rkd_value   := io.input.exe_rkd_value
  u_bru.io.input.pred_en     := io.input.exe_btb_en
  u_bru.io.input.pred_taken  := io.input.exe_btb_taken
  u_bru.io.input.pred_target := io.input.exe_btb_target
  u_bru.io.input.pred_index  := io.input.exe_btb_index

  io.output.exe_alu_src1 := exe_alu_src1
  io.output.exe_alu_src2 := exe_alu_src2
  io.output.exe_result := Mux(io.input.exe_res_from_csr, io.input.exe_csr_data, exe_alu_result)
  io.output.exe_csr_result := Mux(io.input.exe_csr_mask, csr_mask_result, io.input.exe_rkd_value)
  io.output.access_mem := u_agu.io.output.access_mem
  io.output.data_addr := u_agu.io.output.addr
  io.output.error_va := u_agu.io.output.error_va
  io.output.excp_ale := u_agu.io.output.excp_ale
  io.output.data_valid := u_agu.io.output.data_valid
  io.output.data_size := u_agu.io.output.data_size
  io.output.data_wstrb := u_agu.io.output.data_wstrb
  io.output.data_wdata := u_agu.io.output.data_wdata
  io.output.br_inst := u_bru.io.output.br_inst
  io.output.br_flush := u_bru.io.output.flush
  io.output.br_flush_target := u_bru.io.output.flush_target
  io.output.btb_operate_en := u_bru.io.output.btb_operate_en
  io.output.btb_operate_pc := u_bru.io.output.btb_operate_pc
  io.output.btb_operate_index := u_bru.io.output.btb_operate_index
  io.output.btb_pop_ras := u_bru.io.output.btb_pop_ras
  io.output.btb_push_ras := u_bru.io.output.btb_push_ras
  io.output.btb_add_entry := u_bru.io.output.btb_add_entry
  io.output.btb_delete_entry := u_bru.io.output.btb_delete_entry
  io.output.btb_pre_error := u_bru.io.output.btb_pre_error
  io.output.btb_pre_right := u_bru.io.output.btb_pre_right
  io.output.btb_target_error := u_bru.io.output.btb_target_error
  io.output.btb_right_orien := u_bru.io.output.btb_right_orien
  io.output.btb_right_target := u_bru.io.output.btb_right_target
}
