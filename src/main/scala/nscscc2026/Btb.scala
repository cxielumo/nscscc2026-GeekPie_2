package nscscc2026

import spinal.core._
import spinal.lib._

/** Branch target buffer of openLA500 (LoongArch32R), 1:1 port of btb.v.
  *   - 128-entry CAM BTB for targets
  *   - hybrid local/global BHT with 2-bit saturating counters for direction
  *   - 16-entry jirl CAM (ras_pc)
  *   - 8-entry return address stack (ras)
  * Prediction result is returned one cycle after fetch_en (fetch_pc_r/fetch_en_r).
  */
case class Btb() extends Component {
  setDefinitionName("btb")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val fetch_pc = in Bits(32 bits)
      val fetch_en = in Bool()
      val operate_en = in Bool()
      val operate_pc = in Bits(32 bits)
      val operate_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val pop_ras = in Bool()
      val push_ras = in Bool()
      val add_entry = in Bool()
      val delete_entry = in Bool()
      val pre_error = in Bool()
      val pre_right = in Bool()
      val target_error = in Bool()
      val right_orien = in Bool()
      val right_target = in Bits(32 bits)
    }

    val output = new Bundle {
      val ret_pc = out Bits(32 bits)
      val taken = out Bool()
      val ret_en = out Bool()
      val ret_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
    }
  }

  // --- memories / registers ---
  // btb_pc records all branch inst pc except jirl; ras_pc only records jirl pc
  val btb_pc      = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_target  = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_valid   = Reg(Bits(CpuDefs.BTB_ENTRY_NUM bits)) init 0
  val local_bht_counter  = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)
  val global_bht_counter = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)
  val choice_counter     = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)
  val global_history     = Reg(Bits(CpuDefs.BTB_INDEX_WD bits)) init 0

  val ras_pc      = Vec(Reg(Bits(30 bits)), 16)
  val ras_valid   = Reg(Bits(16 bits)) init 0

  val fetch_pc_r  = Reg(Bits(32 bits))
  val fetch_en_r  = Reg(Bool()) init False

  val ras     = Vec(Reg(Bits(30 bits)), 8)
  val ras_ptr = Reg(Bits(4 bits)) init 0

  val btb_add_entry_index_r = Reg(Bits(CpuDefs.BTB_INDEX_WD bits))
  val btb_untaken_entry_r   = Reg(Bits(CpuDefs.BTB_ENTRY_NUM bits))
  val btb_add_entry_r       = Reg(Bool())

  val fcsr = Reg(Bits(8 bits)) init B"8'b10001011"

  // --- combinational signals ---
  val ras_top                      = Bits(30 bits)
  val ras_full                     = Bool()
  val ras_empty                    = Bool()

  val btb_match_rd                 = Bits(CpuDefs.BTB_ENTRY_NUM bits)
  val ras_match_rd                 = Bits(16 bits)

  val btb_match                    = Bool()
  val ras_match                    = Bool()

  val btb_match_target             = Bits(30 bits)
  val btb_match_taken              = Bool()
  val btb_match_index              = Bits(CpuDefs.BTB_INDEX_WD bits)
  val fetch_local_bht_index        = Bits(CpuDefs.BTB_INDEX_WD bits)
  val fetch_global_bht_index       = Bits(CpuDefs.BTB_INDEX_WD bits)
  val operate_local_bht_index      = Bits(CpuDefs.BTB_INDEX_WD bits)
  val operate_global_bht_index     = Bits(CpuDefs.BTB_INDEX_WD bits)

  val ras_match_index              = Bits(4 bits)

  val btb_all_entry_valid          = Bool()
  val btb_select_one_invalid_entry = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb_add_entry_index          = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb_add_entry_dec            = Bits(CpuDefs.BTB_ENTRY_NUM bits)

  val ras_all_entry_valid          = Bool()
  val ras_select_one_invalid_entry = Bits(4 bits)
  val ras_add_entry_index          = Bits(4 bits)

  val btb_untaken_entry            = Bits(CpuDefs.BTB_ENTRY_NUM bits)
  val btb_untaken_entry_t          = Bits(CpuDefs.BTB_ENTRY_NUM bits)
  val btb_sel_one_untaken_entry    = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb_has_one_untaken_entry    = Bool()
  val btb_entry_local_bht_index    = Vec(Bits(CpuDefs.BTB_INDEX_WD bits), CpuDefs.BTB_ENTRY_NUM)
  val btb_entry_global_bht_index   = Vec(Bits(CpuDefs.BTB_INDEX_WD bits), CpuDefs.BTB_ENTRY_NUM)
  val all_btb_entries              = B((BigInt(1) << CpuDefs.BTB_ENTRY_NUM) - 1, CpuDefs.BTB_ENTRY_NUM bits)
  val bht_update_en                = Bool()
  val operate_local_taken          = Bool()
  val operate_global_taken         = Bool()

  def satInc(value: Bits): Bits = Mux(value === B"2'b11", B"2'b11", (value.asUInt + 1).asBits)
  def satDec(value: Bits): Bits = Mux(value === B"2'b00", B"2'b00", (value.asUInt - 1).asBits)
  def satUpdate(value: Bits, taken: Bool): Bits = Mux(taken, satInc(value), satDec(value))
  def hybridTaken(localCounter: Bits, globalCounter: Bits, chooser: Bits): Bool =
    Mux(chooser(1), globalCounter(1), localCounter(1))

  // --- fetch pipeline registers ---
  fetch_en_r := io.input.fetch_en
  when(io.input.fetch_en) {
    fetch_pc_r := io.input.fetch_pc
  }

  btb_untaken_entry_r   := btb_untaken_entry
  btb_add_entry_r       := io.input.operate_en && !io.input.pop_ras && io.input.add_entry
  btb_add_entry_index_r := btb_add_entry_index

  // untaken entry list cal at previous clock
  btb_untaken_entry_t := btb_untaken_entry_r &
    (Mux(!btb_add_entry_r, all_btb_entries, B(0, CpuDefs.BTB_ENTRY_NUM bits)) | ~btb_add_entry_dec)
  btb_has_one_untaken_entry := btb_untaken_entry_t.orR

  btb_add_entry_dec         := Tools.decode(btb_add_entry_index_r)
  btb_sel_one_untaken_entry := Tools.firstOneIndex(btb_untaken_entry_t)

  // untaken entry can exit first, make no difference, except lose history infor.
  btb_add_entry_index := Mux(!btb_all_entry_valid, btb_select_one_invalid_entry,
    Mux(btb_has_one_untaken_entry, btb_sel_one_untaken_entry, fcsr(6 downto 0)))

  btb_all_entry_valid          := btb_valid.andR
  btb_select_one_invalid_entry := Tools.firstOneIndex(~btb_valid)

  ras_add_entry_index          := Mux(ras_all_entry_valid, fcsr(3 downto 0), ras_select_one_invalid_entry)
  ras_all_entry_valid          := ras_valid.andR
  ras_select_one_invalid_entry := Tools.firstOneIndex(~ras_valid)
  fetch_local_bht_index        := fetch_pc_r(8 downto 2)
  fetch_global_bht_index       := fetch_local_bht_index ^ global_history
  operate_local_bht_index      := io.input.operate_pc(8 downto 2)
  operate_global_bht_index     := operate_local_bht_index ^ global_history
  bht_update_en                := io.input.add_entry || io.input.target_error || io.input.pre_error || io.input.pre_right
  operate_local_taken          := local_bht_counter(operate_local_bht_index.asUInt)(1)
  operate_global_taken         := global_bht_counter(operate_global_bht_index.asUInt)(1)

  // --- BTB / RAS / valid update ---
  when(io.input.operate_en && !io.input.pop_ras) {
    when(io.input.delete_entry) {
      btb_valid(io.input.operate_index.asUInt) := False
    } elsewhen(io.input.add_entry) {
      btb_valid(btb_add_entry_index.asUInt)   := True
      btb_pc(btb_add_entry_index.asUInt)      := io.input.operate_pc(31 downto 2)
      btb_target(btb_add_entry_index.asUInt)  := io.input.right_target(31 downto 2)
    } elsewhen(io.input.target_error) {
      btb_target(io.input.operate_index.asUInt)  := io.input.right_target(31 downto 2)
    }

    when(bht_update_en) {
      local_bht_counter(operate_local_bht_index.asUInt) :=
        satUpdate(local_bht_counter(operate_local_bht_index.asUInt), io.input.right_orien)
      global_bht_counter(operate_global_bht_index.asUInt) :=
        satUpdate(global_bht_counter(operate_global_bht_index.asUInt), io.input.right_orien)

      when(operate_local_taken =/= operate_global_taken) {
        when(operate_global_taken === io.input.right_orien) {
          choice_counter(operate_local_bht_index.asUInt) :=
            satInc(choice_counter(operate_local_bht_index.asUInt))
        } otherwise {
          choice_counter(operate_local_bht_index.asUInt) :=
            satDec(choice_counter(operate_local_bht_index.asUInt))
        }
      }

      global_history := global_history(CpuDefs.BTB_INDEX_WD - 2 downto 0) ## io.input.right_orien.asBits
    }
  } elsewhen(io.input.operate_en && io.input.pop_ras) {
    when(io.input.add_entry) {
      ras_valid(ras_add_entry_index.asUInt) := True
      ras_pc(ras_add_entry_index.asUInt)    := io.input.operate_pc(31 downto 2)
    }
  }

  // --- CAM match combinational logic ---
  for (i <- 0 until CpuDefs.BTB_ENTRY_NUM) {
    btb_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === btb_pc(i)) && btb_valid(i))
    btb_entry_local_bht_index(i) := btb_pc(i)(6 downto 0)
    btb_entry_global_bht_index(i) := btb_entry_local_bht_index(i) ^ global_history
  }
  for (i <- 0 until 16) {
    ras_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
  }
  for (i <- 0 until CpuDefs.BTB_ENTRY_NUM) {
    btb_untaken_entry(i) := btb_valid(i) &&
      !hybridTaken(
        local_bht_counter(btb_entry_local_bht_index(i).asUInt),
        global_bht_counter(btb_entry_global_bht_index(i).asUInt),
        choice_counter(btb_entry_local_bht_index(i).asUInt)
      )
  }

  btb_match := btb_match_rd.orR
  ras_match := ras_match_rd.orR && !ras_empty

  ras_top := ras((ras_ptr.asUInt - 1).resize(3 bits)) // ras modify may before inst fetch

  btb_match_index := Tools.encode(btb_match_rd)
  ras_match_index := Tools.encode(ras_match_rd)

  btb_match_target  := btb_target(btb_match_index.asUInt)
  btb_match_taken := hybridTaken(
    local_bht_counter(fetch_local_bht_index.asUInt),
    global_bht_counter(fetch_global_bht_index.asUInt),
    choice_counter(fetch_local_bht_index.asUInt)
  )

  io.output.ret_pc := (Mux(ras_match, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match, btb_match_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret_en := btb_match || ras_match
  io.output.taken  := (btb_match && btb_match_taken) || ras_match
  io.output.ret_index := Mux(btb_match, btb_match_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match, B"3'b000" ## ras_match_index, B(0, CpuDefs.BTB_INDEX_WD bits))

  ras_full  := ras_ptr(3)
  ras_empty := ras_ptr.asUInt === 0

  // --- RAS stack pointer update ---
  when(io.input.operate_en) {
    when(io.input.push_ras && !ras_full) {
      ras(ras_ptr.asUInt.resize(3 bits)) := (io.input.operate_pc(31 downto 2).asUInt + U(1)).asBits
      ras_ptr := (ras_ptr.asUInt + 1).asBits
    } elsewhen(io.input.pop_ras && !ras_empty) {
      ras_ptr := (ras_ptr.asUInt - 1).asBits
    }
  }

  // --- fcsr (8-bit LFSR feeding the random replacement index) ---
  fcsr(0) := fcsr(7)
  fcsr(1) := fcsr(0)
  fcsr(2) := fcsr(1)
  fcsr(3) := fcsr(2)
  fcsr(4) := fcsr(3) ^ fcsr(7)
  fcsr(5) := fcsr(4)
  fcsr(6) := fcsr(5) ^ fcsr(7)
  fcsr(7) := fcsr(6)
}

