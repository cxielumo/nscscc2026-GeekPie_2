package nscscc2026

import spinal.core._

case class MemStage() extends Component {
  setDefinitionName("mem_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val wb_allowin = in Bool()
      val exe_to_mem_valid = in Bool()
      val mem_csr_data = in Bits(32 bits)
      val mem_csr_rstat_en = in Bool()
      val mem_st_data = in Bits(32 bits)
      val mem_inst_st_en = in Bits(8 bits)
      val mem_ld_vaddr = in Bits(32 bits)
      val mem_inst_ld_en = in Bits(8 bits)
      val mem_cnt_inst = in Bool()
      val mem_timer_64 = in Bits(64 bits)
      val mem_inst = in Bits(32 bits)
      val mem_error_va = in Bits(32 bits)
      val mem_idle = in Bool()
      val mem_cacop = in Bool()
      val mem_preld_inst = in Bool()
      val mem_br_pre_error = in Bool()
      val mem_br_pre = in Bool()
      val mem_icache_miss = in Bool()
      val mem_br_inst = in Bool()
      val mem_icacop_op_en = in Bool()
      val mem_mem_sign_exted = in Bool()
      val mem_invtlb_vpn = in Bits(19 bits)
      val mem_invtlb_asid = in Bits(10 bits)
      val mem_invtlb = in Bool()
      val mem_tlbrd = in Bool()
      val mem_refetch = in Bool()
      val mem_tlbfill = in Bool()
      val mem_tlbwr = in Bool()
      val mem_tlbsrch = in Bool()
      val mem_store_op = in Bool()
      val mem_sc_w = in Bool()
      val mem_ll_w = in Bool()
      val mem_excp_num = in Bits(10 bits)
      val mem_csr_we = in Bool()
      val mem_csr_idx = in Bits(14 bits)
      val mem_csr_result = in Bits(32 bits)
      val mem_ertn = in Bool()
      val mem_excp = in Bool()
      val mem_mem_size = in Bits(2 bits)
      val mem_mul_div_op = in Bits(4 bits)
      val mem_load_op = in Bool()
      val mem_gr_we = in Bool()
      val mem_dest = in Bits(5 bits)
      val mem_exe_result = in Bits(32 bits)
      val mem_pc = in Bits(32 bits)
      val mem_slot1_valid = in Bool()
      val mem_slot1_gr_we = in Bool()
      val mem_slot1_dest = in Bits(5 bits)
      val mem_slot1_result = in Bits(32 bits)
      val mem_slot1_mul_op = in Bits(4 bits)
      val mem_slot1_inst = in Bits(32 bits)
      val mem_slot1_pc = in Bits(32 bits)
      val mem_slot1_mem_sign_exted = in Bool()
      val mem_slot1_mem_size = in Bits(2 bits)
      val mem_slot1_load_op = in Bool()
      val mem_slot1_store_op = in Bool()
      val mem_slot1_st_data = in Bits(32 bits)
      val mem_slot1_ld_vaddr = in Bits(32 bits)
      val mem_slot1_inst_ld_en = in Bits(8 bits)
      val mem_slot1_inst_st_en = in Bits(8 bits)
      val mem_slot1_error_va = in Bits(32 bits)
      val mem_slot1_excp = in Bool()
      val mem_slot1_excp_num = in Bits(10 bits)
      val div_result = in Bits(32 bits)
      val mod_result = in Bits(32 bits)
      val mul_result = in Bits(64 bits)
      val excp_flush = in Bool()
      val ertn_flush = in Bool()
      val refetch_flush = in Bool()
      val icacop_flush = in Bool()
      val idle_flush = in Bool()
      val data_data_ok = in Bool()
      val dcache_miss = in Bool()
      val data_rdata = in Bits(32 bits)
      val csr_pg = in Bool()
      val csr_da = in Bool()
      val csr_dmw0 = in Bits(32 bits)
      val csr_dmw1 = in Bits(32 bits)
      val csr_plv = in Bits(2 bits)
      val csr_datm = in Bits(2 bits)
      val disable_cache = in Bool()
      val lladdr = in Bits(28 bits)
      val data_index_diff = in Bits(CacheConfig.IndexWidth bits)
      val data_tag_diff = in Bits(CacheConfig.TagWidth bits)
      val data_offset_diff = in Bits(4 bits)
      val data_tlb_found = in Bool()
      val data_tlb_index = in Bits(5 bits)
      val data_tlb_v = in Bool()
      val data_tlb_d = in Bool()
      val data_tlb_mat = in Bits(2 bits)
      val data_tlb_plv = in Bits(2 bits)
      val data_tlb_ppn = in Bits(20 bits)
    }

    val output = new Bundle {
      val mem_allowin = out Bool()
      val mem_to_wb_valid = out Bool()
      val wb_csr_data = out Bits(32 bits)
      val wb_csr_rstat_en = out Bool()
      val wb_st_data = out Bits(32 bits)
      val wb_inst_st_en = out Bits(8 bits)
      val wb_ld_vaddr = out Bits(32 bits)
      val wb_ld_paddr = out Bits(32 bits)
      val wb_inst_ld_en = out Bits(8 bits)
      val wb_cnt_inst = out Bool()
      val wb_timer_64 = out Bits(64 bits)
      val wb_inst = out Bits(32 bits)
      val wb_data_uc = out Bool()
      val wb_paddr = out Bits(32 bits)
      val wb_idle = out Bool()
      val wb_br_pre_error = out Bool()
      val wb_br_pre = out Bool()
      val wb_dcache_miss = out Bool()
      val wb_access_mem = out Bool()
      val wb_icache_miss = out Bool()
      val wb_br_inst = out Bool()
      val wb_icacop_op_en = out Bool()
      val wb_invtlb_vpn = out Bits(19 bits)
      val wb_invtlb_asid = out Bits(10 bits)
      val wb_invtlb = out Bool()
      val wb_tlbrd = out Bool()
      val wb_refetch = out Bool()
      val wb_tlbfill = out Bool()
      val wb_tlbwr = out Bool()
      val wb_tlbsrch_index = out Bits(5 bits)
      val wb_tlbsrch_found = out Bool()
      val wb_tlbsrch = out Bool()
      val wb_error_va = out Bits(32 bits)
      val wb_sc_w = out Bool()
      val wb_ll_w = out Bool()
      val wb_excp_num = out Bits(16 bits)
      val wb_csr_we = out Bool()
      val wb_csr_idx = out Bits(14 bits)
      val wb_csr_result = out Bits(32 bits)
      val wb_ertn = out Bool()
      val wb_excp = out Bool()
      val wb_gr_we = out Bool()
      val wb_dest = out Bits(5 bits)
      val wb_final_result = out Bits(32 bits)
      val wb_pc = out Bits(32 bits)
      val wb_slot1_valid = out Bool()
      val wb_slot1_gr_we = out Bool()
      val wb_slot1_dest = out Bits(5 bits)
      val wb_slot1_result = out Bits(32 bits)
      val wb_slot1_inst = out Bits(32 bits)
      val wb_slot1_pc = out Bits(32 bits)
      val wb_slot1_excp = out Bool()
      val wb_slot1_excp_num = out Bits(16 bits)
      val wb_slot1_error_va = out Bits(32 bits)
      val wb_slot1_access_mem = out Bool()
      val wb_slot1_inst_ld_en = out Bits(8 bits)
      val wb_slot1_inst_st_en = out Bits(8 bits)
      val wb_slot1_st_data = out Bits(32 bits)
      val wb_slot1_ld_vaddr = out Bits(32 bits)
      val wb_slot1_ld_paddr = out Bits(32 bits)
      val wb_slot1_data_uc = out Bool()
      val mem_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem_slot1_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem2_slot1_to_id_forward_bus = out Bits(CpuDefs.MEM_TO_ID_FORWARD_BUS bits)
      val mem_to_id_valid = out Bool()
      val tlb_inst_stall = out Bool()
      val mem_wr_tlbehi = out Bool()
      val mem_flush = out Bool()
      val data_uncache_en = out Bool()
      val tlb_excp_cancel_req = out Bool()
      val sc_cancel_req = out Bool()
      val data_addr_trans_en = out Bool()
      val dmw0_en = out Bool()
      val dmw1_en = out Bool()
      val cacop_op_mode_di = out Bool()
    }
  }

  // csr.h macros
  val PLV0    = 0
  val PLV3    = 3

  // ---------------------------------------------------------------- registers
  val exe_to_mem_reg = ExeToMemReg()
  val mem_to_mem2_reg = MemToWbReg()
  val mem_valid = exe_to_mem_reg.io.output.mem_valid
  val mem_csr_data = exe_to_mem_reg.io.output.mem_csr_data
  val mem_csr_rstat_en = exe_to_mem_reg.io.output.mem_csr_rstat_en
  val mem_st_data = exe_to_mem_reg.io.output.mem_st_data
  val mem_inst_st_en = exe_to_mem_reg.io.output.mem_inst_st_en
  val mem_ld_vaddr = exe_to_mem_reg.io.output.mem_ld_vaddr
  val mem_inst_ld_en = exe_to_mem_reg.io.output.mem_inst_ld_en
  val mem_cnt_inst = exe_to_mem_reg.io.output.mem_cnt_inst
  val mem_timer_64 = exe_to_mem_reg.io.output.mem_timer_64
  val mem_inst = exe_to_mem_reg.io.output.mem_inst
  val mem_error_va = exe_to_mem_reg.io.output.mem_error_va
  val mem_idle = exe_to_mem_reg.io.output.mem_idle
  val mem_cacop = exe_to_mem_reg.io.output.mem_cacop
  val mem_preld_inst = exe_to_mem_reg.io.output.mem_preld_inst
  val mem_br_pre_error = exe_to_mem_reg.io.output.mem_br_pre_error
  val mem_br_pre = exe_to_mem_reg.io.output.mem_br_pre
  val mem_icache_miss = exe_to_mem_reg.io.output.mem_icache_miss
  val mem_br_inst = exe_to_mem_reg.io.output.mem_br_inst
  val mem_icacop_op_en = exe_to_mem_reg.io.output.mem_icacop_op_en
  val mem_mem_sign_exted = exe_to_mem_reg.io.output.mem_mem_sign_exted
  val mem_invtlb_vpn = exe_to_mem_reg.io.output.mem_invtlb_vpn
  val mem_invtlb_asid = exe_to_mem_reg.io.output.mem_invtlb_asid
  val mem_invtlb = exe_to_mem_reg.io.output.mem_invtlb
  val mem_tlbrd = exe_to_mem_reg.io.output.mem_tlbrd
  val mem_refetch = exe_to_mem_reg.io.output.mem_refetch
  val mem_tlbfill = exe_to_mem_reg.io.output.mem_tlbfill
  val mem_tlbwr = exe_to_mem_reg.io.output.mem_tlbwr
  val mem_tlbsrch = exe_to_mem_reg.io.output.mem_tlbsrch
  val mem_store_op = exe_to_mem_reg.io.output.mem_store_op
  val mem_sc_w = exe_to_mem_reg.io.output.mem_sc_w
  val mem_ll_w = exe_to_mem_reg.io.output.mem_ll_w
  val mem_excp_num = exe_to_mem_reg.io.output.mem_excp_num
  val mem_csr_we = exe_to_mem_reg.io.output.mem_csr_we
  val mem_csr_idx = exe_to_mem_reg.io.output.mem_csr_idx
  val mem_csr_result = exe_to_mem_reg.io.output.mem_csr_result
  val mem_ertn = exe_to_mem_reg.io.output.mem_ertn
  val mem_excp = exe_to_mem_reg.io.output.mem_excp
  val mem_mem_size = exe_to_mem_reg.io.output.mem_mem_size
  val mem_mul_div_op = exe_to_mem_reg.io.output.mem_mul_div_op
  val mem_div_result = exe_to_mem_reg.io.output.mem_div_result
  val mem_mod_result = exe_to_mem_reg.io.output.mem_mod_result
  val mem_load_op = exe_to_mem_reg.io.output.mem_load_op
  val mem_gr_we = exe_to_mem_reg.io.output.mem_gr_we
  val mem_dest = exe_to_mem_reg.io.output.mem_dest
  val mem_exe_result = exe_to_mem_reg.io.output.mem_exe_result
  val mem_pc = exe_to_mem_reg.io.output.mem_pc
  val mem_slot1_valid = exe_to_mem_reg.io.output.mem_slot1_valid
  val mem_slot1_gr_we = exe_to_mem_reg.io.output.mem_slot1_gr_we
  val mem_slot1_dest = exe_to_mem_reg.io.output.mem_slot1_dest
  val mem_slot1_result = exe_to_mem_reg.io.output.mem_slot1_result
  val mem_slot1_mul_op = exe_to_mem_reg.io.output.mem_slot1_mul_op
  val mem_slot1_inst = exe_to_mem_reg.io.output.mem_slot1_inst
  val mem_slot1_pc = exe_to_mem_reg.io.output.mem_slot1_pc
  val mem_slot1_mem_sign_exted = exe_to_mem_reg.io.output.mem_slot1_mem_sign_exted
  val mem_slot1_mem_size = exe_to_mem_reg.io.output.mem_slot1_mem_size
  val mem_slot1_load_op = exe_to_mem_reg.io.output.mem_slot1_load_op
  val mem_slot1_store_op = exe_to_mem_reg.io.output.mem_slot1_store_op
  val mem_slot1_st_data = exe_to_mem_reg.io.output.mem_slot1_st_data
  val mem_slot1_ld_vaddr = exe_to_mem_reg.io.output.mem_slot1_ld_vaddr
  val mem_slot1_inst_ld_en = exe_to_mem_reg.io.output.mem_slot1_inst_ld_en
  val mem_slot1_inst_st_en = exe_to_mem_reg.io.output.mem_slot1_inst_st_en
  val mem_slot1_error_va = exe_to_mem_reg.io.output.mem_slot1_error_va
  val mem_slot1_excp = exe_to_mem_reg.io.output.mem_slot1_excp
  val mem_slot1_excp_num = exe_to_mem_reg.io.output.mem_slot1_excp_num
  val data_rd_buff     = Reg(Bits(32 bits)) init 0
  val data_buff_enable = Reg(Bool()) init False
  val data_miss_buff   = Reg(Bool()) init False

  // ---------------------------------------------------------- combinational
  val lane0_access_mem = mem_store_op || mem_load_op
  val lane1_access_mem = mem_slot1_valid && (mem_slot1_store_op || mem_slot1_load_op)
  val access_mem = lane0_access_mem || lane1_access_mem
  val mem_owner_lane1 = lane1_access_mem
  val active_load_op = Mux(mem_owner_lane1, mem_slot1_load_op, mem_load_op)
  val active_store_op = Mux(mem_owner_lane1, mem_slot1_store_op, mem_store_op)
  val active_mem_size = Mux(mem_owner_lane1, mem_slot1_mem_size, mem_mem_size)
  val active_mem_sign_exted = Mux(mem_owner_lane1, mem_slot1_mem_sign_exted, mem_mem_sign_exted)
  val active_error_va = Mux(mem_owner_lane1, mem_slot1_error_va, mem_error_va)
  val flush_sign = io.input.excp_flush || io.input.ertn_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush

  val mem_rdata = Mux(data_buff_enable, data_rd_buff, io.input.data_rdata)

  val sram_addr_low2bit = active_error_va(1) ## active_error_va(0)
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
    Mux(active_mem_size(0) &&  active_mem_sign_exted, byteSext, B(0, 32 bits)) |
        Mux(active_mem_size(0) && !active_mem_sign_exted, byteZext, B(0, 32 bits)) |
        Mux(active_mem_size(1) &&  active_mem_sign_exted, halfSext, B(0, 32 bits)) |
        Mux(active_mem_size(1) && !active_mem_sign_exted, halfZext, B(0, 32 bits)) |
        Mux(active_mem_size.asUInt === 0, mem_rdata, B(0, 32 bits))

  // sc_cancel_req is used by mem_final_result; declare paddr / sc first
  val paddr      = io.input.data_tlb_ppn ## active_error_va(11 downto 0)      // 32 bits
  val sc_addr_eq = io.input.lladdr === paddr(31 downto 4)

  // addr trans mode
  val pg_mode = !io.input.csr_da && io.input.csr_pg
  val da_mode = io.input.csr_da && !io.input.csr_pg

  // dmw enables
  val dmw0_en = ((io.input.csr_dmw0(PLV0) && io.input.csr_plv === B(0, 2 bits)) || (io.input.csr_dmw0(PLV3) && io.input.csr_plv === B(3, 2 bits))) &&
      (active_error_va(31 downto 29) === io.input.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.input.csr_dmw1(PLV0) && io.input.csr_plv === B(0, 2 bits)) || (io.input.csr_dmw1(PLV3) && io.input.csr_plv === B(3, 2 bits))) &&
      (active_error_va(31 downto 29) === io.input.csr_dmw1(31 downto 29)) && pg_mode

  val cacop_op         = mem_dest
  val cacop_op_mode    = cacop_op(4 downto 3)
  val cacop_op_mode_di = mem_cacop && ((cacop_op_mode === B(0, 2 bits)) || (cacop_op_mode === B(1, 2 bits)))

  val data_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en && !cacop_op_mode_di

  val data_uncache_en = (da_mode && (io.input.csr_datm === B(0, 2 bits))) ||
      (dmw0_en && (io.input.csr_dmw0(5 downto 4) === B(0, 2 bits))) ||
      (dmw1_en && (io.input.csr_dmw1(5 downto 4) === B(0, 2 bits))) ||
      (data_addr_trans_en && (io.input.data_tlb_mat === B(0, 2 bits))) ||
      io.input.disable_cache

  val sc_cancel_req = (!sc_addr_eq || data_uncache_en) && mem_sc_w && access_mem

  val mem_final_result =
    Mux(mem_load_op, mem_result, B(0, 32 bits)) |
        Mux(mem_mul_div_op(0), io.input.mul_result(31 downto 0), B(0, 32 bits)) |
        Mux(mem_mul_div_op(1), io.input.mul_result(63 downto 32), B(0, 32 bits)) |
        Mux(mem_mul_div_op(2), mem_div_result, B(0, 32 bits)) |
        Mux(mem_mul_div_op(3), mem_mod_result, B(0, 32 bits)) |
        Mux((mem_mul_div_op.asUInt === 0) && !mem_load_op,
          mem_exe_result & Mux(!sc_cancel_req, B((31 downto 0) -> True), B(0, 32 bits)), B(0, 32 bits))

  val mem_non_load_forward_result =
    Mux(mem_mul_div_op(0), io.input.mul_result(31 downto 0), B(0, 32 bits)) |
        Mux(mem_mul_div_op(1), io.input.mul_result(63 downto 32), B(0, 32 bits)) |
        Mux(mem_mul_div_op(2), mem_div_result, B(0, 32 bits)) |
        Mux(mem_mul_div_op(3), mem_mod_result, B(0, 32 bits)) |
        Mux((mem_mul_div_op.asUInt === 0) && !mem_load_op,
          mem_exe_result & Mux(!sc_cancel_req, B((31 downto 0) -> True), B(0, 32 bits)), B(0, 32 bits))

  // forward path
  val dest_zero      = mem_dest === B"5'b00000"
  val forward_enable = mem_gr_we & ~dest_zero & mem_valid

  // tlb exceptions (declared after data_addr_trans_en/access_mem)
  val excp_tlbr = (access_mem || mem_cacop) && !io.input.data_tlb_found && data_addr_trans_en
  val excp_pil  = (active_load_op || mem_cacop) && !io.input.data_tlb_v && data_addr_trans_en
  val excp_pis  = active_store_op && !io.input.data_tlb_v && data_addr_trans_en
  val excp_ppi  = access_mem && io.input.data_tlb_v && (io.input.csr_plv.asUInt > io.input.data_tlb_plv.asUInt) && data_addr_trans_en
  val excp_pme  = active_store_op && io.input.data_tlb_v && (io.input.csr_plv.asUInt <= io.input.data_tlb_plv.asUInt) && !io.input.data_tlb_d && data_addr_trans_en

  val active_tlb_excp = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme
  val lane0_tlb_excp = active_tlb_excp && !mem_owner_lane1
  val lane1_tlb_excp = active_tlb_excp && mem_owner_lane1
  val excp     = lane0_tlb_excp || mem_excp
  val excp_num = (excp_pil && !mem_owner_lane1) ##
                 (excp_pis && !mem_owner_lane1) ##
                 (excp_ppi && !mem_owner_lane1) ##
                 (excp_pme && !mem_owner_lane1) ##
                 (excp_tlbr && !mem_owner_lane1) ## False ## mem_excp_num
  val lane1_excp = mem_slot1_excp || lane1_tlb_excp
  val lane1_excp_num = (excp_pil && mem_owner_lane1) ##
                       (excp_pis && mem_owner_lane1) ##
                       (excp_ppi && mem_owner_lane1) ##
                       (excp_pme && mem_owner_lane1) ##
                       (excp_tlbr && mem_owner_lane1) ## False ## mem_slot1_excp_num

  val tlb_excp_cancel_req = excp_tlbr || excp_pil || excp_pis || excp_ppi || excp_pme

  // ready/allow. MEM2 is an elastic result stage between cache lookup and WB.
  val mem2_valid        = mem_to_mem2_reg.io.output.wb_valid
  val mem2_allowin      = !mem2_valid || io.input.wb_allowin
  val data_response_expected = mem_valid && access_mem && !excp && !lane1_excp && !sc_cancel_req
  val live_data_response = io.input.data_data_ok && data_response_expected
  val mem_ready_go      = live_data_response || data_buff_enable || !access_mem || excp || lane1_excp || sc_cancel_req
  val mem_allowin       = !mem_valid || mem_ready_go && mem2_allowin
  val mem_to_mem2_valid = mem_valid && mem_ready_go
  val dep_need_stall    = mem_load_op

  val mem_flush = (excp | lane1_excp | mem_ertn | (mem_csr_we | (mem_ll_w | mem_sc_w) & !excp) | mem_refetch | mem_idle) & mem_valid

  val mem_wr_tlbehi = mem_csr_we && (mem_csr_idx === B"14'h11") && mem_valid

  // The DTLB tag is aligned with the instruction held in MEM.  Use that
  // instruction's stable page offset as well: EXE may already contain the next
  // memory operation while MEM waits for a pending DCache request to replay.
  val mem_ld_paddr = io.input.data_tag_diff ## active_error_va(CacheConfig.TagLsb - 1 downto 0)

  // ---------------------------------------------------------- MEM1 -> MEM2 fields
  mem_to_mem2_reg.io.input.flush            := flush_sign
  mem_to_mem2_reg.io.input.wb_allowin       := mem2_allowin
  mem_to_mem2_reg.io.input.mem_to_wb_valid  := mem_to_mem2_valid
  mem_to_mem2_reg.io.input.wb_csr_data      := mem_csr_data
  mem_to_mem2_reg.io.input.wb_csr_rstat_en  := mem_csr_rstat_en
  mem_to_mem2_reg.io.input.wb_st_data       := mem_st_data
  mem_to_mem2_reg.io.input.wb_inst_st_en    := mem_inst_st_en
  mem_to_mem2_reg.io.input.wb_ld_vaddr      := mem_ld_vaddr
  mem_to_mem2_reg.io.input.wb_ld_paddr      := mem_ld_paddr
  mem_to_mem2_reg.io.input.wb_inst_ld_en    := mem_inst_ld_en
  mem_to_mem2_reg.io.input.wb_cnt_inst      := mem_cnt_inst
  mem_to_mem2_reg.io.input.wb_timer_64      := mem_timer_64
  mem_to_mem2_reg.io.input.wb_inst          := mem_inst
  mem_to_mem2_reg.io.input.wb_data_uc       := data_uncache_en && lane0_access_mem
  mem_to_mem2_reg.io.input.wb_paddr         := paddr
  mem_to_mem2_reg.io.input.wb_idle          := mem_idle
  mem_to_mem2_reg.io.input.wb_br_pre_error  := mem_br_pre_error
  mem_to_mem2_reg.io.input.wb_br_pre        := mem_br_pre
  mem_to_mem2_reg.io.input.wb_dcache_miss   := Mux(data_buff_enable, data_miss_buff, io.input.dcache_miss)
  mem_to_mem2_reg.io.input.wb_access_mem    := lane0_access_mem
  mem_to_mem2_reg.io.input.wb_icache_miss   := mem_icache_miss
  mem_to_mem2_reg.io.input.wb_br_inst       := mem_br_inst
  mem_to_mem2_reg.io.input.wb_icacop_op_en  := mem_icacop_op_en
  mem_to_mem2_reg.io.input.wb_invtlb_vpn    := mem_invtlb_vpn
  mem_to_mem2_reg.io.input.wb_invtlb_asid   := mem_invtlb_asid
  mem_to_mem2_reg.io.input.wb_invtlb        := mem_invtlb
  mem_to_mem2_reg.io.input.wb_tlbrd         := mem_tlbrd
  mem_to_mem2_reg.io.input.wb_refetch       := mem_refetch
  mem_to_mem2_reg.io.input.wb_tlbfill       := mem_tlbfill
  mem_to_mem2_reg.io.input.wb_tlbwr         := mem_tlbwr
  mem_to_mem2_reg.io.input.wb_tlbsrch_index := io.input.data_tlb_index
  mem_to_mem2_reg.io.input.wb_tlbsrch_found := io.input.data_tlb_found
  mem_to_mem2_reg.io.input.wb_tlbsrch       := mem_tlbsrch
  mem_to_mem2_reg.io.input.wb_error_va      := mem_error_va
  mem_to_mem2_reg.io.input.wb_sc_w          := mem_sc_w
  mem_to_mem2_reg.io.input.wb_ll_w          := mem_ll_w
  mem_to_mem2_reg.io.input.wb_excp_num      := excp_num
  mem_to_mem2_reg.io.input.wb_csr_we        := mem_csr_we
  mem_to_mem2_reg.io.input.wb_csr_idx       := mem_csr_idx
  mem_to_mem2_reg.io.input.wb_csr_result    := mem_csr_result
  mem_to_mem2_reg.io.input.wb_ertn          := mem_ertn
  mem_to_mem2_reg.io.input.wb_excp          := excp
  mem_to_mem2_reg.io.input.wb_gr_we         := mem_gr_we
  mem_to_mem2_reg.io.input.wb_dest          := mem_dest
  mem_to_mem2_reg.io.input.wb_final_result  := mem_final_result
  mem_to_mem2_reg.io.input.wb_pc            := mem_pc

  // --------------------------------------------------------------- MEM2 -> WB fields
  io.output.wb_csr_data        := mem_to_mem2_reg.io.output.wb_csr_data
  io.output.wb_csr_rstat_en    := mem_to_mem2_reg.io.output.wb_csr_rstat_en
  io.output.wb_st_data         := mem_to_mem2_reg.io.output.wb_st_data
  io.output.wb_inst_st_en      := mem_to_mem2_reg.io.output.wb_inst_st_en
  io.output.wb_ld_vaddr        := mem_to_mem2_reg.io.output.wb_ld_vaddr
  io.output.wb_ld_paddr        := mem_to_mem2_reg.io.output.wb_ld_paddr
  io.output.wb_inst_ld_en      := mem_to_mem2_reg.io.output.wb_inst_ld_en
  io.output.wb_cnt_inst        := mem_to_mem2_reg.io.output.wb_cnt_inst
  io.output.wb_timer_64        := mem_to_mem2_reg.io.output.wb_timer_64
  io.output.wb_inst            := mem_to_mem2_reg.io.output.wb_inst
  io.output.wb_data_uc         := mem_to_mem2_reg.io.output.wb_data_uc
  io.output.wb_paddr           := mem_to_mem2_reg.io.output.wb_paddr
  io.output.wb_idle            := mem_to_mem2_reg.io.output.wb_idle
  io.output.wb_br_pre_error    := mem_to_mem2_reg.io.output.wb_br_pre_error
  io.output.wb_br_pre          := mem_to_mem2_reg.io.output.wb_br_pre
  io.output.wb_dcache_miss     := mem_to_mem2_reg.io.output.wb_dcache_miss
  io.output.wb_access_mem      := mem_to_mem2_reg.io.output.wb_access_mem
  io.output.wb_icache_miss     := mem_to_mem2_reg.io.output.wb_icache_miss
  io.output.wb_br_inst         := mem_to_mem2_reg.io.output.wb_br_inst
  io.output.wb_icacop_op_en    := mem_to_mem2_reg.io.output.wb_icacop_op_en
  io.output.wb_invtlb_vpn      := mem_to_mem2_reg.io.output.wb_invtlb_vpn
  io.output.wb_invtlb_asid     := mem_to_mem2_reg.io.output.wb_invtlb_asid
  io.output.wb_invtlb          := mem_to_mem2_reg.io.output.wb_invtlb
  io.output.wb_tlbrd           := mem_to_mem2_reg.io.output.wb_tlbrd
  io.output.wb_refetch         := mem_to_mem2_reg.io.output.wb_refetch
  io.output.wb_tlbfill         := mem_to_mem2_reg.io.output.wb_tlbfill
  io.output.wb_tlbwr           := mem_to_mem2_reg.io.output.wb_tlbwr
  io.output.wb_tlbsrch_index   := mem_to_mem2_reg.io.output.wb_tlbsrch_index
  io.output.wb_tlbsrch_found   := mem_to_mem2_reg.io.output.wb_tlbsrch_found
  io.output.wb_tlbsrch         := mem_to_mem2_reg.io.output.wb_tlbsrch
  io.output.wb_error_va        := mem_to_mem2_reg.io.output.wb_error_va
  io.output.wb_sc_w            := mem_to_mem2_reg.io.output.wb_sc_w
  io.output.wb_ll_w            := mem_to_mem2_reg.io.output.wb_ll_w
  io.output.wb_excp_num        := mem_to_mem2_reg.io.output.wb_excp_num
  io.output.wb_csr_we          := mem_to_mem2_reg.io.output.wb_csr_we
  io.output.wb_csr_idx         := mem_to_mem2_reg.io.output.wb_csr_idx
  io.output.wb_csr_result      := mem_to_mem2_reg.io.output.wb_csr_result
  io.output.wb_ertn            := mem_to_mem2_reg.io.output.wb_ertn
  io.output.wb_excp            := mem_to_mem2_reg.io.output.wb_excp
  io.output.wb_gr_we           := mem_to_mem2_reg.io.output.wb_gr_we
  io.output.wb_dest            := mem_to_mem2_reg.io.output.wb_dest
  io.output.wb_final_result    := mem_to_mem2_reg.io.output.wb_final_result
  io.output.wb_pc              := mem_to_mem2_reg.io.output.wb_pc

  // ---------------------------------------------------- mem_to_id_forward_bus
  io.output.mem_to_id_forward_bus := dep_need_stall ##  // 38:38
      forward_enable ##  // 37:37
      mem_dest        ##  // 36:32
      mem_non_load_forward_result // 31:0

  val mem_slot1_final_result =
    Mux(mem_slot1_load_op, mem_result, B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(0), io.input.mul_result(31 downto 0), B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(1), io.input.mul_result(63 downto 32), B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(2), mem_div_result, B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(3), mem_mod_result, B(0, 32 bits)) |
        Mux(!mem_slot1_mul_op.orR && !mem_slot1_load_op, mem_slot1_result, B(0, 32 bits))

  val mem_slot1_non_load_forward_result =
    Mux(mem_slot1_mul_op(0), io.input.mul_result(31 downto 0), B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(1), io.input.mul_result(63 downto 32), B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(2), mem_div_result, B(0, 32 bits)) |
        Mux(mem_slot1_mul_op(3), mem_mod_result, B(0, 32 bits)) |
        Mux(!mem_slot1_mul_op.orR && !mem_slot1_load_op, mem_slot1_result, B(0, 32 bits))

  val mem_slot1_dest_zero = mem_slot1_dest === B"5'b00000"
  val mem_slot1_forward_enable = mem_slot1_gr_we && !mem_slot1_dest_zero && mem_slot1_valid && mem_valid && !lane1_excp
  val mem_slot1_dep_need_stall = mem_slot1_load_op
  io.output.mem_slot1_to_id_forward_bus := mem_slot1_dep_need_stall ## mem_slot1_forward_enable ##
    mem_slot1_dest ## mem_slot1_non_load_forward_result

  mem_to_mem2_reg.io.input.wb_slot1_valid      := mem_slot1_valid
  mem_to_mem2_reg.io.input.wb_slot1_gr_we      := mem_slot1_gr_we
  mem_to_mem2_reg.io.input.wb_slot1_dest       := mem_slot1_dest
  mem_to_mem2_reg.io.input.wb_slot1_result     := mem_slot1_final_result
  mem_to_mem2_reg.io.input.wb_slot1_inst       := mem_slot1_inst
  mem_to_mem2_reg.io.input.wb_slot1_pc         := mem_slot1_pc
  mem_to_mem2_reg.io.input.wb_slot1_excp       := lane1_excp
  mem_to_mem2_reg.io.input.wb_slot1_excp_num   := lane1_excp_num
  mem_to_mem2_reg.io.input.wb_slot1_error_va   := mem_slot1_error_va
  mem_to_mem2_reg.io.input.wb_slot1_access_mem := lane1_access_mem
  mem_to_mem2_reg.io.input.wb_slot1_inst_ld_en := mem_slot1_inst_ld_en
  mem_to_mem2_reg.io.input.wb_slot1_inst_st_en := mem_slot1_inst_st_en
  mem_to_mem2_reg.io.input.wb_slot1_st_data    := mem_slot1_st_data
  mem_to_mem2_reg.io.input.wb_slot1_ld_vaddr   := mem_slot1_ld_vaddr
  mem_to_mem2_reg.io.input.wb_slot1_ld_paddr   := mem_ld_paddr
  mem_to_mem2_reg.io.input.wb_slot1_data_uc    := data_uncache_en && lane1_access_mem

  io.output.wb_slot1_valid      := mem_to_mem2_reg.io.output.wb_slot1_valid
  io.output.wb_slot1_gr_we      := mem_to_mem2_reg.io.output.wb_slot1_gr_we
  io.output.wb_slot1_dest       := mem_to_mem2_reg.io.output.wb_slot1_dest
  io.output.wb_slot1_result     := mem_to_mem2_reg.io.output.wb_slot1_result
  io.output.wb_slot1_inst       := mem_to_mem2_reg.io.output.wb_slot1_inst
  io.output.wb_slot1_pc         := mem_to_mem2_reg.io.output.wb_slot1_pc
  io.output.wb_slot1_excp       := mem_to_mem2_reg.io.output.wb_slot1_excp
  io.output.wb_slot1_excp_num   := mem_to_mem2_reg.io.output.wb_slot1_excp_num
  io.output.wb_slot1_error_va   := mem_to_mem2_reg.io.output.wb_slot1_error_va
  io.output.wb_slot1_access_mem := mem_to_mem2_reg.io.output.wb_slot1_access_mem
  io.output.wb_slot1_inst_ld_en := mem_to_mem2_reg.io.output.wb_slot1_inst_ld_en
  io.output.wb_slot1_inst_st_en := mem_to_mem2_reg.io.output.wb_slot1_inst_st_en
  io.output.wb_slot1_st_data    := mem_to_mem2_reg.io.output.wb_slot1_st_data
  io.output.wb_slot1_ld_vaddr   := mem_to_mem2_reg.io.output.wb_slot1_ld_vaddr
  io.output.wb_slot1_ld_paddr   := mem_to_mem2_reg.io.output.wb_slot1_ld_paddr
  io.output.wb_slot1_data_uc    := mem_to_mem2_reg.io.output.wb_slot1_data_uc

  val mem2_dest_zero = mem_to_mem2_reg.io.output.wb_dest === B"5'b00000"
  val mem2_forward_enable = mem_to_mem2_reg.io.output.wb_gr_we && !mem2_dest_zero &&
    mem2_valid && !mem_to_mem2_reg.io.output.wb_excp
  io.output.mem2_to_id_forward_bus := False ## mem2_forward_enable ##
    mem_to_mem2_reg.io.output.wb_dest ## mem_to_mem2_reg.io.output.wb_final_result

  val mem2_slot1_dest_zero = mem_to_mem2_reg.io.output.wb_slot1_dest === B"5'b00000"
  val mem2_slot1_forward_enable = mem_to_mem2_reg.io.output.wb_slot1_gr_we &&
    !mem2_slot1_dest_zero && mem2_valid && mem_to_mem2_reg.io.output.wb_slot1_valid &&
    !mem_to_mem2_reg.io.output.wb_excp && !mem_to_mem2_reg.io.output.wb_slot1_excp
  io.output.mem2_slot1_to_id_forward_bus := False ## mem2_slot1_forward_enable ##
    mem_to_mem2_reg.io.output.wb_slot1_dest ## mem_to_mem2_reg.io.output.wb_slot1_result

  // -------------------------------------------------------------- registers
  exe_to_mem_reg.io.input.flush            := flush_sign
  exe_to_mem_reg.io.input.mem_allowin      := mem_allowin
  exe_to_mem_reg.io.input.exe_to_mem_valid := io.input.exe_to_mem_valid
  exe_to_mem_reg.io.input.mem_csr_data := io.input.mem_csr_data
  exe_to_mem_reg.io.input.mem_csr_rstat_en := io.input.mem_csr_rstat_en
  exe_to_mem_reg.io.input.mem_st_data := io.input.mem_st_data
  exe_to_mem_reg.io.input.mem_inst_st_en := io.input.mem_inst_st_en
  exe_to_mem_reg.io.input.mem_ld_vaddr := io.input.mem_ld_vaddr
  exe_to_mem_reg.io.input.mem_inst_ld_en := io.input.mem_inst_ld_en
  exe_to_mem_reg.io.input.mem_cnt_inst := io.input.mem_cnt_inst
  exe_to_mem_reg.io.input.mem_timer_64 := io.input.mem_timer_64
  exe_to_mem_reg.io.input.mem_inst := io.input.mem_inst
  exe_to_mem_reg.io.input.mem_error_va := io.input.mem_error_va
  exe_to_mem_reg.io.input.mem_idle := io.input.mem_idle
  exe_to_mem_reg.io.input.mem_cacop := io.input.mem_cacop
  exe_to_mem_reg.io.input.mem_preld_inst := io.input.mem_preld_inst
  exe_to_mem_reg.io.input.mem_br_pre_error := io.input.mem_br_pre_error
  exe_to_mem_reg.io.input.mem_br_pre := io.input.mem_br_pre
  exe_to_mem_reg.io.input.mem_icache_miss := io.input.mem_icache_miss
  exe_to_mem_reg.io.input.mem_br_inst := io.input.mem_br_inst
  exe_to_mem_reg.io.input.mem_icacop_op_en := io.input.mem_icacop_op_en
  exe_to_mem_reg.io.input.mem_mem_sign_exted := io.input.mem_mem_sign_exted
  exe_to_mem_reg.io.input.mem_invtlb_vpn := io.input.mem_invtlb_vpn
  exe_to_mem_reg.io.input.mem_invtlb_asid := io.input.mem_invtlb_asid
  exe_to_mem_reg.io.input.mem_invtlb := io.input.mem_invtlb
  exe_to_mem_reg.io.input.mem_tlbrd := io.input.mem_tlbrd
  exe_to_mem_reg.io.input.mem_refetch := io.input.mem_refetch
  exe_to_mem_reg.io.input.mem_tlbfill := io.input.mem_tlbfill
  exe_to_mem_reg.io.input.mem_tlbwr := io.input.mem_tlbwr
  exe_to_mem_reg.io.input.mem_tlbsrch := io.input.mem_tlbsrch
  exe_to_mem_reg.io.input.mem_store_op := io.input.mem_store_op
  exe_to_mem_reg.io.input.mem_sc_w := io.input.mem_sc_w
  exe_to_mem_reg.io.input.mem_ll_w := io.input.mem_ll_w
  exe_to_mem_reg.io.input.mem_excp_num := io.input.mem_excp_num
  exe_to_mem_reg.io.input.mem_csr_we := io.input.mem_csr_we
  exe_to_mem_reg.io.input.mem_csr_idx := io.input.mem_csr_idx
  exe_to_mem_reg.io.input.mem_csr_result := io.input.mem_csr_result
  exe_to_mem_reg.io.input.mem_ertn := io.input.mem_ertn
  exe_to_mem_reg.io.input.mem_excp := io.input.mem_excp
  exe_to_mem_reg.io.input.mem_mem_size := io.input.mem_mem_size
  exe_to_mem_reg.io.input.mem_mul_div_op := io.input.mem_mul_div_op
  exe_to_mem_reg.io.input.mem_div_result := io.input.div_result
  exe_to_mem_reg.io.input.mem_mod_result := io.input.mod_result
  exe_to_mem_reg.io.input.mem_load_op := io.input.mem_load_op
  exe_to_mem_reg.io.input.mem_gr_we := io.input.mem_gr_we
  exe_to_mem_reg.io.input.mem_dest := io.input.mem_dest
  exe_to_mem_reg.io.input.mem_exe_result := io.input.mem_exe_result
  exe_to_mem_reg.io.input.mem_pc := io.input.mem_pc
  exe_to_mem_reg.io.input.mem_slot1_valid := io.input.mem_slot1_valid
  exe_to_mem_reg.io.input.mem_slot1_gr_we := io.input.mem_slot1_gr_we
  exe_to_mem_reg.io.input.mem_slot1_dest := io.input.mem_slot1_dest
  exe_to_mem_reg.io.input.mem_slot1_result := io.input.mem_slot1_result
  exe_to_mem_reg.io.input.mem_slot1_mul_op := io.input.mem_slot1_mul_op
  exe_to_mem_reg.io.input.mem_slot1_inst := io.input.mem_slot1_inst
  exe_to_mem_reg.io.input.mem_slot1_pc := io.input.mem_slot1_pc
  exe_to_mem_reg.io.input.mem_slot1_mem_sign_exted := io.input.mem_slot1_mem_sign_exted
  exe_to_mem_reg.io.input.mem_slot1_mem_size := io.input.mem_slot1_mem_size
  exe_to_mem_reg.io.input.mem_slot1_load_op := io.input.mem_slot1_load_op
  exe_to_mem_reg.io.input.mem_slot1_store_op := io.input.mem_slot1_store_op
  exe_to_mem_reg.io.input.mem_slot1_st_data := io.input.mem_slot1_st_data
  exe_to_mem_reg.io.input.mem_slot1_ld_vaddr := io.input.mem_slot1_ld_vaddr
  exe_to_mem_reg.io.input.mem_slot1_inst_ld_en := io.input.mem_slot1_inst_ld_en
  exe_to_mem_reg.io.input.mem_slot1_inst_st_en := io.input.mem_slot1_inst_st_en
  exe_to_mem_reg.io.input.mem_slot1_error_va := io.input.mem_slot1_error_va
  exe_to_mem_reg.io.input.mem_slot1_excp := io.input.mem_slot1_excp
  exe_to_mem_reg.io.input.mem_slot1_excp_num := io.input.mem_slot1_excp_num

  val data_response_consumed = mem_valid && access_mem && mem_ready_go && mem2_allowin

  when(flush_sign) {
    data_rd_buff     := B(0, 32 bits)
    data_buff_enable := False
    data_miss_buff   := False
  } otherwise {
    when(data_buff_enable && data_response_consumed) {
      data_buff_enable := False
      data_miss_buff   := False
    }
    // The normal hit/refill response falls through to MEM2 in this cycle.  Only
    // retain it when MEM2 is backpressured and cannot capture the result.
    when(live_data_response && !data_buff_enable && !mem2_allowin) {
      data_rd_buff     := io.input.data_rdata
      data_buff_enable := True
      data_miss_buff   := io.input.dcache_miss
    }
  }

  val mem2_tlb_inst_stall = (mem_to_mem2_reg.io.output.wb_tlbsrch ||
    mem_to_mem2_reg.io.output.wb_tlbrd) && mem2_valid
  val mem2_wr_tlbehi = mem_to_mem2_reg.io.output.wb_csr_we &&
    (mem_to_mem2_reg.io.output.wb_csr_idx === B"14'h11") && mem2_valid
  val mem2_flush = (mem_to_mem2_reg.io.output.wb_excp ||
    (mem_to_mem2_reg.io.output.wb_slot1_valid && mem_to_mem2_reg.io.output.wb_slot1_excp) ||
    mem_to_mem2_reg.io.output.wb_ertn || mem_to_mem2_reg.io.output.wb_csr_we ||
    ((mem_to_mem2_reg.io.output.wb_ll_w || mem_to_mem2_reg.io.output.wb_sc_w) &&
      !mem_to_mem2_reg.io.output.wb_excp) ||
    mem_to_mem2_reg.io.output.wb_refetch || mem_to_mem2_reg.io.output.wb_idle) && mem2_valid

  // ------------------------------------------------------------ io outputs
  io.output.mem_allowin          := mem_allowin
  io.output.mem_to_wb_valid      := mem2_valid
  io.output.mem_to_id_valid      := mem_valid || mem2_valid
  io.output.tlb_inst_stall       := ((mem_tlbsrch || mem_tlbrd) && mem_valid) || mem2_tlb_inst_stall
  io.output.mem_wr_tlbehi        := mem_wr_tlbehi || mem2_wr_tlbehi
  io.output.mem_flush            := mem_flush || mem2_flush
  io.output.data_uncache_en     := data_uncache_en
  io.output.tlb_excp_cancel_req := tlb_excp_cancel_req
  io.output.sc_cancel_req       := sc_cancel_req
  io.output.data_addr_trans_en  := data_addr_trans_en
  io.output.dmw0_en             := dmw0_en
  io.output.dmw1_en             := dmw1_en
  io.output.cacop_op_mode_di    := cacop_op_mode_di
}
