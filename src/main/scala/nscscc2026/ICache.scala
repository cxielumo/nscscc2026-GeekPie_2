package nscscc2026

import spinal.core._


case class ICache() extends Component {
  setDefinitionName("icache")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool ()
      val op = in Bool ()
      val vaddr = in Bits (32 bits)
      val index = in Bits (CacheConfig.IndexWidth bits)
      val tag = in Bits (CacheConfig.TagWidth bits)
      val offset = in Bits (4 bits)
      val wstrb = in Bits (4 bits)
      val wdata = in Bits (32 bits)
      val uncache_en = in Bool ()
      val icacop_op_en = in Bool ()
      val cacop_op_mode = in Bits (2 bits)
      val cacop_op_addr_index = in Bits (CacheConfig.IndexWidth bits) // this signal from mem stage's va
      val cacop_op_addr_tag = in Bits (CacheConfig.TagWidth bits)
      val cacop_op_addr_offset = in Bits (4 bits)
      val tlb_excp_cancel_req = in Bool ()
      val rd_rdy = in Bool ()
      val ret_valid = in Bool ()
      val ret_last = in Bool ()
      val ret_data = in Bits (32 bits)
      val wr_rdy = in Bool ()
      val buffer_flush = in Bool ()
    }

    val output = new Bundle {
      val addr_ok = out Bool ()
      val data_ok = out Bool ()
      val rdata = out Bits (32 bits)
      val rdata_meta = out Bits (FetchPredecode.Width bits)
      val rdata_next = out Bits (32 bits)
      val rdata_next_meta = out Bits (FetchPredecode.Width bits)
      val rdata_next_valid = out Bool ()
      val rdata_next2 = out Bits (32 bits)
      val rdata_next2_meta = out Bits (FetchPredecode.Width bits)
      val rdata_next2_valid = out Bool ()
      val icache_unbusy = out Bool ()
      val rd_req = out Bool ()
      val rd_type = out Bits (3 bits)
      val rd_addr = out Bits (32 bits)
      val wr_req = out Bool ()
      val wr_type = out Bits (3 bits)
      val wr_addr = out Bits (32 bits)
      val wr_wstrb = out Bits (4 bits)
      val wr_data = out Bits (128 bits)
      val cache_miss = out Bool ()
    }
  }

  val request_buffer_op            = Reg(Bool())        init False
  val request_buffer_index         = Reg(Bits(CacheConfig.IndexWidth bits)) init 0
  val request_buffer_tag           = Reg(Bits(CacheConfig.TagWidth bits))   init 0
  val request_buffer_offset        = Reg(Bits(4 bits))  init 0
  val request_buffer_wstrb         = Reg(Bits(4 bits))  init 0
  val request_buffer_wdata         = Reg(Bits(32 bits)) init 0
  val request_buffer_uncache_en    = Reg(Bool())        init False
  val request_buffer_icacop        = Reg(Bool())        init False
  val request_buffer_cacop_op_mode = Reg(Bits(2 bits))  init 0
  val request_buffer_vline         = Reg(Bits(28 bits)) init 0
  val request_buffer_line_source   = Reg(Bits(2 bits)) init 0
  val request_buffer_tlb_cancel    = Reg(Bool()) init False
  val request_buffer_translation_stored = Reg(Bool()) init False
  val request_buffer_killed        = Reg(Bool()) init False

  // The SRAM's synchronous read port is the AR/lookup pipeline boundary.
  // lookup_valid advances with the metadata captured beside that read.
  val lookup_valid = Reg(Bool()) init False

  // One skid entry decouples request acceptance from the lookup result.  Its
  // translation is captured one cycle after the virtual request, in parallel
  // with the normal ITLB pipeline.
  val pending_valid         = Reg(Bool()) init False
  val pending_op            = Reg(Bool()) init False
  val pending_index         = Reg(Bits(CacheConfig.IndexWidth bits)) init 0
  val pending_tag           = Reg(Bits(CacheConfig.TagWidth bits)) init 0
  val pending_offset        = Reg(Bits(4 bits)) init 0
  val pending_wstrb         = Reg(Bits(4 bits)) init 0
  val pending_wdata         = Reg(Bits(32 bits)) init 0
  val pending_uncache_en    = Reg(Bool()) init False
  val pending_tlb_cancel    = Reg(Bool()) init False
  val pending_vline         = Reg(Bits(28 bits)) init 0
  val pending_translation_wait  = Reg(Bool()) init False
  val pending_translation_valid = Reg(Bool()) init False

  val line_buffer0_valid = Reg(Bool()) init False
  val line_buffer0_vline = Reg(Bits(28 bits)) init 0
  val line_buffer0_next_vline = Reg(Bits(28 bits)) init 0
  val line_buffer0_data_banks = Vec.fill(CacheConfig.Banks)(Reg(Bits(32 bits)) init 0)
  val line_buffer0_data = Bits(128 bits)
  val line_buffer1_valid = Reg(Bool()) init False
  val line_buffer1_vline = Reg(Bits(28 bits)) init 0
  val line_buffer1_next_vline = Reg(Bits(28 bits)) init 0
  val line_buffer1_data_banks = Vec.fill(CacheConfig.Banks)(Reg(Bits(32 bits)) init 0)
  val line_buffer1_data = Bits(128 bits)
  val line_buffer_replace_ptr = Reg(Bool()) init False

  for (bank <- 0 until CacheConfig.Banks) {
    val high = (bank + 1) * 32 - 1
    val low = bank * 32
    line_buffer0_data(high downto low) := line_buffer0_data_banks(bank)
    line_buffer1_data(high downto low) := line_buffer1_data_banks(bank)
  }

  val miss_buffer_replace_way = Reg(Bits(CacheConfig.Ways bits)) init 0
  val miss_buffer_ret_num     = Reg(Bits(2 bits)) // no reset in the Verilog
  val ret_num_add_one         = Bits(2 bits)

  // SRRIP replacement state: one 2-bit re-reference prediction value per line.
  val way_rrpv = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Sets)(Reg(UInt(2 bits)) init 0))

  private val RamFanoutGroups = 4
  private val WaysPerRamFanoutGroup = CacheConfig.Ways / RamFanoutGroups
  require(CacheConfig.Ways % RamFanoutGroups == 0)

  val array_read_new_request = Vec.fill(RamFanoutGroups)(Bool())
  val array_read_addr = Vec.fill(RamFanoutGroups)(Bits(CacheConfig.IndexWidth bits))
  val array_bank_ena = Vec.fill(RamFanoutGroups)(Bool())
  val array_tagv_ena = Vec.fill(RamFanoutGroups)(Bool())

  val way_bank_addra = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bits(CacheConfig.IndexWidth bits)))
  val way_bank_dina  = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bits(32 bits)))
  val way_bank_douta = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bits(32 bits)))
  val way_bank_ena   = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bool()))
  val way_bank_wea   = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bits(4 bits)))

  val way_tagv_addra = Vec.fill(CacheConfig.Ways)(Bits(CacheConfig.IndexWidth bits))
  val way_tagv_dina  = Vec.fill(CacheConfig.Ways)(Bits(CacheConfig.TagvWidth bits))
  val way_tagv_douta = Vec.fill(CacheConfig.Ways)(Bits(CacheConfig.TagvWidth bits))
  val way_tagv_ena   = Vec.fill(CacheConfig.Ways)(Bool())
  val way_tagv_wea   = Vec.fill(CacheConfig.Ways)(Bool())

  val way_hit   = Bits(CacheConfig.Ways bits)
  val way_valid = Bits(CacheConfig.Ways bits)
  // Keep one tag-compare result beside each 32-bit data bank.  A single
  // way_hit bit otherwise drives the complete 128-bit line selector and is
  // difficult for implementation to place without a long, high-fanout net.
  val line_data_way_hit = Vec.fill(CacheConfig.Banks)(Bits(CacheConfig.Ways bits))
  // Metadata feeds the IF predecode feedback path. Keep separate local
  // selects for its low/high slices and both response words.
  val meta_way_hit      = Vec.fill(2)(Bits(CacheConfig.Ways bits))
  val next_meta_way_hit = Vec.fill(2)(Bits(CacheConfig.Ways bits))
  val cache_hit = Bool()

  way_hit.addAttribute("max_fanout", "16")
  for (bank <- 0 until CacheConfig.Banks) {
    line_data_way_hit(bank).addAttribute("keep", "true")
    line_data_way_hit(bank).addAttribute("max_fanout", "16")
  }
  for (group <- 0 until 2) {
    meta_way_hit(group).addAttribute("keep", "true")
    meta_way_hit(group).addAttribute("max_fanout", "16")
    next_meta_way_hit(group).addAttribute("keep", "true")
    next_meta_way_hit(group).addAttribute("max_fanout", "16")
  }

  val way_load_word = Vec.fill(CacheConfig.Ways)(Bits(32 bits))
  val way_load_next_word = Vec.fill(CacheConfig.Ways)(Bits(32 bits))
  val way_data      = Vec.fill(CacheConfig.Ways)(Bits(128 bits))
  val load_res      = Bits(32 bits)
  val load_next_res = Bits(32 bits)
  val load_line_res = Bits(128 bits)
  val way_word_meta = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bits(FetchPredecode.Width bits)))
  val line_buffer0_word_meta = Vec.fill(CacheConfig.Banks)(Bits(FetchPredecode.Width bits))
  val line_buffer1_word_meta = Vec.fill(CacheConfig.Banks)(Bits(FetchPredecode.Width bits))
  val load_meta = Bits(FetchPredecode.Width bits)
  val load_next_meta = Bits(FetchPredecode.Width bits)
  val request_line_meta = Bits(FetchPredecode.Width bits)
  val request_line_next_meta = Bits(FetchPredecode.Width bits)
  val request_follow_first_meta = Bits(FetchPredecode.Width bits)
  val request_follow_second_meta = Bits(FetchPredecode.Width bits)
  val cross_line_meta = Bits(FetchPredecode.Width bits)
  val cross_line_next_meta = Bits(FetchPredecode.Width bits)

  val main_idle2lookup   = Bool()
  val main_lookup2lookup = Bool()

  val main_state_is_idle    = Bool()
  val main_state_is_cacop_wait = Bool()
  val main_state_is_lookup  = Bool()
  val main_state_is_replace = Bool()
  val main_state_is_refill  = Bool()

  val way_wr_en = Bits(CacheConfig.Ways bits)

  val refill_data = Bits(32 bits)

  val cacop_op_mode0 = Bool()
  val cacop_op_mode1 = Bool()
  val cacop_op_mode2 = Bool()

  val current_rrpv          = Vec(UInt(2 bits), CacheConfig.Ways)
  val srrip_candidates      = Bits(CacheConfig.Ways bits)
  val srrip_way             = Bits(CacheConfig.Ways bits)
  val srrip_max_rrpv        = UInt(2 bits)
  val srrip_age_delta       = UInt(2 bits)
  val srrip_age_en          = Bool()
  val replace_way           = Bits(CacheConfig.Ways bits)
  val invalid_way           = Bits(CacheConfig.Ways bits)
  val has_invalid_way       = Bool()
  val normal_repl_way       = Bits(CacheConfig.Ways bits)
  val cacop_chose_way       = Bits(CacheConfig.Ways bits)
  val cacop_op_mode2_hit_wr = Bool()
  val cacop_op_mode2_no_hit = Bool()

  val lookup_way_hit_buffer = Reg(Bits(CacheConfig.Ways bits)) init 0

  val real_offset = Bits(4 bits)
  val real_tag    = Bits(CacheConfig.TagWidth bits)
  val real_index  = Bits(CacheConfig.IndexWidth bits)

  val incoming_vline       = Bits(28 bits)
  val incoming_line0_hit   = Bool()
  val incoming_line1_hit   = Bool()
  val incoming_line_source = Bits(2 bits)
  val incoming_line_source_after_fill = Bits(2 bits)
  val incoming_cacheable   = Bool()

  val request_from_line_buffer = Bool()
  val request_line_data        = Bits(128 bits)
  val request_line_word        = Bits(32 bits)
  val request_line_next_word   = Bits(32 bits)
  val request_follow_vline     = Bits(28 bits)
  val request_follow0_hit      = Bool()
  val request_follow1_hit      = Bool()
  val request_follow_hit       = Bool()
  val request_follow_data      = Bits(128 bits)
  val request_page_last_line   = Bool()

  val lookup_array_index   = Bits(CacheConfig.IndexWidth bits)
  val lookup_array_tag     = Bits(CacheConfig.TagWidth bits)
  val lookup_uncache_en    = Bool()
  val lookup_tlb_cancel    = Bool()
  val lookup_demand_hit    = Bool()
  val cross_line_valid     = Bool()
  val cross_line_data      = Bits(32 bits)
  val cross_line_next_data = Bits(32 bits)

  val accepting_request = Bool()
  val accepting_cacop   = Bool()
  val direct_accept     = Bool()
  val pending_accept    = Bool()
  val replay_pending    = Bool()
  val lookup_retires    = Bool()
  val pending_line0_hit = Bool()
  val pending_line1_hit = Bool()
  val pending_replay_line_source = Bits(2 bits)
  val line_buffer_invalidate = Bool()
  val fill_select_buffer1 = Bool()
  val fill_line_buffer  = Bool()
  val fill_vline        = Bits(28 bits)
  val fill_buffer0      = Bool()
  val fill_buffer1      = Bool()
  private val LineBufferWriteGroups = CacheConfig.Banks + 2
  val line_buffer0_write_en = Vec.fill(LineBufferWriteGroups)(Bool())
  val line_buffer1_write_en = Vec.fill(LineBufferWriteGroups)(Bool())

  for (group <- 0 until LineBufferWriteGroups) {
    line_buffer0_write_en(group).addAttribute("keep", "true")
    line_buffer0_write_en(group).addAttribute("max_fanout", "32")
    line_buffer1_write_en(group).addAttribute("keep", "true")
    line_buffer1_write_en(group).addAttribute("max_fanout", "32")
  }

  val req_or_inst_valid = Bool()

  val main_idle    = B"5'b00001"
  val main_lookup  = B"5'b00010"
  val main_cacop_wait = B"5'b00100"
  val main_replace = B"5'b01000"
  val main_refill  = B"5'b10000"

  val main_state = Reg(Bits(5 bits)) init main_idle

  // output reg wr_req: only ever reset to 0 in the Verilog, never set
  val wr_req = Reg(Bool()) init False
  wr_req.allowUnsetRegToAvoidLatch
  io.output.wr_req := wr_req

  val rd_req_buffer = Reg(Bool()) init False

  // state machine
  // main loop
  switch(main_state) {
    is(main_idle) {
      when(replay_pending) {
        main_state := main_lookup
        lookup_valid := True
      }.elsewhen(accepting_cacop) {
        main_state := main_cacop_wait
        lookup_valid := False
      }.elsewhen(direct_accept) {
        main_state := main_lookup
        lookup_valid := True
      }.otherwise {
        lookup_valid := False
      }
    }
    is(main_cacop_wait) {
      main_state := main_lookup
      lookup_valid := True
      request_buffer_tag        := io.input.cacop_op_addr_tag
      request_buffer_uncache_en := False
      request_buffer_tlb_cancel := False
      request_buffer_translation_stored := True
    }
    is(main_lookup) {
      when(lookup_valid) {
        when(direct_accept) {
          main_state   := main_lookup
          lookup_valid := True
        }.elsewhen(lookup_tlb_cancel) {
          main_state   := main_idle
          lookup_valid := False
        }.elsewhen(!lookup_demand_hit) {
          main_state := main_replace
          lookup_valid := False
          request_buffer_tag        := lookup_array_tag
          request_buffer_uncache_en := lookup_uncache_en
          request_buffer_tlb_cancel := lookup_tlb_cancel
          request_buffer_translation_stored := True
          miss_buffer_replace_way := replace_way
        }.otherwise {
          main_state   := main_idle
          lookup_valid := False
        }
      }.otherwise {
        when(direct_accept) {
          main_state   := main_lookup
          lookup_valid := True
        }.otherwise {
          main_state   := main_idle
          lookup_valid := False
        }
      }
    }
    is(main_replace) {
      lookup_valid := False
      when(io.input.rd_rdy) {
        main_state := main_refill
        miss_buffer_ret_num := 0 // when get ret data, it will be sent to cpu directly.
      }
    }
    is(main_refill) {
      lookup_valid := False
      when((io.input.ret_valid && io.input.ret_last) || !rd_req_buffer) { // when rd_req is not set, go to next state directly
        main_state := main_idle
      }.otherwise {
        when(io.input.ret_valid) {
          miss_buffer_ret_num := ret_num_add_one
        }
      }
    }
    default {
      main_state := main_idle
      lookup_valid := False
    }
  }

  when(direct_accept || accepting_cacop) {
    request_buffer_op            := io.input.op
    request_buffer_index         := real_index
    request_buffer_offset        := real_offset
    request_buffer_wstrb         := io.input.wstrb
    request_buffer_wdata         := io.input.wdata
    request_buffer_vline         := incoming_vline
    request_buffer_line_source   := incoming_line_source_after_fill
    request_buffer_cacop_op_mode := io.input.cacop_op_mode
    request_buffer_icacop        := accepting_cacop
    request_buffer_translation_stored := False
  }

  when(replay_pending) {
    request_buffer_op            := pending_op
    request_buffer_index         := pending_index
    request_buffer_tag           := Mux(pending_translation_valid, pending_tag, io.input.tag)
    request_buffer_offset        := pending_offset
    request_buffer_wstrb         := pending_wstrb
    request_buffer_wdata         := pending_wdata
    request_buffer_uncache_en    := Mux(pending_translation_valid, pending_uncache_en, io.input.uncache_en)
    request_buffer_tlb_cancel    := Mux(pending_translation_valid, pending_tlb_cancel, io.input.tlb_excp_cancel_req)
    request_buffer_vline         := pending_vline
    request_buffer_line_source   := pending_replay_line_source
    request_buffer_cacop_op_mode := B(0, 2 bits)
    request_buffer_icacop        := False
    request_buffer_translation_stored := True
  }

  when(direct_accept || accepting_cacop || replay_pending) {
    request_buffer_killed := False
  }.elsewhen(io.input.buffer_flush) {
    // The active response belongs to the pre-flush PC.  Let an outstanding
    // refill finish, but never expose its data to the restarted IF pipeline.
    request_buffer_killed := True
  }

  // A flush target can be accepted while an older lookup is being discarded.
  // Preserve that newly acknowledged request; otherwise IF waits forever for
  // data_ok from a request that was cleared in this same cycle.
  when(pending_accept) {
    pending_valid             := True
    pending_op                := io.input.op
    pending_index             := real_index
    pending_offset            := real_offset
    pending_wstrb             := io.input.wstrb
    pending_wdata             := io.input.wdata
    pending_vline             := incoming_vline
    pending_translation_wait  := True
    pending_translation_valid := False
  }.elsewhen(io.input.buffer_flush) {
    pending_valid             := False
    pending_translation_wait  := False
    pending_translation_valid := False
  }.elsewhen(replay_pending) {
    pending_valid             := False
    pending_translation_wait  := False
    pending_translation_valid := False
  }.elsewhen(pending_translation_wait) {
    pending_tag               := io.input.tag
    pending_uncache_en        := io.input.uncache_en
    pending_tlb_cancel        := io.input.tlb_excp_cancel_req
    pending_translation_wait  := False
    pending_translation_valid := True
  }

  real_offset := Mux(io.input.icacop_op_en, io.input.cacop_op_addr_offset, io.input.offset)
  real_index  := Mux(io.input.icacop_op_en, io.input.cacop_op_addr_index, io.input.index)

  real_tag := Mux(request_buffer_translation_stored, request_buffer_tag, io.input.tag)

  incoming_vline       := io.input.vaddr(31 downto 4)
  // A flush invalidates both line buffers at the clock edge.  A target request
  // accepted in that cycle must not retain a source pointing at the old data.
  incoming_cacheable   := !(io.input.uncache_en || io.input.icacop_op_en || io.input.buffer_flush)
  incoming_line0_hit   := incoming_cacheable && line_buffer0_valid && (line_buffer0_vline === incoming_vline)
  incoming_line1_hit   := incoming_cacheable && line_buffer1_valid && (line_buffer1_vline === incoming_vline)
  incoming_line_source := Mux(incoming_line0_hit, B"2'b01", Mux(incoming_line1_hit, B"2'b10", B"2'b00"))

  /*====================================main state idle=======================================*/

  req_or_inst_valid := io.input.valid || io.input.icacop_op_en

  main_idle2lookup := True

  io.output.icache_unbusy := main_state_is_idle && !pending_valid

  /*===================================main state lookup======================================*/

  request_from_line_buffer := request_buffer_line_source.orR
  request_line_data := Mux(request_buffer_line_source === B"2'b01", line_buffer0_data, line_buffer1_data)
  request_line_word := request_line_data.subdivideIn(32 bits)(request_buffer_offset(3 downto 2).asUInt)
  request_line_next_word := request_line_data.subdivideIn(32 bits)(
    (request_buffer_offset(3 downto 2).asUInt + 1).resize(2)
  )
  request_line_meta := Mux(
    request_buffer_line_source === B"2'b01",
    line_buffer0_word_meta(request_buffer_offset(3 downto 2).asUInt),
    line_buffer1_word_meta(request_buffer_offset(3 downto 2).asUInt)
  )
  request_line_next_meta := Mux(
    request_buffer_line_source === B"2'b01",
    line_buffer0_word_meta((request_buffer_offset(3 downto 2).asUInt + 1).resize(2)),
    line_buffer1_word_meta((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))
  )
  request_follow_vline := Mux(request_buffer_line_source === B"2'b01",
    line_buffer0_next_vline, line_buffer1_next_vline)
  request_follow0_hit := line_buffer0_valid && (line_buffer0_vline === request_follow_vline)
  request_follow1_hit := line_buffer1_valid && (line_buffer1_vline === request_follow_vline)
  request_follow_hit := request_follow0_hit || request_follow1_hit
  request_follow_data := Mux(request_follow0_hit, line_buffer0_data, line_buffer1_data)
  request_follow_first_meta := Mux(request_follow0_hit, line_buffer0_word_meta(0), line_buffer1_word_meta(0))
  request_follow_second_meta := Mux(request_follow0_hit, line_buffer0_word_meta(1), line_buffer1_word_meta(1))
  request_page_last_line := request_buffer_vline(7 downto 0).andR

  lookup_array_index := request_buffer_index
  lookup_array_tag   := real_tag
  lookup_uncache_en := Mux(request_buffer_translation_stored,
    request_buffer_uncache_en, io.input.uncache_en) && !request_buffer_icacop
  lookup_tlb_cancel := Mux(request_buffer_translation_stored,
    request_buffer_tlb_cancel, io.input.tlb_excp_cancel_req) && !request_buffer_icacop

  // tag compare
  for (i <- 0 until CacheConfig.Ways) {
    way_valid(i) := way_tagv_douta(i)(0)
    way_hit(i) := way_tagv_douta(i)(0) &&
        (lookup_array_tag === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1)) // this signal will not maintain
    for (bank <- 0 until CacheConfig.Banks) {
      line_data_way_hit(bank)(i) := way_tagv_douta(i)(0) &&
        (lookup_array_tag === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1))
    }
    for (group <- 0 until 2) {
      meta_way_hit(group)(i) := way_tagv_douta(i)(0) &&
        (lookup_array_tag === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1))
      next_meta_way_hit(group)(i) := way_tagv_douta(i)(0) &&
        (lookup_array_tag === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1))
    }
  }
  cache_hit := way_hit.orR && !(lookup_uncache_en || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2) // uncache road reuse
  lookup_demand_hit := request_from_line_buffer || cache_hit
  // when cache inst op mode2 no hit, main state machine will still go a round. implement easy.

  main_lookup2lookup := lookup_demand_hit || lookup_tlb_cancel
  lookup_retires := main_state_is_lookup && main_lookup2lookup

  // Ready depends only on register capacity.  The pending group absorbs a
  // request if the active lookup unexpectedly cannot retire.
  io.output.addr_ok := ((main_state === main_idle) || (main_state === main_lookup)) &&
      !pending_valid && !io.input.icacop_op_en

  accepting_request := io.input.valid && io.output.addr_ok
  accepting_cacop := main_state_is_idle && !pending_valid && io.input.icacop_op_en
  direct_accept := accepting_request &&
      ((main_state === main_idle) || lookup_retires ||
       ((main_state === main_lookup) && !lookup_valid))
  pending_accept := accepting_request && !direct_accept
  replay_pending := main_state_is_idle && pending_valid &&
      pending_translation_valid && !io.input.buffer_flush

  pending_line0_hit := line_buffer0_valid && (line_buffer0_vline === pending_vline)
  pending_line1_hit := line_buffer1_valid && (line_buffer1_vline === pending_vline)
  pending_replay_line_source := Mux(pending_line0_hit, B"2'b01",
    Mux(pending_line1_hit, B"2'b10", B"2'b00"))

  // data select
  for (i <- 0 until CacheConfig.Ways) {
    way_data(i) := way_bank_douta(i)(3) ## way_bank_douta(i)(2) ## way_bank_douta(i)(1) ## way_bank_douta(i)(0)

    way_load_word(i) := way_data(i).subdivideIn(32 bits)(request_buffer_offset(3 downto 2).asUInt)
    way_load_next_word(i) := way_data(i).subdivideIn(32 bits)((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))
  }

  load_res := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(way_hit(i), way_load_word(i), B(0, 32 bits))))
  load_next_res := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(way_hit(i), way_load_next_word(i), B(0, 32 bits))))
  val load_line_bank_res = Vec(Bits(32 bits), CacheConfig.Banks)
  for (bank <- 0 until CacheConfig.Banks) {
    load_line_bank_res(bank) := Tools.balancedBitsOr((0 until CacheConfig.Ways)
      .map(i => Mux(line_data_way_hit(bank)(i), way_bank_douta(i)(bank), B(0, 32 bits))))
  }
  load_line_res := load_line_bank_res.reverse.reduce(_ ## _)
  val load_meta_low = Bits(12 bits)
  val load_meta_high = Bits(11 bits)
  val load_next_meta_low = Bits(12 bits)
  val load_next_meta_high = Bits(11 bits)
  load_meta_low := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(meta_way_hit(0)(i),
      way_word_meta(i)(request_buffer_offset(3 downto 2).asUInt)(11 downto 0), B(0, 12 bits))))
  load_meta_high := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(meta_way_hit(1)(i),
      way_word_meta(i)(request_buffer_offset(3 downto 2).asUInt)(22 downto 12), B(0, 11 bits))))
  load_next_meta_low := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(next_meta_way_hit(0)(i),
      way_word_meta(i)((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))(11 downto 0),
      B(0, 12 bits))))
  load_next_meta_high := Tools.balancedBitsOr((0 until CacheConfig.Ways)
    .map(i => Mux(next_meta_way_hit(1)(i),
      way_word_meta(i)((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))(22 downto 12),
      B(0, 11 bits))))
  load_meta := load_meta_high ## load_meta_low
  load_next_meta := load_next_meta_high ## load_next_meta_low

  cross_line_valid := !request_page_last_line && request_follow_hit
  cross_line_data := request_follow_data.subdivideIn(32 bits)(0)
  cross_line_next_data := request_follow_data.subdivideIn(32 bits)(1)
  cross_line_meta := request_follow_first_meta
  cross_line_next_meta := request_follow_second_meta

  line_buffer_invalidate := io.input.buffer_flush || io.input.icacop_op_en ||
      (main_state_is_refill && io.input.ret_valid && io.input.ret_last)
  fill_line_buffer := main_state_is_lookup && cache_hit &&
                      !request_from_line_buffer &&
                      !lookup_tlb_cancel &&
                      !(lookup_uncache_en || request_buffer_icacop) &&
                      !line_buffer_invalidate
  fill_vline := request_buffer_vline

  // Allocation is local to the line buffers.  A same-cycle incoming request is
  // repaired below if this fill replaces the slot that it observed.
  fill_select_buffer1 := Mux(!line_buffer0_valid, False,
    Mux(!line_buffer1_valid, True, line_buffer_replace_ptr))
  fill_buffer0 := fill_line_buffer && !fill_select_buffer1
  fill_buffer1 := fill_line_buffer && fill_select_buffer1

  incoming_line_source_after_fill := incoming_line_source
  when(fill_buffer0) {
    when(incoming_cacheable && (incoming_vline === fill_vline)) {
      incoming_line_source_after_fill := B"2'b01"
    }.elsewhen(incoming_line_source === B"2'b01") {
      incoming_line_source_after_fill := B"2'b00"
    }
  }
  when(fill_buffer1) {
    when(incoming_cacheable && (incoming_vline === fill_vline)) {
      incoming_line_source_after_fill := B"2'b10"
    }.elsewhen(incoming_line_source === B"2'b10") {
      incoming_line_source_after_fill := B"2'b00"
    }
  }

  for (group <- 0 until LineBufferWriteGroups) {
    line_buffer0_write_en(group) := fill_line_buffer && !fill_select_buffer1
    line_buffer1_write_en(group) := fill_line_buffer && fill_select_buffer1
  }

  when(line_buffer_invalidate) {
    line_buffer0_valid := False
    line_buffer1_valid := False
    line_buffer_replace_ptr := False
  }.otherwise {
    when(fill_buffer0) {
      line_buffer0_valid := True
      line_buffer_replace_ptr := True
    }
    when(fill_buffer1) {
      line_buffer1_valid := True
      line_buffer_replace_ptr := False
    }
  }

  for (bank <- 0 until CacheConfig.Banks) {
    when(line_buffer0_write_en(bank)) {
      line_buffer0_data_banks(bank) := load_line_res.subdivideIn(32 bits)(bank)
    }
    when(line_buffer1_write_en(bank)) {
      line_buffer1_data_banks(bank) := load_line_res.subdivideIn(32 bits)(bank)
    }
  }
  when(line_buffer0_write_en(CacheConfig.Banks)) {
    line_buffer0_vline := fill_vline
  }
  when(line_buffer0_write_en(CacheConfig.Banks + 1)) {
    line_buffer0_next_vline := (fill_vline.asUInt + 1).asBits
  }
  when(line_buffer1_write_en(CacheConfig.Banks)) {
    line_buffer1_vline := fill_vline
  }
  when(line_buffer1_write_en(CacheConfig.Banks + 1)) {
    line_buffer1_next_vline := (fill_vline.asUInt + 1).asBits
  }

  /*====================================main state miss=======================================*/

  for (i <- 0 until CacheConfig.Ways) {
    current_rrpv(i) := way_rrpv(i)(lookup_array_index.asUInt)
    srrip_candidates(i) := current_rrpv(i) === srrip_max_rrpv
  }

  // Repeated SRRIP aging is equivalent to selecting the largest RRPV.
  // Break ties toward way 0 to match first-one replacement behavior.
  srrip_max_rrpv := (1 until CacheConfig.Ways).foldLeft(current_rrpv(0)) { (maxRrpv, i) =>
    Mux(maxRrpv >= current_rrpv(i), maxRrpv, current_rrpv(i))
  }
  srrip_way       := Tools.firstOne(srrip_candidates)
  srrip_age_delta := U(3, 2 bits) - srrip_max_rrpv

  val sel_one_invalid_in = ~way_valid
  invalid_way     := Tools.firstOne(sel_one_invalid_in)
  has_invalid_way := Tools.firstOneNozero(sel_one_invalid_in)

  normal_repl_way := Mux(has_invalid_way, invalid_way, srrip_way) // Choose an invalid way first.

  cacop_chose_way := Tools.decode(request_buffer_offset(CacheConfig.WayIndexWidth - 1 downto 0))

  replace_way := Mux(cacop_op_mode0 || cacop_op_mode1, cacop_chose_way, B(0, CacheConfig.Ways bits)) |
      Mux(cacop_op_mode2, way_hit, B(0, CacheConfig.Ways bits)) |
      Mux(!request_buffer_icacop, normal_repl_way, B(0, CacheConfig.Ways bits))

  srrip_age_en := main_state_is_lookup && !request_from_line_buffer && !cache_hit && !has_invalid_way &&
      !request_buffer_icacop && !lookup_uncache_en && !lookup_tlb_cancel

  for (i <- 0 until CacheConfig.Ways) {
    when(main_state_is_lookup && cache_hit && way_hit(i) && !lookup_tlb_cancel) {
      way_rrpv(i)(lookup_array_index.asUInt) := U(0, 2 bits)
    } elsewhen (srrip_age_en) {
      way_rrpv(i)(lookup_array_index.asUInt) := current_rrpv(i) + srrip_age_delta
    } elsewhen (main_state_is_refill && io.input.ret_valid && io.input.ret_last &&
        !(request_buffer_uncache_en || request_buffer_icacop) && miss_buffer_replace_way(i)) {
      way_rrpv(i)(request_buffer_index.asUInt) := U(2, 2 bits)
    }
  }

  /*==================================main state replace======================================*/

  io.output.rd_req := main_state_is_replace && !(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2)

  /*===================================main state refill======================================*/

  io.output.rd_type := Mux(request_buffer_uncache_en, B"3'b010", B"3'b100")
  io.output.rd_addr := Mux(request_buffer_uncache_en,
    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
    request_buffer_tag ## request_buffer_index ## B"4'b0000")

  // write process will not block pipeline
  io.output.data_ok := !io.input.buffer_flush && !request_buffer_killed &&
      ((main_state_is_lookup && (lookup_demand_hit || lookup_tlb_cancel)) ||
      (main_state_is_refill && (io.input.ret_valid && ((miss_buffer_ret_num === request_buffer_offset(3 downto 2)) || request_buffer_uncache_en)) &&
          !request_buffer_icacop)) // when rd_req is not set, set data_ok directly.
  // rdata connect with ret_data directly. maintain one clock only

  refill_data := io.input.ret_data

  way_wr_en := miss_buffer_replace_way & Mux(io.input.ret_valid,
    B((BigInt(1) << CacheConfig.Ways) - 1, CacheConfig.Ways bits), B(0, CacheConfig.Ways bits))

  io.output.cache_miss := main_state_is_refill && io.input.ret_last && !(request_buffer_uncache_en || request_buffer_icacop)

  // add one
  ret_num_add_one(0) := miss_buffer_ret_num(0) ^ True
  ret_num_add_one(1) := miss_buffer_ret_num(1) ^ miss_buffer_ret_num(0)

  when(io.output.rd_req) {
    rd_req_buffer := True
  }.elsewhen(main_state_is_refill && (io.input.ret_valid && io.input.ret_last)) {
    rd_req_buffer := False
  }

  /*==========================================================================================*/

  // cache ins control signal
  cacop_op_mode0 := request_buffer_icacop && (request_buffer_cacop_op_mode === B"2'b00")
  cacop_op_mode1 := request_buffer_icacop && ((request_buffer_cacop_op_mode === B"2'b01") || (request_buffer_cacop_op_mode === B"2'b11"))
  cacop_op_mode2 := request_buffer_icacop && (request_buffer_cacop_op_mode === B"2'b10")

  cacop_op_mode2_hit_wr := cacop_op_mode2 && lookup_way_hit_buffer.orR
  cacop_op_mode2_no_hit := cacop_op_mode2 && !lookup_way_hit_buffer.orR

  when(cacop_op_mode2 && main_state_is_lookup) {
    lookup_way_hit_buffer := way_hit
  }

  // output
  io.output.rdata := Mux(main_state_is_lookup,
      Mux(request_from_line_buffer, request_line_word, load_res), B(0, 32 bits)) |
      Mux(main_state_is_refill, io.input.ret_data, B(0, 32 bits))
  io.output.rdata_meta := Mux(main_state_is_lookup,
      Mux(request_from_line_buffer, request_line_meta, load_meta), B(0, FetchPredecode.Width bits)) |
      Mux(main_state_is_refill, FetchPredecode(io.input.ret_data), B(0, FetchPredecode.Width bits))
  io.output.rdata_next := Mux(request_from_line_buffer,
    Mux(request_buffer_offset(3 downto 2).andR, cross_line_data, request_line_next_word),
    load_next_res)
  io.output.rdata_next_meta := Mux(request_from_line_buffer,
    Mux(request_buffer_offset(3 downto 2).andR, cross_line_meta, request_line_next_meta),
    load_next_meta)
  io.output.rdata_next_valid := main_state_is_lookup &&
      lookup_demand_hit &&
      Mux(request_from_line_buffer,
        !request_buffer_offset(3 downto 2).andR || cross_line_valid,
        cache_hit && !request_buffer_offset(3 downto 2).andR) &&
      !(lookup_uncache_en || request_buffer_icacop)
  io.output.rdata_next2 := cross_line_next_data
  io.output.rdata_next2_meta := cross_line_next_meta
  io.output.rdata_next2_valid := main_state_is_lookup && request_from_line_buffer &&
      request_buffer_offset(3 downto 2).andR && cross_line_valid &&
      !(lookup_uncache_en || request_buffer_icacop)

  /*===============================bank addra logic==============================*/

  // Replicate the address/select cone per pair of ways.  Each local copy drives
  // eight data banks and two tag RAMs instead of one shared cone driving all RAMs.
  for (g <- 0 until RamFanoutGroups) {
    array_read_new_request(g) := direct_accept || accepting_cacop
    array_read_addr(g) := Mux(array_read_new_request(g), real_index,
      Mux(replay_pending, pending_index, request_buffer_index))
    array_bank_ena(g) := (!(request_buffer_uncache_en || cacop_op_mode0)) ||
                         (main_state === main_idle) || (main_state === main_lookup)
    array_tagv_ena(g) := (!request_buffer_uncache_en) || (main_state === main_idle) ||
                         main_state_is_cacop_wait || (main_state === main_lookup)

    array_read_new_request(g).addAttribute("keep", "true")
    array_read_new_request(g).addAttribute("max_fanout", "32")
    array_read_addr(g).addAttribute("keep", "true")
    array_read_addr(g).addAttribute("max_fanout", "16")
    array_bank_ena(g).addAttribute("keep", "true")
    array_tagv_ena(g).addAttribute("keep", "true")
  }

  for (i <- 0 until CacheConfig.Ways; j <- 0 until CacheConfig.Banks) {
    val ramGroup = i / WaysPerRamFanoutGroup
    way_bank_addra(i)(j) := array_read_addr(ramGroup)

    /*===============================bank we logic=================================*/

    way_bank_wea(i)(j) := Mux(main_state_is_refill &&
        (way_wr_en(i) && (miss_buffer_ret_num.asUInt === j)), B"4'hf", B(0, 4 bits))

    /*===============================bank dina logic===============================*/

    way_bank_dina(i)(j) := Mux(main_state_is_refill, refill_data, B(0, 32 bits))

    /*===============================bank ena logic================================*/

    way_bank_ena(i)(j) := array_bank_ena(ramGroup)
  }

  for (i <- 0 until CacheConfig.Ways; j <- 0 until CacheConfig.Banks) {
    way_word_meta(i)(j) := FetchPredecode(way_bank_douta(i)(j))
  }

  for (j <- 0 until CacheConfig.Banks) {
    line_buffer0_word_meta(j) := FetchPredecode(line_buffer0_data.subdivideIn(32 bits)(j))
    line_buffer1_word_meta(j) := FetchPredecode(line_buffer1_data.subdivideIn(32 bits)(j))
  }

  for (i <- 0 until CacheConfig.Ways) {
    val ramGroup = i / WaysPerRamFanoutGroup
    /*===============================tagv addra logic==============================*/

    way_tagv_addra(i) := array_read_addr(ramGroup)

    /*===============================tagv ena logic================================*/

    way_tagv_ena(i) := array_tagv_ena(ramGroup)

    /*===============================tagv wea logic================================*/

    way_tagv_wea(i) := miss_buffer_replace_way(i) && main_state_is_refill &&
        ((io.input.ret_valid && io.input.ret_last) || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr) // write at last 4B

    /*===============================tagv dina logic===============================*/

    way_tagv_dina(i) := Mux(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr,
      B(0, CacheConfig.TagvWidth bits), request_buffer_tag ## True)
  }

  /*==============================================================================*/

  val data_ram = Seq.tabulate(CacheConfig.Ways, CacheConfig.Banks) { (i, j) =>
    val u = DataBankSram()
    u.io.input.addra := way_bank_addra(i)(j)
    u.io.input.dina  := way_bank_dina(i)(j)
    way_bank_douta(i)(j) := u.io.output.douta
    u.io.input.ena   := way_bank_ena(i)(j)
    u.io.input.wea   := way_bank_wea(i)(j)
    u
  }

  val tagv_ram = Seq.tabulate(CacheConfig.Ways) { i =>
    // [20:1] tag     [0:0] v
    val u = TagvSram()
    u.io.input.addra := way_tagv_addra(i)
    u.io.input.dina  := way_tagv_dina(i)
    way_tagv_douta(i) := u.io.output.douta
    u.io.input.ena   := way_tagv_ena(i)
    u.io.input.wea   := way_tagv_wea(i)
    u
  }

  main_state_is_idle    := main_state === main_idle
  main_state_is_cacop_wait := main_state === main_cacop_wait
  main_state_is_lookup  := (main_state === main_lookup) && lookup_valid
  main_state_is_replace := main_state === main_replace
  main_state_is_refill  := main_state === main_refill

  // wr_type/wr_addr/wr_wstrb/wr_data are declared but never driven in the
  // Verilog (icache never writes back); tied to zero here since SpinalHDL
  // forbids unassigned outputs.
  io.output.wr_type  := B(0, 3 bits)
  io.output.wr_addr  := B(0, 32 bits)
  io.output.wr_wstrb := B(0, 4 bits)
  io.output.wr_data  := B(0, 128 bits)
}
