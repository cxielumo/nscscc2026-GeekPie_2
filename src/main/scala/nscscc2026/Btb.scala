package nscscc2026

import spinal.core._

/** Two-wide branch target buffer derived from openLA500 (LoongArch32R).
  *   - 128-entry CAM BTB for targets
  *   - 4-level tagged TAGE direction predictor, using 4/16/64/256-bit histories
  *   - 16-entry jirl CAM (ras_pc)
  *   - 8-entry return address stack (ras)
  * Both prediction results are returned one cycle after fetch_en.
  */
case class Btb() extends Component {
  setDefinitionName("btb")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val fetch_pc = in Bits(32 bits)
      val fetch_pc1 = in Bits(32 bits)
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
      val ret1_pc = out Bits(32 bits)
      val taken1 = out Bool()
      val ret1_en = out Bool()
      val ret1_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
    }
  }

  val TAGE_LEVELS = 4
  val TAGE_TAG_BITS = 8
  val TAGE_CTR_BITS = 3
  val TAGE_USEFUL_BITS = 2
  val TAGE_HISTORY_BITS = 256
  val TAGE_ENTRY_BITS = 1 + TAGE_TAG_BITS + TAGE_CTR_BITS + TAGE_USEFUL_BITS
  val TAGE_USEFUL_HIGH = TAGE_USEFUL_BITS - 1
  val TAGE_CTR_LOW = TAGE_USEFUL_BITS
  val TAGE_CTR_HIGH = TAGE_CTR_LOW + TAGE_CTR_BITS - 1
  val TAGE_TAG_LOW = TAGE_CTR_HIGH + 1
  val TAGE_TAG_HIGH = TAGE_TAG_LOW + TAGE_TAG_BITS - 1
  val TAGE_VALID_BIT = TAGE_ENTRY_BITS - 1
  val TageHistoryLengths = Seq(4, 16, 64, 256)

  // --- memories / registers ---
  // btb_pc records all branch inst pc except jirl; ras_pc only records jirl pc
  val btb_pc      = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_target  = Vec(Reg(Bits(30 bits)), CpuDefs.BTB_ENTRY_NUM)
  val btb_valid   = Reg(Bits(CpuDefs.BTB_ENTRY_NUM bits)) init 0
  val base_counter = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)

  // Each TAGE table needs two prediction reads and one training read. Explicit
  // replicas keep every copy at 1R1W, allowing an asynchronous distributed RAM
  // instead of a 128-entry register array followed by a large dynamic mux.
  def tageTable(name: String): Mem[Bits] = {
    val table = Mem(Bits(TAGE_ENTRY_BITS bits), CpuDefs.BTB_ENTRY_NUM)
    table.setName(name)
    table.initBigInt(Seq.fill(CpuDefs.BTB_ENTRY_NUM)(BigInt(3) << TAGE_CTR_LOW))
    table.addAttribute("ram_style", "distributed")
    table
  }
  val tage_fetch0_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch0_$level"))
  val tage_fetch1_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch1_$level"))
  val tage_operate_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_operate_$level"))
  val global_history = Reg(Bits(TAGE_HISTORY_BITS bits)) init 0
  global_history.addAttribute("max_fanout", "16")

  val ras_pc      = Vec(Reg(Bits(30 bits)), 16)
  val ras_valid   = Reg(Bits(16 bits)) init 0

  val fetch_pc_r  = Reg(Bits(32 bits))
  val fetch_pc1_r = Reg(Bits(32 bits))
  val fetch_en_r  = Reg(Bool()) init False

  // Both PCs feed fully-associative lookup structures. Explicit replication
  // keeps a single placed register from driving every CAM comparison.
  fetch_pc_r.addAttribute("max_fanout", "16")
  fetch_pc1_r.addAttribute("max_fanout", "16")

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
  val btb_match1_rd                = Bits(CpuDefs.BTB_ENTRY_NUM bits)
  val ras_match1_rd                = Bits(16 bits)

  val btb_match                    = Bool()
  val ras_match                    = Bool()
  val btb_match1                   = Bool()
  val ras_match1                   = Bool()

  val btb_match_target             = Bits(30 bits)
  val btb_match_taken              = Bool()
  val btb_match_index              = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match_index              = Bits(4 bits)
  val btb_match1_target            = Bits(30 bits)
  val btb_match1_taken             = Bool()
  val btb_match1_index             = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match1_index             = Bits(4 bits)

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

  def tagePredict(pc: Bits, port: Int): Bool = {
    val baseIndex = pc(8 downto 2)
    val hit = Bits(TAGE_LEVELS bits)
    val index = Vec(Bits(CpuDefs.BTB_INDEX_WD bits), TAGE_LEVELS)
    val tag = Vec(Bits(TAGE_TAG_BITS bits), TAGE_LEVELS)
    val entry = Vec(Bits(TAGE_ENTRY_BITS bits), TAGE_LEVELS)
    for (level <- 0 until TAGE_LEVELS) {
      index(level) := tageIndex(pc, level)
      tag(level) := tageTagHash(pc, level)
      val table = if (port == 0) tage_fetch0_tables(level) else tage_fetch1_tables(level)
      entry(level) := table.readAsync(index(level).asUInt)
      hit(level) := entry(level)(TAGE_VALID_BIT) &&
        (entry(level)(TAGE_TAG_HIGH downto TAGE_TAG_LOW) === tag(level))
    }

    Mux(hit(3), entry(3)(TAGE_CTR_HIGH),
      Mux(hit(2), entry(2)(TAGE_CTR_HIGH),
        Mux(hit(1), entry(1)(TAGE_CTR_HIGH),
          Mux(hit(0), entry(0)(TAGE_CTR_HIGH),
            base_counter(baseIndex.asUInt)(1)))))
  }

  // --- fetch pipeline registers ---
  fetch_en_r := io.input.fetch_en
  when(io.input.fetch_en) {
    fetch_pc_r := io.input.fetch_pc
    fetch_pc1_r := io.input.fetch_pc1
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
  val operate_tage_entry = Vec(Bits(TAGE_ENTRY_BITS bits), TAGE_LEVELS)
  val operate_tage_hit = Bits(TAGE_LEVELS bits)
  val operate_tage_taken = Bits(TAGE_LEVELS bits)
  for (level <- 0 until TAGE_LEVELS) {
    operate_tage_index(level) := tageIndex(io.input.operate_pc, level)
    operate_tage_tag(level) := tageTagHash(io.input.operate_pc, level)
    operate_tage_entry(level) := tage_operate_tables(level).readAsync(operate_tage_index(level).asUInt)
    operate_tage_hit(level) := operate_tage_entry(level)(TAGE_VALID_BIT) &&
      (operate_tage_entry(level)(TAGE_TAG_HIGH downto TAGE_TAG_LOW) === operate_tage_tag(level))
    operate_tage_taken(level) := operate_tage_entry(level)(TAGE_CTR_HIGH)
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
      (!operate_tage_entry(level)(TAGE_VALID_BIT) ||
        (operate_tage_entry(level)(TAGE_USEFUL_HIGH downto 0) === B"2'b00"))
  }

  val tage_allocate_select = Bits(TAGE_LEVELS bits)
  tage_allocate_select := 0
  when(tage_allocate_need) {
    when(tage_allocate_ok(3)) {
      tage_allocate_select(3) := True
    } elsewhen(tage_allocate_ok(2)) {
      tage_allocate_select(2) := True
    } elsewhen(tage_allocate_ok(1)) {
      tage_allocate_select(1) := True
    } elsewhen(tage_allocate_ok(0)) {
      tage_allocate_select(0) := True
    }
  }

  val tage_write_enable = io.input.operate_en && !io.input.pop_ras && bht_update_en
  for (level <- 0 until TAGE_LEVELS) {
    val providerSelected = operate_provider_hit &&
      (operate_provider_level.asUInt === U(level, 2 bits))
    val writeEnable = tage_write_enable && (providerSelected || tage_allocate_select(level))
    val providerCounter = satUpdate(
      operate_tage_entry(level)(TAGE_CTR_HIGH downto TAGE_CTR_LOW),
      io.input.right_orien
    )
    val providerUseful = Mux(operate_provider_taken === io.input.right_orien,
      satInc(operate_tage_entry(level)(TAGE_USEFUL_HIGH downto 0)),
      satDec(operate_tage_entry(level)(TAGE_USEFUL_HIGH downto 0)))
    val providerEntry = operate_tage_entry(level)(TAGE_VALID_BIT downto TAGE_TAG_LOW) ##
      providerCounter ## providerUseful
    val allocatedEntry = B"1'b1" ## operate_tage_tag(level) ##
      Mux(io.input.right_orien, B"3'b100", B"3'b011") ## B"2'b00"
    val writeData = Mux(tage_allocate_select(level), allocatedEntry, providerEntry)

    tage_fetch0_tables(level).write(operate_tage_index(level).asUInt, writeData, writeEnable)
    tage_fetch1_tables(level).write(operate_tage_index(level).asUInt, writeData, writeEnable)
    tage_operate_tables(level).write(operate_tage_index(level).asUInt, writeData, writeEnable)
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
    btb_match1_rd(i) := fetch_en_r && ((fetch_pc1_r(31 downto 2) === btb_pc(i)) && btb_valid(i))
  }
  for (i <- 0 until 16) {
    ras_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
    ras_match1_rd(i) := fetch_en_r && ((fetch_pc1_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
  }
  for (i <- 0 until CpuDefs.BTB_ENTRY_NUM) {
    btb_untaken_entry(i) := btb_valid(i) && !base_counter(btb_pc(i)(6 downto 0).asUInt)(1)
  }

  btb_match := btb_match_rd.orR
  ras_match := ras_match_rd.orR && !ras_empty
  btb_match1 := btb_match1_rd.orR
  ras_match1 := ras_match1_rd.orR && !ras_empty

  ras_top := ras((ras_ptr.asUInt - 1).resize(3 bits)) // ras modify may before inst fetch

  btb_match_index := Tools.encode(btb_match_rd)
  ras_match_index := Tools.encode(ras_match_rd)
  btb_match1_index := Tools.encode(btb_match1_rd)
  ras_match1_index := Tools.encode(ras_match1_rd)

  // Select targets directly from the one-hot hit vector. Encoding the hit and
  // feeding a 128:1 mux creates two deep, high-fanout structures in series.
  btb_match_target := Tools.balancedBitsOr((0 until CpuDefs.BTB_ENTRY_NUM)
    .map(i => Mux(btb_match_rd(i), btb_target(i), B(0, 30 bits))))
  btb_match_taken := tagePredict(fetch_pc_r, 0)
  btb_match1_target := Tools.balancedBitsOr((0 until CpuDefs.BTB_ENTRY_NUM)
    .map(i => Mux(btb_match1_rd(i), btb_target(i), B(0, 30 bits))))
  btb_match1_taken := tagePredict(fetch_pc1_r, 1)

  io.output.ret_pc := (Mux(ras_match, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match, btb_match_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret_en := btb_match || ras_match
  io.output.taken  := (btb_match && btb_match_taken) || ras_match
  io.output.ret_index := Mux(btb_match, btb_match_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match, B"3'b000" ## ras_match_index, B(0, CpuDefs.BTB_INDEX_WD bits))
  io.output.ret1_pc := (Mux(ras_match1, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match1, btb_match1_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret1_en := btb_match1 || ras_match1
  io.output.taken1 := (btb_match1 && btb_match1_taken) || ras_match1
  io.output.ret1_index := Mux(btb_match1, btb_match1_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match1, B"3'b000" ## ras_match1_index, B(0, CpuDefs.BTB_INDEX_WD bits))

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
