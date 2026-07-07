package nscscc2026

import spinal.core._

/** 1:1 port of mem_stage.v (openLA500 LoongArch32R). DIFFTEST_EN code omitted;
  * difftest fields inside the fixed-width inter-stage buses are pure pass-through
  * slices so the bus bit layout is preserved exactly. */
case class MemStage() extends Component {
  setDefinitionName("mem_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val ws_allowin          = in  Bool()
    val ms_allowin          = out Bool()
    // from es
    val es_to_ms_valid      = in  Bool()
    val es_to_ms_bus        = in  Bits(CpuDefs.ES_TO_MS_BUS_WD bits)
    val es_slot1_to_ms_bus  = in  Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to ws
    val ms_to_ws_valid      = out Bool()
    val ms_to_ws_bus        = out Bits(CpuDefs.MS_TO_WS_BUS_WD bits)
    val ms_slot1_to_ws_bus  = out Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to ds forward path
    val ms_to_ds_forward_bus = out Bits(CpuDefs.MS_TO_DS_FORWARD_BUS bits)
    val ms_slot1_to_ds_forward_bus = out Bits(CpuDefs.MS_TO_DS_FORWARD_BUS bits)
    val ms_to_ds_valid      = out Bool()
    // div mul
    val div_result          = in  Bits(32 bits)
    val mod_result          = in  Bits(32 bits)
    val mul_result          = in  Bits(64 bits)
    // exception
    val excp_flush          = in  Bool()
    val ertn_flush          = in  Bool()
    val refetch_flush       = in  Bool()
    val icacop_flush        = in  Bool()
    // idle
    val idle_flush          = in  Bool()
    // tlb ins
    val tlb_inst_stall      = out Bool()
    // to es
    val ms_wr_tlbehi        = out Bool()
    val ms_flush            = out Bool()
    // from cache
    val data_data_ok        = in  Bool()
    val dcache_miss         = in  Bool()
    val data_rdata          = in  Bits(32 bits)
    // to cache
    val data_uncache_en     = out Bool()
    val tlb_excp_cancel_req = out Bool()
    val sc_cancel_req       = out Bool()
    // from csr
    val csr_pg              = in  Bool()
    val csr_da              = in  Bool()
    val csr_dmw0            = in  Bits(32 bits)
    val csr_dmw1            = in  Bits(32 bits)
    val csr_plv             = in  Bits(2 bits)
    val csr_datm            = in  Bits(2 bits)
    val disable_cache       = in  Bool()
    val lladdr              = in  Bits(28 bits)
    // from addr trans for difftest
    val data_index_diff     = in  Bits(8 bits)
    val data_tag_diff       = in  Bits(20 bits)
    val data_offset_diff    = in  Bits(4 bits)
    // to addr trans
    val data_addr_trans_en  = out Bool()
    val dmw0_en             = out Bool()
    val dmw1_en             = out Bool()
    val cacop_op_mode_di    = out Bool()
    // tlb
    val data_tlb_found      = in  Bool()
    val data_tlb_index      = in  Bits(5 bits)
    val data_tlb_v          = in  Bool()
    val data_tlb_d          = in  Bool()
    val data_tlb_mat        = in  Bits(2 bits)
    val data_tlb_plv        = in  Bits(2 bits)
    val data_tlb_ppn        = in  Bits(20 bits)
  }

  // csr.h macros
  val PLV0    = 0
  val PLV3    = 3

  // ---------------------------------------------------------------- registers
  val ms_valid         = Reg(Bool()) init False
  val es_to_ms_bus_r   = Reg(Bits(CpuDefs.ES_TO_MS_BUS_WD bits))
  val ms_slot1_bus_r   = Reg(Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)) init 0
  val data_rd_buff     = Reg(Bits(32 bits)) init 0
  val data_buff_enable = Reg(Bool()) init False
  val tmp_data_index   = Reg(Bits(8 bits))
  val tmp_data_offset  = Reg(Bits(4 bits))

  val r = es_to_ms_bus_r

  // ---------------------------------------------- unpack es_to_ms_bus_r
  val ms_csr_data       = r(424 downto 393)     // difftest
  val ms_csr_rstat_en   = r(392)                // difftest
  val ms_st_data        = r(391 downto 360)     // difftest
  val ms_inst_st_en     = r(359 downto 352)     // difftest
  val ms_ld_vaddr       = r(351 downto 320)     // difftest
  val ms_inst_ld_en     = r(319 downto 312)     // difftest
  val ms_cnt_inst       = r(311)                // difftest
  val ms_timer_64       = r(310 downto 247)     // difftest
  val ms_inst           = r(246 downto 215)     // difftest
  val ms_error_va       = r(214 downto 183)     // 32 bits
  val ms_idle           = r(182)
  val ms_cacop          = r(181)
  val ms_preld_inst     = r(180)
  val ms_br_pre_error   = r(179)
  val ms_br_pre         = r(178)
  val ms_icache_miss    = r(177)
  val ms_br_inst        = r(176)
  val ms_icacop_op_en   = r(175)
  val ms_mem_sign_exted = r(174)
  val ms_invtlb_vpn     = r(173 downto 155)     // 19 bits
  val ms_invtlb_asid    = r(154 downto 145)     // 10 bits
  val ms_invtlb         = r(144)
  val ms_tlbrd          = r(143)
  val ms_refetch        = r(142)
  val ms_tlbfill        = r(141)
  val ms_tlbwr          = r(140)
  val ms_tlbsrch        = r(139)
  val ms_store_op       = r(138)
  val ms_sc_w           = r(137)
  val ms_ll_w           = r(136)
  val ms_excp_num       = r(135 downto 126)     // 10 bits
  val ms_csr_we         = r(125)
  val ms_csr_idx        = r(124 downto 111)     // 14 bits
  val ms_csr_result     = r(110 downto 79)      // 32 bits
  val ms_ertn           = r(78)
  val ms_excp           = r(77)
  val ms_mem_size       = r(76 downto 75)       // 2 bits
  val ms_mul_div_op     = r(74 downto 71)       // 4 bits
  val ms_load_op        = r(70)
  val ms_gr_we          = r(69)
  val ms_dest           = r(68 downto 64)       // 5 bits
  val ms_exe_result     = r(63 downto 32)       // 32 bits
  val ms_pc             = r(31 downto 0)        // 32 bits

  val ms_slot1_valid  = ms_slot1_bus_r(102)
  val ms_slot1_gr_we  = ms_slot1_bus_r(101)
  val ms_slot1_dest   = ms_slot1_bus_r(100 downto 96)
  val ms_slot1_result = ms_slot1_bus_r(95 downto 64)

  // ---------------------------------------------------------- combinational
  val access_mem = ms_store_op || ms_load_op
  val flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val ms_rdata = Mux(data_buff_enable, data_rd_buff, io.data_rdata)

  val sram_addr_low2bit = ms_exe_result(1) ## ms_exe_result(0)
  val low2u             = sram_addr_low2bit.asUInt

  val mem_byteLoaded = Mux(low2u === 0, ms_rdata(7 downto 0), B(0, 8 bits)) |
                       Mux(low2u === 1, ms_rdata(15 downto 8), B(0, 8 bits)) |
                       Mux(low2u === 2, ms_rdata(23 downto 16), B(0, 8 bits)) |
                       Mux(low2u === 3, ms_rdata(31 downto 24), B(0, 8 bits))

  val mem_halfLoaded = Mux(low2u === 0, ms_rdata(15 downto 0), B(0, 16 bits)) |
                       Mux(low2u === 2, ms_rdata(31 downto 16), B(0, 16 bits))

  val byteSext = Mux(mem_byteLoaded(7),  B"24'hffffff", B(0, 24 bits)) ## mem_byteLoaded
  val byteZext = B(0, 24 bits) ## mem_byteLoaded
  val halfSext = Mux(mem_halfLoaded(15), B"16'hffff",   B(0, 16 bits)) ## mem_halfLoaded
  val halfZext = B(0, 16 bits) ## mem_halfLoaded

  val mem_result =
    Mux(ms_mem_size(0) &&  ms_mem_sign_exted, byteSext, B(0, 32 bits)) |
    Mux(ms_mem_size(0) && !ms_mem_sign_exted, byteZext, B(0, 32 bits)) |
    Mux(ms_mem_size(1) &&  ms_mem_sign_exted, halfSext, B(0, 32 bits)) |
    Mux(ms_mem_size(1) && !ms_mem_sign_exted, halfZext, B(0, 32 bits)) |
    Mux(ms_mem_size.asUInt === 0, ms_rdata, B(0, 32 bits))

  // sc_cancel_req is used by ms_final_result; declare paddr / sc first
  val paddr      = io.data_tlb_ppn ## ms_error_va(11 downto 0)      // 32 bits
  val sc_addr_eq = io.lladdr === paddr(31 downto 4)

  // addr trans mode
  val pg_mode = !io.csr_da && io.csr_pg
  val da_mode = io.csr_da && !io.csr_pg

  // dmw enables
  val dmw0_en = ((io.csr_dmw0(PLV0) && io.csr_plv === B(0, 2 bits)) || (io.csr_dmw0(PLV3) && io.csr_plv === B(3, 2 bits))) &&
                (ms_error_va(31 downto 29) === io.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.csr_dmw1(PLV0) && io.csr_plv === B(0, 2 bits)) || (io.csr_dmw1(PLV3) && io.csr_plv === B(3, 2 bits))) &&
                (ms_error_va(31 downto 29) === io.csr_dmw1(31 downto 29)) && pg_mode

  val cacop_op         = ms_dest
  val cacop_op_mode    = cacop_op(4 downto 3)
  val cacop_op_mode_di = ms_cacop && ((cacop_op_mode === B(0, 2 bits)) || (cacop_op_mode === B(1, 2 bits)))

  val data_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en && !cacop_op_mode_di

  val data_uncache_en = (da_mode && (io.csr_datm === B(0, 2 bits))) ||
                        (dmw0_en && (io.csr_dmw0(5 downto 4) === B(0, 2 bits))) ||
                        (dmw1_en && (io.csr_dmw1(5 downto 4) === B(0, 2 bits))) ||
                        (data_addr_trans_en && (io.data_tlb_mat === B(0, 2 bits))) ||
                        io.disable_cache

  val sc_cancel_req = (!sc_addr_eq || data_uncache_en) && ms_sc_w && access_mem

  val ms_final_result =
    Mux(ms_load_op, mem_result, B(0, 32 bits)) |
    Mux(ms_mul_div_op(0), io.mul_result(31 downto 0), B(0, 32 bits)) |
    Mux(ms_mul_div_op(1), io.mul_result(63 downto 32), B(0, 32 bits)) |
    Mux(ms_mul_div_op(2), io.div_result, B(0, 32 bits)) |
    Mux(ms_mul_div_op(3), io.mod_result, B(0, 32 bits)) |
    Mux((ms_mul_div_op.asUInt === 0) && !ms_load_op,
        ms_exe_result & Mux(!sc_cancel_req, B((31 downto 0) -> True), B(0, 32 bits)), B(0, 32 bits))

  // forward path
  val dest_zero      = ms_dest === B"5'b00000"
  val forward_enable = ms_gr_we & ~dest_zero & ms_valid

  // tlb exceptions (declared after data_addr_trans_en/access_mem)
  val excp_tlbr = (access_mem || ms_cacop) && !io.data_tlb_found && data_addr_trans_en
  val excp_pil  = (ms_load_op || ms_cacop) && !io.data_tlb_v && data_addr_trans_en
  val excp_pis  = ms_store_op && !io.data_tlb_v && data_addr_trans_en
  val excp_ppi  = access_mem && io.data_tlb_v && (io.csr_plv.asUInt > io.data_tlb_plv.asUInt) && data_addr_trans_en
  val excp_pme  = ms_store_op && io.data_tlb_v && (io.csr_plv.asUInt <= io.data_tlb_plv.asUInt) && !io.data_tlb_d && data_addr_trans_en

  val excp     = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme || ms_excp
  val excp_num = excp_pil ## excp_pis ## excp_ppi ## excp_pme ## excp_tlbr ## False ## ms_excp_num  // 16 bits

  val tlb_excp_cancel_req = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme

  // ready/allow
  val ms_ready_go    = (io.data_data_ok || data_buff_enable) || !access_mem || excp || sc_cancel_req
  val ms_allowin     = !ms_valid || ms_ready_go && io.ws_allowin
  val ms_to_ws_valid = ms_valid && ms_ready_go
  val dep_need_stall = ms_load_op && !ms_to_ws_valid

  val ms_flush = (excp | ms_ertn | (ms_csr_we | (ms_ll_w | ms_sc_w) & !excp) | ms_refetch | ms_idle) & ms_valid

  val ms_wr_tlbehi = ms_csr_we && (ms_csr_idx === B"14'h11") && ms_valid

  val ms_ld_paddr = io.data_tag_diff ## tmp_data_index ## tmp_data_offset   // 32 bits

  // --------------------------------------------------------------- ms_to_ws_bus
  io.ms_to_ws_bus := ms_csr_data     ##  // 492:461
                     ms_csr_rstat_en ##  // 460:460
                     ms_st_data      ##  // 459:428
                     ms_inst_st_en   ##  // 427:420
                     ms_ld_vaddr     ##  // 419:388
                     ms_ld_paddr     ##  // 387:356
                     ms_inst_ld_en   ##  // 355:348
                     ms_cnt_inst     ##  // 347:347
                     ms_timer_64     ##  // 346:283
                     ms_inst         ##  // 282:251
                     data_uncache_en ##  // 250:250
                     paddr           ##  // 249:218
                     ms_idle         ##  // 217:217
                     ms_br_pre_error ##  // 216:216
                     ms_br_pre       ##  // 215:215
                     io.dcache_miss  ##  // 214:214
                     access_mem      ##  // 213:213
                     ms_icache_miss  ##  // 212:212
                     ms_br_inst      ##  // 211:211
                     ms_icacop_op_en ##  // 210:210
                     ms_invtlb_vpn   ##  // 209:191
                     ms_invtlb_asid  ##  // 190:181
                     ms_invtlb       ##  // 180:180
                     ms_tlbrd        ##  // 179:179
                     ms_refetch      ##  // 178:178
                     ms_tlbfill      ##  // 177:177
                     ms_tlbwr        ##  // 176:176
                     io.data_tlb_index ##// 175:171
                     io.data_tlb_found ##// 170:170
                     ms_tlbsrch      ##  // 169:169
                     ms_error_va     ##  // 168:137
                     ms_sc_w         ##  // 136:136
                     ms_ll_w         ##  // 135:135
                     excp_num        ##  // 134:119
                     ms_csr_we       ##  // 118:118
                     ms_csr_idx      ##  // 117:104
                     ms_csr_result   ##  // 103:72
                     ms_ertn         ##  // 71:71
                     excp            ##  // 70:70
                     ms_gr_we        ##  // 69:69
                     ms_dest         ##  // 68:64
                     ms_final_result ##  // 63:32
                     ms_pc               // 31:0

  // ---------------------------------------------------- ms_to_ds_forward_bus
  io.ms_to_ds_forward_bus := dep_need_stall ##  // 38:38
                             forward_enable ##  // 37:37
                             ms_dest        ##  // 36:32
                             ms_final_result    // 31:0

  val ms_slot1_dest_zero = ms_slot1_dest === B"5'b00000"
  val ms_slot1_forward_enable = ms_slot1_gr_we && !ms_slot1_dest_zero && ms_slot1_valid && ms_valid
  io.ms_slot1_to_ds_forward_bus := False ## ms_slot1_forward_enable ## ms_slot1_dest ## ms_slot1_result
  io.ms_slot1_to_ws_bus := ms_slot1_bus_r

  // -------------------------------------------------------------- registers
  when(flush_sign) {
    ms_valid := False
    ms_slot1_bus_r := B(0, CpuDefs.SLOT1_PIPE_BUS_WD bits)
  } elsewhen (ms_allowin) {
    ms_valid := io.es_to_ms_valid
  }

  when(io.es_to_ms_valid && ms_allowin) {
    es_to_ms_bus_r := io.es_to_ms_bus
    ms_slot1_bus_r := io.es_slot1_to_ms_bus
  }

  when((ms_ready_go && io.ws_allowin) || flush_sign) {
    data_rd_buff     := B(0, 32 bits)
    data_buff_enable := False
  } elsewhen (io.data_data_ok && !io.ws_allowin) {
    data_rd_buff     := io.data_rdata
    data_buff_enable := True
  }

  tmp_data_index  := io.data_index_diff
  tmp_data_offset := io.data_offset_diff

  // ------------------------------------------------------------ io outputs
  io.ms_allowin          := ms_allowin
  io.ms_to_ws_valid      := ms_to_ws_valid
  io.ms_to_ds_valid      := ms_valid
  io.tlb_inst_stall      := (ms_tlbsrch || ms_tlbrd) && ms_valid
  io.ms_wr_tlbehi        := ms_wr_tlbehi
  io.ms_flush            := ms_flush
  io.data_uncache_en     := data_uncache_en
  io.tlb_excp_cancel_req := tlb_excp_cancel_req
  io.sc_cancel_req       := sc_cancel_req
  io.data_addr_trans_en  := data_addr_trans_en
  io.dmw0_en             := dmw0_en
  io.dmw1_en             := dmw1_en
  io.cacop_op_mode_di    := cacop_op_mode_di
}
