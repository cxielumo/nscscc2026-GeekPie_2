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
}
