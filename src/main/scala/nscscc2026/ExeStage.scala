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
    val mem_allowin           = in  Bool()
    val exe_allowin           = out Bool()
    // from id
    val id_to_exe_valid       = in  Bool()
    val id_to_exe_bus         = in  Bits(CpuDefs.ID_TO_EXE_BUS_WD bits)
    val id_slot1_valid       = in  Bool()
    val id_slot1_alu_op      = in  Bits(14 bits)
    val id_slot1_src1        = in  Bits(32 bits)
    val id_slot1_src2        = in  Bits(32 bits)
    val id_slot1_gr_we       = in  Bool()
    val id_slot1_dest        = in  Bits(5 bits)
    val id_slot1_inst        = in  Bits(32 bits)
    val id_slot1_pc          = in  Bits(32 bits)
    // to mem
    val exe_to_mem_valid       = out Bool()
    val exe_to_mem_bus         = out Bits(CpuDefs.EXE_TO_MEM_BUS_WD bits)
    val exe_slot1_to_mem_bus   = out Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to id forward path
    val exe_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
    val exe_slot1_to_id_forward_bus = out Bits(CpuDefs.EXE_TO_ID_FORWARD_BUS bits)
    val exe_to_id_valid       = out Bool()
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
    val exe_div_enable        = out Bool()
    val exe_mul_div_sign      = out Bool()
    val exe_rj_value          = out Bits(32 bits)
    val exe_rkd_value         = out Bits(32 bits)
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
    // from mem
    val mem_wr_tlbehi         = in  Bool()
    val mem_flush             = in  Bool()
  }

  // ---------------------------------------------------------------- registers
  val exe_valid       = Reg(Bool()) init False
  val id_to_exe_bus_r = Reg(Bits(CpuDefs.ID_TO_EXE_BUS_WD bits))
  val exe_slot1_valid = Reg(Bool()) init False
  val exe_slot1_alu_op = Reg(Bits(14 bits)) init 0
  val exe_slot1_src1   = Reg(Bits(32 bits)) init 0
  val exe_slot1_src2   = Reg(Bits(32 bits)) init 0
  val exe_slot1_gr_we  = Reg(Bool()) init False
  val exe_slot1_dest   = Reg(Bits(5 bits)) init 0
  val exe_slot1_inst   = Reg(Bits(32 bits)) init 0
  val exe_slot1_pc     = Reg(Bits(32 bits)) init 0

  val r = id_to_exe_bus_r

  // ------------------------------------------------ unpack id_to_exe_bus_r
  val exe_btb_target     = r(399 downto 368)
  val exe_btb_index      = r(367 downto 361)
  val exe_btb_taken      = r(360)
  val exe_btb_en         = r(359)
  val exe_bru_op         = r(358 downto 350)
  val exe_csr_rstat_en   = r(349)                // 349:349  difftest
  val exe_inst_st_en     = r(348 downto 341)     // 348:341  difftest
  val exe_inst_ld_en     = r(340 downto 333)     // 340:333  difftest
  val exe_cnt_inst       = r(332)                // 332:332  difftest
  val exe_timer_64       = r(331 downto 268)     // 331:268  difftest
  val exe_inst           = r(267 downto 236)     // 267:236  difftest
  val exe_idle           = r(235)
  val exe_br_pre_error   = r(234)
  val exe_br_pre         = r(233)
  val exe_icache_miss    = r(232)
  val exe_br_inst        = r(231)
  val exe_preld          = r(230)
  val exe_cacop          = r(229)
  val exe_mem_sign_exted = r(228)
  val exe_invtlb         = r(227)
  val exe_tlbrd          = r(226)
  val exe_refetch        = r(225)
  val exe_tlbfill        = r(224)
  val exe_tlbwr          = r(223)
  val exe_tlbsrch        = r(222)
  val exe_sc_w           = r(221)
  val exe_ll_w           = r(220)
  val exe_excp_num       = r(219 downto 211)     // 9 bits
  val exe_csr_mask       = r(210)
  val exe_csr_we         = r(209)
  val exe_csr_idx        = r(208 downto 195)     // 14 bits
  val exe_res_from_csr   = r(194)
  val exe_csr_data       = r(193 downto 162)     // 32 bits
  val exe_ertn           = r(161)
  val exe_excp           = r(160)
  val exe_mem_size       = r(159 downto 158)     // 2 bits
  val exe_mul_div_op     = r(157 downto 154)     // 4 bits
  val exe_mul_div_sign   = r(153)
  val exe_alu_op         = r(152 downto 139)     // 14 bits
  val exe_load_op        = r(138)
  val exe_src1_is_pc     = r(137)
  val exe_src2_is_imm    = r(136)
  val exe_src2_is_4      = r(135)
  val exe_gr_we          = r(134)
  val exe_store_op       = r(133)
  val exe_dest           = r(132 downto 128)     // 5 bits
  val exe_imm            = r(127 downto 96)      // 32 bits
  val exe_rj_value       = r(95 downto 64)       // 32 bits
  val exe_rkd_value      = r(63 downto 32)       // 32 bits
  val exe_pc             = r(31 downto 0)        // 32 bits

  // ---------------------------------------------------------- combinational
  val exe_flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  // alu source select
  val exe_alu_src1 = Mux(exe_src1_is_pc, exe_pc, exe_rj_value)
  val exe_alu_src2 = Mux(exe_src2_is_imm, exe_imm, Mux(exe_src2_is_4, B(4, 32 bits), exe_rkd_value))

  // div/mul enables
  val exe_div_enable = (exe_mul_div_op(2) | exe_mul_div_op(3)) & exe_valid
  val exe_mul_enable = exe_mul_div_op(0) | exe_mul_div_op(1)
  val div_stall     = exe_div_enable & ~io.div_complete

  // alu instance (io names match alu.v ports exactly)
  val u_alu = Alu()
  u_alu.io.alu_op   := exe_alu_op
  u_alu.io.alu_src1 := exe_alu_src1
  u_alu.io.alu_src2 := exe_alu_src2
  val exe_alu_result = u_alu.io.alu_result

  val u_alu_slot1 = Alu()
  u_alu_slot1.io.alu_op   := exe_slot1_alu_op
  u_alu_slot1.io.alu_src1 := exe_slot1_src1
  u_alu_slot1.io.alu_src2 := exe_slot1_src2
  val exe_slot1_result = u_alu_slot1.io.alu_result

  val exe_csr_data_w = exe_csr_data // alias for readability

  val exe_result = Mux(exe_res_from_csr, exe_csr_data, exe_alu_result)

  // forward path
  val dest_zero      = exe_dest === B"5'b00000"
  val forward_enable = exe_gr_we & ~dest_zero & exe_valid
  val dep_need_stall = exe_load_op | exe_div_enable | exe_mul_enable

  // csr mask
  val csr_mask_result = (exe_rj_value & exe_rkd_value) | (~exe_rj_value & exe_csr_data)
  val exe_csr_result   = Mux(exe_csr_mask, csr_mask_result, exe_rkd_value)

  val u_agu = Agu()
  u_agu.io.addr_src1  := exe_alu_src1
  u_agu.io.addr_src2  := exe_alu_src2
  u_agu.io.store_data := exe_rkd_value
  u_agu.io.mem_size   := exe_mem_size
  u_agu.io.load_op    := exe_load_op
  u_agu.io.store_op   := exe_store_op
  u_agu.io.tlbsrch    := exe_tlbsrch
  u_agu.io.csr_vppn   := io.csr_vppn

  // exception
  val access_mem = u_agu.io.access_mem
  val error_va   = u_agu.io.error_va
  val excp_ale   = u_agu.io.excp_ale
  val excp       = exe_excp || excp_ale
  val excp_num   = excp_ale ## exe_excp_num          // 10 bits

  // dcache request enable
  val dcache_req_or_inst_en = exe_valid && !excp && io.mem_allowin && !exe_flush_sign && !io.mem_flush
  u_agu.io.req_en := dcache_req_or_inst_en

  // cache ins
  val cacop_op      = exe_dest
  val icacop_inst   = exe_cacop && (cacop_op(2 downto 0) === B"3'b000")
  val icacop_op_en  = icacop_inst && dcache_req_or_inst_en
  val dcacop_inst   = exe_cacop && (cacop_op(2 downto 0) === B"3'b001")
  val dcacop_op_en  = dcacop_inst && dcache_req_or_inst_en
  val cacop_op_mode = cacop_op(4 downto 3)

  val icacop_inst_stall = icacop_op_en && !io.icache_unbusy

  // preld ins
  val preld_hint = exe_dest
  val preld_inst = exe_preld && ((preld_hint === B(0, 5 bits)) || (preld_hint === B(8, 5 bits)))
  val preld_en   = preld_inst && dcache_req_or_inst_en

  val tlbsrch_stall = exe_tlbsrch && io.mem_wr_tlbehi

  // ready/allow
  val exe_ready_go = (!div_stall && ((dcache_req_or_inst_en && io.data_addr_ok) ||
                     !(access_mem || dcacop_inst || preld_inst)) && !tlbsrch_stall && !icacop_inst_stall) || excp
  val exe_allowin     = !exe_valid || exe_ready_go && io.mem_allowin
  val exe_to_mem_valid = exe_valid && exe_ready_go

  val u_bru = Bru()
  u_bru.io.valid       := exe_to_mem_valid && io.mem_allowin && !excp
  u_bru.io.op          := exe_bru_op
  u_bru.io.pc          := exe_pc
  u_bru.io.imm         := exe_imm
  u_bru.io.rj_value    := exe_rj_value
  u_bru.io.rkd_value   := exe_rkd_value
  u_bru.io.pred_en     := exe_btb_en
  u_bru.io.pred_taken  := exe_btb_taken
  u_bru.io.pred_target := exe_btb_target
  u_bru.io.pred_index  := exe_btb_index

  // data cache signals
  val data_valid = u_agu.io.data_valid
  val data_addr  = u_agu.io.addr
  val data_wdata = u_agu.io.data_wdata

  // invtlb fields
  val exe_invtlb_asid = exe_rj_value(9 downto 0)     // 10 bits
  val exe_invtlb_vpn  = exe_rkd_value(31 downto 13)  // 19 bits

  // ------------------------------------------------------------ exe_to_mem_bus
  io.exe_to_mem_bus := exe_csr_data      ##  // 424:393
                     exe_csr_rstat_en  ##  // 392:392
                     data_wdata       ##  // 391:360
                     exe_inst_st_en    ##  // 359:352
                     data_addr        ##  // 351:320
                     exe_inst_ld_en    ##  // 319:312
                     exe_cnt_inst      ##  // 311:311
                     exe_timer_64      ##  // 310:247
                     exe_inst          ##  // 246:215
                     error_va         ##  // 214:183
                     exe_idle          ##  // 182:182
                     exe_cacop         ##  // 181:181
                     preld_inst       ##  // 180:180
                     u_bru.io.flush   ##  // 179:179
                     u_bru.io.br_inst ##  // 178:178
                     exe_icache_miss   ##  // 177:177
                     u_bru.io.br_inst ##  // 176:176
                     icacop_op_en     ##  // 175:175
                     exe_mem_sign_exted##  // 174:174
                     exe_invtlb_vpn    ##  // 173:155
                     exe_invtlb_asid   ##  // 154:145
                     exe_invtlb        ##  // 144:144
                     exe_tlbrd         ##  // 143:143
                     exe_refetch       ##  // 142:142
                     exe_tlbfill       ##  // 141:141
                     exe_tlbwr         ##  // 140:140
                     exe_tlbsrch       ##  // 139:139
                     exe_store_op      ##  // 138:138
                     exe_sc_w          ##  // 137:137
                     exe_ll_w          ##  // 136:136
                     excp_num         ##  // 135:126
                     exe_csr_we        ##  // 125:125
                     exe_csr_idx       ##  // 124:111
                     exe_csr_result    ##  // 110:79
                     exe_ertn          ##  // 78:78
                     excp             ##  // 77:77
                     exe_mem_size      ##  // 76:75
                     exe_mul_div_op    ##  // 74:71
                     exe_load_op       ##  // 70:70
                     exe_gr_we         ##  // 69:69
                     exe_dest          ##  // 68:64
                     exe_result       ##  // 63:32
                     exe_pc                // 31:0

  // -------------------------------------------------- exe_to_id_forward_bus
  io.exe_to_id_forward_bus := dep_need_stall ##  // 38:38
                             forward_enable ##  // 37:37
                             exe_dest        ##  // 36:32
                             exe_result         // 31:0

  val slot1_dest_zero = exe_slot1_dest === B"5'b00000"
  val slot1_forward_enable = exe_slot1_gr_we && !slot1_dest_zero && exe_slot1_valid && exe_valid
  io.exe_slot1_to_id_forward_bus := False ## slot1_forward_enable ## exe_slot1_dest ## exe_slot1_result
  io.exe_slot1_to_mem_bus := exe_slot1_valid ## exe_slot1_gr_we ## exe_slot1_dest ## exe_slot1_result ## exe_slot1_inst ## exe_slot1_pc

  // -------------------------------------------------------------- registers
  when(exe_flush_sign) {
    exe_valid := False
    exe_slot1_valid := False
  } elsewhen (exe_allowin) {
    exe_valid := io.id_to_exe_valid
    exe_slot1_valid := io.id_to_exe_valid && io.id_slot1_valid
  }

  when(io.id_to_exe_valid && exe_allowin) {
    id_to_exe_bus_r := io.id_to_exe_bus
    exe_slot1_alu_op := io.id_slot1_alu_op
    exe_slot1_src1   := io.id_slot1_src1
    exe_slot1_src2   := io.id_slot1_src2
    exe_slot1_gr_we  := io.id_slot1_gr_we
    exe_slot1_dest   := io.id_slot1_dest
    exe_slot1_inst   := io.id_slot1_inst
    exe_slot1_pc     := io.id_slot1_pc
  }

  // ------------------------------------------------------------ io outputs
  io.exe_allowin      := exe_allowin
  io.exe_to_mem_valid  := exe_to_mem_valid
  io.exe_to_id_valid  := exe_valid
  io.exe_div_enable   := exe_div_enable
  io.exe_mul_div_sign := exe_mul_div_sign
  io.exe_rj_value     := exe_rj_value
  io.exe_rkd_value    := exe_rkd_value
  io.tlb_inst_stall  := (exe_tlbsrch || exe_tlbrd) && exe_valid
  io.icacop_op_en    := icacop_op_en
  io.dcacop_op_en    := dcacop_op_en
  io.cacop_op_mode   := cacop_op_mode
  io.preld_hint      := preld_hint
  io.preld_en        := preld_en
  io.data_valid      := data_valid
  io.data_op         := exe_store_op && !exe_cacop && !exe_preld
  io.data_size       := u_agu.io.data_size
  io.data_wstrb      := u_agu.io.data_wstrb
  io.data_wdata      := u_agu.io.data_wdata
  io.data_addr       := data_addr
  io.data_fetch      := (data_valid || dcacop_inst || preld_en) && io.data_addr_ok ||
                        ((icacop_inst || exe_tlbsrch) && exe_ready_go && io.mem_allowin)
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
