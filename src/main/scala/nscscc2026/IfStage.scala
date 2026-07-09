package nscscc2026

import spinal.core._

/** pre-IF + IF stage of the openLA500 LoongArch32R CPU.
  * 1:1 faithful port of chiplab/IP/myCPU/if_stage.v.
  * Implicit clock domain: synchronous active-high reset (matches always @(posedge clk) if (reset)).
  */
case class IfStage() extends Component {
  setDefinitionName("if_stage")
  noIoPrefix()

  val io = new Bundle {
    // allowin
    val id_allowin          = in  Bool ()
    // brbus
    val br_bus              = in  Bits (CpuDefs.BR_BUS_WD bits)
    // to id
    val if_to_id_valid      = out Bool ()
    val if_to_id_bus        = out Bits (CpuDefs.IF_TO_ID_BUS_WD bits)
    // exception
    val excp_flush          = in  Bool ()
    val ertn_flush          = in  Bool ()
    val refetch_flush       = in  Bool ()
    val icacop_flush        = in  Bool ()
    val wb_pc               = in  Bits (32 bits)
    val csr_eentry          = in  Bits (32 bits)
    val csr_era             = in  Bits (32 bits)
    val excp_tlbrefill      = in  Bool ()
    val csr_tlbrentry       = in  Bits (32 bits)
    val has_int             = in  Bool ()
    // idle
    val idle_flush          = in  Bool ()
    // inst cache interface
    val inst_valid          = out Bool ()
    val inst_op             = out Bool ()
    val inst_wstrb          = out Bits (4 bits)
    val inst_wdata          = out Bits (32 bits)
    val inst_addr_ok        = in  Bool ()
    val inst_data_ok        = in  Bool ()
    val icache_miss         = in  Bool ()
    val inst_rdata          = in  Bits (32 bits)
    val inst_rdata_next     = in  Bits (32 bits)
    val inst_rdata_next_valid = in  Bool ()
    val inst_uncache_en     = out Bool ()
    val tlb_excp_cancel_req = out Bool ()
    // from csr
    val csr_pg              = in  Bool ()
    val csr_da              = in  Bool ()
    val csr_dmw0            = in  Bits (32 bits)
    val csr_dmw1            = in  Bits (32 bits)
    val csr_plv             = in  Bits (2 bits)
    val csr_datf            = in  Bits (2 bits)
    val disable_cache       = in  Bool ()
    // to btb
    val fetch_pc            = out Bits (32 bits)
    val fetch_en            = out Bool ()
    val btb_ret_pc          = in  Bits (32 bits)
    val btb_taken           = in  Bool ()
    val btb_en              = in  Bool ()
    val btb_index           = in  Bits (CpuDefs.BTB_INDEX_WD bits)
    // to addr trans
    val inst_addr           = out Bits (32 bits)
    val inst_addr_trans_en  = out Bool ()
    val dmw0_en             = out Bool ()
    val dmw1_en             = out Bool ()
    // tlb
    val inst_tlb_found      = in  Bool ()
    val inst_tlb_v          = in  Bool ()
    val inst_tlb_d          = in  Bool ()
    val inst_tlb_mat        = in  Bits (2 bits)
    val inst_tlb_plv        = in  Bits (2 bits)
  }

  // csr.h field positions
  // PLV0 = 0, PLV3 = 3, DMW_MAT = 5:4, VSEG = 31:29

  //---------------------------------------------------------------------------
  // state encodings (literal, matching the Verilog localparams)
  //---------------------------------------------------------------------------
  val flush_inst_req_empty       = B"0"
  val flush_inst_req_full        = B"1"

  val br_target_inst_req_empty          = B"3'b001"
  val br_target_inst_req_wait_slot      = B"3'b010"
  val br_target_inst_req_wait_br_target = B"3'b100"

  //---------------------------------------------------------------------------
  // registers
  //---------------------------------------------------------------------------
  val flush_inst_req_buffer = Reg(Bits(32 bits))                        // no reset
  val flush_inst_req_state  = Reg(Bits(1 bits)) init (flush_inst_req_empty)

  val idle_lock             = Reg(Bool()) init (False)

  val br_target_inst_req_buffer = Reg(Bits(32 bits))                    // no reset
  val br_target_inst_req_state  = Reg(Bits(3 bits)) init (br_target_inst_req_empty)

  val btb_lock_buffer       = Reg(Bits(40 bits))                        // no reset
  val btb_lock_en           = Reg(Bool()) init (False)

  val inst_rd_buff          = Reg(Bits(32 bits))                        // no reset
  val inst_rd_next_buff     = Reg(Bits(32 bits))                        // no reset
  val inst_rd_next_buff_valid = Reg(Bool()) init (False)
  val inst_buff_enable      = Reg(Bool()) init (False)

  val if_valid              = Reg(Bool()) init (False)
  val if_pc                 = Reg(Bits(32 bits)) init (B(0x1bfffffc, 32 bits)) // trick: nextpc = 0x1c000000 at reset
  val if_excp               = Reg(Bool()) init (False)
  val if_excp_num           = Reg(Bool()) init (False)

  //---------------------------------------------------------------------------
  // combinational signals
  //---------------------------------------------------------------------------
  // brbus split : {btb_pre_error_flush, btb_pre_error_flush_target} = br_bus
  val btb_pre_error_flush        = io.br_bus(32)
  val btb_pre_error_flush_target = io.br_bus(31 downto 0)

  val pipe_flush_sign = io.ertn_flush || io.excp_flush || io.refetch_flush || io.icacop_flush || io.idle_flush
  val flush_sign = pipe_flush_sign || btb_pre_error_flush

  val flush_inst_delay   = flush_sign && !io.inst_addr_ok || io.idle_flush
  val flush_inst_go_dirt = flush_sign && io.inst_addr_ok && !io.idle_flush

  val if_inst = Mux(inst_buff_enable, inst_rd_buff, io.inst_rdata)
  val if_inst_next = Mux(inst_buff_enable, inst_rd_next_buff, io.inst_rdata_next)
  val if_inst_next_valid = Mux(inst_buff_enable, inst_rd_next_buff_valid, io.inst_rdata_next_valid)

  def isSimpleAlu(inst: Bits): Bool = {
    val op_31_26 = inst(31 downto 26)
    val op_25_22 = inst(25 downto 22)
    val op_21_20 = inst(21 downto 20)
    val op_19_15 = inst(19 downto 15)
    val op_31_26_d = Tools.decode(op_31_26)
    val op_25_22_d = Tools.decode(op_25_22)
    val op_21_20_d = Tools.decode(op_21_20)
    val op_19_15_d = Tools.decode(op_19_15)

    (op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) &
      (op_19_15_d(0x00) | op_19_15_d(0x02) | op_19_15_d(0x04) | op_19_15_d(0x05) |
       op_19_15_d(0x08) | op_19_15_d(0x09) | op_19_15_d(0x0a) | op_19_15_d(0x0b) |
       op_19_15_d(0x0c) | op_19_15_d(0x0d) | op_19_15_d(0x0e) | op_19_15_d(0x0f) |
       op_19_15_d(0x10))) |
    (op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) &
      (op_19_15_d(0x01) | op_19_15_d(0x09) | op_19_15_d(0x11))) |
    (op_31_26_d(0x00) & (op_25_22_d(0x8) | op_25_22_d(0x9) | op_25_22_d(0xa) |
      op_25_22_d(0xd) | op_25_22_d(0xe) | op_25_22_d(0xf))) |
    ((op_31_26_d(0x05) | op_31_26_d(0x06) | op_31_26_d(0x07)) & !inst(25))
  }

  def needRj(inst: Bits): Bool = {
    val op_31_26 = inst(31 downto 26)
    val op_25_22 = inst(25 downto 22)
    val op_21_20 = inst(21 downto 20)
    val op_19_15 = inst(19 downto 15)
    val op_31_26_d = Tools.decode(op_31_26)
    val op_25_22_d = Tools.decode(op_25_22)
    val op_21_20_d = Tools.decode(op_21_20)
    val op_19_15_d = Tools.decode(op_19_15)

    (op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) &
      (op_19_15_d(0x00) | op_19_15_d(0x02) | op_19_15_d(0x04) | op_19_15_d(0x05) |
       op_19_15_d(0x08) | op_19_15_d(0x09) | op_19_15_d(0x0a) | op_19_15_d(0x0b) |
       op_19_15_d(0x0c) | op_19_15_d(0x0d) | op_19_15_d(0x0e) | op_19_15_d(0x0f) |
       op_19_15_d(0x10))) |
    (op_31_26_d(0x00) & (op_25_22_d(0x8) | op_25_22_d(0x9) | op_25_22_d(0xa) |
      op_25_22_d(0xd) | op_25_22_d(0xe) | op_25_22_d(0xf))) |
    (op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) &
      (op_19_15_d(0x01) | op_19_15_d(0x09) | op_19_15_d(0x11)))
  }

  def needRk(inst: Bits): Bool = {
    val op_31_26 = inst(31 downto 26)
    val op_25_22 = inst(25 downto 22)
    val op_21_20 = inst(21 downto 20)
    val op_19_15 = inst(19 downto 15)
    val op_31_26_d = Tools.decode(op_31_26)
    val op_25_22_d = Tools.decode(op_25_22)
    val op_21_20_d = Tools.decode(op_21_20)
    val op_19_15_d = Tools.decode(op_19_15)

    op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) &
      (op_19_15_d(0x00) | op_19_15_d(0x02) | op_19_15_d(0x04) | op_19_15_d(0x05) |
       op_19_15_d(0x08) | op_19_15_d(0x09) | op_19_15_d(0x0a) | op_19_15_d(0x0b) |
       op_19_15_d(0x0c) | op_19_15_d(0x0d) | op_19_15_d(0x0e) | op_19_15_d(0x0f) |
       op_19_15_d(0x10))
  }

  val pairDest0 = if_inst(4 downto 0)
  val pairRj1   = if_inst_next(9 downto 5)
  val pairRk1   = if_inst_next(14 downto 10)
  val if_static_pair_valid = if_inst_next_valid &&
                             isSimpleAlu(if_inst) &&
                             isSimpleAlu(if_inst_next) &&
                             (pairDest0 =/= B(0, 5 bits)) &&
                             !(needRj(if_inst_next) && (pairRj1 === pairDest0)) &&
                             !(needRk(if_inst_next) && (pairRk1 === pairDest0)) &&
                             (if_inst_next(4 downto 0) =/= pairDest0)

  // uncache / addr-trans mode judgement
  val da_mode = io.csr_da && !io.csr_pg
  val pg_mode = io.csr_pg && !io.csr_da

  // addr dmw trans
  val dmw0_en = ((io.csr_dmw0(0) && io.csr_plv === B(0, 2 bits)) ||
                 (io.csr_dmw0(3) && io.csr_plv === B(3, 2 bits))) &&
                (if_pc(31 downto 29) === io.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.csr_dmw1(0) && io.csr_plv === B(0, 2 bits)) ||
                 (io.csr_dmw1(3) && io.csr_plv === B(3, 2 bits))) &&
                (if_pc(31 downto 29) === io.csr_dmw1(31 downto 29)) && pg_mode

  val inst_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en

  // tlb exceptions
  val if_excp_tlbr = !io.inst_tlb_found && inst_addr_trans_en
  val if_excp_pif  = !io.inst_tlb_v && inst_addr_trans_en
  val if_excp_ppi  = (io.csr_plv.asUInt > io.inst_tlb_plv.asUInt) && inst_addr_trans_en

  val tlb_excp_cancel_req = if_excp_tlbr || if_excp_pif || if_excp_ppi

  val excp     = if_excp || if_excp_tlbr || if_excp_pif || if_excp_ppi
  val excp_num = if_excp_ppi ## if_excp_pif ## if_excp_tlbr ## if_excp_num

  // btb lock read-back
  val fetch_btb_target = (io.btb_taken && io.btb_en) || (btb_lock_en && btb_lock_buffer(39))

  val btb_ret_pc_t = Mux(btb_lock_en, btb_lock_buffer(31 downto 0), B(0, 32 bits)) | io.btb_ret_pc
  val btb_index_t  = Mux(btb_lock_en, btb_lock_buffer(38 downto 32), B(0, CpuDefs.BTB_INDEX_WD bits)) | io.btb_index
  val btb_taken_t  = btb_lock_en && btb_lock_buffer(39) || io.btb_taken
  val btb_en_t     = btb_lock_en || io.btb_en
  val if_pair_seq_valid = if_static_pair_valid && !btb_en_t
  val seq_pc = (if_pc.asUInt + Mux(if_pair_seq_valid, U(8, 32 bits), U(4, 32 bits))).asBits

  // exception / flush entries
  val excp_entry = Mux(io.excp_tlbrefill, io.csr_tlbrentry, B(0, 32 bits)) |
                   Mux(!io.excp_tlbrefill, io.csr_eentry, B(0, 32 bits))

  val wb_pc_plus4 = (io.wb_pc.asUInt + 4).asBits
  val inst_flush_pc = Mux(io.ertn_flush, io.csr_era, B(0, 32 bits)) |
                      Mux(io.refetch_flush || io.icacop_flush || io.idle_flush, wb_pc_plus4, B(0, 32 bits))

  // when tlb excp, stop inst fetch until excp_flush, unless a state machine is working
  val tlb_excp_lock_pc = tlb_excp_cancel_req &&
                         (br_target_inst_req_state =/= br_target_inst_req_wait_br_target) &&
                         (flush_inst_req_state =/= flush_inst_req_full)

  // nextpc mux (priority-encoded, matches the Verilog ?: chain)
  val nextpc = Mux(flush_inst_req_state === flush_inst_req_full, flush_inst_req_buffer,
               Mux(io.excp_flush, excp_entry,
               Mux(io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush, inst_flush_pc,
               Mux(btb_pre_error_flush, btb_pre_error_flush_target,
               Mux(br_target_inst_req_state === br_target_inst_req_wait_br_target, br_target_inst_req_buffer,
               Mux(fetch_btb_target, btb_ret_pc_t, seq_pc))))))

  // pre-IF exceptions
  val pfs_excp_adef = nextpc(0) || nextpc(1) // word align
  val pfs_excp      = pfs_excp_adef
  val pfs_excp_num  = pfs_excp_adef

  // IF ready / allowin
  val if_ready_go = io.inst_data_ok || inst_buff_enable || excp
  val if_allowin  = !if_valid || if_ready_go && io.id_allowin

  // inst valid : when flush_sign meets icache busy, valid should not set immediately
  val inst_valid = (if_allowin && !pfs_excp && !tlb_excp_lock_pc || flush_sign || btb_pre_error_flush) &&
                   !(io.idle_flush || idle_lock)

  // pre-IF ready go
  val pfs_ready_go = (inst_valid || pfs_excp) && io.inst_addr_ok
  val to_fs_valid  = pfs_ready_go // NOTE: Verilog is ~reset && pfs_ready_go; reset factor dropped (feeds resettable regs only)

  val if_to_id_valid = if_valid && if_ready_go

  val inst_uncache_en = (da_mode && (io.csr_datf === B(0, 2 bits)))               ||
                        (dmw0_en && (io.csr_dmw0(5 downto 4) === B(0, 2 bits)))   ||
                        (dmw1_en && (io.csr_dmw1(5 downto 4) === B(0, 2 bits)))   ||
                        (inst_addr_trans_en && (io.inst_tlb_mat === B(0, 2 bits))) ||
                        io.disable_cache

  val fetch_en = inst_valid && io.inst_addr_ok

  //---------------------------------------------------------------------------
  // outputs
  //---------------------------------------------------------------------------
  val if_to_id_slot0_bus = btb_ret_pc_t ## btb_index_t ## btb_taken_t ## btb_en_t ##
                           io.icache_miss ## excp ## excp_num ## if_inst ## if_pc // 110:0
  val if_to_id_slot1_valid = if_pair_seq_valid && !excp
  val if_to_id_slot1_bus   = btb_ret_pc_t ## btb_index_t ## False ## False ##
                             io.icache_miss ## False ## B(0, 4 bits) ## if_inst_next ##
                             (if_pc.asUInt + U(4, 32 bits)).asBits

  io.if_to_id_bus := if_to_id_slot1_valid ## if_to_id_slot1_bus ## if_to_id_slot0_bus

  io.if_to_id_valid      := if_to_id_valid
  io.inst_valid          := inst_valid
  io.inst_op             := False
  io.inst_wstrb          := B(0, 4 bits)
  io.inst_addr           := nextpc // nextpc
  io.inst_wdata          := B(0, 32 bits)
  io.inst_uncache_en     := inst_uncache_en
  io.tlb_excp_cancel_req := tlb_excp_cancel_req
  io.inst_addr_trans_en  := inst_addr_trans_en
  io.dmw0_en             := dmw0_en
  io.dmw1_en             := dmw1_en
  io.fetch_pc            := nextpc
  io.fetch_en            := fetch_en

  //---------------------------------------------------------------------------
  // flush state machine
  //---------------------------------------------------------------------------
  switch(flush_inst_req_state) {
    is(flush_inst_req_empty) {
      when(flush_inst_delay) {
        flush_inst_req_buffer := nextpc
        flush_inst_req_state  := flush_inst_req_full
      }
    }
    is(flush_inst_req_full) {
      when(pfs_ready_go) {
        flush_inst_req_state := flush_inst_req_empty
      } .elsewhen(flush_sign) {
        flush_inst_req_buffer := nextpc
      }
    }
  }

  //---------------------------------------------------------------------------
  // idle lock : when idle inst commit, stop inst fetch until interrupted
  //---------------------------------------------------------------------------
  when(io.idle_flush && !io.has_int) {
    idle_lock := True
  } .elsewhen(io.has_int) {
    idle_lock := False
  }

  //---------------------------------------------------------------------------
  // br state machine : confirm useless (to-be-canceled) inst is generated
  //---------------------------------------------------------------------------
  switch(br_target_inst_req_state) {
    is(br_target_inst_req_empty) {
      when(flush_sign) {
        br_target_inst_req_state := br_target_inst_req_empty
      } .elsewhen(btb_pre_error_flush && !if_valid && !io.inst_addr_ok) {
        br_target_inst_req_state  := br_target_inst_req_wait_slot
        br_target_inst_req_buffer := btb_pre_error_flush_target
      } .elsewhen((btb_pre_error_flush && !io.inst_addr_ok && if_valid) ||
                  (btb_pre_error_flush && io.inst_addr_ok && !if_valid)) {
        br_target_inst_req_state  := br_target_inst_req_wait_br_target
        br_target_inst_req_buffer := btb_pre_error_flush_target
      }
    }
    is(br_target_inst_req_wait_slot) {
      when(flush_sign) {
        br_target_inst_req_state := br_target_inst_req_empty
      } .elsewhen(pfs_ready_go) {
        br_target_inst_req_state := br_target_inst_req_wait_br_target
      }
    }
    is(br_target_inst_req_wait_br_target) {
      when(pfs_ready_go || flush_sign) {
        br_target_inst_req_state := br_target_inst_req_empty
      }
    }
    default {
      br_target_inst_req_state := br_target_inst_req_empty
    }
  }

  //---------------------------------------------------------------------------
  // btb lock : btb ret only lives one clock, buffer it when pfs not ready go
  //---------------------------------------------------------------------------
  when(flush_sign || fetch_en) {
    btb_lock_en := False
  } .elsewhen(io.btb_en && !pfs_ready_go) {
    btb_lock_en     := True
    btb_lock_buffer := io.btb_taken ## io.btb_index ## io.btb_ret_pc
  }

  //---------------------------------------------------------------------------
  // inst read buffer : use for stall situation
  //---------------------------------------------------------------------------
  when((if_ready_go && io.id_allowin) || flush_sign) {
    inst_buff_enable := False
    inst_rd_next_buff_valid := False
  } .elsewhen(io.inst_data_ok && !io.id_allowin) {
    inst_rd_buff             := io.inst_rdata
    inst_rd_next_buff        := io.inst_rdata_next
    inst_rd_next_buff_valid  := io.inst_rdata_next_valid
    inst_buff_enable         := True
  }

  //---------------------------------------------------------------------------
  // IF stage valid + pc/excp latch
  //---------------------------------------------------------------------------
  when(flush_inst_delay) {
    if_valid := False
  } .elsewhen(if_allowin) {
    if_valid := to_fs_valid
  }

  when(to_fs_valid && (if_allowin || flush_inst_go_dirt)) {
    if_pc       := nextpc
    if_excp     := pfs_excp
    if_excp_num := pfs_excp_num
  }
}
