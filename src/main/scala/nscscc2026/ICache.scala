package nscscc2026

import spinal.core._

/** 1:1 port of chiplab/IP/myCPU/icache.v (openLA500 two-way set-associative
  * instruction cache, 256 sets x 16B lines, miss state machine, uncache
  * support, CACOP support, random replacement via lfsr).
  */
case class ICache() extends Component {
  setDefinitionName("icache")
  noIoPrefix()

  val io = new Bundle {
    // to from cpu
    val valid                = in  Bool ()
    val op                   = in  Bool ()
    val index                = in  Bits (8 bits)
    val tag                  = in  Bits (20 bits)
    val offset               = in  Bits (4 bits)
    val wstrb                = in  Bits (4 bits)
    val wdata                = in  Bits (32 bits)
    val addr_ok              = out Bool ()
    val data_ok              = out Bool ()
    val rdata                = out Bits (32 bits)
    val rdata_next           = out Bits (32 bits)
    val rdata_next_valid     = out Bool ()
    val uncache_en           = in  Bool ()
    val icacop_op_en         = in  Bool ()
    val cacop_op_mode        = in  Bits (2 bits)
    val cacop_op_addr_index  = in  Bits (8 bits) // this signal from mem stage's va
    val cacop_op_addr_tag    = in  Bits (20 bits)
    val cacop_op_addr_offset = in  Bits (4 bits)
    val icache_unbusy        = out Bool ()
    val tlb_excp_cancel_req  = in  Bool ()
    // to from axi
    val rd_req               = out Bool ()
    val rd_type              = out Bits (3 bits)
    val rd_addr              = out Bits (32 bits)
    val rd_rdy               = in  Bool ()
    val ret_valid            = in  Bool ()
    val ret_last             = in  Bool ()
    val ret_data             = in  Bits (32 bits)
    val wr_req               = out Bool ()
    val wr_type              = out Bits (3 bits)
    val wr_addr              = out Bits (32 bits)
    val wr_wstrb             = out Bits (4 bits)
    val wr_data              = out Bits (128 bits)
    val wr_rdy               = in  Bool ()
    // to perf_counter
    val cache_miss           = out Bool ()
  }

  val request_buffer_op            = Reg(Bool())        init False
  val request_buffer_index         = Reg(Bits(8 bits))  init 0
  val request_buffer_tag           = Reg(Bits(20 bits)) init 0
  val request_buffer_offset        = Reg(Bits(4 bits))  init 0
  val request_buffer_wstrb         = Reg(Bits(4 bits))  init 0
  val request_buffer_wdata         = Reg(Bits(32 bits)) init 0
  val request_buffer_uncache_en    = Reg(Bool())        init False
  val request_buffer_icacop        = Reg(Bool())        init False
  val request_buffer_cacop_op_mode = Reg(Bits(2 bits))  init 0

  val miss_buffer_replace_way = Reg(Bits(2 bits)) init 0
  val miss_buffer_ret_num     = Reg(Bits(2 bits)) // no reset in the Verilog
  val ret_num_add_one         = Bits(2 bits)

  val way_bank_addra = Vec.fill(2)(Vec.fill(4)(Bits(8 bits)))
  val way_bank_dina  = Vec.fill(2)(Vec.fill(4)(Bits(32 bits)))
  val way_bank_douta = Vec.fill(2)(Vec.fill(4)(Bits(32 bits)))
  val way_bank_ena   = Vec.fill(2)(Vec.fill(4)(Bool()))
  val way_bank_wea   = Vec.fill(2)(Vec.fill(4)(Bits(4 bits)))

  val way_tagv_addra = Vec.fill(2)(Bits(8 bits))
  val way_tagv_dina  = Vec.fill(2)(Bits(21 bits))
  val way_tagv_douta = Vec.fill(2)(Bits(21 bits))
  val way_tagv_ena   = Vec.fill(2)(Bool())
  val way_tagv_wea   = Vec.fill(2)(Bool())

  val way_hit   = Bits(2 bits)
  val cache_hit = Bool()

  val way_load_word = Vec.fill(2)(Bits(32 bits))
  val way_load_next_word = Vec.fill(2)(Bits(32 bits))
  val way_data      = Vec.fill(2)(Bits(128 bits))
  val load_res      = Bits(32 bits)
  val load_next_res = Bits(32 bits)

  val main_idle2lookup   = Bool()
  val main_lookup2lookup = Bool()

  val main_state_is_idle    = Bool()
  val main_state_is_lookup  = Bool()
  val main_state_is_replace = Bool()
  val main_state_is_refill  = Bool()

  val way_wr_en = Bits(2 bits)

  val refill_data = Bits(32 bits)

  val cacop_op_mode0 = Bool()
  val cacop_op_mode1 = Bool()
  val cacop_op_mode2 = Bool()

  val random_val            = Bits(2 bits)
  val chosen_way            = Bits(4 bits)
  val replace_way           = Bits(2 bits)
  val invalid_way           = Bits(2 bits)
  val has_invalid_way       = Bool()
  val rand_repl_way         = Bits(2 bits)
  val cacop_chose_way       = Bits(4 bits)
  val cacop_op_mode2_hit_wr = Bool()
  val cacop_op_mode2_no_hit = Bool()

  val lookup_way_hit_buffer = Reg(Bits(2 bits)) init 0

  val real_offset = Bits(4 bits)
  val real_tag    = Bits(20 bits)
  val real_index  = Bits(8 bits)

  val req_or_inst_valid = Bool()

  val main_idle    = B"5'b00001"
  val main_lookup  = B"5'b00010"
  val main_replace = B"5'b01000"
  val main_refill  = B"5'b10000"

  val main_state = Reg(Bits(5 bits)) init main_idle

  // output reg wr_req: only ever reset to 0 in the Verilog, never set
  val wr_req = Reg(Bool()) init False
  wr_req.allowUnsetRegToAvoidLatch
  io.wr_req := wr_req

  val rd_req_buffer = Reg(Bool()) init False

  // state machine
  // main loop
  switch(main_state) {
    is(main_idle) {
      when(req_or_inst_valid && main_idle2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.op
        request_buffer_index  := real_index
        request_buffer_offset := real_offset
        request_buffer_wstrb  := io.wstrb
        request_buffer_wdata  := io.wdata

        request_buffer_cacop_op_mode := io.cacop_op_mode
        request_buffer_icacop        := io.icacop_op_en
      }
    }
    is(main_lookup) {
      when(req_or_inst_valid && main_lookup2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.op
        request_buffer_index  := real_index
        request_buffer_offset := real_offset
        request_buffer_wstrb  := io.wstrb
        request_buffer_wdata  := io.wdata

        request_buffer_cacop_op_mode := io.cacop_op_mode
        request_buffer_icacop        := io.icacop_op_en
      }.elsewhen(io.tlb_excp_cancel_req) {
        main_state := main_idle
      }.elsewhen(!cache_hit) {
        main_state := main_replace

        request_buffer_tag        := real_tag
        request_buffer_uncache_en := io.uncache_en && !request_buffer_icacop
        miss_buffer_replace_way   := replace_way
      }.otherwise {
        main_state := main_idle
      }
    }
    is(main_replace) {
      when(io.rd_rdy) {
        main_state := main_refill
        miss_buffer_ret_num := 0 // when get ret data, it will be sent to cpu directly.
      }
    }
    is(main_refill) {
      when((io.ret_valid && io.ret_last) || !rd_req_buffer) { // when rd_req is not set, go to next state directly
        main_state := main_idle
      }.otherwise {
        when(io.ret_valid) {
          miss_buffer_ret_num := ret_num_add_one
        }
      }
    }
    default {
      main_state := main_idle
    }
  }

  real_offset := Mux(io.icacop_op_en, io.cacop_op_addr_offset, io.offset)
  real_index  := Mux(io.icacop_op_en, io.cacop_op_addr_index, io.index)

  real_tag := Mux(request_buffer_icacop, io.cacop_op_addr_tag, io.tag)

  /*====================================main state idle=======================================*/

  req_or_inst_valid := io.valid || io.icacop_op_en

  main_idle2lookup := True

  io.icache_unbusy := main_state_is_idle

  /*===================================main state lookup======================================*/

  // tag compare
  for (i <- 0 until 2) {
    way_hit(i) := way_tagv_douta(i)(0) && (real_tag === way_tagv_douta(i)(20 downto 1)) // this signal will not maintain
  }
  cache_hit := way_hit.orR && !(io.uncache_en || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2) // uncache road reuse
  // when cache inst op mode2 no hit, main state machine will still go a round. implement easy.

  main_lookup2lookup := cache_hit

  io.addr_ok := ((main_state_is_idle && main_idle2lookup) || (main_state_is_lookup && main_lookup2lookup)) && !io.icacop_op_en // request can be get

  // data select
  for (i <- 0 until 2) {
    way_data(i) := way_bank_douta(i)(3) ## way_bank_douta(i)(2) ## way_bank_douta(i)(1) ## way_bank_douta(i)(0)

    way_load_word(i) := way_data(i).subdivideIn(32 bits)(request_buffer_offset(3 downto 2).asUInt)
    way_load_next_word(i) := way_data(i).subdivideIn(32 bits)((request_buffer_offset(3 downto 2).asUInt + 1).resize(2))
  }

  load_res := Mux(way_hit(0), way_load_word(0), B(0, 32 bits)) |
              Mux(way_hit(1), way_load_word(1), B(0, 32 bits))
  load_next_res := Mux(way_hit(0), way_load_next_word(0), B(0, 32 bits)) |
                   Mux(way_hit(1), way_load_next_word(1), B(0, 32 bits))

  /*====================================main state miss=======================================*/

  chosen_way := Tools.decode(False ## random_val(0))

  val sel_one_invalid_in = ~(way_tagv_douta(1)(0) ## way_tagv_douta(0)(0))
  invalid_way     := Tools.firstOne(sel_one_invalid_in)
  has_invalid_way := Tools.firstOneNozero(sel_one_invalid_in)

  rand_repl_way := Mux(has_invalid_way, invalid_way, chosen_way(1 downto 0)) // chose invalid way first.

  cacop_chose_way := Tools.decode(False ## request_buffer_offset(0))

  replace_way := Mux(cacop_op_mode0 || cacop_op_mode1, cacop_chose_way(1 downto 0), B(0, 2 bits)) |
                 Mux(cacop_op_mode2, way_hit, B(0, 2 bits)) |
                 Mux(!request_buffer_icacop, rand_repl_way, B(0, 2 bits))

  /*==================================main state replace======================================*/

  io.rd_req := main_state_is_replace && !(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2)

  /*===================================main state refill======================================*/

  io.rd_type := Mux(request_buffer_uncache_en, B"3'b010", B"3'b100")
  io.rd_addr := Mux(request_buffer_uncache_en,
                    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
                    request_buffer_tag ## request_buffer_index ## B"4'b0000")

  // write process will not block pipeline
  io.data_ok := (main_state_is_lookup && (cache_hit || io.tlb_excp_cancel_req)) ||
                (main_state_is_refill && (io.ret_valid && ((miss_buffer_ret_num === request_buffer_offset(3 downto 2)) || request_buffer_uncache_en)) &&
                 !request_buffer_icacop) // when rd_req is not set, set data_ok directly.
  // rdata connect with ret_data directly. maintain one clock only

  refill_data := io.ret_data

  way_wr_en := miss_buffer_replace_way & Mux(io.ret_valid, B"2'b11", B"2'b00") // when rd_req is not set, ret_valid and ret_last will not be set. block will not be wr also.

  io.cache_miss := main_state_is_refill && io.ret_last && !(request_buffer_uncache_en || request_buffer_icacop)

  // add one
  ret_num_add_one(0) := miss_buffer_ret_num(0) ^ True
  ret_num_add_one(1) := miss_buffer_ret_num(1) ^ miss_buffer_ret_num(0)

  when(io.rd_req) {
    rd_req_buffer := True
  }.elsewhen(main_state_is_refill && (io.ret_valid && io.ret_last)) {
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
  io.rdata := Mux(main_state_is_lookup, load_res, B(0, 32 bits)) |
              Mux(main_state_is_refill, io.ret_data, B(0, 32 bits))
  io.rdata_next := load_next_res
  io.rdata_next_valid := main_state_is_lookup &&
                         cache_hit &&
                         !request_buffer_offset(3 downto 2).andR &&
                         !(request_buffer_uncache_en || request_buffer_icacop)

  for (i <- 0 until 2; j <- 0 until 4) {
    /*===============================bank addra logic==============================*/

    way_bank_addra(i)(j) := Mux(io.addr_ok, real_index, B(0, 8 bits)) | /*lookup*/
                            Mux(!io.addr_ok, request_buffer_index, B(0, 8 bits))

    /*===============================bank we logic=================================*/

    way_bank_wea(i)(j) := Mux(main_state_is_refill &&
                              (way_wr_en(i) && (miss_buffer_ret_num.asUInt === j)), B"4'hf", B(0, 4 bits))

    /*===============================bank dina logic===============================*/

    way_bank_dina(i)(j) := Mux(main_state_is_refill, refill_data, B(0, 32 bits))

    /*===============================bank ena logic================================*/

    way_bank_ena(i)(j) := (!(request_buffer_uncache_en || cacop_op_mode0)) || main_state_is_idle || main_state_is_lookup
  }

  for (i <- 0 until 2) {
    /*===============================tagv addra logic==============================*/

    way_tagv_addra(i) := Mux(io.addr_ok || (io.icacop_op_en &&
                             (main_state_is_idle || main_state_is_lookup)), real_index, B(0, 8 bits)) |
                         Mux(main_state_is_replace || main_state_is_refill, request_buffer_index, B(0, 8 bits))

    /*===============================tagv ena logic================================*/

    way_tagv_ena(i) := (!request_buffer_uncache_en) || main_state_is_idle || main_state_is_lookup

    /*===============================tagv wea logic================================*/

    way_tagv_wea(i) := miss_buffer_replace_way(i) && main_state_is_refill &&
                       ((io.ret_valid && io.ret_last) || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr) // write at last 4B

    /*===============================tagv dina logic===============================*/

    way_tagv_dina(i) := Mux(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr, B(0, 21 bits), request_buffer_tag ## True)
  }

  /*==============================================================================*/

  val data_ram = Seq.tabulate(2, 4) { (i, j) =>
    val u = DataBankSram()
    u.io.addra := way_bank_addra(i)(j)
    u.io.dina  := way_bank_dina(i)(j)
    way_bank_douta(i)(j) := u.io.douta
    u.io.ena   := way_bank_ena(i)(j)
    u.io.wea   := way_bank_wea(i)(j)
    u
  }

  val tagv_ram = Seq.tabulate(2) { i =>
    // [20:1] tag     [0:0] v
    val u = TagvSram()
    u.io.addra := way_tagv_addra(i)
    u.io.dina  := way_tagv_dina(i)
    way_tagv_douta(i) := u.io.douta
    u.io.ena   := way_tagv_ena(i)
    u.io.wea   := way_tagv_wea(i)
    u
  }

  val lfsr = Lfsr()
  random_val := lfsr.io.random_val

  main_state_is_idle    := main_state === main_idle
  main_state_is_lookup  := main_state === main_lookup
  main_state_is_replace := main_state === main_replace
  main_state_is_refill  := main_state === main_refill

  // wr_type/wr_addr/wr_wstrb/wr_data are declared but never driven in the
  // Verilog (icache never writes back); tied to zero here since SpinalHDL
  // forbids unassigned outputs.
  io.wr_type  := B(0, 3 bits)
  io.wr_addr  := B(0, 32 bits)
  io.wr_wstrb := B(0, 4 bits)
  io.wr_data  := B(0, 128 bits)
}
