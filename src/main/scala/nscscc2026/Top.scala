package nscscc2026

import spinal.core._

case class Top() extends Component {
  setDefinitionName("core_top")
  noIoPrefix()

  val io = new Bundle {
    val aclk = in Bool()
    val aresetn = in Bool()
    val intrpt = in Bits(8 bits)
    val arready = in Bool()
    val rid = in Bits(4 bits)
    val rdata = in Bits(32 bits)
    val rresp = in Bits(2 bits)
    val rlast = in Bool()
    val rvalid = in Bool()
    val awready = in Bool()
    val wready = in Bool()
    val bid = in Bits(4 bits)
    val bresp = in Bits(2 bits)
    val bvalid = in Bool()
    val break_point = in Bool()
    val infor_flag = in Bool()
    val reg_num = in Bits(5 bits)

    val arid = out Bits(4 bits)
    val araddr = out Bits(32 bits)
    val arlen = out Bits(8 bits)
    val arsize = out Bits(3 bits)
    val arburst = out Bits(2 bits)
    val arlock = out Bits(2 bits)
    val arcache = out Bits(4 bits)
    val arprot = out Bits(3 bits)
    val arvalid = out Bool()
    val rready = out Bool()
    val awid = out Bits(4 bits)
    val awaddr = out Bits(32 bits)
    val awlen = out Bits(8 bits)
    val awsize = out Bits(3 bits)
    val awburst = out Bits(2 bits)
    val awlock = out Bits(2 bits)
    val awcache = out Bits(4 bits)
    val awprot = out Bits(3 bits)
    val awvalid = out Bool()
    val wid = out Bits(4 bits)
    val wdata = out Bits(32 bits)
    val wstrb = out Bits(4 bits)
    val wlast = out Bool()
    val wvalid = out Bool()
    val bready = out Bool()
    val ws_valid = out Bool()
    val rf_rdata = out Bits(32 bits)
    val debug0_wb_pc = out Bits(32 bits)
    val debug0_wb_rf_wen = out Bits(4 bits)
    val debug0_wb_rf_wnum = out Bits(5 bits)
    val debug0_wb_rf_wdata = out Bits(32 bits)
    val debug0_wb_inst = out Bits(32 bits)
    val debug1_wb_pc = out Bits(32 bits)
    val debug1_wb_rf_wen = out Bits(4 bits)
    val debug1_wb_rf_wnum = out Bits(5 bits)
    val debug1_wb_rf_wdata = out Bits(32 bits)
    val debug1_wb_inst = out Bits(32 bits)

    def input: this.type = this
    def output: this.type = this
    def wb_valid: Bool = ws_valid
  }

  // mycpu_top.v: reg reset; always @(posedge aclk) reset <= ~aresetn;
  val rawCd = ClockDomain(
  clock = io.input.aclk,
  config = ClockDomainConfig(clockEdge = RISING, resetKind = BOOT)
  )
  val resetGen = new ClockingArea(rawCd) {
    val reset = RegNext(!io.input.aresetn)
  }
  val cpuCd = ClockDomain(
  clock = io.input.aclk,
  reset = resetGen.reset,
  config = ClockDomainConfig(
  clockEdge = RISING,
  resetKind = SYNC,
  resetActiveLevel = HIGH
  )
  )

  val core = new ClockingArea(cpuCd) {
    val if_stage     = PipelinedIfStage()
    val id_stage     = IdStage()
    val exe_stage    = ExeStage()
    val mem_stage    = MemStage()
    val wb_stage     = WbStage()
    val u_csr        = Csr(CpuDefs.TLBNUM)
    val axi_bridge   = AxiBridge()
    val addr_trans   = new MMU(CpuDefs.TLBNUM)
    val icache       = ICache()
    val dcache       = DCache()
    val dcache_l0_request_queue = DCacheL0RequestQueue()
    val dcache_request_queue = DCacheRequestQueue()
    val dcache_response_tag_queue = DCacheResponseTagQueue()
    val dataTranslationValid = Reg(Bool()) init False
    val dataTranslationLane = Reg(Bits(2 bits)) init 0
    val dataTranslationPacketId = Reg(Bits(2 bits)) init 0
    val dataTranslationVaddr = Reg(Bits(32 bits)) init 0
    val dataTranslationOp = Reg(Bool()) init False
    val dataTranslationDcacop = Reg(Bool()) init False
    val dataTranslationCacopMode = Reg(Bits(2 bits)) init 0
    val dataTranslationPreld = Reg(Bool()) init False
    val btb          = Btb()

    val dcacheSystemEmpty = dcache.io.output.dcache_empty &&
      dcache_l0_request_queue.io.output.empty && dcache_request_queue.io.output.empty &&
      !dcache_response_tag_queue.io.output.valid

    // EXE/MEM is a valid-ready channel with an atomic Cache side request.
    // MEM uses capacity to drain its current payload independently, then
    // combines that capacity with EXE's Cache resource readiness to decide
    // whether a replacement payload can be accepted.
    val exeToMemHandshake = new Area {
      val capacityReady = mem_stage.io.output.exe_to_mem_capacity_ready
      mem_stage.io.input.exe_to_mem_resource_ready := exe_stage.io.output.exe_to_mem_resource_ready
      exe_stage.io.input.exe_to_mem_capacity_ready := capacityReady
      exe_stage.io.input.exe_to_mem_ready := mem_stage.io.output.exe_to_mem_ready
    }

    // ------------------------------------------------------------------ IF
    val ifConnect = new Area {
      if_stage.io.input.if_to_id_ready  := id_stage.io.output.if_to_id_ready
      if_stage.io.input.br_bus          := exe_stage.io.output.br_bus
      if_stage.io.input.excp_flush      := wb_stage.io.output.excp_flush
      if_stage.io.input.ertn_flush      := wb_stage.io.output.ertn_flush
      if_stage.io.input.refetch_flush   := wb_stage.io.output.refetch_flush
      if_stage.io.input.icacop_flush    := wb_stage.io.output.icacop_flush
      if_stage.io.input.wb_pc           := wb_stage.io.output.csr_era
      if_stage.io.input.csr_eentry      := u_csr.io.output.eentry_out
      if_stage.io.input.csr_era         := u_csr.io.output.era_out
      if_stage.io.input.excp_tlbrefill  := wb_stage.io.output.excp_tlbrefill
      if_stage.io.input.csr_tlbrentry   := u_csr.io.output.tlbrentry_out
      if_stage.io.input.has_int         := u_csr.io.output.has_int
      if_stage.io.input.idle_flush      := wb_stage.io.output.idle_flush
      if_stage.io.input.inst_addr_ok    := icache.io.output.addr_ok
      if_stage.io.input.inst_data_ok    := icache.io.output.data_ok
      if_stage.io.input.inst_rdata      := icache.io.output.rdata
      if_stage.io.input.inst_rdata_next := icache.io.output.rdata_next
      if_stage.io.input.inst_rdata_next_valid := icache.io.output.rdata_next_valid
      if_stage.io.input.inst_rdata_next2 := icache.io.output.rdata_next2
      if_stage.io.input.inst_rdata_next2_valid := icache.io.output.rdata_next2_valid
      if_stage.io.input.inst_rdata_next3 := icache.io.output.rdata_next3
      if_stage.io.input.inst_rdata_next3_valid := icache.io.output.rdata_next3_valid
      if_stage.io.input.csr_pg          := u_csr.io.output.pg_out
      if_stage.io.input.csr_da          := u_csr.io.output.da_out
      if_stage.io.input.csr_dmw0        := u_csr.io.output.dmw0_out
      if_stage.io.input.csr_dmw1        := u_csr.io.output.dmw1_out
      if_stage.io.input.csr_plv         := u_csr.io.output.plv_out
      if_stage.io.input.csr_datf        := u_csr.io.output.datf_out
      if_stage.io.input.disable_cache   := u_csr.io.output.disable_cache_out
      if_stage.io.input.btb_ret_pc      := btb.io.output.ret_pc
      if_stage.io.input.btb_taken       := btb.io.output.taken
      if_stage.io.input.btb_en          := btb.io.output.ret_en
      if_stage.io.input.btb_index       := btb.io.output.ret_index
      if_stage.io.input.btb1_ret_pc     := btb.io.output.ret1_pc
      if_stage.io.input.btb1_taken      := btb.io.output.taken1
      if_stage.io.input.btb1_en         := btb.io.output.ret1_en
      if_stage.io.input.btb1_index      := btb.io.output.ret1_index
      if_stage.io.input.btb2_ret_pc     := btb.io.output.ret2_pc
      if_stage.io.input.btb2_taken      := btb.io.output.taken2
      if_stage.io.input.btb2_en         := btb.io.output.ret2_en
      if_stage.io.input.btb2_index      := btb.io.output.ret2_index
      if_stage.io.input.btb3_ret_pc     := btb.io.output.ret3_pc
      if_stage.io.input.btb3_taken      := btb.io.output.taken3
      if_stage.io.input.btb3_en         := btb.io.output.ret3_en
      if_stage.io.input.btb3_index      := btb.io.output.ret3_index
      if_stage.io.input.inst_tlb_valid  := addr_trans.io.output.inst_tlb_valid
      if_stage.io.input.inst_tlb_found  := addr_trans.io.output.inst_tlb_found
      if_stage.io.input.inst_tlb_v      := addr_trans.io.output.inst_tlb_v
      if_stage.io.input.inst_tlb_mat    := addr_trans.io.output.inst_tlb_mat
      if_stage.io.input.inst_tlb_plv    := addr_trans.io.output.inst_tlb_plv

    }

    // ------------------------------------------------------------------ ID
    val idConnect = new Area {
      id_stage.io.input.id_to_exe_ready       := exe_stage.io.output.id_to_exe_ready
      id_stage.io.input.br_flush             := exe_stage.io.output.br_bus(32)
      id_stage.io.input.if_to_id_valid       := if_stage.io.output.if_to_id_valid
      id_stage.io.input.id_slot1_valid := if_stage.io.output.id_slot1_valid
      id_stage.io.input.id_slot2_valid := if_stage.io.output.id_slot2_valid
      id_stage.io.input.id_slot3_valid := if_stage.io.output.id_slot3_valid
      id_stage.io.input.id_btb_target := if_stage.io.output.id_btb_target
      id_stage.io.input.id_btb_index := if_stage.io.output.id_btb_index
      id_stage.io.input.id_btb_taken := if_stage.io.output.id_btb_taken
      id_stage.io.input.id_btb_en := if_stage.io.output.id_btb_en
      id_stage.io.input.id_excp := if_stage.io.output.id_excp
      id_stage.io.input.id_excp_num := if_stage.io.output.id_excp_num
      id_stage.io.input.id_inst := if_stage.io.output.id_inst
      id_stage.io.input.id_pc := if_stage.io.output.id_pc
      id_stage.io.input.id1_btb_target := if_stage.io.output.id1_btb_target
      id_stage.io.input.id1_btb_index := if_stage.io.output.id1_btb_index
      id_stage.io.input.id1_btb_taken := if_stage.io.output.id1_btb_taken
      id_stage.io.input.id1_btb_en := if_stage.io.output.id1_btb_en
      id_stage.io.input.id1_excp := if_stage.io.output.id1_excp
      id_stage.io.input.id1_inst := if_stage.io.output.id1_inst
      id_stage.io.input.id1_pc := if_stage.io.output.id1_pc
      id_stage.io.input.id2_inst := if_stage.io.output.id2_inst
      id_stage.io.input.id2_pc := if_stage.io.output.id2_pc
      id_stage.io.input.id2_btb_target := if_stage.io.output.id2_btb_target
      id_stage.io.input.id2_btb_index := if_stage.io.output.id2_btb_index
      id_stage.io.input.id2_btb_taken := if_stage.io.output.id2_btb_taken
      id_stage.io.input.id2_btb_en := if_stage.io.output.id2_btb_en
      id_stage.io.input.id3_inst := if_stage.io.output.id3_inst
      id_stage.io.input.id3_pc := if_stage.io.output.id3_pc
      id_stage.io.input.id3_btb_target := if_stage.io.output.id3_btb_target
      id_stage.io.input.id3_btb_index := if_stage.io.output.id3_btb_index
      id_stage.io.input.id3_btb_taken := if_stage.io.output.id3_btb_taken
      id_stage.io.input.id3_btb_en := if_stage.io.output.id3_btb_en
      id_stage.io.input.exe_to_id_forward_bus := exe_stage.io.output.exe_to_id_forward_bus
      id_stage.io.input.mem_to_id_forward_bus := mem_stage.io.output.mem_to_id_forward_bus
      id_stage.io.input.exe_slot1_to_id_forward_bus := exe_stage.io.output.exe_slot1_to_id_forward_bus
      id_stage.io.input.id_to_exe_pending_writes := exe_stage.io.output.id_to_exe_pending_writes
      id_stage.io.input.mem_slot1_to_id_forward_bus := mem_stage.io.output.mem_slot1_to_id_forward_bus
      id_stage.io.input.mem2_to_id_forward_bus := mem_stage.io.output.mem2_to_id_forward_bus
      id_stage.io.input.mem2_slot1_to_id_forward_bus := mem_stage.io.output.mem2_slot1_to_id_forward_bus
      id_stage.io.input.exe_slot2_to_id_forward_bus := exe_stage.io.output.exe_slot2_to_id_forward_bus
      id_stage.io.input.exe_group_b2_to_id_forward_bus := exe_stage.io.output.exe_group_b2_to_id_forward_bus
      id_stage.io.input.exe_group_b3_to_id_forward_bus := exe_stage.io.output.exe_group_b3_to_id_forward_bus
      id_stage.io.input.mem_group_b2_to_id_forward_bus := mem_stage.io.output.mem_group_b2_to_id_forward_bus
      id_stage.io.input.mem_group_b3_to_id_forward_bus := mem_stage.io.output.mem_group_b3_to_id_forward_bus
      id_stage.io.input.mem2_group_b2_to_id_forward_bus := mem_stage.io.output.mem2_group_b2_to_id_forward_bus
      id_stage.io.input.mem2_group_b3_to_id_forward_bus := mem_stage.io.output.mem2_group_b3_to_id_forward_bus
      id_stage.io.input.exe_slot2_to_rf_bus         := exe_stage.io.output.exe_slot2_to_rf_bus
      id_stage.io.input.exe_slot2_busy              := exe_stage.io.output.exe_slot2_busy
      id_stage.io.input.excp_flush           := wb_stage.io.output.excp_flush
      id_stage.io.input.ertn_flush           := wb_stage.io.output.ertn_flush
      id_stage.io.input.refetch_flush        := wb_stage.io.output.refetch_flush
      id_stage.io.input.icacop_flush         := wb_stage.io.output.icacop_flush
      id_stage.io.input.idle_flush           := wb_stage.io.output.idle_flush
      id_stage.io.input.exe_tlb_inst_stall    := exe_stage.io.output.tlb_inst_stall
      id_stage.io.input.mem_tlb_inst_stall    := mem_stage.io.output.tlb_inst_stall
      id_stage.io.input.wb_tlb_inst_stall    := wb_stage.io.output.tlb_inst_stall
      id_stage.io.input.has_int              := u_csr.io.output.has_int
      id_stage.io.input.rd_csr_data          := u_csr.io.output.rd_data
      id_stage.io.input.cpucfg_data          := u_csr.io.output.cpucfg_data
      id_stage.io.input.csr_plv              := u_csr.io.output.plv_out
      id_stage.io.input.timer_64             := u_csr.io.output.timer_64_out
      id_stage.io.input.csr_tid              := u_csr.io.output.tid_out
      id_stage.io.input.id_llbit             := u_csr.io.output.llbit_out
      id_stage.io.input.exe_to_id_valid       := exe_stage.io.output.exe_to_id_valid
      id_stage.io.input.mem_to_id_valid       := mem_stage.io.output.mem_to_id_valid
      id_stage.io.input.wb_to_id_valid       := wb_stage.io.output.wb_to_id_valid
      id_stage.io.input.write_buffer_empty   := axi_bridge.io.output.write_buffer_empty
      id_stage.io.input.dcache_empty         := dcacheSystemEmpty
      id_stage.io.input.infor_flag           := io.input.infor_flag
      id_stage.io.input.reg_num              := io.input.reg_num
      id_stage.io.input.wb_to_rf_bus         := wb_stage.io.output.wb_to_rf_bus
      id_stage.io.input.wb_to_rf_bus2        := wb_stage.io.output.wb_to_rf_bus2
      id_stage.io.input.wb_to_rf_bus3        := wb_stage.io.output.wb_to_rf_bus3
      id_stage.io.input.wb_to_rf_bus4        := wb_stage.io.output.wb_to_rf_bus4

    }

    // ------------------------------------------------------------------ EX
    val exeStageConnect = new Area {
      exe_stage.io.input.id_to_exe_valid := id_stage.io.output.id_to_exe_valid
      exe_stage.io.input.issue_packet := id_stage.io.output.packet
      exe_stage.io.input.exe_btb_target := id_stage.io.output.exe_btb_target
      exe_stage.io.input.exe_btb_index := id_stage.io.output.exe_btb_index
      exe_stage.io.input.exe_btb_taken := id_stage.io.output.exe_btb_taken
      exe_stage.io.input.exe_btb_en := id_stage.io.output.exe_btb_en
      exe_stage.io.input.exe_bru_op := id_stage.io.output.exe_bru_op
      exe_stage.io.input.exe_csr_rstat_en := id_stage.io.output.exe_csr_rstat_en
      exe_stage.io.input.exe_inst_st_en := id_stage.io.output.exe_inst_st_en
      exe_stage.io.input.exe_inst_ld_en := id_stage.io.output.exe_inst_ld_en
      exe_stage.io.input.exe_cnt_inst := id_stage.io.output.exe_cnt_inst
      exe_stage.io.input.exe_timer_64 := id_stage.io.output.exe_timer_64
      exe_stage.io.input.exe_inst := id_stage.io.output.exe_inst
      exe_stage.io.input.exe_idle := id_stage.io.output.exe_idle
      exe_stage.io.input.exe_preld := id_stage.io.output.exe_preld
      exe_stage.io.input.exe_cacop := id_stage.io.output.exe_cacop
      exe_stage.io.input.exe_mem_sign_exted := id_stage.io.output.exe_mem_sign_exted
      exe_stage.io.input.exe_invtlb := id_stage.io.output.exe_invtlb
      exe_stage.io.input.exe_tlbrd := id_stage.io.output.exe_tlbrd
      exe_stage.io.input.exe_refetch := id_stage.io.output.exe_refetch
      exe_stage.io.input.exe_tlbfill := id_stage.io.output.exe_tlbfill
      exe_stage.io.input.exe_tlbwr := id_stage.io.output.exe_tlbwr
      exe_stage.io.input.exe_tlbsrch := id_stage.io.output.exe_tlbsrch
      exe_stage.io.input.exe_sc_w := id_stage.io.output.exe_sc_w
      exe_stage.io.input.exe_ll_w := id_stage.io.output.exe_ll_w
      exe_stage.io.input.exe_excp_num := id_stage.io.output.exe_excp_num
      exe_stage.io.input.exe_csr_mask := id_stage.io.output.exe_csr_mask
      exe_stage.io.input.exe_csr_we := id_stage.io.output.exe_csr_we
      exe_stage.io.input.exe_csr_idx := id_stage.io.output.exe_csr_idx
      exe_stage.io.input.exe_res_from_csr := id_stage.io.output.exe_res_from_csr
      exe_stage.io.input.exe_csr_data := id_stage.io.output.exe_csr_data
      exe_stage.io.input.exe_ertn := id_stage.io.output.exe_ertn
      exe_stage.io.input.exe_excp := id_stage.io.output.exe_excp
      exe_stage.io.input.exe_mem_size := id_stage.io.output.exe_mem_size
      exe_stage.io.input.exe_mul_div_op := id_stage.io.output.exe_mul_div_op
      exe_stage.io.input.exe_mul_div_sign := id_stage.io.output.exe_mul_div_sign
      exe_stage.io.input.exe_alu_op := id_stage.io.output.exe_alu_op
      exe_stage.io.input.exe_load_op := id_stage.io.output.exe_load_op
      exe_stage.io.input.exe_src1_is_pc := id_stage.io.output.exe_src1_is_pc
      exe_stage.io.input.exe_src2_is_imm := id_stage.io.output.exe_src2_is_imm
      exe_stage.io.input.exe_src2_is_4 := id_stage.io.output.exe_src2_is_4
      exe_stage.io.input.exe_gr_we := id_stage.io.output.exe_gr_we
      exe_stage.io.input.exe_store_op := id_stage.io.output.exe_store_op
      exe_stage.io.input.exe_dest := id_stage.io.output.exe_dest
      exe_stage.io.input.exe_imm := id_stage.io.output.exe_imm
      exe_stage.io.input.exe_rj_value := id_stage.io.output.exe_rj_value
      exe_stage.io.input.exe_rkd_value := id_stage.io.output.exe_rkd_value
      exe_stage.io.input.exe_pc := id_stage.io.output.exe_pc
      exe_stage.io.input.exe_issue_slot := id_stage.io.output.exe_issue_slot
      exe_stage.io.input.id_slot1_valid := id_stage.io.output.id_slot1_issue_valid
      exe_stage.io.input.id_slot1_issue_slot := id_stage.io.output.id_slot1_issue_slot
      exe_stage.io.input.id_slot1_alu_op := id_stage.io.output.id_slot1_alu_op
      exe_stage.io.input.id_slot1_src1   := id_stage.io.output.id_slot1_src1
      exe_stage.io.input.id_slot1_src2   := id_stage.io.output.id_slot1_src2
      exe_stage.io.input.id_slot1_imm    := id_stage.io.output.id_slot1_imm
      exe_stage.io.input.id_slot1_rj_value := id_stage.io.output.id_slot1_rj_value
      exe_stage.io.input.id_slot1_rkd_value := id_stage.io.output.id_slot1_rkd_value
      exe_stage.io.input.id_slot1_mul_op := id_stage.io.output.id_slot1_mul_op
      exe_stage.io.input.id_slot1_mul_sign := id_stage.io.output.id_slot1_mul_sign
      exe_stage.io.input.id_slot1_gr_we  := id_stage.io.output.id_slot1_gr_we
      exe_stage.io.input.id_slot1_dest   := id_stage.io.output.id_slot1_dest
      exe_stage.io.input.id_slot1_inst   := id_stage.io.output.id_slot1_inst
      exe_stage.io.input.id_slot1_pc     := id_stage.io.output.id_slot1_pc
      exe_stage.io.input.id_slot1_btb_target := id_stage.io.output.id_slot1_btb_target
      exe_stage.io.input.id_slot1_btb_index := id_stage.io.output.id_slot1_btb_index
      exe_stage.io.input.id_slot1_btb_taken := id_stage.io.output.id_slot1_btb_taken
      exe_stage.io.input.id_slot1_btb_en := id_stage.io.output.id_slot1_btb_en
      exe_stage.io.input.id_slot1_bru_op := id_stage.io.output.id_slot1_bru_op
      exe_stage.io.input.id_slot1_mem_sign_exted := id_stage.io.output.id_slot1_mem_sign_exted
      exe_stage.io.input.id_slot1_mem_size := id_stage.io.output.id_slot1_mem_size
      exe_stage.io.input.id_slot1_load_op := id_stage.io.output.id_slot1_load_op
      exe_stage.io.input.id_slot1_store_op := id_stage.io.output.id_slot1_store_op
      exe_stage.io.input.id_slot1_src1_is_pc := id_stage.io.output.id_slot1_src1_is_pc
      exe_stage.io.input.id_slot1_src2_is_imm := id_stage.io.output.id_slot1_src2_is_imm
      exe_stage.io.input.id_slot1_src2_is_4 := id_stage.io.output.id_slot1_src2_is_4
      exe_stage.io.input.id_slot1_inst_ld_en := id_stage.io.output.id_slot1_inst_ld_en
      exe_stage.io.input.id_slot1_inst_st_en := id_stage.io.output.id_slot1_inst_st_en
      exe_stage.io.input.excp_flush     := wb_stage.io.output.excp_flush
      exe_stage.io.input.ertn_flush     := wb_stage.io.output.ertn_flush
      exe_stage.io.input.refetch_flush  := wb_stage.io.output.refetch_flush
      exe_stage.io.input.icacop_flush   := wb_stage.io.output.icacop_flush
      exe_stage.io.input.idle_flush     := wb_stage.io.output.idle_flush
      exe_stage.io.input.icache_unbusy  := icache.io.output.icache_unbusy
      exe_stage.io.input.dcache_empty   := dcacheSystemEmpty
      exe_stage.io.input.data_addr_ok   := dcache_l0_request_queue.io.output.enqueueReady
      exe_stage.io.input.csr_vppn       := u_csr.io.output.vppn_out
      exe_stage.io.input.mem_wr_tlbehi   := mem_stage.io.output.mem_wr_tlbehi
      exe_stage.io.input.mem_flush       := mem_stage.io.output.mem_flush

    }

    // ----------------------------------------------------------------- MEM
    val memConnect = new Area {
      mem_stage.io.input.mem_to_wb_ready     := wb_stage.io.output.mem_to_wb_ready
      mem_stage.io.input.exe_to_mem_valid      := exe_stage.io.output.exe_to_mem_valid
      mem_stage.io.input.mem_packet := exe_stage.io.output.packet
      mem_stage.io.input.mem_csr_data := exe_stage.io.output.mem_csr_data
      mem_stage.io.input.mem_csr_rstat_en := exe_stage.io.output.mem_csr_rstat_en
      mem_stage.io.input.mem_st_data := exe_stage.io.output.mem_st_data
      mem_stage.io.input.mem_inst_st_en := exe_stage.io.output.mem_inst_st_en
      mem_stage.io.input.mem_ld_vaddr := exe_stage.io.output.mem_ld_vaddr
      mem_stage.io.input.mem_inst_ld_en := exe_stage.io.output.mem_inst_ld_en
      mem_stage.io.input.mem_cnt_inst := exe_stage.io.output.mem_cnt_inst
      mem_stage.io.input.mem_timer_64 := exe_stage.io.output.mem_timer_64
      mem_stage.io.input.mem_inst := exe_stage.io.output.mem_inst
      mem_stage.io.input.mem_error_va := exe_stage.io.output.mem_error_va
      mem_stage.io.input.mem_idle := exe_stage.io.output.mem_idle
      mem_stage.io.input.mem_cacop := exe_stage.io.output.mem_cacop
      mem_stage.io.input.mem_icacop_op_en := exe_stage.io.output.mem_icacop_op_en
      mem_stage.io.input.mem_mem_sign_exted := exe_stage.io.output.mem_mem_sign_exted
      mem_stage.io.input.mem_invtlb_vpn := exe_stage.io.output.mem_invtlb_vpn
      mem_stage.io.input.mem_invtlb_asid := exe_stage.io.output.mem_invtlb_asid
      mem_stage.io.input.mem_invtlb := exe_stage.io.output.mem_invtlb
      mem_stage.io.input.mem_tlbrd := exe_stage.io.output.mem_tlbrd
      mem_stage.io.input.mem_refetch := exe_stage.io.output.mem_refetch
      mem_stage.io.input.mem_tlbfill := exe_stage.io.output.mem_tlbfill
      mem_stage.io.input.mem_tlbwr := exe_stage.io.output.mem_tlbwr
      mem_stage.io.input.mem_tlbsrch := exe_stage.io.output.mem_tlbsrch
      mem_stage.io.input.mem_store_op := exe_stage.io.output.mem_store_op
      mem_stage.io.input.mem_sc_w := exe_stage.io.output.mem_sc_w
      mem_stage.io.input.mem_ll_w := exe_stage.io.output.mem_ll_w
      mem_stage.io.input.mem_excp_num := exe_stage.io.output.mem_excp_num
      mem_stage.io.input.mem_csr_we := exe_stage.io.output.mem_csr_we
      mem_stage.io.input.mem_csr_idx := exe_stage.io.output.mem_csr_idx
      mem_stage.io.input.mem_csr_result := exe_stage.io.output.mem_csr_result
      mem_stage.io.input.mem_ertn := exe_stage.io.output.mem_ertn
      mem_stage.io.input.mem_excp := exe_stage.io.output.mem_excp
      mem_stage.io.input.mem_mem_size := exe_stage.io.output.mem_mem_size
      mem_stage.io.input.mem_mul_div_op := exe_stage.io.output.mem_mul_div_op
      mem_stage.io.input.mem_load_op := exe_stage.io.output.mem_load_op
      mem_stage.io.input.mem_gr_we := exe_stage.io.output.mem_gr_we
      mem_stage.io.input.mem_dest := exe_stage.io.output.mem_dest
      mem_stage.io.input.mem_exe_result := exe_stage.io.output.mem_exe_result
      mem_stage.io.input.mem_pc := exe_stage.io.output.mem_pc
      mem_stage.io.input.mem_slot1_valid := exe_stage.io.output.mem_slot1_valid
      mem_stage.io.input.mem_slot1_gr_we := exe_stage.io.output.mem_slot1_gr_we
      mem_stage.io.input.mem_slot1_dest := exe_stage.io.output.mem_slot1_dest
      mem_stage.io.input.mem_slot1_result := exe_stage.io.output.mem_slot1_result
      mem_stage.io.input.mem_slot1_mul_op := exe_stage.io.output.mem_slot1_mul_op
      mem_stage.io.input.mem_slot1_inst := exe_stage.io.output.mem_slot1_inst
      mem_stage.io.input.mem_slot1_pc := exe_stage.io.output.mem_slot1_pc
      mem_stage.io.input.mem_slot1_mem_sign_exted := exe_stage.io.output.mem_slot1_mem_sign_exted
      mem_stage.io.input.mem_slot1_mem_size := exe_stage.io.output.mem_slot1_mem_size
      mem_stage.io.input.mem_slot1_load_op := exe_stage.io.output.mem_slot1_load_op
      mem_stage.io.input.mem_slot1_store_op := exe_stage.io.output.mem_slot1_store_op
      mem_stage.io.input.mem_slot1_st_data := exe_stage.io.output.mem_slot1_st_data
      mem_stage.io.input.mem_slot1_ld_vaddr := exe_stage.io.output.mem_slot1_ld_vaddr
      mem_stage.io.input.mem_slot1_inst_ld_en := exe_stage.io.output.mem_slot1_inst_ld_en
      mem_stage.io.input.mem_slot1_inst_st_en := exe_stage.io.output.mem_slot1_inst_st_en
      mem_stage.io.input.mem_slot1_error_va := exe_stage.io.output.mem_slot1_error_va
      mem_stage.io.input.mem_slot1_excp := exe_stage.io.output.mem_slot1_excp
      mem_stage.io.input.mem_slot1_excp_num := exe_stage.io.output.mem_slot1_excp_num
      mem_stage.io.input.div_result          := exe_stage.io.output.div_result
      mem_stage.io.input.mod_result          := exe_stage.io.output.mod_result
      mem_stage.io.input.mul_result          := exe_stage.io.output.mul_result
      mem_stage.io.input.excp_flush          := wb_stage.io.output.excp_flush
      mem_stage.io.input.ertn_flush          := wb_stage.io.output.ertn_flush
      mem_stage.io.input.refetch_flush       := wb_stage.io.output.refetch_flush
      mem_stage.io.input.icacop_flush        := wb_stage.io.output.icacop_flush
      mem_stage.io.input.idle_flush          := wb_stage.io.output.idle_flush
      mem_stage.io.input.data_data_ok        := dcache.io.output.data_ok
      mem_stage.io.input.data_rdata          := dcache.io.output.rdata
      mem_stage.io.input.data_translation_valid := dataTranslationValid
      mem_stage.io.input.data_translation_lane := dataTranslationLane
      mem_stage.io.input.data_translation_packet_id := dataTranslationPacketId
      mem_stage.io.input.data_translation_vaddr := dataTranslationVaddr
      mem_stage.io.input.data_translation_op := dataTranslationOp
      mem_stage.io.input.data_translation_dcacop := dataTranslationDcacop
      mem_stage.io.input.data_translation_cacop_mode := dataTranslationCacopMode
      mem_stage.io.input.data_translation_preld := dataTranslationPreld
      mem_stage.io.input.data_response_valid := dcache.io.output.data_ok &&
        dcache_response_tag_queue.io.output.valid
      mem_stage.io.input.data_response_lane := dcache_response_tag_queue.io.output.lane
      mem_stage.io.input.data_response_packet_id := dcache_response_tag_queue.io.output.packetId
      mem_stage.io.input.csr_pg              := u_csr.io.output.pg_reg_out
      mem_stage.io.input.csr_da              := u_csr.io.output.da_reg_out
      mem_stage.io.input.csr_dmw0            := u_csr.io.output.dmw0_reg_out
      mem_stage.io.input.csr_dmw1            := u_csr.io.output.dmw1_reg_out
      mem_stage.io.input.csr_plv             := u_csr.io.output.plv_reg_out
      mem_stage.io.input.csr_datm            := u_csr.io.output.datm_out
      mem_stage.io.input.disable_cache       := u_csr.io.output.disable_cache_out
      mem_stage.io.input.lladdr              := u_csr.io.output.lladdr_out
      mem_stage.io.input.data_tag_diff       := addr_trans.io.output.data_tag
      mem_stage.io.input.data_tlb_found      := addr_trans.io.output.data_tlb_found
      mem_stage.io.input.data_tlb_index      := addr_trans.io.output.data_tlb_index
      mem_stage.io.input.data_tlb_v          := addr_trans.io.output.data_tlb_v
      mem_stage.io.input.data_tlb_d          := addr_trans.io.output.data_tlb_d
      mem_stage.io.input.data_tlb_mat        := addr_trans.io.output.data_tlb_mat
      mem_stage.io.input.data_tlb_plv        := addr_trans.io.output.data_tlb_plv
      mem_stage.io.input.data_tlb_ppn        := addr_trans.io.output.data_tag(
        CacheConfig.TagWidth - 1 downto CacheConfig.TagWidth - 20)

    }

    // ------------------------------------------------------------------ WB
    val wbConnect = new Area {
      wb_stage.io.input.mem_to_wb_valid    := mem_stage.io.output.mem_to_wb_valid
      wb_stage.io.input.wb_packet := mem_stage.io.output.packet
      wb_stage.io.input.wb_csr_data := mem_stage.io.output.wb_csr_data
      wb_stage.io.input.wb_csr_rstat_en := mem_stage.io.output.wb_csr_rstat_en
      wb_stage.io.input.wb_st_data := mem_stage.io.output.wb_st_data
      wb_stage.io.input.wb_inst_st_en := mem_stage.io.output.wb_inst_st_en
      wb_stage.io.input.wb_ld_vaddr := mem_stage.io.output.wb_ld_vaddr
      wb_stage.io.input.wb_ld_paddr := mem_stage.io.output.wb_ld_paddr
      wb_stage.io.input.wb_inst_ld_en := mem_stage.io.output.wb_inst_ld_en
      wb_stage.io.input.wb_cnt_inst := mem_stage.io.output.wb_cnt_inst
      wb_stage.io.input.wb_timer_64 := mem_stage.io.output.wb_timer_64
      wb_stage.io.input.wb_inst := mem_stage.io.output.wb_inst
      wb_stage.io.input.wb_data_uc := mem_stage.io.output.wb_data_uc
      wb_stage.io.input.wb_paddr := mem_stage.io.output.wb_paddr
      wb_stage.io.input.wb_idle := mem_stage.io.output.wb_idle
      wb_stage.io.input.wb_access_mem := mem_stage.io.output.wb_access_mem
      wb_stage.io.input.wb_icacop_op_en := mem_stage.io.output.wb_icacop_op_en
      wb_stage.io.input.wb_invtlb_vpn := mem_stage.io.output.wb_invtlb_vpn
      wb_stage.io.input.wb_invtlb_asid := mem_stage.io.output.wb_invtlb_asid
      wb_stage.io.input.wb_invtlb := mem_stage.io.output.wb_invtlb
      wb_stage.io.input.wb_tlbrd := mem_stage.io.output.wb_tlbrd
      wb_stage.io.input.wb_refetch := mem_stage.io.output.wb_refetch
      wb_stage.io.input.wb_tlbfill := mem_stage.io.output.wb_tlbfill
      wb_stage.io.input.wb_tlbwr := mem_stage.io.output.wb_tlbwr
      wb_stage.io.input.wb_tlbsrch_index := mem_stage.io.output.wb_tlbsrch_index
      wb_stage.io.input.wb_tlbsrch_found := mem_stage.io.output.wb_tlbsrch_found
      wb_stage.io.input.wb_tlbsrch := mem_stage.io.output.wb_tlbsrch
      wb_stage.io.input.wb_error_va := mem_stage.io.output.wb_error_va
      wb_stage.io.input.wb_sc_w := mem_stage.io.output.wb_sc_w
      wb_stage.io.input.wb_ll_w := mem_stage.io.output.wb_ll_w
      wb_stage.io.input.wb_excp_num := mem_stage.io.output.wb_excp_num
      wb_stage.io.input.wb_csr_we := mem_stage.io.output.wb_csr_we
      wb_stage.io.input.wb_csr_idx := mem_stage.io.output.wb_csr_idx
      wb_stage.io.input.wb_csr_result := mem_stage.io.output.wb_csr_result
      wb_stage.io.input.wb_ertn := mem_stage.io.output.wb_ertn
      wb_stage.io.input.wb_excp := mem_stage.io.output.wb_excp
      wb_stage.io.input.wb_gr_we := mem_stage.io.output.wb_gr_we
      wb_stage.io.input.wb_dest := mem_stage.io.output.wb_dest
      wb_stage.io.input.wb_final_result := mem_stage.io.output.wb_final_result
      wb_stage.io.input.wb_pc := mem_stage.io.output.wb_pc
      wb_stage.io.input.wb_slot1_valid := mem_stage.io.output.wb_slot1_valid
      wb_stage.io.input.wb_slot1_gr_we := mem_stage.io.output.wb_slot1_gr_we
      wb_stage.io.input.wb_slot1_dest := mem_stage.io.output.wb_slot1_dest
      wb_stage.io.input.wb_slot1_result := mem_stage.io.output.wb_slot1_result
      wb_stage.io.input.wb_slot1_inst := mem_stage.io.output.wb_slot1_inst
      wb_stage.io.input.wb_slot1_pc := mem_stage.io.output.wb_slot1_pc
      wb_stage.io.input.wb_slot1_excp := mem_stage.io.output.wb_slot1_excp
      wb_stage.io.input.wb_slot1_excp_num := mem_stage.io.output.wb_slot1_excp_num
      wb_stage.io.input.wb_slot1_error_va := mem_stage.io.output.wb_slot1_error_va
      wb_stage.io.input.wb_slot1_access_mem := mem_stage.io.output.wb_slot1_access_mem
      wb_stage.io.input.wb_slot1_inst_ld_en := mem_stage.io.output.wb_slot1_inst_ld_en
      wb_stage.io.input.wb_slot1_inst_st_en := mem_stage.io.output.wb_slot1_inst_st_en
      wb_stage.io.input.wb_slot1_st_data := mem_stage.io.output.wb_slot1_st_data
      wb_stage.io.input.wb_slot1_ld_vaddr := mem_stage.io.output.wb_slot1_ld_vaddr
      wb_stage.io.input.wb_slot1_ld_paddr := mem_stage.io.output.wb_slot1_ld_paddr
      wb_stage.io.input.debug_break_point := io.input.break_point

    }

    // ----------------------------------------------------------------- CSR
    val csrConnect = new Area {
      u_csr.io.input.rd_addr        := id_stage.io.output.rd_csr_addr
      u_csr.io.input.cpucfg_addr    := id_stage.io.output.cpucfg_addr
      u_csr.io.input.csr_wr_en      := wb_stage.io.output.csr_wr_en
      u_csr.io.input.wr_addr        := wb_stage.io.output.wr_csr_addr
      u_csr.io.input.wr_data        := wb_stage.io.output.wr_csr_data
      u_csr.io.input.interrupt      := io.input.intrpt
      u_csr.io.input.excp_flush     := wb_stage.io.output.excp_flush
      u_csr.io.input.ertn_flush     := wb_stage.io.output.ertn_flush
      u_csr.io.input.era_in         := wb_stage.io.output.csr_era
      u_csr.io.input.esubcode_in    := wb_stage.io.output.csr_esubcode
      u_csr.io.input.ecode_in       := wb_stage.io.output.csr_ecode
      u_csr.io.input.va_error_in    := wb_stage.io.output.va_error
      u_csr.io.input.bad_va_in      := wb_stage.io.output.bad_va
      u_csr.io.input.tlbsrch_en     := wb_stage.io.output.tlbsrch_en
      u_csr.io.input.tlbsrch_found  := wb_stage.io.output.tlbsrch_found
      u_csr.io.input.tlbsrch_index  := wb_stage.io.output.tlbsrch_index
      u_csr.io.input.excp_tlbrefill := wb_stage.io.output.excp_tlbrefill
      u_csr.io.input.excp_tlb       := wb_stage.io.output.excp_tlb
      u_csr.io.input.excp_tlb_vppn  := wb_stage.io.output.excp_tlb_vppn
      u_csr.io.input.llbit_in       := wb_stage.io.output.wb_llbit
      u_csr.io.input.llbit_set_in   := wb_stage.io.output.wb_llbit_set
      u_csr.io.input.lladdr_in      := wb_stage.io.output.wb_lladdr
      u_csr.io.input.lladdr_set_in  := wb_stage.io.output.wb_lladdr_set
      u_csr.io.input.tlbrd_en       := wb_stage.io.output.tlbrd_en
      u_csr.io.input.tlbehi_in      := addr_trans.io.output.tlbehi_out
      u_csr.io.input.tlbelo0_in     := addr_trans.io.output.tlbelo0_out
      u_csr.io.input.tlbelo1_in     := addr_trans.io.output.tlbelo1_out
      u_csr.io.input.tlbidx_in      := addr_trans.io.output.tlbidx_out
      u_csr.io.input.asid_in        := addr_trans.io.output.asid_out

    }

    // ---------------------------------------------------------- addr trans
    val addrTransConnect = new Area {
      val queuedDataFetch = dcache_l0_request_queue.io.output.dequeueValid &&
        dcache_l0_request_queue.io.input.dequeueReady
      val selectedDataVaddr = Mux(queuedDataFetch,
        dcache_l0_request_queue.io.output.request.vaddr, exe_stage.io.output.data_addr)
      // The MMU data request is sourced from EXE, while the MEM-stage mode
      // signals are already one instruction older.  Derive the translation
      // context from the EXE address so it can be captured with data_fetch.
      val dataPgMode = !u_csr.io.output.da_reg_out && u_csr.io.output.pg_reg_out
      val dataDmw0En = ((u_csr.io.output.dmw0_reg_out(0) && u_csr.io.output.plv_reg_out === B(0, 2 bits)) ||
        (u_csr.io.output.dmw0_reg_out(3) && u_csr.io.output.plv_reg_out === B(3, 2 bits))) &&
        (selectedDataVaddr(31 downto 29) === u_csr.io.output.dmw0_reg_out(31 downto 29)) && dataPgMode
      val dataDmw1En = ((u_csr.io.output.dmw1_reg_out(0) && u_csr.io.output.plv_reg_out === B(0, 2 bits)) ||
        (u_csr.io.output.dmw1_reg_out(3) && u_csr.io.output.plv_reg_out === B(3, 2 bits))) &&
        (selectedDataVaddr(31 downto 29) === u_csr.io.output.dmw1_reg_out(31 downto 29)) && dataPgMode
      val selectedDcacop = Mux(queuedDataFetch,
        dcache_l0_request_queue.io.output.request.dcacop,
        exe_stage.io.output.dcacop_op_en || exe_stage.io.output.icacop_op_en)
      val selectedCacopMode = Mux(queuedDataFetch,
        dcache_l0_request_queue.io.output.request.cacopMode,
        exe_stage.io.output.cacop_op_mode)
      val dataCacopOpModeDi = selectedDcacop &&
        ((selectedCacopMode === B(0, 2 bits)) || (selectedCacopMode === B(1, 2 bits)))

      addr_trans.io.input.asid               := u_csr.io.output.asid_out
      addr_trans.io.input.inst_addr_trans_en := if_stage.io.output.inst_addr_trans_en
      addr_trans.io.input.data_addr_trans_en := dataPgMode && !dataDmw0En && !dataDmw1En && !dataCacopOpModeDi
      addr_trans.io.input.inst_fetch         := if_stage.io.output.fetch_en
      addr_trans.io.input.inst_vaddr         := if_stage.io.output.inst_tlb_addr
      addr_trans.io.input.inst_dmw0_en       := if_stage.io.output.dmw0_en
      addr_trans.io.input.inst_dmw1_en       := if_stage.io.output.dmw1_en
      val controlDataFetch = exe_stage.io.output.icacop_op_en ||
        (exe_stage.io.output.data_fetch && !exe_stage.io.output.data_request_valid_mask.orR)
      addr_trans.io.input.data_fetch         := queuedDataFetch || controlDataFetch
      addr_trans.io.input.data_vaddr         := selectedDataVaddr
      addr_trans.io.input.data_dmw0_en       := dataDmw0En
      addr_trans.io.input.data_dmw1_en       := dataDmw1En
      addr_trans.io.input.cacop_op_mode_di   := dataCacopOpModeDi
      addr_trans.io.input.tlbfill_en         := wb_stage.io.output.tlbfill_en
      addr_trans.io.input.tlbwr_en           := wb_stage.io.output.tlbwr_en
      addr_trans.io.input.tlbehi_in          := u_csr.io.output.tlbehi_out
      addr_trans.io.input.tlbelo0_in         := u_csr.io.output.tlbelo0_out
      addr_trans.io.input.tlbelo1_in         := u_csr.io.output.tlbelo1_out
      addr_trans.io.input.tlbidx_in          := u_csr.io.output.tlbidx_out
      addr_trans.io.input.ecode_in           := u_csr.io.output.ecode_out
      addr_trans.io.input.invtlb_en          := wb_stage.io.output.invtlb_en
      addr_trans.io.input.invtlb_asid        := wb_stage.io.output.invtlb_asid
      addr_trans.io.input.invtlb_vpn         := wb_stage.io.output.invtlb_vpn
      addr_trans.io.input.invtlb_op          := wb_stage.io.output.invtlb_op
      addr_trans.io.input.csr_dmw0           := u_csr.io.output.dmw0_reg_out
      addr_trans.io.input.csr_dmw1           := u_csr.io.output.dmw1_reg_out
      addr_trans.io.input.csr_da             := u_csr.io.output.da_reg_out
      addr_trans.io.input.csr_pg             := u_csr.io.output.pg_reg_out

    }

    // -------------------------------------------------------------- icache
    val icacheConnect = new Area {
      icache.io.input.valid                := if_stage.io.output.inst_valid
      icache.io.input.vaddr                := if_stage.io.output.inst_addr
      icache.io.input.index                := addr_trans.io.output.inst_index
      icache.io.input.tag                  := addr_trans.io.output.inst_tag
      icache.io.input.offset               := addr_trans.io.output.inst_offset
      icache.io.input.uncache_en           := if_stage.io.output.inst_uncache_en
      icache.io.input.icacop_op_en         := exe_stage.io.output.icacop_op_en
      icache.io.input.cacop_op_mode        := exe_stage.io.output.cacop_op_mode
      icache.io.input.cacop_op_addr_index  := addr_trans.io.output.data_index
      icache.io.input.cacop_op_addr_tag    := addr_trans.io.output.data_tag
      icache.io.input.cacop_op_addr_offset := addr_trans.io.output.data_offset
      icache.io.input.tlb_excp_cancel_req  := if_stage.io.output.tlb_excp_cancel_req
      icache.io.input.rd_rdy               := axi_bridge.io.output.inst_rd_rdy
      icache.io.input.ret_valid            := axi_bridge.io.output.inst_ret_valid
      icache.io.input.ret_last             := axi_bridge.io.output.inst_ret_last
      icache.io.input.ret_data             := axi_bridge.io.output.inst_ret_data
      icache.io.input.buffer_flush         := exe_stage.io.output.br_bus(32) ||
                                               wb_stage.io.output.excp_flush ||
                                               wb_stage.io.output.ertn_flush ||
                                               wb_stage.io.output.refetch_flush ||
                                               wb_stage.io.output.icacop_flush ||
                                               wb_stage.io.output.idle_flush ||
                                               if_stage.io.output.icache_repair_flush

    }

    // -------------------------------------------------------------- dcache
    val dcacheConnect = new Area {
      // A redirecting EXE branch is younger than every request already in L0.
      // Its canceled same-packet successor is removed by EXE's request mask.
      val l0Flush = wb_stage.io.output.excp_flush || wb_stage.io.output.ertn_flush ||
        wb_stage.io.output.refetch_flush || wb_stage.io.output.icacop_flush ||
        wb_stage.io.output.idle_flush || mem_stage.io.output.mem_flush
      val blockYoungerRequest = dcache_l0_request_queue.io.output.request.hasOlder &&
        mem_stage.io.output.tlb_excp_cancel_req
      dcache_l0_request_queue.io.input.flush := l0Flush
      dcache_l0_request_queue.io.input.packetValid :=
        exe_stage.io.output.data_request_valid_mask.orR
      dcache_l0_request_queue.io.input.validMask := exe_stage.io.output.data_request_valid_mask
      dcache_l0_request_queue.io.input.requests := exe_stage.io.output.data_requests
      dcache_l0_request_queue.io.input.dequeueReady :=
        dcache_request_queue.io.output.enqueueReady && !blockYoungerRequest

      val l0DequeueFire = dcache_l0_request_queue.io.output.dequeueValid &&
        dcache_l0_request_queue.io.input.dequeueReady
      dcache_request_queue.io.input.valid := dcache_l0_request_queue.io.output.dequeueValid &&
        !blockYoungerRequest
      dcache_request_queue.io.input.lane := dcache_l0_request_queue.io.output.request.lane
      dcache_request_queue.io.input.packetId := dcache_l0_request_queue.io.output.request.packetId
      dcache_request_queue.io.input.op := dcache_l0_request_queue.io.output.request.op
      dcache_request_queue.io.input.size := dcache_l0_request_queue.io.output.request.size
      dcache_request_queue.io.input.index := dcache_l0_request_queue.io.output.request.vaddr(
        CacheConfig.OffsetWidth + CacheConfig.IndexWidth - 1 downto CacheConfig.OffsetWidth)
      dcache_request_queue.io.input.offset := dcache_l0_request_queue.io.output.request.vaddr(3 downto 0)
      dcache_request_queue.io.input.vaddr := dcache_l0_request_queue.io.output.request.vaddr
      dcache_request_queue.io.input.wstrb := dcache_l0_request_queue.io.output.request.wstrb
      dcache_request_queue.io.input.wdata := dcache_l0_request_queue.io.output.request.wdata
      dcache_request_queue.io.input.dcacop := dcache_l0_request_queue.io.output.request.dcacop
      dcache_request_queue.io.input.cacopMode := dcache_l0_request_queue.io.output.request.cacopMode
      dcache_request_queue.io.input.preld := dcache_l0_request_queue.io.output.request.preld
      dcache_request_queue.io.input.translationTag := addr_trans.io.output.data_tag
      dcache_request_queue.io.input.translationUncache := mem_stage.io.output.data_uncache_en
      dcache_request_queue.io.input.translationTlbCancel := mem_stage.io.output.tlb_excp_cancel_req
      dcache_request_queue.io.input.translationScCancel := mem_stage.io.output.sc_cancel_req
      dcache_request_queue.io.input.dequeueReady := dcache.io.output.addr_ok

      dataTranslationValid := l0DequeueFire
      when(l0DequeueFire) {
        dataTranslationLane := dcache_l0_request_queue.io.output.request.lane
        dataTranslationPacketId := dcache_l0_request_queue.io.output.request.packetId
        dataTranslationVaddr := dcache_l0_request_queue.io.output.request.vaddr
        dataTranslationOp := dcache_l0_request_queue.io.output.request.op
        dataTranslationDcacop := dcache_l0_request_queue.io.output.request.dcacop
        dataTranslationCacopMode := dcache_l0_request_queue.io.output.request.cacopMode
        dataTranslationPreld := dcache_l0_request_queue.io.output.request.preld
      }

      dcache.io.input.valid               := dcache_request_queue.io.output.dequeueValid &&
                                             !dcache_request_queue.io.output.dcacop &&
                                             !dcache_request_queue.io.output.preld
      dcache.io.input.op                  := dcache_request_queue.io.output.op
      dcache.io.input.size                := dcache_request_queue.io.output.size
      dcache.io.input.index               := dcache_request_queue.io.output.index
      dcache.io.input.tag                 := dcache_request_queue.io.output.tag
      dcache.io.input.offset              := dcache_request_queue.io.output.offset
      dcache.io.input.vaddr               := dcache_request_queue.io.output.vaddr
      dcache.io.input.wstrb               := dcache_request_queue.io.output.wstrb
      dcache.io.input.wdata               := dcache_request_queue.io.output.wdata
      dcache.io.input.uncache_en          := dcache_request_queue.io.output.uncache
      dcache.io.input.dcacop_op_en        := dcache_request_queue.io.output.dequeueValid &&
                                             dcache_request_queue.io.output.dcacop
      dcache.io.input.cacop_op_mode       := dcache_request_queue.io.output.cacopMode
      dcache.io.input.preld_en            := dcache_request_queue.io.output.dequeueValid &&
                                             dcache_request_queue.io.output.preld
      dcache.io.input.tlb_excp_cancel_req := dcache_request_queue.io.output.tlbCancel
      dcache.io.input.sc_cancel_req       := dcache_request_queue.io.output.scCancel
      dcache.io.input.translation_stored  := dcache_request_queue.io.output.translationStored
      dcache.io.input.rd_rdy              := axi_bridge.io.output.data_rd_rdy
      dcache.io.input.ret_valid           := axi_bridge.io.output.data_ret_valid
      dcache.io.input.ret_last            := axi_bridge.io.output.data_ret_last
      dcache.io.input.ret_data            := axi_bridge.io.output.data_ret_data
      dcache.io.input.wr_rdy              := axi_bridge.io.output.data_wr_rdy

      val dcacheDemandAccept = dcache_request_queue.io.output.dequeueValid &&
        dcache.io.output.addr_ok && !dcache_request_queue.io.output.dcacop &&
        !dcache_request_queue.io.output.preld
      dcache_response_tag_queue.io.input.enqueue := dcacheDemandAccept
      dcache_response_tag_queue.io.input.lane := dcache_request_queue.io.output.lane
      dcache_response_tag_queue.io.input.packetId := dcache_request_queue.io.output.packetId
      dcache_response_tag_queue.io.input.dequeue := dcache.io.output.data_ok

    }

    // ----------------------------------------------------------------- btb
    val btbConnect = new Area {
      btb.io.input.fetch_pc      := if_stage.io.output.fetch_pc
      btb.io.input.fetch_pc1     := (if_stage.io.output.fetch_pc.asUInt + U(4, 32 bits)).asBits
      btb.io.input.fetch_pc2     := (if_stage.io.output.fetch_pc.asUInt + U(8, 32 bits)).asBits
      btb.io.input.fetch_pc3     := (if_stage.io.output.fetch_pc.asUInt + U(12, 32 bits)).asBits
      btb.io.input.fetch_en      := if_stage.io.output.fetch_en
      btb.io.input.operate_en    := exe_stage.io.output.btb_operate_en
      btb.io.input.operate_pc    := exe_stage.io.output.btb_operate_pc
      btb.io.input.operate_index := exe_stage.io.output.btb_operate_index
      btb.io.input.pop_ras       := exe_stage.io.output.btb_pop_ras
      btb.io.input.push_ras      := exe_stage.io.output.btb_push_ras
      btb.io.input.add_entry     := exe_stage.io.output.btb_add_entry
      btb.io.input.delete_entry  := exe_stage.io.output.btb_delete_entry
      btb.io.input.pre_error     := exe_stage.io.output.btb_pre_error
      btb.io.input.pre_right     := exe_stage.io.output.btb_pre_right
      btb.io.input.target_error  := exe_stage.io.output.btb_target_error
      btb.io.input.right_orien   := exe_stage.io.output.btb_right_orien
      btb.io.input.right_target  := exe_stage.io.output.btb_right_target

    }

    // ---------------------------------------------------------- axi bridge
    val axiBridgeExternalConnect = new Area {
      axi_bridge.io.input.arready := io.input.arready
      axi_bridge.io.input.rid     := io.input.rid
      axi_bridge.io.input.rdata   := io.input.rdata
      axi_bridge.io.input.rlast   := io.input.rlast
      axi_bridge.io.input.rvalid  := io.input.rvalid
      axi_bridge.io.input.awready := io.input.awready
      axi_bridge.io.input.wready  := io.input.wready
      axi_bridge.io.input.bvalid  := io.input.bvalid

    }

    val axiBridgeCacheConnect = new Area {
      axi_bridge.io.input.inst_rd_req   := icache.io.output.rd_req
      axi_bridge.io.input.inst_rd_type  := icache.io.output.rd_type
      axi_bridge.io.input.inst_rd_addr  := icache.io.output.rd_addr
      axi_bridge.io.input.data_rd_req   := dcache.io.output.rd_req
      axi_bridge.io.input.data_rd_type  := dcache.io.output.rd_type
      axi_bridge.io.input.data_rd_addr  := dcache.io.output.rd_addr
      axi_bridge.io.input.data_rd_preld := dcache.io.output.rd_preld
      axi_bridge.io.input.data_wr_req   := dcache.io.output.wr_req
      axi_bridge.io.input.data_wr_type  := dcache.io.output.wr_type
      axi_bridge.io.input.data_wr_addr  := dcache.io.output.wr_addr
      axi_bridge.io.input.data_wr_wstrb := dcache.io.output.wr_wstrb
      axi_bridge.io.input.data_wr_data  := dcache.io.output.wr_data

    }

    // ------------------------------------------------------------ difftest
    val difftestArea = new Area {
      val cmt_valid        = Reg(Bool()) init (False)
      val cmt_cnt_inst     = Reg(Bool()) init (False)
      val cmt_timer_64     = Reg(Bits(64 bits)) init (0)
      val cmt_mem_index    = Reg(Bits(8 bits)) init (0)
      val cmt_inst_ld_en   = Reg(Bits(8 bits)) init (0)
      val cmt_ld_paddr     = Reg(Bits(32 bits)) init (0)
      val cmt_ld_vaddr     = Reg(Bits(32 bits)) init (0)
      val cmt_inst_st_en   = Reg(Bits(8 bits)) init (0)
      val cmt_st_paddr     = Reg(Bits(32 bits)) init (0)
      val cmt_st_vaddr     = Reg(Bits(32 bits)) init (0)
      val cmt_st_data      = Reg(Bits(32 bits)) init (0)
      val cmt_lane_ld_en   = Vec.fill(4)(Reg(Bits(8 bits)) init 0)
      val cmt_lane_st_en   = Vec.fill(4)(Reg(Bits(8 bits)) init 0)
      val cmt_lane_paddr   = Vec.fill(4)(Reg(Bits(32 bits)) init 0)
      val cmt_lane_vaddr   = Vec.fill(4)(Reg(Bits(32 bits)) init 0)
      val cmt_lane_st_data = Vec.fill(4)(Reg(Bits(32 bits)) init 0)
      val cmt_csr_rstat_en = Reg(Bool()) init (False)
      val cmt_csr_data     = Reg(Bits(32 bits)) init (0)
      val cmt_wen          = Reg(Bool()) init (False)
      val cmt_wdest        = Reg(Bits(8 bits)) init (0)
      val cmt_wdata        = Reg(Bits(32 bits)) init (0)
      val cmt_pc           = Reg(Bits(32 bits)) init (0)
      val cmt_inst         = Reg(Bits(32 bits)) init (0)
      val cmt1_valid       = Reg(Bool()) init (False)
      val cmt1_wen         = Reg(Bool()) init (False)
      val cmt1_wdest       = Reg(Bits(8 bits)) init (0)
      val cmt1_wdata       = Reg(Bits(32 bits)) init (0)
      val cmt1_pc          = Reg(Bits(32 bits)) init (0)
      val cmt1_inst        = Reg(Bits(32 bits)) init (0)
      val cmt2_valid       = Reg(Bool()) init (False)
      val cmt2_wen         = Reg(Bool()) init (False)
      val cmt2_wdest       = Reg(Bits(8 bits)) init (0)
      val cmt2_wdata       = Reg(Bits(32 bits)) init (0)
      val cmt2_pc          = Reg(Bits(32 bits)) init (0)
      val cmt2_inst        = Reg(Bits(32 bits)) init (0)
      val cmt3_valid       = Reg(Bool()) init (False)
      val cmt3_wen         = Reg(Bool()) init (False)
      val cmt3_wdest       = Reg(Bits(8 bits)) init (0)
      val cmt3_wdata       = Reg(Bits(32 bits)) init (0)
      val cmt3_pc          = Reg(Bits(32 bits)) init (0)
      val cmt3_inst        = Reg(Bits(32 bits)) init (0)
      val cmt_excp_flush   = Reg(Bool()) init (False)
      val cmt_excp_pc      = Reg(Bits(32 bits)) init (0)
      val cmt_excp_inst    = Reg(Bits(32 bits)) init (0)
      val cmt_ertn         = Reg(Bool()) init (False)
      val cmt_csr_ecode    = Reg(Bits(6 bits)) init (0)
      val cmt_tlbfill_en   = Reg(Bool()) init (False)
      val cmt_tlbfill_index = Reg(Bits(5 bits)) init (0)
      val trap             = Reg(Bool()) init (False)
      val trap_code        = Reg(Bits(8 bits)) init (0)
      val cycleCnt         = Reg(Bits(64 bits)) init (0)
      val instrCnt         = Reg(Bits(64 bits)) init (0)

      val difftestCapture = new Area {
        when(!trap) {
          cmt_valid        := wb_stage.io.output.wb_valid_diff
          cmt_cnt_inst     := wb_stage.io.output.wb_cnt_inst_diff
          cmt_timer_64     := wb_stage.io.output.wb_timer_64_diff
          cmt_mem_index    := wb_stage.io.output.wb_mem_index_diff
          cmt_inst_ld_en   := wb_stage.io.output.wb_inst_ld_en_diff
          cmt_ld_paddr     := wb_stage.io.output.wb_ld_paddr_diff
          cmt_ld_vaddr     := wb_stage.io.output.wb_ld_vaddr_diff
          cmt_inst_st_en   := wb_stage.io.output.wb_inst_st_en_diff
          cmt_st_paddr     := wb_stage.io.output.wb_st_paddr_diff
          cmt_st_vaddr     := wb_stage.io.output.wb_st_vaddr_diff
          cmt_st_data      := wb_stage.io.output.wb_st_data_diff
          for (lane <- 0 until 4) {
            val laneCommitValid = if (lane == 0) wb_stage.io.output.real_valid
              else if (lane == 1) wb_stage.io.output.real_valid2
              else if (lane == 2) wb_stage.io.output.real_valid3
              else wb_stage.io.output.real_valid4
            val committedLane = wb_stage.io.output.packet.lanes(lane)
            cmt_lane_ld_en(lane) := Mux(laneCommitValid,
              committedLane.instLdEn, B(0, 8 bits))
            cmt_lane_st_en(lane) := Mux(laneCommitValid,
              committedLane.instStEn, B(0, 8 bits))
            cmt_lane_paddr(lane) := committedLane.memPaddr
            cmt_lane_vaddr(lane) := committedLane.memAddr
            cmt_lane_st_data(lane) := committedLane.memData
          }
          cmt_csr_rstat_en := wb_stage.io.output.wb_csr_rstat_en_diff
          cmt_csr_data     := wb_stage.io.output.wb_csr_data_diff
          cmt_wen          := wb_stage.io.output.debug_wb_rf_wen.orR
          cmt_wdest        := B(0, 3 bits) ## wb_stage.io.output.debug_wb_rf_wnum
          cmt_wdata        := wb_stage.io.output.debug_wb_rf_wdata
          cmt_pc           := wb_stage.io.output.debug_wb_pc
          cmt_inst         := wb_stage.io.output.debug_wb_inst
          cmt1_valid       := wb_stage.io.output.real_valid2
          cmt1_wen         := wb_stage.io.output.debug1_wb_rf_wen.orR
          cmt1_wdest       := B(0, 3 bits) ## wb_stage.io.output.debug1_wb_rf_wnum
          cmt1_wdata       := wb_stage.io.output.debug1_wb_rf_wdata
          cmt1_pc          := wb_stage.io.output.debug1_wb_pc
          cmt1_inst        := wb_stage.io.output.debug1_wb_inst
          cmt2_valid       := wb_stage.io.output.real_valid3
          cmt2_wen         := wb_stage.io.output.wb_to_rf_bus3(37)
          cmt2_wdest       := B(0, 3 bits) ## wb_stage.io.output.wb_to_rf_bus3(36 downto 32)
          cmt2_wdata       := wb_stage.io.output.wb_to_rf_bus3(31 downto 0)
          cmt2_pc          := wb_stage.io.output.packet.lanes(2).pc
          cmt2_inst        := wb_stage.io.output.packet.lanes(2).inst
          cmt3_valid       := wb_stage.io.output.real_valid4
          cmt3_wen         := wb_stage.io.output.wb_to_rf_bus4(37)
          cmt3_wdest       := B(0, 3 bits) ## wb_stage.io.output.wb_to_rf_bus4(36 downto 32)
          cmt3_wdata       := wb_stage.io.output.wb_to_rf_bus4(31 downto 0)
          cmt3_pc          := wb_stage.io.output.packet.lanes(3).pc
          cmt3_inst        := wb_stage.io.output.packet.lanes(3).inst
          cmt_excp_flush   := wb_stage.io.output.excp_flush
          cmt_excp_pc      := wb_stage.io.output.excp_pc_diff
          cmt_excp_inst    := wb_stage.io.output.excp_inst_diff
          cmt_ertn         := wb_stage.io.output.ertn_flush
          cmt_csr_ecode    := wb_stage.io.output.csr_ecode
          cmt_tlbfill_en   := wb_stage.io.output.tlbfill_en
          cmt_tlbfill_index := addr_trans.io.output.tlbfill_index
          trap             := False
          trap_code        := id_stage.io.output.rf_to_diff(10)(7 downto 0)
          cycleCnt         := (cycleCnt.asUInt + 1).asBits
          instrCnt         := 1
        }

      }

      val difftestInstrCommitConnect = new Area {
        val difftestInstrCommit = DifftestInstrCommit()
        difftestInstrCommit.io.input.clock          := io.input.aclk
        difftestInstrCommit.io.input.coreid         := B(0, 8 bits)
        difftestInstrCommit.io.input.index          := B(0, 8 bits)
        difftestInstrCommit.io.input.valid          := cmt_valid
        difftestInstrCommit.io.input.pc             := B(0, 32 bits) ## cmt_pc
        difftestInstrCommit.io.input.instr          := cmt_inst
        difftestInstrCommit.io.input.skip           := False
        difftestInstrCommit.io.input.is_TLBFILL     := cmt_tlbfill_en
        difftestInstrCommit.io.input.TLBFILL_index  := cmt_tlbfill_index
        difftestInstrCommit.io.input.is_CNTinst     := cmt_cnt_inst
        difftestInstrCommit.io.input.timer_64_value := cmt_timer_64
        difftestInstrCommit.io.input.wen            := cmt_wen
        difftestInstrCommit.io.input.wdest          := cmt_wdest
        difftestInstrCommit.io.input.wdata          := B(0, 32 bits) ## cmt_wdata
        difftestInstrCommit.io.input.csr_rstat      := cmt_csr_rstat_en
        difftestInstrCommit.io.input.csr_data       := cmt_csr_data

      }

      val difftestInstrCommit1Connect = new Area {
        val difftestInstrCommit1 = DifftestInstrCommit()
        difftestInstrCommit1.io.input.clock          := io.input.aclk
        difftestInstrCommit1.io.input.coreid         := B(0, 8 bits)
        difftestInstrCommit1.io.input.index          := B(1, 8 bits)
        difftestInstrCommit1.io.input.valid          := cmt1_valid
        difftestInstrCommit1.io.input.pc             := B(0, 32 bits) ## cmt1_pc
        difftestInstrCommit1.io.input.instr          := cmt1_inst
        difftestInstrCommit1.io.input.skip           := False
        difftestInstrCommit1.io.input.is_TLBFILL     := False
        difftestInstrCommit1.io.input.TLBFILL_index  := B(0, 5 bits)
        difftestInstrCommit1.io.input.is_CNTinst     := False
        difftestInstrCommit1.io.input.timer_64_value := B(0, 64 bits)
        difftestInstrCommit1.io.input.wen            := cmt1_wen
        difftestInstrCommit1.io.input.wdest          := cmt1_wdest
        difftestInstrCommit1.io.input.wdata          := B(0, 32 bits) ## cmt1_wdata
        difftestInstrCommit1.io.input.csr_rstat      := False
        difftestInstrCommit1.io.input.csr_data       := B(0, 32 bits)

      }

      val difftestInstrCommit2Connect = new Area {
        val difftestInstrCommit2 = DifftestInstrCommit()
        difftestInstrCommit2.io.input.clock          := io.input.aclk
        difftestInstrCommit2.io.input.coreid         := B(0, 8 bits)
        difftestInstrCommit2.io.input.index          := B(2, 8 bits)
        difftestInstrCommit2.io.input.valid          := cmt2_valid
        difftestInstrCommit2.io.input.pc             := B(0, 32 bits) ## cmt2_pc
        difftestInstrCommit2.io.input.instr          := cmt2_inst
        difftestInstrCommit2.io.input.skip           := False
        difftestInstrCommit2.io.input.is_TLBFILL     := False
        difftestInstrCommit2.io.input.TLBFILL_index  := B(0, 5 bits)
        difftestInstrCommit2.io.input.is_CNTinst     := False
        difftestInstrCommit2.io.input.timer_64_value := B(0, 64 bits)
        difftestInstrCommit2.io.input.wen            := cmt2_wen
        difftestInstrCommit2.io.input.wdest          := cmt2_wdest
        difftestInstrCommit2.io.input.wdata          := B(0, 32 bits) ## cmt2_wdata
        difftestInstrCommit2.io.input.csr_rstat      := False
        difftestInstrCommit2.io.input.csr_data       := B(0, 32 bits)
      }

      val difftestInstrCommit3Connect = new Area {
        val difftestInstrCommit3 = DifftestInstrCommit()
        difftestInstrCommit3.io.input.clock          := io.input.aclk
        difftestInstrCommit3.io.input.coreid         := B(0, 8 bits)
        difftestInstrCommit3.io.input.index          := B(3, 8 bits)
        difftestInstrCommit3.io.input.valid          := cmt3_valid
        difftestInstrCommit3.io.input.pc             := B(0, 32 bits) ## cmt3_pc
        difftestInstrCommit3.io.input.instr          := cmt3_inst
        difftestInstrCommit3.io.input.skip           := False
        difftestInstrCommit3.io.input.is_TLBFILL     := False
        difftestInstrCommit3.io.input.TLBFILL_index  := B(0, 5 bits)
        difftestInstrCommit3.io.input.is_CNTinst     := False
        difftestInstrCommit3.io.input.timer_64_value := B(0, 64 bits)
        difftestInstrCommit3.io.input.wen            := cmt3_wen
        difftestInstrCommit3.io.input.wdest          := cmt3_wdest
        difftestInstrCommit3.io.input.wdata          := B(0, 32 bits) ## cmt3_wdata
        difftestInstrCommit3.io.input.csr_rstat      := False
        difftestInstrCommit3.io.input.csr_data       := B(0, 32 bits)
      }

      val difftestExcpEventConnect = new Area {
        val difftestExcpEvent = DifftestExcpEvent()
        difftestExcpEvent.io.input.clock         := io.input.aclk
        difftestExcpEvent.io.input.coreid        := B(0, 8 bits)
        difftestExcpEvent.io.input.excp_valid    := cmt_excp_flush
        difftestExcpEvent.io.input.eret          := cmt_ertn
        difftestExcpEvent.io.input.intrNo        := B(0, 21 bits) ## u_csr.io.output.csr_estat_diff(12 downto 2)
        difftestExcpEvent.io.input.cause         := B(0, 26 bits) ## cmt_csr_ecode
        difftestExcpEvent.io.input.exceptionPC   := B(0, 32 bits) ## cmt_excp_pc
        difftestExcpEvent.io.input.exceptionInst := cmt_excp_inst

      }

      val difftestTrapEventConnect = new Area {
        val difftestTrapEvent = DifftestTrapEvent()
        difftestTrapEvent.io.input.clock    := io.input.aclk
        difftestTrapEvent.io.input.coreid   := B(0, 8 bits)
        difftestTrapEvent.io.input.valid    := trap
        difftestTrapEvent.io.input.code     := trap_code(2 downto 0)
        difftestTrapEvent.io.input.pc       := B(0, 32 bits) ## cmt_pc
        difftestTrapEvent.io.input.cycleCnt := cycleCnt
        difftestTrapEvent.io.input.instrCnt := instrCnt

      }

      val difftestStoreEventConnect = new Area {
        val difftestStoreEvent0 = DifftestStoreEvent()
        val difftestStoreEvent1 = DifftestStoreEvent()
        val difftestStoreEvent2 = DifftestStoreEvent()
        val difftestStoreEvent3 = DifftestStoreEvent()

        for ((event, lane) <- Seq(difftestStoreEvent0, difftestStoreEvent1,
          difftestStoreEvent2, difftestStoreEvent3).zipWithIndex) {
          event.io.input.clock      := io.input.aclk
          event.io.input.coreid     := B(0, 8 bits)
          event.io.input.storePAddr := B(0, 32 bits) ## cmt_lane_paddr(lane)
          event.io.input.storeVAddr := B(0, 32 bits) ## cmt_lane_vaddr(lane)
          event.io.input.storeData  := B(0, 32 bits) ## cmt_lane_st_data(lane)
        }

        difftestStoreEvent0.io.input.index := B(0, 8 bits)
        difftestStoreEvent0.io.input.valid := cmt_lane_st_en(0)
        difftestStoreEvent1.io.input.index := B(1, 8 bits)
        difftestStoreEvent1.io.input.valid := cmt_lane_st_en(1)
        difftestStoreEvent2.io.input.index := B(2, 8 bits)
        difftestStoreEvent2.io.input.valid := cmt_lane_st_en(2)
        difftestStoreEvent3.io.input.index := B(3, 8 bits)
        difftestStoreEvent3.io.input.valid := cmt_lane_st_en(3)

      }

      val difftestLoadEventConnect = new Area {
        val difftestLoadEvent0 = DifftestLoadEvent()
        val difftestLoadEvent1 = DifftestLoadEvent()
        val difftestLoadEvent2 = DifftestLoadEvent()
        val difftestLoadEvent3 = DifftestLoadEvent()

        for ((event, lane) <- Seq(difftestLoadEvent0, difftestLoadEvent1,
          difftestLoadEvent2, difftestLoadEvent3).zipWithIndex) {
          event.io.input.clock := io.input.aclk
          event.io.input.coreid := B(0, 8 bits)
          event.io.input.paddr  := B(0, 32 bits) ## cmt_lane_paddr(lane)
          event.io.input.vaddr  := B(0, 32 bits) ## cmt_lane_vaddr(lane)
        }

        difftestLoadEvent0.io.input.index := B(0, 8 bits)
        difftestLoadEvent0.io.input.valid := cmt_lane_ld_en(0)
        difftestLoadEvent1.io.input.index := B(1, 8 bits)
        difftestLoadEvent1.io.input.valid := cmt_lane_ld_en(1)
        difftestLoadEvent2.io.input.index := B(2, 8 bits)
        difftestLoadEvent2.io.input.valid := cmt_lane_ld_en(2)
        difftestLoadEvent3.io.input.index := B(3, 8 bits)
        difftestLoadEvent3.io.input.valid := cmt_lane_ld_en(3)

      }

      val difftestCSRRegStateConnect = new Area {
        val difftestCSRRegState = DifftestCSRRegState()
        difftestCSRRegState.io.input.clock     := io.input.aclk
        difftestCSRRegState.io.input.coreid    := B(0, 8 bits)
        difftestCSRRegState.io.input.crmd      := B(0, 32 bits) ## u_csr.io.output.csr_crmd_diff
        difftestCSRRegState.io.input.prmd      := B(0, 32 bits) ## u_csr.io.output.csr_prmd_diff
        difftestCSRRegState.io.input.euen      := B(0, 64 bits)
        difftestCSRRegState.io.input.ecfg      := B(0, 32 bits) ## u_csr.io.output.csr_ectl_diff
        difftestCSRRegState.io.input.estat     := B(0, 32 bits) ## u_csr.io.output.csr_estat_diff
        difftestCSRRegState.io.input.era       := B(0, 32 bits) ## u_csr.io.output.csr_era_diff
        difftestCSRRegState.io.input.badv      := B(0, 32 bits) ## u_csr.io.output.csr_badv_diff
        difftestCSRRegState.io.input.eentry    := B(0, 32 bits) ## u_csr.io.output.csr_eentry_diff
        difftestCSRRegState.io.input.tlbidx    := B(0, 32 bits) ## u_csr.io.output.csr_tlbidx_diff
        difftestCSRRegState.io.input.tlbehi    := B(0, 32 bits) ## u_csr.io.output.csr_tlbehi_diff
        difftestCSRRegState.io.input.tlbelo0   := B(0, 32 bits) ## u_csr.io.output.csr_tlbelo0_diff
        difftestCSRRegState.io.input.tlbelo1   := B(0, 32 bits) ## u_csr.io.output.csr_tlbelo1_diff
        difftestCSRRegState.io.input.asid      := B(0, 32 bits) ## u_csr.io.output.csr_asid_diff
        difftestCSRRegState.io.input.pgdl      := B(0, 32 bits) ## u_csr.io.output.csr_pgdl_diff
        difftestCSRRegState.io.input.pgdh      := B(0, 32 bits) ## u_csr.io.output.csr_pgdh_diff
        difftestCSRRegState.io.input.save0     := B(0, 32 bits) ## u_csr.io.output.csr_save0_diff
        difftestCSRRegState.io.input.save1     := B(0, 32 bits) ## u_csr.io.output.csr_save1_diff
        difftestCSRRegState.io.input.save2     := B(0, 32 bits) ## u_csr.io.output.csr_save2_diff
        difftestCSRRegState.io.input.save3     := B(0, 32 bits) ## u_csr.io.output.csr_save3_diff
        difftestCSRRegState.io.input.tid       := B(0, 32 bits) ## u_csr.io.output.csr_tid_diff
        difftestCSRRegState.io.input.tcfg      := B(0, 32 bits) ## u_csr.io.output.csr_tcfg_diff
        difftestCSRRegState.io.input.tval      := B(0, 32 bits) ## u_csr.io.output.csr_tval_diff
        difftestCSRRegState.io.input.ticlr     := B(0, 32 bits) ## u_csr.io.output.csr_ticlr_diff
        difftestCSRRegState.io.input.llbctl    := B(0, 32 bits) ## u_csr.io.output.csr_llbctl_diff
        difftestCSRRegState.io.input.tlbrentry := B(0, 32 bits) ## u_csr.io.output.csr_tlbrentry_diff
        difftestCSRRegState.io.input.dmw0      := B(0, 32 bits) ## u_csr.io.output.csr_dmw0_diff
        difftestCSRRegState.io.input.dmw1      := B(0, 32 bits) ## u_csr.io.output.csr_dmw1_diff

      }

      val difftestGRegStateConnect = new Area {
        val difftestGRegState = DifftestGRegState()
        difftestGRegState.io.input.clock  := io.input.aclk
        difftestGRegState.io.input.coreid := B(0, 8 bits)
        difftestGRegState.io.input.gpr_0  := B(0, 64 bits)
        difftestGRegState.io.input.gpr_1  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(1)
        difftestGRegState.io.input.gpr_2  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(2)
        difftestGRegState.io.input.gpr_3  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(3)
        difftestGRegState.io.input.gpr_4  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(4)
        difftestGRegState.io.input.gpr_5  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(5)
        difftestGRegState.io.input.gpr_6  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(6)
        difftestGRegState.io.input.gpr_7  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(7)
        difftestGRegState.io.input.gpr_8  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(8)
        difftestGRegState.io.input.gpr_9  := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(9)
        difftestGRegState.io.input.gpr_10 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(10)
        difftestGRegState.io.input.gpr_11 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(11)
        difftestGRegState.io.input.gpr_12 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(12)
        difftestGRegState.io.input.gpr_13 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(13)
        difftestGRegState.io.input.gpr_14 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(14)
        difftestGRegState.io.input.gpr_15 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(15)
        difftestGRegState.io.input.gpr_16 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(16)
        difftestGRegState.io.input.gpr_17 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(17)
        difftestGRegState.io.input.gpr_18 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(18)
        difftestGRegState.io.input.gpr_19 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(19)
        difftestGRegState.io.input.gpr_20 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(20)
        difftestGRegState.io.input.gpr_21 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(21)
        difftestGRegState.io.input.gpr_22 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(22)
        difftestGRegState.io.input.gpr_23 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(23)
        difftestGRegState.io.input.gpr_24 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(24)
        difftestGRegState.io.input.gpr_25 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(25)
        difftestGRegState.io.input.gpr_26 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(26)
        difftestGRegState.io.input.gpr_27 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(27)
        difftestGRegState.io.input.gpr_28 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(28)
        difftestGRegState.io.input.gpr_29 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(29)
        difftestGRegState.io.input.gpr_30 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(30)
        difftestGRegState.io.input.gpr_31 := B(0, 32 bits) ## id_stage.io.output.rf_to_diff(31)

      }

    }

    // ------------------------------------------------------------- top io
    val topAxiOutputConnect = new Area {
      io.output.arid    := axi_bridge.io.output.arid
      io.output.araddr  := axi_bridge.io.output.araddr
      io.output.arlen   := axi_bridge.io.output.arlen
      io.output.arsize  := axi_bridge.io.output.arsize
      io.output.arburst := axi_bridge.io.output.arburst
      io.output.arlock  := axi_bridge.io.output.arlock
      io.output.arcache := axi_bridge.io.output.arcache
      io.output.arprot  := axi_bridge.io.output.arprot
      io.output.arvalid := axi_bridge.io.output.arvalid
      io.output.rready  := axi_bridge.io.output.rready
      io.output.awid    := axi_bridge.io.output.awid
      io.output.awaddr  := axi_bridge.io.output.awaddr
      io.output.awlen   := axi_bridge.io.output.awlen
      io.output.awsize  := axi_bridge.io.output.awsize
      io.output.awburst := axi_bridge.io.output.awburst
      io.output.awlock  := axi_bridge.io.output.awlock
      io.output.awcache := axi_bridge.io.output.awcache
      io.output.awprot  := axi_bridge.io.output.awprot
      io.output.awvalid := axi_bridge.io.output.awvalid
      io.output.wid     := axi_bridge.io.output.wid
      io.output.wdata   := axi_bridge.io.output.wdata
      io.output.wstrb   := axi_bridge.io.output.wstrb
      io.output.wlast   := axi_bridge.io.output.wlast
      io.output.wvalid  := axi_bridge.io.output.wvalid
      io.output.bready  := axi_bridge.io.output.bready

    }

    val topDebugOutputConnect = new Area {
      io.output.wb_valid := wb_stage.io.output.debug_ws_valid
      io.output.rf_rdata := id_stage.io.output.debug_rf_rdata1

      io.output.debug0_wb_pc       := wb_stage.io.output.debug_wb_pc
      io.output.debug0_wb_rf_wen   := wb_stage.io.output.debug_wb_rf_wen
      io.output.debug0_wb_rf_wnum  := wb_stage.io.output.debug_wb_rf_wnum
      io.output.debug0_wb_rf_wdata := wb_stage.io.output.debug_wb_rf_wdata
      io.output.debug0_wb_inst     := wb_stage.io.output.debug_wb_inst
      io.output.debug1_wb_pc       := wb_stage.io.output.debug1_wb_pc
      io.output.debug1_wb_rf_wen   := wb_stage.io.output.debug1_wb_rf_wen
      io.output.debug1_wb_rf_wnum  := wb_stage.io.output.debug1_wb_rf_wnum
      io.output.debug1_wb_rf_wdata := wb_stage.io.output.debug1_wb_rf_wdata
      io.output.debug1_wb_inst     := wb_stage.io.output.debug1_wb_inst
    }
  }
}
