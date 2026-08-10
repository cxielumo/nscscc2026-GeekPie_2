package nscscc2026

import spinal.core._

abstract class TLBEntry(
    tlbnum: Int,
    definitionName: String,
    pipelineOutput: Boolean,
    pipelineTranslatedTag: Boolean = false
) extends Component {
  setDefinitionName(definitionName)
  noIoPrefix()

  private val indexWidth = log2Up(tlbnum)
  private val bankCount = 4
  require(tlbnum % bankCount == 0, s"TLB entry count $tlbnum must be divisible by $bankCount")
  private val entriesPerBank = tlbnum / bankCount
  private val vaddrLowWidth = 22 - CacheConfig.TagLsb
  private val page4KTagVaddrWidth = 12 - CacheConfig.TagLsb
  require(page4KTagVaddrWidth >= 0, "cache index must not extend above the 4 KiB page offset")

  val io = new Bundle {
    val input = new Bundle {
      val fetch = in Bool ()
      val vppn = in Bits (19 bits)
      val odd_page = in Bool ()
      val vaddr_low = in Bits (vaddrLowWidth bits)
      val asid = in Bits (10 bits)
      val we = in Bool ()
      val w_index = in Bits (indexWidth bits)
      val w_vppn = in Bits (19 bits)
      val w_asid = in Bits (10 bits)
      val w_g = in Bool ()
      val w_ps = in Bits (6 bits)
      val w_e = in Bool ()
      val w_v0 = in Bool ()
      val w_d0 = in Bool ()
      val w_mat0 = in Bits (2 bits)
      val w_plv0 = in Bits (2 bits)
      val w_ppn0 = in Bits (20 bits)
      val w_v1 = in Bool ()
      val w_d1 = in Bool ()
      val w_mat1 = in Bits (2 bits)
      val w_plv1 = in Bits (2 bits)
      val w_ppn1 = in Bits (20 bits)
      val r_index = in Bits (indexWidth bits)
      val inv_en = in Bool ()
      val inv_op = in Bits (5 bits)
      val inv_asid = in Bits (10 bits)
      val inv_vpn = in Bits (19 bits)
    }

    val output = new Bundle {
      val valid = out Bool ()
      val found = out Bool ()
      val index = out Bits (5 bits)
      val hit = out Bool ()
      val ps = out Bits (6 bits)
      val ppn = out Bits (20 bits)
      val translated_tag = out Bits (CacheConfig.TagWidth bits)
      val v = out Bool ()
      val d = out Bool ()
      val mat = out Bits (2 bits)
      val plv = out Bits (2 bits)
      val r_vppn = out Bits (19 bits)
      val r_asid = out Bits (10 bits)
      val r_g = out Bool ()
      val r_ps = out Bits (6 bits)
      val r_e = out Bool ()
      val r_v0 = out Bool ()
      val r_d0 = out Bool ()
      val r_mat0 = out Bits (2 bits)
      val r_plv0 = out Bits (2 bits)
      val r_ppn0 = out Bits (20 bits)
      val r_v1 = out Bool ()
      val r_d1 = out Bool ()
      val r_mat1 = out Bits (2 bits)
      val r_plv1 = out Bits (2 bits)
      val r_ppn1 = out Bits (20 bits)
    }
  }

  val tlb_vppn = Vec(Reg(Bits(19 bits)), tlbnum)
  val tlb_e    = Vec(Reg(Bool())       , tlbnum)
  val tlb_asid = Vec(Reg(Bits(10 bits)), tlbnum)
  val tlb_g    = Vec(Reg(Bool())       , tlbnum)
  val tlb_ps   = Vec(Reg(Bits(6 bits)) , tlbnum)
  val tlb_ppn0 = Vec(Reg(Bits(20 bits)), tlbnum)
  val tlb_plv0 = Vec(Reg(Bits(2 bits)) , tlbnum)
  val tlb_mat0 = Vec(Reg(Bits(2 bits)) , tlbnum)
  val tlb_d0   = Vec(Reg(Bool())       , tlbnum)
  val tlb_v0   = Vec(Reg(Bool())       , tlbnum)
  val tlb_ppn1 = Vec(Reg(Bits(20 bits)), tlbnum)
  val tlb_plv1 = Vec(Reg(Bits(2 bits)) , tlbnum)
  val tlb_mat1 = Vec(Reg(Bits(2 bits)) , tlbnum)
  val tlb_d1   = Vec(Reg(Bool())       , tlbnum)
  val tlb_v1   = Vec(Reg(Bool())       , tlbnum)

  val lookupVppn = Vec(Bits(19 bits), bankCount)
  val lookupOddPage = Vec(Bool(), bankCount)
  val lookupAsid = Vec(Bits(10 bits), bankCount)
  val lookupVaddrLow = Bits(vaddrLowWidth bits)
  val lookupValid = Bool()

  if (pipelineOutput) {
    for (bank <- 0 until bankCount) {
      lookupVppn(bank) := io.input.vppn
      lookupOddPage(bank) := io.input.odd_page
      lookupAsid(bank) := io.input.asid
      lookupVppn(bank).addAttribute("keep", "true")
      lookupVppn(bank).addAttribute("max_fanout", "16")
      lookupOddPage(bank).addAttribute("keep", "true")
      lookupOddPage(bank).addAttribute("max_fanout", "16")
      lookupAsid(bank).addAttribute("keep", "true")
      lookupAsid(bank).addAttribute("max_fanout", "16")
    }
    lookupVaddrLow := io.input.vaddr_low
    lookupValid := io.input.fetch
  } else {
    val vppn_r = Vec.fill(bankCount)(Reg(Bits(19 bits)))
    val odd_page_r = Vec.fill(bankCount)(Reg(Bool()))
    val asid_r = Vec.fill(bankCount)(Reg(Bits(10 bits)))
    val vaddrLow_r = Reg(Bits(vaddrLowWidth bits))
    val fetch_r = Reg(Bool()) init False

    for (bank <- 0 until bankCount) {
      vppn_r(bank).addAttribute("keep", "true")
      vppn_r(bank).addAttribute("max_fanout", "16")
      odd_page_r(bank).addAttribute("keep", "true")
      odd_page_r(bank).addAttribute("max_fanout", "16")
      asid_r(bank).addAttribute("keep", "true")
      asid_r(bank).addAttribute("max_fanout", "16")
    }

    fetch_r := io.input.fetch
    when(io.input.fetch) {
      for (bank <- 0 until bankCount) {
        vppn_r(bank) := io.input.vppn
        odd_page_r(bank) := io.input.odd_page
        asid_r(bank) := io.input.asid
      }
      vaddrLow_r := io.input.vaddr_low
    }

    for (bank <- 0 until bankCount) {
      lookupVppn(bank) := vppn_r(bank)
      lookupOddPage(bank) := odd_page_r(bank)
      lookupAsid(bank) := asid_r(bank)
    }
    lookupVaddrLow := vaddrLow_r
    lookupValid := fetch_r
  }

  val matches         = Vec(Bool(), tlbnum)
  val oddPageByEntry  = Vec(Bool(), tlbnum)

  for (i <- 0 until tlbnum) {
    val bank = i / entriesPerBank
    val ps12 = tlb_ps(i) === B(12, 6 bits)
    oddPageByEntry(i) := Mux(ps12, lookupOddPage(bank), lookupVppn(bank)(8))
    val virtualPageMatch = Mux(
      ps12,
      lookupVppn(bank) === tlb_vppn(i),
      lookupVppn(bank)(18 downto 9) === tlb_vppn(i)(18 downto 9)
    )
    matches(i) := tlb_e(i) && virtualPageMatch && ((lookupAsid(bank) === tlb_asid(i)) || tlb_g(i))
    if (!pipelineOutput) {
      // ITLB match terms feed several independent metadata selectors. Bound
      // that fanout so the MAT selector gets a local copy near the IF stage.
      matches(i).addAttribute("keep", "true")
      matches(i).addAttribute("max_fanout", "8")
    }
  }

  val matchIndex = Tools.encode(matches.asBits).asUInt

  def balancedBitsOr(values: Seq[Bits]): Bits = {
    if (values.length == 1) {
      values.head
    } else {
      val (left, right) = values.splitAt(values.length / 2)
      balancedBitsOr(left) | balancedBitsOr(right)
    }
  }

  def balancedBoolOr(values: Seq[Bool]): Bool = {
    if (values.length == 1) {
      values.head
    } else {
      val (left, right) = values.splitAt(values.length / 2)
      balancedBoolOr(left) | balancedBoolOr(right)
    }
  }

  def bankedBitsOr(values: Seq[Bits]): Bits = balancedBitsOr(
    (0 until bankCount).map { bank =>
      val start = bank * entriesPerBank
      balancedBitsOr(values.slice(start, start + entriesPerBank))
    }
  )

  def bankedBoolOr(values: Seq[Bool]): Bool = balancedBoolOr(
    (0 until bankCount).map { bank =>
      val start = bank * entriesPerBank
      balancedBoolOr(values.slice(start, start + entriesPerBank))
    }
  )

  def selectBits(values: Seq[Bits], width: Int): Bits = bankedBitsOr(
    values.zipWithIndex.map { case (value, index) => Mux(matches(index), value, B(0, width bits)) }
  )

  def selectBool(values: Seq[Bool]): Bool = bankedBoolOr(
    values.zipWithIndex.map { case (value, index) => matches(index) && value }
  )

  val selectedPpn = (0 until tlbnum).map { index =>
    Mux(oddPageByEntry(index), tlb_ppn1(index), tlb_ppn0(index))
  }
  val selectedV = (0 until tlbnum).map { index =>
    Mux(oddPageByEntry(index), tlb_v1(index), tlb_v0(index))
  }
  val selectedD = (0 until tlbnum).map { index =>
    Mux(oddPageByEntry(index), tlb_d1(index), tlb_d0(index))
  }
  val selectedMat = (0 until tlbnum).map { index =>
    Mux(oddPageByEntry(index), tlb_mat1(index), tlb_mat0(index))
  }
  val selectedPlv = (0 until tlbnum).map { index =>
    Mux(oddPageByEntry(index), tlb_plv1(index), tlb_plv0(index))
  }

  val lookupFound = bankedBoolOr((0 until tlbnum).map(matches(_)))
  val lookupIndex = matchIndex.asBits.resize(5)
  val lookupPs = selectBits((0 until tlbnum).map(tlb_ps(_)), 6)
  val lookupPpn = selectBits(selectedPpn, 20)
  // Select the only page-size predicate needed by address translation directly.
  // This removes a six-bit one-hot select plus equality comparator from the tag path.
  val lookupPage4K = selectBool((0 until tlbnum).map(index => tlb_ps(index) === B(12, 6 bits)))
  val lookup4KTranslatedTag = if (page4KTagVaddrWidth == 0) {
    lookupPpn
  } else {
    lookupPpn ## lookupVaddrLow(page4KTagVaddrWidth - 1 downto 0)
  }
  val lookupTranslatedTag = Mux(
    lookupPage4K,
    lookup4KTranslatedTag,
    lookupPpn(19 downto 10) ## lookupVaddrLow
  )
  val lookupV = selectBool(selectedV)
  val lookupD = selectBool(selectedD)
  val lookupMat = selectBits(selectedMat, 2)
  val lookupPlv = selectBits(selectedPlv, 2)

  if (pipelineOutput) {
    val valid_r = Reg(Bool()) init False
    val found_r = Reg(Bool()) init False
    val index_r = Reg(Bits(5 bits)) init 0
    val hit_r = Reg(Bool()) init False
    val ps_r = Reg(Bits(6 bits)) init 0
    val ppn_r = Reg(Bits(20 bits)) init 0
    val translatedTag_r = Reg(Bits(CacheConfig.TagWidth bits)) init 0
    val v_r = Reg(Bool()) init False
    val d_r = Reg(Bool()) init False
    val mat_r = Reg(Bits(2 bits)) init 0
    val plv_r = Reg(Bits(2 bits)) init 0

    hit_r := lookupValid && lookupFound
    when(lookupValid) {
      valid_r := True
      found_r := lookupFound
      index_r := lookupIndex
      ps_r := lookupPs
      ppn_r := lookupPpn
      translatedTag_r := lookupTranslatedTag
      v_r := lookupV
      d_r := lookupD
      mat_r := lookupMat
      plv_r := lookupPlv
    }

    io.output.valid := valid_r
    io.output.found := found_r
    io.output.index := index_r
    io.output.hit := hit_r
    io.output.ps := ps_r
    io.output.ppn := ppn_r
    io.output.translated_tag := translatedTag_r
    io.output.v := v_r
    io.output.d := d_r
    io.output.mat := mat_r
    io.output.plv := plv_r
  } else {
    val translatedTag_r = if (pipelineTranslatedTag) {
      val r = Reg(Bits(CacheConfig.TagWidth bits)) init 0
      r := lookupTranslatedTag
      Some(r)
    } else {
      None
    }

    io.output.valid := lookupValid
    io.output.found := lookupFound
    io.output.index := lookupIndex
    io.output.hit := lookupValid && lookupFound
    io.output.ps := lookupPs
    io.output.ppn := lookupPpn
    io.output.translated_tag := translatedTag_r.getOrElse(lookupTranslatedTag)
    io.output.v := lookupV
    io.output.d := lookupD
    io.output.mat := lookupMat
    io.output.plv := lookupPlv
  }

  when(io.input.we) {
    val writeIndex = io.input.w_index.asUInt
    tlb_vppn(writeIndex) := io.input.w_vppn
    tlb_asid(writeIndex) := io.input.w_asid
    tlb_g(writeIndex)    := io.input.w_g
    tlb_ps(writeIndex)   := io.input.w_ps
    tlb_ppn0(writeIndex) := io.input.w_ppn0
    tlb_plv0(writeIndex) := io.input.w_plv0
    tlb_mat0(writeIndex) := io.input.w_mat0
    tlb_d0(writeIndex)   := io.input.w_d0
    tlb_v0(writeIndex)   := io.input.w_v0
    tlb_ppn1(writeIndex) := io.input.w_ppn1
    tlb_plv1(writeIndex) := io.input.w_plv1
    tlb_mat1(writeIndex) := io.input.w_mat1
    tlb_d1(writeIndex)   := io.input.w_d1
    tlb_v1(writeIndex)   := io.input.w_v1
  }

  io.output.r_vppn := tlb_vppn(io.input.r_index.asUInt)
  io.output.r_asid := tlb_asid(io.input.r_index.asUInt)
  io.output.r_g    := tlb_g(io.input.r_index.asUInt)
  io.output.r_ps   := tlb_ps(io.input.r_index.asUInt)
  io.output.r_e    := tlb_e(io.input.r_index.asUInt)
  io.output.r_v0   := tlb_v0(io.input.r_index.asUInt)
  io.output.r_d0   := tlb_d0(io.input.r_index.asUInt)
  io.output.r_mat0 := tlb_mat0(io.input.r_index.asUInt)
  io.output.r_plv0 := tlb_plv0(io.input.r_index.asUInt)
  io.output.r_ppn0 := tlb_ppn0(io.input.r_index.asUInt)
  io.output.r_v1   := tlb_v1(io.input.r_index.asUInt)
  io.output.r_d1   := tlb_d1(io.input.r_index.asUInt)
  io.output.r_mat1 := tlb_mat1(io.input.r_index.asUInt)
  io.output.r_plv1 := tlb_plv1(io.input.r_index.asUInt)
  io.output.r_ppn1 := tlb_ppn1(io.input.r_index.asUInt)

  for (i <- 0 until tlbnum) {
    when(io.input.we && (io.input.w_index.asUInt === i)) {
      tlb_e(i) := io.input.w_e
    } elsewhen (io.input.inv_en) {
      switch(io.input.inv_op) {
        is(0, 1) {
          tlb_e(i) := False
        }
        is(2) {
          when(tlb_g(i)) {
            tlb_e(i) := False
          }
        }
        is(3) {
          when(!tlb_g(i)) {
            tlb_e(i) := False
          }
        }
        is(4) {
          when(!tlb_g(i) && (tlb_asid(i) === io.input.inv_asid)) {
            tlb_e(i) := False
          }
        }
        is(5) {
          val vpnHit = Mux(
            tlb_ps(i) === B(12, 6 bits),
            tlb_vppn(i) === io.input.inv_vpn,
            tlb_vppn(i)(18 downto 9) === io.input.inv_vpn(18 downto 9)
          )
          when(!tlb_g(i) && (tlb_asid(i) === io.input.inv_asid) && vpnHit) {
            tlb_e(i) := False
          }
        }
        is(6) {
          val vpnHit = Mux(
            tlb_ps(i) === B(12, 6 bits),
            tlb_vppn(i) === io.input.inv_vpn,
            tlb_vppn(i)(18 downto 9) === io.input.inv_vpn(18 downto 9)
          )
          when((tlb_g(i) || (tlb_asid(i) === io.input.inv_asid)) && vpnHit) {
            tlb_e(i) := False
          }
        }
      }
    }
  }
}

// Keep the one-cycle TLB metadata response, but add a second register only on
// the translated tag consumed by ICache. This cuts the TLB -> ICache tag path
// without delaying BTB/exception decisions by another cycle.
case class ITLBENTRY(tlbnum: Int = 32)
    extends TLBEntry(tlbnum, "itlb_entry", pipelineOutput = false, pipelineTranslatedTag = true)

// Register the translated DTLB result so the CAM/select tree stays out of the
// DCache lookup and MEM forwarding timing path.
case class DTLBENTRY(tlbnum: Int = 32) extends TLBEntry(tlbnum, "dtlb_entry", pipelineOutput = true)
