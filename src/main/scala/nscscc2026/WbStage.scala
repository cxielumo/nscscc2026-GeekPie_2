package nscscc2026

import spinal.core._

case class WbStage() extends Component {
  setDefinitionName("wb_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val wb_allowin        = out Bool ()
    // from mem
    val mem_to_wb_valid    = in Bool ()
    val mem_to_wb_bus      = in Bits (CpuDefs.MEM_TO_WB_BUS_WD bits)
    val mem_slot1_to_wb_bus = in Bits (CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to rf: for write back
    val wb_to_rf_bus      = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
    val wb_to_rf_bus2     = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
    // to id
    val wb_to_id_valid    = out Bool ()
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
    val wb_llbit_set      = out Bool ()
    val wb_llbit          = out Bool ()
    val wb_lladdr_set     = out Bool ()
    val wb_lladdr         = out Bits (28 bits)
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
    val wb_valid_diff        = out Bool ()
    val wb_cnt_inst_diff     = out Bool ()
    val wb_timer_64_diff     = out Bits (64 bits)
    val wb_inst_ld_en_diff   = out Bits (8 bits)
    val wb_ld_paddr_diff     = out Bits (32 bits)
    val wb_ld_vaddr_diff     = out Bits (32 bits)
    val wb_inst_st_en_diff   = out Bits (8 bits)
    val wb_st_paddr_diff     = out Bits (32 bits)
    val wb_st_vaddr_diff     = out Bits (32 bits)
    val wb_st_data_diff      = out Bits (32 bits)
    val wb_csr_rstat_en_diff = out Bool ()
    val wb_csr_data_diff     = out Bits (32 bits)
  }

  val wb_valid    = Reg(Bool()) init (False)
  val wb_ready_go = Bool()

  val flush_sign = Bool()

  val mem_to_wb_bus_r = Reg(Bits(CpuDefs.MEM_TO_WB_BUS_WD bits))
  val mem_slot1_to_wb_bus_r = Reg(Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)) init 0

  // field extraction from mem_to_wb_bus_r (bit layout identical to Verilog)
  val wb_csr_data     = mem_to_wb_bus_r(492 downto 461) // for difftest
  val wb_csr_rstat_en = mem_to_wb_bus_r(460)            // for difftest
  val wb_st_data      = mem_to_wb_bus_r(459 downto 428) // for difftest
  val wb_inst_st_en   = mem_to_wb_bus_r(427 downto 420) // for difftest
  val wb_ld_vaddr     = mem_to_wb_bus_r(419 downto 388) // for difftest
  val wb_ld_paddr     = mem_to_wb_bus_r(387 downto 356) // for difftest
  val wb_inst_ld_en   = mem_to_wb_bus_r(355 downto 348) // for difftest
  val wb_cnt_inst     = mem_to_wb_bus_r(347)            // for difftest
  val wb_timer_64     = mem_to_wb_bus_r(346 downto 283) // for difftest
  val wb_inst         = mem_to_wb_bus_r(282 downto 251)
  val wb_data_uc      = mem_to_wb_bus_r(250)
  val wb_paddr        = mem_to_wb_bus_r(249 downto 218)
  val wb_idle         = mem_to_wb_bus_r(217)
  val wb_br_pre_error = mem_to_wb_bus_r(216)
  val wb_br_pre       = mem_to_wb_bus_r(215)
  val wb_dcache_miss  = mem_to_wb_bus_r(214)
  val wb_access_mem   = mem_to_wb_bus_r(213)
  val wb_icache_miss  = mem_to_wb_bus_r(212)
  val wb_br_inst      = mem_to_wb_bus_r(211)
  val wb_icacop_op_en = mem_to_wb_bus_r(210)
  io.invtlb_vpn      := mem_to_wb_bus_r(209 downto 191)
  io.invtlb_asid     := mem_to_wb_bus_r(190 downto 181)
  val wb_invtlb       = mem_to_wb_bus_r(180)
  val wb_tlbrd        = mem_to_wb_bus_r(179)
  val wb_refetch      = mem_to_wb_bus_r(178)
  val wb_tlbfill      = mem_to_wb_bus_r(177)
  val wb_tlbwr        = mem_to_wb_bus_r(176)
  io.tlbsrch_index   := mem_to_wb_bus_r(175 downto 171)
  io.tlbsrch_found   := mem_to_wb_bus_r(170)
  val wb_tlbsrch      = mem_to_wb_bus_r(169)
  val wb_error_va     = mem_to_wb_bus_r(168 downto 137)
  val wb_sc_w         = mem_to_wb_bus_r(136)
  val wb_ll_w         = mem_to_wb_bus_r(135)
  val wb_excp_num     = mem_to_wb_bus_r(134 downto 119)
  val wb_csr_we       = mem_to_wb_bus_r(118)
  val wb_csr_idx      = mem_to_wb_bus_r(117 downto 104)
  val wb_csr_result   = mem_to_wb_bus_r(103 downto 72)
  val wb_ertn         = mem_to_wb_bus_r(71)
  val wb_excp         = mem_to_wb_bus_r(70)
  val wb_gr_we        = mem_to_wb_bus_r(69)
  val wb_dest         = mem_to_wb_bus_r(68 downto 64)
  val wb_final_result = mem_to_wb_bus_r(63 downto 32)
  val wb_pc           = mem_to_wb_bus_r(31 downto 0)
  val wb_slot1_valid  = mem_slot1_to_wb_bus_r(102)
  val wb_slot1_gr_we  = mem_slot1_to_wb_bus_r(101)
  val wb_slot1_dest   = mem_slot1_to_wb_bus_r(100 downto 96)
  val wb_slot1_result = mem_slot1_to_wb_bus_r(95 downto 64)
  val wb_slot1_inst   = mem_slot1_to_wb_bus_r(63 downto 32)
  val wb_slot1_pc     = mem_slot1_to_wb_bus_r(31 downto 0)

  io.wb_to_id_valid := wb_valid

  flush_sign := io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val rf_we    = Bool()
  val rf_waddr = Bits(5 bits)
  val rf_wdata = Bits(32 bits)
  io.wb_to_rf_bus := rf_we.asBits ## // 37:37
    rf_waddr ##                      // 36:32
    rf_wdata                         // 31:0
  val rf2_we    = Bool()
  val rf2_waddr = Bits(5 bits)
  val rf2_wdata = Bits(32 bits)
  io.wb_to_rf_bus2 := rf2_we.asBits ## rf2_waddr ## rf2_wdata

  wb_ready_go   := ~io.debug_break_point
  io.wb_allowin := !wb_valid || wb_ready_go

  when(flush_sign) {
    wb_valid := False
  } elsewhen (io.wb_allowin) {
    wb_valid := io.mem_to_wb_valid
  }

  when(io.mem_to_wb_valid && io.wb_allowin) {
    mem_to_wb_bus_r := io.mem_to_wb_bus
    mem_slot1_to_wb_bus_r := io.mem_slot1_to_wb_bus
  }

  io.real_br_inst      := wb_br_inst && io.real_valid
  io.real_icache_miss  := wb_icache_miss && io.real_valid
  io.real_dcache_miss  := wb_dcache_miss && io.real_valid
  io.real_mem_inst     := wb_access_mem && io.real_valid
  io.real_br_pre       := wb_br_pre && io.real_valid
  io.real_br_pre_error := wb_br_pre_error && io.real_valid

  io.real_valid := wb_valid & ~wb_excp // wb valid and no exception
  io.real_valid2 := io.real_valid && wb_slot1_valid

  rf_we    := wb_gr_we & io.real_valid
  rf_waddr := wb_dest
  rf_wdata := wb_final_result
  rf2_we    := wb_slot1_gr_we && io.real_valid2
  rf2_waddr := wb_slot1_dest
  rf2_wdata := wb_slot1_result

  io.excp_flush    := wb_excp & wb_valid
  io.ertn_flush    := wb_ertn & io.real_valid
  io.refetch_flush := (wb_csr_we || ((wb_ll_w || wb_sc_w) && !wb_excp) || wb_refetch) && wb_valid
  io.csr_era       := wb_pc
  io.csr_wr_en     := wb_csr_we && io.real_valid
  io.wr_csr_addr   := wb_csr_idx
  io.wr_csr_data   := wb_csr_result

  io.icacop_flush := wb_icacop_op_en && wb_valid

  io.idle_flush := wb_idle && io.real_valid

  io.tlb_inst_stall := (wb_tlbsrch || wb_tlbrd) && wb_valid

  // tlb ins
  io.tlbsrch_en := wb_tlbsrch && io.real_valid
  io.tlbwr_en   := wb_tlbwr && io.real_valid
  io.tlbfill_en := wb_tlbfill && io.real_valid
  io.tlbrd_en   := wb_tlbrd && io.real_valid
  io.invtlb_en  := wb_invtlb && io.real_valid

  // llbit
  io.wb_llbit_set  := (wb_ll_w | wb_sc_w) & io.real_valid
  io.wb_llbit      := ((wb_ll_w && !wb_data_uc) & True) | (wb_sc_w & False)
  io.wb_lladdr_set := wb_ll_w && !wb_data_uc && io.real_valid
  io.wb_lladdr     := wb_paddr(31 downto 4)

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
  when(wb_excp_num(0)) {
    excp_pack := B(CpuDefs.ECODE_INT, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(1)) {
    excp_pack := B(CpuDefs.ECODE_ADEF, 6 bits) ## wb_valid ## wb_pc ## B(CpuDefs.ESUBCODE_ADEF, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(2)) {
    excp_pack := B(CpuDefs.ECODE_TLBR, 6 bits) ## wb_valid ## wb_pc ## B(0, 9 bits) ## wb_valid ## wb_valid ## wb_pc(31 downto 13)
  } elsewhen (wb_excp_num(3)) {
    excp_pack := B(CpuDefs.ECODE_PIF, 6 bits) ## wb_valid ## wb_pc ## B(0, 9 bits) ## False ## wb_valid ## wb_pc(31 downto 13)
  } elsewhen (wb_excp_num(4)) {
    excp_pack := B(CpuDefs.ECODE_PPI, 6 bits) ## wb_valid ## wb_pc ## B(0, 9 bits) ## False ## wb_valid ## wb_pc(31 downto 13)
  } elsewhen (wb_excp_num(5)) {
    excp_pack := B(CpuDefs.ECODE_SYS, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(6)) {
    excp_pack := B(CpuDefs.ECODE_BRK, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(7)) {
    excp_pack := B(CpuDefs.ECODE_INE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(8)) { // close ipe excp now
    excp_pack := B(CpuDefs.ECODE_IPE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(9)) {
    excp_pack := B(CpuDefs.ECODE_ALE, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  } elsewhen (wb_excp_num(11)) {
    excp_pack := B(CpuDefs.ECODE_TLBR, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## wb_valid ## wb_valid ## wb_error_va(31 downto 13)
  } elsewhen (wb_excp_num(12)) {
    excp_pack := B(CpuDefs.ECODE_PME, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## False ## wb_valid ## wb_error_va(31 downto 13)
  } elsewhen (wb_excp_num(13)) {
    excp_pack := B(CpuDefs.ECODE_PPI, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## False ## wb_valid ## wb_error_va(31 downto 13)
  } elsewhen (wb_excp_num(14)) {
    excp_pack := B(CpuDefs.ECODE_PIS, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## False ## wb_valid ## wb_error_va(31 downto 13)
  } elsewhen (wb_excp_num(15)) {
    excp_pack := B(CpuDefs.ECODE_PIL, 6 bits) ## wb_valid ## wb_error_va ## B(0, 9 bits) ## False ## wb_valid ## wb_error_va(31 downto 13)
  }

  io.csr_ecode      := excp_pack(68 downto 63)
  io.va_error       := excp_pack(62)
  io.bad_va         := excp_pack(61 downto 30)
  io.csr_esubcode   := excp_pack(29 downto 21)
  io.excp_tlbrefill := excp_pack(20)
  io.excp_tlb       := excp_pack(19)
  io.excp_tlb_vppn  := excp_pack(18 downto 0)

  // invtlb ins
  io.invtlb_op := wb_dest

  // debug info generate
  io.debug_wb_pc       := wb_pc
  io.debug_wb_rf_wen   := Mux(rf_we, B"4'b1111", B"4'b0000")
  io.debug_wb_rf_wnum  := wb_dest
  io.debug_wb_rf_wdata := wb_final_result
  io.debug_wb_inst     := wb_inst
  io.debug_ws_valid    := wb_valid
  io.debug1_wb_pc       := wb_slot1_pc
  io.debug1_wb_rf_wen   := Mux(rf2_we, B"4'b1111", B"4'b0000")
  io.debug1_wb_rf_wnum  := wb_slot1_dest
  io.debug1_wb_rf_wdata := wb_slot1_result
  io.debug1_wb_inst     := wb_slot1_inst

  io.wb_valid_diff        := io.real_valid
  io.wb_cnt_inst_diff     := wb_cnt_inst
  io.wb_timer_64_diff     := wb_timer_64
  io.wb_inst_ld_en_diff   := wb_inst_ld_en
  io.wb_ld_paddr_diff     := wb_ld_paddr
  io.wb_ld_vaddr_diff     := wb_ld_vaddr
  io.wb_inst_st_en_diff   := wb_inst_st_en
  io.wb_st_paddr_diff     := wb_ld_paddr
  io.wb_st_vaddr_diff     := wb_ld_vaddr
  io.wb_st_data_diff      := wb_st_data
  io.wb_csr_rstat_en_diff := wb_csr_rstat_en
  io.wb_csr_data_diff     := wb_csr_data
}
