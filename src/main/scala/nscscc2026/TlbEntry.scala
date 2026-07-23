package nscscc2026

import spinal.core._
import spinal.lib._

abstract class TLBEntry(tlbnum: Int, definitionName: String) extends Component {
  setDefinitionName(definitionName)
  noIoPrefix()

  private val indexWidth = log2Up(tlbnum)

  val io = new Bundle {
    val input = new Bundle {
      val fetch = in Bool ()
      val vppn = in Bits (19 bits)
      val odd_page = in Bool ()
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
      val found = out Bool ()
      val index = out Bits (5 bits)
      val hit = out Bool ()
      val ps = out Bits (6 bits)
      val ppn = out Bits (20 bits)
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

  val vppn_r     = Reg(Bits(19 bits))
  val odd_page_r = Reg(Bool())
  val asid_r     = Reg(Bits(10 bits))
  val fetch_r    = Reg(Bool()) init False

  fetch_r := io.input.fetch
  when(io.input.fetch) {
    vppn_r     := io.input.vppn
    odd_page_r := io.input.odd_page
    asid_r     := io.input.asid
  }

  val matches         = Vec(Bool(), tlbnum)
  val oddPageByEntry  = Vec(Bool(), tlbnum)

  for (i <- 0 until tlbnum) {
    val ps12 = tlb_ps(i) === B(12, 6 bits)
    oddPageByEntry(i) := Mux(ps12, odd_page_r, vppn_r(8))
    val virtualPageMatch = Mux(
      ps12,
      vppn_r === tlb_vppn(i),
      vppn_r(18 downto 9) === tlb_vppn(i)(18 downto 9)
    )
    matches(i) := tlb_e(i) && virtualPageMatch && ((asid_r === tlb_asid(i)) || tlb_g(i))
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

  def selectBits(values: Seq[Bits], width: Int): Bits = balancedBitsOr(
    values.zipWithIndex.map { case (value, index) => Mux(matches(index), value, B(0, width bits)) }
  )

  def selectBool(values: Seq[Bool]): Bool = balancedBoolOr(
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

  io.output.found := balancedBoolOr((0 until tlbnum).map(matches(_)))
  io.output.index := matchIndex.asBits.resize(5)
  io.output.hit   := fetch_r && io.output.found
  io.output.ps    := selectBits((0 until tlbnum).map(tlb_ps(_)), 6)
  io.output.ppn   := selectBits(selectedPpn, 20)
  io.output.v     := selectBool(selectedV)
  io.output.d     := selectBool(selectedD)
  io.output.mat   := selectBits(selectedMat, 2)
  io.output.plv   := selectBits(selectedPlv, 2)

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

case class ITLBENTRY(tlbnum: Int = 32) extends TLBEntry(tlbnum, "itlb_entry")

case class DTLBENTRY(tlbnum: Int = 32) extends TLBEntry(tlbnum, "dtlb_entry")
