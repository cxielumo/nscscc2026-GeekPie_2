package nscscc2026

import spinal.core._
import spinal.lib._

/** 1:1 port of id_stage.v (openLA500 LA32R decode stage). */
case class IdStage() extends Component {
  setDefinitionName("id_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val exe_allowin           = in  Bool ()
    val id_allowin           = out Bool ()
    // from if
    val if_to_id_valid       = in  Bool ()
    val if_to_id_bus         = in  Bits (CpuDefs.IF_TO_ID_BUS_WD bits)
    // from exe/mem forward path
    val exe_to_id_forward_bus = in  Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
    val mem_to_id_forward_bus = in  Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
    val exe_slot1_to_id_forward_bus = in  Bits (CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
    val mem_slot1_to_id_forward_bus = in  Bits (CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
    // to exe
    val id_to_exe_valid       = out Bool ()
    val id_to_exe_bus         = out Bits (CpuDefs.ID_TO_EXE_BUS_WD bits)
    // dual-issue front-end bring-up: slot0 still feeds the existing EX path.
    val id_slot1_issue_valid = out Bool ()
    val id_slot1_alu_op      = out Bits (14 bits)
    val id_slot1_src1        = out Bits (32 bits)
    val id_slot1_src2        = out Bits (32 bits)
    val id_slot1_gr_we       = out Bool ()
    val id_slot1_dest        = out Bits (5 bits)
    val id_slot1_inst        = out Bits (32 bits)
    val id_slot1_pc          = out Bits (32 bits)
    val id_dual_issue_block  = out Bits (8 bits)
    // to if
    val br_bus               = out Bits (CpuDefs.BR_BUS_WD bits)
    val br_flush             = in  Bool ()
    // exception
    val excp_flush           = in  Bool ()
    val ertn_flush           = in  Bool ()
    val refetch_flush        = in  Bool ()
    val icacop_flush         = in  Bool ()
    // idle
    val idle_flush           = in  Bool ()
    // tlb ins
    val exe_tlb_inst_stall    = in  Bool ()
    val mem_tlb_inst_stall    = in  Bool ()
    val wb_tlb_inst_stall    = in  Bool ()
    // interrupt
    val has_int              = in  Bool ()
    // csr
    val rd_csr_addr          = out Bits (14 bits)
    val rd_csr_data          = in  Bits (32 bits)
    val csr_plv              = in  Bits (2 bits)
    // timer 64
    val timer_64             = in  Bits (64 bits)
    val csr_tid              = in  Bits (32 bits)
    // llbit
    val id_llbit             = in  Bool ()
    // every stage valid sign
    val exe_to_id_valid       = in  Bool ()
    val mem_to_id_valid       = in  Bool ()
    val wb_to_id_valid       = in  Bool ()
    // from axi
    val write_buffer_empty   = in  Bool ()
    // from dcache
    val dcache_empty         = in  Bool ()
    // to btb
    val btb_operate_en       = out Bool ()
    val btb_pop_ras          = out Bool ()
    val btb_push_ras         = out Bool ()
    val btb_add_entry        = out Bool ()
    val btb_delete_entry     = out Bool ()
    val btb_pre_error        = out Bool ()
    val btb_pre_right        = out Bool ()
    val btb_target_error     = out Bool ()
    val btb_right_orien      = out Bool ()
    val btb_right_target     = out Bits (32 bits)
    val btb_operate_pc       = out Bits (32 bits)
    val btb_operate_index    = out Bits (CpuDefs.BTB_INDEX_WD bits)
    // debug
    val infor_flag           = in  Bool ()
    val reg_num              = in  Bits (5 bits)
    val debug_rf_rdata1      = out Bits (32 bits)
    val rf_to_diff           = out Vec(Bits(32 bits), 32)
    // to rf: for write back
    val wb_to_rf_bus         = in  Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
    val wb_to_rf_bus2        = in  Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
  }

  val id_valid = Reg(Bool()) init (False)

  val if_to_id_bus_r = Reg(Bits(CpuDefs.IF_TO_ID_BUS_WD bits))

  val if_to_id_slot0_bus = if_to_id_bus_r((CpuDefs.IF_TO_ID_SLOT_WD - 1) downto 0)
  val if_to_id_slot1_bus = if_to_id_bus_r((CpuDefs.IF_TO_ID_SLOT_WD * 2 - 1) downto CpuDefs.IF_TO_ID_SLOT_WD)
  val id_slot1_valid     = if_to_id_bus_r(CpuDefs.IF_TO_ID_SLOT_WD * 2)

  val id_btb_target  = if_to_id_slot0_bus(110 downto 79)
  val id_btb_index   = if_to_id_slot0_bus(78 downto 72)
  val id_btb_taken   = if_to_id_slot0_bus(71)
  val id_btb_en      = if_to_id_slot0_bus(70)
  val id_icache_miss = if_to_id_slot0_bus(69)
  val id_excp        = if_to_id_slot0_bus(68)
  val id_excp_num    = if_to_id_slot0_bus(67 downto 64)
  val id_inst        = if_to_id_slot0_bus(63 downto 32)
  val id_pc          = if_to_id_slot0_bus(31 downto 0)

  val id1_icache_miss = if_to_id_slot1_bus(69)
  val id1_excp        = if_to_id_slot1_bus(68)
  val id1_excp_num    = if_to_id_slot1_bus(67 downto 64)
  val id1_inst        = if_to_id_slot1_bus(63 downto 32)
  val id1_pc          = if_to_id_slot1_bus(31 downto 0)

  val rf_we    = io.wb_to_rf_bus(37)
  val rf_waddr = io.wb_to_rf_bus(36 downto 32)
  val rf_wdata = io.wb_to_rf_bus(31 downto 0)
  val rf_we2    = io.wb_to_rf_bus2(37)
  val rf_waddr2 = io.wb_to_rf_bus2(36 downto 32)
  val rf_wdata2 = io.wb_to_rf_bus2(31 downto 0)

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
  val id1_inst_lu12i_w   = id1_op_31_26_d(0x05) & !id1_inst(25)
  val id1_inst_pcaddi    = id1_op_31_26_d(0x06) & !id1_inst(25)
  val id1_inst_pcaddu12i = id1_op_31_26_d(0x07) & !id1_inst(25)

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
  val id1_mul_div = id1_inst_mul_w |
                    id1_inst_mulh_w |
                    id1_inst_mulh_wu |
                    id1_inst_div_w |
                    id1_inst_mod_w |
                    id1_inst_div_wu |
                    id1_inst_mod_wu
  val id1_can_use_slot1 = id1_simple_alu | id1_mul_div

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
                    id1_inst_srai_w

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
                     id1_inst_sra_w

  val id1_gr_we = id1_can_use_slot1
  val id1_dest  = id1_rd

  val id1_alu_op = Bits(14 bits)
  id1_alu_op(0) := id1_inst_add_w |
                   id1_inst_addi_w |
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

  val id1_i12 = id1_inst(21 downto 10)
  val id1_i20 = id1_inst(24 downto 5)
  val id1_need_ui5  = id1_inst_slli_w | id1_inst_srli_w | id1_inst_srai_w
  val id1_need_si12 = id1_inst_addi_w | id1_inst_slti | id1_inst_sltui
  val id1_need_ui12 = id1_inst_andi | id1_inst_ori | id1_inst_xori
  val id1_need_si20 = id1_inst_lu12i_w | id1_inst_pcaddu12i
  val id1_need_si20_pc = id1_inst_pcaddi
  val id1_imm = Mux(id1_need_ui5,     B(0, 27 bits) ## id1_rk,                            B(0, 32 bits)) |
                Mux(id1_need_si12,    id1_i12.asSInt.resize(32).asBits,                   B(0, 32 bits)) |
                Mux(id1_need_ui12,    B(0, 20 bits) ## id1_i12,                           B(0, 32 bits)) |
                Mux(id1_need_si20,    id1_i20 ## B(0, 12 bits),                           B(0, 32 bits)) |
                Mux(id1_need_si20_pc, (id1_i20 ## B(0, 2 bits)).asSInt.resize(32).asBits, B(0, 32 bits))
  val id1_src1_is_pc  = id1_inst_pcaddi | id1_inst_pcaddu12i
  val id1_src2_is_imm = id1_need_ui5 | id1_need_si12 | id1_need_ui12 | id1_need_si20 | id1_need_si20_pc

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

  val store_op = inst_st_b | inst_st_h | inst_st_w | (inst_sc_w & io.id_llbit)

  // {rdcnt_en, rdcnt_result}
  val rdcnt_cat = Mux(inst_rdcntvl_w, True ## io.timer_64(31 downto 0),  B(0, 33 bits)) |
                  Mux(inst_rdcntvh_w, True ## io.timer_64(63 downto 32), B(0, 33 bits)) |
                  Mux(inst_rdcntid_w, True ## io.csr_tid,                B(0, 33 bits))
  val rdcnt_en     = rdcnt_cat(32)
  val rdcnt_result = rdcnt_cat(31 downto 0)

  val csr_data = Mux(rdcnt_en, rdcnt_result,
                 Mux(inst_sc_w, B(0, 31 bits) ## io.id_llbit, io.rd_csr_data))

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

  val rf_raddr1 = Mux(io.infor_flag, io.reg_num, rj)
  val rf_raddr2 = Mux(src_reg_is_rd, rd, rk)

  val u_regfile = RegFile()
  u_regfile.io.raddr1 := rf_raddr1
  val rf_rdata1 = u_regfile.io.rdata1
  u_regfile.io.raddr2 := rf_raddr2
  val rf_rdata2 = u_regfile.io.rdata2
  u_regfile.io.raddr3 := id1_rj
  val rf_rdata3 = u_regfile.io.rdata3
  u_regfile.io.raddr4 := id1_rk
  val rf_rdata4 = u_regfile.io.rdata4
  u_regfile.io.we    := rf_we
  u_regfile.io.waddr := rf_waddr
  u_regfile.io.wdata := rf_wdata
  u_regfile.io.we2    := rf_we2
  u_regfile.io.waddr2 := rf_waddr2
  u_regfile.io.wdata2 := rf_wdata2
  io.rf_to_diff := u_regfile.io.rf_o

  val exe_dep_need_stall = io.exe_to_id_forward_bus(38)
  val exe_forward_enable = io.exe_to_id_forward_bus(37)
  val exe_forward_reg    = io.exe_to_id_forward_bus(36 downto 32)
  val exe_forward_data   = io.exe_to_id_forward_bus(31 downto 0)

  val mem_dep_need_stall = io.mem_to_id_forward_bus(38)
  val mem_forward_enable = io.mem_to_id_forward_bus(37)
  val mem_forward_reg    = io.mem_to_id_forward_bus(36 downto 32)
  val mem_forward_data   = io.mem_to_id_forward_bus(31 downto 0)

  val exe1_dep_need_stall = io.exe_slot1_to_id_forward_bus(38)
  val exe1_forward_enable = io.exe_slot1_to_id_forward_bus(37)
  val exe1_forward_reg    = io.exe_slot1_to_id_forward_bus(36 downto 32)
  val exe1_forward_data   = io.exe_slot1_to_id_forward_bus(31 downto 0)

  val mem1_dep_need_stall = io.mem_slot1_to_id_forward_bus(38)
  val mem1_forward_enable = io.mem_slot1_to_id_forward_bus(37)
  val mem1_forward_reg    = io.mem_slot1_to_id_forward_bus(36 downto 32)
  val mem1_forward_data   = io.mem_slot1_to_id_forward_bus(31 downto 0)

  val br_need_reg_data = inst_beq ||
                         inst_bne ||
                         inst_blt ||
                         inst_bge ||
                         inst_bltu ||
                         inst_bgeu ||
                         inst_jirl

  // exe stage first forward: {stall, value, value_forward_es}
  val rf1_forward_cat =
    Mux((rf_raddr1 === exe_forward_reg) && exe_forward_enable && inst_need_rj,
        exe_dep_need_stall ## exe_forward_data ## exe_forward_data,
    Mux((rf_raddr1 === exe1_forward_reg) && exe1_forward_enable && inst_need_rj,
        exe1_dep_need_stall ## exe1_forward_data ## exe1_forward_data,
    Mux((rf_raddr1 === mem_forward_reg) && mem_forward_enable && inst_need_rj,
        (mem_dep_need_stall || br_need_reg_data) ## mem_forward_data ## rf_rdata1,
    Mux((rf_raddr1 === mem1_forward_reg) && mem1_forward_enable && inst_need_rj,
        (mem1_dep_need_stall || br_need_reg_data) ## mem1_forward_data ## rf_rdata1,
        False ## rf_rdata1 ## rf_rdata1))
    ))
  val rf1_forward_stall   = rf1_forward_cat(64)
  val rj_value            = rf1_forward_cat(63 downto 32)
  val rj_value_forward_es = rf1_forward_cat(31 downto 0)

  val rf2_forward_cat =
    Mux((rf_raddr2 === exe_forward_reg) && exe_forward_enable && inst_need_rkd,
        exe_dep_need_stall ## exe_forward_data ## exe_forward_data,
    Mux((rf_raddr2 === exe1_forward_reg) && exe1_forward_enable && inst_need_rkd,
        exe1_dep_need_stall ## exe1_forward_data ## exe1_forward_data,
    Mux((rf_raddr2 === mem_forward_reg) && mem_forward_enable && inst_need_rkd,
        (mem_dep_need_stall || br_need_reg_data) ## mem_forward_data ## rf_rdata2,
    Mux((rf_raddr2 === mem1_forward_reg) && mem1_forward_enable && inst_need_rkd,
        (mem1_dep_need_stall || br_need_reg_data) ## mem1_forward_data ## rf_rdata2,
        False ## rf_rdata2 ## rf_rdata2))
    ))
  val rf2_forward_stall    = rf2_forward_cat(64)
  val rkd_value            = rf2_forward_cat(63 downto 32)
  val rkd_value_forward_es = rf2_forward_cat(31 downto 0)

  val rf3_forward_cat =
    Mux((id1_rj === exe_forward_reg) && exe_forward_enable && id1_need_rj,
        exe_dep_need_stall ## exe_forward_data,
    Mux((id1_rj === exe1_forward_reg) && exe1_forward_enable && id1_need_rj,
        exe1_dep_need_stall ## exe1_forward_data,
    Mux((id1_rj === mem_forward_reg) && mem_forward_enable && id1_need_rj,
        mem_dep_need_stall ## mem_forward_data,
    Mux((id1_rj === mem1_forward_reg) && mem1_forward_enable && id1_need_rj,
        mem1_dep_need_stall ## mem1_forward_data,
        False ## rf_rdata3))))
  val rf3_forward_stall = rf3_forward_cat(32)
  val id1_rj_value      = rf3_forward_cat(31 downto 0)

  val rf4_forward_cat =
    Mux((id1_rk === exe_forward_reg) && exe_forward_enable && id1_need_rkd,
        exe_dep_need_stall ## exe_forward_data,
    Mux((id1_rk === exe1_forward_reg) && exe1_forward_enable && id1_need_rkd,
        exe1_dep_need_stall ## exe1_forward_data,
    Mux((id1_rk === mem_forward_reg) && mem_forward_enable && id1_need_rkd,
        mem_dep_need_stall ## mem_forward_data,
    Mux((id1_rk === mem1_forward_reg) && mem1_forward_enable && id1_need_rkd,
        mem1_dep_need_stall ## mem1_forward_data,
        False ## rf_rdata4))))
  val rf4_forward_stall = rf4_forward_cat(32)
  val id1_rk_value      = rf4_forward_cat(31 downto 0)

  val br_inst = br_need_reg_data || inst_bl || inst_b

  val br_to_btb = inst_beq ||
                  inst_bne ||
                  inst_blt ||
                  inst_bge ||
                  inst_bltu ||
                  inst_bgeu ||
                  inst_bl ||
                  inst_b ||
                  inst_jirl
  val bru_op = inst_b ## inst_bl ## inst_jirl ## inst_bgeu ## inst_bltu ##
               inst_bge ## inst_blt ## inst_bne ## inst_beq

  val excp     = Bool()
  val excp_ine = Bool()
  val excp_ipe = Bool()
  excp := excp_ipe | inst_syscall | inst_break | id_excp | excp_ine | io.has_int
  val excp_num = excp_ipe ## excp_ine ## inst_break ## inst_syscall ## id_excp_num ## io.has_int

  io.rd_csr_addr := Mux(inst_cpucfg, (rj_value(13 downto 0).asUInt + U(0x00b0, 14 bits)).asBits, csr_idx)

  // when cache operate icache, will refetch inst after this inst.
  val refetch = (inst_tlbwr || inst_tlbfill || inst_tlbrd || inst_invtlb || inst_ibar) && id_valid // this inst will change addr trans

  val tlb_inst_stall = io.exe_tlb_inst_stall || io.mem_tlb_inst_stall || io.wb_tlb_inst_stall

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

  excp_ipe := kernel_inst && (io.csr_plv === B"2'b11")

  // ibar dbar
  val pipeline_no_empty = io.exe_to_id_valid || io.mem_to_id_valid || io.wb_to_id_valid || !io.write_buffer_empty || !io.dcache_empty
  val dbar_stall = inst_dbar && pipeline_no_empty
  val ibar_stall = inst_ibar && pipeline_no_empty

  // pipeline handshake
  val id_slot1_forward_stall = id_slot1_valid && (rf3_forward_stall || rf4_forward_stall)
  val id_ready_go    = !(rf2_forward_stall || rf1_forward_stall || id_slot1_forward_stall /*|| idle_stall*/ || tlb_inst_stall || ibar_stall || dbar_stall) || excp
  io.id_allowin     := !id_valid || id_ready_go && io.exe_allowin
  io.id_to_exe_valid := id_valid && id_ready_go && !io.br_flush

  val ds0_blocks_dual = br_inst |
                        excp |
                        load_op |
                        store_op |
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
  val id1_dep_on_ds0 = id_valid &&
                       gr_we &&
                       (dest =/= B(0, 5 bits)) &&
                       ((id1_need_rj && (id1_rj === dest)) || (id1_need_rkd && (id1_rk === dest)))
  val id1_waw_ds0 = id_valid && gr_we && id1_gr_we && (dest =/= B(0, 5 bits)) && (id1_dest === dest)
  val id1_bad_slot = id1_excp || !id1_can_use_slot1 || id1_waw_ds0 || ds0_blocks_dual
  val id_slot1_issue_valid = id_valid &&
                             id_slot1_valid &&
                             id_ready_go &&
                             io.exe_allowin &&
                             !io.br_flush &&
                             !ds0_blocks_dual &&
                             !id1_bad_slot &&
                             !id1_dep_on_ds0

  io.id_slot1_issue_valid := id_slot1_issue_valid
  io.id_slot1_alu_op      := id1_alu_op
  io.id_slot1_src1        := Mux(id1_src1_is_pc, id1_pc, id1_rj_value)
  io.id_slot1_src2        := Mux(id1_src2_is_imm, id1_imm, id1_rk_value)
  io.id_slot1_gr_we       := id1_gr_we
  io.id_slot1_dest        := id1_dest
  io.id_slot1_inst        := id1_inst
  io.id_slot1_pc          := id1_pc
  io.id_dual_issue_block  := (!id_slot1_valid).asBits ##
                             ds0_blocks_dual.asBits ##
                             id1_bad_slot.asBits ##
                             id1_dep_on_ds0.asBits ##
                             (!id_ready_go).asBits ##
                             (!io.exe_allowin).asBits ##
                             id1_icache_miss.asBits ##
                             id1_excp_num.orR.asBits

  val flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush || io.br_flush

  val if_excp = io.if_to_id_bus(68)

  // btb
  val btb_pre_error_flush = False

  // bug1 no reset; branch no delay slot
  when(flush_sign) {
    id_valid := False
  } otherwise {
    when(io.id_allowin) { // bug2 ??
      id_valid := io.if_to_id_valid
    }
  }

  when(io.if_to_id_valid && io.id_allowin) {
    if_to_id_bus_r := io.if_to_id_bus
  }

  io.btb_operate_en    := False
  io.btb_operate_pc    := B(0, 32 bits)
  io.btb_pop_ras       := False
  io.btb_push_ras      := False
  io.btb_add_entry     := False
  io.btb_delete_entry  := False
  io.btb_pre_error     := False
  io.btb_target_error  := False
  io.btb_pre_right     := False
  io.btb_right_orien   := False
  io.btb_right_target  := B(0, 32 bits)
  io.btb_operate_index := B(0, CpuDefs.BTB_INDEX_WD bits)

  // difftest
  // ll ldw ldhu ldh ldbu ldb
  val inst_ld_en = B(0, 2 bits) ## inst_ll_w ## inst_ld_w ## inst_ld_hu ## inst_ld_h ## inst_ld_bu ## inst_ld_b
  // sc(llbit = 1) stw sth stb
  val inst_st_en = B(0, 4 bits) ## (io.id_llbit && inst_sc_w) ## inst_st_w ## inst_st_h ## inst_st_b
  val inst_csr_rstat_en = (inst_csrrd || inst_csrwr || inst_csrxchg) && (csr_idx.asUInt === 5)

  io.br_bus := B(0, CpuDefs.BR_BUS_WD bits)

  io.id_to_exe_bus := id_btb_target ##     // 399:368 for BRU
                     id_btb_index ##      // 367:361 for BRU
                     id_btb_taken ##      // 360:360 for BRU
                     id_btb_en ##         // 359:359 for BRU
                     bru_op ##            // 358:350 for BRU
                     inst_csr_rstat_en ## // 349:349 for difftest
                     inst_st_en ##        // 348:341 for difftest
                     inst_ld_en ##        // 340:333 for difftest
                     (inst_rdcntvl_w | inst_rdcntvh_w | inst_rdcntid_w) ## // 332:332 for difftest
                     io.timer_64 ##       // 331:268 for difftest
                     id_inst ##           // 267:236 for difftest
                     inst_idle ##         // 235:235
                     btb_pre_error_flush ## // 234:234
                     br_to_btb ##         // 233:233
                     id_icache_miss ##    // 232:232
                     br_inst ##           // 231:231
                     inst_preld ##        // 230:230
                     inst_valid_cacop ##  // 229:229
                     mem_sign_exted ##    // 228:228
                     inst_invtlb ##       // 227:227
                     inst_tlbrd ##        // 226:226
                     refetch ##           // 225:225
                     inst_tlbfill ##      // 224:224
                     inst_tlbwr ##        // 223:223
                     inst_tlbsrch ##      // 222:222
                     inst_sc_w ##         // 221:221
                     inst_ll_w ##         // 220:220
                     excp_num ##          // 219:211
                     csr_mask ##          // 210:210
                     csr_we ##            // 209:209
                     csr_idx ##           // 208:195
                     res_from_csr ##      // 194:194
                     csr_data ##          // 193:162
                     inst_ertn ##         // 161:161
                     excp ##              // 160:160
                     mem_size ##          // 159:158
                     mul_div_op ##        // 157:154
                     mul_div_sign ##      // 153:153
                     alu_op ##            // 152:139
                     load_op ##           // 138:138 bug2 load_op
                     src1_is_pc ##        // 137:137
                     src2_is_imm ##       // 136:136
                     src2_is_4 ##         // 135:135
                     gr_we ##             // 134:134
                     store_op ##          // 133:133
                     dest ##              // 132:128
                     id_imm ##            // 127:96
                     rj_value ##          // 95 :64
                     rkd_value ##         // 63 :32
                     id_pc                // 31 :0

  // debug
  io.debug_rf_rdata1 := rf_raddr1.resized
}
