package nscscc2026

import spinal.core._
import spinal.lib._

/** 1:1 translation of tlb_entry.v (openLA500 LoongArch32R MMU CAM TLB).
  * Dual search ports, single write port, single read port, invalidate port.
  * Search inputs are registered one cycle (posedge clk, conditional on fetch);
  * the CAM match therefore uses the registered request — timing preserved.
  */
case class TlbEntry(tlbnum: Int = 32) extends Component {
  setDefinitionName("tlb_entry")
  noIoPrefix()

  val idxW = log2Up(tlbnum) // $clog2(TLBNUM)

  val io = new Bundle {
    // search port 0
    val s0_fetch    = in  Bool ()
    val s0_vppn     = in  Bits (19 bits)
    val s0_odd_page = in  Bool ()
    val s0_asid     = in  Bits (10 bits)
    val s0_found    = out Bool ()
    val s0_index    = out Bits (5 bits)
    val s0_ps       = out Bits (6 bits)
    val s0_ppn      = out Bits (20 bits)
    val s0_v        = out Bool ()
    val s0_d        = out Bool ()
    val s0_mat      = out Bits (2 bits)
    val s0_plv      = out Bits (2 bits)
    // search port 1
    val s1_fetch    = in  Bool ()
    val s1_vppn     = in  Bits (19 bits)
    val s1_odd_page = in  Bool ()
    val s1_asid     = in  Bits (10 bits)
    val s1_found    = out Bool ()
    val s1_index    = out Bits (5 bits)
    val s1_ps       = out Bits (6 bits)
    val s1_ppn      = out Bits (20 bits)
    val s1_v        = out Bool ()
    val s1_d        = out Bool ()
    val s1_mat      = out Bits (2 bits)
    val s1_plv      = out Bits (2 bits)
    // write port
    val we          = in  Bool ()
    val w_index     = in  Bits (idxW bits)
    val w_vppn      = in  Bits (19 bits)
    val w_asid      = in  Bits (10 bits)
    val w_g         = in  Bool ()
    val w_ps        = in  Bits (6 bits)
    val w_e         = in  Bool ()
    val w_v0        = in  Bool ()
    val w_d0        = in  Bool ()
    val w_mat0      = in  Bits (2 bits)
    val w_plv0      = in  Bits (2 bits)
    val w_ppn0      = in  Bits (20 bits)
    val w_v1        = in  Bool ()
    val w_d1        = in  Bool ()
    val w_mat1      = in  Bits (2 bits)
    val w_plv1      = in  Bits (2 bits)
    val w_ppn1      = in  Bits (20 bits)
    // read port
    val r_index     = in  Bits (idxW bits)
    val r_vppn      = out Bits (19 bits)
    val r_asid      = out Bits (10 bits)
    val r_g         = out Bool ()
    val r_ps        = out Bits (6 bits)
    val r_e         = out Bool ()
    val r_v0        = out Bool ()
    val r_d0        = out Bool ()
    val r_mat0      = out Bits (2 bits)
    val r_plv0      = out Bits (2 bits)
    val r_ppn0      = out Bits (20 bits)
    val r_v1        = out Bool ()
    val r_d1        = out Bool ()
    val r_mat1      = out Bits (2 bits)
    val r_plv1      = out Bits (2 bits)
    val r_ppn1      = out Bits (20 bits)
    // invalid port
    val inv_en      = in  Bool ()
    val inv_op      = in  Bits (5 bits)
    val inv_asid    = in  Bits (10 bits)
    val inv_vpn     = in  Bits (19 bits)
  }

  // TLB storage arrays (reg arrays, no reset)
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

  // registered search inputs (no reset)
  val s0_fetch_r    = Reg(Bool())
  val s0_vppn_r     = Reg(Bits(19 bits))
  val s0_odd_page_r = Reg(Bool())
  val s0_asid_r     = Reg(Bits(10 bits))
  val s1_fetch_r    = Reg(Bool())
  val s1_vppn_r     = Reg(Bits(19 bits))
  val s1_odd_page_r = Reg(Bool())
  val s1_asid_r     = Reg(Bits(10 bits))

  s0_fetch_r := io.s0_fetch
  when(io.s0_fetch) {
    s0_vppn_r     := io.s0_vppn
    s0_odd_page_r := io.s0_odd_page
    s0_asid_r     := io.s0_asid
  }
  s1_fetch_r := io.s1_fetch
  when(io.s1_fetch) {
    s1_vppn_r     := io.s1_vppn
    s1_odd_page_r := io.s1_odd_page
    s1_asid_r     := io.s1_asid
  }

  // CAM match
  val match0             = Vec(Bool(), tlbnum)
  val match1             = Vec(Bool(), tlbnum)
  val s0_odd_page_buffer = Vec(Bool(), tlbnum)
  val s1_odd_page_buffer = Vec(Bool(), tlbnum)

  for (i <- 0 until tlbnum) {
    val ps12_0 = tlb_ps(i) === B(12, 6 bits)
    s0_odd_page_buffer(i) := Mux(ps12_0, s0_odd_page_r, s0_vppn_r(8))
    val vmatch0 = Mux(ps12_0, s0_vppn_r === tlb_vppn(i),
                              s0_vppn_r(18 downto 9) === tlb_vppn(i)(18 downto 9))
    match0(i) := tlb_e(i) && vmatch0 && ((s0_asid_r === tlb_asid(i)) || tlb_g(i))

    val ps12_1 = tlb_ps(i) === B(12, 6 bits)
    s1_odd_page_buffer(i) := Mux(ps12_1, s1_odd_page_r, s1_vppn_r(8))
    val vmatch1 = Mux(ps12_1, s1_vppn_r === tlb_vppn(i),
                              s1_vppn_r(18 downto 9) === tlb_vppn(i)(18 downto 9))
    match1(i) := tlb_e(i) && vmatch1 && ((s1_asid_r === tlb_asid(i)) || tlb_g(i))
  }

  // encoder_32_5 (or-based encoder over one-hot match vectors)
  val match0_en = Tools.encode(match0.asBits).asUInt
  val match1_en = Tools.encode(match1.asBits).asUInt

  io.s0_found := match0.asBits.orR
  io.s0_index := match0_en.asBits.resize(5)
  io.s0_ps    := tlb_ps(match0_en)
  io.s0_ppn   := Mux(s0_odd_page_buffer(match0_en), tlb_ppn1(match0_en), tlb_ppn0(match0_en))
  io.s0_v     := Mux(s0_odd_page_buffer(match0_en), tlb_v1(match0_en)  , tlb_v0(match0_en)  )
  io.s0_d     := Mux(s0_odd_page_buffer(match0_en), tlb_d1(match0_en)  , tlb_d0(match0_en)  )
  io.s0_mat   := Mux(s0_odd_page_buffer(match0_en), tlb_mat1(match0_en), tlb_mat0(match0_en))
  io.s0_plv   := Mux(s0_odd_page_buffer(match0_en), tlb_plv1(match0_en), tlb_plv0(match0_en))

  io.s1_found := match1.asBits.orR
  io.s1_index := match1_en.asBits.resize(5)
  io.s1_ps    := tlb_ps(match1_en)
  io.s1_ppn   := Mux(s1_odd_page_buffer(match1_en), tlb_ppn1(match1_en), tlb_ppn0(match1_en))
  io.s1_v     := Mux(s1_odd_page_buffer(match1_en), tlb_v1(match1_en)  , tlb_v0(match1_en)  )
  io.s1_d     := Mux(s1_odd_page_buffer(match1_en), tlb_d1(match1_en)  , tlb_d0(match1_en)  )
  io.s1_mat   := Mux(s1_odd_page_buffer(match1_en), tlb_mat1(match1_en), tlb_mat0(match1_en))
  io.s1_plv   := Mux(s1_odd_page_buffer(match1_en), tlb_plv1(match1_en), tlb_plv0(match1_en))

  // write port (data fields)
  when(io.we) {
    val wi = io.w_index.asUInt
    tlb_vppn(wi) := io.w_vppn
    tlb_asid(wi) := io.w_asid
    tlb_g(wi)    := io.w_g
    tlb_ps(wi)   := io.w_ps
    tlb_ppn0(wi) := io.w_ppn0
    tlb_plv0(wi) := io.w_plv0
    tlb_mat0(wi) := io.w_mat0
    tlb_d0(wi)   := io.w_d0
    tlb_v0(wi)   := io.w_v0
    tlb_ppn1(wi) := io.w_ppn1
    tlb_plv1(wi) := io.w_plv1
    tlb_mat1(wi) := io.w_mat1
    tlb_d1(wi)   := io.w_d1
    tlb_v1(wi)   := io.w_v1
  }

  // read port (combinational)
  io.r_vppn := tlb_vppn(io.r_index.asUInt)
  io.r_asid := tlb_asid(io.r_index.asUInt)
  io.r_g    := tlb_g(io.r_index.asUInt)
  io.r_ps   := tlb_ps(io.r_index.asUInt)
  io.r_e    := tlb_e(io.r_index.asUInt)
  io.r_v0   := tlb_v0(io.r_index.asUInt)
  io.r_d0   := tlb_d0(io.r_index.asUInt)
  io.r_mat0 := tlb_mat0(io.r_index.asUInt)
  io.r_plv0 := tlb_plv0(io.r_index.asUInt)
  io.r_ppn0 := tlb_ppn0(io.r_index.asUInt)
  io.r_v1   := tlb_v1(io.r_index.asUInt)
  io.r_d1   := tlb_d1(io.r_index.asUInt)
  io.r_mat1 := tlb_mat1(io.r_index.asUInt)
  io.r_plv1 := tlb_plv1(io.r_index.asUInt)
  io.r_ppn1 := tlb_ppn1(io.r_index.asUInt)

  // tlb entry valid bit (write / invalidate), per-entry
  for (i <- 0 until tlbnum) {
    when(io.we && (io.w_index.asUInt === i)) {
      tlb_e(i) := io.w_e
    } elsewhen (io.inv_en) {
      switch(io.inv_op) {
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
          when(!tlb_g(i) && (tlb_asid(i) === io.inv_asid)) {
            tlb_e(i) := False
          }
        }
        is(5) {
          val vpnHit = Mux(tlb_ps(i) === B(12, 6 bits),
                           tlb_vppn(i) === io.inv_vpn,
                           tlb_vppn(i)(18 downto 9) === io.inv_vpn(18 downto 9))
          when(!tlb_g(i) && (tlb_asid(i) === io.inv_asid) && vpnHit) {
            tlb_e(i) := False
          }
        }
        is(6) {
          val vpnHit = Mux(tlb_ps(i) === B(12, 6 bits),
                           tlb_vppn(i) === io.inv_vpn,
                           tlb_vppn(i)(18 downto 9) === io.inv_vpn(18 downto 9))
          when((tlb_g(i) || (tlb_asid(i) === io.inv_asid)) && vpnHit) {
            tlb_e(i) := False
          }
        }
      }
    }
  }
}
