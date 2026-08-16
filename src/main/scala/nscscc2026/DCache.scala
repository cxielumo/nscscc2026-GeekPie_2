package nscscc2026

import spinal.core._

case class DCacheBufferedRequest() extends Bundle {
  val op = Bool()
  val preld = Bool()
  val size = Bits(3 bits)
  val index = Bits(CacheConfig.IndexWidth bits)
  val tag = Bits(CacheConfig.TagWidth bits)
  val offset = Bits(4 bits)
  val wstrb = Bits(4 bits)
  val wdata = Bits(32 bits)
  val uncache = Bool()
  val dcacop = Bool()
  val cacopMode = Bits(2 bits)
  val tlbCancel = Bool()
  val scCancel = Bool()
  val translationStored = Bool()
}

case class DCache() extends Component {
  setDefinitionName("dcache")
  noIoPrefix()

  private val HitGroups = 4
  private val WaysPerHitGroup = CacheConfig.Ways / HitGroups
  require(CacheConfig.Ways % HitGroups == 0)

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool ()
      val op = in Bool ()          // cache inst treat as load, op is zero
      val size = in Bits (3 bits)
      val index = in Bits (CacheConfig.IndexWidth bits)
      val tag = in Bits (CacheConfig.TagWidth bits)
      val offset = in Bits (4 bits)
      val vaddr = in Bits (32 bits)
      val wstrb = in Bits (4 bits)
      val wdata = in Bits (32 bits)
      val uncache_en = in Bool ()
      val dcacop_op_en = in Bool ()
      val cacop_op_mode = in Bits (2 bits)
      val preld_en = in Bool ()
      val tlb_excp_cancel_req = in Bool ()
      val sc_cancel_req = in Bool ()
      val translation_stored = in Bool ()
      val rd_rdy = in Bool ()
      val ret_valid = in Bool ()
      val ret_last = in Bool ()
      val ret_data = in Bits (32 bits)
      val wr_rdy = in Bool ()
    }

    val output = new Bundle {
      val addr_ok = out Bool ()
      val data_ok = out Bool ()
      val rdata = out Bits (32 bits)
      val dcache_empty = out Bool ()
      val rd_req = out Bool ()
      val rd_type = out Bits (3 bits)
      val rd_addr = out Bits (32 bits)
      val rd_preld = out Bool ()
      val wr_req = out Bool ()
      val wr_type = out Bits (3 bits)
      val wr_addr = out Bits (32 bits)
      val wr_wstrb = out Bits (4 bits)
      val wr_data = out Bits (128 bits)
    }
  }

  val way_d_reg = Vec.fill(CacheConfig.Sets)(Reg(Bits(CacheConfig.Ways bits)))

  val request_uncache_en = Bool()

  // Ping-pong request storage. While one bank owns the active lookup, the
  // other bank samples the next request. A hit advances only this pointer;
  // miss/refill keeps the active bank frozen until the request completes.
  val requestBanks = Vec.fill(2)(Reg(DCacheBufferedRequest()).initZero())
  val activeRequestBank = Reg(Bool()) init False
  activeRequestBank.addAttribute("max_fanout", "32")

  val activeRequest = requestBanks(activeRequestBank.asUInt)
  val pendingRequest = requestBanks((!activeRequestBank).asUInt)

  val request_buffer_op = activeRequest.op
  val request_buffer_preld = activeRequest.preld
  val request_buffer_size = activeRequest.size
  val request_buffer_index = activeRequest.index
  val request_buffer_tag = activeRequest.tag
  val request_buffer_offset = activeRequest.offset
  val request_buffer_wstrb = activeRequest.wstrb
  val request_buffer_wdata = activeRequest.wdata
  val request_buffer_uncache_en = activeRequest.uncache
  val request_buffer_dcacop = activeRequest.dcacop
  val request_buffer_cacop_op_mode = activeRequest.cacopMode
  val request_buffer_tlb_cancel = activeRequest.tlbCancel
  val request_buffer_sc_cancel = activeRequest.scCancel
  val request_buffer_translation_stored = activeRequest.translationStored

  val pending_index = pendingRequest.index
  val pending_offset = pendingRequest.offset
  val pending_dcacop = pendingRequest.dcacop

  val pending_valid             = Reg(Bool()) init False
  val pending_translation_wait  = Reg(Bool()) init False
  val pending_translation_valid = Reg(Bool()) init False

  val miss_buffer_replace_way = Reg(Bits(CacheConfig.Ways bits)) init (0)
  val miss_buffer_ret_num     = Reg(Bits(2 bits)) // no reset in verilog
  val ret_num_add_one         = Bits(2 bits)

  val prefetch_refill_data  = Vec.fill(CacheConfig.Banks)(Reg(Bits(32 bits)) init (0))
  val prefetch_refill_valid = Reg(Bits(CacheConfig.Banks bits)) init (0)
  val prefetch_outstanding  = Reg(Bool()) init (False)
  val prefetch_merge_pending = Reg(Bool()) init (False)
  val prefetch_merge_offset  = Reg(Bits(2 bits)) init (0)
  val prefetch_line_vaddr    = Reg(Bits(30 bits)) init (0)

  // SRRIP replacement state: one 2-bit re-reference prediction value per line.
  val way_rrpv = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Sets)(Reg(UInt(2 bits)) init 0))

  val write_buffer_index  = Reg(Bits(CacheConfig.IndexWidth bits)) init (0)
  val write_buffer_wstrb  = Reg(Bits(4 bits)) init (0)
  val write_buffer_wdata  = Reg(Bits(32 bits)) init (0)
  val write_buffer_way    = Reg(Bits(CacheConfig.Ways bits)) init (0)
  val write_buffer_offset = Reg(Bits(4 bits)) init (0)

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
  val way_tagv_initialized = Bits(CacheConfig.Ways bits)

  val wr_match_way_bank = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Banks)(Bool()))

  val way_d = Bits(CacheConfig.Ways bits)

  val way_hit   = Bits(CacheConfig.Ways bits)
  val way_valid = Bits(CacheConfig.Ways bits)
  val cache_hit = Bool()
  val lookup_tag_group = Vec.fill(HitGroups)(Bits(CacheConfig.TagWidth bits))
  val group_hit = Vec.fill(HitGroups)(Bool())

  val way_load_word = Vec.fill(CacheConfig.Ways)(Bits(32 bits))
  val way_data      = Vec.fill(CacheConfig.Ways)(Bits(128 bits))
  val group_load_res = Vec.fill(HitGroups)(Bits(32 bits))
  val load_res      = Bits(32 bits)

  val replace_data    = Bits(128 bits)
  val replace_d       = Bool()
  val replace_v       = Bool()
  val replace_tag     = Bits(CacheConfig.TagWidth bits)
  val current_rrpv     = Vec(UInt(2 bits), CacheConfig.Ways)
  val srrip_candidates = Bits(CacheConfig.Ways bits)
  val srrip_way        = Bits(CacheConfig.Ways bits)
  val srrip_max_rrpv   = UInt(2 bits)
  val srrip_age_delta  = UInt(2 bits)
  val srrip_age_en     = Bool()
  val replace_way     = Bits(CacheConfig.Ways bits)
  val invalid_way     = Bits(CacheConfig.Ways bits)
  val has_invalid_way = Bool()
  val normal_repl_way = Bits(CacheConfig.Ways bits)
  val cacop_chose_way = Bits(CacheConfig.Ways bits)

  val main_idle2lookup   = Bool()
  val main_lookup2lookup = Bool()

  val main_state_is_idle    = Bool()
  val main_state_is_lookup  = Bool()
  val main_state_is_replace = Bool()
  val main_state_is_refill  = Bool()

  val write_state_is_full = Bool()

  val uncache_wr        = Bool()
  val uncache_wr_buffer = Reg(Bool()) // no reset in verilog
  val uncache_wr_type   = Bits(3 bits)

  val way_wr_en = Bits(CacheConfig.Ways bits)

  val refill_data = Bits(32 bits)
  val write_in    = Bits(32 bits)

  val cacop_op_mode0 = Bool()
  val cacop_op_mode1 = Bool()
  val cacop_op_mode2 = Bool()

  val cacop_op_mode2_hit_wr        = Bool()
  val cacop_op_mode2_hit_wr_buffer = Reg(Bool()) // no reset in verilog

  val req_or_inst_valid = Bool()

  // localparam state encodings
  val main_idle    = B"5'b00001"
  val main_lookup  = B"5'b00010"
  val main_miss    = B"5'b00100"
  val main_replace = B"5'b01000"
  val main_refill  = B"5'b10000"
  val write_buffer_idle  = B"1'b0"
  val write_buffer_write = B"1'b1"

  val main_state         = Reg(Bits(5 bits)) init (main_idle)
  val write_buffer_state = Reg(Bits(1 bit)) init (write_buffer_idle)

  val rd_req_buffer = Reg(Bool()) init (False)

  val wr_req  = Reg(Bool()) init (False)
  val addr_ok = Bool()
  val rd_req  = Bool()

  val prefetch_refill_active    = Bool()
  val prefetch_merge_req        = Bool()
  val prefetch_merge_addr_ok    = Bool()
  val prefetch_merge_ret_hit    = Bool()
  val prefetch_merge_data_ready = Bool()
  val prefetch_merge_data_ok    = Bool()
  val prefetch_merge_rdata      = Bits(32 bits)

  val accepting_request      = Bool()
  val direct_accept          = Bool()
  val direct_accept_state    = Bool()
  val pending_accept         = Bool()
  val pending_payload_sample = Bool()
  val replay_pending         = Bool()
  val pending_replay_blocked = Bool()
  val lookup_tag             = Bits(CacheConfig.TagWidth bits)
  val lookup_read_index      = Bits(CacheConfig.IndexWidth bits)

  val live_cancel_req = io.input.tlb_excp_cancel_req || io.input.sc_cancel_req
  val cancel_req = Mux(request_buffer_translation_stored && (main_state =/= main_idle),
    request_buffer_tlb_cancel || request_buffer_sc_cancel, live_cancel_req)
  // Any demand access that cannot be served by the stream buffer invalidates it.
  // Only tear down an ARMED idle buffer: while the preld itself is still being
  // processed (blocking), a trailing request must wait, not kill the fill.
  val prefetch_cancel_req = prefetch_outstanding && main_state_is_idle &&
      ((io.input.valid && !io.input.preld_en && !prefetch_merge_req) || io.input.dcacop_op_en)
  // state machine
  // main loop
  switch(main_state) {
    is(main_idle) {
      when(replay_pending) {
        main_state := main_lookup
      }.elsewhen(direct_accept_state) {
        main_state := main_lookup
      }
    }
    is(main_lookup) {
      when(direct_accept_state) {
        main_state := main_lookup
      } elsewhen (cancel_req) {
        main_state := main_idle
      } elsewhen (request_buffer_preld && request_uncache_en) {
        main_state := main_idle // preld to an uncached region is an architectural nop
      } elsewhen (!cache_hit) {
        // uncache wr --> wr_req 1
        // uncache rd, cacop(code==0) --> wr_req 0
        // cacop(code==1, 2), cache st, cache ld --> wr_req (dirty && valid)
        // preld installs nothing, so it never evicts (no writeback needed)
        when((uncache_wr || ((replace_d && replace_v) && (!request_uncache_en || cacop_op_mode2_hit_wr) && !cacop_op_mode0)) && !request_buffer_preld) {
          main_state := main_miss
        } otherwise {
          main_state := main_replace
        }

        uncache_wr_buffer            := uncache_wr
        miss_buffer_replace_way      := replace_way
        cacop_op_mode2_hit_wr_buffer := cacop_op_mode2_hit_wr
      } otherwise {
        main_state := main_idle
      }
    }
    is(main_miss) {
      when(io.input.wr_rdy) {
        main_state := main_replace
        wr_req     := True
      }
    }
    is(main_replace) {
      when(prefetch_cancel_req) {
        main_state := main_idle
      } elsewhen (io.input.rd_rdy && (!request_buffer_preld || rd_req)) {
        main_state          := main_refill
        // preld fetches only its own word into the stream buffer; start at that word.
        miss_buffer_ret_num := Mux(request_buffer_preld,
          request_buffer_offset(3 downto 2), B"2'b00") // when get ret data, it will be sent to cpu directly.
      }
      wr_req := False
    }
    is(main_refill) {
      when((io.input.ret_valid && io.input.ret_last) || !rd_req_buffer) { // when rd_req is not set, go to next state directly
        main_state := main_idle
      } otherwise {
        when(io.input.ret_valid) {
          miss_buffer_ret_num := ret_num_add_one
        }
      }
    }
    default {
      main_state := main_idle
    }
  }

  // The non-active bank is always free while addr_ok is asserted. Sample it
  // independently of request valid; only direct_accept/pending_accept commits
  // that speculative payload. This keeps hit feedback off all wide bank CEs.
  for (bank <- 0 until 2) {
    val bankIsActive = if (bank == 0) !activeRequestBank else activeRequestBank
    val bankIsAvailable = !bankIsActive

    when(pending_payload_sample && bankIsAvailable) {
      requestBanks(bank).op                := io.input.op
      requestBanks(bank).preld             := io.input.preld_en
      requestBanks(bank).size              := io.input.size
      requestBanks(bank).index             := io.input.index
      requestBanks(bank).tag               := io.input.tag
      requestBanks(bank).offset            := io.input.offset
      requestBanks(bank).wstrb             := io.input.wstrb
      requestBanks(bank).wdata             := io.input.wdata
      requestBanks(bank).uncache           := io.input.uncache_en
      requestBanks(bank).dcacop            := io.input.dcacop_op_en
      requestBanks(bank).cacopMode         := io.input.cacop_op_mode
      requestBanks(bank).tlbCancel         := io.input.tlb_excp_cancel_req
      requestBanks(bank).scCancel          := io.input.sc_cancel_req
      requestBanks(bank).translationStored := io.input.translation_stored
    }

    // Fall-through translation returns one cycle after acceptance. Patch the
    // waiting bank in place; if replay happens now, the same edge also makes
    // this bank active for the following lookup cycle.
    when(pending_translation_wait && bankIsAvailable) {
      requestBanks(bank).tag               := io.input.tag
      requestBanks(bank).uncache           := io.input.uncache_en
      requestBanks(bank).tlbCancel         := io.input.tlb_excp_cancel_req
      requestBanks(bank).scCancel          := io.input.sc_cancel_req
      requestBanks(bank).translationStored := True
    }

    // A miss retains the active bank beyond this lookup cycle. Capture the
    // translated metadata before entering replace/refill; hits discard it.
    when(main_state_is_lookup && !direct_accept_state && !cancel_req &&
        !(request_buffer_preld && request_uncache_en) && !cache_hit && bankIsActive) {
      requestBanks(bank).tag               := lookup_tag
      requestBanks(bank).uncache           := request_uncache_en
      requestBanks(bank).tlbCancel         := cancel_req && io.input.tlb_excp_cancel_req
      requestBanks(bank).scCancel          := cancel_req && io.input.sc_cancel_req
      requestBanks(bank).translationStored := True
    }
  }

  when(direct_accept_state || replay_pending) {
    activeRequestBank := !activeRequestBank
  }

  when(pending_accept) {
    pending_valid             := True
    pending_translation_wait  := !io.input.translation_stored
    pending_translation_valid := io.input.translation_stored
  }.elsewhen(replay_pending) {
    pending_valid             := False
    pending_translation_wait  := False
    pending_translation_valid := False
  }.elsewhen(pending_translation_wait) {
    pending_translation_wait  := False
    pending_translation_valid := True
  }

  // hit write state
  switch(write_buffer_state) {
    is(write_buffer_idle) {
      when(main_state_is_lookup && cache_hit && request_buffer_op && !cancel_req) {
        write_buffer_state := write_buffer_write

        write_buffer_index  := request_buffer_index
        write_buffer_wstrb  := request_buffer_wstrb
        write_buffer_wdata  := request_buffer_wdata
        write_buffer_offset := request_buffer_offset
        write_buffer_way    := way_hit
      }
    }
    is(write_buffer_write) {
      when(main_state_is_lookup && cache_hit && request_buffer_op && !cancel_req) {
        write_buffer_state := write_buffer_write

        write_buffer_index  := request_buffer_index
        write_buffer_wstrb  := request_buffer_wstrb
        write_buffer_wdata  := request_buffer_wdata
        write_buffer_offset := request_buffer_offset
        write_buffer_way    := way_hit
      } otherwise {
        write_buffer_state := write_buffer_idle
      }
    }
  }

  /*====================================main state idle=======================================*/

  req_or_inst_valid := io.input.valid || io.input.dcacop_op_en || io.input.preld_en

  // state change condition, write hit cache block write do not conflict with lookup read and cacop
  // A load served by the prefetch stream buffer must not also enter the FSM.
  main_idle2lookup := !(write_state_is_full && ((write_buffer_offset(3 downto 2) === io.input.offset(3 downto 2)) || io.input.dcacop_op_en)) &&
      !prefetch_merge_addr_ok

  val tagvInitialized = way_tagv_initialized.andR
  io.output.dcache_empty := tagvInitialized && main_state_is_idle &&
      !pending_valid && !prefetch_merge_pending
  // addr_ok logic

  /*===================================main state lookup======================================*/

  // tag compare
  for (g <- 0 until HitGroups) {
    lookup_tag_group(g) := lookup_tag
    lookup_tag_group(g).addAttribute("keep", "true")
    lookup_tag_group(g).addAttribute("max_fanout", "8")
  }

  for (i <- 0 until CacheConfig.Ways) {
    val hitGroup = i / WaysPerHitGroup
    way_valid(i) := way_tagv_douta(i)(0)
    way_hit(i) := way_tagv_douta(i)(0) &&
        (lookup_tag_group(hitGroup) === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1)) // this signal will not maintain
  }
  for (g <- 0 until HitGroups) {
    val firstWay = g * WaysPerHitGroup
    val lastWay = firstWay + WaysPerHitGroup
    group_hit(g) := way_hit(lastWay - 1 downto firstWay).orR
    group_hit(g).addAttribute("keep", "true")
  }

  lookup_tag := Mux(request_buffer_translation_stored, request_buffer_tag, io.input.tag)
  cache_hit := group_hit.asBits.orR && !(request_uncache_en || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2) // uncache road reuse
  // when cache inst op mode2 no hit, main state machine will still go a round. implement easy.

  main_lookup2lookup := !(write_state_is_full && ((write_buffer_offset(3 downto 2) === io.input.offset(3 downto 2)) || io.input.dcacop_op_en)) &&
      !(request_buffer_op && !io.input.op && ((request_buffer_offset(3 downto 2) === io.input.offset(3 downto 2)) || io.input.dcacop_op_en)) &&
      cache_hit && !prefetch_merge_addr_ok

  prefetch_refill_active := main_state_is_refill && prefetch_outstanding
  // Stream-buffer preld holds a single word: merge only a load to that exact word.
  prefetch_merge_req := io.input.valid && !io.input.op && !io.input.preld_en &&
      !io.input.dcacop_op_en && !live_cancel_req &&
      (io.input.vaddr(31 downto 2) === prefetch_line_vaddr)
  prefetch_merge_addr_ok := prefetch_outstanding && !prefetch_merge_pending && prefetch_merge_req &&
      main_state_is_idle && !pending_valid

  // Capacity-based ready removes the current hit result from the EXE ready
  // path.  A blocked request is accepted into pending and replayed in order.
  addr_ok := tagvInitialized &&
      ((main_state === main_idle) || (main_state === main_lookup)) && !pending_valid
  io.output.addr_ok := addr_ok

  accepting_request := req_or_inst_valid && addr_ok && !prefetch_merge_addr_ok
  direct_accept := accepting_request &&
      ((main_state_is_idle && main_idle2lookup) ||
       (main_state_is_lookup && main_lookup2lookup && !cancel_req))
  // Request validity advances only the narrow bank pointer/state. The free
  // bank samples by capacity, independently of cache_hit.
  direct_accept_state := direct_accept
  pending_payload_sample := addr_ok
  Seq(direct_accept_state, pending_payload_sample).foreach { signal =>
    signal.addAttribute("keep", "true")
    signal.addAttribute("max_fanout", "16")
  }
  pending_accept := accepting_request && !direct_accept
  pending_replay_blocked := write_state_is_full &&
      ((write_buffer_offset(3 downto 2) === pending_offset(3 downto 2)) || pending_dcacop)
  replay_pending := main_state_is_idle && pending_valid &&
      (pending_translation_valid || pending_translation_wait) &&
      !pending_replay_blocked && !prefetch_merge_pending

  // data select
  for (i <- 0 until CacheConfig.Ways) {
    way_data(i) := way_bank_douta(i)(3) ## way_bank_douta(i)(2) ## way_bank_douta(i)(1) ## way_bank_douta(i)(0)

    way_load_word(i) := way_bank_douta(i)(request_buffer_offset(3 downto 2).asUInt)
  }

  for (g <- 0 until HitGroups) {
    val firstWay = g * WaysPerHitGroup
    val lastWay = firstWay + WaysPerHitGroup
    group_load_res(g) := Tools.balancedBitsOr((firstWay until lastWay)
      .map(i => Mux(way_hit(i), way_load_word(i), B(0, 32 bits))))
    group_load_res(g).addAttribute("keep", "true")
  }
  load_res := Tools.balancedBitsOr((0 until HitGroups).map(group_load_res(_)))

  request_uncache_en := Mux(request_buffer_translation_stored,
    request_buffer_uncache_en, io.input.uncache_en) && !request_buffer_dcacop

  uncache_wr := request_uncache_en && request_buffer_op && !cacop_op_mode1 && !cacop_op_mode2_hit_wr
  // data_ok logic

  for (i <- 0 until CacheConfig.Ways) {
    current_rrpv(i) := way_rrpv(i)(request_buffer_index.asUInt)
    srrip_candidates(i) := current_rrpv(i) === srrip_max_rrpv
  }

  // Repeated SRRIP aging is equivalent to selecting the largest RRPV.
  // Break ties toward way 0 to match first-one replacement behavior.
  srrip_max_rrpv := (1 until CacheConfig.Ways).foldLeft(current_rrpv(0)) { (maxRrpv, i) =>
    Mux(maxRrpv >= current_rrpv(i), maxRrpv, current_rrpv(i))
  }
  srrip_way       := Tools.firstOne(srrip_candidates)
  srrip_age_delta := U(3, 2 bits) - srrip_max_rrpv

  invalid_way     := Tools.firstOne(~way_valid)
  has_invalid_way := Tools.firstOneNozero(~way_valid)

  normal_repl_way := Mux(has_invalid_way, invalid_way, srrip_way) // Choose an invalid way first.

  cacop_chose_way := Tools.decode(request_buffer_offset(CacheConfig.WayIndexWidth - 1 downto 0))

  replace_way := Mux(cacop_op_mode0 || cacop_op_mode1, cacop_chose_way, B(0, CacheConfig.Ways bits)) |
      Mux(cacop_op_mode2, way_hit, B(0, CacheConfig.Ways bits)) |
      Mux(!request_buffer_dcacop, normal_repl_way, B(0, CacheConfig.Ways bits))

  srrip_age_en := main_state_is_lookup && !cache_hit && !has_invalid_way &&
      !request_buffer_dcacop && !request_uncache_en && !cancel_req

  for (i <- 0 until CacheConfig.Ways) {
    when(main_state_is_lookup && cache_hit && way_hit(i) && !cancel_req) {
      way_rrpv(i)(request_buffer_index.asUInt) := U(0, 2 bits)
    } elsewhen (srrip_age_en) {
      way_rrpv(i)(request_buffer_index.asUInt) := current_rrpv(i) + srrip_age_delta
    } elsewhen (main_state_is_refill && io.input.ret_valid && io.input.ret_last &&
        !(request_buffer_uncache_en || request_buffer_dcacop) &&
        !request_buffer_preld && miss_buffer_replace_way(i)) {
      way_rrpv(i)(request_buffer_index.asUInt) := U(2, 2 bits)
    }
  }

  way_d := way_d_reg(request_buffer_index.asUInt) |
      Mux((write_buffer_index === request_buffer_index) && write_state_is_full,
        write_buffer_way, B(0, CacheConfig.Ways bits))

  replace_d := (replace_way & way_d).orR
  replace_v := (replace_way & way_valid).orR

  /*====================================main state miss=======================================*/

  replace_tag := (0 until CacheConfig.Ways)
    .map(i => Mux(miss_buffer_replace_way(i),
      way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1), B(0, CacheConfig.TagWidth bits)))
    .reduce(_ | _)

  replace_data := (0 until CacheConfig.Ways)
    .map(i => Mux(miss_buffer_replace_way(i), way_data(i), B(0, 128 bits)))
    .reduce(_ | _)

  io.output.wr_type := Mux(uncache_wr_buffer, uncache_wr_type, B"3'b100") // replace cache line
  io.output.wr_addr := Mux(uncache_wr_buffer,
    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
    replace_tag ## request_buffer_index ## B"4'b0000")
  io.output.wr_data  := Mux(uncache_wr_buffer, B(0, 96 bits) ## request_buffer_wdata, replace_data)
  io.output.wr_wstrb := Mux(uncache_wr_buffer, request_buffer_wstrb, B"4'hf")

  io.output.wr_req := wr_req

  /*==================================main state replace======================================*/

  uncache_wr_type := request_buffer_size

  // EXE holds preld until this fill completes, so instruction fetch can safely
  // keep priority while the downstream pipeline is blocked.
  rd_req    := main_state_is_replace &&
      !(uncache_wr_buffer || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2)
  io.output.rd_req := rd_req

  io.output.rd_type := Mux(request_buffer_uncache_en, request_buffer_size,
    Mux(request_buffer_preld, B"3'b010", B"3'b100"))
  io.output.rd_addr := Mux(request_buffer_uncache_en,
    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
    Mux(request_buffer_preld,
      request_buffer_tag ## request_buffer_index ## request_buffer_offset(3 downto 2) ## B"2'b00",
      request_buffer_tag ## request_buffer_index ## B"4'b0000"))
  io.output.rd_preld := request_buffer_preld && rd_req

  /*===================================main state refill======================================*/

  // write process will not block pipeline
  // preld ins will not block pipeline      ps:preld is not real mem inst, this operation is controled in pipeline
  prefetch_merge_ret_hit := prefetch_refill_active && io.input.ret_valid &&
      (miss_buffer_ret_num === prefetch_merge_offset)
  prefetch_merge_data_ready := prefetch_refill_valid(prefetch_merge_offset.asUInt) || prefetch_merge_ret_hit
  prefetch_merge_data_ok := prefetch_merge_pending && prefetch_merge_data_ready && !cancel_req
  prefetch_merge_rdata := Mux(prefetch_merge_ret_hit, io.input.ret_data,
    prefetch_refill_data(prefetch_merge_offset.asUInt))

  io.output.data_ok := (((main_state_is_lookup && (cache_hit || request_buffer_op || cancel_req)) ||
      (main_state_is_refill && (!request_buffer_op && (io.input.ret_valid && ((miss_buffer_ret_num === request_buffer_offset(3 downto 2)) || request_buffer_uncache_en))))) &&
      !(request_buffer_preld || request_buffer_dcacop)) || prefetch_merge_data_ok // when rd_req is not set, set data_ok directly.
  // rdata connect with ret_data directly. maintain one clock only

  when(accepting_request && io.input.preld_en) {
    prefetch_refill_valid := B(0, CacheConfig.Banks bits)
    prefetch_line_vaddr    := io.input.vaddr(31 downto 2)
  } elsewhen (prefetch_refill_active && !prefetch_cancel_req && io.input.ret_valid) {
    prefetch_refill_data(miss_buffer_ret_num.asUInt) := io.input.ret_data
    prefetch_refill_valid(miss_buffer_ret_num.asUInt) := True
  }

  when(cancel_req || prefetch_cancel_req) {
    prefetch_outstanding := False
  } elsewhen (main_state_is_lookup && request_buffer_preld && !cache_hit && !request_uncache_en) {
    prefetch_outstanding := True
  } elsewhen (prefetch_merge_data_ok) {
    prefetch_outstanding := False // single-serve: disarm once the buffered word is consumed
  }

  when(cancel_req) {
    prefetch_merge_pending := False
  } elsewhen (prefetch_merge_data_ok) {
    prefetch_merge_pending := False
  } elsewhen (prefetch_merge_addr_ok) {
    prefetch_merge_pending := True
    prefetch_merge_offset  := io.input.offset(3 downto 2)
  }

  write_in := Mux(request_buffer_wstrb(3), request_buffer_wdata(31 downto 24), io.input.ret_data(31 downto 24)) ##
      Mux(request_buffer_wstrb(2), request_buffer_wdata(23 downto 16), io.input.ret_data(23 downto 16)) ##
      Mux(request_buffer_wstrb(1), request_buffer_wdata(15 downto 8), io.input.ret_data(15 downto 8)) ##
      Mux(request_buffer_wstrb(0), request_buffer_wdata(7 downto 0), io.input.ret_data(7 downto 0))

  refill_data := Mux(request_buffer_op && (request_buffer_offset(3 downto 2) === miss_buffer_ret_num), write_in, io.input.ret_data)

  way_wr_en := miss_buffer_replace_way & Mux(io.input.ret_valid && !request_buffer_preld,
    B((BigInt(1) << CacheConfig.Ways) - 1, CacheConfig.Ways bits), B(0, CacheConfig.Ways bits))

  // add one
  ret_num_add_one := (miss_buffer_ret_num(1) ^ miss_buffer_ret_num(0)) ## (miss_buffer_ret_num(0) ^ True)

  when(rd_req) {
    rd_req_buffer := True
  } elsewhen (main_state_is_refill && (io.input.ret_valid && io.input.ret_last)) {
    rd_req_buffer := False
  }

  /*==========================================================================================*/

  // refill or write state update dirty reg
  when(main_state_is_refill && ((io.input.ret_valid && io.input.ret_last &&
      !request_buffer_preld) || !rd_req_buffer) &&
      (!(request_buffer_uncache_en || cacop_op_mode0))) {
    for (i <- 0 until CacheConfig.Ways) {
      when(miss_buffer_replace_way(i)) {
        way_d_reg(request_buffer_index.asUInt)(i) := request_buffer_op
      }
    }
  } elsewhen (write_state_is_full) {
    way_d_reg(write_buffer_index.asUInt) := way_d_reg(write_buffer_index.asUInt) | write_buffer_way
  }

  // cache ins control signal
  cacop_op_mode0 := request_buffer_dcacop && (request_buffer_cacop_op_mode === B"2'b00")
  cacop_op_mode1 := request_buffer_dcacop && ((request_buffer_cacop_op_mode === B"2'b01") || (request_buffer_cacop_op_mode === B"2'b11"))
  cacop_op_mode2 := request_buffer_dcacop && (request_buffer_cacop_op_mode === B"2'b10")

  cacop_op_mode2_hit_wr := cacop_op_mode2 && way_hit.orR

  // output
  io.output.rdata := Mux(prefetch_merge_data_ok, prefetch_merge_rdata,
    Mux(main_state_is_lookup, load_res, B(0, 32 bits)) |
      Mux(main_state_is_refill, io.input.ret_data, B(0, 32 bits)))

  // SRAM reads in idle/lookup are speculative; only direct_accept transfers
  // request ownership.  Keep cancel/prefetch control out of the BRAM address
  // path, while preserving buffered addresses during replay and refill.
  lookup_read_index := Mux(replay_pending, pending_index,
    Mux(main_state_is_idle || main_state_is_lookup, io.input.index, request_buffer_index))

  for (i <- 0 until CacheConfig.Ways; j <- 0 until CacheConfig.Banks) {
    /*===============================bank addra logic==============================*/

    wr_match_way_bank(i)(j) := write_state_is_full && (write_buffer_way(i) && (write_buffer_offset(3 downto 2) === B(j, 2 bits)))

    way_bank_addra(i)(j) := Mux(
      wr_match_way_bank(i)(j),
      write_buffer_index,
      lookup_read_index
    )

    /*===============================bank we logic=================================*/

    way_bank_wea(i)(j) := Mux(wr_match_way_bank(i)(j), write_buffer_wstrb, B(0, 4 bits)) |
        Mux(main_state_is_refill && (way_wr_en(i) && (miss_buffer_ret_num === B(j, 2 bits))), B"4'hf", B(0, 4 bits))

    /*===============================bank dina logic=================================*/

    way_bank_dina(i)(j) := Mux(write_state_is_full, write_buffer_wdata, B(0, 32 bits)) |
        Mux(main_state_is_refill, refill_data, B(0, 32 bits))

    /*===============================bank ena logic=================================*/

    way_bank_ena(i)(j) := (!(request_buffer_uncache_en || cacop_op_mode0)) || main_state_is_idle || main_state_is_lookup
  }

  for (i <- 0 until CacheConfig.Ways) {
    /*===============================tagv addra logic=================================*/

    way_tagv_addra(i) := lookup_read_index

    /*===============================tagv ena logic=================================*/

    way_tagv_ena(i) := (!request_buffer_uncache_en) || main_state_is_idle || main_state_is_lookup

    /*===============================tagv wea logic=================================*/

    way_tagv_wea(i) := miss_buffer_replace_way(i) && main_state_is_refill &&
        ((io.input.ret_valid && io.input.ret_last && !request_buffer_preld) ||
          cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr_buffer) // write at least 4B

    /*===============================tagv dina logic=================================*/

    way_tagv_dina(i) := Mux(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr_buffer,
      B(0, CacheConfig.TagvWidth bits), request_buffer_tag ## B"1'b1")
  }

  /*==============================================================================*/

  val data_ram = Seq.tabulate(CacheConfig.Ways, CacheConfig.Banks) { (i, j) =>
    val u = DataBankSram()
    u.setName(s"data_ram_way_${i}_bank_$j")
    u.io.input.addra := way_bank_addra(i)(j)
    u.io.input.dina  := way_bank_dina(i)(j)
    way_bank_douta(i)(j) := u.io.output.douta
    u.io.input.ena := way_bank_ena(i)(j)
    u.io.input.wea := way_bank_wea(i)(j)
    u
  }

  val tagv_ram = Seq.tabulate(CacheConfig.Ways) { i =>
    // [20:1] tag     [0:0] v
    val u = TagvSram()
    u.setName(s"tagv_ram_way_$i")
    u.io.input.addra := way_tagv_addra(i)
    u.io.input.dina  := way_tagv_dina(i)
    way_tagv_douta(i) := u.io.output.douta
    way_tagv_initialized(i) := u.io.output.initialized
    u.io.input.ena := way_tagv_ena(i)
    u.io.input.wea := way_tagv_wea(i)
    u
  }

  main_state_is_idle    := main_state === main_idle
  main_state_is_lookup  := main_state === main_lookup
  main_state_is_replace := main_state === main_replace
  main_state_is_refill  := main_state === main_refill

  write_state_is_full := write_buffer_state === write_buffer_write
}
