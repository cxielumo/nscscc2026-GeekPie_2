package nscscc2026

import spinal.core._


case class ICache() extends Component {
  setDefinitionName("icache")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool ()
      val op = in Bool ()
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
    }

    val output = new Bundle {
      val addr_ok = out Bool ()
      val data_ok = out Bool ()
      val rdata = out Bits (32 bits)
      val rdata_next = out Bits (32 bits)
      val rdata_next_valid = out Bool ()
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

  val miss_buffer_replace_way = Reg(Bits(CacheConfig.Ways bits)) init 0
  val miss_buffer_ret_num     = Reg(Bits(2 bits)) // no reset in the Verilog
  val ret_num_add_one         = Bits(2 bits)

  // SRRIP replacement state: one 2-bit re-reference prediction value per line.
  val way_rrpv = Vec.fill(CacheConfig.Ways)(Vec.fill(CacheConfig.Sets)(Reg(UInt(2 bits)) init 0))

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
  val cache_hit = Bool()

  val way_load_word = Vec.fill(CacheConfig.Ways)(Bits(32 bits))
  val way_load_next_word = Vec.fill(CacheConfig.Ways)(Bits(32 bits))
  val way_data      = Vec.fill(CacheConfig.Ways)(Bits(128 bits))
  val load_res      = Bits(32 bits)
  val load_next_res = Bits(32 bits)

  val main_idle2lookup   = Bool()
  val main_lookup2lookup = Bool()

  val main_state_is_idle    = Bool()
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

  val req_or_inst_valid = Bool()

  val main_idle    = B"5'b00001"
  val main_lookup  = B"5'b00010"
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
      when(req_or_inst_valid && main_idle2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.input.op
        request_buffer_index  := real_index
        request_buffer_offset := real_offset
        request_buffer_wstrb  := io.input.wstrb
        request_buffer_wdata  := io.input.wdata

        request_buffer_cacop_op_mode := io.input.cacop_op_mode
        request_buffer_icacop        := io.input.icacop_op_en
      }
    }
    is(main_lookup) {
      when(req_or_inst_valid && main_lookup2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.input.op
        request_buffer_index  := real_index
        request_buffer_offset := real_offset
        request_buffer_wstrb  := io.input.wstrb
        request_buffer_wdata  := io.input.wdata

        request_buffer_cacop_op_mode := io.input.cacop_op_mode
        request_buffer_icacop        := io.input.icacop_op_en
      }.elsewhen(io.input.tlb_excp_cancel_req) {
        main_state := main_idle
      }.elsewhen(!cache_hit) {
        main_state := main_replace

        request_buffer_tag        := real_tag
        request_buffer_uncache_en := io.input.uncache_en && !request_buffer_icacop
        miss_buffer_replace_way   := replace_way
      }.otherwise {
        main_state := main_idle
      }
    }
    is(main_replace) {
      when(io.input.rd_rdy) {
        main_state := main_refill
        miss_buffer_ret_num := 0 // when get ret data, it will be sent to cpu directly.
      }
    }
    is(main_refill) {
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
    }
  }

  real_offset := Mux(io.input.icacop_op_en, io.input.cacop_op_addr_offset, io.input.offset)
  real_index  := Mux(io.input.icacop_op_en, io.input.cacop_op_addr_index, io.input.index)

  real_tag := Mux(request_buffer_icacop, io.input.cacop_op_addr_tag, io.input.tag)

  /*====================================main state idle=======================================*/

  req_or_inst_valid := io.input.valid || io.input.icacop_op_en

  main_idle2lookup := True

  io.output.icache_unbusy := main_state_is_idle

  /*===================================main state lookup======================================*/

  // tag compare
  for (i <- 0 until CacheConfig.Ways) {
    way_valid(i) := way_tagv_douta(i)(0)
    way_hit(i) := way_tagv_douta(i)(0) &&
        (real_tag === way_tagv_douta(i)(CacheConfig.TagvWidth - 1 downto 1)) // this signal will not maintain
  }
  cache_hit := way_hit.orR && !(io.input.uncache_en || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2) // uncache road reuse
  // when cache inst op mode2 no hit, main state machine will still go a round. implement easy.

  main_lookup2lookup := cache_hit

  io.output.addr_ok := ((main_state_is_idle && main_idle2lookup) || (main_state_is_lookup && main_lookup2lookup)) && !io.input.icacop_op_en // request can be get

  // data select
  for (i <- 0 until CacheConfig.Ways) {
    way_data(i) := way_bank_douta(i)(3) ## way_bank_douta(i)(2) ## way_bank_douta(i)(1) ## way_bank_douta(i)(0)

    way_load_word(i) := way_data(i).subdivideIn(32 bits)(request_buffer_offset(3 downto 2).asUInt)
    way_load_next_word(i) := way_data(i).subdivideIn(32 bits)((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))
  }

  load_res := (0 until CacheConfig.Ways)
    .map(i => Mux(way_hit(i), way_load_word(i), B(0, 32 bits)))
    .reduce(_ | _)
  load_next_res := (0 until CacheConfig.Ways)
    .map(i => Mux(way_hit(i), way_load_next_word(i), B(0, 32 bits)))
    .reduce(_ | _)

  /*====================================main state miss=======================================*/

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

  val sel_one_invalid_in = ~way_valid
  invalid_way     := Tools.firstOne(sel_one_invalid_in)
  has_invalid_way := Tools.firstOneNozero(sel_one_invalid_in)

  normal_repl_way := Mux(has_invalid_way, invalid_way, srrip_way) // Choose an invalid way first.

  cacop_chose_way := Tools.decode(request_buffer_offset(CacheConfig.WayIndexWidth - 1 downto 0))

  replace_way := Mux(cacop_op_mode0 || cacop_op_mode1, cacop_chose_way, B(0, CacheConfig.Ways bits)) |
      Mux(cacop_op_mode2, way_hit, B(0, CacheConfig.Ways bits)) |
      Mux(!request_buffer_icacop, normal_repl_way, B(0, CacheConfig.Ways bits))

  srrip_age_en := main_state_is_lookup && !cache_hit && !has_invalid_way &&
      !request_buffer_icacop && !io.input.uncache_en && !io.input.tlb_excp_cancel_req

  for (i <- 0 until CacheConfig.Ways) {
    when(main_state_is_lookup && cache_hit && way_hit(i) && !io.input.tlb_excp_cancel_req) {
      way_rrpv(i)(request_buffer_index.asUInt) := U(0, 2 bits)
    } elsewhen (srrip_age_en) {
      way_rrpv(i)(request_buffer_index.asUInt) := current_rrpv(i) + srrip_age_delta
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
  io.output.data_ok := (main_state_is_lookup && (cache_hit || io.input.tlb_excp_cancel_req)) ||
      (main_state_is_refill && (io.input.ret_valid && ((miss_buffer_ret_num === request_buffer_offset(3 downto 2)) || request_buffer_uncache_en)) &&
          !request_buffer_icacop) // when rd_req is not set, set data_ok directly.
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
  io.output.rdata := Mux(main_state_is_lookup, load_res, B(0, 32 bits)) |
      Mux(main_state_is_refill, io.input.ret_data, B(0, 32 bits))
  io.output.rdata_next := load_next_res
  io.output.rdata_next_valid := main_state_is_lookup &&
      cache_hit &&
      !request_buffer_offset(3 downto 2).andR &&
      !(request_buffer_uncache_en || request_buffer_icacop)

  for (i <- 0 until CacheConfig.Ways; j <- 0 until CacheConfig.Banks) {
    /*===============================bank addra logic==============================*/

    way_bank_addra(i)(j) := Mux(io.output.addr_ok, real_index, B(0, CacheConfig.IndexWidth bits)) | /*lookup*/
        Mux(!io.output.addr_ok, request_buffer_index, B(0, CacheConfig.IndexWidth bits))

    /*===============================bank we logic=================================*/

    way_bank_wea(i)(j) := Mux(main_state_is_refill &&
        (way_wr_en(i) && (miss_buffer_ret_num.asUInt === j)), B"4'hf", B(0, 4 bits))

    /*===============================bank dina logic===============================*/

    way_bank_dina(i)(j) := Mux(main_state_is_refill, refill_data, B(0, 32 bits))

    /*===============================bank ena logic================================*/

    way_bank_ena(i)(j) := (!(request_buffer_uncache_en || cacop_op_mode0)) || main_state_is_idle || main_state_is_lookup
  }

  for (i <- 0 until CacheConfig.Ways) {
    /*===============================tagv addra logic==============================*/

    way_tagv_addra(i) := Mux(io.output.addr_ok || (io.input.icacop_op_en &&
        (main_state_is_idle || main_state_is_lookup)), real_index, B(0, CacheConfig.IndexWidth bits)) |
        Mux(main_state_is_replace || main_state_is_refill, request_buffer_index, B(0, CacheConfig.IndexWidth bits))

    /*===============================tagv ena logic================================*/

    way_tagv_ena(i) := (!request_buffer_uncache_en) || main_state_is_idle || main_state_is_lookup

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
  main_state_is_lookup  := main_state === main_lookup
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
