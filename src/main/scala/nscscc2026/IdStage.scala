package nscscc2026

import spinal.core._

case class IdStage() extends Component {
  setDefinitionName("id_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val id_to_exe_ready = in Bool ()
      val if_to_id_valid = in Bool ()
      val id_slot1_valid = in Bool ()
      val id_btb_target = in Bits (32 bits)
      val id_btb_index = in Bits (CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken = in Bool ()
      val id_btb_en = in Bool ()
      val id_excp = in Bool ()
      val id_excp_num = in Bits (4 bits)
      val id_inst = in Bits (32 bits)
      val id_pc = in Bits (32 bits)
      val id1_btb_target = in Bits (32 bits)
      val id1_btb_index = in Bits (CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken = in Bool ()
      val id1_btb_en = in Bool ()
      val id1_excp = in Bool ()
      val id1_inst = in Bits (32 bits)
      val id1_pc = in Bits (32 bits)
      val id_slot2_valid = in Bool ()
      val id2_inst = in Bits (32 bits)
      val id2_pc = in Bits (32 bits)
      val id2_btb_target = in Bits (32 bits)
      val id2_btb_index = in Bits (CpuDefs.BTB_INDEX_WD bits)
      val id2_btb_taken = in Bool ()
      val id2_btb_en = in Bool ()
      val id_slot3_valid = in Bool ()
      val id3_inst = in Bits (32 bits)
      val id3_pc = in Bits (32 bits)
      val id3_btb_target = in Bits (32 bits)
      val id3_btb_index = in Bits (CpuDefs.BTB_INDEX_WD bits)
      val id3_btb_taken = in Bool ()
      val id3_btb_en = in Bool ()
      val exe_to_id_forward_bus = in Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val mem_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val exe_slot1_to_id_forward_bus = in Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val id_to_exe_pending_writes = in Bits (CpuDefs.ID_TO_EXE_PENDING_WRITES_WD bits)
      val mem_slot1_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_slot1_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val exe_group_b2_to_id_forward_bus = in Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_group_b3_to_id_forward_bus = in Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val mem_group_b2_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem_group_b3_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_group_b2_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_group_b3_to_id_forward_bus = in Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val exe_slot2_to_id_forward_bus = in Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
      val exe_slot2_to_rf_bus = in Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val exe_slot2_busy = in Bool ()
      val br_flush = in Bool ()
      val excp_flush = in Bool ()
      val ertn_flush = in Bool ()
      val refetch_flush = in Bool ()
      val icacop_flush = in Bool ()
      val idle_flush = in Bool ()
      val exe_tlb_inst_stall = in Bool ()
      val mem_tlb_inst_stall = in Bool ()
      val wb_tlb_inst_stall = in Bool ()
      val has_int = in Bool ()
      val rd_csr_data = in Bits (32 bits)
      val cpucfg_data = in Bits (32 bits)
      val csr_plv = in Bits (2 bits)
      val timer_64 = in Bits (64 bits)
      val csr_tid = in Bits (32 bits)
      val id_llbit = in Bool ()
      val exe_to_id_valid = in Bool ()
      val mem_to_id_valid = in Bool ()
      val wb_to_id_valid = in Bool ()
      val write_buffer_empty = in Bool ()
      val dcache_empty = in Bool ()
      val infor_flag = in Bool ()
      val reg_num = in Bits (5 bits)
      val wb_to_rf_bus = in Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus2 = in Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus3 = in Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus4 = in Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
    }

    val output = new Bundle {
      val packet = out(IssuePacket4())
      val if_to_id_ready = out Bool ()
      val id_to_exe_valid = out Bool ()
      val exe_btb_target = out Bits (32 bits)
      val exe_btb_index = out Bits (CpuDefs.BTB_INDEX_WD bits)
      val exe_btb_taken = out Bool ()
      val exe_btb_en = out Bool ()
      val exe_bru_op = out Bits (CpuDefs.BRU_OP_WD bits)
      val exe_csr_rstat_en = out Bool ()
      val exe_inst_st_en = out Bits (8 bits)
      val exe_inst_ld_en = out Bits (8 bits)
      val exe_cnt_inst = out Bool ()
      val exe_timer_64 = out Bits (64 bits)
      val exe_inst = out Bits (32 bits)
      val exe_idle = out Bool ()
      val exe_preld = out Bool ()
      val exe_cacop = out Bool ()
      val exe_mem_sign_exted = out Bool ()
      val exe_invtlb = out Bool ()
      val exe_tlbrd = out Bool ()
      val exe_refetch = out Bool ()
      val exe_tlbfill = out Bool ()
      val exe_tlbwr = out Bool ()
      val exe_tlbsrch = out Bool ()
      val exe_sc_w = out Bool ()
      val exe_ll_w = out Bool ()
      val exe_excp_num = out Bits (9 bits)
      val exe_csr_mask = out Bool ()
      val exe_csr_we = out Bool ()
      val exe_csr_idx = out Bits (14 bits)
      val exe_res_from_csr = out Bool ()
      val exe_csr_data = out Bits (32 bits)
      val exe_ertn = out Bool ()
      val exe_excp = out Bool ()
      val exe_mem_size = out Bits (2 bits)
      val exe_mul_div_op = out Bits (4 bits)
      val exe_mul_div_sign = out Bool ()
      val exe_alu_op = out Bits (14 bits)
      val exe_load_op = out Bool ()
      val exe_src1_is_pc = out Bool ()
      val exe_src2_is_imm = out Bool ()
      val exe_src2_is_4 = out Bool ()
      val exe_gr_we = out Bool ()
      val exe_store_op = out Bool ()
      val exe_dest = out Bits (5 bits)
      val exe_imm = out Bits (32 bits)
      val exe_rj_value = out Bits (32 bits)
      val exe_rkd_value = out Bits (32 bits)
      val exe_pc = out Bits (32 bits)
      val exe_issue_slot = out Bits (CpuDefs.ISSUE_SLOT_WD bits)
      val id_slot1_issue_valid = out Bool ()
      val id_slot1_issue_slot = out Bits (CpuDefs.ISSUE_SLOT_WD bits)
      val id_slot1_alu_op = out Bits (14 bits)
      val id_slot1_src1 = out Bits (32 bits)
      val id_slot1_src2 = out Bits (32 bits)
      val id_slot1_imm = out Bits (32 bits)
      val id_slot1_rj_value = out Bits (32 bits)
      val id_slot1_rkd_value = out Bits (32 bits)
      val id_slot1_mul_op = out Bits (4 bits)
      val id_slot1_mul_sign = out Bool ()
      val id_slot1_gr_we = out Bool ()
      val id_slot1_dest = out Bits (5 bits)
      val id_slot1_inst = out Bits (32 bits)
      val id_slot1_pc = out Bits (32 bits)
      val id_slot1_btb_target = out Bits (32 bits)
      val id_slot1_btb_index = out Bits (CpuDefs.BTB_INDEX_WD bits)
      val id_slot1_btb_taken = out Bool ()
      val id_slot1_btb_en = out Bool ()
      val id_slot1_bru_op = out Bits (CpuDefs.BRU_OP_WD bits)
      val id_slot1_mem_sign_exted = out Bool ()
      val id_slot1_mem_size = out Bits (2 bits)
      val id_slot1_load_op = out Bool ()
      val id_slot1_store_op = out Bool ()
      val id_slot1_src1_is_pc = out Bool ()
      val id_slot1_src2_is_imm = out Bool ()
      val id_slot1_src2_is_4 = out Bool ()
      val id_slot1_inst_ld_en = out Bits (8 bits)
      val id_slot1_inst_st_en = out Bits (8 bits)
      val rd_csr_addr = out Bits (14 bits)
      val cpucfg_addr = out Bits (14 bits)
      val debug_rf_rdata1 = out Bits (32 bits)
      val rf_to_diff = out Vec(Bits(32 bits), 32)
    }
  }

  val if_to_id_reg = IfToIdReg()
  val id_valid       = if_to_id_reg.io.output.id_valid
  val id_slot1_valid = if_to_id_reg.io.output.id_slot1_valid

  val id_btb_target  = if_to_id_reg.io.output.id_btb_target
  val id_btb_index   = if_to_id_reg.io.output.id_btb_index
  val id_btb_taken   = if_to_id_reg.io.output.id_btb_taken
  val id_btb_en      = if_to_id_reg.io.output.id_btb_en
  val id_excp        = if_to_id_reg.io.output.id_excp
  val id_excp_num    = if_to_id_reg.io.output.id_excp_num
  val id_inst        = if_to_id_reg.io.output.id_inst
  val id_pc          = if_to_id_reg.io.output.id_pc

  val id1_btb_target  = if_to_id_reg.io.output.id1_btb_target
  val id1_btb_index   = if_to_id_reg.io.output.id1_btb_index
  val id1_btb_taken   = if_to_id_reg.io.output.id1_btb_taken
  val id1_btb_en      = if_to_id_reg.io.output.id1_btb_en
  val id1_excp        = if_to_id_reg.io.output.id1_excp
  val id1_inst        = if_to_id_reg.io.output.id1_inst
  val id1_pc          = if_to_id_reg.io.output.id1_pc
  val id_slot2_valid  = if_to_id_reg.io.output.id_slot2_valid
  val id2_inst        = if_to_id_reg.io.output.id2_inst
  val id2_pc          = if_to_id_reg.io.output.id2_pc
  val id_slot3_valid  = if_to_id_reg.io.output.id_slot3_valid
  val id3_inst        = if_to_id_reg.io.output.id3_inst
  val id3_pc          = if_to_id_reg.io.output.id3_pc

  val rf_we    = io.input.wb_to_rf_bus(37)
  val rf_waddr = io.input.wb_to_rf_bus(36 downto 32)
  val rf_wdata = io.input.wb_to_rf_bus(31 downto 0)
  val rf_we2    = io.input.wb_to_rf_bus2(37)
  val rf_waddr2 = io.input.wb_to_rf_bus2(36 downto 32)
  val rf_wdata2 = io.input.wb_to_rf_bus2(31 downto 0)
  val rf_we3    = io.input.wb_to_rf_bus3(37)
  val rf_waddr3 = io.input.wb_to_rf_bus3(36 downto 32)
  val rf_wdata3 = io.input.wb_to_rf_bus3(31 downto 0)
  val rf_we4    = io.input.wb_to_rf_bus4(37)
  val rf_waddr4 = io.input.wb_to_rf_bus4(36 downto 32)
  val rf_wdata4 = io.input.wb_to_rf_bus4(31 downto 0)

  // instruction fields
  val op_31_26 = id_inst(31 downto 26)
  val op_25_22 = id_inst(25 downto 22)
  val op_21_20 = id_inst(21 downto 20)
  val op_19_15 = id_inst(19 downto 15)

  val rd = id_inst(4 downto 0)
  val rj = id_inst(9 downto 5)
  val rk = id_inst(14 downto 10)

  val i12 = id_inst(21 downto 10)
  val i14 = id_inst(23 downto 10)
  val i20 = id_inst(24 downto 5)
  val i16 = id_inst(25 downto 10)
  val i26 = id_inst(9 downto 0) ## id_inst(25 downto 10)

  val csr_idx = id_inst(23 downto 10)

  val op_31_26_d = Tools.decode(op_31_26)
  val op_25_22_d = Tools.decode(op_25_22)
  val op_21_20_d = Tools.decode(op_21_20)
  val op_19_15_d = Tools.decode(op_19_15)

  val rd_d = Tools.decode(rd)
  val rj_d = Tools.decode(rj)
  val rk_d = Tools.decode(rk)

  val inst_add_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x00)
  val inst_sub_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x02)
  val inst_slt       = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x04)
  val inst_sltu      = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x05)
  val inst_nor       = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x08)
  val inst_and       = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x09)
  val inst_or        = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0a)
  val inst_xor       = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0b)
  val inst_orn       = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0c)
  val inst_andn      = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0d)
  val inst_sll_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0e)
  val inst_srl_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x0f)
  val inst_sra_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x10)
  val inst_mul_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x18)
  val inst_mulh_w    = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x19)
  val inst_mulh_wu   = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) & op_19_15_d(0x1a)
  val inst_div_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x00)
  val inst_mod_w     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x01)
  val inst_div_wu    = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x02)
  val inst_mod_wu    = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x03)
  val inst_break     = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x14)
  val inst_syscall   = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) & op_19_15_d(0x16)
  val inst_slli_w    = op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) & op_19_15_d(0x01)
  val inst_srli_w    = op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) & op_19_15_d(0x09)
  val inst_srai_w    = op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) & op_19_15_d(0x11)
  val inst_idle      = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x11)
  val inst_invtlb    = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x13)
  val inst_dbar      = op_31_26_d(0x0e) & op_25_22_d(0x1) & op_21_20_d(0x3) & op_19_15_d(0x04)
  val inst_ibar      = op_31_26_d(0x0e) & op_25_22_d(0x1) & op_21_20_d(0x3) & op_19_15_d(0x05)
  val inst_slti      = op_31_26_d(0x00) & op_25_22_d(0x8)
  val inst_sltui     = op_31_26_d(0x00) & op_25_22_d(0x9)
  val inst_addi_w    = op_31_26_d(0x00) & op_25_22_d(0xa)
  val inst_andi      = op_31_26_d(0x00) & op_25_22_d(0xd)
  val inst_ori       = op_31_26_d(0x00) & op_25_22_d(0xe)
  val inst_xori      = op_31_26_d(0x00) & op_25_22_d(0xf)
  val inst_ld_b      = op_31_26_d(0x0a) & op_25_22_d(0x0)
  val inst_ld_h      = op_31_26_d(0x0a) & op_25_22_d(0x1)
  val inst_ld_w      = op_31_26_d(0x0a) & op_25_22_d(0x2)
  val inst_st_b      = op_31_26_d(0x0a) & op_25_22_d(0x4)
  val inst_st_h      = op_31_26_d(0x0a) & op_25_22_d(0x5)
  val inst_st_w      = op_31_26_d(0x0a) & op_25_22_d(0x6)
  val inst_ld_bu     = op_31_26_d(0x0a) & op_25_22_d(0x8)
  val inst_ld_hu     = op_31_26_d(0x0a) & op_25_22_d(0x9)
  val inst_cacop     = op_31_26_d(0x01) & op_25_22_d(0x8)
  val inst_preld     = op_31_26_d(0x0a) & op_25_22_d(0xb)
  val inst_jirl      = op_31_26_d(0x13)
  val inst_b         = op_31_26_d(0x14)
  val inst_bl        = op_31_26_d(0x15)
  val inst_beq       = op_31_26_d(0x16)
  val inst_bne       = op_31_26_d(0x17)
  val inst_blt       = op_31_26_d(0x18)
  val inst_bge       = op_31_26_d(0x19)
  val inst_bltu      = op_31_26_d(0x1a)
  val inst_bgeu      = op_31_26_d(0x1b)
  val inst_lu12i_w   = op_31_26_d(0x05) & !id_inst(25)
  val inst_pcaddi    = op_31_26_d(0x06) & !id_inst(25)
  val inst_pcaddu12i = op_31_26_d(0x07) & !id_inst(25)
  val inst_csrxchg   = op_31_26_d(0x01) & !id_inst(25) & !id_inst(24) & (!rj_d(0x00) & !rj_d(0x01)) // rj != 0,1
  val inst_ll_w      = op_31_26_d(0x08) & !id_inst(25) & !id_inst(24)
  val inst_sc_w      = op_31_26_d(0x08) & !id_inst(25) &  id_inst(24)
  val inst_csrrd     = op_31_26_d(0x01) & !id_inst(25) & !id_inst(24) & rj_d(0x00)
  val inst_csrwr     = op_31_26_d(0x01) & !id_inst(25) & !id_inst(24) & rj_d(0x01)
  val inst_rdcntid_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x18) & rd_d(0x00)
  val inst_rdcntvl_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x18) & rj_d(0x00) & !rd_d(0x00)
  val inst_rdcntvh_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x19) & rj_d(0x00)
  val inst_ertn      = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0e) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbsrch   = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0a) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbrd     = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0b) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbwr     = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0c) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbfill   = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0d) & rj_d(0x00) & rd_d(0x00)
  val inst_cpucfg    = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x1b)

  val id1_op_31_26 = id1_inst(31 downto 26)
  val id1_op_25_22 = id1_inst(25 downto 22)
  val id1_op_21_20 = id1_inst(21 downto 20)
  val id1_op_19_15 = id1_inst(19 downto 15)
  val id1_rd        = id1_inst(4 downto 0)
  val id1_rj        = id1_inst(9 downto 5)
  val id1_rk        = id1_inst(14 downto 10)

  val id1_op_31_26_d = Tools.decode(id1_op_31_26)
  val id1_op_25_22_d = Tools.decode(id1_op_25_22)
  val id1_op_21_20_d = Tools.decode(id1_op_21_20)
  val id1_op_19_15_d = Tools.decode(id1_op_19_15)

  val id1_inst_add_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x00)
  val id1_inst_sub_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x02)
  val id1_inst_slt       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x04)
  val id1_inst_sltu      = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x05)
  val id1_inst_nor       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x08)
  val id1_inst_and       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x09)
  val id1_inst_or        = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0a)
  val id1_inst_xor       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0b)
  val id1_inst_orn       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0c)
  val id1_inst_andn      = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0d)
  val id1_inst_sll_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0e)
  val id1_inst_srl_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x0f)
  val id1_inst_sra_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x10)
  val id1_inst_mul_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x18)
  val id1_inst_mulh_w    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x19)
  val id1_inst_mulh_wu   = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x1) & id1_op_19_15_d(0x1a)
  val id1_inst_div_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x2) & id1_op_19_15_d(0x00)
  val id1_inst_mod_w     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x2) & id1_op_19_15_d(0x01)
  val id1_inst_div_wu    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x2) & id1_op_19_15_d(0x02)
  val id1_inst_mod_wu    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x0) & id1_op_21_20_d(0x2) & id1_op_19_15_d(0x03)
  val id1_inst_slli_w    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x1) & id1_op_21_20_d(0x0) & id1_op_19_15_d(0x01)
  val id1_inst_srli_w    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x1) & id1_op_21_20_d(0x0) & id1_op_19_15_d(0x09)
  val id1_inst_srai_w    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x1) & id1_op_21_20_d(0x0) & id1_op_19_15_d(0x11)
  val id1_inst_slti      = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x8)
  val id1_inst_sltui     = id1_op_31_26_d(0x00) & id1_op_25_22_d(0x9)
  val id1_inst_addi_w    = id1_op_31_26_d(0x00) & id1_op_25_22_d(0xa)
  val id1_inst_andi      = id1_op_31_26_d(0x00) & id1_op_25_22_d(0xd)
  val id1_inst_ori       = id1_op_31_26_d(0x00) & id1_op_25_22_d(0xe)
  val id1_inst_xori      = id1_op_31_26_d(0x00) & id1_op_25_22_d(0xf)
  val id1_inst_ld_b      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x0)
  val id1_inst_ld_h      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x1)
  val id1_inst_ld_w      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x2)
  val id1_inst_st_b      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x4)
  val id1_inst_st_h      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x5)
  val id1_inst_st_w      = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x6)
  val id1_inst_ld_bu     = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x8)
  val id1_inst_ld_hu     = id1_op_31_26_d(0x0a) & id1_op_25_22_d(0x9)
  val id1_inst_lu12i_w   = id1_op_31_26_d(0x05) & !id1_inst(25)
  val id1_inst_pcaddi    = id1_op_31_26_d(0x06) & !id1_inst(25)
  val id1_inst_pcaddu12i = id1_op_31_26_d(0x07) & !id1_inst(25)
  val id1_inst_jirl      = id1_op_31_26_d(0x13)
  val id1_inst_b         = id1_op_31_26_d(0x14)
  val id1_inst_bl        = id1_op_31_26_d(0x15)
  val id1_inst_beq       = id1_op_31_26_d(0x16)
  val id1_inst_bne       = id1_op_31_26_d(0x17)
  val id1_inst_blt       = id1_op_31_26_d(0x18)
  val id1_inst_bge       = id1_op_31_26_d(0x19)
  val id1_inst_bltu      = id1_op_31_26_d(0x1a)
  val id1_inst_bgeu      = id1_op_31_26_d(0x1b)

  val id1_simple_alu = id1_inst_add_w |
                       id1_inst_sub_w |
                       id1_inst_slt |
                       id1_inst_sltu |
                       id1_inst_nor |
                       id1_inst_and |
                       id1_inst_or |
                       id1_inst_xor |
                       id1_inst_orn |
                       id1_inst_andn |
                       id1_inst_sll_w |
                       id1_inst_srl_w |
                       id1_inst_sra_w |
                       id1_inst_slli_w |
                       id1_inst_srli_w |
                       id1_inst_srai_w |
                       id1_inst_slti |
                       id1_inst_sltui |
                       id1_inst_addi_w |
                       id1_inst_andi |
                       id1_inst_ori |
                       id1_inst_xori |
                       id1_inst_lu12i_w |
                       id1_inst_pcaddi |
                       id1_inst_pcaddu12i
  val id1_mul = id1_inst_mul_w |
                id1_inst_mulh_w |
                id1_inst_mulh_wu
  val id1_div = id1_inst_div_w |
                id1_inst_div_wu |
                id1_inst_mod_w |
                id1_inst_mod_wu
  val id1_br_need_reg_data = id1_inst_beq |
                             id1_inst_bne |
                             id1_inst_blt |
                             id1_inst_bge |
                             id1_inst_bltu |
                             id1_inst_bgeu |
                             id1_inst_jirl
  val id1_br_inst = id1_br_need_reg_data | id1_inst_bl | id1_inst_b
  val id1_load_op = id1_inst_ld_b | id1_inst_ld_h | id1_inst_ld_w | id1_inst_ld_bu | id1_inst_ld_hu
  val id1_store_op = id1_inst_st_b | id1_inst_st_h | id1_inst_st_w
  val id1_mem_op = id1_load_op | id1_store_op
  val id1_can_use_slot1 = id1_simple_alu | id1_mul | id1_div

  val id1_need_rj = id1_inst_add_w |
                    id1_inst_sub_w |
                    id1_inst_addi_w |
                    id1_inst_slt |
                    id1_inst_sltu |
                    id1_inst_slti |
                    id1_inst_sltui |
                    id1_inst_and |
                    id1_inst_or |
                    id1_inst_nor |
                    id1_inst_xor |
                    id1_inst_andi |
                    id1_inst_ori |
                    id1_inst_xori |
                    id1_inst_mul_w |
                    id1_inst_mulh_w |
                    id1_inst_mulh_wu |
                    id1_inst_div_w |
                    id1_inst_div_wu |
                    id1_inst_mod_w |
                    id1_inst_mod_wu |
                    id1_inst_sll_w |
                    id1_inst_srl_w |
                    id1_inst_sra_w |
                    id1_inst_slli_w |
                    id1_inst_srli_w |
                    id1_inst_srai_w |
                    id1_br_need_reg_data |
                    id1_mem_op

  val id1_need_rkd = id1_inst_add_w |
                     id1_inst_sub_w |
                     id1_inst_slt |
                     id1_inst_sltu |
                     id1_inst_and |
                     id1_inst_or |
                     id1_inst_nor |
                     id1_inst_xor |
                     id1_inst_mul_w |
                     id1_inst_mulh_w |
                     id1_inst_mulh_wu |
                     id1_inst_div_w |
                     id1_inst_div_wu |
                     id1_inst_mod_w |
                     id1_inst_mod_wu |
                     id1_inst_sll_w |
                     id1_inst_srl_w |
                     id1_inst_sra_w |
                     id1_inst_beq |
                     id1_inst_bne |
                     id1_inst_blt |
                     id1_inst_bltu |
                     id1_inst_bge |
                     id1_inst_bgeu |
                     id1_store_op

  val id1_gr_we = id1_can_use_slot1 | id1_load_op | id1_inst_bl | id1_inst_jirl
  val id1_dest  = Mux(id1_inst_bl, B(1, 5 bits), id1_rd)

  val id1_alu_op = Bits(14 bits)
  id1_alu_op(0) := id1_inst_add_w |
                   id1_inst_addi_w |
                   id1_mem_op |
                   id1_inst_jirl |
                   id1_inst_bl |
                   id1_inst_pcaddi |
                   id1_inst_pcaddu12i
  id1_alu_op(1)  := id1_inst_sub_w
  id1_alu_op(2)  := id1_inst_slt | id1_inst_slti
  id1_alu_op(3)  := id1_inst_sltu | id1_inst_sltui
  id1_alu_op(4)  := id1_inst_and | id1_inst_andi
  id1_alu_op(5)  := id1_inst_nor
  id1_alu_op(6)  := id1_inst_or | id1_inst_ori
  id1_alu_op(7)  := id1_inst_xor | id1_inst_xori
  id1_alu_op(8)  := id1_inst_sll_w | id1_inst_slli_w
  id1_alu_op(9)  := id1_inst_srl_w | id1_inst_srli_w
  id1_alu_op(10) := id1_inst_sra_w | id1_inst_srai_w
  id1_alu_op(11) := id1_inst_lu12i_w
  id1_alu_op(12) := id1_inst_andn
  id1_alu_op(13) := id1_inst_orn

  val id1_mul_op = Bits(4 bits)
  id1_mul_op(0) := id1_inst_mul_w
  id1_mul_op(1) := id1_inst_mulh_w | id1_inst_mulh_wu
  id1_mul_op(2) := id1_inst_div_w | id1_inst_div_wu
  id1_mul_op(3) := id1_inst_mod_w | id1_inst_mod_wu
  val id1_mul_sign = id1_inst_mul_w | id1_inst_mulh_w | id1_inst_div_w | id1_inst_mod_w

  val id1_i12 = id1_inst(21 downto 10)
  val id1_i16 = id1_inst(25 downto 10)
  val id1_i20 = id1_inst(24 downto 5)
  val id1_i26 = id1_inst(9 downto 0) ## id1_inst(25 downto 10)
  val id1_need_ui5  = id1_inst_slli_w | id1_inst_srli_w | id1_inst_srai_w
  val id1_need_si12 = id1_inst_addi_w | id1_inst_slti | id1_inst_sltui | id1_mem_op
  val id1_need_ui12 = id1_inst_andi | id1_inst_ori | id1_inst_xori
  val id1_need_si20 = id1_inst_lu12i_w | id1_inst_pcaddu12i
  val id1_need_si20_pc = id1_inst_pcaddi
  val id1_need_si16_pc = id1_inst_jirl |
                         id1_inst_beq |
                         id1_inst_bne |
                         id1_inst_blt |
                         id1_inst_bge |
                         id1_inst_bltu |
                         id1_inst_bgeu
  val id1_need_si26_pc = id1_inst_b | id1_inst_bl
  val id1_imm = Mux(id1_need_ui5,     B(0, 27 bits) ## id1_rk,                            B(0, 32 bits)) |
                Mux(id1_need_si12,    id1_i12.asSInt.resize(32).asBits,                   B(0, 32 bits)) |
                Mux(id1_need_ui12,    B(0, 20 bits) ## id1_i12,                           B(0, 32 bits)) |
                Mux(id1_need_si20,    id1_i20 ## B(0, 12 bits),                           B(0, 32 bits)) |
                Mux(id1_need_si20_pc, (id1_i20 ## B(0, 2 bits)).asSInt.resize(32).asBits, B(0, 32 bits)) |
                Mux(id1_need_si16_pc, (id1_i16 ## B(0, 2 bits)).asSInt.resize(32).asBits, B(0, 32 bits)) |
                Mux(id1_need_si26_pc, (id1_i26 ## B(0, 2 bits)).asSInt.resize(32).asBits, B(0, 32 bits))
  val id1_src_reg_is_rd = id1_inst_beq |
                          id1_inst_bne |
                          id1_inst_blt |
                          id1_inst_bltu |
                          id1_inst_bge |
                          id1_inst_bgeu |
                          id1_store_op
  val id1_rkd_addr = Mux(id1_src_reg_is_rd, id1_rd, id1_rk)
  val id1_src1_is_pc  = id1_inst_jirl | id1_inst_bl | id1_inst_pcaddi | id1_inst_pcaddu12i
  val id1_src2_is_imm = id1_need_ui5 | id1_need_si12 | id1_need_ui12 | id1_need_si20 | id1_need_si20_pc
  val id1_src2_is_4   = id1_inst_jirl | id1_inst_bl
  val id1_mem_b_size = id1_inst_ld_b | id1_inst_ld_bu | id1_inst_st_b
  val id1_mem_h_size = id1_inst_ld_h | id1_inst_ld_hu | id1_inst_st_h
  val id1_mem_size = id1_mem_h_size ## id1_mem_b_size
  val id1_mem_sign_exted = id1_inst_ld_b | id1_inst_ld_h
  val id1_inst_ld_en = B(0, 3 bits) ## id1_inst_ld_w ## id1_inst_ld_hu ## id1_inst_ld_h ## id1_inst_ld_bu ## id1_inst_ld_b
  val id1_inst_st_en = B(0, 5 bits) ## id1_inst_st_w ## id1_inst_st_h ## id1_inst_st_b
  val id1_bru_op = id1_inst_b ## id1_inst_bl ## id1_inst_jirl ## id1_inst_bgeu ## id1_inst_bltu ##
                   id1_inst_bge ## id1_inst_blt ## id1_inst_bne ## id1_inst_beq

  val dst_is_r1 = inst_bl
  val dst_is_rj = inst_rdcntid_w
  val dest      = Mux(dst_is_r1, B(1, 5 bits), Mux(dst_is_rj, rj, rd))

  val inst_valid_cacop = inst_cacop &&
    (dest(2 downto 0).asUInt === 0 || dest(2 downto 0).asUInt === 1) &&
    (dest(4 downto 3).asUInt === 0 || dest(4 downto 3).asUInt === 1 || dest(4 downto 3).asUInt === 2)
  val inst_nop = inst_cacop &&
    ((dest(2 downto 0).asUInt =/= 0 && dest(2 downto 0).asUInt =/= 1) || (dest(4 downto 3).asUInt === 3))

  val alu_op = Bits(14 bits)
  alu_op(0) := inst_add_w |
               inst_addi_w |
               inst_ld_b |
               inst_ld_h |
               inst_ld_w |
               inst_st_b |
               inst_st_h |
               inst_st_w |
               inst_ld_bu |
               inst_ld_hu |
               inst_ll_w |
               inst_sc_w |
               inst_jirl |
               inst_bl |
               inst_pcaddi |
               inst_pcaddu12i |
               inst_valid_cacop |
               inst_preld
  alu_op(1)  := inst_sub_w
  alu_op(2)  := inst_slt | inst_slti
  alu_op(3)  := inst_sltu | inst_sltui
  alu_op(4)  := inst_and | inst_andi
  alu_op(5)  := inst_nor
  alu_op(6)  := inst_or | inst_ori
  alu_op(7)  := inst_xor | inst_xori
  alu_op(8)  := inst_sll_w | inst_slli_w
  alu_op(9)  := inst_srl_w | inst_srli_w
  alu_op(10) := inst_sra_w | inst_srai_w
  alu_op(11) := inst_lu12i_w
  alu_op(12) := inst_andn
  alu_op(13) := inst_orn

  val mul_div_op = Bits(4 bits)
  mul_div_op(0) := inst_mul_w
  mul_div_op(1) := inst_mulh_w | inst_mulh_wu
  mul_div_op(2) := inst_div_w | inst_div_wu
  mul_div_op(3) := inst_mod_w | inst_mod_wu

  val mul_div_sign = inst_mul_w | inst_mulh_w | inst_div_w | inst_mod_w

  val need_ui5  = inst_slli_w | inst_srli_w | inst_srai_w
  val need_si12 = inst_addi_w |
                  inst_ld_b |
                  inst_ld_h |
                  inst_ld_w |
                  inst_st_b |
                  inst_st_h |
                  inst_st_w |
                  inst_ld_bu |
                  inst_ld_hu |
                  inst_slti |
                  inst_sltui |
                  inst_valid_cacop |
                  inst_preld

  val need_ui12    = inst_andi | inst_ori | inst_xori
  val need_si14_pc = inst_ll_w | inst_sc_w
  val need_si16_pc = inst_jirl |
                     inst_beq |
                     inst_bne |
                     inst_blt |
                     inst_bge |
                     inst_bltu |
                     inst_bgeu

  val need_si20    = inst_lu12i_w | inst_pcaddu12i
  val need_si20_pc = inst_pcaddi
  val need_si26_pc = inst_b | inst_bl

  val id_imm = Mux(need_ui5,     B(0, 27 bits) ## rk,                                B(0, 32 bits)) |
               Mux(need_si12,    i12.asSInt.resize(32).asBits,                       B(0, 32 bits)) |
               Mux(need_ui12,    B(0, 20 bits) ## i12,                               B(0, 32 bits)) |
               Mux(need_si14_pc, (i14 ## B(0, 2 bits)).asSInt.resize(32).asBits,     B(0, 32 bits)) |
               Mux(need_si16_pc, (i16 ## B(0, 2 bits)).asSInt.resize(32).asBits,     B(0, 32 bits)) |
               Mux(need_si20,    i20 ## B(0, 12 bits),                               B(0, 32 bits)) |
               Mux(need_si20_pc, (i20 ## B(0, 2 bits)).asSInt.resize(32).asBits,     B(0, 32 bits)) |
               Mux(need_si26_pc, (i26 ## B(0, 2 bits)).asSInt.resize(32).asBits,     B(0, 32 bits))

  val src_reg_is_rd = inst_beq |
                      inst_bne |
                      inst_blt |
                      inst_bltu |
                      inst_bge |
                      inst_bgeu |
                      inst_st_b |
                      inst_st_h |
                      inst_st_w |
                      inst_sc_w |
                      inst_csrwr |
                      inst_csrxchg

  val src1_is_pc = inst_jirl | inst_bl | inst_pcaddi | inst_pcaddu12i

  val src2_is_imm = inst_slli_w |
                    inst_srli_w |
                    inst_srai_w |
                    inst_addi_w |
                    inst_slti |
                    inst_sltui |
                    inst_andi |
                    inst_ori |
                    inst_xori |
                    inst_pcaddi |
                    inst_pcaddu12i |
                    inst_ld_b |
                    inst_ld_h |
                    inst_ld_w |
                    inst_ld_bu |
                    inst_ld_hu |
                    inst_st_b |
                    inst_st_h |
                    inst_st_w |
                    inst_ll_w |
                    inst_sc_w |
                    inst_lu12i_w |
                    inst_valid_cacop |
                    inst_preld

  val src2_is_4 = inst_jirl | inst_bl

  val load_op        = inst_ld_b | inst_ld_h | inst_ld_w | inst_ld_bu | inst_ld_hu | inst_ll_w
  val mem_b_size     = inst_ld_b | inst_ld_bu | inst_st_b
  val mem_h_size     = inst_ld_h | inst_ld_hu | inst_st_h
  val mem_sign_exted = inst_ld_b | inst_ld_h
  val gr_we = !inst_st_b &
              !inst_st_h &
              !inst_st_w &
              !inst_beq &
              !inst_bne &
              !inst_blt &
              !inst_bge &
              !inst_bltu &
              !inst_bgeu &
              !inst_b &
              !inst_syscall &
              !inst_tlbsrch &
              !inst_tlbrd &
              !inst_tlbwr &
              !inst_tlbfill &
              !inst_invtlb &
              !inst_valid_cacop &
              !inst_preld &
              !inst_dbar &
              !inst_ibar &
              !inst_nop

  val store_op = inst_st_b | inst_st_h | inst_st_w | (inst_sc_w & io.input.id_llbit)

  // {rdcnt_en, rdcnt_result}
  val rdcnt_cat = Mux(inst_rdcntvl_w, True ## io.input.timer_64(31 downto 0),  B(0, 33 bits)) |
                  Mux(inst_rdcntvh_w, True ## io.input.timer_64(63 downto 32), B(0, 33 bits)) |
                  Mux(inst_rdcntid_w, True ## io.input.csr_tid,                B(0, 33 bits))
  val rdcnt_en     = rdcnt_cat(32)
  val rdcnt_result = rdcnt_cat(31 downto 0)

  val csr_data = Mux(rdcnt_en, rdcnt_result,
                 Mux(inst_sc_w, B(0, 31 bits) ## io.input.id_llbit,
                   Mux(inst_cpucfg, io.input.cpucfg_data, io.input.rd_csr_data)))

  val res_from_csr = inst_csrrd | inst_csrwr | inst_csrxchg | inst_rdcntid_w | inst_rdcntvh_w | inst_rdcntvl_w | inst_sc_w | inst_cpucfg
  val csr_we       = inst_csrwr | inst_csrxchg
  val csr_mask     = inst_csrxchg

  val mem_size = mem_h_size ## mem_b_size

  val inst_need_rj = inst_add_w |
                     inst_sub_w |
                     inst_addi_w |
                     inst_slt |
                     inst_sltu |
                     inst_slti |
                     inst_sltui |
                     inst_and |
                     inst_or |
                     inst_nor |
                     inst_xor |
                     inst_andi |
                     inst_ori |
                     inst_xori |
                     inst_mul_w |
                     inst_mulh_w |
                     inst_mulh_wu |
                     inst_div_w |
                     inst_div_wu |
                     inst_mod_w |
                     inst_mod_wu |
                     inst_sll_w |
                     inst_srl_w |
                     inst_sra_w |
                     inst_slli_w |
                     inst_srli_w |
                     inst_srai_w |
                     inst_beq |
                     inst_bne |
                     inst_blt |
                     inst_bltu |
                     inst_bge |
                     inst_bgeu |
                     inst_jirl |
                     inst_ld_b |
                     inst_ld_bu |
                     inst_ld_h |
                     inst_ld_hu |
                     inst_ld_w |
                     inst_st_b |
                     inst_st_h |
                     inst_st_w |
                     inst_preld |
                     inst_ll_w |
                     inst_sc_w |
                     inst_csrxchg |
                     inst_cpucfg |
                     inst_valid_cacop |
                     inst_invtlb

  val inst_need_rkd = inst_add_w |
                      inst_sub_w |
                      inst_slt |
                      inst_sltu |
                      inst_and |
                      inst_or |
                      inst_nor |
                      inst_xor |
                      inst_mul_w |
                      inst_mulh_w |
                      inst_mulh_wu |
                      inst_div_w |
                      inst_div_wu |
                      inst_mod_w |
                      inst_mod_wu |
                      inst_sll_w |
                      inst_srl_w |
                      inst_sra_w |
                      inst_beq |
                      inst_bne |
                      inst_blt |
                      inst_bltu |
                      inst_bge |
                      inst_bgeu |
                      inst_st_b |
                      inst_st_h |
                      inst_st_w |
                      inst_sc_w |
                      inst_csrwr |
                      inst_csrxchg |
                      inst_invtlb

  val rf_raddr1 = Mux(io.input.infor_flag, io.input.reg_num, rj)
  val rf_raddr2 = Mux(src_reg_is_rd, rd, rk)

  val u_regfile = RegFile()
  u_regfile.io.input.raddr1 := rf_raddr1
  val rf_rdata1 = u_regfile.io.output.rdata1
  u_regfile.io.input.raddr2 := rf_raddr2
  val rf_rdata2 = u_regfile.io.output.rdata2
  u_regfile.io.input.raddr3 := id1_rj
  val rf_rdata3 = u_regfile.io.output.rdata3
  u_regfile.io.input.raddr4 := Mux(id1_src_reg_is_rd, id1_rd, id1_rk)
  val rf_rdata4 = u_regfile.io.output.rdata4
  u_regfile.io.input.we    := rf_we
  u_regfile.io.input.waddr := rf_waddr
  u_regfile.io.input.wdata := rf_wdata
  u_regfile.io.input.we2    := rf_we2
  u_regfile.io.input.waddr2 := rf_waddr2
  u_regfile.io.input.wdata2 := rf_wdata2
  u_regfile.io.input.we3    := rf_we3
  u_regfile.io.input.waddr3 := rf_waddr3
  u_regfile.io.input.wdata3 := rf_wdata3
  u_regfile.io.input.we4    := rf_we4
  u_regfile.io.input.waddr4 := rf_waddr4
  u_regfile.io.input.wdata4 := rf_wdata4
  io.output.rf_to_diff := u_regfile.io.output.rf_o

  // Group B owns only instruction positions 3 and 4. A replicated register
  // array supplies four extra read ports while all architectural writes are
  // broadcast to keep both copies coherent.
  val groupBDecoder2 = GroupBDecoder()
  val groupBDecoder3 = GroupBDecoder()
  val groupBRegfile = RegFile()
  groupBRegfile.io.input.raddr1 := groupBDecoder2.io.output.rjAddr
  groupBRegfile.io.input.raddr2 := groupBDecoder2.io.output.rkdAddr
  groupBRegfile.io.input.raddr3 := groupBDecoder3.io.output.rjAddr
  groupBRegfile.io.input.raddr4 := groupBDecoder3.io.output.rkdAddr
  groupBRegfile.io.input.we := rf_we
  groupBRegfile.io.input.waddr := rf_waddr
  groupBRegfile.io.input.wdata := rf_wdata
  groupBRegfile.io.input.we2 := rf_we2
  groupBRegfile.io.input.waddr2 := rf_waddr2
  groupBRegfile.io.input.wdata2 := rf_wdata2
  groupBRegfile.io.input.we3 := rf_we3
  groupBRegfile.io.input.waddr3 := rf_waddr3
  groupBRegfile.io.input.wdata3 := rf_wdata3
  groupBRegfile.io.input.we4 := rf_we4
  groupBRegfile.io.input.waddr4 := rf_waddr4
  groupBRegfile.io.input.wdata4 := rf_wdata4
  val groupB2RjValue = Bits(32 bits)
  val groupB2RkdValue = Bits(32 bits)
  val groupB3RjValue = Bits(32 bits)
  val groupB3RkdValue = Bits(32 bits)
  groupBDecoder2.io.input.valid := id_slot2_valid
  groupBDecoder2.io.input.inst := id2_inst
  groupBDecoder2.io.input.pc := id2_pc
  groupBDecoder2.io.input.rjValue := groupB2RjValue
  groupBDecoder2.io.input.rkdValue := groupB2RkdValue
  groupBDecoder3.io.input.valid := id_slot3_valid
  groupBDecoder3.io.input.inst := id3_inst
  groupBDecoder3.io.input.pc := id3_pc
  groupBDecoder3.io.input.rjValue := groupB3RjValue
  groupBDecoder3.io.input.rkdValue := groupB3RkdValue

  val exe_dep_need_stall = io.input.exe_to_id_forward_bus(38)
  val exe_forward_enable = io.input.exe_to_id_forward_bus(37)
  val exe_forward_reg    = io.input.exe_to_id_forward_bus(36 downto 32)
  val exe_forward_data   = io.input.exe_to_id_forward_bus(31 downto 0)

  val mem_dep_need_stall = io.input.mem_to_id_forward_bus(38)
  val mem_forward_enable = io.input.mem_to_id_forward_bus(37)
  val mem_forward_reg    = io.input.mem_to_id_forward_bus(36 downto 32)
  val mem_forward_data   = io.input.mem_to_id_forward_bus(31 downto 0)

  val exe1_dep_need_stall = io.input.exe_slot1_to_id_forward_bus(38)
  val exe1_forward_enable = io.input.exe_slot1_to_id_forward_bus(37)
  val exe1_forward_reg    = io.input.exe_slot1_to_id_forward_bus(36 downto 32)
  val exe1_forward_data   = io.input.exe_slot1_to_id_forward_bus(31 downto 0)

  val mem1_dep_need_stall = io.input.mem_slot1_to_id_forward_bus(38)
  val mem1_forward_enable = io.input.mem_slot1_to_id_forward_bus(37)
  val mem1_forward_reg    = io.input.mem_slot1_to_id_forward_bus(36 downto 32)
  val mem1_forward_data   = io.input.mem_slot1_to_id_forward_bus(31 downto 0)

  val mem2_dep_need_stall = io.input.mem2_to_id_forward_bus(38)
  val mem2_forward_enable = io.input.mem2_to_id_forward_bus(37)
  val mem2_forward_reg    = io.input.mem2_to_id_forward_bus(36 downto 32)
  val mem2_forward_data   = io.input.mem2_to_id_forward_bus(31 downto 0)

  val mem2_slot1_dep_need_stall = io.input.mem2_slot1_to_id_forward_bus(38)
  val mem2_slot1_forward_enable = io.input.mem2_slot1_to_id_forward_bus(37)
  val mem2_slot1_forward_reg    = io.input.mem2_slot1_to_id_forward_bus(36 downto 32)
  val mem2_slot1_forward_data   = io.input.mem2_slot1_to_id_forward_bus(31 downto 0)

  val exe2_dep_need_stall = io.input.exe_slot2_to_id_forward_bus(38)
  val exe2_forward_enable = io.input.exe_slot2_to_id_forward_bus(37)
  val exe2_forward_reg    = io.input.exe_slot2_to_id_forward_bus(36 downto 32)
  val exe2_forward_data   = io.input.exe_slot2_to_id_forward_bus(31 downto 0)

  private def pipelineForward(addr: Bits, need: Bool, raw: Bits): Bits = {
    val buses = Seq(
      io.input.exe_to_id_forward_bus,
      io.input.exe_slot1_to_id_forward_bus,
      io.input.exe_slot2_to_id_forward_bus,
      io.input.exe_group_b2_to_id_forward_bus,
      io.input.exe_group_b3_to_id_forward_bus,
      io.input.mem_to_id_forward_bus,
      io.input.mem_slot1_to_id_forward_bus,
      io.input.mem_group_b2_to_id_forward_bus,
      io.input.mem_group_b3_to_id_forward_bus,
      io.input.mem2_to_id_forward_bus,
      io.input.mem2_slot1_to_id_forward_bus,
      io.input.mem2_group_b2_to_id_forward_bus,
      io.input.mem2_group_b3_to_id_forward_bus)
    buses.foldRight(False ## raw) { (bus, next) =>
      Mux(need && bus(37) && (addr === bus(36 downto 32)),
        bus(38) ## bus(31 downto 0), next)
    }
  }

  val groupB2RjForward = pipelineForward(groupBDecoder2.io.output.rjAddr,
    groupBDecoder2.io.output.needRj, groupBRegfile.io.output.rdata1)
  val groupB2RkdForward = pipelineForward(groupBDecoder2.io.output.rkdAddr,
    groupBDecoder2.io.output.needRkd, groupBRegfile.io.output.rdata2)
  val groupB3RjForward = pipelineForward(groupBDecoder3.io.output.rjAddr,
    groupBDecoder3.io.output.needRj, groupBRegfile.io.output.rdata3)
  val groupB3RkdForward = pipelineForward(groupBDecoder3.io.output.rkdAddr,
    groupBDecoder3.io.output.needRkd, groupBRegfile.io.output.rdata4)
  groupB2RjValue := groupB2RjForward(31 downto 0)
  groupB2RkdValue := groupB2RkdForward(31 downto 0)
  groupB3RjValue := groupB3RjForward(31 downto 0)
  groupB3RkdValue := groupB3RkdForward(31 downto 0)
  val groupB2ForwardStall = groupB2RjForward(32) || groupB2RkdForward(32)
  val groupB3ForwardStall = groupB3RjForward(32) || groupB3RkdForward(32)

  // Queue entries behind the EXE head have not produced forwarding data yet.
  // Track all four destinations in each queued group and hold only instructions
  // that actually read one of those registers.
  val queuedDs0RawHazards = (0 until (CpuDefs.ID_TO_EXE_DEPTH - 1) *
    CpuDefs.ISSUE_LANES).map { record =>
    val base = record * 6
    val writeValid = io.input.id_to_exe_pending_writes(base + 5)
    val writeReg = io.input.id_to_exe_pending_writes(base + 4 downto base)
    writeValid &&
      ((inst_need_rj && (rf_raddr1 === writeReg)) ||
       (inst_need_rkd && (rf_raddr2 === writeReg)))
  }
  val queuedDs1RawHazards = (0 until (CpuDefs.ID_TO_EXE_DEPTH - 1) *
    CpuDefs.ISSUE_LANES).map { record =>
    val base = record * 6
    val writeValid = io.input.id_to_exe_pending_writes(base + 5)
    val writeReg = io.input.id_to_exe_pending_writes(base + 4 downto base)
    writeValid &&
      ((id1_need_rj && (id1_rj === writeReg)) ||
       (id1_need_rkd && (id1_rkd_addr === writeReg)))
  }
  val queued_ds0_raw_stall = queuedDs0RawHazards.reduce(_ || _)
  val queued_ds1_raw_stall = queuedDs1RawHazards.reduce(_ || _)
  def queuedGroupBRawStall(decoder: GroupBDecoder): Bool =
    (0 until (CpuDefs.ID_TO_EXE_DEPTH - 1) * CpuDefs.ISSUE_LANES).map { record =>
      val base = record * 6
      val writeValid = io.input.id_to_exe_pending_writes(base + 5)
      val writeReg = io.input.id_to_exe_pending_writes(base + 4 downto base)
      writeValid &&
        ((decoder.io.output.needRj && (decoder.io.output.rjAddr === writeReg)) ||
          (decoder.io.output.needRkd && (decoder.io.output.rkdAddr === writeReg)))
    }.reduce(_ || _)
  val queuedGroupB2RawStall = queuedGroupBRawStall(groupBDecoder2)
  val queuedGroupB3RawStall = queuedGroupBRawStall(groupBDecoder3)

  val br_need_reg_data = inst_beq ||
                         inst_bne ||
                         inst_blt ||
                         inst_bge ||
                         inst_bltu ||
                         inst_bgeu ||
                         inst_jirl

  // Forwarding result: {stall, value}.
  val rf1_exe_hit = (rf_raddr1 === exe_forward_reg) && exe_forward_enable && inst_need_rj
  val rf1_exe1_hit = (rf_raddr1 === exe1_forward_reg) && exe1_forward_enable && inst_need_rj
  val rf1_exe2_hit = (rf_raddr1 === exe2_forward_reg) && exe2_forward_enable && inst_need_rj
  val rf1_mem_hit = (rf_raddr1 === mem_forward_reg) && mem_forward_enable && inst_need_rj
  val rf1_mem1_hit = (rf_raddr1 === mem1_forward_reg) && mem1_forward_enable && inst_need_rj
  val rf1_mem2_hit = (rf_raddr1 === mem2_forward_reg) && mem2_forward_enable && inst_need_rj
  val rf1_mem2_slot1_hit = (rf_raddr1 === mem2_slot1_forward_reg) &&
    mem2_slot1_forward_enable && inst_need_rj

  val rf1_forward_cat = pipelineForward(rf_raddr1, inst_need_rj, rf_rdata1)
  val rf1_forward_stall = rf1_forward_cat(32)
  val rj_value          = rf1_forward_cat(31 downto 0)

  // Do not put live MEM1 forwarding data on the CPUCFG address cone. If MEM1 is
  // the newest producer, hold ID for one cycle and consume its registered MEM2
  // forwarding result on the following cycle.
  val cpucfg_mem_forward_hazard = inst_cpucfg &&
    !rf1_exe_hit && !rf1_exe1_hit && !rf1_exe2_hit &&
    (rf1_mem_hit || rf1_mem1_hit)
  val cpucfgGroupBForwardHazard = inst_cpucfg && Seq(
    io.input.exe_group_b2_to_id_forward_bus,
    io.input.exe_group_b3_to_id_forward_bus,
    io.input.mem_group_b2_to_id_forward_bus,
    io.input.mem_group_b3_to_id_forward_bus,
    io.input.mem2_group_b2_to_id_forward_bus,
    io.input.mem2_group_b3_to_id_forward_bus).map { bus =>
      bus(37) && (rf_raddr1 === bus(36 downto 32))
    }.reduce(_ || _)
  val cpucfg_rj_value =
    Mux(rf1_exe_hit, exe_forward_data,
    Mux(rf1_exe1_hit, exe1_forward_data,
    Mux(rf1_exe2_hit, exe2_forward_data,
    Mux(rf1_mem2_hit, mem2_forward_data,
    Mux(rf1_mem2_slot1_hit, mem2_slot1_forward_data,
        rf_rdata1)))))

  val rf2_forward_cat = pipelineForward(rf_raddr2, inst_need_rkd, rf_rdata2)
  val rf2_forward_stall = rf2_forward_cat(32)
  val rkd_value         = rf2_forward_cat(31 downto 0)

  val rf3_forward_cat = pipelineForward(id1_rj, id1_need_rj, rf_rdata3)
  val rf3_forward_stall = rf3_forward_cat(32)
  val id1_rj_value      = rf3_forward_cat(31 downto 0)

  val rf4_forward_cat = pipelineForward(id1_rkd_addr, id1_need_rkd, rf_rdata4)
  val rf4_forward_stall = rf4_forward_cat(32)
  val id1_rk_value      = rf4_forward_cat(31 downto 0)

  val br_inst = br_need_reg_data || inst_bl || inst_b

  val bru_op = inst_b ## inst_bl ## inst_jirl ## inst_bgeu ## inst_bltu ##
               inst_bge ## inst_blt ## inst_bne ## inst_beq

  val excp     = Bool()
  val excp_ine = Bool()
  val excp_ipe = Bool()
  // Exceptions detected by an earlier pipeline stage take priority over
  // decode exceptions, while interrupts take priority over both.  Besides
  // implementing the architectural priority, this keeps excp_num one-hot for
  // synthetic fetch-exception instructions whose placeholder opcode is zero.
  val fetchExcp = id_excp && !io.input.has_int
  val decodeExcpAllowed = !id_excp && !io.input.has_int
  val selectedIpe = excp_ipe && decodeExcpAllowed
  val selectedIne = excp_ine && decodeExcpAllowed
  val selectedBreak = inst_break && decodeExcpAllowed
  val selectedSyscall = inst_syscall && decodeExcpAllowed
  val fetchExcpNum = Mux(fetchExcp, id_excp_num, B(0, 4 bits))
  excp := io.input.has_int | fetchExcp | selectedIpe | selectedIne |
    selectedBreak | selectedSyscall
  val excp_num = selectedIpe ## selectedIne ## selectedBreak ##
    selectedSyscall ## fetchExcpNum ## io.input.has_int

  io.output.rd_csr_addr := csr_idx
  // Csr compares against unbiased CPUCFG indices, avoiding an address adder.
  io.output.cpucfg_addr := cpucfg_rj_value(13 downto 0)

  // when cache operate icache, will refetch inst after this inst.
  val refetch = (inst_tlbwr || inst_tlbfill || inst_tlbrd || inst_invtlb || inst_ibar) && id_valid // this inst will change addr trans

  val tlb_inst_stall = io.input.exe_tlb_inst_stall || io.input.mem_tlb_inst_stall || io.input.wb_tlb_inst_stall

  val inst_valid = inst_add_w |
                   inst_sub_w |
                   inst_slt |
                   inst_sltu |
                   inst_nor |
                   inst_and |
                   inst_or |
                   inst_xor |
                   inst_sll_w |
                   inst_srl_w |
                   inst_sra_w |
                   inst_mul_w |
                   inst_mulh_w |
                   inst_mulh_wu |
                   inst_div_w |
                   inst_mod_w |
                   inst_div_wu |
                   inst_mod_wu |
                   inst_break |
                   inst_syscall |
                   inst_slli_w |
                   inst_srli_w |
                   inst_srai_w |
                   inst_idle |
                   inst_slti |
                   inst_sltui |
                   inst_addi_w |
                   inst_andi |
                   inst_ori |
                   inst_xori |
                   inst_ld_b |
                   inst_ld_h |
                   inst_ld_w |
                   inst_st_b |
                   inst_st_h |
                   inst_st_w |
                   inst_ld_bu |
                   inst_ld_hu |
                   inst_ll_w |
                   inst_sc_w |
                   inst_jirl |
                   inst_b |
                   inst_bl |
                   inst_beq |
                   inst_bne |
                   inst_blt |
                   inst_bge |
                   inst_bltu |
                   inst_bgeu |
                   inst_lu12i_w |
                   inst_pcaddi |
                   inst_pcaddu12i |
                   inst_csrrd |
                   inst_csrwr |
                   inst_csrxchg |
                   inst_rdcntid_w |
                   inst_rdcntvh_w |
                   inst_rdcntvl_w |
                   inst_ertn |
                   inst_valid_cacop |
                   inst_preld |
                   inst_dbar |
                   inst_ibar |
                   inst_tlbsrch |
                   inst_tlbrd |
                   inst_tlbwr |
                   inst_tlbfill |
                   inst_nop |
                   inst_cpucfg |
                   (inst_invtlb && (rd.asUInt === 0 ||
                                    rd.asUInt === 1 ||
                                    rd.asUInt === 2 ||
                                    rd.asUInt === 3 ||
                                    rd.asUInt === 4 ||
                                    rd.asUInt === 5 ||
                                    rd.asUInt === 6)) // invtlb valid op

  excp_ine := !inst_valid

  val kernel_inst = inst_csrrd |
                    inst_csrwr |
                    inst_csrxchg |
                    (inst_valid_cacop & (rd(4 downto 3) =/= B"2'b10")) |
                    inst_tlbsrch |
                    inst_tlbrd |
                    inst_tlbwr |
                    inst_tlbfill |
                    inst_invtlb |
                    inst_ertn |
                    inst_idle

  excp_ipe := kernel_inst && (io.input.csr_plv === B"2'b11")

  // ibar dbar
  val pipeline_no_empty = io.input.exe_to_id_valid || io.input.mem_to_id_valid || io.input.wb_to_id_valid || !io.input.write_buffer_empty || !io.input.dcache_empty
  val dbar_stall = inst_dbar && pipeline_no_empty
  val ibar_stall = inst_ibar && pipeline_no_empty

  // Pipeline hazards for the queue head. Hazards on the second queued
  // instruction only suppress dual issue; they must not block issuing head0.
  val slot2_pending_stall = exe2_dep_need_stall && exe2_forward_enable
  val slot2_ds0_div_busy_stall = inst_valid && mul_div_op(3 downto 2).orR && io.input.exe_slot2_busy
  val slot2_ds0_waw_stall = slot2_pending_stall && gr_we && (dest =/= B(0, 5 bits)) && (dest === exe2_forward_reg)

  val simple_alu = inst_add_w |
                   inst_sub_w |
                   inst_slt |
                   inst_sltu |
                   inst_nor |
                   inst_and |
                   inst_or |
                   inst_xor |
                   inst_orn |
                   inst_andn |
                   inst_sll_w |
                   inst_srl_w |
                   inst_sra_w |
                   inst_slli_w |
                   inst_srli_w |
                   inst_srai_w |
                   inst_slti |
                   inst_sltui |
                   inst_addi_w |
                   inst_andi |
                   inst_ori |
                   inst_xori |
                   inst_lu12i_w |
                   inst_pcaddi |
                   inst_pcaddu12i
  val ds0_single_issue = excp |
                         res_from_csr |
                         csr_we |
                         inst_ertn |
                         inst_idle |
                         inst_valid_cacop |
                         inst_preld |
                         inst_dbar |
                         inst_ibar |
                         inst_tlbsrch |
                         inst_tlbrd |
                         inst_tlbwr |
                         inst_tlbfill |
                         inst_invtlb
  val ds0_issueable = inst_valid && !ds0_single_issue
  val ds1_issueable = id1_simple_alu || id1_mul || id1_div || id1_br_inst || id1_mem_op
  val ds0_div_blocked = io.input.exe_slot2_busy && mul_div_op(3 downto 2).orR
  val ds1_div_blocked = io.input.exe_slot2_busy && id1_mul_op(3 downto 2).orR
  val id1_dep_on_ds0 = id_valid &&
                       gr_we &&
                       (dest =/= B(0, 5 bits)) &&
                       ((id1_need_rj && (id1_rj === dest)) || (id1_need_rkd && (id1_rkd_addr === dest)))
  val id1_waw_with_ds0 = gr_we && id1_gr_we &&
                         (dest =/= B(0, 5 bits)) &&
                         (id1_dest =/= B(0, 5 bits)) &&
                         (dest === id1_dest)

  val ds0_natural_slot = Bits(CpuDefs.ISSUE_SLOT_WD bits)
  ds0_natural_slot := B(CpuDefs.ISSUE_SLOT0, CpuDefs.ISSUE_SLOT_WD bits)
  when(br_inst) {
    ds0_natural_slot := B(CpuDefs.ISSUE_SLOT3, CpuDefs.ISSUE_SLOT_WD bits)
  } elsewhen (mul_div_op(2) || mul_div_op(3)) {
    ds0_natural_slot := B(CpuDefs.ISSUE_SLOT2, CpuDefs.ISSUE_SLOT_WD bits)
  } elsewhen (mul_div_op(0) || mul_div_op(1)) {
    ds0_natural_slot := B(CpuDefs.ISSUE_SLOT1, CpuDefs.ISSUE_SLOT_WD bits)
  }

  val ds1_natural_slot = Bits(CpuDefs.ISSUE_SLOT_WD bits)
  ds1_natural_slot := B(CpuDefs.ISSUE_SLOT1, CpuDefs.ISSUE_SLOT_WD bits)
  when(id1_br_inst) {
    ds1_natural_slot := B(CpuDefs.ISSUE_SLOT3, CpuDefs.ISSUE_SLOT_WD bits)
  } elsewhen (id1_div) {
    ds1_natural_slot := B(CpuDefs.ISSUE_SLOT2, CpuDefs.ISSUE_SLOT_WD bits)
  } elsewhen (id1_mem_op) {
    ds1_natural_slot := B(CpuDefs.ISSUE_SLOT0, CpuDefs.ISSUE_SLOT_WD bits)
  }

  val move_ds0_alu_to_slot1 = simple_alu && id1_mem_op
  val move_ds1_alu_to_slot0 = (mul_div_op(0) || mul_div_op(1)) && id1_simple_alu
  val lane0_issue_slot = Mux(move_ds0_alu_to_slot1,
    B(CpuDefs.ISSUE_SLOT1, CpuDefs.ISSUE_SLOT_WD bits), ds0_natural_slot)
  val lane1_issue_slot = Mux(move_ds1_alu_to_slot0,
    B(CpuDefs.ISSUE_SLOT0, CpuDefs.ISSUE_SLOT_WD bits), ds1_natural_slot)
  val assigned_slots_different = lane0_issue_slot =/= lane1_issue_slot
  val dual_memory_slots_available = (load_op || store_op) && id1_mem_op
  val mem_then_branch = (load_op || store_op) && id1_br_inst
  val sequentialPair = id_slot1_valid &&
                       (id1_pc === (id_pc.asUInt + U(4, 32 bits)).asBits)
  val slot2_ds1_waw_stall = slot2_pending_stall && id1_gr_we &&
                            (id1_dest =/= B(0, 5 bits)) &&
                            (id1_dest === exe2_forward_reg)
  val dualIssueCandidate = sequentialPair &&
                           !id1_excp &&
                           !id1_dep_on_ds0 &&
                           !id1_waw_with_ds0 &&
                           ds0_issueable && ds1_issueable &&
                           !ds0_div_blocked && !ds1_div_blocked &&
                             !rf3_forward_stall && !rf4_forward_stall &&
                             !queued_ds1_raw_stall &&
                             !slot2_ds1_waw_stall &&
                           (assigned_slots_different || dual_memory_slots_available) &&
                           !mem_then_branch

  val legacyPayloadReady = !(rf2_forward_stall || rf1_forward_stall ||
                        queued_ds0_raw_stall ||
                        cpucfg_mem_forward_hazard || cpucfgGroupBForwardHazard ||
                        slot2_ds0_div_busy_stall || slot2_ds0_waw_stall ||
                        tlb_inst_stall || ibar_stall || dbar_stall) || excp
  val id_payload_ready = legacyPayloadReady
  // Branch flush is consumed by the ID -> EXE elastic buffer as a kill. Do
  // not feed it back into valid here: that creates a long EXE -> ID -> EXE
  // combinational path and the queue drops the younger instruction at the
  // clock edge instead.
  val id_to_exe_valid = id_valid && id_payload_ready
  val id_to_exe_fire = id_to_exe_valid && io.input.id_to_exe_ready
  def groupBReads(decoder: GroupBDecoder, register: Bits): Bool =
    (decoder.io.output.needRj && (decoder.io.output.rjAddr === register)) ||
      (decoder.io.output.needRkd && (decoder.io.output.rkdAddr === register))
  val lane0Writes = gr_we && (dest =/= B(0, 5 bits))
  val lane1Writes = dualIssueCandidate && id1_gr_we && (id1_dest =/= B(0, 5 bits))
  val lane2Writes = groupBDecoder2.io.output.lane.grWe &&
    (groupBDecoder2.io.output.lane.dest =/= B(0, 5 bits))
  val lane2EarlierHazard = (lane0Writes && (groupBReads(groupBDecoder2, dest) ||
    (groupBDecoder2.io.output.lane.grWe && groupBDecoder2.io.output.lane.dest === dest))) ||
    (lane1Writes && (groupBReads(groupBDecoder2, id1_dest) ||
      (groupBDecoder2.io.output.lane.grWe && groupBDecoder2.io.output.lane.dest === id1_dest)))
  val lane3EarlierHazard = (lane0Writes && (groupBReads(groupBDecoder3, dest) ||
    (groupBDecoder3.io.output.lane.grWe && groupBDecoder3.io.output.lane.dest === dest))) ||
    (lane1Writes && (groupBReads(groupBDecoder3, id1_dest) ||
      (groupBDecoder3.io.output.lane.grWe && groupBDecoder3.io.output.lane.dest === id1_dest))) ||
    (lane2Writes && (groupBReads(groupBDecoder3, groupBDecoder2.io.output.lane.dest) ||
      (groupBDecoder3.io.output.lane.grWe &&
        groupBDecoder3.io.output.lane.dest === groupBDecoder2.io.output.lane.dest)))

  val scheduler4 = IssueScheduler4()
  scheduler4.io.input.candidateValid(0) := id_to_exe_valid
  scheduler4.io.input.candidateValid(1) := id_to_exe_valid && dualIssueCandidate
  scheduler4.io.input.candidateValid(2) := id_to_exe_valid && id_slot2_valid &&
    groupBDecoder2.io.output.supported &&
    !groupB2ForwardStall && !queuedGroupB2RawStall && !lane2EarlierHazard
  scheduler4.io.input.candidateValid(3) := id_to_exe_valid && id_slot3_valid &&
    groupBDecoder3.io.output.supported &&
    !groupB2ForwardStall && !groupB3ForwardStall &&
    !queuedGroupB2RawStall && !queuedGroupB3RawStall &&
    !lane2EarlierHazard && !lane3EarlierHazard
  scheduler4.io.input.capability(0) := Tools.decode(lane0_issue_slot).resize(8)
  // lane1 normally uses Group A. A memory lane may fall back to either Group
  // B AGU so a lane0/lane1 memory pair can remain in one packet.
  scheduler4.io.input.capability(1) := Mux(id1_mem_op,
    B(0x91, 8 bits), Tools.decode(lane1_issue_slot).resize(8))
  scheduler4.io.input.capability(2) := groupBDecoder2.io.output.lane.capability
  scheduler4.io.input.capability(3) := groupBDecoder3.io.output.lane.capability
  scheduler4.io.input.memory(0) := load_op || store_op
  scheduler4.io.input.memory(1) := id1_mem_op
  scheduler4.io.input.memory(2) := groupBDecoder2.io.output.lane.load ||
    groupBDecoder2.io.output.lane.store
  scheduler4.io.input.memory(3) := groupBDecoder3.io.output.lane.load ||
    groupBDecoder3.io.output.lane.store
  scheduler4.io.input.serializing := B(0, 4 bits)
  scheduler4.io.input.serializing(0) := ds0_single_issue
  scheduler4.io.input.branch := B(0, 4 bits)
  scheduler4.io.input.branch(0) := br_inst
  scheduler4.io.input.branch(1) := id1_br_inst
  scheduler4.io.input.prefixStop := B(0, 4 bits)
  // Preserve the legacy Group A behavior: a lane0 branch may carry its
  // sequential lane1 successor and EXE cancels lane1 if the prediction was
  // wrong. Stop after lane1 in either branch position so Group B never crosses
  // an unresolved control-flow instruction.
  scheduler4.io.input.prefixStop(1) := br_inst || id1_br_inst
  scheduler4.io.input.slotReady := B(0xff, 8 bits)
  scheduler4.io.input.groupAEnable := True
  scheduler4.io.input.groupBEnable := True
  val id_slot1_issue_valid = scheduler4.io.output.validMask(1)
  val issueCount = UInt(3 bits)
  issueCount := U(1, 3 bits)
  when(scheduler4.io.output.validMask(3)) {
    issueCount := U(4, 3 bits)
  } elsewhen(scheduler4.io.output.validMask(2)) {
    issueCount := U(3, 3 bits)
  } elsewhen(scheduler4.io.output.validMask(1)) {
    issueCount := U(2, 3 bits)
  }

  io.output.if_to_id_ready  := if_to_id_reg.io.output.if_to_id_ready

  private def driveIssuePacket(): Unit = {
  io.output.packet.validMask := scheduler4.io.output.validMask
  io.output.packet.memMask := scheduler4.io.output.memMask
  io.output.packet.memTxnId := B(0, 2 bits)
  io.output.packet.memValid := scheduler4.io.output.memValid
  io.output.packet.memLane := scheduler4.io.output.memLane
  io.output.packet.branchLaneValid := scheduler4.io.output.branchLaneValid
  io.output.packet.branchLane := scheduler4.io.output.branchLane
  io.output.packet.lanes(0).valid := scheduler4.io.output.validMask(0)
  io.output.packet.lanes(0).pc := id_pc
  io.output.packet.lanes(0).inst := id_inst
  io.output.packet.lanes(0).exception := id_excp
  io.output.packet.lanes(0).exceptionNum := id_excp_num.resize(16)
  io.output.packet.lanes(0).capability := Tools.decode(lane0_issue_slot).resize(8)
  io.output.packet.lanes(0).issueSlot := scheduler4.io.output.issueSlot(0)
  io.output.packet.lanes(0).issueSlotValid := scheduler4.io.output.validMask(0)
  io.output.packet.lanes(0).aluOp := alu_op
  io.output.packet.lanes(0).src1 := Mux(src1_is_pc, id_pc, rj_value)
  io.output.packet.lanes(0).src2 := Mux(src2_is_imm, id_imm,
    Mux(src2_is_4, B(4, 32 bits), rkd_value))
  io.output.packet.lanes(0).rjValue := rj_value
  io.output.packet.lanes(0).rkdValue := rkd_value
  io.output.packet.lanes(0).mulOp := mul_div_op
  io.output.packet.lanes(0).mulSign := mul_div_sign
  io.output.packet.lanes(0).grWe := gr_we
  io.output.packet.lanes(0).dest := dest
  io.output.packet.lanes(0).result := B(0, 32 bits)
  io.output.packet.lanes(0).mulResult := B(0, 64 bits)
  io.output.packet.lanes(0).load := load_op
  io.output.packet.lanes(0).store := store_op
  io.output.packet.lanes(0).memSize := mem_size
  io.output.packet.lanes(0).memSignExtended := mem_sign_exted
  io.output.packet.lanes(0).instLdEn := B(0, 3 bits) ## inst_ld_w ## inst_ld_hu ##
    inst_ld_h ## inst_ld_bu ## inst_ld_b
  io.output.packet.lanes(0).instStEn := B(0, 5 bits) ## inst_st_w ## inst_st_h ## inst_st_b
  io.output.packet.lanes(0).memAddr := (io.output.packet.lanes(0).src1.asUInt +
    io.output.packet.lanes(0).src2.asUInt).asBits
  io.output.packet.lanes(0).memData := rkd_value
  io.output.packet.lanes(0).memPaddr := B(0, 32 bits)
  io.output.packet.lanes(1).valid := scheduler4.io.output.validMask(1)
  io.output.packet.lanes(1).pc := id1_pc
  io.output.packet.lanes(1).inst := id1_inst
  io.output.packet.lanes(1).exception := id1_excp
  io.output.packet.lanes(1).exceptionNum := B(0, 16 bits)
  io.output.packet.lanes(1).capability := Mux(id1_mem_op,
    B(0x91, 8 bits), Tools.decode(lane1_issue_slot).resize(8))
  io.output.packet.lanes(1).issueSlot := scheduler4.io.output.issueSlot(1)
  io.output.packet.lanes(1).issueSlotValid := scheduler4.io.output.validMask(1)
  io.output.packet.lanes(1).aluOp := id1_alu_op
  io.output.packet.lanes(1).src1 := Mux(id1_src1_is_pc, id1_pc, id1_rj_value)
  io.output.packet.lanes(1).src2 := Mux(id1_src2_is_imm, id1_imm,
    Mux(id1_src2_is_4, B(4, 32 bits), id1_rk_value))
  io.output.packet.lanes(1).rjValue := id1_rj_value
  io.output.packet.lanes(1).rkdValue := id1_rk_value
  io.output.packet.lanes(1).mulOp := id1_mul_op
  io.output.packet.lanes(1).mulSign := id1_mul_sign
  io.output.packet.lanes(1).grWe := id1_gr_we
  io.output.packet.lanes(1).dest := id1_dest
  io.output.packet.lanes(1).result := B(0, 32 bits)
  io.output.packet.lanes(1).mulResult := B(0, 64 bits)
  io.output.packet.lanes(1).load := id1_load_op
  io.output.packet.lanes(1).store := id1_store_op
  io.output.packet.lanes(1).memSize := id1_mem_size
  io.output.packet.lanes(1).memSignExtended := id1_mem_sign_exted
  io.output.packet.lanes(1).instLdEn := id1_inst_ld_en
  io.output.packet.lanes(1).instStEn := id1_inst_st_en
  io.output.packet.lanes(1).memAddr := (io.output.packet.lanes(1).src1.asUInt +
    io.output.packet.lanes(1).src2.asUInt).asBits
  io.output.packet.lanes(1).memData := id1_rk_value
  io.output.packet.lanes(1).memPaddr := B(0, 32 bits)
  io.output.packet.lanes(2).valid := scheduler4.io.output.validMask(2)
  io.output.packet.lanes(2).pc := groupBDecoder2.io.output.lane.pc
  io.output.packet.lanes(2).inst := groupBDecoder2.io.output.lane.inst
  io.output.packet.lanes(2).exception := groupBDecoder2.io.output.lane.exception
  io.output.packet.lanes(2).exceptionNum := groupBDecoder2.io.output.lane.exceptionNum
  io.output.packet.lanes(2).capability := groupBDecoder2.io.output.lane.capability
  io.output.packet.lanes(2).aluOp := groupBDecoder2.io.output.lane.aluOp
  io.output.packet.lanes(2).src1 := groupBDecoder2.io.output.lane.src1
  io.output.packet.lanes(2).src2 := groupBDecoder2.io.output.lane.src2
  io.output.packet.lanes(2).rjValue := groupBDecoder2.io.output.lane.rjValue
  io.output.packet.lanes(2).rkdValue := groupBDecoder2.io.output.lane.rkdValue
  io.output.packet.lanes(2).mulOp := groupBDecoder2.io.output.lane.mulOp
  io.output.packet.lanes(2).mulSign := groupBDecoder2.io.output.lane.mulSign
  io.output.packet.lanes(2).grWe := groupBDecoder2.io.output.lane.grWe
  io.output.packet.lanes(2).dest := groupBDecoder2.io.output.lane.dest
  io.output.packet.lanes(2).result := groupBDecoder2.io.output.lane.result
  io.output.packet.lanes(2).mulResult := groupBDecoder2.io.output.lane.mulResult
  io.output.packet.lanes(2).load := groupBDecoder2.io.output.lane.load
  io.output.packet.lanes(2).store := groupBDecoder2.io.output.lane.store
  io.output.packet.lanes(2).memSize := groupBDecoder2.io.output.lane.memSize
  io.output.packet.lanes(2).memSignExtended := groupBDecoder2.io.output.lane.memSignExtended
  io.output.packet.lanes(2).instLdEn := groupBDecoder2.io.output.lane.instLdEn
  io.output.packet.lanes(2).instStEn := groupBDecoder2.io.output.lane.instStEn
  io.output.packet.lanes(2).memAddr := groupBDecoder2.io.output.lane.memAddr
  io.output.packet.lanes(2).memData := groupBDecoder2.io.output.lane.memData
  io.output.packet.lanes(2).memPaddr := B(0, 32 bits)
  io.output.packet.lanes(2).issueSlot := scheduler4.io.output.issueSlot(2)
  io.output.packet.lanes(2).issueSlotValid := scheduler4.io.output.validMask(2)
  io.output.packet.lanes(3).valid := scheduler4.io.output.validMask(3)
  io.output.packet.lanes(3).pc := groupBDecoder3.io.output.lane.pc
  io.output.packet.lanes(3).inst := groupBDecoder3.io.output.lane.inst
  io.output.packet.lanes(3).exception := groupBDecoder3.io.output.lane.exception
  io.output.packet.lanes(3).exceptionNum := groupBDecoder3.io.output.lane.exceptionNum
  io.output.packet.lanes(3).capability := groupBDecoder3.io.output.lane.capability
  io.output.packet.lanes(3).aluOp := groupBDecoder3.io.output.lane.aluOp
  io.output.packet.lanes(3).src1 := groupBDecoder3.io.output.lane.src1
  io.output.packet.lanes(3).src2 := groupBDecoder3.io.output.lane.src2
  io.output.packet.lanes(3).rjValue := groupBDecoder3.io.output.lane.rjValue
  io.output.packet.lanes(3).rkdValue := groupBDecoder3.io.output.lane.rkdValue
  io.output.packet.lanes(3).mulOp := groupBDecoder3.io.output.lane.mulOp
  io.output.packet.lanes(3).mulSign := groupBDecoder3.io.output.lane.mulSign
  io.output.packet.lanes(3).grWe := groupBDecoder3.io.output.lane.grWe
  io.output.packet.lanes(3).dest := groupBDecoder3.io.output.lane.dest
  io.output.packet.lanes(3).result := groupBDecoder3.io.output.lane.result
  io.output.packet.lanes(3).mulResult := groupBDecoder3.io.output.lane.mulResult
  io.output.packet.lanes(3).load := groupBDecoder3.io.output.lane.load
  io.output.packet.lanes(3).store := groupBDecoder3.io.output.lane.store
  io.output.packet.lanes(3).memSize := groupBDecoder3.io.output.lane.memSize
  io.output.packet.lanes(3).memSignExtended := groupBDecoder3.io.output.lane.memSignExtended
  io.output.packet.lanes(3).instLdEn := groupBDecoder3.io.output.lane.instLdEn
  io.output.packet.lanes(3).instStEn := groupBDecoder3.io.output.lane.instStEn
  io.output.packet.lanes(3).memAddr := groupBDecoder3.io.output.lane.memAddr
  io.output.packet.lanes(3).memData := groupBDecoder3.io.output.lane.memData
  io.output.packet.lanes(3).memPaddr := B(0, 32 bits)
  io.output.packet.lanes(3).issueSlot := scheduler4.io.output.issueSlot(3)
  io.output.packet.lanes(3).issueSlotValid := scheduler4.io.output.validMask(3)
  }
  driveIssuePacket()
  io.output.id_to_exe_valid := id_to_exe_valid
  io.output.id_slot1_issue_valid := id_slot1_issue_valid
  io.output.exe_issue_slot       := lane0_issue_slot
  io.output.id_slot1_issue_slot  := lane1_issue_slot
  io.output.id_slot1_alu_op      := id1_alu_op
  io.output.id_slot1_src1        := Mux(id1_src1_is_pc, id1_pc, id1_rj_value)
  io.output.id_slot1_src2        := Mux(id1_src2_is_imm, id1_imm, id1_rk_value)
  io.output.id_slot1_imm         := id1_imm
  io.output.id_slot1_rj_value    := id1_rj_value
  io.output.id_slot1_rkd_value   := id1_rk_value
  io.output.id_slot1_mul_op      := id1_mul_op
  io.output.id_slot1_mul_sign    := id1_mul_sign
  io.output.id_slot1_gr_we       := id1_gr_we
  io.output.id_slot1_dest        := id1_dest
  io.output.id_slot1_inst        := id1_inst
  io.output.id_slot1_pc          := id1_pc
  io.output.id_slot1_btb_target  := id1_btb_target
  io.output.id_slot1_btb_index   := id1_btb_index
  io.output.id_slot1_btb_taken   := id1_btb_taken
  io.output.id_slot1_btb_en      := id1_btb_en
  io.output.id_slot1_bru_op      := id1_bru_op
  io.output.id_slot1_mem_sign_exted := id1_mem_sign_exted
  io.output.id_slot1_mem_size    := id1_mem_size
  io.output.id_slot1_load_op     := id1_load_op
  io.output.id_slot1_store_op    := id1_store_op
  io.output.id_slot1_src1_is_pc  := id1_src1_is_pc
  io.output.id_slot1_src2_is_imm := id1_src2_is_imm
  io.output.id_slot1_src2_is_4   := id1_src2_is_4
  io.output.id_slot1_inst_ld_en  := id1_inst_ld_en
  io.output.id_slot1_inst_st_en  := id1_inst_st_en
  val flush_sign = io.input.excp_flush || io.input.ertn_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush || io.input.br_flush

  if_to_id_reg.io.input.flush          := flush_sign
  if_to_id_reg.io.input.id_pop_count   := Mux(id_to_exe_fire,
    issueCount, U(0, 3 bits))
  if_to_id_reg.io.input.if_to_id_valid := io.input.if_to_id_valid
  if_to_id_reg.io.input.id_slot1_valid := io.input.id_slot1_valid
  if_to_id_reg.io.input.id_btb_target  := io.input.id_btb_target
  if_to_id_reg.io.input.id_btb_index   := io.input.id_btb_index
  if_to_id_reg.io.input.id_btb_taken   := io.input.id_btb_taken
  if_to_id_reg.io.input.id_btb_en      := io.input.id_btb_en
  if_to_id_reg.io.input.id_excp        := io.input.id_excp
  if_to_id_reg.io.input.id_excp_num    := io.input.id_excp_num
  if_to_id_reg.io.input.id_inst        := io.input.id_inst
  if_to_id_reg.io.input.id_pc          := io.input.id_pc
  if_to_id_reg.io.input.id1_btb_target  := io.input.id1_btb_target
  if_to_id_reg.io.input.id1_btb_index   := io.input.id1_btb_index
  if_to_id_reg.io.input.id1_btb_taken   := io.input.id1_btb_taken
  if_to_id_reg.io.input.id1_btb_en      := io.input.id1_btb_en
  if_to_id_reg.io.input.id1_excp        := io.input.id1_excp
  if_to_id_reg.io.input.id1_inst        := io.input.id1_inst
  if_to_id_reg.io.input.id1_pc          := io.input.id1_pc
  if_to_id_reg.io.input.id_slot2_valid  := io.input.id_slot2_valid
  if_to_id_reg.io.input.id2_inst        := io.input.id2_inst
  if_to_id_reg.io.input.id2_pc          := io.input.id2_pc
  if_to_id_reg.io.input.id2_btb_target  := io.input.id2_btb_target
  if_to_id_reg.io.input.id2_btb_index   := io.input.id2_btb_index
  if_to_id_reg.io.input.id2_btb_taken   := io.input.id2_btb_taken
  if_to_id_reg.io.input.id2_btb_en      := io.input.id2_btb_en
  if_to_id_reg.io.input.id_slot3_valid  := io.input.id_slot3_valid
  if_to_id_reg.io.input.id3_inst        := io.input.id3_inst
  if_to_id_reg.io.input.id3_pc          := io.input.id3_pc
  if_to_id_reg.io.input.id3_btb_target  := io.input.id3_btb_target
  if_to_id_reg.io.input.id3_btb_index   := io.input.id3_btb_index
  if_to_id_reg.io.input.id3_btb_taken   := io.input.id3_btb_taken
  if_to_id_reg.io.input.id3_btb_en      := io.input.id3_btb_en

  // difftest
  // ll ldw ldhu ldh ldbu ldb
  val inst_ld_en = B(0, 2 bits) ## inst_ll_w ## inst_ld_w ## inst_ld_hu ## inst_ld_h ## inst_ld_bu ## inst_ld_b
  // sc(llbit = 1) stw sth stb
  val inst_st_en = B(0, 4 bits) ## (io.input.id_llbit && inst_sc_w) ## inst_st_w ## inst_st_h ## inst_st_b
  val inst_csr_rstat_en = (inst_csrrd || inst_csrwr || inst_csrxchg) && (csr_idx.asUInt === 5)

  io.output.exe_btb_target     := id_btb_target
  io.output.exe_btb_index      := id_btb_index
  io.output.exe_btb_taken      := id_btb_taken
  io.output.exe_btb_en         := id_btb_en
  io.output.exe_bru_op         := bru_op
  io.output.exe_csr_rstat_en   := inst_csr_rstat_en
  io.output.exe_inst_st_en     := inst_st_en
  io.output.exe_inst_ld_en     := inst_ld_en
  io.output.exe_cnt_inst       := inst_rdcntvl_w | inst_rdcntvh_w | inst_rdcntid_w
  io.output.exe_timer_64       := io.input.timer_64
  io.output.exe_inst           := id_inst
  io.output.exe_idle           := inst_idle
  io.output.exe_preld          := inst_preld
  io.output.exe_cacop          := inst_valid_cacop
  io.output.exe_mem_sign_exted := mem_sign_exted
  io.output.exe_invtlb         := inst_invtlb
  io.output.exe_tlbrd          := inst_tlbrd
  io.output.exe_refetch        := refetch
  io.output.exe_tlbfill        := inst_tlbfill
  io.output.exe_tlbwr          := inst_tlbwr
  io.output.exe_tlbsrch        := inst_tlbsrch
  io.output.exe_sc_w           := inst_sc_w
  io.output.exe_ll_w           := inst_ll_w
  io.output.exe_excp_num       := excp_num
  io.output.exe_csr_mask       := csr_mask
  io.output.exe_csr_we         := csr_we
  io.output.exe_csr_idx        := csr_idx
  io.output.exe_res_from_csr   := res_from_csr
  io.output.exe_csr_data       := csr_data
  io.output.exe_ertn           := inst_ertn
  io.output.exe_excp           := excp
  io.output.exe_mem_size       := mem_size
  io.output.exe_mul_div_op     := mul_div_op
  io.output.exe_mul_div_sign   := mul_div_sign
  io.output.exe_alu_op         := alu_op
  io.output.exe_load_op        := load_op
  io.output.exe_src1_is_pc     := src1_is_pc
  io.output.exe_src2_is_imm    := src2_is_imm
  io.output.exe_src2_is_4      := src2_is_4
  io.output.exe_gr_we          := gr_we
  io.output.exe_store_op       := store_op
  io.output.exe_dest           := dest
  io.output.exe_imm            := id_imm
  io.output.exe_rj_value       := rj_value
  io.output.exe_rkd_value      := rkd_value
  io.output.exe_pc             := id_pc

  // debug
  io.output.debug_rf_rdata1 := rf_raddr1.resized
}
