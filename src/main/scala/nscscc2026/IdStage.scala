package nscscc2026

import spinal.core._
import spinal.lib._

/** 1:1 port of id_stage.v (openLA500 LA32R decode stage). */
case class IdStage() extends Component {
  setDefinitionName("id_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val es_allowin           = in  Bool ()
    val ds_allowin           = out Bool ()
    // from fs
    val fs_to_ds_valid       = in  Bool ()
    val fs_to_ds_bus         = in  Bits (CpuDefs.FS_TO_DS_BUS_WD bits)
    // from es/ms forward path
    val es_to_ds_forward_bus = in  Bits (CpuDefs.ES_TO_DS_FORWARD_BUS bits)
    val ms_to_ds_forward_bus = in  Bits (CpuDefs.MS_TO_DS_FORWARD_BUS bits)
    // to es
    val ds_to_es_valid       = out Bool ()
    val ds_to_es_bus         = out Bits (CpuDefs.DS_TO_ES_BUS_WD bits)
    // to fs
    val br_bus               = out Bits (CpuDefs.BR_BUS_WD bits)
    // exception
    val excp_flush           = in  Bool ()
    val ertn_flush           = in  Bool ()
    val refetch_flush        = in  Bool ()
    val icacop_flush         = in  Bool ()
    // idle
    val idle_flush           = in  Bool ()
    // tlb ins
    val es_tlb_inst_stall    = in  Bool ()
    val ms_tlb_inst_stall    = in  Bool ()
    val ws_tlb_inst_stall    = in  Bool ()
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
    val ds_llbit             = in  Bool ()
    // every stage valid sign
    val es_to_ds_valid       = in  Bool ()
    val ms_to_ds_valid       = in  Bool ()
    val ws_to_ds_valid       = in  Bool ()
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
    val btb_operate_index    = out Bits (5 bits)
    // debug
    val infor_flag           = in  Bool ()
    val reg_num              = in  Bits (5 bits)
    val debug_rf_rdata1      = out Bits (32 bits)
    val rf_to_diff           = out Vec(Bits(32 bits), 32)
    // to rf: for write back
    val ws_to_rf_bus         = in  Bits (CpuDefs.WS_TO_RF_BUS_WD bits)
  }

  val ds_valid = Reg(Bool()) init (False)

  val fs_to_ds_bus_r = Reg(Bits(CpuDefs.FS_TO_DS_BUS_WD bits))

  val ds_btb_target  = fs_to_ds_bus_r(108 downto 77)
  val ds_btb_index   = fs_to_ds_bus_r(76 downto 72)
  val ds_btb_taken   = fs_to_ds_bus_r(71)
  val ds_btb_en      = fs_to_ds_bus_r(70)
  val ds_icache_miss = fs_to_ds_bus_r(69)
  val ds_excp        = fs_to_ds_bus_r(68)
  val ds_excp_num    = fs_to_ds_bus_r(67 downto 64)
  val ds_inst        = fs_to_ds_bus_r(63 downto 32)
  val ds_pc          = fs_to_ds_bus_r(31 downto 0)

  val rf_we    = io.ws_to_rf_bus(37)
  val rf_waddr = io.ws_to_rf_bus(36 downto 32)
  val rf_wdata = io.ws_to_rf_bus(31 downto 0)

  // instruction fields
  val op_31_26 = ds_inst(31 downto 26)
  val op_25_22 = ds_inst(25 downto 22)
  val op_21_20 = ds_inst(21 downto 20)
  val op_19_15 = ds_inst(19 downto 15)

  val rd = ds_inst(4 downto 0)
  val rj = ds_inst(9 downto 5)
  val rk = ds_inst(14 downto 10)

  val i12 = ds_inst(21 downto 10)
  val i14 = ds_inst(23 downto 10)
  val i20 = ds_inst(24 downto 5)
  val i16 = ds_inst(25 downto 10)
  val i26 = ds_inst(9 downto 0) ## ds_inst(25 downto 10)

  val csr_idx = ds_inst(23 downto 10)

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
  val inst_lu12i_w   = op_31_26_d(0x05) & !ds_inst(25)
  val inst_pcaddi    = op_31_26_d(0x06) & !ds_inst(25)
  val inst_pcaddu12i = op_31_26_d(0x07) & !ds_inst(25)
  val inst_csrxchg   = op_31_26_d(0x01) & !ds_inst(25) & !ds_inst(24) & (!rj_d(0x00) & !rj_d(0x01)) // rj != 0,1
  val inst_ll_w      = op_31_26_d(0x08) & !ds_inst(25) & !ds_inst(24)
  val inst_sc_w      = op_31_26_d(0x08) & !ds_inst(25) &  ds_inst(24)
  val inst_csrrd     = op_31_26_d(0x01) & !ds_inst(25) & !ds_inst(24) & rj_d(0x00)
  val inst_csrwr     = op_31_26_d(0x01) & !ds_inst(25) & !ds_inst(24) & rj_d(0x01)
  val inst_rdcntid_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x18) & rd_d(0x00)
  val inst_rdcntvl_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x18) & rj_d(0x00) & !rd_d(0x00)
  val inst_rdcntvh_w = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x19) & rj_d(0x00)
  val inst_ertn      = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0e) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbsrch   = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0a) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbrd     = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0b) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbwr     = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0c) & rj_d(0x00) & rd_d(0x00)
  val inst_tlbfill   = op_31_26_d(0x01) & op_25_22_d(0x9) & op_21_20_d(0x0) & op_19_15_d(0x10) & rk_d(0x0d) & rj_d(0x00) & rd_d(0x00)
  val inst_cpucfg    = op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x0) & op_19_15_d(0x00) & rk_d(0x1b)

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

  val ds_imm = Mux(need_ui5,     B(0, 27 bits) ## rk,                                B(0, 32 bits)) |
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

  val store_op = inst_st_b | inst_st_h | inst_st_w | (inst_sc_w & io.ds_llbit)

  // {rdcnt_en, rdcnt_result}
  val rdcnt_cat = Mux(inst_rdcntvl_w, True ## io.timer_64(31 downto 0),  B(0, 33 bits)) |
                  Mux(inst_rdcntvh_w, True ## io.timer_64(63 downto 32), B(0, 33 bits)) |
                  Mux(inst_rdcntid_w, True ## io.csr_tid,                B(0, 33 bits))
  val rdcnt_en     = rdcnt_cat(32)
  val rdcnt_result = rdcnt_cat(31 downto 0)

  val csr_data = Mux(rdcnt_en, rdcnt_result,
                 Mux(inst_sc_w, B(0, 31 bits) ## io.ds_llbit, io.rd_csr_data))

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
  u_regfile.io.we    := rf_we
  u_regfile.io.waddr := rf_waddr
  u_regfile.io.wdata := rf_wdata
  io.rf_to_diff := u_regfile.io.rf_o

  val es_dep_need_stall = io.es_to_ds_forward_bus(38)
  val es_forward_enable = io.es_to_ds_forward_bus(37)
  val es_forward_reg    = io.es_to_ds_forward_bus(36 downto 32)
  val es_forward_data   = io.es_to_ds_forward_bus(31 downto 0)

  val ms_dep_need_stall = io.ms_to_ds_forward_bus(38)
  val ms_forward_enable = io.ms_to_ds_forward_bus(37)
  val ms_forward_reg    = io.ms_to_ds_forward_bus(36 downto 32)
  val ms_forward_data   = io.ms_to_ds_forward_bus(31 downto 0)

  val br_need_reg_data = inst_beq ||
                         inst_bne ||
                         inst_blt ||
                         inst_bge ||
                         inst_bltu ||
                         inst_bgeu ||
                         inst_jirl

  // exe stage first forward: {stall, value, value_forward_es}
  val rf1_forward_cat =
    Mux((rf_raddr1 === es_forward_reg) && es_forward_enable && inst_need_rj,
        es_dep_need_stall ## es_forward_data ## es_forward_data,
    Mux((rf_raddr1 === ms_forward_reg) && ms_forward_enable && inst_need_rj,
        (ms_dep_need_stall || br_need_reg_data) ## ms_forward_data ## rf_rdata1,
        False ## rf_rdata1 ## rf_rdata1))
  val rf1_forward_stall   = rf1_forward_cat(64)
  val rj_value            = rf1_forward_cat(63 downto 32)
  val rj_value_forward_es = rf1_forward_cat(31 downto 0)

  val rf2_forward_cat =
    Mux((rf_raddr2 === es_forward_reg) && es_forward_enable && inst_need_rkd,
        es_dep_need_stall ## es_forward_data ## es_forward_data,
    Mux((rf_raddr2 === ms_forward_reg) && ms_forward_enable && inst_need_rkd,
        (ms_dep_need_stall || br_need_reg_data) ## ms_forward_data ## rf_rdata2,
        False ## rf_rdata2 ## rf_rdata2))
  val rf2_forward_stall    = rf2_forward_cat(64)
  val rkd_value            = rf2_forward_cat(63 downto 32)
  val rkd_value_forward_es = rf2_forward_cat(31 downto 0)

  val rj_eq_rd        = rj_value_forward_es === rkd_value_forward_es
  val rj_lt_rd_unsign = rj_value_forward_es.asUInt < rkd_value_forward_es.asUInt // operate "<" has nice timing
  val rj_lt_rd_sign   = Mux(rj_value_forward_es(31) && !rkd_value_forward_es(31), True,
                        Mux(!rj_value_forward_es(31) && rkd_value_forward_es(31), False, rj_lt_rd_unsign))

  val br_taken = (inst_beq && rj_eq_rd
               || inst_bne && !rj_eq_rd
               || inst_blt && rj_lt_rd_sign
               || inst_bge && !rj_lt_rd_sign
               || inst_bltu && rj_lt_rd_unsign
               || inst_bgeu && !rj_lt_rd_unsign
               || inst_jirl
               || inst_bl
               || inst_b
                 ) && ds_valid && !ds_excp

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

  val br_target = Mux(inst_beq || inst_bne || inst_bl || inst_b ||
                      inst_blt || inst_bge || inst_bltu || inst_bgeu,
                      (ds_pc.asUInt + ds_imm.asUInt).asBits, B(0, 32 bits)) |
                  Mux(inst_jirl,
                      (rj_value_forward_es.asUInt + ds_imm.asUInt).asBits, B(0, 32 bits))

  val excp     = Bool()
  val excp_ine = Bool()
  val excp_ipe = Bool()
  excp := excp_ipe | inst_syscall | inst_break | ds_excp | excp_ine | io.has_int
  val excp_num = excp_ipe ## excp_ine ## inst_break ## inst_syscall ## ds_excp_num ## io.has_int

  io.rd_csr_addr := Mux(inst_cpucfg, (rj_value(13 downto 0).asUInt + U(0x00b0, 14 bits)).asBits, csr_idx)

  // when cache operate icache, will refetch inst after this inst.
  val refetch = (inst_tlbwr || inst_tlbfill || inst_tlbrd || inst_invtlb || inst_ibar) && ds_valid // this inst will change addr trans

  val tlb_inst_stall = io.es_tlb_inst_stall || io.ms_tlb_inst_stall || io.ws_tlb_inst_stall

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
  val pipeline_no_empty = io.es_to_ds_valid || io.ms_to_ds_valid || io.ws_to_ds_valid || !io.write_buffer_empty || !io.dcache_empty
  val dbar_stall = inst_dbar && pipeline_no_empty
  val ibar_stall = inst_ibar && pipeline_no_empty

  // pipeline handshake
  val ds_ready_go    = !(rf2_forward_stall || rf1_forward_stall /*|| idle_stall*/ || tlb_inst_stall || ibar_stall || dbar_stall) || excp
  io.ds_allowin     := !ds_valid || ds_ready_go && io.es_allowin
  io.ds_to_es_valid := ds_valid && ds_ready_go

  val flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val fs_excp = io.fs_to_ds_bus(68)

  // btb
  val btb_pre_error_flush        = Bool()
  val btb_pre_error_flush_target = Bits(32 bits)

  // branch slot cancel, need wait next valid inst after branch
  // only valid br_taken sign can generate slot_cancel.
  val branch_slot_cancel = Reg(Bool()) init (False)
  when(flush_sign) {
    // flush signal need flush this buffer
    branch_slot_cancel := False
  } elsewhen (btb_pre_error_flush && io.es_allowin && !io.fs_to_ds_valid) {
    branch_slot_cancel := True
  } elsewhen (branch_slot_cancel && io.fs_to_ds_valid) {
    branch_slot_cancel := False
  }

  // bug1 no reset; branch no delay slot
  when(flush_sign) {
    ds_valid := False
  } otherwise {
    when(io.ds_allowin) { // bug2 ??
      when((btb_pre_error_flush && io.es_allowin) || branch_slot_cancel) {
        ds_valid := False
      } otherwise {
        ds_valid := io.fs_to_ds_valid
      }
    }
  }

  when(io.fs_to_ds_valid && io.ds_allowin) {
    fs_to_ds_bus_r := io.fs_to_ds_bus
  }

  io.btb_operate_en    := ds_valid && ds_ready_go && io.es_allowin && !ds_excp
  io.btb_operate_pc    := ds_pc
  io.btb_pop_ras       := inst_jirl
  io.btb_push_ras      := inst_bl
  val btb_add_entry     = br_to_btb && !ds_btb_en && br_taken
  val btb_delete_entry  = !br_to_btb && ds_btb_en
  val btb_pre_error     = br_to_btb && ds_btb_en && (ds_btb_taken ^ br_taken)
  val btb_target_error  = br_to_btb && ds_btb_en && (ds_btb_taken && br_taken) && (ds_btb_target =/= br_target)
  io.btb_add_entry     := btb_add_entry
  io.btb_delete_entry  := btb_delete_entry
  io.btb_pre_error     := btb_pre_error
  io.btb_target_error  := btb_target_error
  io.btb_pre_right     := br_to_btb && ds_btb_en && !(ds_btb_taken ^ br_taken)
  io.btb_right_orien   := br_taken
  io.btb_right_target  := br_target
  io.btb_operate_index := ds_btb_index

  btb_pre_error_flush        := (btb_add_entry || btb_delete_entry || btb_pre_error || btb_target_error) && ds_valid && ds_ready_go && !ds_excp
  btb_pre_error_flush_target := Mux(br_taken, br_target, (ds_pc.asUInt + U(4, 32 bits)).asBits)

  // difftest
  // ll ldw ldhu ldh ldbu ldb
  val inst_ld_en = B(0, 2 bits) ## inst_ll_w ## inst_ld_w ## inst_ld_hu ## inst_ld_h ## inst_ld_bu ## inst_ld_b
  // sc(llbit = 1) stw sth stb
  val inst_st_en = B(0, 4 bits) ## (io.ds_llbit && inst_sc_w) ## inst_st_w ## inst_st_h ## inst_st_b
  val inst_csr_rstat_en = (inst_csrrd || inst_csrwr || inst_csrxchg) && (csr_idx.asUInt === 5)

  io.br_bus := btb_pre_error_flush ## btb_pre_error_flush_target

  io.ds_to_es_bus := inst_csr_rstat_en ## // 349:349 for difftest
                     inst_st_en ##        // 348:341 for difftest
                     inst_ld_en ##        // 340:333 for difftest
                     (inst_rdcntvl_w | inst_rdcntvh_w | inst_rdcntid_w) ## // 332:332 for difftest
                     io.timer_64 ##       // 331:268 for difftest
                     ds_inst ##           // 267:236 for difftest
                     inst_idle ##         // 235:235
                     btb_pre_error_flush ## // 234:234
                     br_to_btb ##         // 233:233
                     ds_icache_miss ##    // 232:232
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
                     ds_imm ##            // 127:96
                     rj_value ##          // 95 :64
                     rkd_value ##         // 63 :32
                     ds_pc                // 31 :0

  // debug
  io.debug_rf_rdata1 := rf_raddr1.resized
}
