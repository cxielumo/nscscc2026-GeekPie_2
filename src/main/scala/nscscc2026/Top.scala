package nscscc2026

import spinal.core._

/** SpinalHDL port of openLA500 mycpu_top.v - chiplab core_top interface. */
case class Top() extends Component {
  setDefinitionName("core_top")
  noIoPrefix()

  val io = new Bundle {
    val aclk    = in  Bool()
    val aresetn = in  Bool()
    val intrpt  = in  Bits(8 bits)

    val arid    = out Bits(4 bits)
    val araddr  = out Bits(32 bits)
    val arlen   = out Bits(8 bits)
    val arsize  = out Bits(3 bits)
    val arburst = out Bits(2 bits)
    val arlock  = out Bits(2 bits)
    val arcache = out Bits(4 bits)
    val arprot  = out Bits(3 bits)
    val arvalid = out Bool()
    val arready = in  Bool()

    val rid    = in  Bits(4 bits)
    val rdata  = in  Bits(32 bits)
    val rresp  = in  Bits(2 bits)
    val rlast  = in  Bool()
    val rvalid = in  Bool()
    val rready = out Bool()

    val awid    = out Bits(4 bits)
    val awaddr  = out Bits(32 bits)
    val awlen   = out Bits(8 bits)
    val awsize  = out Bits(3 bits)
    val awburst = out Bits(2 bits)
    val awlock  = out Bits(2 bits)
    val awcache = out Bits(4 bits)
    val awprot  = out Bits(3 bits)
    val awvalid = out Bool()
    val awready = in  Bool()

    val wid    = out Bits(4 bits)
    val wdata  = out Bits(32 bits)
    val wstrb  = out Bits(4 bits)
    val wlast  = out Bool()
    val wvalid = out Bool()
    val wready = in  Bool()

    val bid    = in  Bits(4 bits)
    val bresp  = in  Bits(2 bits)
    val bvalid = in  Bool()
    val bready = out Bool()

    val break_point = in  Bool()
    val infor_flag  = in  Bool()
    val reg_num     = in  Bits(5 bits)
    val wb_valid    = out Bool()
    val rf_rdata    = out Bits(32 bits)

    val debug0_wb_pc       = out Bits(32 bits)
    val debug0_wb_rf_wen   = out Bits(4 bits)
    val debug0_wb_rf_wnum  = out Bits(5 bits)
    val debug0_wb_rf_wdata = out Bits(32 bits)
    val debug0_wb_inst     = out Bits(32 bits)
    val debug1_wb_pc       = out Bits(32 bits)
    val debug1_wb_rf_wen   = out Bits(4 bits)
    val debug1_wb_rf_wnum  = out Bits(5 bits)
    val debug1_wb_rf_wdata = out Bits(32 bits)
    val debug1_wb_inst     = out Bits(32 bits)
  }

  // mycpu_top.v: reg reset; always @(posedge aclk) reset <= ~aresetn;
  val rawCd = ClockDomain(
    clock = io.aclk,
    config = ClockDomainConfig(clockEdge = RISING, resetKind = BOOT)
  )
  val resetGen = new ClockingArea(rawCd) {
    val reset = RegNext(!io.aresetn)
  }
  val cpuCd = ClockDomain(
    clock = io.aclk,
    reset = resetGen.reset,
    config = ClockDomainConfig(
      clockEdge = RISING,
      resetKind = SYNC,
      resetActiveLevel = HIGH
    )
  )

  val core = new ClockingArea(cpuCd) {
    val if_stage     = IfStage()
    val id_stage     = IdStage()
    val exe_stage    = ExeStage()
    val u_div        = Div()
    val u_mul        = Mul()
    val mem_stage    = MemStage()
    val wb_stage     = WbStage()
    val u_csr        = Csr(CpuDefs.TLBNUM)
    val axi_bridge   = AxiBridge()
    val addr_trans   = AddrTrans(CpuDefs.TLBNUM)
    val icache       = ICache()
    val dcache       = DCache()
    val btb          = Btb()
    val perf_counter = PerfCounter()

    // ------------------------------------------------------------------ IF
    if_stage.io.id_allowin      := id_stage.io.id_allowin
    if_stage.io.br_bus          := exe_stage.io.br_bus
    if_stage.io.excp_flush      := wb_stage.io.excp_flush
    if_stage.io.ertn_flush      := wb_stage.io.ertn_flush
    if_stage.io.refetch_flush   := wb_stage.io.refetch_flush
    if_stage.io.icacop_flush    := wb_stage.io.icacop_flush
    if_stage.io.wb_pc           := wb_stage.io.csr_era
    if_stage.io.csr_eentry      := u_csr.io.eentry_out
    if_stage.io.csr_era         := u_csr.io.era_out
    if_stage.io.excp_tlbrefill  := wb_stage.io.excp_tlbrefill
    if_stage.io.csr_tlbrentry   := u_csr.io.tlbrentry_out
    if_stage.io.has_int         := u_csr.io.has_int
    if_stage.io.idle_flush      := wb_stage.io.idle_flush
    if_stage.io.inst_addr_ok    := icache.io.addr_ok
    if_stage.io.inst_data_ok    := icache.io.data_ok
    if_stage.io.icache_miss     := icache.io.cache_miss
    if_stage.io.inst_rdata      := icache.io.rdata
    if_stage.io.inst_rdata_next := icache.io.rdata_next
    if_stage.io.inst_rdata_next_valid := icache.io.rdata_next_valid
    if_stage.io.csr_pg          := u_csr.io.pg_out
    if_stage.io.csr_da          := u_csr.io.da_out
    if_stage.io.csr_dmw0        := u_csr.io.dmw0_out
    if_stage.io.csr_dmw1        := u_csr.io.dmw1_out
    if_stage.io.csr_plv         := u_csr.io.plv_out
    if_stage.io.csr_datf        := u_csr.io.datf_out
    if_stage.io.disable_cache   := u_csr.io.disable_cache_out
    if_stage.io.btb_ret_pc      := btb.io.ret_pc
    if_stage.io.btb_taken       := btb.io.taken
    if_stage.io.btb_en          := btb.io.ret_en
    if_stage.io.btb_index       := btb.io.ret_index
    if_stage.io.inst_tlb_found  := addr_trans.io.inst_tlb_found
    if_stage.io.inst_tlb_v      := addr_trans.io.inst_tlb_v
    if_stage.io.inst_tlb_d      := addr_trans.io.inst_tlb_d
    if_stage.io.inst_tlb_mat    := addr_trans.io.inst_tlb_mat
    if_stage.io.inst_tlb_plv    := addr_trans.io.inst_tlb_plv

    // ------------------------------------------------------------------ ID
    id_stage.io.exe_allowin           := exe_stage.io.exe_allowin
    id_stage.io.br_flush             := exe_stage.io.br_bus(32)
    id_stage.io.if_to_id_valid       := if_stage.io.if_to_id_valid
    id_stage.io.if_to_id_bus         := if_stage.io.if_to_id_bus
    id_stage.io.exe_to_id_forward_bus := exe_stage.io.exe_to_id_forward_bus
    id_stage.io.mem_to_id_forward_bus := mem_stage.io.mem_to_id_forward_bus
    id_stage.io.exe_slot1_to_id_forward_bus := exe_stage.io.exe_slot1_to_id_forward_bus
    id_stage.io.mem_slot1_to_id_forward_bus := mem_stage.io.mem_slot1_to_id_forward_bus
    id_stage.io.excp_flush           := wb_stage.io.excp_flush
    id_stage.io.ertn_flush           := wb_stage.io.ertn_flush
    id_stage.io.refetch_flush        := wb_stage.io.refetch_flush
    id_stage.io.icacop_flush         := wb_stage.io.icacop_flush
    id_stage.io.idle_flush           := wb_stage.io.idle_flush
    id_stage.io.exe_tlb_inst_stall    := exe_stage.io.tlb_inst_stall
    id_stage.io.mem_tlb_inst_stall    := mem_stage.io.tlb_inst_stall
    id_stage.io.wb_tlb_inst_stall    := wb_stage.io.tlb_inst_stall
    id_stage.io.has_int              := u_csr.io.has_int
    id_stage.io.rd_csr_data          := u_csr.io.rd_data
    id_stage.io.csr_plv              := u_csr.io.plv_out
    id_stage.io.timer_64             := u_csr.io.timer_64_out
    id_stage.io.csr_tid              := u_csr.io.tid_out
    id_stage.io.id_llbit             := u_csr.io.llbit_out
    id_stage.io.exe_to_id_valid       := exe_stage.io.exe_to_id_valid
    id_stage.io.mem_to_id_valid       := mem_stage.io.mem_to_id_valid
    id_stage.io.wb_to_id_valid       := wb_stage.io.wb_to_id_valid
    id_stage.io.write_buffer_empty   := axi_bridge.io.write_buffer_empty
    id_stage.io.dcache_empty         := dcache.io.dcache_empty
    id_stage.io.infor_flag           := io.infor_flag
    id_stage.io.reg_num              := io.reg_num
    id_stage.io.wb_to_rf_bus         := wb_stage.io.wb_to_rf_bus
    id_stage.io.wb_to_rf_bus2        := wb_stage.io.wb_to_rf_bus2

    // ------------------------------------------------------------------ EX
    exe_stage.io.mem_allowin     := mem_stage.io.mem_allowin
    exe_stage.io.id_to_exe_valid := id_stage.io.id_to_exe_valid
    exe_stage.io.id_to_exe_bus   := id_stage.io.id_to_exe_bus
    exe_stage.io.id_slot1_valid := id_stage.io.id_slot1_issue_valid
    exe_stage.io.id_slot1_alu_op := id_stage.io.id_slot1_alu_op
    exe_stage.io.id_slot1_src1   := id_stage.io.id_slot1_src1
    exe_stage.io.id_slot1_src2   := id_stage.io.id_slot1_src2
    exe_stage.io.id_slot1_gr_we  := id_stage.io.id_slot1_gr_we
    exe_stage.io.id_slot1_dest   := id_stage.io.id_slot1_dest
    exe_stage.io.id_slot1_inst   := id_stage.io.id_slot1_inst
    exe_stage.io.id_slot1_pc     := id_stage.io.id_slot1_pc
    exe_stage.io.div_complete   := u_div.io.complete
    exe_stage.io.excp_flush     := wb_stage.io.excp_flush
    exe_stage.io.ertn_flush     := wb_stage.io.ertn_flush
    exe_stage.io.refetch_flush  := wb_stage.io.refetch_flush
    exe_stage.io.icacop_flush   := wb_stage.io.icacop_flush
    exe_stage.io.idle_flush     := wb_stage.io.idle_flush
    exe_stage.io.icache_unbusy  := icache.io.icache_unbusy
    exe_stage.io.data_addr_ok   := dcache.io.addr_ok
    exe_stage.io.csr_vppn       := u_csr.io.vppn_out
    exe_stage.io.mem_wr_tlbehi   := mem_stage.io.mem_wr_tlbehi
    exe_stage.io.mem_flush       := mem_stage.io.mem_flush

    u_div.io.div        := exe_stage.io.exe_div_enable
    u_div.io.div_signed := exe_stage.io.exe_mul_div_sign
    u_div.io.x          := exe_stage.io.exe_rj_value
    u_div.io.y          := exe_stage.io.exe_rkd_value

    u_mul.io.mul_signed := exe_stage.io.exe_mul_div_sign
    u_mul.io.x          := exe_stage.io.exe_rj_value
    u_mul.io.y          := exe_stage.io.exe_rkd_value

    // ----------------------------------------------------------------- MEM
    mem_stage.io.wb_allowin          := wb_stage.io.wb_allowin
    mem_stage.io.exe_to_mem_valid      := exe_stage.io.exe_to_mem_valid
    mem_stage.io.exe_to_mem_bus        := exe_stage.io.exe_to_mem_bus
    mem_stage.io.exe_slot1_to_mem_bus  := exe_stage.io.exe_slot1_to_mem_bus
    mem_stage.io.div_result          := u_div.io.s
    mem_stage.io.mod_result          := u_div.io.r
    mem_stage.io.mul_result          := u_mul.io.result
    mem_stage.io.excp_flush          := wb_stage.io.excp_flush
    mem_stage.io.ertn_flush          := wb_stage.io.ertn_flush
    mem_stage.io.refetch_flush       := wb_stage.io.refetch_flush
    mem_stage.io.icacop_flush        := wb_stage.io.icacop_flush
    mem_stage.io.idle_flush          := wb_stage.io.idle_flush
    mem_stage.io.data_data_ok        := dcache.io.data_ok
    mem_stage.io.dcache_miss         := dcache.io.cache_miss
    mem_stage.io.data_rdata          := dcache.io.rdata
    mem_stage.io.csr_pg              := u_csr.io.pg_out
    mem_stage.io.csr_da              := u_csr.io.da_out
    mem_stage.io.csr_dmw0            := u_csr.io.dmw0_out
    mem_stage.io.csr_dmw1            := u_csr.io.dmw1_out
    mem_stage.io.csr_plv             := u_csr.io.plv_out
    mem_stage.io.csr_datm            := u_csr.io.datm_out
    mem_stage.io.disable_cache       := u_csr.io.disable_cache_out
    mem_stage.io.lladdr              := u_csr.io.lladdr_out
    mem_stage.io.data_index_diff     := addr_trans.io.data_index
    mem_stage.io.data_tag_diff       := addr_trans.io.data_tag
    mem_stage.io.data_offset_diff    := addr_trans.io.data_offset
    mem_stage.io.data_tlb_found      := addr_trans.io.data_tlb_found
    mem_stage.io.data_tlb_index      := addr_trans.io.data_tlb_index
    mem_stage.io.data_tlb_v          := addr_trans.io.data_tlb_v
    mem_stage.io.data_tlb_d          := addr_trans.io.data_tlb_d
    mem_stage.io.data_tlb_mat        := addr_trans.io.data_tlb_mat
    mem_stage.io.data_tlb_plv        := addr_trans.io.data_tlb_plv
    mem_stage.io.data_tlb_ppn        := addr_trans.io.data_tag

    // ------------------------------------------------------------------ WB
    wb_stage.io.mem_to_wb_valid    := mem_stage.io.mem_to_wb_valid
    wb_stage.io.mem_to_wb_bus      := mem_stage.io.mem_to_wb_bus
    wb_stage.io.mem_slot1_to_wb_bus := mem_stage.io.mem_slot1_to_wb_bus
    wb_stage.io.debug_break_point := io.break_point

    // ----------------------------------------------------------------- CSR
    u_csr.io.rd_addr        := id_stage.io.rd_csr_addr
    u_csr.io.csr_wr_en      := wb_stage.io.csr_wr_en
    u_csr.io.wr_addr        := wb_stage.io.wr_csr_addr
    u_csr.io.wr_data        := wb_stage.io.wr_csr_data
    u_csr.io.interrupt      := io.intrpt
    u_csr.io.excp_flush     := wb_stage.io.excp_flush
    u_csr.io.ertn_flush     := wb_stage.io.ertn_flush
    u_csr.io.era_in         := wb_stage.io.csr_era
    u_csr.io.esubcode_in    := wb_stage.io.csr_esubcode
    u_csr.io.ecode_in       := wb_stage.io.csr_ecode
    u_csr.io.va_error_in    := wb_stage.io.va_error
    u_csr.io.bad_va_in      := wb_stage.io.bad_va
    u_csr.io.tlbsrch_en     := wb_stage.io.tlbsrch_en
    u_csr.io.tlbsrch_found  := wb_stage.io.tlbsrch_found
    u_csr.io.tlbsrch_index  := wb_stage.io.tlbsrch_index
    u_csr.io.excp_tlbrefill := wb_stage.io.excp_tlbrefill
    u_csr.io.excp_tlb       := wb_stage.io.excp_tlb
    u_csr.io.excp_tlb_vppn  := wb_stage.io.excp_tlb_vppn
    u_csr.io.llbit_in       := wb_stage.io.wb_llbit
    u_csr.io.llbit_set_in   := wb_stage.io.wb_llbit_set
    u_csr.io.lladdr_in      := wb_stage.io.wb_lladdr
    u_csr.io.lladdr_set_in  := wb_stage.io.wb_lladdr_set
    u_csr.io.tlbrd_en       := wb_stage.io.tlbrd_en
    u_csr.io.tlbehi_in      := addr_trans.io.tlbehi_out
    u_csr.io.tlbelo0_in     := addr_trans.io.tlbelo0_out
    u_csr.io.tlbelo1_in     := addr_trans.io.tlbelo1_out
    u_csr.io.tlbidx_in      := addr_trans.io.tlbidx_out
    u_csr.io.asid_in        := addr_trans.io.asid_out

    // ---------------------------------------------------------- addr trans
    addr_trans.io.asid               := u_csr.io.asid_out
    addr_trans.io.inst_addr_trans_en := if_stage.io.inst_addr_trans_en
    addr_trans.io.data_addr_trans_en := mem_stage.io.data_addr_trans_en
    addr_trans.io.inst_fetch         := if_stage.io.fetch_en
    addr_trans.io.inst_vaddr         := if_stage.io.inst_addr
    addr_trans.io.inst_dmw0_en       := if_stage.io.dmw0_en
    addr_trans.io.inst_dmw1_en       := if_stage.io.dmw1_en
    addr_trans.io.data_fetch         := exe_stage.io.data_fetch
    addr_trans.io.data_vaddr         := exe_stage.io.data_addr
    addr_trans.io.data_dmw0_en       := mem_stage.io.dmw0_en
    addr_trans.io.data_dmw1_en       := mem_stage.io.dmw1_en
    addr_trans.io.cacop_op_mode_di   := mem_stage.io.cacop_op_mode_di
    addr_trans.io.tlbfill_en         := wb_stage.io.tlbfill_en
    addr_trans.io.tlbwr_en           := wb_stage.io.tlbwr_en
    addr_trans.io.rand_index         := u_csr.io.rand_index
    addr_trans.io.tlbehi_in          := u_csr.io.tlbehi_out
    addr_trans.io.tlbelo0_in         := u_csr.io.tlbelo0_out
    addr_trans.io.tlbelo1_in         := u_csr.io.tlbelo1_out
    addr_trans.io.tlbidx_in          := u_csr.io.tlbidx_out
    addr_trans.io.ecode_in           := u_csr.io.ecode_out
    addr_trans.io.invtlb_en          := wb_stage.io.invtlb_en
    addr_trans.io.invtlb_asid        := wb_stage.io.invtlb_asid
    addr_trans.io.invtlb_vpn         := wb_stage.io.invtlb_vpn
    addr_trans.io.invtlb_op          := wb_stage.io.invtlb_op
    addr_trans.io.csr_dmw0           := u_csr.io.dmw0_out
    addr_trans.io.csr_dmw1           := u_csr.io.dmw1_out
    addr_trans.io.csr_da             := u_csr.io.da_out
    addr_trans.io.csr_pg             := u_csr.io.pg_out

    // -------------------------------------------------------------- icache
    icache.io.valid                := if_stage.io.inst_valid
    icache.io.op                   := if_stage.io.inst_op
    icache.io.index                := addr_trans.io.inst_index
    icache.io.tag                  := addr_trans.io.inst_tag
    icache.io.offset               := addr_trans.io.inst_offset
    icache.io.wstrb                := if_stage.io.inst_wstrb
    icache.io.wdata                := if_stage.io.inst_wdata
    icache.io.uncache_en           := if_stage.io.inst_uncache_en
    icache.io.icacop_op_en         := exe_stage.io.icacop_op_en
    icache.io.cacop_op_mode        := exe_stage.io.cacop_op_mode
    icache.io.cacop_op_addr_index  := addr_trans.io.data_index
    icache.io.cacop_op_addr_tag    := addr_trans.io.data_tag
    icache.io.cacop_op_addr_offset := addr_trans.io.data_offset
    icache.io.tlb_excp_cancel_req  := if_stage.io.tlb_excp_cancel_req
    icache.io.rd_rdy               := axi_bridge.io.inst_rd_rdy
    icache.io.ret_valid            := axi_bridge.io.inst_ret_valid
    icache.io.ret_last             := axi_bridge.io.inst_ret_last
    icache.io.ret_data             := axi_bridge.io.inst_ret_data
    icache.io.wr_rdy               := axi_bridge.io.inst_wr_rdy

    // -------------------------------------------------------------- dcache
    dcache.io.valid               := exe_stage.io.data_valid
    dcache.io.op                  := exe_stage.io.data_op
    dcache.io.size                := exe_stage.io.data_size
    dcache.io.index               := addr_trans.io.data_index
    dcache.io.tag                 := addr_trans.io.data_tag
    dcache.io.offset              := addr_trans.io.data_offset
    dcache.io.wstrb               := exe_stage.io.data_wstrb
    dcache.io.wdata               := exe_stage.io.data_wdata
    dcache.io.uncache_en          := mem_stage.io.data_uncache_en
    dcache.io.dcacop_op_en        := exe_stage.io.dcacop_op_en
    dcache.io.cacop_op_mode       := exe_stage.io.cacop_op_mode
    dcache.io.preld_hint          := exe_stage.io.preld_hint
    dcache.io.preld_en            := exe_stage.io.preld_en
    dcache.io.tlb_excp_cancel_req := mem_stage.io.tlb_excp_cancel_req
    dcache.io.sc_cancel_req       := mem_stage.io.sc_cancel_req
    dcache.io.rd_rdy              := axi_bridge.io.data_rd_rdy
    dcache.io.ret_valid           := axi_bridge.io.data_ret_valid
    dcache.io.ret_last            := axi_bridge.io.data_ret_last
    dcache.io.ret_data            := axi_bridge.io.data_ret_data
    dcache.io.wr_rdy              := axi_bridge.io.data_wr_rdy

    // ----------------------------------------------------------------- btb
    btb.io.fetch_pc      := if_stage.io.fetch_pc
    btb.io.fetch_en      := if_stage.io.fetch_en
    btb.io.operate_en    := exe_stage.io.btb_operate_en
    btb.io.operate_pc    := exe_stage.io.btb_operate_pc
    btb.io.operate_index := exe_stage.io.btb_operate_index
    btb.io.pop_ras       := exe_stage.io.btb_pop_ras
    btb.io.push_ras      := exe_stage.io.btb_push_ras
    btb.io.add_entry     := exe_stage.io.btb_add_entry
    btb.io.delete_entry  := exe_stage.io.btb_delete_entry
    btb.io.pre_error     := exe_stage.io.btb_pre_error
    btb.io.pre_right     := exe_stage.io.btb_pre_right
    btb.io.target_error  := exe_stage.io.btb_target_error
    btb.io.right_orien   := exe_stage.io.btb_right_orien
    btb.io.right_target  := exe_stage.io.btb_right_target

    // ---------------------------------------------------------- axi bridge
    axi_bridge.io.arready := io.arready
    axi_bridge.io.rid     := io.rid
    axi_bridge.io.rdata   := io.rdata
    axi_bridge.io.rresp   := io.rresp
    axi_bridge.io.rlast   := io.rlast
    axi_bridge.io.rvalid  := io.rvalid
    axi_bridge.io.awready := io.awready
    axi_bridge.io.wready  := io.wready
    axi_bridge.io.bid     := io.bid
    axi_bridge.io.bresp   := io.bresp
    axi_bridge.io.bvalid  := io.bvalid

    axi_bridge.io.inst_rd_req   := icache.io.rd_req
    axi_bridge.io.inst_rd_type  := icache.io.rd_type
    axi_bridge.io.inst_rd_addr  := icache.io.rd_addr
    axi_bridge.io.inst_wr_req   := icache.io.wr_req
    axi_bridge.io.inst_wr_type  := icache.io.wr_type
    axi_bridge.io.inst_wr_addr  := icache.io.wr_addr
    axi_bridge.io.inst_wr_wstrb := icache.io.wr_wstrb
    axi_bridge.io.inst_wr_data  := icache.io.wr_data
    axi_bridge.io.data_rd_req   := dcache.io.rd_req
    axi_bridge.io.data_rd_type  := dcache.io.rd_type
    axi_bridge.io.data_rd_addr  := dcache.io.rd_addr
    axi_bridge.io.data_wr_req   := dcache.io.wr_req
    axi_bridge.io.data_wr_type  := dcache.io.wr_type
    axi_bridge.io.data_wr_addr  := dcache.io.wr_addr
    axi_bridge.io.data_wr_wstrb := dcache.io.wr_wstrb
    axi_bridge.io.data_wr_data  := dcache.io.wr_data

    // -------------------------------------------------------- perf counter
    perf_counter.io.commit_inst  := wb_stage.io.real_valid
    perf_counter.io.commit_inst2 := wb_stage.io.real_valid2
    perf_counter.io.br_inst      := wb_stage.io.real_br_inst
    perf_counter.io.icache_miss  := wb_stage.io.real_icache_miss
    perf_counter.io.dcache_miss  := wb_stage.io.real_dcache_miss
    perf_counter.io.mem_inst     := wb_stage.io.real_mem_inst
    perf_counter.io.br_pre       := wb_stage.io.real_br_pre
    perf_counter.io.br_pre_error := wb_stage.io.real_br_pre_error

    // ------------------------------------------------------------ difftest
    val cmt_valid        = Reg(Bool()) init (False)
    val cmt_cnt_inst     = Reg(Bool()) init (False)
    val cmt_timer_64     = Reg(Bits(64 bits)) init (0)
    val cmt_inst_ld_en   = Reg(Bits(8 bits)) init (0)
    val cmt_ld_paddr     = Reg(Bits(32 bits)) init (0)
    val cmt_ld_vaddr     = Reg(Bits(32 bits)) init (0)
    val cmt_inst_st_en   = Reg(Bits(8 bits)) init (0)
    val cmt_st_paddr     = Reg(Bits(32 bits)) init (0)
    val cmt_st_vaddr     = Reg(Bits(32 bits)) init (0)
    val cmt_st_data      = Reg(Bits(32 bits)) init (0)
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
    val cmt_excp_flush   = Reg(Bool()) init (False)
    val cmt_ertn         = Reg(Bool()) init (False)
    val cmt_csr_ecode    = Reg(Bits(6 bits)) init (0)
    val cmt_tlbfill_en   = Reg(Bool()) init (False)
    val cmt_rand_index   = Reg(Bits(5 bits)) init (0)
    val trap             = Reg(Bool()) init (False)
    val trap_code        = Reg(Bits(8 bits)) init (0)
    val cycleCnt         = Reg(Bits(64 bits)) init (0)
    val instrCnt         = Reg(Bits(64 bits)) init (0)

    when(!trap) {
      cmt_valid        := wb_stage.io.wb_valid_diff
      cmt_cnt_inst     := wb_stage.io.wb_cnt_inst_diff
      cmt_timer_64     := wb_stage.io.wb_timer_64_diff
      cmt_inst_ld_en   := wb_stage.io.wb_inst_ld_en_diff
      cmt_ld_paddr     := wb_stage.io.wb_ld_paddr_diff
      cmt_ld_vaddr     := wb_stage.io.wb_ld_vaddr_diff
      cmt_inst_st_en   := wb_stage.io.wb_inst_st_en_diff
      cmt_st_paddr     := wb_stage.io.wb_st_paddr_diff
      cmt_st_vaddr     := wb_stage.io.wb_st_vaddr_diff
      cmt_st_data      := wb_stage.io.wb_st_data_diff
      cmt_csr_rstat_en := wb_stage.io.wb_csr_rstat_en_diff
      cmt_csr_data     := wb_stage.io.wb_csr_data_diff
      cmt_wen          := wb_stage.io.debug_wb_rf_wen.orR
      cmt_wdest        := B(0, 3 bits) ## wb_stage.io.debug_wb_rf_wnum
      cmt_wdata        := wb_stage.io.debug_wb_rf_wdata
      cmt_pc           := wb_stage.io.debug_wb_pc
      cmt_inst         := wb_stage.io.debug_wb_inst
      cmt1_valid       := wb_stage.io.real_valid2
      cmt1_wen         := wb_stage.io.debug1_wb_rf_wen.orR
      cmt1_wdest       := B(0, 3 bits) ## wb_stage.io.debug1_wb_rf_wnum
      cmt1_wdata       := wb_stage.io.debug1_wb_rf_wdata
      cmt1_pc          := wb_stage.io.debug1_wb_pc
      cmt1_inst        := wb_stage.io.debug1_wb_inst
      cmt_excp_flush   := wb_stage.io.excp_flush
      cmt_ertn         := wb_stage.io.ertn_flush
      cmt_csr_ecode    := wb_stage.io.csr_ecode
      cmt_tlbfill_en   := wb_stage.io.tlbfill_en
      cmt_rand_index   := u_csr.io.rand_index
      trap             := False
      trap_code        := id_stage.io.rf_to_diff(10)(7 downto 0)
      cycleCnt         := (cycleCnt.asUInt + 1).asBits
      instrCnt         := (instrCnt.asUInt + wb_stage.io.wb_valid_diff.asUInt.resize(64) + wb_stage.io.real_valid2.asUInt.resize(64)).asBits
    }

    val difftestInstrCommit = DifftestInstrCommit()
    difftestInstrCommit.io.clock          := io.aclk
    difftestInstrCommit.io.coreid         := B(0, 8 bits)
    difftestInstrCommit.io.index          := B(0, 8 bits)
    difftestInstrCommit.io.valid          := cmt_valid
    difftestInstrCommit.io.pc             := B(0, 32 bits) ## cmt_pc
    difftestInstrCommit.io.instr          := cmt_inst
    difftestInstrCommit.io.skip           := False
    difftestInstrCommit.io.is_TLBFILL     := cmt_tlbfill_en
    difftestInstrCommit.io.TLBFILL_index  := cmt_rand_index
    difftestInstrCommit.io.is_CNTinst     := cmt_cnt_inst
    difftestInstrCommit.io.timer_64_value := cmt_timer_64
    difftestInstrCommit.io.wen            := cmt_wen
    difftestInstrCommit.io.wdest          := cmt_wdest
    difftestInstrCommit.io.wdata          := B(0, 32 bits) ## cmt_wdata
    difftestInstrCommit.io.csr_rstat      := cmt_csr_rstat_en
    difftestInstrCommit.io.csr_data       := cmt_csr_data

    val difftestInstrCommit1 = DifftestInstrCommit()
    difftestInstrCommit1.io.clock          := io.aclk
    difftestInstrCommit1.io.coreid         := B(0, 8 bits)
    difftestInstrCommit1.io.index          := B(1, 8 bits)
    difftestInstrCommit1.io.valid          := cmt1_valid
    difftestInstrCommit1.io.pc             := B(0, 32 bits) ## cmt1_pc
    difftestInstrCommit1.io.instr          := cmt1_inst
    difftestInstrCommit1.io.skip           := False
    difftestInstrCommit1.io.is_TLBFILL     := False
    difftestInstrCommit1.io.TLBFILL_index  := B(0, 5 bits)
    difftestInstrCommit1.io.is_CNTinst     := False
    difftestInstrCommit1.io.timer_64_value := B(0, 64 bits)
    difftestInstrCommit1.io.wen            := cmt1_wen
    difftestInstrCommit1.io.wdest          := cmt1_wdest
    difftestInstrCommit1.io.wdata          := B(0, 32 bits) ## cmt1_wdata
    difftestInstrCommit1.io.csr_rstat      := False
    difftestInstrCommit1.io.csr_data       := B(0, 32 bits)

    val difftestExcpEvent = DifftestExcpEvent()
    difftestExcpEvent.io.clock         := io.aclk
    difftestExcpEvent.io.coreid        := B(0, 8 bits)
    difftestExcpEvent.io.excp_valid    := cmt_excp_flush
    difftestExcpEvent.io.eret          := cmt_ertn
    difftestExcpEvent.io.intrNo        := B(0, 21 bits) ## u_csr.io.csr_estat_diff(12 downto 2)
    difftestExcpEvent.io.cause         := B(0, 26 bits) ## cmt_csr_ecode
    difftestExcpEvent.io.exceptionPC   := B(0, 32 bits) ## cmt_pc
    difftestExcpEvent.io.exceptionInst := cmt_inst

    val difftestTrapEvent = DifftestTrapEvent()
    difftestTrapEvent.io.clock    := io.aclk
    difftestTrapEvent.io.coreid   := B(0, 8 bits)
    difftestTrapEvent.io.valid    := trap
    difftestTrapEvent.io.code     := trap_code(2 downto 0)
    difftestTrapEvent.io.pc       := B(0, 32 bits) ## cmt_pc
    difftestTrapEvent.io.cycleCnt := cycleCnt
    difftestTrapEvent.io.instrCnt := instrCnt

    val difftestStoreEvent = DifftestStoreEvent()
    difftestStoreEvent.io.clock      := io.aclk
    difftestStoreEvent.io.coreid     := B(0, 8 bits)
    difftestStoreEvent.io.index      := B(0, 8 bits)
    difftestStoreEvent.io.valid      := cmt_inst_st_en
    difftestStoreEvent.io.storePAddr := B(0, 32 bits) ## cmt_st_paddr
    difftestStoreEvent.io.storeVAddr := B(0, 32 bits) ## cmt_st_vaddr
    difftestStoreEvent.io.storeData  := B(0, 32 bits) ## cmt_st_data

    val difftestLoadEvent = DifftestLoadEvent()
    difftestLoadEvent.io.clock  := io.aclk
    difftestLoadEvent.io.coreid := B(0, 8 bits)
    difftestLoadEvent.io.index  := B(0, 8 bits)
    difftestLoadEvent.io.valid  := cmt_inst_ld_en
    difftestLoadEvent.io.paddr  := B(0, 32 bits) ## cmt_ld_paddr
    difftestLoadEvent.io.vaddr  := B(0, 32 bits) ## cmt_ld_vaddr

    val difftestCSRRegState = DifftestCSRRegState()
    difftestCSRRegState.io.clock     := io.aclk
    difftestCSRRegState.io.coreid    := B(0, 8 bits)
    difftestCSRRegState.io.crmd      := B(0, 32 bits) ## u_csr.io.csr_crmd_diff
    difftestCSRRegState.io.prmd      := B(0, 32 bits) ## u_csr.io.csr_prmd_diff
    difftestCSRRegState.io.euen      := B(0, 64 bits)
    difftestCSRRegState.io.ecfg      := B(0, 32 bits) ## u_csr.io.csr_ectl_diff
    difftestCSRRegState.io.estat     := B(0, 32 bits) ## u_csr.io.csr_estat_diff
    difftestCSRRegState.io.era       := B(0, 32 bits) ## u_csr.io.csr_era_diff
    difftestCSRRegState.io.badv      := B(0, 32 bits) ## u_csr.io.csr_badv_diff
    difftestCSRRegState.io.eentry    := B(0, 32 bits) ## u_csr.io.csr_eentry_diff
    difftestCSRRegState.io.tlbidx    := B(0, 32 bits) ## u_csr.io.csr_tlbidx_diff
    difftestCSRRegState.io.tlbehi    := B(0, 32 bits) ## u_csr.io.csr_tlbehi_diff
    difftestCSRRegState.io.tlbelo0   := B(0, 32 bits) ## u_csr.io.csr_tlbelo0_diff
    difftestCSRRegState.io.tlbelo1   := B(0, 32 bits) ## u_csr.io.csr_tlbelo1_diff
    difftestCSRRegState.io.asid      := B(0, 32 bits) ## u_csr.io.csr_asid_diff
    difftestCSRRegState.io.pgdl      := B(0, 32 bits) ## u_csr.io.csr_pgdl_diff
    difftestCSRRegState.io.pgdh      := B(0, 32 bits) ## u_csr.io.csr_pgdh_diff
    difftestCSRRegState.io.save0     := B(0, 32 bits) ## u_csr.io.csr_save0_diff
    difftestCSRRegState.io.save1     := B(0, 32 bits) ## u_csr.io.csr_save1_diff
    difftestCSRRegState.io.save2     := B(0, 32 bits) ## u_csr.io.csr_save2_diff
    difftestCSRRegState.io.save3     := B(0, 32 bits) ## u_csr.io.csr_save3_diff
    difftestCSRRegState.io.tid       := B(0, 32 bits) ## u_csr.io.csr_tid_diff
    difftestCSRRegState.io.tcfg      := B(0, 32 bits) ## u_csr.io.csr_tcfg_diff
    difftestCSRRegState.io.tval      := B(0, 32 bits) ## u_csr.io.csr_tval_diff
    difftestCSRRegState.io.ticlr     := B(0, 32 bits) ## u_csr.io.csr_ticlr_diff
    difftestCSRRegState.io.llbctl    := B(0, 32 bits) ## u_csr.io.csr_llbctl_diff
    difftestCSRRegState.io.tlbrentry := B(0, 32 bits) ## u_csr.io.csr_tlbrentry_diff
    difftestCSRRegState.io.dmw0      := B(0, 32 bits) ## u_csr.io.csr_dmw0_diff
    difftestCSRRegState.io.dmw1      := B(0, 32 bits) ## u_csr.io.csr_dmw1_diff

    val difftestGRegState = DifftestGRegState()
    difftestGRegState.io.clock  := io.aclk
    difftestGRegState.io.coreid := B(0, 8 bits)
    difftestGRegState.io.gpr_0  := B(0, 64 bits)
    difftestGRegState.io.gpr_1  := B(0, 32 bits) ## id_stage.io.rf_to_diff(1)
    difftestGRegState.io.gpr_2  := B(0, 32 bits) ## id_stage.io.rf_to_diff(2)
    difftestGRegState.io.gpr_3  := B(0, 32 bits) ## id_stage.io.rf_to_diff(3)
    difftestGRegState.io.gpr_4  := B(0, 32 bits) ## id_stage.io.rf_to_diff(4)
    difftestGRegState.io.gpr_5  := B(0, 32 bits) ## id_stage.io.rf_to_diff(5)
    difftestGRegState.io.gpr_6  := B(0, 32 bits) ## id_stage.io.rf_to_diff(6)
    difftestGRegState.io.gpr_7  := B(0, 32 bits) ## id_stage.io.rf_to_diff(7)
    difftestGRegState.io.gpr_8  := B(0, 32 bits) ## id_stage.io.rf_to_diff(8)
    difftestGRegState.io.gpr_9  := B(0, 32 bits) ## id_stage.io.rf_to_diff(9)
    difftestGRegState.io.gpr_10 := B(0, 32 bits) ## id_stage.io.rf_to_diff(10)
    difftestGRegState.io.gpr_11 := B(0, 32 bits) ## id_stage.io.rf_to_diff(11)
    difftestGRegState.io.gpr_12 := B(0, 32 bits) ## id_stage.io.rf_to_diff(12)
    difftestGRegState.io.gpr_13 := B(0, 32 bits) ## id_stage.io.rf_to_diff(13)
    difftestGRegState.io.gpr_14 := B(0, 32 bits) ## id_stage.io.rf_to_diff(14)
    difftestGRegState.io.gpr_15 := B(0, 32 bits) ## id_stage.io.rf_to_diff(15)
    difftestGRegState.io.gpr_16 := B(0, 32 bits) ## id_stage.io.rf_to_diff(16)
    difftestGRegState.io.gpr_17 := B(0, 32 bits) ## id_stage.io.rf_to_diff(17)
    difftestGRegState.io.gpr_18 := B(0, 32 bits) ## id_stage.io.rf_to_diff(18)
    difftestGRegState.io.gpr_19 := B(0, 32 bits) ## id_stage.io.rf_to_diff(19)
    difftestGRegState.io.gpr_20 := B(0, 32 bits) ## id_stage.io.rf_to_diff(20)
    difftestGRegState.io.gpr_21 := B(0, 32 bits) ## id_stage.io.rf_to_diff(21)
    difftestGRegState.io.gpr_22 := B(0, 32 bits) ## id_stage.io.rf_to_diff(22)
    difftestGRegState.io.gpr_23 := B(0, 32 bits) ## id_stage.io.rf_to_diff(23)
    difftestGRegState.io.gpr_24 := B(0, 32 bits) ## id_stage.io.rf_to_diff(24)
    difftestGRegState.io.gpr_25 := B(0, 32 bits) ## id_stage.io.rf_to_diff(25)
    difftestGRegState.io.gpr_26 := B(0, 32 bits) ## id_stage.io.rf_to_diff(26)
    difftestGRegState.io.gpr_27 := B(0, 32 bits) ## id_stage.io.rf_to_diff(27)
    difftestGRegState.io.gpr_28 := B(0, 32 bits) ## id_stage.io.rf_to_diff(28)
    difftestGRegState.io.gpr_29 := B(0, 32 bits) ## id_stage.io.rf_to_diff(29)
    difftestGRegState.io.gpr_30 := B(0, 32 bits) ## id_stage.io.rf_to_diff(30)
    difftestGRegState.io.gpr_31 := B(0, 32 bits) ## id_stage.io.rf_to_diff(31)

    // ------------------------------------------------------------- top io
    io.arid    := axi_bridge.io.arid
    io.araddr  := axi_bridge.io.araddr
    io.arlen   := axi_bridge.io.arlen
    io.arsize  := axi_bridge.io.arsize
    io.arburst := axi_bridge.io.arburst
    io.arlock  := axi_bridge.io.arlock
    io.arcache := axi_bridge.io.arcache
    io.arprot  := axi_bridge.io.arprot
    io.arvalid := axi_bridge.io.arvalid
    io.rready  := axi_bridge.io.rready
    io.awid    := axi_bridge.io.awid
    io.awaddr  := axi_bridge.io.awaddr
    io.awlen   := axi_bridge.io.awlen
    io.awsize  := axi_bridge.io.awsize
    io.awburst := axi_bridge.io.awburst
    io.awlock  := axi_bridge.io.awlock
    io.awcache := axi_bridge.io.awcache
    io.awprot  := axi_bridge.io.awprot
    io.awvalid := axi_bridge.io.awvalid
    io.wid     := axi_bridge.io.wid
    io.wdata   := axi_bridge.io.wdata
    io.wstrb   := axi_bridge.io.wstrb
    io.wlast   := axi_bridge.io.wlast
    io.wvalid  := axi_bridge.io.wvalid
    io.bready  := axi_bridge.io.bready

    io.wb_valid := wb_stage.io.debug_ws_valid
    io.rf_rdata := id_stage.io.debug_rf_rdata1

    io.debug0_wb_pc       := wb_stage.io.debug_wb_pc
    io.debug0_wb_rf_wen   := wb_stage.io.debug_wb_rf_wen
    io.debug0_wb_rf_wnum  := wb_stage.io.debug_wb_rf_wnum
    io.debug0_wb_rf_wdata := wb_stage.io.debug_wb_rf_wdata
    io.debug0_wb_inst     := wb_stage.io.debug_wb_inst
    io.debug1_wb_pc       := wb_stage.io.debug1_wb_pc
    io.debug1_wb_rf_wen   := wb_stage.io.debug1_wb_rf_wen
    io.debug1_wb_rf_wnum  := wb_stage.io.debug1_wb_rf_wnum
    io.debug1_wb_rf_wdata := wb_stage.io.debug1_wb_rf_wdata
    io.debug1_wb_inst     := wb_stage.io.debug1_wb_inst
  }
}
