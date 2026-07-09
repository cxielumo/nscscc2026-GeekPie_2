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
    val wb_allowin          = in  Bool()
    val mem_allowin          = out Bool()
    // from exe
    val exe_to_mem_valid      = in  Bool()
    val exe_to_mem_bus        = in  Bits(CpuDefs.EXE_TO_MEM_BUS_WD bits)
    val exe_slot1_to_mem_bus  = in  Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to wb
    val mem_to_wb_valid      = out Bool()
    val mem_to_wb_bus        = out Bits(CpuDefs.MEM_TO_WB_BUS_WD bits)
    val mem_slot1_to_wb_bus  = out Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)
    // to id forward path
    val mem_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
    val mem_slot1_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
    val mem_to_id_valid      = out Bool()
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
    // to exe
    val mem_wr_tlbehi        = out Bool()
    val mem_flush            = out Bool()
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
  val mem_valid         = Reg(Bool()) init False
  val exe_to_mem_bus_r   = Reg(Bits(CpuDefs.EXE_TO_MEM_BUS_WD bits))
  val mem_slot1_bus_r   = Reg(Bits(CpuDefs.SLOT1_PIPE_BUS_WD bits)) init 0
  val data_rd_buff     = Reg(Bits(32 bits)) init 0
  val data_buff_enable = Reg(Bool()) init False
  val tmp_data_index   = Reg(Bits(8 bits))
  val tmp_data_offset  = Reg(Bits(4 bits))

  val r = exe_to_mem_bus_r

  // ---------------------------------------------- unpack exe_to_mem_bus_r
  val mem_csr_data       = r(424 downto 393)     // difftest
  val mem_csr_rstat_en   = r(392)                // difftest
  val mem_st_data        = r(391 downto 360)     // difftest
  val mem_inst_st_en     = r(359 downto 352)     // difftest
  val mem_ld_vaddr       = r(351 downto 320)     // difftest
  val mem_inst_ld_en     = r(319 downto 312)     // difftest
  val mem_cnt_inst       = r(311)                // difftest
  val mem_timer_64       = r(310 downto 247)     // difftest
  val mem_inst           = r(246 downto 215)     // difftest
  val mem_error_va       = r(214 downto 183)     // 32 bits
  val mem_idle           = r(182)
  val mem_cacop          = r(181)
  val mem_preld_inst     = r(180)
  val mem_br_pre_error   = r(179)
  val mem_br_pre         = r(178)
  val mem_icache_miss    = r(177)
  val mem_br_inst        = r(176)
  val mem_icacop_op_en   = r(175)
  val mem_mem_sign_exted = r(174)
  val mem_invtlb_vpn     = r(173 downto 155)     // 19 bits
  val mem_invtlb_asid    = r(154 downto 145)     // 10 bits
  val mem_invtlb         = r(144)
  val mem_tlbrd          = r(143)
  val mem_refetch        = r(142)
  val mem_tlbfill        = r(141)
  val mem_tlbwr          = r(140)
  val mem_tlbsrch        = r(139)
  val mem_store_op       = r(138)
  val mem_sc_w           = r(137)
  val mem_ll_w           = r(136)
  val mem_excp_num       = r(135 downto 126)     // 10 bits
  val mem_csr_we         = r(125)
  val mem_csr_idx        = r(124 downto 111)     // 14 bits
  val mem_csr_result     = r(110 downto 79)      // 32 bits
  val mem_ertn           = r(78)
  val mem_excp           = r(77)
  val mem_mem_size       = r(76 downto 75)       // 2 bits
  val mem_mul_div_op     = r(74 downto 71)       // 4 bits
  val mem_load_op        = r(70)
  val mem_gr_we          = r(69)
  val mem_dest           = r(68 downto 64)       // 5 bits
  val mem_exe_result     = r(63 downto 32)       // 32 bits
  val mem_pc             = r(31 downto 0)        // 32 bits

  val mem_slot1_valid  = mem_slot1_bus_r(102)
  val mem_slot1_gr_we  = mem_slot1_bus_r(101)
  val mem_slot1_dest   = mem_slot1_bus_r(100 downto 96)
  val mem_slot1_result = mem_slot1_bus_r(95 downto 64)

  // ---------------------------------------------------------- combinational
  val access_mem = mem_store_op || mem_load_op
  val flush_sign = io.excp_flush || io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val mem_rdata = Mux(data_buff_enable, data_rd_buff, io.data_rdata)

  val sram_addr_low2bit = mem_exe_result(1) ## mem_exe_result(0)
  val low2u             = sram_addr_low2bit.asUInt

  val mem_byteLoaded = Mux(low2u === 0, mem_rdata(7 downto 0), B(0, 8 bits)) |
                       Mux(low2u === 1, mem_rdata(15 downto 8), B(0, 8 bits)) |
                       Mux(low2u === 2, mem_rdata(23 downto 16), B(0, 8 bits)) |
                       Mux(low2u === 3, mem_rdata(31 downto 24), B(0, 8 bits))

  val mem_halfLoaded = Mux(low2u === 0, mem_rdata(15 downto 0), B(0, 16 bits)) |
                       Mux(low2u === 2, mem_rdata(31 downto 16), B(0, 16 bits))

  val byteSext = Mux(mem_byteLoaded(7),  B"24'hffffff", B(0, 24 bits)) ## mem_byteLoaded
  val byteZext = B(0, 24 bits) ## mem_byteLoaded
  val halfSext = Mux(mem_halfLoaded(15), B"16'hffff",   B(0, 16 bits)) ## mem_halfLoaded
  val halfZext = B(0, 16 bits) ## mem_halfLoaded

  val mem_result =
    Mux(mem_mem_size(0) &&  mem_mem_sign_exted, byteSext, B(0, 32 bits)) |
    Mux(mem_mem_size(0) && !mem_mem_sign_exted, byteZext, B(0, 32 bits)) |
    Mux(mem_mem_size(1) &&  mem_mem_sign_exted, halfSext, B(0, 32 bits)) |
    Mux(mem_mem_size(1) && !mem_mem_sign_exted, halfZext, B(0, 32 bits)) |
    Mux(mem_mem_size.asUInt === 0, mem_rdata, B(0, 32 bits))

  // sc_cancel_req is used by mem_final_result; declare paddr / sc first
  val paddr      = io.data_tlb_ppn ## mem_error_va(11 downto 0)      // 32 bits
  val sc_addr_eq = io.lladdr === paddr(31 downto 4)

  // addr trans mode
  val pg_mode = !io.csr_da && io.csr_pg
  val da_mode = io.csr_da && !io.csr_pg

  // dmw enables
  val dmw0_en = ((io.csr_dmw0(PLV0) && io.csr_plv === B(0, 2 bits)) || (io.csr_dmw0(PLV3) && io.csr_plv === B(3, 2 bits))) &&
                (mem_error_va(31 downto 29) === io.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.csr_dmw1(PLV0) && io.csr_plv === B(0, 2 bits)) || (io.csr_dmw1(PLV3) && io.csr_plv === B(3, 2 bits))) &&
                (mem_error_va(31 downto 29) === io.csr_dmw1(31 downto 29)) && pg_mode

  val cacop_op         = mem_dest
  val cacop_op_mode    = cacop_op(4 downto 3)
  val cacop_op_mode_di = mem_cacop && ((cacop_op_mode === B(0, 2 bits)) || (cacop_op_mode === B(1, 2 bits)))

  val data_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en && !cacop_op_mode_di

  val data_uncache_en = (da_mode && (io.csr_datm === B(0, 2 bits))) ||
                        (dmw0_en && (io.csr_dmw0(5 downto 4) === B(0, 2 bits))) ||
                        (dmw1_en && (io.csr_dmw1(5 downto 4) === B(0, 2 bits))) ||
                        (data_addr_trans_en && (io.data_tlb_mat === B(0, 2 bits))) ||
                        io.disable_cache

  val sc_cancel_req = (!sc_addr_eq || data_uncache_en) && mem_sc_w && access_mem

  val mem_final_result =
    Mux(mem_load_op, mem_result, B(0, 32 bits)) |
    Mux(mem_mul_div_op(0), io.mul_result(31 downto 0), B(0, 32 bits)) |
    Mux(mem_mul_div_op(1), io.mul_result(63 downto 32), B(0, 32 bits)) |
    Mux(mem_mul_div_op(2), io.div_result, B(0, 32 bits)) |
    Mux(mem_mul_div_op(3), io.mod_result, B(0, 32 bits)) |
    Mux((mem_mul_div_op.asUInt === 0) && !mem_load_op,
        mem_exe_result & Mux(!sc_cancel_req, B((31 downto 0) -> True), B(0, 32 bits)), B(0, 32 bits))

  // forward path
  val dest_zero      = mem_dest === B"5'b00000"
  val forward_enable = mem_gr_we & ~dest_zero & mem_valid

  // tlb exceptions (declared after data_addr_trans_en/access_mem)
  val excp_tlbr = (access_mem || mem_cacop) && !io.data_tlb_found && data_addr_trans_en
  val excp_pil  = (mem_load_op || mem_cacop) && !io.data_tlb_v && data_addr_trans_en
  val excp_pis  = mem_store_op && !io.data_tlb_v && data_addr_trans_en
  val excp_ppi  = access_mem && io.data_tlb_v && (io.csr_plv.asUInt > io.data_tlb_plv.asUInt) && data_addr_trans_en
  val excp_pme  = mem_store_op && io.data_tlb_v && (io.csr_plv.asUInt <= io.data_tlb_plv.asUInt) && !io.data_tlb_d && data_addr_trans_en

  val excp     = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme || mem_excp
  val excp_num = excp_pil ## excp_pis ## excp_ppi ## excp_pme ## excp_tlbr ## False ## mem_excp_num  // 16 bits

  val tlb_excp_cancel_req = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme

  // ready/allow
  val mem_ready_go    = (io.data_data_ok || data_buff_enable) || !access_mem || excp || sc_cancel_req
  val mem_allowin     = !mem_valid || mem_ready_go && io.wb_allowin
  val mem_to_wb_valid = mem_valid && mem_ready_go
  val dep_need_stall = mem_load_op && !mem_to_wb_valid

  val mem_flush = (excp | mem_ertn | (mem_csr_we | (mem_ll_w | mem_sc_w) & !excp) | mem_refetch | mem_idle) & mem_valid

  val mem_wr_tlbehi = mem_csr_we && (mem_csr_idx === B"14'h11") && mem_valid

  val mem_ld_paddr = io.data_tag_diff ## tmp_data_index ## tmp_data_offset   // 32 bits

  // --------------------------------------------------------------- mem_to_wb_bus
  io.mem_to_wb_bus := mem_csr_data     ##  // 492:461
                     mem_csr_rstat_en ##  // 460:460
                     mem_st_data      ##  // 459:428
                     mem_inst_st_en   ##  // 427:420
                     mem_ld_vaddr     ##  // 419:388
                     mem_ld_paddr     ##  // 387:356
                     mem_inst_ld_en   ##  // 355:348
                     mem_cnt_inst     ##  // 347:347
                     mem_timer_64     ##  // 346:283
                     mem_inst         ##  // 282:251
                     data_uncache_en ##  // 250:250
                     paddr           ##  // 249:218
                     mem_idle         ##  // 217:217
                     mem_br_pre_error ##  // 216:216
                     mem_br_pre       ##  // 215:215
                     io.dcache_miss  ##  // 214:214
                     access_mem      ##  // 213:213
                     mem_icache_miss  ##  // 212:212
                     mem_br_inst      ##  // 211:211
                     mem_icacop_op_en ##  // 210:210
                     mem_invtlb_vpn   ##  // 209:191
                     mem_invtlb_asid  ##  // 190:181
                     mem_invtlb       ##  // 180:180
                     mem_tlbrd        ##  // 179:179
                     mem_refetch      ##  // 178:178
                     mem_tlbfill      ##  // 177:177
                     mem_tlbwr        ##  // 176:176
                     io.data_tlb_index ##// 175:171
                     io.data_tlb_found ##// 170:170
                     mem_tlbsrch      ##  // 169:169
                     mem_error_va     ##  // 168:137
                     mem_sc_w         ##  // 136:136
                     mem_ll_w         ##  // 135:135
                     excp_num        ##  // 134:119
                     mem_csr_we       ##  // 118:118
                     mem_csr_idx      ##  // 117:104
                     mem_csr_result   ##  // 103:72
                     mem_ertn         ##  // 71:71
                     excp            ##  // 70:70
                     mem_gr_we        ##  // 69:69
                     mem_dest         ##  // 68:64
                     mem_final_result ##  // 63:32
                     mem_pc               // 31:0

  // ---------------------------------------------------- mem_to_id_forward_bus
  io.mem_to_id_forward_bus := dep_need_stall ##  // 38:38
                             forward_enable ##  // 37:37
                             mem_dest        ##  // 36:32
                             mem_final_result    // 31:0

  val mem_slot1_dest_zero = mem_slot1_dest === B"5'b00000"
  val mem_slot1_forward_enable = mem_slot1_gr_we && !mem_slot1_dest_zero && mem_slot1_valid && mem_valid
  io.mem_slot1_to_id_forward_bus := False ## mem_slot1_forward_enable ## mem_slot1_dest ## mem_slot1_result
  io.mem_slot1_to_wb_bus := mem_slot1_bus_r

  // -------------------------------------------------------------- registers
  when(flush_sign) {
    mem_valid := False
    mem_slot1_bus_r := B(0, CpuDefs.SLOT1_PIPE_BUS_WD bits)
  } elsewhen (mem_allowin) {
    mem_valid := io.exe_to_mem_valid
  }

  when(io.exe_to_mem_valid && mem_allowin) {
    exe_to_mem_bus_r := io.exe_to_mem_bus
    mem_slot1_bus_r := io.exe_slot1_to_mem_bus
  }

  when((mem_ready_go && io.wb_allowin) || flush_sign) {
    data_rd_buff     := B(0, 32 bits)
    data_buff_enable := False
  } elsewhen (io.data_data_ok && !io.wb_allowin) {
    data_rd_buff     := io.data_rdata
    data_buff_enable := True
  }

  tmp_data_index  := io.data_index_diff
  tmp_data_offset := io.data_offset_diff

  // ------------------------------------------------------------ io outputs
  io.mem_allowin          := mem_allowin
  io.mem_to_wb_valid      := mem_to_wb_valid
  io.mem_to_id_valid      := mem_valid
  io.tlb_inst_stall      := (mem_tlbsrch || mem_tlbrd) && mem_valid
  io.mem_wr_tlbehi        := mem_wr_tlbehi
  io.mem_flush            := mem_flush
  io.data_uncache_en     := data_uncache_en
  io.tlb_excp_cancel_req := tlb_excp_cancel_req
  io.sc_cancel_req       := sc_cancel_req
  io.data_addr_trans_en  := data_addr_trans_en
  io.dmw0_en             := dmw0_en
  io.dmw1_en             := dmw1_en
  io.cacop_op_mode_di    := cacop_op_mode_di
}
