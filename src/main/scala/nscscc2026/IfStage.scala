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
    val ds_allowin          = in  Bool ()
    // brbus
    val br_bus              = in  Bits (CpuDefs.BR_BUS_WD bits)
    // to ds
    val fs_to_ds_valid      = out Bool ()
    val fs_to_ds_bus        = out Bits (CpuDefs.FS_TO_DS_BUS_WD bits)
    // exception
    val excp_flush          = in  Bool ()
    val ertn_flush          = in  Bool ()
    val refetch_flush       = in  Bool ()
    val icacop_flush        = in  Bool ()
    val ws_pc               = in  Bits (32 bits)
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
    val btb_index           = in  Bits (5 bits)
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

  val btb_lock_buffer       = Reg(Bits(38 bits))                        // no reset
  val btb_lock_en           = Reg(Bool()) init (False)

  val inst_rd_buff          = Reg(Bits(32 bits))                        // no reset
  val inst_buff_enable      = Reg(Bool()) init (False)

  val fs_valid              = Reg(Bool()) init (False)
  val fs_pc                 = Reg(Bits(32 bits)) init (B(0x1bfffffc, 32 bits)) // trick: nextpc = 0x1c000000 at reset
  val fs_excp               = Reg(Bool()) init (False)
  val fs_excp_num           = Reg(Bool()) init (False)

  //---------------------------------------------------------------------------
  // combinational signals
  //---------------------------------------------------------------------------
  // brbus split : {btb_pre_error_flush, btb_pre_error_flush_target} = br_bus
  val btb_pre_error_flush        = io.br_bus(32)
  val btb_pre_error_flush_target = io.br_bus(31 downto 0)

  val flush_sign = io.ertn_flush || io.excp_flush || io.refetch_flush || io.icacop_flush || io.idle_flush

  val flush_inst_delay   = flush_sign && !io.inst_addr_ok || io.idle_flush
  val flush_inst_go_dirt = flush_sign && io.inst_addr_ok && !io.idle_flush

  val seq_pc = (fs_pc.asUInt + 4).asBits

  // uncache / addr-trans mode judgement
  val da_mode = io.csr_da && !io.csr_pg
  val pg_mode = io.csr_pg && !io.csr_da

  // addr dmw trans
  val dmw0_en = ((io.csr_dmw0(0) && io.csr_plv === B(0, 2 bits)) ||
                 (io.csr_dmw0(3) && io.csr_plv === B(3, 2 bits))) &&
                (fs_pc(31 downto 29) === io.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.csr_dmw1(0) && io.csr_plv === B(0, 2 bits)) ||
                 (io.csr_dmw1(3) && io.csr_plv === B(3, 2 bits))) &&
                (fs_pc(31 downto 29) === io.csr_dmw1(31 downto 29)) && pg_mode

  val inst_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en

  // tlb exceptions
  val fs_excp_tlbr = !io.inst_tlb_found && inst_addr_trans_en
  val fs_excp_pif  = !io.inst_tlb_v && inst_addr_trans_en
  val fs_excp_ppi  = (io.csr_plv.asUInt > io.inst_tlb_plv.asUInt) && inst_addr_trans_en

  val tlb_excp_cancel_req = fs_excp_tlbr || fs_excp_pif || fs_excp_ppi

  val excp     = fs_excp || fs_excp_tlbr || fs_excp_pif || fs_excp_ppi
  val excp_num = fs_excp_ppi ## fs_excp_pif ## fs_excp_tlbr ## fs_excp_num

  // btb lock read-back
  val fetch_btb_target = (io.btb_taken && io.btb_en) || (btb_lock_en && btb_lock_buffer(37))

  val btb_ret_pc_t = Mux(btb_lock_en, btb_lock_buffer(31 downto 0), B(0, 32 bits)) | io.btb_ret_pc
  val btb_index_t  = Mux(btb_lock_en, btb_lock_buffer(36 downto 32), B(0, 5 bits)) | io.btb_index
  val btb_taken_t  = btb_lock_en && btb_lock_buffer(37) || io.btb_taken
  val btb_en_t     = btb_lock_en || io.btb_en

  // exception / flush entries
  val excp_entry = Mux(io.excp_tlbrefill, io.csr_tlbrentry, B(0, 32 bits)) |
                   Mux(!io.excp_tlbrefill, io.csr_eentry, B(0, 32 bits))

  val ws_pc_plus4 = (io.ws_pc.asUInt + 4).asBits
  val inst_flush_pc = Mux(io.ertn_flush, io.csr_era, B(0, 32 bits)) |
                      Mux(io.refetch_flush || io.icacop_flush || io.idle_flush, ws_pc_plus4, B(0, 32 bits))

  // when tlb excp, stop inst fetch until excp_flush, unless a state machine is working
  val tlb_excp_lock_pc = tlb_excp_cancel_req &&
                         (br_target_inst_req_state =/= br_target_inst_req_wait_br_target) &&
                         (flush_inst_req_state =/= flush_inst_req_full)

  // nextpc mux (priority-encoded, matches the Verilog ?: chain)
  val nextpc = Mux(flush_inst_req_state === flush_inst_req_full, flush_inst_req_buffer,
               Mux(io.excp_flush, excp_entry,
               Mux(io.ertn_flush || io.refetch_flush || io.icacop_flush || io.idle_flush, inst_flush_pc,
               Mux(br_target_inst_req_state === br_target_inst_req_wait_br_target, br_target_inst_req_buffer,
               Mux(btb_pre_error_flush && fs_valid, btb_pre_error_flush_target,
               Mux(fetch_btb_target, btb_ret_pc_t, seq_pc))))))

  // pre-IF exceptions
  val pfs_excp_adef = nextpc(0) || nextpc(1) // word align
  val pfs_excp      = pfs_excp_adef
  val pfs_excp_num  = pfs_excp_adef

  // IF ready / allowin
  val fs_ready_go = io.inst_data_ok || inst_buff_enable || excp
  val fs_allowin  = !fs_valid || fs_ready_go && io.ds_allowin

  // inst valid : when flush_sign meets icache busy, valid should not set immediately
  val inst_valid = (fs_allowin && !pfs_excp && !tlb_excp_lock_pc || flush_sign || btb_pre_error_flush) &&
                   !(io.idle_flush || idle_lock)

  // pre-IF ready go
  val pfs_ready_go = (inst_valid || pfs_excp) && io.inst_addr_ok
  val to_fs_valid  = pfs_ready_go // NOTE: Verilog is ~reset && pfs_ready_go; reset factor dropped (feeds resettable regs only)

  val fs_to_ds_valid = fs_valid && fs_ready_go

  val fs_inst = Mux(inst_buff_enable, inst_rd_buff, io.inst_rdata)

  val inst_uncache_en = (da_mode && (io.csr_datf === B(0, 2 bits)))               ||
                        (dmw0_en && (io.csr_dmw0(5 downto 4) === B(0, 2 bits)))   ||
                        (dmw1_en && (io.csr_dmw1(5 downto 4) === B(0, 2 bits)))   ||
                        (inst_addr_trans_en && (io.inst_tlb_mat === B(0, 2 bits))) ||
                        io.disable_cache

  val fetch_en = inst_valid && io.inst_addr_ok

  //---------------------------------------------------------------------------
  // outputs
  //---------------------------------------------------------------------------
  io.fs_to_ds_bus := btb_ret_pc_t ## btb_index_t ## btb_taken_t ## btb_en_t ##
                     io.icache_miss ## excp ## excp_num ## fs_inst ## fs_pc // 108:0

  io.fs_to_ds_valid      := fs_to_ds_valid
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
      } .elsewhen(btb_pre_error_flush && !fs_valid && !io.inst_addr_ok) {
        br_target_inst_req_state  := br_target_inst_req_wait_slot
        br_target_inst_req_buffer := btb_pre_error_flush_target
      } .elsewhen((btb_pre_error_flush && !io.inst_addr_ok && fs_valid) ||
                  (btb_pre_error_flush && io.inst_addr_ok && !fs_valid)) {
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
  when((fs_ready_go && io.ds_allowin) || flush_sign) {
    inst_buff_enable := False
  } .elsewhen(io.inst_data_ok && !io.ds_allowin) {
    inst_rd_buff     := io.inst_rdata
    inst_buff_enable := True
  }

  //---------------------------------------------------------------------------
  // IF stage valid + pc/excp latch
  //---------------------------------------------------------------------------
  when(flush_inst_delay) {
    fs_valid := False
  } .elsewhen(fs_allowin) {
    fs_valid := to_fs_valid
  }

  when(to_fs_valid && (fs_allowin || flush_inst_go_dirt)) {
    fs_pc       := nextpc
    fs_excp     := pfs_excp
    fs_excp_num := pfs_excp_num
  }
}
