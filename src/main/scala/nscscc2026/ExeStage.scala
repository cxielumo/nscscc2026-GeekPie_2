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
    // to ms
    val es_to_ms_valid       = out Bool()
    val es_to_ms_bus         = out Bits(CpuDefs.ES_TO_MS_BUS_WD bits)
    // to ds forward path
    val es_to_ds_forward_bus = out Bits(CpuDefs.ES_TO_DS_FORWARD_BUS bits)
    val es_to_ds_valid       = out Bool()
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

  val r = ds_to_es_bus_r

  // ------------------------------------------------ unpack ds_to_es_bus_r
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
  val access_mem    = es_load_op || es_store_op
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

  val es_csr_data_w = es_csr_data // alias for readability

  val exe_result = Mux(es_res_from_csr, es_csr_data, es_alu_result)

  // forward path
  val dest_zero      = es_dest === B"5'b00000"
  val forward_enable = es_gr_we & ~dest_zero & es_valid
  val dep_need_stall = es_load_op | es_div_enable | es_mul_enable

  // csr mask
  val csr_mask_result = (es_rj_value & es_rkd_value) | (~es_rj_value & es_csr_data)
  val es_csr_result   = Mux(es_csr_mask, csr_mask_result, es_rkd_value)

  val pv_addr  = es_alu_result
  val error_va = pv_addr

  // exception
  val excp_ale = access_mem & ((es_mem_size(0) & False) |
                               (es_mem_size(1) & es_alu_result(0)) |
                               ((es_mem_size.asUInt === 0) & (es_alu_result(0) | es_alu_result(1))))
  val excp     = es_excp || excp_ale
  val excp_num = excp_ale ## es_excp_num          // 10 bits

  val sram_addr_low2bit = es_alu_result(1) ## es_alu_result(0)   // {bit1,bit0}
  val low2u             = sram_addr_low2bit.asUInt

  // dcache request enable
  val dcache_req_or_inst_en = es_valid && !excp && io.ms_allowin && !es_flush_sign && !io.ms_flush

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

  // store data / write strobe / size
  val es_stb_wen = (low2u === 3).asBits ## (low2u === 2).asBits ## (low2u === 1).asBits ## (low2u === 0).asBits
  val es_sth_wen = (low2u === 2).asBits ## (low2u === 2).asBits ## (low2u === 0).asBits ## (low2u === 0).asBits

  val es_stb_cont = Mux(es_stb_wen(3), es_rkd_value(7 downto 0), B(0, 8 bits)) ##
                    Mux(es_stb_wen(2), es_rkd_value(7 downto 0), B(0, 8 bits)) ##
                    Mux(es_stb_wen(1), es_rkd_value(7 downto 0), B(0, 8 bits)) ##
                    Mux(es_stb_wen(0), es_rkd_value(7 downto 0), B(0, 8 bits))

  val es_sth_cont = Mux(es_sth_wen(3), es_rkd_value(15 downto 0), B(0, 16 bits)) ##
                    Mux(es_sth_wen(0), es_rkd_value(15 downto 0), B(0, 16 bits))

  // {wr_byte_en, data_size} : 7-bit combined result
  val wr_byte_data_size = Mux(es_mem_size(0), es_stb_wen ## B"3'b000", B(0, 7 bits)) |
                          Mux(es_mem_size(1), es_sth_wen ## B"3'b001", B(0, 7 bits)) |
                          Mux(es_mem_size.asUInt === 0, B"4'b1111" ## B"3'b010", B(0, 7 bits))
  val wr_byte_en = wr_byte_data_size(6 downto 3)

  val data_wdata = Mux(es_mem_size(0), es_stb_cont, B(0, 32 bits)) |
                   Mux(es_mem_size(1), es_sth_cont, B(0, 32 bits)) |
                   Mux(es_mem_size.asUInt === 0, es_rkd_value, B(0, 32 bits))

  // data cache signals
  val data_valid = access_mem && dcache_req_or_inst_en
  val data_addr  = Mux(es_tlbsrch, io.csr_vppn ## B(0, 13 bits), pv_addr)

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
                     es_br_pre_error  ##  // 179:179
                     es_br_pre        ##  // 178:178
                     es_icache_miss   ##  // 177:177
                     es_br_inst       ##  // 176:176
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

  // -------------------------------------------------------------- registers
  when(es_flush_sign) {
    es_valid := False
  } elsewhen (es_allowin) {
    es_valid := io.ds_to_es_valid
  }

  when(io.ds_to_es_valid && es_allowin) {
    ds_to_es_bus_r := io.ds_to_es_bus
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
  io.data_size       := wr_byte_data_size(2 downto 0)
  io.data_wstrb      := wr_byte_en
  io.data_wdata      := data_wdata
  io.data_addr       := data_addr
  io.data_fetch      := (data_valid || dcacop_inst || preld_en) && io.data_addr_ok ||
                        ((icacop_inst || es_tlbsrch) && es_ready_go && io.ms_allowin)
}
