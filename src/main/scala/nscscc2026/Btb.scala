package nscscc2026

import spinal.core._

case class Btb() extends Component {
  setDefinitionName("btb")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val fetch_pc = in Bits(32 bits)
      val fetch_pc1 = in Bits(32 bits)
      val fetch_pc2 = in Bits(32 bits)
      val fetch_pc3 = in Bits(32 bits)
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
      val ret2_pc = out Bits(32 bits)
      val taken2 = out Bool()
      val ret2_en = out Bool()
      val ret2_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val ret3_pc = out Bits(32 bits)
      val taken3 = out Bool()
      val ret3_en = out Bool()
      val ret3_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
    }
  }

  val TAGE_LEVELS = 4
  val TAGE_INDEX_BITS = log2Up(CpuDefs.BTB_ENTRY_NUM)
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
  val TAGE_RESET_ENTRY = B(BigInt(3) << TAGE_CTR_LOW, TAGE_ENTRY_BITS bits)

  // --- memories / registers ---
  val TARGET_BTB_BANKS = 2
  val TARGET_BTB_WAYS = 2
  val TARGET_BTB_SETS = CpuDefs.BTB_ENTRY_NUM
  val TARGET_BTB_SET_BITS = log2Up(TARGET_BTB_SETS)
  val TARGET_BTB_PHYS_INDEX_BITS = 1 + TARGET_BTB_SET_BITS
  val TARGET_BTB_TAG_LOW = 3 + TARGET_BTB_SET_BITS
  val TARGET_BTB_TAG_BITS = 32 - TARGET_BTB_TAG_LOW
  val TARGET_BTB_PAYLOAD_BITS = TARGET_BTB_TAG_BITS + 30
  require(CpuDefs.BTB_INDEX_WD == TARGET_BTB_PHYS_INDEX_BITS + 1)

  // Tags and targets use indexed distributed RAM. Valid bits stay in resettable
  // registers so the payload memories do not need external initialization files.
  val target_btb = Array.tabulate(TARGET_BTB_BANKS, TARGET_BTB_WAYS) { (bank, way) =>
    val table = Mem(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_SETS)
    table.setName(s"target_btb_${bank}_$way")
    table.addAttribute("ram_style", "distributed")
    table
  }
  // Positions 2/3 need a second read from each bank. Keep the training port
  // shared by explicitly mirroring writes into this lookup replica.
  val target_btb_wide = Array.tabulate(TARGET_BTB_BANKS, TARGET_BTB_WAYS) { (bank, way) =>
    val table = Mem(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_SETS)
    table.setName(s"target_btb_wide_${bank}_$way")
    table.addAttribute("ram_style", "distributed")
    table
  }
  val target_btb_valid = Array.fill(TARGET_BTB_BANKS, TARGET_BTB_WAYS)(
    Reg(Bits(TARGET_BTB_SETS bits)) init 0)
  // Each bit names the next victim way for its bank/set.
  val target_btb_replace = Vec.fill(TARGET_BTB_BANKS)(Reg(Bits(TARGET_BTB_SETS bits)) init 0)
  val base_counter = Vec(Reg(Bits(2 bits)) init B"2'b01", CpuDefs.BTB_ENTRY_NUM)

  // Each TAGE table needs two prediction reads and one training read. Explicit
  // replicas keep every copy at 1R1W, allowing an asynchronous distributed RAM
  // instead of a 128-entry register array followed by a large dynamic mux.
  def tageTable(name: String): Mem[Bits] = {
    val table = Mem(Bits(TAGE_ENTRY_BITS bits), CpuDefs.BTB_ENTRY_NUM)
    table.setName(name)
    table.addAttribute("ram_style", "distributed")
    table
  }
  val tage_fetch0_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch0_$level"))
  val tage_fetch1_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch1_$level"))
  val tage_fetch2_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch2_$level"))
  val tage_fetch3_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_fetch3_$level"))
  val tage_operate_tables = Array.tabulate(TAGE_LEVELS)(level => tageTable(s"tage_operate_$level"))
  val tageInitActive = Reg(Bool()) init True
  val tageInitAddress = Reg(UInt(TAGE_INDEX_BITS bits)) init 0

  when(tageInitActive) {
    when(tageInitAddress === U(CpuDefs.BTB_ENTRY_NUM - 1, TAGE_INDEX_BITS bits)) {
      tageInitActive := False
    } otherwise {
      tageInitAddress := tageInitAddress + 1
    }
  }

  val global_history = Reg(Bits(TAGE_HISTORY_BITS bits)) init 0
  global_history.addAttribute("max_fanout", "16")
  // Maintain the three folded forms incrementally when history advances. This
  // keeps the 256-bit history XOR trees out of both prediction read ports.
  val tageIndexHistory = Vec.fill(TAGE_LEVELS)(Reg(Bits(TAGE_INDEX_BITS bits)) init 0)
  val tageTagHistory0 = Vec.fill(TAGE_LEVELS)(Reg(Bits(TAGE_TAG_BITS bits)) init 0)
  val tageTagHistory1 = Vec.fill(TAGE_LEVELS)(Reg(Bits((TAGE_TAG_BITS - 1) bits)) init 0)
  for (level <- 0 until TAGE_LEVELS) {
    tageIndexHistory(level).addAttribute("max_fanout", "8")
    tageTagHistory0(level).addAttribute("max_fanout", "8")
    tageTagHistory1(level).addAttribute("max_fanout", "8")
  }

  val ras_pc      = Vec(Reg(Bits(30 bits)), 16)
  val ras_valid   = Reg(Bits(16 bits)) init 0

  val fetch_pc_r  = Reg(Bits(32 bits))
  val fetch_pc1_r = Reg(Bits(32 bits))
  val fetch_pc2_r = Reg(Bits(32 bits))
  val fetch_pc3_r = Reg(Bits(32 bits))
  val fetch_en_r  = Reg(Bool()) init False

  // Predictor training is intentionally one cycle behind branch resolution.
  // This keeps the EXE result cone away from every distributed-RAM write port
  // while retaining one update per cycle throughput.
  val update_valid        = Reg(Bool()) init False
  val update_pc           = Reg(Bits(32 bits)) init 0
  val update_index        = Reg(Bits(CpuDefs.BTB_INDEX_WD bits)) init 0
  val update_pop_ras      = Reg(Bool()) init False
  val update_push_ras     = Reg(Bool()) init False
  val update_add_entry    = Reg(Bool()) init False
  val update_delete_entry = Reg(Bool()) init False
  val update_pre_error    = Reg(Bool()) init False
  val update_pre_right    = Reg(Bool()) init False
  val update_target_error = Reg(Bool()) init False
  val update_right_orien  = Reg(Bool()) init False
  val update_right_target = Reg(Bits(32 bits)) init 0

  update_valid := io.input.operate_en
  when(io.input.operate_en) {
    update_pc           := io.input.operate_pc
    update_index        := io.input.operate_index
    update_pop_ras      := io.input.pop_ras
    update_push_ras     := io.input.push_ras
    update_add_entry    := io.input.add_entry
    update_delete_entry := io.input.delete_entry
    update_pre_error    := io.input.pre_error
    update_pre_right    := io.input.pre_right
    update_target_error := io.input.target_error
    update_right_orien  := io.input.right_orien
    update_right_target := io.input.right_target
  }

  // The PCs still feed TAGE and RAS lookup logic in addition to the target BTB.
  fetch_pc_r.addAttribute("max_fanout", "16")
  fetch_pc1_r.addAttribute("max_fanout", "16")
  fetch_pc2_r.addAttribute("max_fanout", "16")
  fetch_pc3_r.addAttribute("max_fanout", "16")

  val ras     = Vec(Reg(Bits(30 bits)), 8)
  val ras_ptr = Reg(Bits(4 bits)) init 0

  val fcsr = Reg(Bits(8 bits)) init B"8'b10001011"

  // --- combinational signals ---
  val ras_top                      = Bits(30 bits)
  val ras_full                     = Bool()
  val ras_empty                    = Bool()

  val ras_match_rd                 = Bits(16 bits)
  val ras_match1_rd                = Bits(16 bits)
  val ras_match2_rd                = Bits(16 bits)
  val ras_match3_rd                = Bits(16 bits)

  val btb_match                    = Bool()
  val ras_match                    = Bool()
  val btb_match1                   = Bool()
  val ras_match1                   = Bool()
  val btb_match2                   = Bool()
  val ras_match2                   = Bool()
  val btb_match3                   = Bool()
  val ras_match3                   = Bool()

  val btb_match_target             = Bits(30 bits)
  val btb_match_taken              = Bool()
  val btb_match_index              = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match_index              = Bits(4 bits)
  val btb_match1_target            = Bits(30 bits)
  val btb_match1_taken             = Bool()
  val btb_match1_index             = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match1_index             = Bits(4 bits)
  val btb_match2_target            = Bits(30 bits)
  val btb_match2_taken             = Bool()
  val btb_match2_index             = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match2_index             = Bits(4 bits)
  val btb_match3_target            = Bits(30 bits)
  val btb_match3_taken             = Bool()
  val btb_match3_index             = Bits(CpuDefs.BTB_INDEX_WD bits)
  val ras_match3_index             = Bits(4 bits)

  val ras_all_entry_valid          = Bool()
  val ras_select_one_invalid_entry = Bits(4 bits)
  val ras_add_entry_index          = Bits(4 bits)
  val bht_update_en                = Bool()

  def satInc(value: Bits): Bits = Mux(value.andR, value, (value.asUInt + 1).asBits.resize(value.getWidth))
  def satDec(value: Bits): Bits = Mux(!value.orR, value, (value.asUInt - 1).asBits.resize(value.getWidth))
  def satUpdate(value: Bits, taken: Bool): Bits = Mux(taken, satInc(value), satDec(value))

  def advanceFoldedHistory(folded: Bits, historyLength: Int, newestBit: Bool): Bits = {
    val width = folded.getWidth
    val rotated = folded(width - 2 downto 0) ## folded(width - 1)
    val newest = Mux(newestBit, B(1, width bits), B(0, width bits))
    val outgoingMask = B(BigInt(1) << (historyLength % width), width bits)
    val outgoing = Mux(global_history(historyLength - 1), outgoingMask, B(0, width bits))
    rotated ^ newest ^ outgoing
  }

  def tageIndex(pc: Bits, level: Int): Bits = {
    pc(8 downto 2) ^
      pc(15 downto 9) ^
      tageIndexHistory(level)
  }

  def tageTagHash(pc: Bits, level: Int): Bits = {
    val folded0 = tageTagHistory0(level)
    val folded1 = tageTagHistory1(level).resize(TAGE_TAG_BITS)
    pc(9 downto 2) ^ folded0 ^ (folded1.asUInt << 1).resize(TAGE_TAG_BITS).asBits
  }

  def tagePredict(pc: Bits, port: Int): Bool = {
    val baseIndex = pc(8 downto 2)
    val hit = Bits(TAGE_LEVELS bits)
    val index = Vec(Bits(TAGE_INDEX_BITS bits), TAGE_LEVELS)
    val tag = Vec(Bits(TAGE_TAG_BITS bits), TAGE_LEVELS)
    val entry = Vec(Bits(TAGE_ENTRY_BITS bits), TAGE_LEVELS)
    for (level <- 0 until TAGE_LEVELS) {
      index(level) := tageIndex(pc, level)
      tag(level) := tageTagHash(pc, level)
      val table = if (port == 0) tage_fetch0_tables(level)
        else if (port == 1) tage_fetch1_tables(level)
        else if (port == 2) tage_fetch2_tables(level)
        else tage_fetch3_tables(level)
      entry(level) := table.readAsync(index(level).asUInt)
      hit(level) := !tageInitActive && entry(level)(TAGE_VALID_BIT) &&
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
    fetch_pc2_r := io.input.fetch_pc2
    fetch_pc3_r := io.input.fetch_pc3
  }

  ras_add_entry_index          := Mux(ras_all_entry_valid, fcsr(3 downto 0), ras_select_one_invalid_entry)
  ras_all_entry_valid          := ras_valid.andR
  ras_select_one_invalid_entry := Tools.firstOneIndex(~ras_valid)
  bht_update_en                := update_add_entry || update_target_error || update_pre_error || update_pre_right

  val operate_base_index = update_pc(8 downto 2)
  val operate_tage_index = Vec(Bits(TAGE_INDEX_BITS bits), TAGE_LEVELS)
  val operate_tage_tag = Vec(Bits(TAGE_TAG_BITS bits), TAGE_LEVELS)
  val operate_tage_entry = Vec(Bits(TAGE_ENTRY_BITS bits), TAGE_LEVELS)
  val operate_tage_hit = Bits(TAGE_LEVELS bits)
  val operate_tage_taken = Bits(TAGE_LEVELS bits)
  for (level <- 0 until TAGE_LEVELS) {
    operate_tage_index(level) := tageIndex(update_pc, level)
    operate_tage_tag(level) := tageTagHash(update_pc, level)
    operate_tage_entry(level) := tage_operate_tables(level).readAsync(operate_tage_index(level).asUInt)
    operate_tage_hit(level) := !tageInitActive && operate_tage_entry(level)(TAGE_VALID_BIT) &&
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

  val tage_allocate_need = !tageInitActive && bht_update_en &&
    (!operate_provider_hit || update_pre_error)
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

  val tage_write_enable = !tageInitActive && update_valid &&
    !update_pop_ras && bht_update_en
  for (level <- 0 until TAGE_LEVELS) {
    val providerSelected = operate_provider_hit &&
      (operate_provider_level.asUInt === U(level, 2 bits))
    val writeEnable = tage_write_enable && (providerSelected || tage_allocate_select(level))
    val providerCounter = satUpdate(
      operate_tage_entry(level)(TAGE_CTR_HIGH downto TAGE_CTR_LOW),
      update_right_orien
    )
    val providerUseful = Mux(operate_provider_taken === update_right_orien,
      satInc(operate_tage_entry(level)(TAGE_USEFUL_HIGH downto 0)),
      satDec(operate_tage_entry(level)(TAGE_USEFUL_HIGH downto 0)))
    val providerEntry = operate_tage_entry(level)(TAGE_VALID_BIT downto TAGE_TAG_LOW) ##
      providerCounter ## providerUseful
    val allocatedEntry = B"1'b1" ## operate_tage_tag(level) ##
      Mux(update_right_orien, B"3'b100", B"3'b011") ## B"2'b00"
    val writeData = Mux(tage_allocate_select(level), allocatedEntry, providerEntry)

    val tableWriteAddress = Mux(tageInitActive, tageInitAddress,
      operate_tage_index(level).asUInt)
    val tableWriteData = Mux(tageInitActive, TAGE_RESET_ENTRY, writeData)
    val tableWriteEnable = tageInitActive || writeEnable

    tage_fetch0_tables(level).write(tableWriteAddress, tableWriteData, tableWriteEnable)
    tage_fetch1_tables(level).write(tableWriteAddress, tableWriteData, tableWriteEnable)
    tage_fetch2_tables(level).write(tableWriteAddress, tableWriteData, tableWriteEnable)
    tage_fetch3_tables(level).write(tableWriteAddress, tableWriteData, tableWriteEnable)
    tage_operate_tables(level).write(tableWriteAddress, tableWriteData, tableWriteEnable)
  }

  // Existing entries carry their way through the pipeline. Allocations prefer
  // an invalid way, then use the per-set pseudo-LRU victim bit.
  val operateTargetIndex = update_pc(2) ##
    update_pc(TARGET_BTB_TAG_LOW - 1 downto 3)
  val targetUpdateIndex = Mux(update_add_entry, operateTargetIndex,
    update_index(TARGET_BTB_PHYS_INDEX_BITS - 1 downto 0))
  val targetUpdateBank = targetUpdateIndex(TARGET_BTB_PHYS_INDEX_BITS - 1)
  val targetUpdateSet = targetUpdateIndex(TARGET_BTB_SET_BITS - 1 downto 0).asUInt
  val targetUpdatePayload = update_pc(31 downto TARGET_BTB_TAG_LOW) ##
    update_right_target(31 downto 2)
  val targetPayloadWrite = update_valid && !update_pop_ras &&
    (update_add_entry || update_target_error)

  for (bank <- 0 until TARGET_BTB_BANKS) {
    val bankSelected = targetUpdateBank === (if (bank == 0) False else True)
    val way0Invalid = !target_btb_valid(bank)(0)(targetUpdateSet)
    val way1Invalid = !target_btb_valid(bank)(1)(targetUpdateSet)
    val allocateWay = Mux(way0Invalid, False,
      Mux(way1Invalid, True, target_btb_replace(bank)(targetUpdateSet)))
    val updateWay = Mux(update_add_entry, allocateWay,
      update_index(CpuDefs.BTB_INDEX_WD - 1))

    for (way <- 0 until TARGET_BTB_WAYS) {
      val waySelected = updateWay === (if (way == 0) False else True)
      target_btb(bank)(way).write(targetUpdateSet, targetUpdatePayload,
        targetPayloadWrite && bankSelected && waySelected)
      target_btb_wide(bank)(way).write(targetUpdateSet, targetUpdatePayload,
        targetPayloadWrite && bankSelected && waySelected)

      when(update_valid && !update_pop_ras && bankSelected && waySelected) {
        when(update_delete_entry) {
          target_btb_valid(bank)(way)(targetUpdateSet) := False
        } elsewhen(update_add_entry || update_target_error) {
          target_btb_valid(bank)(way)(targetUpdateSet) := True
        }
      }
    }

    when(update_valid && !update_pop_ras && bankSelected &&
        (update_add_entry || update_target_error || update_pre_error || update_pre_right)) {
      target_btb_replace(bank)(targetUpdateSet) := !updateWay
    }
  }

  // --- direction predictor / RAS update ---
  when(update_valid && !update_pop_ras) {
    when(bht_update_en) {
      base_counter(operate_base_index.asUInt) :=
        satUpdate(base_counter(operate_base_index.asUInt), update_right_orien)

      for (level <- 0 until TAGE_LEVELS) {
        tageIndexHistory(level) := advanceFoldedHistory(
          tageIndexHistory(level), TageHistoryLengths(level), update_right_orien)
        tageTagHistory0(level) := advanceFoldedHistory(
          tageTagHistory0(level), TageHistoryLengths(level), update_right_orien)
        tageTagHistory1(level) := advanceFoldedHistory(
          tageTagHistory1(level), TageHistoryLengths(level), update_right_orien)
      }
      global_history := global_history(TAGE_HISTORY_BITS - 2 downto 0) ## update_right_orien.asBits
    }
  } elsewhen(update_valid && update_pop_ras) {
    when(update_add_entry) {
      ras_valid(ras_add_entry_index.asUInt) := True
      ras_pc(ras_add_entry_index.asUInt)    := update_pc(31 downto 2)
    }
  }

  // --- indexed target / RAS lookup ---
  // The two consecutive PCs always select opposite banks, so each target bank
  // needs only one asynchronous read port.
  val fetchTargetSet = fetch_pc_r(TARGET_BTB_TAG_LOW - 1 downto 3).asUInt
  val fetch1TargetSet = fetch_pc1_r(TARGET_BTB_TAG_LOW - 1 downto 3).asUInt
  val fetch2TargetSet = fetch_pc2_r(TARGET_BTB_TAG_LOW - 1 downto 3).asUInt
  val fetch3TargetSet = fetch_pc3_r(TARGET_BTB_TAG_LOW - 1 downto 3).asUInt
  val targetBankReadSet = Vec(UInt(TARGET_BTB_SET_BITS bits), TARGET_BTB_BANKS)
  targetBankReadSet(0) := Mux(fetch_pc_r(2), fetch1TargetSet, fetchTargetSet)
  targetBankReadSet(1) := Mux(fetch_pc_r(2), fetchTargetSet, fetch1TargetSet)
  val targetWideBankReadSet = Vec(UInt(TARGET_BTB_SET_BITS bits), TARGET_BTB_BANKS)
  targetWideBankReadSet(0) := Mux(fetch_pc2_r(2), fetch3TargetSet, fetch2TargetSet)
  targetWideBankReadSet(1) := Mux(fetch_pc2_r(2), fetch2TargetSet, fetch3TargetSet)

  val targetBankPayload = Array.fill(TARGET_BTB_BANKS, TARGET_BTB_WAYS)(
    Bits(TARGET_BTB_PAYLOAD_BITS bits))
  val targetBankValid = Array.fill(TARGET_BTB_BANKS, TARGET_BTB_WAYS)(Bool())
  val targetWideBankPayload = Array.fill(TARGET_BTB_BANKS, TARGET_BTB_WAYS)(
    Bits(TARGET_BTB_PAYLOAD_BITS bits))
  val targetWideBankValid = Array.fill(TARGET_BTB_BANKS, TARGET_BTB_WAYS)(Bool())
  for (bank <- 0 until TARGET_BTB_BANKS) {
    for (way <- 0 until TARGET_BTB_WAYS) {
      targetBankPayload(bank)(way) := target_btb(bank)(way).readAsync(targetBankReadSet(bank))
      targetBankValid(bank)(way) := target_btb_valid(bank)(way)(targetBankReadSet(bank))
      targetWideBankPayload(bank)(way) :=
        target_btb_wide(bank)(way).readAsync(targetWideBankReadSet(bank))
      targetWideBankValid(bank)(way) := target_btb_valid(bank)(way)(targetWideBankReadSet(bank))
    }
  }

  val fetchTargetPayload = Vec(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_WAYS)
  val fetch1TargetPayload = Vec(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_WAYS)
  val fetchTargetMatch = Bits(TARGET_BTB_WAYS bits)
  val fetch1TargetMatch = Bits(TARGET_BTB_WAYS bits)
  val fetch2TargetPayload = Vec(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_WAYS)
  val fetch3TargetPayload = Vec(Bits(TARGET_BTB_PAYLOAD_BITS bits), TARGET_BTB_WAYS)
  val fetch2TargetMatch = Bits(TARGET_BTB_WAYS bits)
  val fetch3TargetMatch = Bits(TARGET_BTB_WAYS bits)
  for (way <- 0 until TARGET_BTB_WAYS) {
    fetchTargetPayload(way) := Mux(fetch_pc_r(2),
      targetBankPayload(1)(way), targetBankPayload(0)(way))
    fetch1TargetPayload(way) := Mux(fetch_pc1_r(2),
      targetBankPayload(1)(way), targetBankPayload(0)(way))
    val fetchTargetValid = Mux(fetch_pc_r(2),
      targetBankValid(1)(way), targetBankValid(0)(way))
    val fetch1TargetValid = Mux(fetch_pc1_r(2),
      targetBankValid(1)(way), targetBankValid(0)(way))
    fetchTargetMatch(way) := fetch_en_r && fetchTargetValid &&
      (fetchTargetPayload(way)(TARGET_BTB_PAYLOAD_BITS - 1 downto 30) ===
        fetch_pc_r(31 downto TARGET_BTB_TAG_LOW))
    fetch1TargetMatch(way) := fetch_en_r && fetch1TargetValid &&
      (fetch1TargetPayload(way)(TARGET_BTB_PAYLOAD_BITS - 1 downto 30) ===
        fetch_pc1_r(31 downto TARGET_BTB_TAG_LOW))
    fetch2TargetPayload(way) := Mux(fetch_pc2_r(2),
      targetWideBankPayload(1)(way), targetWideBankPayload(0)(way))
    fetch3TargetPayload(way) := Mux(fetch_pc3_r(2),
      targetWideBankPayload(1)(way), targetWideBankPayload(0)(way))
    val fetch2TargetValid = Mux(fetch_pc2_r(2),
      targetWideBankValid(1)(way), targetWideBankValid(0)(way))
    val fetch3TargetValid = Mux(fetch_pc3_r(2),
      targetWideBankValid(1)(way), targetWideBankValid(0)(way))
    fetch2TargetMatch(way) := fetch_en_r && fetch2TargetValid &&
      (fetch2TargetPayload(way)(TARGET_BTB_PAYLOAD_BITS - 1 downto 30) ===
        fetch_pc2_r(31 downto TARGET_BTB_TAG_LOW))
    fetch3TargetMatch(way) := fetch_en_r && fetch3TargetValid &&
      (fetch3TargetPayload(way)(TARGET_BTB_PAYLOAD_BITS - 1 downto 30) ===
        fetch_pc3_r(31 downto TARGET_BTB_TAG_LOW))
  }

  btb_match := fetchTargetMatch.orR
  btb_match1 := fetch1TargetMatch.orR
  btb_match2 := fetch2TargetMatch.orR
  btb_match3 := fetch3TargetMatch.orR
  val btbMatchWay = Tools.encode(fetchTargetMatch)
  val btbMatch1Way = Tools.encode(fetch1TargetMatch)
  val btbMatch2Way = Tools.encode(fetch2TargetMatch)
  val btbMatch3Way = Tools.encode(fetch3TargetMatch)
  btb_match_target := (0 until TARGET_BTB_WAYS)
    .map(way => Mux(fetchTargetMatch(way), fetchTargetPayload(way)(29 downto 0), B(0, 30 bits)))
    .reduce(_ | _)
  btb_match1_target := (0 until TARGET_BTB_WAYS)
    .map(way => Mux(fetch1TargetMatch(way), fetch1TargetPayload(way)(29 downto 0), B(0, 30 bits)))
    .reduce(_ | _)
  btb_match2_target := (0 until TARGET_BTB_WAYS)
    .map(way => Mux(fetch2TargetMatch(way), fetch2TargetPayload(way)(29 downto 0), B(0, 30 bits)))
    .reduce(_ | _)
  btb_match3_target := (0 until TARGET_BTB_WAYS)
    .map(way => Mux(fetch3TargetMatch(way), fetch3TargetPayload(way)(29 downto 0), B(0, 30 bits)))
    .reduce(_ | _)
  btb_match_index := btbMatchWay ## fetch_pc_r(2) ##
    fetch_pc_r(TARGET_BTB_TAG_LOW - 1 downto 3)
  btb_match1_index := btbMatch1Way ## fetch_pc1_r(2) ##
    fetch_pc1_r(TARGET_BTB_TAG_LOW - 1 downto 3)
  btb_match2_index := btbMatch2Way ## fetch_pc2_r(2) ##
    fetch_pc2_r(TARGET_BTB_TAG_LOW - 1 downto 3)
  btb_match3_index := btbMatch3Way ## fetch_pc3_r(2) ##
    fetch_pc3_r(TARGET_BTB_TAG_LOW - 1 downto 3)

  // JIRL/RAS lookup remains a small 16-entry CAM.
  for (i <- 0 until 16) {
    ras_match_rd(i) := fetch_en_r && ((fetch_pc_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
    ras_match1_rd(i) := fetch_en_r && ((fetch_pc1_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
    ras_match2_rd(i) := fetch_en_r && ((fetch_pc2_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
    ras_match3_rd(i) := fetch_en_r && ((fetch_pc3_r(31 downto 2) === ras_pc(i)) && ras_valid(i))
  }
  ras_match := ras_match_rd.orR && !ras_empty
  ras_match1 := ras_match1_rd.orR && !ras_empty
  ras_match2 := ras_match2_rd.orR && !ras_empty
  ras_match3 := ras_match3_rd.orR && !ras_empty

  ras_top := ras((ras_ptr.asUInt - 1).resize(3 bits)) // ras modify may before inst fetch

  ras_match_index := Tools.encode(ras_match_rd)
  ras_match1_index := Tools.encode(ras_match1_rd)
  ras_match2_index := Tools.encode(ras_match2_rd)
  ras_match3_index := Tools.encode(ras_match3_rd)

  btb_match_taken := tagePredict(fetch_pc_r, 0)
  btb_match1_taken := tagePredict(fetch_pc1_r, 1)
  btb_match2_taken := tagePredict(fetch_pc2_r, 2)
  btb_match3_taken := tagePredict(fetch_pc3_r, 3)

  io.output.ret_pc := (Mux(ras_match, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match, btb_match_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret_en := btb_match || ras_match
  io.output.taken  := (btb_match && btb_match_taken) || ras_match
  io.output.ret_index := Mux(btb_match, btb_match_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match, B(0, (CpuDefs.BTB_INDEX_WD - 4) bits) ## ras_match_index,
                    B(0, CpuDefs.BTB_INDEX_WD bits))
  io.output.ret1_pc := (Mux(ras_match1, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match1, btb_match1_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret1_en := btb_match1 || ras_match1
  io.output.taken1 := (btb_match1 && btb_match1_taken) || ras_match1
  io.output.ret1_index := Mux(btb_match1, btb_match1_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match1, B(0, (CpuDefs.BTB_INDEX_WD - 4) bits) ## ras_match1_index,
                    B(0, CpuDefs.BTB_INDEX_WD bits))
  io.output.ret2_pc := (Mux(ras_match2, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match2, btb_match2_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret2_en := btb_match2 || ras_match2
  io.output.taken2 := (btb_match2 && btb_match2_taken) || ras_match2
  io.output.ret2_index := Mux(btb_match2, btb_match2_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match2, B(0, (CpuDefs.BTB_INDEX_WD - 4) bits) ## ras_match2_index,
                    B(0, CpuDefs.BTB_INDEX_WD bits))
  io.output.ret3_pc := (Mux(ras_match3, ras_top ## B"2'b00", B(0, 32 bits)) |
                Mux(btb_match3, btb_match3_target ## B"2'b00", B(0, 32 bits)))
  io.output.ret3_en := btb_match3 || ras_match3
  io.output.taken3 := (btb_match3 && btb_match3_taken) || ras_match3
  io.output.ret3_index := Mux(btb_match3, btb_match3_index, B(0, CpuDefs.BTB_INDEX_WD bits)) |
                  Mux(ras_match3, B(0, (CpuDefs.BTB_INDEX_WD - 4) bits) ## ras_match3_index,
                    B(0, CpuDefs.BTB_INDEX_WD bits))

  ras_full  := ras_ptr(3)
  ras_empty := ras_ptr.asUInt === 0

  // --- RAS stack pointer update ---
  when(update_valid) {
    when(update_push_ras && !ras_full) {
      ras(ras_ptr.asUInt.resize(3 bits)) := (update_pc(31 downto 2).asUInt + U(1)).asBits
      ras_ptr := (ras_ptr.asUInt + 1).asBits
    } elsewhen(update_pop_ras && !ras_empty) {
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
