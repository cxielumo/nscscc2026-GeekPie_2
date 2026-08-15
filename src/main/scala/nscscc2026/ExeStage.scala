package nscscc2026

import spinal.core._

case class ExeStage() extends Component {
  setDefinitionName("exe_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val exe_to_mem_ready = in Bool()
      val exe_to_mem_capacity_ready = in Bool()
      val id_to_exe_valid = in Bool()
      // Four-lane packet migration input. Legacy scalar fields below remain
      // the functional source until all decoders move to packet form.
      val issue_packet = in(IssuePacket4())
      val exe_btb_target = in Bits(32 bits)
      val exe_btb_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val exe_btb_taken = in Bool()
      val exe_btb_en = in Bool()
      val exe_bru_op = in Bits(CpuDefs.BRU_OP_WD bits)
      val exe_csr_rstat_en = in Bool()
      val exe_inst_st_en = in Bits(8 bits)
      val exe_inst_ld_en = in Bits(8 bits)
      val exe_cnt_inst = in Bool()
      val exe_timer_64 = in Bits(64 bits)
      val exe_inst = in Bits(32 bits)
      val exe_idle = in Bool()
      val exe_preld = in Bool()
      val exe_cacop = in Bool()
      val exe_mem_sign_exted = in Bool()
      val exe_invtlb = in Bool()
      val exe_tlbrd = in Bool()
      val exe_refetch = in Bool()
      val exe_tlbfill = in Bool()
      val exe_tlbwr = in Bool()
      val exe_tlbsrch = in Bool()
      val exe_sc_w = in Bool()
      val exe_ll_w = in Bool()
      val exe_excp_num = in Bits(9 bits)
      val exe_csr_mask = in Bool()
      val exe_csr_we = in Bool()
      val exe_csr_idx = in Bits(14 bits)
      val exe_res_from_csr = in Bool()
      val exe_csr_data = in Bits(32 bits)
      val exe_ertn = in Bool()
      val exe_excp = in Bool()
      val exe_mem_size = in Bits(2 bits)
      val exe_mul_div_op = in Bits(4 bits)
      val exe_mul_div_sign = in Bool()
      val exe_alu_op = in Bits(14 bits)
      val exe_load_op = in Bool()
      val exe_src1_is_pc = in Bool()
      val exe_src2_is_imm = in Bool()
      val exe_src2_is_4 = in Bool()
      val exe_gr_we = in Bool()
      val exe_store_op = in Bool()
      val exe_dest = in Bits(5 bits)
      val exe_imm = in Bits(32 bits)
      val exe_rj_value = in Bits(32 bits)
      val exe_rkd_value = in Bits(32 bits)
      val exe_pc = in Bits(32 bits)
      val exe_issue_slot = in Bits(CpuDefs.ISSUE_SLOT_WD bits)
      val id_slot1_valid = in Bool()
      val id_slot1_issue_slot = in Bits(CpuDefs.ISSUE_SLOT_WD bits)
      val id_slot1_alu_op = in Bits(14 bits)
      val id_slot1_src1 = in Bits(32 bits)
      val id_slot1_src2 = in Bits(32 bits)
      val id_slot1_imm = in Bits(32 bits)
      val id_slot1_rj_value = in Bits(32 bits)
      val id_slot1_rkd_value = in Bits(32 bits)
      val id_slot1_mul_op = in Bits(4 bits)
      val id_slot1_mul_sign = in Bool()
      val id_slot1_gr_we = in Bool()
      val id_slot1_dest = in Bits(5 bits)
      val id_slot1_inst = in Bits(32 bits)
      val id_slot1_pc = in Bits(32 bits)
      val id_slot1_btb_target = in Bits(32 bits)
      val id_slot1_btb_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_slot1_btb_taken = in Bool()
      val id_slot1_btb_en = in Bool()
      val id_slot1_bru_op = in Bits(CpuDefs.BRU_OP_WD bits)
      val id_slot1_mem_sign_exted = in Bool()
      val id_slot1_mem_size = in Bits(2 bits)
      val id_slot1_load_op = in Bool()
      val id_slot1_store_op = in Bool()
      val id_slot1_src1_is_pc = in Bool()
      val id_slot1_src2_is_imm = in Bool()
      val id_slot1_src2_is_4 = in Bool()
      val id_slot1_inst_ld_en = in Bits(8 bits)
      val id_slot1_inst_st_en = in Bits(8 bits)
      val excp_flush = in Bool()
      val ertn_flush = in Bool()
      val refetch_flush = in Bool()
      val icacop_flush = in Bool()
      val idle_flush = in Bool()
      val icache_unbusy = in Bool()
      val dcache_empty = in Bool()
      val data_addr_ok = in Bool()
      val csr_vppn = in Bits(19 bits)
      val mem_wr_tlbehi = in Bool()
      val mem_flush = in Bool()
    }

    val output = new Bundle {
      val scheduled_valid_mask = out Bits(4 bits)
      val scheduled_issue_slot = out Vec(Bits(3 bits), 4)
      val group_b_slot3_mul_result = out Bits(64 bits)
      val group_b_slot3_data_valid = out Bool()
      val group_b_slot3_data_addr = out Bits(32 bits)
      val packet = out(IssuePacket4())
      val id_to_exe_ready = out Bool()
      val exe_to_mem_valid = out Bool()
      val exe_to_mem_resource_ready = out Bool()
      val mem_csr_data = out Bits(32 bits)
      val mem_csr_rstat_en = out Bool()
      val mem_st_data = out Bits(32 bits)
      val mem_inst_st_en = out Bits(8 bits)
      val mem_ld_vaddr = out Bits(32 bits)
      val mem_inst_ld_en = out Bits(8 bits)
      val mem_cnt_inst = out Bool()
      val mem_timer_64 = out Bits(64 bits)
      val mem_inst = out Bits(32 bits)
      val mem_error_va = out Bits(32 bits)
      val mem_idle = out Bool()
      val mem_cacop = out Bool()
      val mem_icacop_op_en = out Bool()
      val mem_mem_sign_exted = out Bool()
      val mem_invtlb_vpn = out Bits(19 bits)
      val mem_invtlb_asid = out Bits(10 bits)
      val mem_invtlb = out Bool()
      val mem_tlbrd = out Bool()
      val mem_refetch = out Bool()
      val mem_tlbfill = out Bool()
      val mem_tlbwr = out Bool()
      val mem_tlbsrch = out Bool()
      val mem_store_op = out Bool()
      val mem_sc_w = out Bool()
      val mem_ll_w = out Bool()
      val mem_excp_num = out Bits(10 bits)
      val mem_csr_we = out Bool()
      val mem_csr_idx = out Bits(14 bits)
      val mem_csr_result = out Bits(32 bits)
      val mem_ertn = out Bool()
      val mem_excp = out Bool()
      val mem_mem_size = out Bits(2 bits)
      val mem_mul_div_op = out Bits(4 bits)
      val mem_load_op = out Bool()
      val mem_gr_we = out Bool()
      val mem_dest = out Bits(5 bits)
      val mem_exe_result = out Bits(32 bits)
      val mem_pc = out Bits(32 bits)
      val mem_slot1_valid = out Bool()
      val mem_slot1_gr_we = out Bool()
      val mem_slot1_dest = out Bits(5 bits)
      val mem_slot1_result = out Bits(32 bits)
      val mem_slot1_mul_op = out Bits(4 bits)
      val mem_slot1_inst = out Bits(32 bits)
      val mem_slot1_pc = out Bits(32 bits)
      val mem_slot1_mem_sign_exted = out Bool()
      val mem_slot1_mem_size = out Bits(2 bits)
      val mem_slot1_load_op = out Bool()
      val mem_slot1_store_op = out Bool()
      val mem_slot1_st_data = out Bits(32 bits)
      val mem_slot1_ld_vaddr = out Bits(32 bits)
      val mem_slot1_inst_ld_en = out Bits(8 bits)
      val mem_slot1_inst_st_en = out Bits(8 bits)
      val mem_slot1_error_va = out Bits(32 bits)
      val mem_slot1_excp = out Bool()
      val mem_slot1_excp_num = out Bits(10 bits)
      val exe_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_slot1_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_group_b2_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_group_b3_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val id_to_exe_pending_writes = out Bits(CpuDefs.ID_TO_EXE_PENDING_WRITES_WD bits)
      val exe_slot2_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_slot2_to_rf_bus = out Bits(CpuDefs.WB_TO_RF_BUS_WD bits)
      val exe_slot2_busy = out Bool()
      val exe_to_id_valid = out Bool()
      val br_bus = out Bits(CpuDefs.BR_BUS_WD bits)
      val btb_operate_en = out Bool()
      val btb_pop_ras = out Bool()
      val btb_push_ras = out Bool()
      val btb_add_entry = out Bool()
      val btb_delete_entry = out Bool()
      val btb_pre_error = out Bool()
      val btb_pre_right = out Bool()
      val btb_target_error = out Bool()
      val btb_right_orien = out Bool()
      val btb_right_target = out Bits(32 bits)
      val btb_operate_pc = out Bits(32 bits)
      val btb_operate_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val div_result = out Bits(32 bits)
      val mod_result = out Bits(32 bits)
      val mul_result = out Bits(64 bits)
      val tlb_inst_stall = out Bool()
      val icacop_op_en = out Bool()
      val dcacop_op_en = out Bool()
      val cacop_op_mode = out Bits(2 bits)
      val preld_en = out Bool()
      val data_valid = out Bool()
      val data_op = out Bool()
      val data_size = out Bits(3 bits)
      val data_wstrb = out Bits(4 bits)
      val data_wdata = out Bits(32 bits)
      val data_addr = out Bits(32 bits)
      val data_fetch = out Bool()
      val data_request_valid_mask = out Bits(2 bits)
      val data_requests = out Vec(DCacheL0Request(), 2)
    }
  }

  // ---------------------------------------------------------------- registers
  val id_to_exe_reg = IdToExeReg()
  val registeredIssuePacket = id_to_exe_reg.io.output.exe_packet
  val issue_scheduler4 = IssueScheduler4()
  val packetMemory = Bits(4 bits)
  val packetSerializing = Bits(4 bits)
  packetMemory := B(0, 4 bits)
  packetSerializing := B(0, 4 bits)
  for (lane <- 0 until 4) {
    packetMemory(lane) := registeredIssuePacket.lanes(lane).load ||
      registeredIssuePacket.lanes(lane).store
    packetSerializing(lane) := registeredIssuePacket.lanes(lane).exception
  }
  issue_scheduler4.io.input.candidateValid := registeredIssuePacket.validMask
  issue_scheduler4.io.input.memory := packetMemory
  issue_scheduler4.io.input.serializing := packetSerializing
  issue_scheduler4.io.input.branch := B(0, 4 bits)
  issue_scheduler4.io.input.prefixStop := B(0, 4 bits)
  issue_scheduler4.io.input.slotReady := B(0xff, 8 bits)
  issue_scheduler4.io.input.groupAEnable := True
  issue_scheduler4.io.input.groupBEnable := True
  for (lane <- 0 until 4) {
    issue_scheduler4.io.input.capability(lane) := registeredIssuePacket.lanes(lane).capability
  }
  io.output.scheduled_valid_mask := issue_scheduler4.io.output.validMask
  for (lane <- 0 until 4) {
    io.output.scheduled_issue_slot(lane) := issue_scheduler4.io.output.issueSlot(lane)
  }
  val groupBAdvance = Bool()
  val groupB = ExecutionClusterB()
  groupB.io.input.packet := registeredIssuePacket
  groupB.io.input.validMask := registeredIssuePacket.validMask
  groupB.io.input.advance := groupBAdvance
  groupB.io.input.flush := io.input.excp_flush || io.input.ertn_flush ||
    io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush ||
    io.input.mem_flush
  groupB.io.input.csrVppn := io.input.csr_vppn
  io.output.group_b_slot3_mul_result := groupB.io.output.laneMulResult(1)
  io.output.group_b_slot3_data_valid := groupB.io.output.dataValid
  io.output.group_b_slot3_data_addr := groupB.io.output.dataAddr
  val exe_valid = id_to_exe_reg.io.output.exe_valid
  val exe_btb_target = id_to_exe_reg.io.output.exe_btb_target
  val exe_btb_index = id_to_exe_reg.io.output.exe_btb_index
  val exe_btb_taken = id_to_exe_reg.io.output.exe_btb_taken
  val exe_btb_en = id_to_exe_reg.io.output.exe_btb_en
  val exe_bru_op = id_to_exe_reg.io.output.exe_bru_op
  val exe_csr_rstat_en = id_to_exe_reg.io.output.exe_csr_rstat_en
  val exe_inst_st_en = id_to_exe_reg.io.output.exe_inst_st_en
  val exe_inst_ld_en = id_to_exe_reg.io.output.exe_inst_ld_en
  val exe_cnt_inst = id_to_exe_reg.io.output.exe_cnt_inst
  val exe_timer_64 = id_to_exe_reg.io.output.exe_timer_64
  val exe_inst = id_to_exe_reg.io.output.exe_inst
  val exe_idle = id_to_exe_reg.io.output.exe_idle
  val exe_preld = id_to_exe_reg.io.output.exe_preld
  val exe_cacop = id_to_exe_reg.io.output.exe_cacop
  val exe_mem_sign_exted = id_to_exe_reg.io.output.exe_mem_sign_exted
  val exe_invtlb = id_to_exe_reg.io.output.exe_invtlb
  val exe_tlbrd = id_to_exe_reg.io.output.exe_tlbrd
  val exe_refetch = id_to_exe_reg.io.output.exe_refetch
  val exe_tlbfill = id_to_exe_reg.io.output.exe_tlbfill
  val exe_tlbwr = id_to_exe_reg.io.output.exe_tlbwr
  val exe_tlbsrch = id_to_exe_reg.io.output.exe_tlbsrch
  val exe_sc_w = id_to_exe_reg.io.output.exe_sc_w
  val exe_ll_w = id_to_exe_reg.io.output.exe_ll_w
  val exe_excp_num = id_to_exe_reg.io.output.exe_excp_num
  val exe_csr_mask = id_to_exe_reg.io.output.exe_csr_mask
  val exe_csr_we = id_to_exe_reg.io.output.exe_csr_we
  val exe_csr_idx = id_to_exe_reg.io.output.exe_csr_idx
  val exe_res_from_csr = id_to_exe_reg.io.output.exe_res_from_csr
  val exe_csr_data = id_to_exe_reg.io.output.exe_csr_data
  val exe_ertn = id_to_exe_reg.io.output.exe_ertn
  val exe_excp = id_to_exe_reg.io.output.exe_excp
  val exe_mem_size = id_to_exe_reg.io.output.exe_mem_size
  val exe_mul_div_op = id_to_exe_reg.io.output.exe_mul_div_op
  val exe_mul_div_sign = id_to_exe_reg.io.output.exe_mul_div_sign
  val exe_alu_op = id_to_exe_reg.io.output.exe_alu_op
  val exe_load_op = id_to_exe_reg.io.output.exe_load_op
  val exe_src1_is_pc = id_to_exe_reg.io.output.exe_src1_is_pc
  val exe_src2_is_imm = id_to_exe_reg.io.output.exe_src2_is_imm
  val exe_src2_is_4 = id_to_exe_reg.io.output.exe_src2_is_4
  val exe_gr_we = id_to_exe_reg.io.output.exe_gr_we
  val exe_store_op = id_to_exe_reg.io.output.exe_store_op
  val exe_dest = id_to_exe_reg.io.output.exe_dest
  val exe_imm = id_to_exe_reg.io.output.exe_imm
  val exe_rj_value = id_to_exe_reg.io.output.exe_rj_value
  val exe_rkd_value = id_to_exe_reg.io.output.exe_rkd_value
  val exe_pc = id_to_exe_reg.io.output.exe_pc
  val exe_issue_slot = id_to_exe_reg.io.output.exe_issue_slot
  val exe_issue_slot_decoded = id_to_exe_reg.io.output.exe_issue_slot_decoded
  val exe_slot1_valid = id_to_exe_reg.io.output.exe_slot1_valid
  val exe_slot1_issue_slot = id_to_exe_reg.io.output.exe_slot1_issue_slot
  val exe_slot1_issue_slot_decoded = id_to_exe_reg.io.output.exe_slot1_issue_slot_decoded
  val exe_slot1_alu_op = id_to_exe_reg.io.output.exe_slot1_alu_op
  val exe_slot1_src1 = id_to_exe_reg.io.output.exe_slot1_src1
  val exe_slot1_src2 = id_to_exe_reg.io.output.exe_slot1_src2
  val exe_slot1_imm = id_to_exe_reg.io.output.exe_slot1_imm
  val exe_slot1_rj_value = id_to_exe_reg.io.output.exe_slot1_rj_value
  val exe_slot1_rkd_value = id_to_exe_reg.io.output.exe_slot1_rkd_value
  val exe_slot1_mul_op = id_to_exe_reg.io.output.exe_slot1_mul_op
  val exe_slot1_mul_sign = id_to_exe_reg.io.output.exe_slot1_mul_sign
  val exe_slot1_gr_we = id_to_exe_reg.io.output.exe_slot1_gr_we
  val exe_slot1_dest = id_to_exe_reg.io.output.exe_slot1_dest
  val exe_slot1_inst = id_to_exe_reg.io.output.exe_slot1_inst
  val exe_slot1_pc = id_to_exe_reg.io.output.exe_slot1_pc
  val exe_slot1_btb_target = id_to_exe_reg.io.output.exe_slot1_btb_target
  val exe_slot1_btb_index = id_to_exe_reg.io.output.exe_slot1_btb_index
  val exe_slot1_btb_taken = id_to_exe_reg.io.output.exe_slot1_btb_taken
  val exe_slot1_btb_en = id_to_exe_reg.io.output.exe_slot1_btb_en
  val exe_slot1_bru_op = id_to_exe_reg.io.output.exe_slot1_bru_op
  val exe_slot1_mem_sign_exted = id_to_exe_reg.io.output.exe_slot1_mem_sign_exted
  val exe_slot1_mem_size = id_to_exe_reg.io.output.exe_slot1_mem_size
  val exe_slot1_load_op = id_to_exe_reg.io.output.exe_slot1_load_op
  val exe_slot1_store_op = id_to_exe_reg.io.output.exe_slot1_store_op
  val exe_slot1_src1_is_pc = id_to_exe_reg.io.output.exe_slot1_src1_is_pc
  val exe_slot1_src2_is_imm = id_to_exe_reg.io.output.exe_slot1_src2_is_imm
  val exe_slot1_src2_is_4 = id_to_exe_reg.io.output.exe_slot1_src2_is_4
  val exe_slot1_inst_ld_en = id_to_exe_reg.io.output.exe_slot1_inst_ld_en
  val exe_slot1_inst_st_en = id_to_exe_reg.io.output.exe_slot1_inst_st_en
  val lane1_group_b = registeredIssuePacket.validMask(1) &&
    registeredIssuePacket.lanes(1).issueSlotValid &&
    registeredIssuePacket.lanes(1).issueSlot(2)
  val lane1_group_a_valid = exe_valid && exe_slot1_valid && !lane1_group_b

  // ---------------------------------------------------------- combinational
  val exe_flush_sign = io.input.excp_flush || io.input.ertn_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush

  // The issue slot is decoded before entering the elastic buffer. Besides
  // removing a comparator from the BRU/flush path, the one-hot bits are local
  // control signals with much lower fanout than the raw slot bus.
  val lane0_slot0 = exe_valid && exe_issue_slot_decoded(0)
  val lane0_slot1 = exe_valid && exe_issue_slot_decoded(1)
  val lane0_slot2 = exe_valid && exe_issue_slot_decoded(2)
  val lane0_slot3 = exe_valid && exe_issue_slot_decoded(3)
  val lane1_slot1 = lane1_group_a_valid && exe_slot1_issue_slot_decoded(1)
  val lane1_slot2 = lane1_group_a_valid && exe_slot1_issue_slot_decoded(2)
  val lane1_slot3 = lane1_group_a_valid && exe_slot1_issue_slot_decoded(3)
  val lane1_slot0 = lane1_group_a_valid && exe_slot1_issue_slot_decoded(0)

  // Slot1 validity is already folded into the registered one-hot value. Keep
  // it off the shared execution-unit input mux selects.
  val slot0_owner_lane1 = lane1_slot0
  val exe_slot0 = ExeSlot0()
  exe_slot0.io.input.exe_res_from_csr := Mux(slot0_owner_lane1, False, exe_res_from_csr)
  exe_slot0.io.input.exe_alu_op := Mux(slot0_owner_lane1, exe_slot1_alu_op, exe_alu_op)
  exe_slot0.io.input.exe_src1_is_pc := Mux(slot0_owner_lane1, exe_slot1_src1_is_pc, exe_src1_is_pc)
  exe_slot0.io.input.exe_src2_is_imm := Mux(slot0_owner_lane1, exe_slot1_src2_is_imm, exe_src2_is_imm)
  exe_slot0.io.input.exe_src2_is_4 := Mux(slot0_owner_lane1, exe_slot1_src2_is_4, exe_src2_is_4)
  exe_slot0.io.input.exe_csr_mask := Mux(slot0_owner_lane1, False, exe_csr_mask)
  exe_slot0.io.input.exe_csr_data := Mux(slot0_owner_lane1, B(0, 32 bits), exe_csr_data)
  exe_slot0.io.input.exe_imm := Mux(slot0_owner_lane1, exe_slot1_imm, exe_imm)
  exe_slot0.io.input.exe_rj_value := Mux(slot0_owner_lane1, exe_slot1_rj_value, exe_rj_value)
  exe_slot0.io.input.exe_rkd_value := Mux(slot0_owner_lane1, exe_slot1_rkd_value, exe_rkd_value)
  exe_slot0.io.input.exe_pc := Mux(slot0_owner_lane1, exe_slot1_pc, exe_pc)
  exe_slot0.io.input.exe_mem_size := Mux(slot0_owner_lane1, exe_slot1_mem_size, exe_mem_size)
  exe_slot0.io.input.exe_load_op := Mux(slot0_owner_lane1, exe_slot1_load_op, exe_load_op)
  exe_slot0.io.input.exe_store_op := Mux(slot0_owner_lane1, exe_slot1_store_op, exe_store_op)
  exe_slot0.io.input.exe_tlbsrch := Mux(slot0_owner_lane1, False, exe_tlbsrch)
  exe_slot0.io.input.csr_vppn := io.input.csr_vppn
  val exe_slot0_result = exe_slot0.io.output.exe_result
  val exe_csr_result = exe_slot0.io.output.exe_csr_result
  val lane0_excp_ale = lane0_slot0 && exe_slot0.io.output.excp_ale
  val lane1_excp_ale = lane1_slot0 && exe_slot0.io.output.excp_ale
  val lane0_excp = exe_excp || lane0_excp_ale

  val slot1_owner_lane1 = lane1_slot1
  val slot1_alu_op = Mux(slot1_owner_lane1, exe_slot1_alu_op, exe_alu_op)
  val slot1_src1 = Mux(slot1_owner_lane1, exe_slot1_src1,
    Mux(exe_src1_is_pc, exe_pc, exe_rj_value))
  val slot1_src2 = Mux(slot1_owner_lane1, exe_slot1_src2,
    Mux(exe_src2_is_imm, exe_imm,
      Mux(exe_src2_is_4, B(4, 32 bits), exe_rkd_value)))
  val slot1_mul_op = Mux(slot1_owner_lane1, exe_slot1_mul_op, exe_mul_div_op)
  val slot1_mul_sign = Mux(slot1_owner_lane1, exe_slot1_mul_sign, exe_mul_div_sign)
  val exe_advance = Bool()

  val exe_slot1 = ExeSlot1()
  exe_slot1.io.input.exe_advance := exe_advance
  exe_slot1.io.input.exe_slot1_alu_op := slot1_alu_op
  exe_slot1.io.input.exe_slot1_src1 := slot1_src1
  exe_slot1.io.input.exe_slot1_src2 := slot1_src2
  exe_slot1.io.input.exe_mul_div_sign := slot1_mul_sign
  exe_slot1.io.input.exe_rj_value := slot1_src1
  exe_slot1.io.input.exe_rkd_value := slot1_src2
  // Keep the multiplier off the EXE fast-result cone. Its result is carried
  // separately through mul_result and selected in MEM according to mul_op.
  val exe_slot1_alu_result = exe_slot1.io.output.alu_result
  val exe_slot0_mul_enable = lane0_slot1 && (exe_mul_div_op(0) || exe_mul_div_op(1))
  val exe_slot1_mul_enable = lane1_slot1 && (exe_slot1_mul_op(0) || exe_slot1_mul_op(1))

  // The owner bit is meaningful only while the queue head is valid. Gating it
  // here prevents stale slot metadata from toggling the BRU input muxes during
  // empty EXE cycles without changing any valid instruction's lane selection.
  val slot3_owner_lane1 = lane1_slot3
  val slot3_bru_op = Mux(slot3_owner_lane1, exe_slot1_bru_op, exe_bru_op)
  val slot3_pc = Mux(slot3_owner_lane1, exe_slot1_pc, exe_pc)
  val slot3_imm = Mux(slot3_owner_lane1, exe_slot1_imm, exe_imm)
  val slot3_rj_value = Mux(slot3_owner_lane1, exe_slot1_rj_value, exe_rj_value)
  val slot3_rkd_value = Mux(slot3_owner_lane1, exe_slot1_rkd_value, exe_rkd_value)
  val slot3_btb_en = Mux(slot3_owner_lane1, exe_slot1_btb_en, exe_btb_en)
  val slot3_btb_taken = Mux(slot3_owner_lane1, exe_slot1_btb_taken, exe_btb_taken)
  val slot3_btb_target = Mux(slot3_owner_lane1, exe_slot1_btb_target, exe_btb_target)
  val slot3_btb_index = Mux(slot3_owner_lane1, exe_slot1_btb_index, exe_btb_index)

  val exe_slot3 = ExeSlot3()
  exe_slot3.io.input.exe_bru_op := slot3_bru_op
  exe_slot3.io.input.exe_pc := slot3_pc
  exe_slot3.io.input.exe_imm := slot3_imm
  exe_slot3.io.input.exe_rj_value := slot3_rj_value
  exe_slot3.io.input.exe_rkd_value := slot3_rkd_value
  exe_slot3.io.input.exe_btb_en := slot3_btb_en
  exe_slot3.io.input.exe_btb_taken := slot3_btb_taken
  exe_slot3.io.input.exe_btb_target := slot3_btb_target
  exe_slot3.io.input.exe_btb_index := slot3_btb_index
  // Resolve once per EXE group; retain a misprediction while backpressure holds the group in EXE.
  val bru_issued = Reg(Bool()) init False
  val bru_flush_pending = Reg(Bool()) init False
  // Only the first resolution cycle invalidates the frontend's younger work.
  // Keeping bru_flush_pending on this signal would repeatedly delete correct
  // target-path instructions while the branch waits for MEM capacity.
  val bru_kill_younger = exe_slot3.io.output.br_flush
  val slot1_cancel_now = exe_slot3.io.output.br_flush && lane0_slot3
  val slot1_cancel_held = bru_flush_pending && lane0_slot3
  val slot1_forward_cancel = slot1_cancel_held || lane0_excp
  val slot1_cancel = slot1_cancel_now || slot1_forward_cancel

  val exe_slot2 = ExeSlot2()
  val exe_slot0_div_enable = lane0_slot2 && (exe_mul_div_op(2) || exe_mul_div_op(3))
  val exe_slot1_div_enable = lane1_slot2 && (exe_slot1_mul_op(2) || exe_slot1_mul_op(3))
  val exe_slot1_div_req = exe_slot1_div_enable && !slot1_cancel
  // Owner selection is a property of the queued issue group, independent of
  // whether its younger lane is canceled. Keep branch resolution off the wide
  // divider operand/result forwarding muxes; cancellation still suppresses the
  // request, wait state and EXE -> MEM validity through exe_slot1_div_req.
  val exe_slot2_use_slot1 = exe_slot1_div_enable && !exe_slot0_div_enable
  val exe_slot2_req = exe_slot0_div_enable || exe_slot1_div_req
  val div_issued = Reg(Bool()) init False
  val div_done = Reg(Bool()) init False
  val div_result_hold = Reg(Bits(32 bits)) init 0
  val mod_result_hold = Reg(Bits(32 bits)) init 0

  exe_slot2.io.input.flush := exe_flush_sign || slot1_cancel
  exe_slot2.io.input.exe_valid := exe_slot2_req && !div_issued && !div_done
  exe_slot2.io.input.exe_mul_div_op := Mux(exe_slot2_use_slot1, exe_slot1_mul_op, exe_mul_div_op)
  exe_slot2.io.input.exe_mul_div_sign := Mux(exe_slot2_use_slot1, exe_slot1_mul_sign, exe_mul_div_sign)
  exe_slot2.io.input.exe_rj_value := Mux(exe_slot2_use_slot1, exe_slot1_src1, exe_rj_value)
  exe_slot2.io.input.exe_rkd_value := Mux(exe_slot2_use_slot1, exe_slot1_src2, exe_rkd_value)
  val div_complete = exe_slot2.io.output.div_complete
  val div_result = Mux(div_done, div_result_hold, exe_slot2.io.output.div_result)
  val mod_result = Mux(div_done, mod_result_hold, exe_slot2.io.output.mod_result)
  val div_wait = exe_slot2_req && !div_done && !div_complete
  val div_forward_op = Mux(exe_slot2_use_slot1, exe_slot1_mul_op, exe_mul_div_op)
  val div_forward_dest = Mux(exe_slot2_use_slot1, exe_slot1_dest, exe_dest)
  val div_forward_gr_we = Mux(exe_slot2_use_slot1, exe_slot1_gr_we, exe_gr_we)
  val exe_slot1_div_forward_req = exe_slot1_div_enable && !slot1_forward_cancel
  val exe_slot2_forward_req = exe_slot0_div_enable || exe_slot1_div_forward_req
  val div_forward_enable = exe_slot2_forward_req && div_forward_gr_we && (div_forward_dest =/= B(0, 5 bits))
  val div_forward_data = Mux(div_forward_op(2), div_result, mod_result)

  when(exe_flush_sign || slot1_cancel) {
    div_issued := False
    div_done := False
  } otherwise {
    when(exe_slot2.io.output.div_accept) {
      div_issued := True
    }
    when(div_complete) {
      div_done := True
      div_result_hold := exe_slot2.io.output.div_result
      mod_result_hold := exe_slot2.io.output.mod_result
    }
  }

  val lane0_exe_result = Mux(lane0_slot0, exe_slot0_result, B(0, 32 bits)) |
      Mux(lane0_slot1, exe_slot1_alu_result, B(0, 32 bits)) |
      Mux(lane0_slot3, exe_slot3.io.output.link_result, B(0, 32 bits))
  val lane1_exe_result = Mux(lane1_slot1, exe_slot1_alu_result, B(0, 32 bits)) |
      Mux(lane1_slot0, exe_slot0_result, B(0, 32 bits)) |
      Mux(lane1_slot3, exe_slot3.io.output.link_result, B(0, 32 bits))
  val groupBExcpAle = groupB.io.output.laneExcpAle.orR
  val lane1PacketExcpAle = lane1_excp_ale || groupB.io.output.lane1ExcpAle
  val aleExceptionMask = B(0, 6 bits) ## True ## B(0, 9 bits)
  val executeLaneException = Bits(4 bits)
  executeLaneException(0) := lane0_excp
  executeLaneException(1) := registeredIssuePacket.lanes(1).exception || lane1PacketExcpAle
  executeLaneException(2) := registeredIssuePacket.lanes(2).exception ||
    groupB.io.output.laneExcpAle(0)
  executeLaneException(3) := registeredIssuePacket.lanes(3).exception ||
    groupB.io.output.laneExcpAle(1)
  val requestMemMask = Bits(4 bits)
  requestMemMask := B(0, 4 bits)
  var olderPacketException: Bool = False
  for (lane <- 0 until 4) {
    // A redirecting lane0 branch retires, but its speculative lane1 successor
    // must not leave a memory response outstanding in the retiring packet.
    val laneCanceled = if (lane == 1) slot1_cancel else False
    requestMemMask(lane) := registeredIssuePacket.memMask(lane) &&
      !laneCanceled && !executeLaneException(lane) && !olderPacketException
    olderPacketException = olderPacketException |
      (registeredIssuePacket.validMask(lane) && executeLaneException(lane))
  }
  val memoryTxnCounter = Reg(UInt(2 bits)) init 0
  val executedMemData = Vec(Bits(32 bits), 4)
  for (lane <- 0 until 4) {
    val packetLane = registeredIssuePacket.lanes(lane)
    val groupBOwnsLane = groupB.io.output.dataValid &&
      (groupB.io.output.dataLane === B(lane, 2 bits))
    val groupAOwnsLane = registeredIssuePacket.validMask(lane) &&
      packetLane.issueSlotValid && !packetLane.issueSlot(2) &&
      (packetLane.load || packetLane.store)
    executedMemData(lane) := Mux(packetLane.store && groupBOwnsLane,
      groupB.io.output.dataWdata,
      Mux(packetLane.store && groupAOwnsLane, exe_slot0.io.output.data_wdata,
        packetLane.memData))
  }

  val executePacket = IssuePacket4()
  executePacket.validMask := registeredIssuePacket.validMask
  executePacket.memMask := requestMemMask
  executePacket.memTxnId := memoryTxnCounter.asBits
  executePacket.memValid := requestMemMask.orR
  executePacket.memLane := Tools.encode(Tools.firstOne(requestMemMask)).asBits.resize(2)
  executePacket.branchLaneValid := registeredIssuePacket.branchLaneValid
  executePacket.branchLane := registeredIssuePacket.branchLane
  IssuePacket4Util.copyLane(executePacket.lanes(0), registeredIssuePacket.lanes(0),
    lane0_exe_result, Mux(lane0_slot1, exe_slot1.io.output.mul_result,
      registeredIssuePacket.lanes(0).mulResult),
    registeredIssuePacket.lanes(0).exception || lane0_excp_ale,
    registeredIssuePacket.lanes(0).exceptionNum |
      Mux(lane0_excp_ale, aleExceptionMask, B(0, 16 bits)),
    executedMemData(0),
    registeredIssuePacket.lanes(0).memPaddr)
  IssuePacket4Util.copyLane(executePacket.lanes(1), registeredIssuePacket.lanes(1),
    lane1_exe_result, Mux(lane1_slot1, exe_slot1.io.output.mul_result,
      registeredIssuePacket.lanes(1).mulResult),
    registeredIssuePacket.lanes(1).exception || lane1PacketExcpAle,
    registeredIssuePacket.lanes(1).exceptionNum |
      Mux(lane1PacketExcpAle, aleExceptionMask, B(0, 16 bits)),
    executedMemData(1),
    registeredIssuePacket.lanes(1).memPaddr)
  IssuePacket4Util.copyLane(executePacket.lanes(2), registeredIssuePacket.lanes(2),
    groupB.io.output.laneResult(0), groupB.io.output.laneMulResult(0),
    registeredIssuePacket.lanes(2).exception || groupB.io.output.laneExcpAle(0),
    registeredIssuePacket.lanes(2).exceptionNum |
      Mux(groupB.io.output.laneExcpAle(0), aleExceptionMask, B(0, 16 bits)),
    executedMemData(2),
    registeredIssuePacket.lanes(2).memPaddr)
  IssuePacket4Util.copyLane(executePacket.lanes(3), registeredIssuePacket.lanes(3),
    groupB.io.output.laneResult(1), groupB.io.output.laneMulResult(1),
    registeredIssuePacket.lanes(3).exception || groupB.io.output.laneExcpAle(1),
    registeredIssuePacket.lanes(3).exceptionNum |
      Mux(groupB.io.output.laneExcpAle(1), aleExceptionMask, B(0, 16 bits)),
    executedMemData(3),
    registeredIssuePacket.lanes(3).memPaddr)

  val dest_zero = exe_dest === B"5'b00000"
  val forward_enable = exe_gr_we & ~dest_zero & exe_valid & !exe_slot0_div_enable
  val dep_need_stall = exe_load_op | exe_slot0_mul_enable

  val slot0_active = lane0_slot0 || (lane1_slot0 && !slot1_cancel)
  val groupAMemMask = Bits(4 bits)
  val groupBMemMask = Bits(4 bits)
  for (lane <- 0 until 4) {
    groupAMemMask(lane) := requestMemMask(lane) &&
      !registeredIssuePacket.lanes(lane).issueSlot(2)
    groupBMemMask(lane) := requestMemMask(lane) &&
      registeredIssuePacket.lanes(lane).issueSlot(2)
  }
  val groupAAccessMem = groupAMemMask.orR
  val groupBAccessMem = groupBMemMask.orR
  val primaryGroupBMem = !groupAAccessMem && groupBAccessMem
  val access_mem = groupAAccessMem || groupBAccessMem
  val error_va   = Mux(primaryGroupBMem, groupB.io.output.errorVa,
    exe_slot0.io.output.error_va)
  val excp       = lane0_excp
  val excp_num   = lane0_excp_ale ## exe_excp_num

  val slot0_excp = Mux(slot0_owner_lane1, lane1_excp_ale, lane0_excp)
  val dcache_req_or_inst_en = Bool()
  exe_slot0.io.input.agu_req_en := dcache_req_or_inst_en

  val cacop_op      = exe_dest
  val icacop_inst   = exe_cacop && (cacop_op(2 downto 0) === B"3'b000")
  val icacop_op_en  = Bool()
  val dcacop_inst   = exe_cacop && (cacop_op(2 downto 0) === B"3'b001")
  val dcacop_op_en  = Bool()
  val cacop_op_mode = cacop_op(4 downto 3)

  val preld_hint = exe_dest
  val preld_inst = exe_preld && ((preld_hint === B(0, 5 bits)) || (preld_hint === B(8, 5 bits)))
  val cache_ctrl_inst = icacop_inst || dcacop_inst || preld_inst
  val cache_ctrl_pending = Reg(Bool()) init False
  val cache_ctrl_issued  = Reg(Bool()) init False
  val preld_en = Bool()
  val tlbsrch_stall = exe_tlbsrch && io.input.mem_wr_tlbehi

  val lane1_excp = exe_slot1_valid && !slot1_cancel && lane1PacketExcpAle
  val groupBExcp = groupBExcpAle
  val group_excp = excp || lane1_excp || groupBExcp
  // Cache-control requests are armed only after older work has left MEM1, then
  // accepted independently of the EXE/MEM transfer. PRELD additionally waits
  // for its refill to drain before it can leave EXE.
  val preld_release = preld_inst && cache_ctrl_issued &&
      io.input.dcache_empty && io.input.icache_unbusy
  val cache_ctrl_payload_ready = Mux(preld_inst, preld_release, cache_ctrl_issued)
  val exe_payload_ready = (!div_wait && !groupB.io.output.divWait &&
    !groupB.io.output.mulWait && (!cache_ctrl_inst || cache_ctrl_payload_ready) &&
    !tlbsrch_stall) || excp
  // mem_flush describes an older control-changing instruction or exception in
  // MEM/MEM2. A younger EXE group must not leave the queue while its execution
  // (including BRU resolution) is suppressed; otherwise a branch can commit
  // its link result without ever redirecting the frontend.
  val exe_to_mem_valid = exe_valid && exe_payload_ready &&
      !io.input.mem_flush && !exe_flush_sign
  val exe_to_mem_resource_ready = group_excp || Mux(access_mem, io.input.data_addr_ok, True)
  val exe_to_mem_fire = exe_to_mem_valid && io.input.exe_to_mem_ready
  groupBAdvance := exe_to_mem_fire
  // The ID -> EXE queue owns input readiness. EXE only reports whether its
  // current head was consumed this cycle.
  val id_to_exe_ready = id_to_exe_reg.io.output.id_to_exe_ready
  exe_advance := exe_to_mem_fire

  val exe_request_valid = exe_to_mem_valid && io.input.exe_to_mem_capacity_ready &&
      !exe_flush_sign && !io.input.mem_flush
  dcache_req_or_inst_en := slot0_active && !slot0_excp && groupAAccessMem && exe_request_valid
  val groupBDataValid = groupB.io.output.dataValid && exe_request_valid && !groupBExcp

  val cache_ctrl_request_valid = cache_ctrl_pending && !exe_flush_sign && !io.input.mem_flush
  icacop_op_en := cache_ctrl_request_valid && icacop_inst
  dcacop_op_en := cache_ctrl_request_valid && dcacop_inst
  preld_en := cache_ctrl_request_valid && preld_inst
  val dcache_request_fire = (exe_slot0.io.output.data_valid || groupBDataValid ||
    dcacop_op_en || preld_en) && io.input.data_addr_ok
  val icacop_request_fire = icacop_op_en && io.input.icache_unbusy
  val cache_ctrl_request_fire = icacop_request_fire ||
      ((dcacop_op_en || preld_en) && io.input.data_addr_ok)
  val cache_ctrl_arm = exe_valid && cache_ctrl_inst && !group_excp &&
      !cache_ctrl_pending && !cache_ctrl_issued && io.input.exe_to_mem_capacity_ready &&
      !exe_flush_sign && !io.input.mem_flush

  when(exe_flush_sign || io.input.mem_flush || exe_to_mem_fire) {
    cache_ctrl_pending := False
    cache_ctrl_issued := False
  } otherwise {
    when(cache_ctrl_arm) {
      cache_ctrl_pending := True
    }
    when(cache_ctrl_request_fire) {
      cache_ctrl_pending := False
      cache_ctrl_issued := True
    }
  }

  when(!exe_flush_sign && exe_to_mem_fire) {
    div_issued := False
    div_done := False
  }
  when(exe_to_mem_fire && requestMemMask.orR) {
    memoryTxnCounter := memoryTxnCounter + 1
  }

  val bru_issue = exe_valid && (lane0_slot3 || lane1_slot3) && !bru_issued && (slot3_bru_op.orR || slot3_btb_en) &&
                  !excp && !exe_flush_sign && !io.input.mem_flush
  exe_slot3.io.input.exe_valid := bru_issue

  when(exe_flush_sign || io.input.mem_flush) {
    bru_issued := False
    bru_flush_pending := False
  } otherwise {
    when(bru_issue) {
      bru_issued := True
      when(exe_slot3.io.output.br_flush) {
        bru_flush_pending := True
      }
    }
    when(exe_to_mem_fire) {
      bru_issued := False
      bru_flush_pending := False
    }
  }

  val data_valid = Mux(primaryGroupBMem, groupBDataValid, exe_slot0.io.output.data_valid)
  val data_addr  = Mux(primaryGroupBMem, groupB.io.output.dataAddr,
    exe_slot0.io.output.data_addr)
  val data_wdata = Mux(primaryGroupBMem, groupB.io.output.dataWdata,
    exe_slot0.io.output.data_wdata)

  val groupARequest = DCacheL0Request()
  val groupBRequest = DCacheL0Request()
  val cacheControlRequest = DCacheL0Request()
  val groupADataLane = Tools.encode(Tools.firstOne(groupAMemMask)).asBits.resize(2)

  groupARequest.lane := groupADataLane
  groupARequest.packetId := executePacket.memTxnId
  groupARequest.hasOlder := False
  groupARequest.op := Mux(groupADataLane === B(1, 2 bits),
    registeredIssuePacket.lanes(1).store, registeredIssuePacket.lanes(0).store)
  groupARequest.size := exe_slot0.io.output.data_size
  groupARequest.vaddr := exe_slot0.io.output.data_addr
  groupARequest.wstrb := exe_slot0.io.output.data_wstrb
  groupARequest.wdata := exe_slot0.io.output.data_wdata
  groupARequest.dcacop := False
  groupARequest.cacopMode := B(0, 2 bits)
  groupARequest.preld := False

  groupBRequest.lane := groupB.io.output.dataLane
  groupBRequest.packetId := executePacket.memTxnId
  groupBRequest.hasOlder := groupAAccessMem
  groupBRequest.op := groupB.io.output.dataOp
  groupBRequest.size := groupB.io.output.dataSize
  groupBRequest.vaddr := groupB.io.output.dataAddr
  groupBRequest.wstrb := groupB.io.output.dataWstrb
  groupBRequest.wdata := groupB.io.output.dataWdata
  groupBRequest.dcacop := False
  groupBRequest.cacopMode := B(0, 2 bits)
  groupBRequest.preld := False

  cacheControlRequest.lane := B(0, 2 bits)
  cacheControlRequest.packetId := executePacket.memTxnId
  cacheControlRequest.hasOlder := False
  cacheControlRequest.op := False
  cacheControlRequest.size := exe_slot0.io.output.data_size
  cacheControlRequest.vaddr := exe_slot0.io.output.data_addr
  cacheControlRequest.wstrb := exe_slot0.io.output.data_wstrb
  cacheControlRequest.wdata := exe_slot0.io.output.data_wdata
  cacheControlRequest.dcacop := dcacop_op_en
  cacheControlRequest.cacopMode := cacop_op_mode
  cacheControlRequest.preld := preld_en

  val groupARequestValid = groupAAccessMem && exe_slot0.io.output.data_valid
  val groupBRequestValid = groupBAccessMem && groupBDataValid
  val normalRequestCountTwo = groupARequestValid && groupBRequestValid
  val normalRequestValid = groupARequestValid || groupBRequestValid
  val cacheControlRequestValid = dcacop_op_en || preld_en
  io.output.data_request_valid_mask := Mux(cacheControlRequestValid, B"2'b01",
    normalRequestCountTwo ## normalRequestValid)
  io.output.data_requests(0) := Mux(cacheControlRequestValid, cacheControlRequest,
    Mux(groupARequestValid, groupARequest, groupBRequest))
  io.output.data_requests(1) := groupBRequest

  val exe_invtlb_asid = exe_rj_value(9 downto 0)
  val exe_invtlb_vpn  = exe_rkd_value(31 downto 13)

  io.output.mem_csr_data        := exe_csr_data
  io.output.mem_csr_rstat_en    := exe_csr_rstat_en
  io.output.mem_st_data         := data_wdata
  io.output.mem_inst_st_en      := exe_inst_st_en
  io.output.mem_ld_vaddr        := data_addr
  io.output.mem_inst_ld_en      := exe_inst_ld_en
  io.output.mem_cnt_inst        := exe_cnt_inst
  io.output.mem_timer_64        := exe_timer_64
  io.output.mem_inst            := exe_inst
  io.output.mem_error_va        := error_va
  io.output.mem_idle            := exe_idle
  io.output.mem_cacop           := exe_cacop
  io.output.mem_icacop_op_en    := icacop_inst && cache_ctrl_issued
  io.output.mem_mem_sign_exted  := exe_mem_sign_exted
  io.output.mem_invtlb_vpn      := exe_invtlb_vpn
  io.output.mem_invtlb_asid     := exe_invtlb_asid
  io.output.mem_invtlb          := exe_invtlb
  io.output.mem_tlbrd           := exe_tlbrd
  io.output.mem_refetch         := exe_refetch
  io.output.mem_tlbfill         := exe_tlbfill
  io.output.mem_tlbwr           := exe_tlbwr
  io.output.mem_tlbsrch         := exe_tlbsrch
  io.output.mem_store_op        := exe_store_op
  io.output.mem_sc_w            := exe_sc_w
  io.output.mem_ll_w            := exe_ll_w
  io.output.mem_excp_num        := excp_num
  io.output.mem_csr_we          := exe_csr_we
  io.output.mem_csr_idx         := exe_csr_idx
  io.output.mem_csr_result      := exe_csr_result
  io.output.mem_ertn            := exe_ertn
  io.output.mem_excp            := excp
  io.output.mem_mem_size        := exe_mem_size
  io.output.mem_mul_div_op      := exe_mul_div_op
  io.output.mem_load_op         := exe_load_op
  io.output.mem_gr_we           := exe_gr_we
  io.output.mem_dest            := exe_dest
  io.output.mem_exe_result      := lane0_exe_result
  io.output.mem_pc              := exe_pc

  io.output.exe_to_id_forward_bus := dep_need_stall ## forward_enable ## exe_dest ## lane0_exe_result

  val slot1_dest_zero = exe_slot1_dest === B"5'b00000"
  // Cancellation still suppresses lane1 at EXE -> MEM, but it must not sit on
  // the same-cycle EXE -> ID forwarding-enable cone. The current wrong-path ID
  // work is killed by br_flush; the registered held cancel suppresses this
  // nonexistent producer before redirected instructions can reach ID.
  val slot1_forward_enable = exe_slot1_gr_we && !slot1_dest_zero &&
    exe_slot1_valid && exe_valid && !exe_slot1_div_enable && !slot1_forward_cancel
  io.output.exe_slot1_to_id_forward_bus := (exe_slot1_load_op || exe_slot1_mul_enable || exe_slot1_div_enable) ## slot1_forward_enable ## exe_slot1_dest ## lane1_exe_result
  for (lane <- 2 until 4) {
    val packetLane = executePacket.lanes(lane)
    val mulResult = Mux(packetLane.mulOp(0), packetLane.mulResult(31 downto 0),
      Mux(packetLane.mulOp(1), packetLane.mulResult(63 downto 32), packetLane.result))
    val depNeedStall = packetLane.load ||
      (packetLane.mulOp(1 downto 0).orR && groupB.io.output.mulWait) ||
      (packetLane.mulOp(3 downto 2).orR && groupB.io.output.divWait)
    val forwardEnable = exe_valid && executePacket.validMask(lane) && packetLane.grWe &&
      (packetLane.dest =/= B(0, 5 bits)) && !packetLane.exception
    val forwardBus = depNeedStall ## forwardEnable ## packetLane.dest ## mulResult
    if (lane == 2) {
      io.output.exe_group_b2_to_id_forward_bus := forwardBus
    } else {
      io.output.exe_group_b3_to_id_forward_bus := forwardBus
    }
  }
  io.output.mem_slot1_valid  := exe_slot1_valid && !slot1_cancel
  io.output.mem_slot1_gr_we  := exe_slot1_gr_we
  io.output.mem_slot1_dest   := exe_slot1_dest
  io.output.mem_slot1_result := lane1_exe_result
  io.output.mem_slot1_mul_op := Mux(exe_slot1_valid && !slot1_cancel, exe_slot1_mul_op, B(0, 4 bits))
  io.output.mem_slot1_inst   := exe_slot1_inst
  io.output.mem_slot1_pc     := exe_slot1_pc
  io.output.mem_slot1_mem_sign_exted := exe_slot1_mem_sign_exted
  io.output.mem_slot1_mem_size := exe_slot1_mem_size
  io.output.mem_slot1_load_op := exe_slot1_load_op
  io.output.mem_slot1_store_op := exe_slot1_store_op
  io.output.mem_slot1_st_data := Mux(lane1_group_b,
    groupB.io.output.dataWdata, exe_slot0.io.output.data_wdata)
  io.output.mem_slot1_ld_vaddr := Mux(lane1_group_b,
    groupB.io.output.dataAddr, exe_slot0.io.output.data_addr)
  io.output.mem_slot1_inst_ld_en := exe_slot1_inst_ld_en
  io.output.mem_slot1_inst_st_en := exe_slot1_inst_st_en
  io.output.mem_slot1_error_va := Mux(lane1_group_b,
    groupB.io.output.errorVa, exe_slot0.io.output.error_va)
  io.output.mem_slot1_excp := lane1PacketExcpAle
  io.output.mem_slot1_excp_num := lane1PacketExcpAle.asBits ## B(0, 9 bits)

  // -------------------------------------------------------------- registers
  // Exceptions clear the whole queue; a branch only kills the younger queued
  // entry while the current branch is allowed to retire into MEM/WB.
  id_to_exe_reg.io.input.flush           := exe_flush_sign
  id_to_exe_reg.io.input.kill_younger    := bru_kill_younger
  id_to_exe_reg.io.input.output_ready    := exe_to_mem_fire
  id_to_exe_reg.io.input.id_to_exe_valid := io.input.id_to_exe_valid
  id_to_exe_reg.io.input.exe_packet := io.input.issue_packet
  id_to_exe_reg.io.input.exe_btb_target := io.input.exe_btb_target
  id_to_exe_reg.io.input.exe_btb_index := io.input.exe_btb_index
  id_to_exe_reg.io.input.exe_btb_taken := io.input.exe_btb_taken
  id_to_exe_reg.io.input.exe_btb_en := io.input.exe_btb_en
  id_to_exe_reg.io.input.exe_bru_op := io.input.exe_bru_op
  id_to_exe_reg.io.input.exe_csr_rstat_en := io.input.exe_csr_rstat_en
  id_to_exe_reg.io.input.exe_inst_st_en := io.input.exe_inst_st_en
  id_to_exe_reg.io.input.exe_inst_ld_en := io.input.exe_inst_ld_en
  id_to_exe_reg.io.input.exe_cnt_inst := io.input.exe_cnt_inst
  id_to_exe_reg.io.input.exe_timer_64 := io.input.exe_timer_64
  id_to_exe_reg.io.input.exe_inst := io.input.exe_inst
  id_to_exe_reg.io.input.exe_idle := io.input.exe_idle
  id_to_exe_reg.io.input.exe_preld := io.input.exe_preld
  id_to_exe_reg.io.input.exe_cacop := io.input.exe_cacop
  id_to_exe_reg.io.input.exe_mem_sign_exted := io.input.exe_mem_sign_exted
  id_to_exe_reg.io.input.exe_invtlb := io.input.exe_invtlb
  id_to_exe_reg.io.input.exe_tlbrd := io.input.exe_tlbrd
  id_to_exe_reg.io.input.exe_refetch := io.input.exe_refetch
  id_to_exe_reg.io.input.exe_tlbfill := io.input.exe_tlbfill
  id_to_exe_reg.io.input.exe_tlbwr := io.input.exe_tlbwr
  id_to_exe_reg.io.input.exe_tlbsrch := io.input.exe_tlbsrch
  id_to_exe_reg.io.input.exe_sc_w := io.input.exe_sc_w
  id_to_exe_reg.io.input.exe_ll_w := io.input.exe_ll_w
  id_to_exe_reg.io.input.exe_excp_num := io.input.exe_excp_num
  id_to_exe_reg.io.input.exe_csr_mask := io.input.exe_csr_mask
  id_to_exe_reg.io.input.exe_csr_we := io.input.exe_csr_we
  id_to_exe_reg.io.input.exe_csr_idx := io.input.exe_csr_idx
  id_to_exe_reg.io.input.exe_res_from_csr := io.input.exe_res_from_csr
  id_to_exe_reg.io.input.exe_csr_data := io.input.exe_csr_data
  id_to_exe_reg.io.input.exe_ertn := io.input.exe_ertn
  id_to_exe_reg.io.input.exe_excp := io.input.exe_excp
  id_to_exe_reg.io.input.exe_mem_size := io.input.exe_mem_size
  id_to_exe_reg.io.input.exe_mul_div_op := io.input.exe_mul_div_op
  id_to_exe_reg.io.input.exe_mul_div_sign := io.input.exe_mul_div_sign
  id_to_exe_reg.io.input.exe_alu_op := io.input.exe_alu_op
  id_to_exe_reg.io.input.exe_load_op := io.input.exe_load_op
  id_to_exe_reg.io.input.exe_src1_is_pc := io.input.exe_src1_is_pc
  id_to_exe_reg.io.input.exe_src2_is_imm := io.input.exe_src2_is_imm
  id_to_exe_reg.io.input.exe_src2_is_4 := io.input.exe_src2_is_4
  id_to_exe_reg.io.input.exe_gr_we := io.input.exe_gr_we
  id_to_exe_reg.io.input.exe_store_op := io.input.exe_store_op
  id_to_exe_reg.io.input.exe_dest := io.input.exe_dest
  id_to_exe_reg.io.input.exe_imm := io.input.exe_imm
  id_to_exe_reg.io.input.exe_rj_value := io.input.exe_rj_value
  id_to_exe_reg.io.input.exe_rkd_value := io.input.exe_rkd_value
  id_to_exe_reg.io.input.exe_pc := io.input.exe_pc
  id_to_exe_reg.io.input.exe_issue_slot := io.input.exe_issue_slot
  id_to_exe_reg.io.input.exe_slot1_valid := io.input.id_slot1_valid
  id_to_exe_reg.io.input.exe_slot1_issue_slot := io.input.id_slot1_issue_slot
  id_to_exe_reg.io.input.exe_slot1_alu_op := io.input.id_slot1_alu_op
  id_to_exe_reg.io.input.exe_slot1_src1 := io.input.id_slot1_src1
  id_to_exe_reg.io.input.exe_slot1_src2 := io.input.id_slot1_src2
  id_to_exe_reg.io.input.exe_slot1_imm := io.input.id_slot1_imm
  id_to_exe_reg.io.input.exe_slot1_rj_value := io.input.id_slot1_rj_value
  id_to_exe_reg.io.input.exe_slot1_rkd_value := io.input.id_slot1_rkd_value
  id_to_exe_reg.io.input.exe_slot1_mul_op := io.input.id_slot1_mul_op
  id_to_exe_reg.io.input.exe_slot1_mul_sign := io.input.id_slot1_mul_sign
  id_to_exe_reg.io.input.exe_slot1_gr_we := io.input.id_slot1_gr_we
  id_to_exe_reg.io.input.exe_slot1_dest := io.input.id_slot1_dest
  id_to_exe_reg.io.input.exe_slot1_inst := io.input.id_slot1_inst
  id_to_exe_reg.io.input.exe_slot1_pc := io.input.id_slot1_pc
  id_to_exe_reg.io.input.exe_slot1_btb_target := io.input.id_slot1_btb_target
  id_to_exe_reg.io.input.exe_slot1_btb_index := io.input.id_slot1_btb_index
  id_to_exe_reg.io.input.exe_slot1_btb_taken := io.input.id_slot1_btb_taken
  id_to_exe_reg.io.input.exe_slot1_btb_en := io.input.id_slot1_btb_en
  id_to_exe_reg.io.input.exe_slot1_bru_op := io.input.id_slot1_bru_op
  id_to_exe_reg.io.input.exe_slot1_mem_sign_exted := io.input.id_slot1_mem_sign_exted
  id_to_exe_reg.io.input.exe_slot1_mem_size := io.input.id_slot1_mem_size
  id_to_exe_reg.io.input.exe_slot1_load_op := io.input.id_slot1_load_op
  id_to_exe_reg.io.input.exe_slot1_store_op := io.input.id_slot1_store_op
  id_to_exe_reg.io.input.exe_slot1_src1_is_pc := io.input.id_slot1_src1_is_pc
  id_to_exe_reg.io.input.exe_slot1_src2_is_imm := io.input.id_slot1_src2_is_imm
  id_to_exe_reg.io.input.exe_slot1_src2_is_4 := io.input.id_slot1_src2_is_4
  id_to_exe_reg.io.input.exe_slot1_inst_ld_en := io.input.id_slot1_inst_ld_en
  id_to_exe_reg.io.input.exe_slot1_inst_st_en := io.input.id_slot1_inst_st_en

  // ------------------------------------------------------------ io outputs
  io.output.id_to_exe_ready  := id_to_exe_ready
  io.output.packet := executePacket
  io.output.id_to_exe_pending_writes := id_to_exe_reg.io.output.pending_writes
  io.output.exe_to_mem_valid := exe_to_mem_valid
  io.output.exe_to_mem_resource_ready := exe_to_mem_resource_ready
  io.output.exe_to_id_valid  := exe_valid
  io.output.div_result       := div_result
  io.output.mod_result       := mod_result
  io.output.exe_slot2_to_id_forward_bus := div_wait ## div_forward_enable ## div_forward_dest ## div_forward_data
  io.output.exe_slot2_to_rf_bus := B(0, CpuDefs.WB_TO_RF_BUS_WD bits)
  io.output.exe_slot2_busy := exe_slot2.io.output.div_busy || (exe_slot2_req && !div_done)
  io.output.mul_result       := exe_slot1.io.output.mul_result
  io.output.tlb_inst_stall  := (exe_tlbsrch || exe_tlbrd) && exe_valid
  io.output.icacop_op_en    := icacop_op_en
  io.output.dcacop_op_en    := dcacop_op_en
  io.output.cacop_op_mode   := cacop_op_mode
  io.output.preld_en        := preld_en
  io.output.data_valid      := data_valid
  io.output.data_op         := Mux(primaryGroupBMem, groupB.io.output.dataOp,
    Mux(slot0_owner_lane1, exe_slot1_store_op, exe_store_op)) && !exe_cacop && !exe_preld
  io.output.data_size       := Mux(primaryGroupBMem, groupB.io.output.dataSize,
    exe_slot0.io.output.data_size)
  io.output.data_wstrb      := Mux(primaryGroupBMem, groupB.io.output.dataWstrb,
    exe_slot0.io.output.data_wstrb)
  io.output.data_wdata      := data_wdata
  io.output.data_addr       := data_addr
  io.output.data_fetch      := dcache_request_fire || icacop_request_fire ||
                              (exe_tlbsrch && exe_to_mem_fire)
  io.output.br_bus              := exe_slot3.io.output.br_flush ## exe_slot3.io.output.br_flush_target
  io.output.btb_operate_en      := exe_slot3.io.output.btb_operate_en
  io.output.btb_operate_pc      := exe_slot3.io.output.btb_operate_pc
  io.output.btb_operate_index   := exe_slot3.io.output.btb_operate_index
  io.output.btb_pop_ras         := exe_slot3.io.output.btb_pop_ras
  io.output.btb_push_ras        := exe_slot3.io.output.btb_push_ras
  io.output.btb_add_entry       := exe_slot3.io.output.btb_add_entry
  io.output.btb_delete_entry    := exe_slot3.io.output.btb_delete_entry
  io.output.btb_pre_error       := exe_slot3.io.output.btb_pre_error
  io.output.btb_pre_right       := exe_slot3.io.output.btb_pre_right
  io.output.btb_target_error    := exe_slot3.io.output.btb_target_error
  io.output.btb_right_orien     := exe_slot3.io.output.btb_right_orien
  io.output.btb_right_target    := exe_slot3.io.output.btb_right_target
}
