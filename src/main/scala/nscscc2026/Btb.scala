package nscscc2026

import spinal.core._
import spinal.lib._

/** Branch target buffer of openLA500 (LoongArch32R), 1:1 port of btb.v.
  *   - 128-entry CAM BTB for targets
  *   - 4-level tagged TAGE direction predictor, using 4/16/64/256-bit histories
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

  val TAGE_LEVELS = 4
  val TAGE_TAG_BITS = 8
  val TAGE_CTR_BITS = 3
  val TAGE_USEFUL_BITS = 2
  val TAGE_HISTORY_BITS = 256
  val TageHistoryLengths = Seq(4, 16, 64, 256)

  // --- memories / registers ---
  // btb_pc records all branch inst pc except jirl; ras_pc only records jirl pc
  val btb_pc      = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_target  = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_valid   = Reg(Bits(CpuDefs.BTB_ENTRY_NUM bits)) init 0
  val base_counter = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)
  val tage_valid   = Vec(Reg(Bits(CpuDefs.BTB_ENTRY_NUM bits)) init 0, TAGE_LEVELS)
  val tage_tag     = Vec.fill(TAGE_LEVELS)(Vec(Reg(Bits(TAGE_TAG_BITS bits)) init 0, CpuDefs.BTB_ENTRY_NUM))
  val tage_counter = Vec.fill(TAGE_LEVELS)(Vec(Reg(Bits(TAGE_CTR_BITS bits)) init B"3'b011", CpuDefs.BTB_ENTRY_NUM))
  val tage_useful  = Vec.fill(TAGE_LEVELS)(Vec(Reg(Bits(TAGE_USEFUL_BITS bits)) init 0, CpuDefs.BTB_ENTRY_NUM))
  val global_history = Reg(Bits(TAGE_HISTORY_BITS bits)) init 0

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
  val all_btb_entries              = B((BigInt(1) << CpuDefs.BTB_ENTRY_NUM) - 1, CpuDefs.BTB_ENTRY_NUM bits)
  val bht_update_en                = Bool()

  def satInc(value: Bits): Bits = Mux(value.andR, value, (value.asUInt + 1).asBits.resize(value.getWidth))
  def satDec(value: Bits): Bits = Mux(!value.orR, value, (value.asUInt - 1).asBits.resize(value.getWidth))
  def satUpdate(value: Bits, taken: Bool): Bits = Mux(taken, satInc(value), satDec(value))

  def foldHistory(history: Bits, historyLength: Int, width: Int): Bits = {
    var folded: Bits = B(0, width bits)
    for (offset <- 0 until historyLength by width) {
      val chunkWidth = Math.min(width, historyLength - offset)
      val chunk = history(offset + chunkWidth - 1 downto offset).resize(width)
      folded = folded ^ chunk
    }
    folded
  }

  def tageIndex(pc: Bits, level: Int): Bits = {
    pc(8 downto 2) ^
      pc(15 downto 9) ^
      foldHistory(global_history, TageHistoryLengths(level), CpuDefs.BTB_INDEX_WD)
  }

  def tageTagHash(pc: Bits, level: Int): Bits = {
    val folded0 = foldHistory(global_history, TageHistoryLengths(level), TAGE_TAG_BITS)
    val folded1 = foldHistory(global_history, TageHistoryLengths(level), TAGE_TAG_BITS - 1).resize(TAGE_TAG_BITS)
    pc(9 downto 2) ^ folded0 ^ (folded1.asUInt << 1).resize(TAGE_TAG_BITS).asBits
  }

  def tagePredict(pc: Bits): Bool = {
    val baseIndex = pc(8 downto 2)
    val hit = Bits(TAGE_LEVELS bits)
    val index = Vec(Bits(CpuDefs.BTB_INDEX_WD bits), TAGE_LEVELS)
    val tag = Vec(Bits(TAGE_TAG_BITS bits), TAGE_LEVELS)
    for (level <- 0 until TAGE_LEVELS) {
      index(level) := tageIndex(pc, level)
      tag(level) := tageTagHash(pc, level)
      hit(level) := tage_valid(level)(index(level).asUInt) &&
        (tage_tag(level)(index(level).asUInt) === tag(level))
    }

    Mux(hit(3), tage_counter(3)(index(3).asUInt)(TAGE_CTR_BITS - 1),
      Mux(hit(2), tage_counter(2)(index(2).asUInt)(TAGE_CTR_BITS - 1),
        Mux(hit(1), tage_counter(1)(index(1).asUInt)(TAGE_CTR_BITS - 1),
          Mux(hit(0), tage_counter(0)(index(0).asUInt)(TAGE_CTR_BITS - 1),
            base_counter(baseIndex.asUInt)(1)))))
  }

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
  bht_update_en                := io.input.add_entry || io.input.target_error || io.input.pre_error || io.input.pre_right

  val operate_base_index = io.input.operate_pc(8 downto 2)
  val operate_tage_index = Vec(Bits(CpuDefs.BTB_INDEX_WD bits), TAGE_LEVELS)
  val operate_tage_tag = Vec(Bits(TAGE_TAG_BITS bits), TAGE_LEVELS)
  val operate_tage_hit = Bits(TAGE_LEVELS bits)
  val operate_tage_taken = Bits(TAGE_LEVELS bits)
  for (level <- 0 until TAGE_LEVELS) {
    operate_tage_index(level) := tageIndex(io.input.operate_pc, level)
    operate_tage_tag(level) := tageTagHash(io.input.operate_pc, level)
    operate_tage_hit(level) := tage_valid(level)(operate_tage_index(level).asUInt) &&
      (tage_tag(level)(operate_tage_index(level).asUInt) === operate_tage_tag(level))
    operate_tage_taken(level) := tage_counter(level)(operate_tage_index(level).asUInt)(TAGE_CTR_BITS - 1)
  }

  val operate_provider_hit = operate_tage_hit.orR
  val operate_provider_level = Bits(2 bits)
  val operate_provider_taken = Bool()
  operate_provider_level := Mux(operate_tage_hit(3), B"2'b11",
    Mux(operate_tage_hit(2), B"2'b10",
      Mux(operate_tage_hit(1), B"2'b01", B"2'b00")))
  operate_provider_taken := Mux(operate_tage_hit(3), operate_tage_taken(3),
    Mux(operate_tage_hit(2), operate_tage_taken(2),
      Mux(operate_tage_hit(1), operate_tage_taken(1),
        Mux(operate_tage_hit(0), operate_tage_taken(0), base_counter(operate_base_index.asUInt)(1)))))

  val tage_allocate_need = bht_update_en && (!operate_provider_hit || io.input.pre_error)
  val tage_allocate_ok = Bits(TAGE_LEVELS bits)
  for (level <- 0 until TAGE_LEVELS) {
    val longerThanProvider = !operate_provider_hit || (U(level, 2 bits) > operate_provider_level.asUInt)
    tage_allocate_ok(level) := longerThanProvider &&
      (!tage_valid(level)(operate_tage_index(level).asUInt) ||
        (tage_useful(level)(operate_tage_index(level).asUInt) === B"2'b00"))
  }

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
      base_counter(operate_base_index.asUInt) :=
        satUpdate(base_counter(operate_base_index.asUInt), io.input.right_orien)

      when(operate_provider_hit) {
        when(operate_provider_level === B"2'b00") {
          tage_counter(0)(operate_tage_index(0).asUInt) :=
            satUpdate(tage_counter(0)(operate_tage_index(0).asUInt), io.input.right_orien)
          tage_useful(0)(operate_tage_index(0).asUInt) :=
            Mux(operate_provider_taken === io.input.right_orien,
              satInc(tage_useful(0)(operate_tage_index(0).asUInt)),
              satDec(tage_useful(0)(operate_tage_index(0).asUInt)))
        } elsewhen(operate_provider_level === B"2'b01") {
          tage_counter(1)(operate_tage_index(1).asUInt) :=
            satUpdate(tage_counter(1)(operate_tage_index(1).asUInt), io.input.right_orien)
          tage_useful(1)(operate_tage_index(1).asUInt) :=
            Mux(operate_provider_taken === io.input.right_orien,
              satInc(tage_useful(1)(operate_tage_index(1).asUInt)),
              satDec(tage_useful(1)(operate_tage_index(1).asUInt)))
        } elsewhen(operate_provider_level === B"2'b10") {
          tage_counter(2)(operate_tage_index(2).asUInt) :=
            satUpdate(tage_counter(2)(operate_tage_index(2).asUInt), io.input.right_orien)
          tage_useful(2)(operate_tage_index(2).asUInt) :=
            Mux(operate_provider_taken === io.input.right_orien,
              satInc(tage_useful(2)(operate_tage_index(2).asUInt)),
              satDec(tage_useful(2)(operate_tage_index(2).asUInt)))
        } otherwise {
          tage_counter(3)(operate_tage_index(3).asUInt) :=
            satUpdate(tage_counter(3)(operate_tage_index(3).asUInt), io.input.right_orien)
          tage_useful(3)(operate_tage_index(3).asUInt) :=
            Mux(operate_provider_taken === io.input.right_orien,
              satInc(tage_useful(3)(operate_tage_index(3).asUInt)),
              satDec(tage_useful(3)(operate_tage_index(3).asUInt)))
        }
      }

      when(tage_allocate_need) {
        when(tage_allocate_ok(3)) {
          tage_valid(3)(operate_tage_index(3).asUInt) := True
          tage_tag(3)(operate_tage_index(3).asUInt) := operate_tage_tag(3)
          tage_counter(3)(operate_tage_index(3).asUInt) := Mux(io.input.right_orien, B"3'b100", B"3'b011")
          tage_useful(3)(operate_tage_index(3).asUInt) := B"2'b00"
        } elsewhen(tage_allocate_ok(2)) {
          tage_valid(2)(operate_tage_index(2).asUInt) := True
          tage_tag(2)(operate_tage_index(2).asUInt) := operate_tage_tag(2)
          tage_counter(2)(operate_tage_index(2).asUInt) := Mux(io.input.right_orien, B"3'b100", B"3'b011")
          tage_useful(2)(operate_tage_index(2).asUInt) := B"2'b00"
        } elsewhen(tage_allocate_ok(1)) {
          tage_valid(1)(operate_tage_index(1).asUInt) := True
          tage_tag(1)(operate_tage_index(1).asUInt) := operate_tage_tag(1)
          tage_counter(1)(operate_tage_index(1).asUInt) := Mux(io.input.right_orien, B"3'b100", B"3'b011")
          tage_useful(1)(operate_tage_index(1).asUInt) := B"2'b00"
        } elsewhen(tage_allocate_ok(0)) {
          tage_valid(0)(operate_tage_index(0).asUInt) := True
          tage_tag(0)(operate_tage_index(0).asUInt) := operate_tage_tag(0)
          tage_counter(0)(operate_tage_index(0).asUInt) := Mux(io.input.right_orien, B"3'b100", B"3'b011")
          tage_useful(0)(operate_tage_index(0).asUInt) := B"2'b00"
        }
      }

      global_history := global_history(TAGE_HISTORY_BITS - 2 downto 0) ## io.input.right_orien.asBits
    }
  } elsewhen(io.input.operate_en && io.input.pop_ras) {
    when(io.input.add_entry) {
      ras_valid(ras_add_entry_index.asUInt) := True
      ras_pc(ras_add_entry_index.asUInt)    := io.input.operate_pc(31 downto 2)
    }
  }

  // --- CAM 3伟大的踩踩踩嘻嘻嘻才match combinational logic ---
  for (i <- 0 until CpuDefs.BTB_ENTRY_NUM) {
    btb_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === btb_pc(i)) && btb_valid(i))
  }
  for (i <- 0 until 16) {
    ras_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
  }
  for (i <- 0 until CpuDefs.BTB_ENTRY_NUM) {
    btb_untaken_entry(i) := btb_valid(i) && !base_counter(btb_pc(i)(6 downto 0).asUInt)(1)
  }

  btb_match := btb_match_rd.orR
  ras_match := ras_match_rd.orR && !ras_empty

  ras_top := ras((ras_ptr.asUInt - 1).resize(3 bits)) // ras modify may before inst fetch

  btb_match_index := Tools.encode(btb_match_rd)
  ras_match_index := Tools.encode(ras_match_rd)

  btb_match_target  := btb_target(btb_match_index.asUInt)
  btb_match_taken := tagePredict(fetch_pc_r)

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

