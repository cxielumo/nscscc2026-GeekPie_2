package nscscc2026

import spinal.core._

case class IfStage() extends Component {
  setDefinitionName("if_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val id_allowin = in Bool ()
      val br_bus = in Bits (CpuDefs.BR_BUS_WD bits)
      val excp_flush = in Bool ()
      val ertn_flush = in Bool ()
      val refetch_flush = in Bool ()
      val icacop_flush = in Bool ()
      val wb_pc = in Bits (32 bits)
      val csr_eentry = in Bits (32 bits)
      val csr_era = in Bits (32 bits)
      val excp_tlbrefill = in Bool ()
      val csr_tlbrentry = in Bits (32 bits)
      val has_int = in Bool ()
      val idle_flush = in Bool ()
      val inst_addr_ok = in Bool ()
      val inst_data_ok = in Bool ()
      val icache_miss = in Bool ()
      val inst_rdata = in Bits (32 bits)
      val inst_rdata_next = in Bits (32 bits)
      val inst_rdata_next_valid = in Bool ()
      val inst_rdata_next2 = in Bits (32 bits)
      val inst_rdata_next2_valid = in Bool ()
      val csr_pg = in Bool ()
      val csr_da = in Bool ()
      val csr_dmw0 = in Bits (32 bits)
      val csr_dmw1 = in Bits (32 bits)
      val csr_plv = in Bits (2 bits)
      val csr_datf = in Bits (2 bits)
      val disable_cache = in Bool ()
      val btb_ret_pc = in Bits (32 bits)
      val btb_taken = in Bool ()
      val btb_en = in Bool ()
      val btb_index = in Bits (CpuDefs.BTB_INDEX_WD bits)
      val inst_tlb_found = in Bool ()
      val inst_tlb_v = in Bool ()
      val inst_tlb_d = in Bool ()
      val inst_tlb_mat = in Bits (2 bits)
      val inst_tlb_plv = in Bits (2 bits)
    }

    val output = new Bundle {
      val if_to_id_valid = out Bool ()
      val id_slot1_valid = out Bool ()
      val id_btb_target = out Bits (32 bits)
      val id_btb_index = out Bits (CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken = out Bool ()
      val id_btb_en = out Bool ()
      val id_icache_miss = out Bool ()
      val id_excp = out Bool ()
      val id_excp_num = out Bits (4 bits)
      val id_inst = out Bits (32 bits)
      val id_pc = out Bits (32 bits)
      val id1_btb_target = out Bits (32 bits)
      val id1_btb_index = out Bits (CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken = out Bool ()
      val id1_btb_en = out Bool ()
      val id1_icache_miss = out Bool ()
      val id1_excp = out Bool ()
      val id1_excp_num = out Bits (4 bits)
      val id1_inst = out Bits (32 bits)
      val id1_pc = out Bits (32 bits)
      val inst_valid = out Bool ()
      val inst_op = out Bool ()
      val inst_wstrb = out Bits (4 bits)
      val inst_wdata = out Bits (32 bits)
      val inst_uncache_en = out Bool ()
      val tlb_excp_cancel_req = out Bool ()
      val fetch_pc = out Bits (32 bits)
      val fetch_en = out Bool ()
      val inst_addr = out Bits (32 bits)
      val inst_addr_trans_en = out Bool ()
      val dmw0_en = out Bool ()
      val dmw1_en = out Bool ()
    }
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
  val inst_rd_next2_buff    = Reg(Bits(32 bits))                        // no reset
  val inst_rd_next2_buff_valid = Reg(Bool()) init (False)
  val inst_buff_enable      = Reg(Bool()) init (False)

  val pfs_to_if_reg = PfsToIfReg()
  val if_valid      = pfs_to_if_reg.io.output.if_valid
  val if_pc         = pfs_to_if_reg.io.output.if_pc
  val if_excp       = pfs_to_if_reg.io.output.if_excp
  val if_excp_num   = pfs_to_if_reg.io.output.if_excp_num

  //---------------------------------------------------------------------------
  // combinational signals
  //---------------------------------------------------------------------------
  // brbus split : {btb_pre_error_flush, btb_pre_error_flush_target} = br_bus
  val btb_pre_error_flush        = io.input.br_bus(32)
  val btb_pre_error_flush_target = io.input.br_bus(31 downto 0)

  val pipe_flush_sign = io.input.ertn_flush || io.input.excp_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush
  val flush_sign = pipe_flush_sign || btb_pre_error_flush

  val flush_inst_delay   = flush_sign && !io.input.inst_addr_ok || io.input.idle_flush
  val flush_inst_go_dirt = flush_sign && io.input.inst_addr_ok && !io.input.idle_flush

  val if_inst = Mux(inst_buff_enable, inst_rd_buff, io.input.inst_rdata)
  val if_inst_next = Mux(inst_buff_enable, inst_rd_next_buff, io.input.inst_rdata_next)
  val if_inst_next_valid = Mux(inst_buff_enable, inst_rd_next_buff_valid, io.input.inst_rdata_next_valid)
  val if_inst_next2 = Mux(inst_buff_enable, inst_rd_next2_buff, io.input.inst_rdata_next2)
  val if_inst_next2_valid = Mux(inst_buff_enable, inst_rd_next2_buff_valid, io.input.inst_rdata_next2_valid)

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

  def isMul(inst: Bits): Bool = {
    val op_31_26 = inst(31 downto 26)
    val op_25_22 = inst(25 downto 22)
    val op_21_20 = inst(21 downto 20)
    val op_19_15 = inst(19 downto 15)
    val op_31_26_d = Tools.decode(op_31_26)
    val op_25_22_d = Tools.decode(op_25_22)
    val op_21_20_d = Tools.decode(op_21_20)
    val op_19_15_d = Tools.decode(op_19_15)

    op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) &
      (op_19_15_d(0x18) | op_19_15_d(0x19) | op_19_15_d(0x1a))
  }

  def isDiv(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    val op_25_22_d = Tools.decode(inst(25 downto 22))
    val op_21_20_d = Tools.decode(inst(21 downto 20))
    val op_19_15_d = Tools.decode(inst(19 downto 15))

    op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) &
      (op_19_15_d(0x00) | op_19_15_d(0x01) | op_19_15_d(0x02) | op_19_15_d(0x03))
  }

  def isBru(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    op_31_26_d(0x13) | op_31_26_d(0x14) | op_31_26_d(0x15) |
    op_31_26_d(0x16) | op_31_26_d(0x17) | op_31_26_d(0x18) |
    op_31_26_d(0x19) | op_31_26_d(0x1a) | op_31_26_d(0x1b)
  }

  def isBl(inst: Bits): Bool = Tools.decode(inst(31 downto 26))(0x15)

  def isJirl(inst: Bits): Bool = Tools.decode(inst(31 downto 26))(0x13)

  def isConditionalBru(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    op_31_26_d(0x16) | op_31_26_d(0x17) | op_31_26_d(0x18) |
      op_31_26_d(0x19) | op_31_26_d(0x1a) | op_31_26_d(0x1b)
  }

  def isAgu(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    val op_25_22_d = Tools.decode(inst(25 downto 22))
    op_31_26_d(0x0a) &
      (op_25_22_d(0x0) | op_25_22_d(0x1) | op_25_22_d(0x2) |
       op_25_22_d(0x4) | op_25_22_d(0x5) | op_25_22_d(0x6) |
       op_25_22_d(0x8) | op_25_22_d(0x9))
  }

  def isLoad(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    val op_25_22_d = Tools.decode(inst(25 downto 22))
    op_31_26_d(0x0a) &
      (op_25_22_d(0x0) | op_25_22_d(0x1) | op_25_22_d(0x2) |
       op_25_22_d(0x8) | op_25_22_d(0x9))
  }

  def isStore(inst: Bits): Bool = {
    val op_31_26_d = Tools.decode(inst(31 downto 26))
    val op_25_22_d = Tools.decode(inst(25 downto 22))
    op_31_26_d(0x0a) &
      (op_25_22_d(0x4) | op_25_22_d(0x5) | op_25_22_d(0x6))
  }

  def writesPairDest(inst: Bits): Bool = isSimpleAlu(inst) | isMul(inst) | isDiv(inst) |
    isBl(inst) | isJirl(inst) | isLoad(inst)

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
       op_19_15_d(0x10) | op_19_15_d(0x18) | op_19_15_d(0x19) | op_19_15_d(0x1a))) |
    (op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) &
      (op_19_15_d(0x00) | op_19_15_d(0x01) | op_19_15_d(0x02) | op_19_15_d(0x03))) |
    (op_31_26_d(0x00) & (op_25_22_d(0x8) | op_25_22_d(0x9) | op_25_22_d(0xa) |
      op_25_22_d(0xd) | op_25_22_d(0xe) | op_25_22_d(0xf))) |
    (op_31_26_d(0x00) & op_25_22_d(0x1) & op_21_20_d(0x0) &
      (op_19_15_d(0x01) | op_19_15_d(0x09) | op_19_15_d(0x11))) |
    isAgu(inst)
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

    (op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x1) &
      (op_19_15_d(0x00) | op_19_15_d(0x02) | op_19_15_d(0x04) | op_19_15_d(0x05) |
       op_19_15_d(0x08) | op_19_15_d(0x09) | op_19_15_d(0x0a) | op_19_15_d(0x0b) |
       op_19_15_d(0x0c) | op_19_15_d(0x0d) | op_19_15_d(0x0e) | op_19_15_d(0x0f) |
       op_19_15_d(0x10) | op_19_15_d(0x18) | op_19_15_d(0x19) | op_19_15_d(0x1a))) |
    (op_31_26_d(0x00) & op_25_22_d(0x0) & op_21_20_d(0x2) &
      (op_19_15_d(0x00) | op_19_15_d(0x01) | op_19_15_d(0x02) | op_19_15_d(0x03)))
  }

  def staticPairValid(first: Bits, second: Bits, secondValid: Bool): Bool = {
    val dest0 = Mux(isBl(first), B(1, 5 bits), first(4 downto 0))
    val dest0Valid = writesPairDest(first) && (dest0 =/= B(0, 5 bits))
    val dest1 = Mux(isBl(second), B(1, 5 bits), second(4 downto 0))
    val dest1Valid = writesPairDest(second) && (dest1 =/= B(0, 5 bits))
    val rj1 = second(9 downto 5)
    val rkd1 = Mux(isConditionalBru(second) || isStore(second), second(4 downto 0), second(14 downto 10))
    val needRj1 = needRj(second) | isConditionalBru(second) | isJirl(second)
    val needRkd1 = needRk(second) | isConditionalBru(second) | isStore(second)
    val resourcePair =
      (isSimpleAlu(first) && (isSimpleAlu(second) | isMul(second) | isDiv(second) | isBru(second) | isAgu(second))) |
      (isMul(first) && (isSimpleAlu(second) | isDiv(second) | isBru(second) | isAgu(second))) |
      (isDiv(first) && (isSimpleAlu(second) | isMul(second) | isBru(second) | isAgu(second))) |
      (isBru(first) && (isSimpleAlu(second) | isMul(second) | isDiv(second) | isAgu(second))) |
      (isAgu(first) && (isSimpleAlu(second) | isMul(second) | isDiv(second)))

    secondValid && resourcePair &&
      !(dest0Valid && needRj1 && (rj1 === dest0)) &&
      !(dest0Valid && needRkd1 && (rkd1 === dest0)) &&
      !(dest0Valid && dest1Valid && (dest1 === dest0))
  }

  val currentPairValid = staticPairValid(if_inst, if_inst_next, if_inst_next_valid)
  val nextPairValid = staticPairValid(if_inst_next, if_inst_next2, if_inst_next2_valid)
  val crossLinePair = if_pc(3 downto 2).andR
  val if_static_pair_valid = currentPairValid && !(crossLinePair && nextPairValid)

  // uncache / addr-trans mode judgement
  val da_mode = io.input.csr_da && !io.input.csr_pg
  val pg_mode = io.input.csr_pg && !io.input.csr_da

  // addr dmw trans
  val dmw0_en = ((io.input.csr_dmw0(0) && io.input.csr_plv === B(0, 2 bits)) ||
                 (io.input.csr_dmw0(3) && io.input.csr_plv === B(3, 2 bits))) &&
                (if_pc(31 downto 29) === io.input.csr_dmw0(31 downto 29)) && pg_mode
  val dmw1_en = ((io.input.csr_dmw1(0) && io.input.csr_plv === B(0, 2 bits)) ||
                 (io.input.csr_dmw1(3) && io.input.csr_plv === B(3, 2 bits))) &&
                (if_pc(31 downto 29) === io.input.csr_dmw1(31 downto 29)) && pg_mode

  val inst_addr_trans_en = pg_mode && !dmw0_en && !dmw1_en

  // tlb exceptions
  val if_excp_tlbr = !io.input.inst_tlb_found && inst_addr_trans_en
  val if_excp_pif  = !io.input.inst_tlb_v && inst_addr_trans_en
  val if_excp_ppi  = (io.input.csr_plv.asUInt > io.input.inst_tlb_plv.asUInt) && inst_addr_trans_en

  val tlb_excp_cancel_req = if_excp_tlbr || if_excp_pif || if_excp_ppi

  val excp     = if_excp || if_excp_tlbr || if_excp_pif || if_excp_ppi
  val excp_num = if_excp_ppi ## if_excp_pif ## if_excp_tlbr ## if_excp_num

  // btb lock read-back
  val fetch_btb_target = (io.input.btb_taken && io.input.btb_en) || (btb_lock_en && btb_lock_buffer(39))

  val btb_ret_pc_t = Mux(btb_lock_en, btb_lock_buffer(31 downto 0), B(0, 32 bits)) | io.input.btb_ret_pc
  val btb_index_t  = Mux(btb_lock_en, btb_lock_buffer(38 downto 32), B(0, CpuDefs.BTB_INDEX_WD bits)) | io.input.btb_index
  val btb_taken_t  = btb_lock_en && btb_lock_buffer(39) || io.input.btb_taken
  val btb_en_t     = btb_lock_en || io.input.btb_en
  // The second cache word is PC + 4, so it is speculative only for a not-taken BRU prediction.
  val bruPredictedNotTaken = isBru(if_inst) && btb_en_t && !btb_taken_t
  val if_pair_seq_valid = if_static_pair_valid && (!btb_en_t || bruPredictedNotTaken)
  val seq_pc = (if_pc.asUInt + Mux(if_pair_seq_valid, U(8, 32 bits), U(4, 32 bits))).asBits

  // exception / flush entries
  val excp_entry = Mux(io.input.excp_tlbrefill, io.input.csr_tlbrentry, B(0, 32 bits)) |
                   Mux(!io.input.excp_tlbrefill, io.input.csr_eentry, B(0, 32 bits))

  val wb_pc_plus4 = (io.input.wb_pc.asUInt + 4).asBits
  val inst_flush_pc = Mux(io.input.ertn_flush, io.input.csr_era, B(0, 32 bits)) |
                      Mux(io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush, wb_pc_plus4, B(0, 32 bits))

  // when tlb excp, stop inst fetch until excp_flush, unless a state machine is working
  val tlb_excp_lock_pc = tlb_excp_cancel_req &&
                         (br_target_inst_req_state =/= br_target_inst_req_wait_br_target) &&
                         (flush_inst_req_state =/= flush_inst_req_full)

  // nextpc mux (priority-encoded, matches the Verilog ?: chain)
  val nextpc = Mux(flush_inst_req_state === flush_inst_req_full, flush_inst_req_buffer,
               Mux(io.input.excp_flush, excp_entry,
               Mux(io.input.ertn_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush, inst_flush_pc,
               Mux(btb_pre_error_flush, btb_pre_error_flush_target,
               Mux(br_target_inst_req_state === br_target_inst_req_wait_br_target, br_target_inst_req_buffer,
               Mux(fetch_btb_target, btb_ret_pc_t, seq_pc))))))

  // pre-IF exceptions
  val pfs_excp_adef = nextpc(0) || nextpc(1) // word align
  val pfs_excp      = pfs_excp_adef
  val pfs_excp_num  = pfs_excp_adef

  // IF ready / allowin
  val if_ready_go = io.input.inst_data_ok || inst_buff_enable || excp
  val if_allowin  = !if_valid || if_ready_go && io.input.id_allowin

  // inst valid : when flush_sign meets icache busy, valid should not set immediately
  val inst_valid = (if_allowin && !pfs_excp && !tlb_excp_lock_pc || flush_sign || btb_pre_error_flush) &&
                   !(io.input.idle_flush || idle_lock)

  // pre-IF ready go
  val pfs_ready_go = (inst_valid || pfs_excp) && io.input.inst_addr_ok
  val to_fs_valid  = pfs_ready_go // NOTE: Verilog is ~reset && pfs_ready_go; reset factor dropped (feeds resettable regs only)

  val if_to_id_valid = if_valid && if_ready_go

  val inst_uncache_en = (da_mode && (io.input.csr_datf === B(0, 2 bits)))               ||
                        (dmw0_en && (io.input.csr_dmw0(5 downto 4) === B(0, 2 bits)))   ||
                        (dmw1_en && (io.input.csr_dmw1(5 downto 4) === B(0, 2 bits)))   ||
                        (inst_addr_trans_en && (io.input.inst_tlb_mat === B(0, 2 bits))) ||
                        io.input.disable_cache

  val fetch_en = inst_valid && io.input.inst_addr_ok

  //---------------------------------------------------------------------------
  // outputs
  //---------------------------------------------------------------------------
  val if_to_id_slot1_valid = if_pair_seq_valid && !excp

  io.output.if_to_id_valid      := if_to_id_valid
  io.output.id_slot1_valid      := if_to_id_slot1_valid
  io.output.id_btb_target       := btb_ret_pc_t
  io.output.id_btb_index        := btb_index_t
  io.output.id_btb_taken        := btb_taken_t
  io.output.id_btb_en           := btb_en_t
  io.output.id_icache_miss      := io.input.icache_miss
  io.output.id_excp             := excp
  io.output.id_excp_num         := excp_num
  io.output.id_inst             := if_inst
  io.output.id_pc               := if_pc
  io.output.id1_btb_target      := btb_ret_pc_t
  io.output.id1_btb_index       := btb_index_t
  io.output.id1_btb_taken       := False
  io.output.id1_btb_en          := False
  io.output.id1_icache_miss     := io.input.icache_miss
  io.output.id1_excp            := False
  io.output.id1_excp_num        := B(0, 4 bits)
  io.output.id1_inst            := if_inst_next
  io.output.id1_pc              := (if_pc.asUInt + U(4, 32 bits)).asBits
  io.output.inst_valid          := inst_valid
  io.output.inst_op             := False
  io.output.inst_wstrb          := B(0, 4 bits)
  io.output.inst_addr           := nextpc // nextpc
  io.output.inst_wdata          := B(0, 32 bits)
  io.output.inst_uncache_en     := inst_uncache_en
  io.output.tlb_excp_cancel_req := tlb_excp_cancel_req
  io.output.inst_addr_trans_en  := inst_addr_trans_en
  io.output.dmw0_en             := dmw0_en
  io.output.dmw1_en             := dmw1_en
  io.output.fetch_pc            := nextpc
  io.output.fetch_en            := fetch_en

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
  when(io.input.idle_flush && !io.input.has_int) {
    idle_lock := True
  } .elsewhen(io.input.has_int) {
    idle_lock := False
  }

  //---------------------------------------------------------------------------
  // br state machine : confirm useless (to-be-canceled) inst is generated
  //---------------------------------------------------------------------------
  switch(br_target_inst_req_state) {
    is(br_target_inst_req_empty) {
      when(flush_sign) {
        br_target_inst_req_state := br_target_inst_req_empty
      } .elsewhen(btb_pre_error_flush && !if_valid && !io.input.inst_addr_ok) {
        br_target_inst_req_state  := br_target_inst_req_wait_slot
        br_target_inst_req_buffer := btb_pre_error_flush_target
      } .elsewhen((btb_pre_error_flush && !io.input.inst_addr_ok && if_valid) ||
                  (btb_pre_error_flush && io.input.inst_addr_ok && !if_valid)) {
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
  } .elsewhen(io.input.btb_en && !pfs_ready_go) {
    btb_lock_en     := True
    btb_lock_buffer := io.input.btb_taken ## io.input.btb_index ## io.input.btb_ret_pc
  }

  //---------------------------------------------------------------------------
  // inst read buffer : use for stall situation
  //---------------------------------------------------------------------------
  when((if_ready_go && io.input.id_allowin) || flush_sign) {
    inst_buff_enable := False
    inst_rd_next_buff_valid := False
    inst_rd_next2_buff_valid := False
  } .elsewhen(io.input.inst_data_ok && !io.input.id_allowin) {
    inst_rd_buff             := io.input.inst_rdata
    inst_rd_next_buff        := io.input.inst_rdata_next
    inst_rd_next_buff_valid  := io.input.inst_rdata_next_valid
    inst_rd_next2_buff       := io.input.inst_rdata_next2
    inst_rd_next2_buff_valid := io.input.inst_rdata_next2_valid
    inst_buff_enable         := True
  }

  //---------------------------------------------------------------------------
  // IF stage valid + pc/excp latch
  //---------------------------------------------------------------------------
  pfs_to_if_reg.io.input.flush_inst_delay   := flush_inst_delay
  pfs_to_if_reg.io.input.if_allowin         := if_allowin
  pfs_to_if_reg.io.input.flush_inst_go_dirt := flush_inst_go_dirt
  pfs_to_if_reg.io.input.to_fs_valid        := to_fs_valid
  pfs_to_if_reg.io.input.nextpc             := nextpc
  pfs_to_if_reg.io.input.pfs_excp           := pfs_excp
  pfs_to_if_reg.io.input.pfs_excp_num       := pfs_excp_num
}
