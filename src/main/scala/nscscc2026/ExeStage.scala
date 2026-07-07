package nscscc2026

import spinal.core._

/** 1:1 port of exe_stage.v (openLA500 LoongArch32R). DIFFTEST_EN code omitted;
  * the difftest fields that live inside the fixed-width inter-stage buses are kept
  * as pure pass-through slices so the bus bit layout is preserved exactly. */
case class ExeStage() extends Component {
  setDefinitionName("exe_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val ms_allowin           = in  Bool()
    val es_allowin           = out Bool()
    // from ds
    val ds_to_es_valid       = in  Bool()
    val ds_to_es_bus         = in  Bits(CpuDefs.DS_TO_ES_BUS_WD bits)
    val ds_slot1_valid       = in  Bool()
    val ds_slot1_alu_op      = in  Bits(14 bits)
    val ds_slot1_src1        = in  Bits(32 bits)
    val ds_slot1_src2        = in  Bits(32 bits)
    val ds_slot1_gr_we       = in  Bool()
    val ds_slot1_dest        = in  Bits(5 bits)
    val ds_slot1_inst        = in  Bits(32 bits)
    val ds_slot1_pc          = in  Bits(32 bits)
    // to ms
    val es_to_ms_valid       = out Bool()
    val es_to_ms_bus         = out Bits(CpuDefs.ES_TO_MS_BUS_WD bits)
    val es_slot1_to_ms_bus   = out Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to ds forward path
    val es_to_ds_forward_bus = out Bits(CpuDefs.ES_TO_DS_FORWARD_BUS bits)
    val es_slot1_to_ds_forward_bus = out Bits(CpuDefs.ES_TO_DS_FORWARD_BUS bits)
    val es_to_ds_valid       = out Bool()
    // to if / btb
    val br_bus               = out Bits(CpuDefs.BR_BUS_WD bits)
    val btb_operate_en       = out Bool()
    val btb_pop_ras          = out Bool()
    val btb_push_ras         = out Bool()
    val btb_add_entry        = out Bool()
    val btb_delete_entry     = out Bool()
    val btb_pre_error        = out Bool()
    val btb_pre_right        = out Bool()
    val btb_target_error     = out Bool()
    val btb_right_orien      = out Bool()
    val btb_right_target     = out Bits(32 bits)
    val btb_operate_pc       = out Bits(32 bits)
    val btb_operate_index    = out Bits(CpuDefs.BTB_INDEX_WD bits)
    // div_mul
    val es_div_enable        = out Bool()
    val es_mul_div_sign      = out Bool()
    val es_rj_value          = out Bits(32 bits)
    val es_rkd_value         = out Bits(32 bits)
    val div_complete         = in  Bool()
    // exception
    val excp_flush           = in  Bool()
    val ertn_flush           = in  Bool()
    val refetch_flush        = in  Bool()
    val icacop_flush         = in  Bool()
    // idle
    val idle_flush           = in  Bool()
    // tlb/cache ins
    val tlb_inst_stall       = out Bool()
    // cache ins
    val icacop_op_en         = out Bool()
    val dcacop_op_en         = out Bool()
    val cacop_op_mode        = out Bits(2 bits)
    // from icache
    val icache_unbusy        = in  Bool()
    // preld ins
    val preld_hint           = out Bits(5 bits)
    val preld_en             = out Bool()
    // data cache interface
    val data_valid           = out Bool()
    val data_op              = out Bool()
    val data_size            = out Bits(3 bits)
    val data_wstrb           = out Bits(4 bits)
    val data_wdata           = out Bits(32 bits)
    val data_addr_ok         = in  Bool()
    // from csr
    val csr_vppn             = in  Bits(19 bits)
    // to addr trans
    val data_addr            = out Bits(32 bits)
    val data_fetch           = out Bool()
    // from ms
    val ms_wr_tlbehi         = in  Bool()
    val ms_flush             = in  Bool()
  }

  // ---------------------------------------------------------------- registers
  val es_valid       = Reg(Bool()) init False
  val ds_to_es_bus_r = Reg(Bits(CpuDefs.DS_TO_ES_BUS_WD bits))
  val es_slot1_valid = Reg(Bool()) init False
  val es_slot1_alu_op = Reg(Bits(14 bits)) init 0
  val es_slot1_src1   = Reg(Bits(32 bits)) init 0
  val es_slot1_src2   = Reg(Bits(32 bits)) init 0
  val es_slot1_gr_we  = Reg(Bool()) init False
  val es_slot1_dest   = Reg(Bits(5 bits)) init 0
  val es_slot1_inst   = Reg(Bits(32 bits)) init 0
  val es_slot1_pc     = Reg(Bits(32 bits)) init 0

  val r = ds_to_es_bus_r

  // ------------------------------------------------ unpack ds_to_es_bus_r
  val es_btb_target     = r(399 downto 368)
  val es_btb_index      = r(367 downto 361)
  val es_btb_taken      = r(360)
  val es_btb_en         = r(359)
  val es_bru_op         = r(358 downto 350)
  val es_csr_rstat_en   = r(349)                // 349:349  difftest
  val es_inst_st_en     = r(348 downto 341)     // 348:341  difftest
  val es_inst_ld_en     = r(340 downto 333)     // 340:333  difftest
  val es_cnt_inst       = r(332)                // 332:332  difftest
  val es_timer_64       = r(331 downto 268)     // 331:268  difftest
  val es_inst           = r(267 downto 236)     // 267:236  difftest
  val es_idle           = r(235)
  val es_br_pre_error   = r(234)
  val es_br_pre         = r(233)
  val es_icache_miss    = r(232)
  val es_br_inst        = r(231)
  val es_preld          = r(230)
  val es_cacop          = r(229)
  val es_mem_sign_exted = r(228)
  val es_invtlb         = r(227)
  val es_tlbrd          = r(226)
  val es_refetch        = r(225)
  val es_tlbfill        = r(224)
  val es_tlbwr          = r(223)
  val es_tlbsrch        = r(222)
  val es_sc_w           = r(221)
  val es_ll_w           = r(220)
  val es_excp_num       = r(219 downto 211)     // 9 bits
  val es_csr_mask       = r(210)
  val es_csr_we         = r(209)
  val es_csr_idx        = r(208 downto 195)     // 14 bits
  val es_res_from_csr   = r(194)
  val es_csr_data       = r(193 downto 162)     // 32 bits
  val es_ertn           = r(161)
  val es_excp           = r(160)
  val es_mem_size       = r(159 downto 158)     // 2 bits
  val es_mul_div_op     = r(157 downto 154)     // 4 bits
  val es_mul_div_sign   = r(153)
  val es_alu_op         = r(152 downto 139)     // 14 bits
  val es_load_op        = r(138)
  val es_src1_is_pc     = r(137)
  val es_src2_is_imm    = r(136)
  val es_src2_is_4      = r(135)
  val es_gr_we          = r(134)
  val es_store_op       = r(133)
  val es_dest           = r(132 downto 128)     // 5 bits
  val es_imm            = r(127 downto 96)      // 32 bits
  val es_rj_value       = r(95 downto 64)       // 32 bits
  val es_rkd_value      = r(63 downto 32)       // 32 bits
  val es_pc             = r(31 downto 0)        // 32 bits

  // ---------------------------------------------------------- combinational
  val es_flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  // alu source select
  val es_alu_src1 = Mux(es_src1_is_pc, es_pc, es_rj_value)
  val es_alu_src2 = Mux(es_src2_is_imm, es_imm, Mux(es_src2_is_4, B(4, 32 bits), es_rkd_value))

  // div/mul enables
  val es_div_enable = (es_mul_div_op(2) | es_mul_div_op(3)) & es_valid
  val es_mul_enable = es_mul_div_op(0) | es_mul_div_op(1)
  val div_stall     = es_div_enable & ~io.div_complete

  // alu instance (io names match alu.v ports exactly)
  val u_alu = Alu()
  u_alu.io.alu_op   := es_alu_op
  u_alu.io.alu_src1 := es_alu_src1
  u_alu.io.alu_src2 := es_alu_src2
  val es_alu_result = u_alu.io.alu_result

  val u_flu = Flu()
  u_flu.io.flu_op   := B(0, 2 bits) ## es_alu_op
  u_flu.io.flu_src1 := es_alu_src1
  u_flu.io.flu_src2 := es_alu_src2
  val es_flu_result = u_flu.io.flu_result

  val u_alu_slot1 = Alu()
  u_alu_slot1.io.alu_op   := es_slot1_alu_op
  u_alu_slot1.io.alu_src1 := es_slot1_src1
  u_alu_slot1.io.alu_src2 := es_slot1_src2
  val es_slot1_result = u_alu_slot1.io.alu_result

  val es_csr_data_w = es_csr_data // alias for readability

  val exe_result = Mux(es_res_from_csr, es_csr_data, es_alu_result)

  // forward path
  val dest_zero      = es_dest === B"5'b00000"
  val forward_enable = es_gr_we & ~dest_zero & es_valid
  val dep_need_stall = es_load_op | es_div_enable | es_mul_enable

  // csr mask
  val csr_mask_result = (es_rj_value & es_rkd_value) | (~es_rj_value & es_csr_data)
  val es_csr_result   = Mux(es_csr_mask, csr_mask_result, es_rkd_value)

  val u_agu = Agu()
  u_agu.io.addr_src1  := es_alu_src1
  u_agu.io.addr_src2  := es_alu_src2
  u_agu.io.store_data := es_rkd_value
  u_agu.io.mem_size   := es_mem_size
  u_agu.io.load_op    := es_load_op
  u_agu.io.store_op   := es_store_op
  u_agu.io.tlbsrch    := es_tlbsrch
  u_agu.io.csr_vppn   := io.csr_vppn

  // exception
  val access_mem = u_agu.io.access_mem
  val error_va   = u_agu.io.error_va
  val excp_ale   = u_agu.io.excp_ale
  val excp       = es_excp || excp_ale
  val excp_num   = excp_ale ## es_excp_num          // 10 bits

  // dcache request enable
  val dcache_req_or_inst_en = es_valid && !excp && io.ms_allowin && !es_flush_sign && !io.ms_flush
  u_agu.io.req_en := dcache_req_or_inst_en

  // cache ins
  val cacop_op      = es_dest
  val icacop_inst   = es_cacop && (cacop_op(2 downto 0) === B"3'b000")
  val icacop_op_en  = icacop_inst && dcache_req_or_inst_en
  val dcacop_inst   = es_cacop && (cacop_op(2 downto 0) === B"3'b001")
  val dcacop_op_en  = dcacop_inst && dcache_req_or_inst_en
  val cacop_op_mode = cacop_op(4 downto 3)

  val icacop_inst_stall = icacop_op_en && !io.icache_unbusy

  // preld ins
  val preld_hint = es_dest
  val preld_inst = es_preld && ((preld_hint === B(0, 5 bits)) || (preld_hint === B(8, 5 bits)))
  val preld_en   = preld_inst && dcache_req_or_inst_en

  val tlbsrch_stall = es_tlbsrch && io.ms_wr_tlbehi

  // ready/allow
  val es_ready_go = (!div_stall && ((dcache_req_or_inst_en && io.data_addr_ok) ||
                     !(access_mem || dcacop_inst || preld_inst)) && !tlbsrch_stall && !icacop_inst_stall) || excp
  val es_allowin     = !es_valid || es_ready_go && io.ms_allowin
  val es_to_ms_valid = es_valid && es_ready_go

  val u_bru = Bru()
  u_bru.io.valid       := es_to_ms_valid && io.ms_allowin && !excp
  u_bru.io.op          := es_bru_op
  u_bru.io.pc          := es_pc
  u_bru.io.imm         := es_imm
  u_bru.io.rj_value    := es_rj_value
  u_bru.io.rkd_value   := es_rkd_value
  u_bru.io.pred_en     := es_btb_en
  u_bru.io.pred_taken  := es_btb_taken
  u_bru.io.pred_target := es_btb_target
  u_bru.io.pred_index  := es_btb_index

  // data cache signals
  val data_valid = u_agu.io.data_valid
  val data_addr  = u_agu.io.addr
  val data_wdata = u_agu.io.data_wdata

  // invtlb fields
  val es_invtlb_asid = es_rj_value(9 downto 0)     // 10 bits
  val es_invtlb_vpn  = es_rkd_value(31 downto 13)  // 19 bits

  // ------------------------------------------------------------ es_to_ms_bus
  io.es_to_ms_bus := es_csr_data      ##  // 424:393
                     es_csr_rstat_en  ##  // 392:392
                     data_wdata       ##  // 391:360
                     es_inst_st_en    ##  // 359:352
                     data_addr        ##  // 351:320
                     es_inst_ld_en    ##  // 319:312
                     es_cnt_inst      ##  // 311:311
                     es_timer_64      ##  // 310:247
                     es_inst          ##  // 246:215
                     error_va         ##  // 214:183
                     es_idle          ##  // 182:182
                     es_cacop         ##  // 181:181
                     preld_inst       ##  // 180:180
                     u_bru.io.flush   ##  // 179:179
                     u_bru.io.br_inst ##  // 178:178
                     es_icache_miss   ##  // 177:177
                     u_bru.io.br_inst ##  // 176:176
                     icacop_op_en     ##  // 175:175
                     es_mem_sign_exted##  // 174:174
                     es_invtlb_vpn    ##  // 173:155
                     es_invtlb_asid   ##  // 154:145
                     es_invtlb        ##  // 144:144
                     es_tlbrd         ##  // 143:143
                     es_refetch       ##  // 142:142
                     es_tlbfill       ##  // 141:141
                     es_tlbwr         ##  // 140:140
                     es_tlbsrch       ##  // 139:139
                     es_store_op      ##  // 138:138
                     es_sc_w          ##  // 137:137
                     es_ll_w          ##  // 136:136
                     excp_num         ##  // 135:126
                     es_csr_we        ##  // 125:125
                     es_csr_idx       ##  // 124:111
                     es_csr_result    ##  // 110:79
                     es_ertn          ##  // 78:78
                     excp             ##  // 77:77
                     es_mem_size      ##  // 76:75
                     es_mul_div_op    ##  // 74:71
                     es_load_op       ##  // 70:70
                     es_gr_we         ##  // 69:69
                     es_dest          ##  // 68:64
                     exe_result       ##  // 63:32
                     es_pc                // 31:0

  // -------------------------------------------------- es_to_ds_forward_bus
  io.es_to_ds_forward_bus := dep_need_stall ##  // 38:38
                             forward_enable ##  // 37:37
                             es_dest        ##  // 36:32
                             exe_result         // 31:0

  val slot1_dest_zero = es_slot1_dest === B"5'b00000"
  val slot1_forward_enable = es_slot1_gr_we && !slot1_dest_zero && es_slot1_valid && es_valid
  io.es_slot1_to_ds_forward_bus := False ## slot1_forward_enable ## es_slot1_dest ## es_slot1_result
  io.es_slot1_to_ms_bus := es_slot1_valid ## es_slot1_gr_we ## es_slot1_dest ## es_slot1_result ## es_slot1_inst ## es_slot1_pc

  // -------------------------------------------------------------- registers
  when(es_flush_sign) {
    es_valid := False
    es_slot1_valid := False
  } elsewhen (es_allowin) {
    es_valid := io.ds_to_es_valid
    es_slot1_valid := io.ds_to_es_valid && io.ds_slot1_valid
  }

  when(io.ds_to_es_valid && es_allowin) {
    ds_to_es_bus_r := io.ds_to_es_bus
    es_slot1_alu_op := io.ds_slot1_alu_op
    es_slot1_src1   := io.ds_slot1_src1
    es_slot1_src2   := io.ds_slot1_src2
    es_slot1_gr_we  := io.ds_slot1_gr_we
    es_slot1_dest   := io.ds_slot1_dest
    es_slot1_inst   := io.ds_slot1_inst
    es_slot1_pc     := io.ds_slot1_pc
  }

  // ------------------------------------------------------------ io outputs
  io.es_allowin      := es_allowin
  io.es_to_ms_valid  := es_to_ms_valid
  io.es_to_ds_valid  := es_valid
  io.es_div_enable   := es_div_enable
  io.es_mul_div_sign := es_mul_div_sign
  io.es_rj_value     := es_rj_value
  io.es_rkd_value    := es_rkd_value
  io.tlb_inst_stall  := (es_tlbsrch || es_tlbrd) && es_valid
  io.icacop_op_en    := icacop_op_en
  io.dcacop_op_en    := dcacop_op_en
  io.cacop_op_mode   := cacop_op_mode
  io.preld_hint      := preld_hint
  io.preld_en        := preld_en
  io.data_valid      := data_valid
  io.data_op         := es_store_op && !es_cacop && !es_preld
  io.data_size       := u_agu.io.data_size
  io.data_wstrb      := u_agu.io.data_wstrb
  io.data_wdata      := u_agu.io.data_wdata
  io.data_addr       := data_addr
  io.data_fetch      := (data_valid || dcacop_inst || preld_en) && io.data_addr_ok ||
                        ((icacop_inst || es_tlbsrch) && es_ready_go && io.ms_allowin)
  io.br_bus              := u_bru.io.flush ## u_bru.io.flush_target
  io.btb_operate_en      := u_bru.io.btb_operate_en
  io.btb_operate_pc      := u_bru.io.btb_operate_pc
  io.btb_operate_index   := u_bru.io.btb_operate_index
  io.btb_pop_ras         := u_bru.io.btb_pop_ras
  io.btb_push_ras        := u_bru.io.btb_push_ras
  io.btb_add_entry       := u_bru.io.btb_add_entry
  io.btb_delete_entry    := u_bru.io.btb_delete_entry
  io.btb_pre_error       := u_bru.io.btb_pre_error
  io.btb_pre_right       := u_bru.io.btb_pre_right
  io.btb_target_error    := u_bru.io.btb_target_error
  io.btb_right_orien     := u_bru.io.btb_right_orien
  io.btb_right_target    := u_bru.io.btb_right_target
}
