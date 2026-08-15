package nscscc2026

import spinal.core._

case class WbStage() extends Component {
  setDefinitionName("wb_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val mem_to_wb_valid = in Bool ()
      val wb_packet = in(IssuePacket4())
      val wb_csr_data = in Bits(32 bits)
      val wb_csr_rstat_en = in Bool()
      val wb_st_data = in Bits(32 bits)
      val wb_inst_st_en = in Bits(8 bits)
      val wb_ld_vaddr = in Bits(32 bits)
      val wb_ld_paddr = in Bits(32 bits)
      val wb_inst_ld_en = in Bits(8 bits)
      val wb_cnt_inst = in Bool()
      val wb_timer_64 = in Bits(64 bits)
      val wb_inst = in Bits(32 bits)
      val wb_data_uc = in Bool()
      val wb_paddr = in Bits(32 bits)
      val wb_idle = in Bool()
      val wb_access_mem = in Bool()
      val wb_icacop_op_en = in Bool()
      val wb_invtlb_vpn = in Bits(19 bits)
      val wb_invtlb_asid = in Bits(10 bits)
      val wb_invtlb = in Bool()
      val wb_tlbrd = in Bool()
      val wb_refetch = in Bool()
      val wb_tlbfill = in Bool()
      val wb_tlbwr = in Bool()
      val wb_tlbsrch_index = in Bits(5 bits)
      val wb_tlbsrch_found = in Bool()
      val wb_tlbsrch = in Bool()
      val wb_error_va = in Bits(32 bits)
      val wb_sc_w = in Bool()
      val wb_ll_w = in Bool()
      val wb_excp_num = in Bits(16 bits)
      val wb_csr_we = in Bool()
      val wb_csr_idx = in Bits(14 bits)
      val wb_csr_result = in Bits(32 bits)
      val wb_ertn = in Bool()
      val wb_excp = in Bool()
      val wb_gr_we = in Bool()
      val wb_dest = in Bits(5 bits)
      val wb_final_result = in Bits(32 bits)
      val wb_pc = in Bits(32 bits)
      val wb_slot1_valid = in Bool()
      val wb_slot1_gr_we = in Bool()
      val wb_slot1_dest = in Bits(5 bits)
      val wb_slot1_result = in Bits(32 bits)
      val wb_slot1_inst = in Bits(32 bits)
      val wb_slot1_pc = in Bits(32 bits)
      val wb_slot1_excp = in Bool()
      val wb_slot1_excp_num = in Bits(16 bits)
      val wb_slot1_error_va = in Bits(32 bits)
      val wb_slot1_access_mem = in Bool()
      val wb_slot1_inst_ld_en = in Bits(8 bits)
      val wb_slot1_inst_st_en = in Bits(8 bits)
      val wb_slot1_st_data = in Bits(32 bits)
      val wb_slot1_ld_vaddr = in Bits(32 bits)
      val wb_slot1_ld_paddr = in Bits(32 bits)
      val debug_break_point = in Bool ()
    }

    val output = new Bundle {
      val packet = out(IssuePacket4())
      val mem_to_wb_ready = out Bool ()
      val wb_to_rf_bus = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus2 = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus3 = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_rf_bus4 = out Bits (CpuDefs.WB_TO_RF_BUS_WD bits)
      val wb_to_id_valid = out Bool ()
      val csr_era = out Bits (32 bits)
      val csr_esubcode = out Bits (9 bits)
      val csr_ecode = out Bits (6 bits)
      val excp_flush = out Bool ()
      val ertn_flush = out Bool ()
      val refetch_flush = out Bool ()
      val icacop_flush = out Bool ()
      val csr_wr_en = out Bool ()
      val wr_csr_addr = out Bits (14 bits)
      val wr_csr_data = out Bits (32 bits)
      val va_error = out Bool ()
      val bad_va = out Bits (32 bits)
      val excp_tlbrefill = out Bool ()
      val excp_tlb = out Bool ()
      val excp_tlb_vppn = out Bits (19 bits)
      val idle_flush = out Bool ()
      val wb_llbit_set = out Bool ()
      val wb_llbit = out Bool ()
      val wb_lladdr_set = out Bool ()
      val wb_lladdr = out Bits (28 bits)
      val tlb_inst_stall = out Bool ()
      val tlbsrch_en = out Bool ()
      val tlbsrch_found = out Bool ()
      val tlbsrch_index = out Bits (5 bits)
      val tlbfill_en = out Bool ()
      val tlbwr_en = out Bool ()
      val tlbrd_en = out Bool ()
      val invtlb_en = out Bool ()
      val invtlb_asid = out Bits (10 bits)
      val invtlb_vpn = out Bits (19 bits)
      val invtlb_op = out Bits (5 bits)
      val real_valid = out Bool ()
      val real_valid2 = out Bool ()
      val real_valid3 = out Bool ()
      val real_valid4 = out Bool ()
      val debug_ws_valid = out Bool ()
      val debug_wb_pc = out Bits (32 bits)
      val debug_wb_rf_wen = out Bits (4 bits)
      val debug_wb_rf_wnum = out Bits (5 bits)
      val debug_wb_rf_wdata = out Bits (32 bits)
      val debug_wb_inst = out Bits (32 bits)
      val debug1_wb_pc = out Bits (32 bits)
      val debug1_wb_rf_wen = out Bits (4 bits)
      val debug1_wb_rf_wnum = out Bits (5 bits)
      val debug1_wb_rf_wdata = out Bits (32 bits)
      val debug1_wb_inst = out Bits (32 bits)
      val wb_valid_diff = out Bool ()
      val wb_cnt_inst_diff = out Bool ()
      val wb_timer_64_diff = out Bits (64 bits)
      val wb_mem_index_diff = out Bits (8 bits)
      val wb_inst_ld_en_diff = out Bits (8 bits)
      val wb_ld_paddr_diff = out Bits (32 bits)
      val wb_ld_vaddr_diff = out Bits (32 bits)
      val wb_inst_st_en_diff = out Bits (8 bits)
      val wb_st_paddr_diff = out Bits (32 bits)
      val wb_st_vaddr_diff = out Bits (32 bits)
      val wb_st_data_diff = out Bits (32 bits)
      val wb_csr_rstat_en_diff = out Bool ()
      val wb_csr_data_diff = out Bits (32 bits)
      val excp_pc_diff = out Bits (32 bits)
      val excp_inst_diff = out Bits (32 bits)
    }
  }

  val mem_to_wb_reg = MemToWbReg()
  val wb_valid    = mem_to_wb_reg.io.output.wb_valid
  val wb_payload_ready = Bool()

  val flush_sign = Bool()

  val wb_csr_data = mem_to_wb_reg.io.output.wb_csr_data
  val wb_csr_rstat_en = mem_to_wb_reg.io.output.wb_csr_rstat_en
  val wb_st_data = mem_to_wb_reg.io.output.wb_st_data
  val wb_inst_st_en = mem_to_wb_reg.io.output.wb_inst_st_en
  val wb_ld_vaddr = mem_to_wb_reg.io.output.wb_ld_vaddr
  val wb_ld_paddr = mem_to_wb_reg.io.output.wb_ld_paddr
  val wb_inst_ld_en = mem_to_wb_reg.io.output.wb_inst_ld_en
  val wb_cnt_inst = mem_to_wb_reg.io.output.wb_cnt_inst
  val wb_timer_64 = mem_to_wb_reg.io.output.wb_timer_64
  val wb_inst = mem_to_wb_reg.io.output.wb_inst
  val wb_data_uc = mem_to_wb_reg.io.output.wb_data_uc
  val wb_paddr = mem_to_wb_reg.io.output.wb_paddr
  val wb_idle = mem_to_wb_reg.io.output.wb_idle
  val wb_access_mem = mem_to_wb_reg.io.output.wb_access_mem
  val wb_icacop_op_en = mem_to_wb_reg.io.output.wb_icacop_op_en
  val wb_invtlb_vpn = mem_to_wb_reg.io.output.wb_invtlb_vpn
  val wb_invtlb_asid = mem_to_wb_reg.io.output.wb_invtlb_asid
  val wb_invtlb = mem_to_wb_reg.io.output.wb_invtlb
  val wb_tlbrd = mem_to_wb_reg.io.output.wb_tlbrd
  val wb_refetch = mem_to_wb_reg.io.output.wb_refetch
  val wb_tlbfill = mem_to_wb_reg.io.output.wb_tlbfill
  val wb_tlbwr = mem_to_wb_reg.io.output.wb_tlbwr
  val wb_tlbsrch_index = mem_to_wb_reg.io.output.wb_tlbsrch_index
  val wb_tlbsrch_found = mem_to_wb_reg.io.output.wb_tlbsrch_found
  val wb_tlbsrch = mem_to_wb_reg.io.output.wb_tlbsrch
  val wb_error_va = mem_to_wb_reg.io.output.wb_error_va
  val wb_sc_w = mem_to_wb_reg.io.output.wb_sc_w
  val wb_ll_w = mem_to_wb_reg.io.output.wb_ll_w
  val wb_excp_num = mem_to_wb_reg.io.output.wb_excp_num
  val wb_csr_we = mem_to_wb_reg.io.output.wb_csr_we
  val wb_csr_idx = mem_to_wb_reg.io.output.wb_csr_idx
  val wb_csr_result = mem_to_wb_reg.io.output.wb_csr_result
  val wb_ertn = mem_to_wb_reg.io.output.wb_ertn
  val wb_excp = mem_to_wb_reg.io.output.wb_excp
  val wb_gr_we = mem_to_wb_reg.io.output.wb_gr_we
  val wb_dest = mem_to_wb_reg.io.output.wb_dest
  val wb_final_result = mem_to_wb_reg.io.output.wb_final_result
  val wb_pc = mem_to_wb_reg.io.output.wb_pc
  val wb_slot1_valid = mem_to_wb_reg.io.output.wb_slot1_valid
  val wb_slot1_gr_we = mem_to_wb_reg.io.output.wb_slot1_gr_we
  val wb_slot1_dest = mem_to_wb_reg.io.output.wb_slot1_dest
  val wb_slot1_result = mem_to_wb_reg.io.output.wb_slot1_result
  val wb_slot1_inst = mem_to_wb_reg.io.output.wb_slot1_inst
  val wb_slot1_pc = mem_to_wb_reg.io.output.wb_slot1_pc
  val wb_slot1_excp = mem_to_wb_reg.io.output.wb_slot1_excp
  val wb_slot1_excp_num = mem_to_wb_reg.io.output.wb_slot1_excp_num
  val wb_slot1_error_va = mem_to_wb_reg.io.output.wb_slot1_error_va
  val wb_slot1_access_mem = mem_to_wb_reg.io.output.wb_slot1_access_mem
  val wb_slot1_inst_ld_en = mem_to_wb_reg.io.output.wb_slot1_inst_ld_en
  val wb_slot1_inst_st_en = mem_to_wb_reg.io.output.wb_slot1_inst_st_en
  val wb_slot1_st_data = mem_to_wb_reg.io.output.wb_slot1_st_data
  val wb_slot1_ld_vaddr = mem_to_wb_reg.io.output.wb_slot1_ld_vaddr
  val wb_slot1_ld_paddr = mem_to_wb_reg.io.output.wb_slot1_ld_paddr
  val wbPacket = mem_to_wb_reg.io.output.packet

  io.output.invtlb_vpn    := wb_invtlb_vpn
  io.output.invtlb_asid   := wb_invtlb_asid
  io.output.tlbsrch_index := wb_tlbsrch_index
  io.output.tlbsrch_found := wb_tlbsrch_found

  io.output.wb_to_id_valid := wb_valid

  flush_sign := io.output.excp_flush || io.output.ertn_flush || io.output.refetch_flush || io.output.icacop_flush || io.output.idle_flush

  val rf_we    = Bool()
  val rf_waddr = Bits(5 bits)
  val rf_wdata = Bits(32 bits)
  io.output.wb_to_rf_bus := rf_we.asBits ## // 37:37
    rf_waddr ##                      // 36:32
    rf_wdata                         // 31:0
  val rf2_we    = Bool()
  val rf2_waddr = Bits(5 bits)
  val rf2_wdata = Bits(32 bits)
  io.output.wb_to_rf_bus2 := rf2_we.asBits ## rf2_waddr ## rf2_wdata
  val rf3_we = Bool()
  val rf3_waddr = Bits(5 bits)
  val rf3_wdata = Bits(32 bits)
  io.output.wb_to_rf_bus3 := rf3_we.asBits ## rf3_waddr ## rf3_wdata
  val rf4_we = Bool()
  val rf4_waddr = Bits(5 bits)
  val rf4_wdata = Bits(32 bits)
  io.output.wb_to_rf_bus4 := rf4_we.asBits ## rf4_waddr ## rf4_wdata

  wb_payload_ready := ~io.input.debug_break_point
  io.output.mem_to_wb_ready := !wb_valid || wb_payload_ready
  io.output.packet := mem_to_wb_reg.io.output.packet
  val wb_commit = wb_valid && wb_payload_ready

  mem_to_wb_reg.io.input.flush          := flush_sign
  mem_to_wb_reg.io.input.packet         := io.input.wb_packet
  mem_to_wb_reg.io.input.input_ready    := io.output.mem_to_wb_ready
  mem_to_wb_reg.io.input.input_valid    := io.input.mem_to_wb_valid
  mem_to_wb_reg.io.input.wb_csr_data := io.input.wb_csr_data
  mem_to_wb_reg.io.input.wb_csr_rstat_en := io.input.wb_csr_rstat_en
  mem_to_wb_reg.io.input.wb_st_data := io.input.wb_st_data
  mem_to_wb_reg.io.input.wb_inst_st_en := io.input.wb_inst_st_en
  mem_to_wb_reg.io.input.wb_ld_vaddr := io.input.wb_ld_vaddr
  mem_to_wb_reg.io.input.wb_ld_paddr := io.input.wb_ld_paddr
  mem_to_wb_reg.io.input.wb_inst_ld_en := io.input.wb_inst_ld_en
  mem_to_wb_reg.io.input.wb_cnt_inst := io.input.wb_cnt_inst
  mem_to_wb_reg.io.input.wb_timer_64 := io.input.wb_timer_64
  mem_to_wb_reg.io.input.wb_inst := io.input.wb_inst
  mem_to_wb_reg.io.input.wb_data_uc := io.input.wb_data_uc
  mem_to_wb_reg.io.input.wb_paddr := io.input.wb_paddr
  mem_to_wb_reg.io.input.wb_idle := io.input.wb_idle
  mem_to_wb_reg.io.input.wb_access_mem := io.input.wb_access_mem
  mem_to_wb_reg.io.input.wb_icacop_op_en := io.input.wb_icacop_op_en
  mem_to_wb_reg.io.input.wb_invtlb_vpn := io.input.wb_invtlb_vpn
  mem_to_wb_reg.io.input.wb_invtlb_asid := io.input.wb_invtlb_asid
  mem_to_wb_reg.io.input.wb_invtlb := io.input.wb_invtlb
  mem_to_wb_reg.io.input.wb_tlbrd := io.input.wb_tlbrd
  mem_to_wb_reg.io.input.wb_refetch := io.input.wb_refetch
  mem_to_wb_reg.io.input.wb_tlbfill := io.input.wb_tlbfill
  mem_to_wb_reg.io.input.wb_tlbwr := io.input.wb_tlbwr
  mem_to_wb_reg.io.input.wb_tlbsrch_index := io.input.wb_tlbsrch_index
  mem_to_wb_reg.io.input.wb_tlbsrch_found := io.input.wb_tlbsrch_found
  mem_to_wb_reg.io.input.wb_tlbsrch := io.input.wb_tlbsrch
  mem_to_wb_reg.io.input.wb_error_va := io.input.wb_error_va
  mem_to_wb_reg.io.input.wb_sc_w := io.input.wb_sc_w
  mem_to_wb_reg.io.input.wb_ll_w := io.input.wb_ll_w
  mem_to_wb_reg.io.input.wb_excp_num := io.input.wb_excp_num
  mem_to_wb_reg.io.input.wb_csr_we := io.input.wb_csr_we
  mem_to_wb_reg.io.input.wb_csr_idx := io.input.wb_csr_idx
  mem_to_wb_reg.io.input.wb_csr_result := io.input.wb_csr_result
  mem_to_wb_reg.io.input.wb_ertn := io.input.wb_ertn
  mem_to_wb_reg.io.input.wb_excp := io.input.wb_excp
  mem_to_wb_reg.io.input.wb_gr_we := io.input.wb_gr_we
  mem_to_wb_reg.io.input.wb_dest := io.input.wb_dest
  mem_to_wb_reg.io.input.wb_final_result := io.input.wb_final_result
  mem_to_wb_reg.io.input.wb_pc := io.input.wb_pc
  mem_to_wb_reg.io.input.wb_slot1_valid := io.input.wb_slot1_valid
  mem_to_wb_reg.io.input.wb_slot1_gr_we := io.input.wb_slot1_gr_we
  mem_to_wb_reg.io.input.wb_slot1_dest := io.input.wb_slot1_dest
  mem_to_wb_reg.io.input.wb_slot1_result := io.input.wb_slot1_result
  mem_to_wb_reg.io.input.wb_slot1_inst := io.input.wb_slot1_inst
  mem_to_wb_reg.io.input.wb_slot1_pc := io.input.wb_slot1_pc
  mem_to_wb_reg.io.input.wb_slot1_excp := io.input.wb_slot1_excp
  mem_to_wb_reg.io.input.wb_slot1_excp_num := io.input.wb_slot1_excp_num
  mem_to_wb_reg.io.input.wb_slot1_error_va := io.input.wb_slot1_error_va
  mem_to_wb_reg.io.input.wb_slot1_access_mem := io.input.wb_slot1_access_mem
  mem_to_wb_reg.io.input.wb_slot1_inst_ld_en := io.input.wb_slot1_inst_ld_en
  mem_to_wb_reg.io.input.wb_slot1_inst_st_en := io.input.wb_slot1_inst_st_en
  mem_to_wb_reg.io.input.wb_slot1_st_data := io.input.wb_slot1_st_data
  mem_to_wb_reg.io.input.wb_slot1_ld_vaddr := io.input.wb_slot1_ld_vaddr
  mem_to_wb_reg.io.input.wb_slot1_ld_paddr := io.input.wb_slot1_ld_paddr

  io.output.real_valid := wb_commit && !wb_excp
  io.output.real_valid2 := wb_commit && wb_slot1_valid && !wb_excp && !wb_slot1_excp
  val packetLane2Excp = wbPacket.validMask(2) && wbPacket.lanes(2).exception
  val packetLane3Excp = wbPacket.validMask(3) && wbPacket.lanes(3).exception
  io.output.real_valid3 := wb_commit && wbPacket.validMask(2) && !wb_excp &&
    !wb_slot1_excp && !packetLane2Excp
  io.output.real_valid4 := wb_commit && wbPacket.validMask(3) && !wb_excp &&
    !wb_slot1_excp && !packetLane2Excp && !packetLane3Excp
  rf_we    := wb_gr_we && io.output.real_valid
  rf_waddr := wb_dest
  rf_wdata := wb_final_result
  rf2_we    := wb_slot1_gr_we && io.output.real_valid2
  rf2_waddr := wb_slot1_dest
  rf2_wdata := wb_slot1_result
  rf3_we := wbPacket.lanes(2).grWe && io.output.real_valid3
  rf3_waddr := wbPacket.lanes(2).dest
  rf3_wdata := wbPacket.lanes(2).result
  rf4_we := wbPacket.lanes(3).grWe && io.output.real_valid4
  rf4_waddr := wbPacket.lanes(3).dest
  rf4_wdata := wbPacket.lanes(3).result

  val lane1_exception_selected = wb_valid && !wb_excp && wb_slot1_valid && wb_slot1_excp
  val lane2_exception_selected = wb_valid && !wb_excp && !lane1_exception_selected && packetLane2Excp
  val lane3_exception_selected = wb_valid && !wb_excp && !lane1_exception_selected &&
    !packetLane2Excp && packetLane3Excp
  val effective_excp_num = Mux(lane1_exception_selected, wb_slot1_excp_num,
    Mux(lane2_exception_selected, wbPacket.lanes(2).exceptionNum,
      Mux(lane3_exception_selected, wbPacket.lanes(3).exceptionNum, wb_excp_num)))
  val effective_excp_pc = Mux(lane1_exception_selected, wb_slot1_pc,
    Mux(lane2_exception_selected, wbPacket.lanes(2).pc,
      Mux(lane3_exception_selected, wbPacket.lanes(3).pc, wb_pc)))
  val effective_error_va = Mux(lane1_exception_selected, wb_slot1_error_va,
    Mux(lane2_exception_selected, wbPacket.lanes(2).memAddr,
      Mux(lane3_exception_selected, wbPacket.lanes(3).memAddr, wb_error_va)))

  io.output.excp_flush    := wb_commit && (wb_excp || lane1_exception_selected ||
    lane2_exception_selected || lane3_exception_selected)
  io.output.ertn_flush    := wb_ertn & io.output.real_valid
  io.output.refetch_flush := (wb_csr_we || ((wb_ll_w || wb_sc_w) && !wb_excp) || wb_refetch) && wb_commit
  io.output.csr_era       := effective_excp_pc
  io.output.csr_wr_en     := wb_csr_we && io.output.real_valid
  io.output.wr_csr_addr   := wb_csr_idx
  io.output.wr_csr_data   := wb_csr_result

  io.output.icacop_flush := wb_icacop_op_en && wb_commit

  io.output.idle_flush := wb_idle && io.output.real_valid

  io.output.tlb_inst_stall := (wb_tlbsrch || wb_tlbrd) && wb_valid

  // tlb ins
  io.output.tlbsrch_en := wb_tlbsrch && io.output.real_valid
  io.output.tlbwr_en   := wb_tlbwr && io.output.real_valid
  io.output.tlbfill_en := wb_tlbfill && io.output.real_valid
  io.output.tlbrd_en   := wb_tlbrd && io.output.real_valid
  io.output.invtlb_en  := wb_invtlb && io.output.real_valid

  // llbit
  io.output.wb_llbit_set  := (wb_ll_w | wb_sc_w) & io.output.real_valid
  io.output.wb_llbit      := ((wb_ll_w && !wb_data_uc) & True) | (wb_sc_w & False)
  io.output.wb_lladdr_set := wb_ll_w && !wb_data_uc && io.output.real_valid
  io.output.wb_lladdr     := wb_paddr(31 downto 4)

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
  val excp_pack_by_cause = Vec.fill(16)(Bits(69 bits))
  excp_pack_by_cause(0) := B(CpuDefs.ECODE_INT, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(1) := B(CpuDefs.ECODE_ADEF, 6 bits) ## wb_commit ## effective_excp_pc ## B(CpuDefs.ESUBCODE_ADEF, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(2) := B(CpuDefs.ECODE_TLBR, 6 bits) ## wb_commit ## effective_excp_pc ## B(0, 9 bits) ## wb_commit ## wb_commit ## effective_excp_pc(31 downto 13)
  excp_pack_by_cause(3) := B(CpuDefs.ECODE_PIF, 6 bits) ## wb_commit ## effective_excp_pc ## B(0, 9 bits) ## False ## wb_commit ## effective_excp_pc(31 downto 13)
  excp_pack_by_cause(4) := B(CpuDefs.ECODE_PPI, 6 bits) ## wb_commit ## effective_excp_pc ## B(0, 9 bits) ## False ## wb_commit ## effective_excp_pc(31 downto 13)
  excp_pack_by_cause(5) := B(CpuDefs.ECODE_SYS, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(6) := B(CpuDefs.ECODE_BRK, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(7) := B(CpuDefs.ECODE_INE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(8) := B(CpuDefs.ECODE_IPE, 6 bits) ## False ## B(0, 32 bits) ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(9) := B(CpuDefs.ECODE_ALE, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## False ## False ## B(0, 19 bits)
  excp_pack_by_cause(10) := B(0, 69 bits)
  excp_pack_by_cause(11) := B(CpuDefs.ECODE_TLBR, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## wb_commit ## wb_commit ## effective_error_va(31 downto 13)
  excp_pack_by_cause(12) := B(CpuDefs.ECODE_PME, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## False ## wb_commit ## effective_error_va(31 downto 13)
  excp_pack_by_cause(13) := B(CpuDefs.ECODE_PPI, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## False ## wb_commit ## effective_error_va(31 downto 13)
  excp_pack_by_cause(14) := B(CpuDefs.ECODE_PIS, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## False ## wb_commit ## effective_error_va(31 downto 13)
  excp_pack_by_cause(15) := B(CpuDefs.ECODE_PIL, 6 bits) ## wb_commit ## effective_error_va ## B(0, 9 bits) ## False ## wb_commit ## effective_error_va(31 downto 13)

  val excp_pack_terms = Vec.fill(16)(Bits(69 bits))
  val excp_pack_l1 = Vec.fill(8)(Bits(69 bits))
  val excp_pack_l2 = Vec.fill(4)(Bits(69 bits))
  val excp_pack_l3 = Vec.fill(2)(Bits(69 bits))
  for (i <- 0 until 16) excp_pack_terms(i) := Mux(effective_excp_num(i), excp_pack_by_cause(i), B(0, 69 bits))
  for (i <- 0 until 8) excp_pack_l1(i) := excp_pack_terms(2 * i) | excp_pack_terms(2 * i + 1)
  for (i <- 0 until 4) excp_pack_l2(i) := excp_pack_l1(2 * i) | excp_pack_l1(2 * i + 1)
  for (i <- 0 until 2) excp_pack_l3(i) := excp_pack_l2(2 * i) | excp_pack_l2(2 * i + 1)
  val excp_pack = excp_pack_l3(0) | excp_pack_l3(1)

  io.output.csr_ecode      := excp_pack(68 downto 63)
  io.output.va_error       := excp_pack(62)
  io.output.bad_va         := excp_pack(61 downto 30)
  io.output.csr_esubcode   := excp_pack(29 downto 21)
  io.output.excp_tlbrefill := excp_pack(20)
  io.output.excp_tlb       := excp_pack(19)
  io.output.excp_tlb_vppn  := excp_pack(18 downto 0)

  // invtlb ins
  io.output.invtlb_op := wb_dest

  // debug info generate
  io.output.debug_wb_pc       := wb_pc
  io.output.debug_wb_rf_wen   := Mux(rf_we, B"4'b1111", B"4'b0000")
  io.output.debug_wb_rf_wnum  := rf_waddr
  io.output.debug_wb_rf_wdata := rf_wdata
  io.output.debug_wb_inst     := wb_inst
  io.output.debug_ws_valid    := wb_commit
  io.output.debug1_wb_pc       := wb_slot1_pc
  io.output.debug1_wb_rf_wen   := Mux(rf2_we, B"4'b1111", B"4'b0000")
  io.output.debug1_wb_rf_wnum  := rf2_waddr
  io.output.debug1_wb_rf_wdata := rf2_wdata
  io.output.debug1_wb_inst     := wb_slot1_inst

  io.output.wb_valid_diff        := io.output.real_valid
  io.output.wb_cnt_inst_diff     := wb_cnt_inst
  io.output.wb_timer_64_diff     := wb_timer_64
  val diff_group_b_lane = wbPacket.lanes(wbPacket.memLane.asUInt)
  val diff_group_b_real_valid = Mux(wbPacket.memLane === B(2, 2 bits),
    io.output.real_valid3, io.output.real_valid4)
  val diff_group_b_mem = wb_access_mem && wbPacket.memValid && wbPacket.memLane(1) &&
    diff_group_b_real_valid
  val diff_slot1_mem = io.output.real_valid2 && wb_slot1_access_mem
  val diff_slot0_mem = io.output.real_valid && wb_access_mem
  io.output.wb_mem_index_diff    := Mux(diff_group_b_mem,
    B(0, 6 bits) ## wbPacket.memLane,
    Mux(diff_slot1_mem, B(1, 8 bits), B(0, 8 bits)))
  io.output.wb_inst_ld_en_diff   := Mux(diff_group_b_mem, diff_group_b_lane.instLdEn,
    Mux(diff_slot1_mem, wb_slot1_inst_ld_en,
      Mux(diff_slot0_mem, wb_inst_ld_en, B(0, 8 bits))))
  io.output.wb_ld_paddr_diff     := Mux(diff_group_b_mem, wb_ld_paddr,
    Mux(diff_slot1_mem, wb_slot1_ld_paddr,
      Mux(diff_slot0_mem, wb_ld_paddr, B(0, 32 bits))))
  io.output.wb_ld_vaddr_diff     := Mux(diff_group_b_mem, diff_group_b_lane.memAddr,
    Mux(diff_slot1_mem, wb_slot1_ld_vaddr,
      Mux(diff_slot0_mem, wb_ld_vaddr, B(0, 32 bits))))
  io.output.wb_inst_st_en_diff   := Mux(diff_group_b_mem, diff_group_b_lane.instStEn,
    Mux(diff_slot1_mem, wb_slot1_inst_st_en,
      Mux(diff_slot0_mem, wb_inst_st_en, B(0, 8 bits))))
  io.output.wb_st_paddr_diff     := Mux(diff_group_b_mem, wb_ld_paddr,
    Mux(diff_slot1_mem, wb_slot1_ld_paddr,
      Mux(diff_slot0_mem, wb_ld_paddr, B(0, 32 bits))))
  io.output.wb_st_vaddr_diff     := Mux(diff_group_b_mem, diff_group_b_lane.memAddr,
    Mux(diff_slot1_mem, wb_slot1_ld_vaddr,
      Mux(diff_slot0_mem, wb_ld_vaddr, B(0, 32 bits))))
  io.output.wb_st_data_diff      := Mux(diff_group_b_mem, wb_st_data,
    Mux(diff_slot1_mem, wb_slot1_st_data,
      Mux(diff_slot0_mem, wb_st_data, B(0, 32 bits))))
  io.output.wb_csr_rstat_en_diff := wb_csr_rstat_en
  io.output.wb_csr_data_diff     := wb_csr_data
  io.output.excp_pc_diff          := effective_excp_pc
  io.output.excp_inst_diff        := Mux(lane1_exception_selected, wb_slot1_inst,
    Mux(lane2_exception_selected, wbPacket.lanes(2).inst,
      Mux(lane3_exception_selected, wbPacket.lanes(3).inst, wb_inst)))
}
