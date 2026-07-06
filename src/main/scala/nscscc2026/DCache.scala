package nscscc2026

import spinal.core._
import spinal.lib._

/** Two-way set-associative data cache of the openLA500 CPU.
  * 1:1 port of chiplab/IP/myCPU/dcache.v: dirty bits + write-back,
  * write-hit state machine (write buffer), uncache, CACOP, preld,
  * sc_cancel, random replacement via lfsr.
  */
case class DCache() extends Component {
  setDefinitionName("dcache")
  noIoPrefix()

  val io = new Bundle {
    // to from cpu
    val valid               = in  Bool ()
    val op                  = in  Bool ()          // cache inst treat as load, op is zero
    val size                = in  Bits (3 bits)
    val index               = in  Bits (8 bits)
    val tag                 = in  Bits (20 bits)
    val offset              = in  Bits (4 bits)
    val wstrb               = in  Bits (4 bits)
    val wdata               = in  Bits (32 bits)
    val addr_ok             = out Bool ()
    val data_ok             = out Bool ()
    val rdata               = out Bits (32 bits)
    val uncache_en          = in  Bool ()
    val dcacop_op_en        = in  Bool ()
    val cacop_op_mode       = in  Bits (2 bits)
    val preld_hint          = in  Bits (5 bits)
    val preld_en            = in  Bool ()
    val tlb_excp_cancel_req = in  Bool ()
    val sc_cancel_req       = in  Bool ()
    val dcache_empty        = out Bool ()
    // to from axi
    val rd_req              = out Bool ()
    val rd_type             = out Bits (3 bits)
    val rd_addr             = out Bits (32 bits)
    val rd_rdy              = in  Bool ()
    val ret_valid           = in  Bool ()
    val ret_last            = in  Bool ()
    val ret_data            = in  Bits (32 bits)
    val wr_req              = out Bool ()
    val wr_type             = out Bits (3 bits)
    val wr_addr             = out Bits (32 bits)
    val wr_wstrb            = out Bits (4 bits)
    val wr_data             = out Bits (128 bits)
    val wr_rdy              = in  Bool ()
    // to perf_counter
    val cache_miss          = out Bool ()
  }

  val way_d_reg = Vec.fill(256)(Reg(Bits(2 bits)))

  val request_uncache_en           = Bool()
  val request_buffer_op            = Reg(Bool()) init (False)
  val request_buffer_preld         = Reg(Bool()) init (False)
  val request_buffer_size          = Reg(Bits(3 bits)) init (0)
  val request_buffer_index         = Reg(Bits(8 bits)) init (0)
  val request_buffer_tag           = Reg(Bits(20 bits)) init (0)
  val request_buffer_offset        = Reg(Bits(4 bits)) init (0)
  val request_buffer_wstrb         = Reg(Bits(4 bits)) init (0)
  val request_buffer_wdata         = Reg(Bits(32 bits)) init (0)
  val request_buffer_uncache_en    = Reg(Bool()) init (False)
  val request_buffer_dcacop        = Reg(Bool()) init (False)
  val request_buffer_cacop_op_mode = Reg(Bits(2 bits)) init (0)

  val miss_buffer_replace_way = Reg(Bits(2 bits)) init (0)
  val miss_buffer_ret_num     = Reg(Bits(2 bits)) // no reset in verilog
  val ret_num_add_one         = Bits(2 bits)

  val write_buffer_index  = Reg(Bits(8 bits)) init (0)
  val write_buffer_wstrb  = Reg(Bits(4 bits)) init (0)
  val write_buffer_wdata  = Reg(Bits(32 bits)) init (0)
  val write_buffer_way    = Reg(Bits(2 bits)) init (0)
  val write_buffer_offset = Reg(Bits(4 bits)) init (0)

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

  val wr_match_way_bank = Vec.fill(2)(Vec.fill(4)(Bool()))

  val way_d = Bits(2 bits)

  val way_hit   = Bits(2 bits)
  val cache_hit = Bool()

  val way_load_word = Vec.fill(2)(Bits(32 bits))
  val way_data      = Vec.fill(2)(Bits(128 bits))
  val load_res      = Bits(32 bits)

  val replace_data    = Bits(128 bits)
  val replace_d       = Bool()
  val replace_v       = Bool()
  val replace_tag     = Bits(20 bits)
  val random_val      = Bits(2 bits)
  val chosen_way      = Bits(4 bits)
  val replace_way     = Bits(2 bits)
  val invalid_way     = Bits(2 bits)
  val has_invalid_way = Bool()
  val rand_repl_way   = Bits(2 bits)
  val cacop_chose_way = Bits(4 bits)

  val main_idle2lookup   = Bool()
  val main_lookup2lookup = Bool()

  val main_state_is_idle    = Bool()
  val main_state_is_lookup  = Bool()
  val main_state_is_miss    = Bool()
  val main_state_is_replace = Bool()
  val main_state_is_refill  = Bool()

  val write_state_is_idle = Bool()
  val write_state_is_full = Bool()

  val uncache_wr        = Bool()
  val uncache_wr_buffer = Reg(Bool()) // no reset in verilog
  val uncache_wr_type   = Bits(3 bits)

  val way_wr_en = Bits(2 bits)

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

  val cancel_req = io.tlb_excp_cancel_req || io.sc_cancel_req

  // state machine
  // main loop
  switch(main_state) {
    is(main_idle) {
      when(req_or_inst_valid && main_idle2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.op
        request_buffer_preld  := io.preld_en
        request_buffer_size   := io.size
        request_buffer_index  := io.index
        request_buffer_offset := io.offset
        request_buffer_wstrb  := io.wstrb
        request_buffer_wdata  := io.wdata

        request_buffer_cacop_op_mode := io.cacop_op_mode
        request_buffer_dcacop        := io.dcacop_op_en
      }
    }
    is(main_lookup) {
      when(req_or_inst_valid && main_lookup2lookup) {
        main_state := main_lookup

        request_buffer_op     := io.op
        request_buffer_preld  := io.preld_en
        request_buffer_size   := io.size
        request_buffer_index  := io.index
        request_buffer_offset := io.offset
        request_buffer_wstrb  := io.wstrb
        request_buffer_wdata  := io.wdata

        request_buffer_cacop_op_mode := io.cacop_op_mode
        request_buffer_dcacop        := io.dcacop_op_en
      } elsewhen (cancel_req) {
        main_state := main_idle
      } elsewhen (!cache_hit) {
        // uncache wr --> wr_req 1
        // uncache rd, cacop(code==0) --> wr_req 0
        // cacop(code==1, 2), cache st, cache ld --> wr_req (dirty && valid)
        when(uncache_wr || ((replace_d && replace_v) && (!request_uncache_en || cacop_op_mode2_hit_wr) && !cacop_op_mode0)) {
          main_state := main_miss
        } otherwise {
          main_state := main_replace
        }

        request_buffer_tag           := io.tag
        request_buffer_uncache_en    := request_uncache_en
        uncache_wr_buffer            := uncache_wr
        miss_buffer_replace_way      := replace_way
        cacop_op_mode2_hit_wr_buffer := cacop_op_mode2_hit_wr
      } otherwise {
        main_state := main_idle
      }
    }
    is(main_miss) {
      when(io.wr_rdy) {
        main_state := main_replace
        wr_req     := True
      }
    }
    is(main_replace) {
      when(io.rd_rdy) {
        main_state          := main_refill
        miss_buffer_ret_num := B"2'b00" // when get ret data, it will be sent to cpu directly.
      }
      wr_req := False
    }
    is(main_refill) {
      when((io.ret_valid && io.ret_last) || !rd_req_buffer) { // when rd_req is not set, go to next state directly
        main_state := main_idle
      } otherwise {
        when(io.ret_valid) {
          miss_buffer_ret_num := ret_num_add_one
        }
      }
    }
    default {
      main_state := main_idle
    }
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

  req_or_inst_valid := io.valid || io.dcacop_op_en || io.preld_en

  // state change condition, write hit cache block write do not conflict with lookup read and cacop
  main_idle2lookup := !(write_state_is_full && ((write_buffer_offset(3 downto 2) === io.offset(3 downto 2)) || io.dcacop_op_en))

  io.dcache_empty := main_state_is_idle
  // addr_ok logic

  /*===================================main state lookup======================================*/

  // tag compare
  for (i <- 0 until 2) {
    way_hit(i) := way_tagv_douta(i)(0) && (io.tag === way_tagv_douta(i)(20 downto 1)) // this signal will not maintain
  }

  cache_hit := way_hit.orR && !(io.uncache_en || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2) // uncache road reuse
  // when cache inst op mode2 no hit, main state machine will still go a round. implement easy.

  main_lookup2lookup := !(write_state_is_full && ((write_buffer_offset(3 downto 2) === io.offset(3 downto 2)) || io.dcacop_op_en)) &&
    !(request_buffer_op && !io.op && ((request_buffer_offset(3 downto 2) === io.offset(3 downto 2)) || io.dcacop_op_en)) &&
    cache_hit

  addr_ok    := (main_state_is_idle && main_idle2lookup) || (main_state_is_lookup && main_lookup2lookup) // request can be get
  io.addr_ok := addr_ok

  // data select
  for (i <- 0 until 2) {
    way_data(i) := way_bank_douta(i)(3) ## way_bank_douta(i)(2) ## way_bank_douta(i)(1) ## way_bank_douta(i)(0)

    way_load_word(i) := way_bank_douta(i)(request_buffer_offset(3 downto 2).asUInt)
  }

  load_res := Mux(way_hit(0), way_load_word(0), B(0, 32 bits)) |
    Mux(way_hit(1), way_load_word(1), B(0, 32 bits))

  request_uncache_en := io.uncache_en && !request_buffer_dcacop

  uncache_wr := request_uncache_en && request_buffer_op && !cacop_op_mode1 && !cacop_op_mode2_hit_wr
  // data_ok logic

  chosen_way := Tools.decode(B"1'b0" ## random_val(0))

  invalid_way     := Tools.firstOne(~(way_tagv_douta(1)(0) ## way_tagv_douta(0)(0)))
  has_invalid_way := Tools.firstOneNozero(~(way_tagv_douta(1)(0) ## way_tagv_douta(0)(0)))

  rand_repl_way := Mux(has_invalid_way, invalid_way, chosen_way(1 downto 0)) // chose invalid way first.

  cacop_chose_way := Tools.decode(B"1'b0" ## request_buffer_offset(0))

  replace_way := Mux(cacop_op_mode0 || cacop_op_mode1, cacop_chose_way(1 downto 0), B(0, 2 bits)) |
    Mux(cacop_op_mode2, way_hit, B(0, 2 bits)) |
    Mux(!request_buffer_dcacop, rand_repl_way, B(0, 2 bits))

  way_d := way_d_reg(request_buffer_index.asUInt) |
    Mux((write_buffer_index === request_buffer_index) && write_state_is_full, write_buffer_way, B(0, 2 bits))

  replace_d := (replace_way & way_d).orR
  replace_v := (replace_way & (way_tagv_douta(1)(0) ## way_tagv_douta(0)(0))).orR

  /*====================================main state miss=======================================*/

  replace_tag := Mux(miss_buffer_replace_way(0), way_tagv_douta(0)(20 downto 1), B(0, 20 bits)) |
    Mux(miss_buffer_replace_way(1), way_tagv_douta(1)(20 downto 1), B(0, 20 bits))

  replace_data := Mux(miss_buffer_replace_way(0), way_data(0), B(0, 128 bits)) |
    Mux(miss_buffer_replace_way(1), way_data(1), B(0, 128 bits))

  io.wr_type := Mux(uncache_wr_buffer, uncache_wr_type, B"3'b100") // replace cache line
  io.wr_addr := Mux(uncache_wr_buffer,
    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
    replace_tag ## request_buffer_index ## B"4'b0000")
  io.wr_data  := Mux(uncache_wr_buffer, B(0, 96 bits) ## request_buffer_wdata, replace_data)
  io.wr_wstrb := Mux(uncache_wr_buffer, request_buffer_wstrb, B"4'hf")

  io.wr_req := wr_req

  /*==================================main state replace======================================*/

  uncache_wr_type := request_buffer_size

  rd_req    := main_state_is_replace && !(uncache_wr_buffer || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2)
  io.rd_req := rd_req

  io.rd_type := Mux(request_buffer_uncache_en, request_buffer_size, B"3'b100")
  io.rd_addr := Mux(request_buffer_uncache_en,
    request_buffer_tag ## request_buffer_index ## request_buffer_offset,
    request_buffer_tag ## request_buffer_index ## B"4'b0000")

  /*===================================main state refill======================================*/

  // write process will not block pipeline
  // preld ins will not block pipeline      ps:preld is not real mem inst, this operation is controled in pipeline
  io.data_ok := ((main_state_is_lookup && (cache_hit || request_buffer_op || cancel_req)) ||
    (main_state_is_refill && (!request_buffer_op && (io.ret_valid && ((miss_buffer_ret_num === request_buffer_offset(3 downto 2)) || request_buffer_uncache_en))))) &&
    !(request_buffer_preld || request_buffer_dcacop) // when rd_req is not set, set data_ok directly.
  // rdata connect with ret_data directly. maintain one clock only

  write_in := Mux(request_buffer_wstrb(3), request_buffer_wdata(31 downto 24), io.ret_data(31 downto 24)) ##
    Mux(request_buffer_wstrb(2), request_buffer_wdata(23 downto 16), io.ret_data(23 downto 16)) ##
    Mux(request_buffer_wstrb(1), request_buffer_wdata(15 downto 8), io.ret_data(15 downto 8)) ##
    Mux(request_buffer_wstrb(0), request_buffer_wdata(7 downto 0), io.ret_data(7 downto 0))

  refill_data := Mux(request_buffer_op && (request_buffer_offset(3 downto 2) === miss_buffer_ret_num), write_in, io.ret_data)

  way_wr_en := miss_buffer_replace_way & Mux(io.ret_valid, B"2'b11", B"2'b00") // when rd_req is not set, ret_valid and ret_last will not be set. block will not be wr also.

  io.cache_miss := main_state_is_refill && io.ret_last && !(request_buffer_uncache_en || request_buffer_dcacop || request_buffer_preld)

  // add one
  ret_num_add_one := (miss_buffer_ret_num(1) ^ miss_buffer_ret_num(0)) ## (miss_buffer_ret_num(0) ^ True)

  when(rd_req) {
    rd_req_buffer := True
  } elsewhen (main_state_is_refill && (io.ret_valid && io.ret_last)) {
    rd_req_buffer := False
  }

  /*==========================================================================================*/

  // refill or write state update dirty reg
  when(main_state_is_refill && ((io.ret_valid && io.ret_last) || !rd_req_buffer) && (!(request_buffer_uncache_en || cacop_op_mode0))) {
    when(miss_buffer_replace_way(0)) {
      way_d_reg(request_buffer_index.asUInt)(0) := request_buffer_op
    }
    when(miss_buffer_replace_way(1)) {
      way_d_reg(request_buffer_index.asUInt)(1) := request_buffer_op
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
  io.rdata := Mux(main_state_is_lookup, load_res, B(0, 32 bits)) |
    Mux(main_state_is_refill, io.ret_data, B(0, 32 bits))

  for (i <- 0 until 2; j <- 0 until 4) {
    /*===============================bank addra logic==============================*/

    wr_match_way_bank(i)(j) := write_state_is_full && (write_buffer_way(i) && (write_buffer_offset(3 downto 2) === B(j, 2 bits)))

    way_bank_addra(i)(j) := Mux(wr_match_way_bank(i)(j), write_buffer_index,
      Mux(addr_ok, io.index, B(0, 8 bits)) | /*lookup*/
        Mux(!addr_ok, request_buffer_index, B(0, 8 bits)))

    /*===============================bank we logic=================================*/

    way_bank_wea(i)(j) := Mux(wr_match_way_bank(i)(j), write_buffer_wstrb, B(0, 4 bits)) |
      Mux(main_state_is_refill && (way_wr_en(i) && (miss_buffer_ret_num === B(j, 2 bits))), B"4'hf", B(0, 4 bits))

    /*===============================bank dina logic=================================*/

    way_bank_dina(i)(j) := Mux(write_state_is_full, write_buffer_wdata, B(0, 32 bits)) |
      Mux(main_state_is_refill, refill_data, B(0, 32 bits))

    /*===============================bank ena logic=================================*/

    way_bank_ena(i)(j) := (!(request_buffer_uncache_en || cacop_op_mode0)) || main_state_is_idle || main_state_is_lookup
  }

  for (i <- 0 until 2) {
    /*===============================tagv addra logic=================================*/

    way_tagv_addra(i) := Mux(addr_ok, io.index, B(0, 8 bits)) |
      Mux(!addr_ok, request_buffer_index, B(0, 8 bits))

    /*===============================tagv ena logic=================================*/

    way_tagv_ena(i) := (!request_buffer_uncache_en) || main_state_is_idle || main_state_is_lookup

    /*===============================tagv wea logic=================================*/

    way_tagv_wea(i) := miss_buffer_replace_way(i) && main_state_is_refill &&
      ((io.ret_valid && io.ret_last) || cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr_buffer) // write at least 4B

    /*===============================tagv dina logic=================================*/

    way_tagv_dina(i) := Mux(cacop_op_mode0 || cacop_op_mode1 || cacop_op_mode2_hit_wr_buffer, B(0, 21 bits), request_buffer_tag ## B"1'b1")
  }

  /*==============================================================================*/

  val data_ram = Seq.tabulate(2, 4) { (i, j) =>
    val u = DataBankSram()
    u.setName(s"data_ram_way_${i}_bank_$j")
    u.io.addra := way_bank_addra(i)(j)
    u.io.dina  := way_bank_dina(i)(j)
    way_bank_douta(i)(j) := u.io.douta
    u.io.ena := way_bank_ena(i)(j)
    u.io.wea := way_bank_wea(i)(j)
    u
  }

  val tagv_ram = Seq.tabulate(2) { i =>
    // [20:1] tag     [0:0] v
    val u = TagvSram()
    u.setName(s"tagv_ram_way_$i")
    u.io.addra := way_tagv_addra(i)
    u.io.dina  := way_tagv_dina(i)
    way_tagv_douta(i) := u.io.douta
    u.io.ena := way_tagv_ena(i)
    u.io.wea := way_tagv_wea(i)
    u
  }

  val lfsr = Lfsr()
  random_val := lfsr.io.random_val

  main_state_is_idle    := main_state === main_idle
  main_state_is_lookup  := main_state === main_lookup
  main_state_is_miss    := main_state === main_miss
  main_state_is_replace := main_state === main_replace
  main_state_is_refill  := main_state === main_refill

  write_state_is_idle := write_buffer_state === write_buffer_idle
  write_state_is_full := write_buffer_state === write_buffer_write
}
