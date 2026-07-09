package nscscc2026

import spinal.core._

case class WbStage() extends Component {
  setDefinitionName("wb_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val ws_allowin        = out Bool ()
    // from ms
    val ms_to_ws_valid    = in Bool ()
    val ms_to_ws_bus      = in Bits (CpuDefs.MS_TO_WS_BUS_WD bits)
    val ms_slot1_to_ws_bus = in Bits (CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to rf: for write back
    val ws_to_rf_bus      = out Bits (CpuDefs.WS_TO_RF_BUS_WD bits)
    val ws_to_rf_bus2     = out Bits (CpuDefs.WS_TO_RF_BUS_WD bits)
    // to ds
    val ws_to_ds_valid    = out Bool ()
    // exception
    val csr_era           = out Bits (32 bits)
    val csr_esubcode      = out Bits (9 bits)
    val csr_ecode         = out Bits (6 bits)
    val excp_flush        = out Bool ()
    val ertn_flush        = out Bool ()
    val refetch_flush     = out Bool ()
    val icacop_flush      = out Bool ()
    val csr_wr_en         = out Bool ()
    val wr_csr_addr       = out Bits (14 bits)
    val wr_csr_data       = out Bits (32 bits)
    val va_error          = out Bool ()
    val bad_va            = out Bits (32 bits)
    val excp_tlbrefill    = out Bool ()
    val excp_tlb          = out Bool ()
    val excp_tlb_vppn     = out Bits (19 bits)
    // idle
    val idle_flush        = out Bool ()
    // llbit
    val ws_llbit_set      = out Bool ()
    val ws_llbit          = out Bool ()
    val ws_lladdr_set     = out Bool ()
    val ws_lladdr         = out Bits (28 bits)
    // tlb ins
    val tlb_inst_stall    = out Bool ()
    val tlbsrch_en        = out Bool ()
    val tlbsrch_found     = out Bool ()
    val tlbsrch_index     = out Bits (5 bits)
    val tlbfill_en        = out Bool ()
    val tlbwr_en          = out Bool ()
    val tlbrd_en          = out Bool ()
    val invtlb_en         = out Bool ()
    val invtlb_asid       = out Bits (10 bits)
    val invtlb_vpn        = out Bits (19 bits)
    val invtlb_op         = out Bits (5 bits)
    // to perf_counter
    val real_valid        = out Bool ()
    val real_br_inst      = out Bool ()
    val real_icache_miss  = out Bool ()
    val real_dcache_miss  = out Bool ()
    val real_mem_inst     = out Bool ()
    val real_br_pre       = out Bool ()
    val real_br_pre_error = out Bool ()
    val real_valid2       = out Bool ()
    // debug
    val debug_ws_valid    = out Bool ()
    val debug_break_point = in Bool ()
    // trace debug interface
    val debug_wb_pc       = out Bits (32 bits)
    val debug_wb_rf_wen   = out Bits (4 bits)
    val debug_wb_rf_wnum  = out Bits (5 bits)
    val debug_wb_rf_wdata = out Bits (32 bits)
    val debug_wb_inst     = out Bits (32 bits)
    val debug1_wb_pc       = out Bits (32 bits)
    val debug1_wb_rf_wen   = out Bits (4 bits)
    val debug1_wb_rf_wnum  = out Bits (5 bits)
    val debug1_wb_rf_wdata = out Bits (32 bits)
    val debug1_wb_inst     = out Bits (32 bits)
    // difftest
    val ws_valid_diff        = out Bool ()
    val ws_cnt_inst_diff     = out Bool ()
    val ws_timer_64_diff     = out Bits (64 bits)
    val ws_inst_ld_en_diff   = out Bits (8 bits)
    val ws_ld_paddr_diff     = out Bits (32 bits)
    val ws_ld_vaddr_diff     = out Bits (32 bits)
    val ws_inst_st_en_diff   = out Bits (8 bits)
    val ws_st_paddr_diff     = out Bits (32 bits)
    val ws_st_vaddr_diff     = out Bits (32 bits)
    val ws_st_data_diff      = out Bits (32 bits)
    val ws_csr_rstat_en_diff = out Bool ()
    val ws_csr_data_diff     = out Bits (32 bits)
  }

  val ws_valid    = Reg(Bool()) init (False)
  val ws_ready_go = Bool()

  val flush_sign = Bool()

  val ms_to_ws_bus_r = Reg(Bits(CpuDefs.MS_TO_WS_BUS_WD bits))
  val ms_slot1_to_ws_bus_r = Reg(Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)) init 0

  // field extraction from ms_to_ws_bus_r (bit layout identical to Verilog)
  val ws_csr_data     = ms_to_ws_bus_r(492 downto 461) // for difftest
  val ws_csr_rstat_en = ms_to_ws_bus_r(460)            // for difftest
  val ws_st_data      = ms_to_ws_bus_r(459 downto 428) // for difftest
  val ws_inst_st_en   = ms_to_ws_bus_r(427 downto 420) // for difftest
  val ws_ld_vaddr     = ms_to_ws_bus_r(419 downto 388) // for difftest
  val ws_ld_paddr     = ms_to_ws_bus_r(387 downto 356) // for difftest
  val ws_inst_ld_en   = ms_to_ws_bus_r(355 downto 348) // for difftest
  val ws_cnt_inst     = ms_to_ws_bus_r(347)            // for difftest
  val ws_timer_64     = ms_to_ws_bus_r(346 downto 283) // for difftest
  val ws_inst         = ms_to_ws_bus_r(282 downto 251)
  val ws_data_uc      = ms_to_ws_bus_r(250)
  val ws_paddr        = ms_to_ws_bus_r(249 downto 218)
  val ws_idle         = ms_to_ws_bus_r(217)
  val ws_br_pre_error = ms_to_ws_bus_r(216)
  val ws_br_pre       = ms_to_ws_bus_r(215)
  val ws_dcache_miss  = ms_to_ws_bus_r(214)
  val ws_access_mem   = ms_to_ws_bus_r(213)
  val ws_icache_miss  = ms_to_ws_bus_r(212)
  val ws_br_inst      = ms_to_ws_bus_r(211)
  val ws_icacop_op_en = ms_to_ws_bus_r(210)
  io.invtlb_vpn      := ms_to_ws_bus_r(209 downto 191)
  io.invtlb_asid     := ms_to_ws_bus_r(190 downto 181)
  val ws_invtlb       = ms_to_ws_bus_r(180)
  val ws_tlbrd        = ms_to_ws_bus_r(179)
  val ws_refetch      = ms_to_ws_bus_r(178)
  val ws_tlbfill      = ms_to_ws_bus_r(177)
  val ws_tlbwr        = ms_to_ws_bus_r(176)
  io.tlbsrch_index   := ms_to_ws_bus_r(175 downto 171)
  io.tlbsrch_found   := ms_to_ws_bus_r(170)
  val ws_tlbsrch      = ms_to_ws_bus_r(169)
  val ws_error_va     = ms_to_ws_bus_r(168 downto 137)
  val ws_sc_w         = ms_to_ws_bus_r(136)
  val ws_ll_w         = ms_to_ws_bus_r(135)
  val ws_excp_num     = ms_to_ws_bus_r(134 downto 119)
  val ws_csr_we       = ms_to_ws_bus_r(118)
  val ws_csr_idx      = ms_to_ws_bus_r(117 downto 104)
  val ws_csr_result   = ms_to_ws_bus_r(103 downto 72)
  val ws_ertn         = ms_to_ws_bus_r(71)
  val ws_excp         = ms_to_ws_bus_r(70)
  val ws_gr_we        = ms_to_ws_bus_r(69)
  val ws_dest         = ms_to_ws_bus_r(68 downto 64)
  val ws_final_result = ms_to_ws_bus_r(63 downto 32)
  val ws_pc           = ms_to_ws_bus_r(31 downto 0)
  val ws_slot1_valid  = ms_slot1_to_ws_bus_r(102)
  val ws_slot1_gr_we  = ms_slot1_to_ws_bus_r(101)
  val ws_slot1_dest   = ms_slot1_to_ws_bus_r(100 downto 96)
  val ws_slot1_result = ms_slot1_to_ws_bus_r(95 downto 64)
  val ws_slot1_inst   = ms_slot1_to_ws_bus_r(63 downto 32)
  val ws_slot1_pc     = ms_slot1_to_ws_bus_r(31 downto 0)

  io.ws_to_ds_valid := ws_valid

  flush_sign := io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val rf_we    = Bool()
  val rf_waddr = Bits(5 bits)
  val rf_wdata = Bits(32 bits)
  io.ws_to_rf_bus := rf_we.asBits ## // 37:37
    rf_waddr ##                      // 36:32
    rf_wdata                         // 31:0
  val rf2_we    = Bool()
  val rf2_waddr = Bits(5 bits)
  val rf2_wdata = Bits(32 bits)
  io.ws_to_rf_bus2 := rf2_we.asBits ## rf2_waddr ## rf2_wdata

  ws_ready_go   := ~io.debug_break_point
  io.ws_allowin := !ws_valid || ws_ready_go

  when(flush_sign) {
    ws_valid := False
  } elsewhen (io.ws_allowin) {
    ws_valid := io.ms_to_ws_valid
  }

  when(io.ms_to_ws_valid && io.ws_allowin) {
    ms_to_ws_bus_r := io.ms_to_ws_bus
    ms_slot1_to_ws_bus_r := io.ms_slot1_to_ws_bus
  }

  io.real_br_inst      := ws_br_inst && io.real_valid
  io.real_icache_miss  := ws_icache_miss && io.real_valid
  io.real_dcache_miss  := ws_dcache_miss && io.real_valid
  io.real_mem_inst     := ws_access_mem && io.real_valid
  io.real_br_pre       := ws_br_pre && io.real_valid
  io.real_br_pre_error := ws_br_pre_error && io.real_valid

  io.real_valid := ws_valid & ~ws_excp // ws valid and no exception
  io.real_valid2 := io.real_valid && ws_slot1_valid

  rf_we    := ws_gr_we & io.real_valid
  rf_waddr := ws_dest
  rf_wdata := ws_final_result
  rf2_we    := ws_slot1_gr_we && io.real_valid2
  rf2_waddr := ws_slot1_dest
  rf2_wdata := ws_slot1_result

  io.excp_flush    := ws_excp & ws_valid
  io.ertn_flush    := ws_ertn & io.real_valid
  io.refetch_flush := (ws_csr_we || ((ws_ll_w || ws_sc_w) && !ws_excp) || ws_refetch) && ws_valid
  io.csr_era       := ws_pc
  io.csr_wr_en     := ws_csr_we && io.real_valid
  io.wr_csr_addr   := ws_csr_idx
  io.wr_csr_data   := ws_csr_result

  io.icacop_flush := ws_icacop_op_en && ws_valid

  io.idle_flush := ws_idle && io.real_valid

  io.tlb_inst_stall := (ws_tlbsrch || ws_tlbrd) && ws_valid

  // tlb ins
  io.tlbsrch_en := ws_tlbsrch && io.real_valid
  io.tlbwr_en   := ws_tlbwr && io.real_valid
  io.tlbfill_en := ws_tlbfill && io.real_valid
  io.tlbrd_en   := ws_tlbrd && io.real_valid
  io.invtlb_en  := ws_invtlb && io.real_valid

  // llbit
  io.ws_llbit_set  := (ws_ll_w | ws_sc_w) & io.real_valid
  io.ws_llbit      := ((ws_ll_w && !ws_data_uc) & True) | (ws_sc_w & False)
  io.ws_lladdr_set := ws_ll_w && !ws_data_uc && io.real_valid
  io.ws_lladdr     := ws_paddr(31 downto 4)

  /*
  excp_num[0]  int
          [1]  adef
          [2]  tlbr    |inst tlb exceptions
          [3]  pif     |
          [4]  ppi     |
          [5]  syscall
          [6]  brk
          [7]  ine
          [8]  ipe
          [9]  ale
          [10] <null>
          [11] tlbr    |
          [12] pme     |data tlb exceptions
          [13] ppi     |
          [14] pis     |
          [15] pil     |
   */

  // exception have priority, only one exception is valid
  // packed as {csr_ecode, va_error, bad_va, csr_esubcode, excp_tlbrefill, excp_tlb, excp_tlb_vppn}
  val excp_pack = Bits(69 bits)
  excp_pack := B(0, 69 bits)
  when(ws_excp_num(0)) {
    excp_pack := B(CpuDefs.ECODE_INT, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(1)) {
    excp_pack := B(CpuDefs.ECODE_ADEF, 6 bits) ## ws_valid ## ws_pc ## B(CpuDefs.ESUBCODE_ADEF, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(2)) {
    excp_pack := B(CpuDefs.ECODE_TLBR, 6 bits) ## ws_valid ## ws_pc ## B(0, 9 bits) ## ws_valid ## ws_valid ## ws_pc(31 downto 13)
  } elsewhen (ws_excp_num(3)) {
    excp_pack := B(CpuDefs.ECODE_PIF, 6 bits) ## ws_valid ## ws_pc ## B(0, 9 bits) ## False ## ws_valid ## ws_pc(31 downto 13)
  } elsewhen (ws_excp_num(4)) {
    excp_pack := B(CpuDefs.ECODE_PPI, 6 bits) ## ws_valid ## ws_pc ## B(0, 9 bits) ## False ## ws_valid ## ws_pc(31 downto 13)
  } elsewhen (ws_excp_num(5)) {
    excp_pack := B(CpuDefs.ECODE_SYS, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(6)) {
    excp_pack := B(CpuDefs.ECODE_BRK, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(7)) {
    excp_pack := B(CpuDefs.ECODE_INE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(8)) { // close ipe excp now
    excp_pack := B(CpuDefs.ECODE_IPE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(9)) {
    excp_pack := B(CpuDefs.ECODE_ALE, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (ws_excp_num(11)) {
    excp_pack := B(CpuDefs.ECODE_TLBR, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## ws_valid ## ws_valid ## ws_error_va(31 downto 13)
  } elsewhen (ws_excp_num(12)) {
    excp_pack := B(CpuDefs.ECODE_PME, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## False ## ws_valid ## ws_error_va(31 downto 13)
  } elsewhen (ws_excp_num(13)) {
    excp_pack := B(CpuDefs.ECODE_PPI, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## False ## ws_valid ## ws_error_va(31 downto 13)
  } elsewhen (ws_excp_num(14)) {
    excp_pack := B(CpuDefs.ECODE_PIS, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## False ## ws_valid ## ws_error_va(31 downto 13)
  } elsewhen (ws_excp_num(15)) {
    excp_pack := B(CpuDefs.ECODE_PIL, 6 bits) ## ws_valid ## ws_error_va ## B(0, 9 bits) ## False ## ws_valid ## ws_error_va(31 downto 13)
  }

  io.csr_ecode      := excp_pack(68 downto 63)
  io.va_error       := excp_pack(62)
  io.bad_va         := excp_pack(61 downto 30)
  io.csr_esubcode   := excp_pack(29 downto 21)
  io.excp_tlbrefill := excp_pack(20)
  io.excp_tlb       := excp_pack(19)
  io.excp_tlb_vppn  := excp_pack(18 downto 0)

  // invtlb ins
  io.invtlb_op := ws_dest

  // debug info generate
  io.debug_wb_pc       := ws_pc
  io.debug_wb_rf_wen   := Mux(rf_we, B"4'b1111", B"4'b0000")
  io.debug_wb_rf_wnum  := ws_dest
  io.debug_wb_rf_wdata := ws_final_result
  io.debug_wb_inst     := ws_inst
  io.debug_ws_valid    := ws_valid
  io.debug1_wb_pc       := ws_slot1_pc
  io.debug1_wb_rf_wen   := Mux(rf2_we, B"4'b1111", B"4'b0000")
  io.debug1_wb_rf_wnum  := ws_slot1_dest
  io.debug1_wb_rf_wdata := ws_slot1_result
  io.debug1_wb_inst     := ws_slot1_inst

  io.ws_valid_diff        := io.real_valid
  io.ws_cnt_inst_diff     := ws_cnt_inst
  io.ws_timer_64_diff     := ws_timer_64
  io.ws_inst_ld_en_diff   := ws_inst_ld_en
  io.ws_ld_paddr_diff     := ws_ld_paddr
  io.ws_ld_vaddr_diff     := ws_ld_vaddr
  io.ws_inst_st_en_diff   := ws_inst_st_en
  io.ws_st_paddr_diff     := ws_ld_paddr
  io.ws_st_vaddr_diff     := ws_ld_vaddr
  io.ws_st_data_diff      := ws_st_data
  io.ws_csr_rstat_en_diff := ws_csr_rstat_en
  io.ws_csr_data_diff     := ws_csr_data
}
