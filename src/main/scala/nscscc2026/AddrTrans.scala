package nscscc2026

import spinal.core._
import spinal.lib._

/** 1:1 translation of addr_trans.v (openLA500 LoongArch32R MMU top).
  * DA mode, DMW0/DMW1 direct-map windows, PG mapped mode via TLB.
  * Instantiates TlbEntry and wires the dual search / write / read / invalidate
  * ports. csr.h bit-field macros are inlined as fixed slices.
  */
case class AddrTrans(tlbnum: Int = 32) extends Component {
  setDefinitionName("addr_trans")
  noIoPrefix()

  val io = new Bundle {
    val asid               = in  Bits (10 bits)
    // trans mode
    val inst_addr_trans_en = in  Bool ()
    val data_addr_trans_en = in  Bool ()
    // inst addr trans
    val inst_fetch         = in  Bool ()
    val inst_vaddr         = in  Bits (32 bits)
    val inst_dmw0_en       = in  Bool ()
    val inst_dmw1_en       = in  Bool ()
    val inst_index         = out Bits (8 bits)
    val inst_tag           = out Bits (20 bits)
    val inst_offset        = out Bits (4 bits)
    val inst_tlb_found     = out Bool ()
    val inst_tlb_v         = out Bool ()
    val inst_tlb_d         = out Bool ()
    val inst_tlb_mat       = out Bits (2 bits)
    val inst_tlb_plv       = out Bits (2 bits)
    // data addr trans
    val data_fetch         = in  Bool ()
    val data_vaddr         = in  Bits (32 bits)
    val data_dmw0_en       = in  Bool ()
    val data_dmw1_en       = in  Bool ()
    val cacop_op_mode_di   = in  Bool ()
    val data_index         = out Bits (8 bits)
    val data_tag           = out Bits (20 bits)
    val data_offset        = out Bits (4 bits)
    val data_tlb_found     = out Bool ()
    val data_tlb_index     = out Bits (5 bits)
    val data_tlb_v         = out Bool ()
    val data_tlb_d         = out Bool ()
    val data_tlb_mat       = out Bits (2 bits)
    val data_tlb_plv       = out Bits (2 bits)
    // tlbwi tlbwr tlb write
    val tlbfill_en         = in  Bool ()
    val tlbwr_en           = in  Bool ()
    val rand_index         = in  Bits (5 bits)
    val tlbehi_in          = in  Bits (32 bits)
    val tlbelo0_in         = in  Bits (32 bits)
    val tlbelo1_in         = in  Bits (32 bits)
    val tlbidx_in          = in  Bits (32 bits)
    val ecode_in           = in  Bits (6 bits)
    // tlbr tlb read
    val tlbehi_out         = out Bits (32 bits)
    val tlbelo0_out        = out Bits (32 bits)
    val tlbelo1_out        = out Bits (32 bits)
    val tlbidx_out         = out Bits (32 bits)
    val asid_out           = out Bits (10 bits)
    // invtlb
    val invtlb_en          = in  Bool ()
    val invtlb_asid        = in  Bits (10 bits)
    val invtlb_vpn         = in  Bits (19 bits)
    val invtlb_op          = in  Bits (5 bits)
    // from csr
    val csr_dmw0           = in  Bits (32 bits)
    val csr_dmw1           = in  Bits (32 bits)
    val csr_da             = in  Bool ()
    val csr_pg             = in  Bool ()
  }

  // internal wires
  val s0_vppn     = Bits(19 bits)
  val s0_odd_page = Bool()
  val s0_ps       = Bits(6 bits)
  val s0_ppn      = Bits(20 bits)

  val s1_vppn     = Bits(19 bits)
  val s1_odd_page = Bool()
  val s1_ps       = Bits(6 bits)
  val s1_ppn      = Bits(20 bits)

  val we      = Bool()
  val w_index = Bits(5 bits)
  val w_vppn  = Bits(19 bits)
  val w_g     = Bool()
  val w_ps    = Bits(6 bits)
  val w_e     = Bool()
  val w_v0    = Bool()
  val w_d0    = Bool()
  val w_mat0  = Bits(2 bits)
  val w_plv0  = Bits(2 bits)
  val w_ppn0  = Bits(20 bits)
  val w_v1    = Bool()
  val w_d1    = Bool()
  val w_mat1  = Bits(2 bits)
  val w_plv1  = Bits(2 bits)
  val w_ppn1  = Bits(20 bits)

  val r_index = Bits(5 bits)
  val r_vppn  = Bits(19 bits)
  val r_asid  = Bits(10 bits)
  val r_g     = Bool()
  val r_ps    = Bits(6 bits)
  val r_e     = Bool()
  val r_v0    = Bool()
  val r_d0    = Bool()
  val r_mat0  = Bits(2 bits)
  val r_plv0  = Bits(2 bits)
  val r_ppn0  = Bits(20 bits)
  val r_v1    = Bool()
  val r_d1    = Bool()
  val r_mat1  = Bits(2 bits)
  val r_plv1  = Bits(2 bits)
  val r_ppn1  = Bits(20 bits)

  val inst_vaddr_buffer = Reg(Bits(32 bits))
  val data_vaddr_buffer = Reg(Bits(32 bits))
  val inst_paddr = Bits(32 bits)
  val data_paddr = Bits(32 bits)

  val pg_mode = Bool()
  val da_mode = Bool()

  when(io.inst_fetch) {
    inst_vaddr_buffer := io.inst_vaddr
  }
  when(io.data_fetch) {
    data_vaddr_buffer := io.data_vaddr
  }

  // trans search port sig
  s0_vppn     := io.inst_vaddr(31 downto 13)
  s0_odd_page := io.inst_vaddr(12)

  s1_vppn     := io.data_vaddr(31 downto 13)
  s1_odd_page := io.data_vaddr(12)

  // trans write port sig
  we      := io.tlbfill_en || io.tlbwr_en
  w_index := (Mux(io.tlbfill_en, io.rand_index, B(0, 5 bits)) |
              Mux(io.tlbwr_en, io.tlbidx_in(4 downto 0), B(0, 5 bits)))
  w_vppn  := io.tlbehi_in(31 downto 13)               // `VPPN
  w_g     := io.tlbelo0_in(6) && io.tlbelo1_in(6)     // `TLB_G
  w_ps    := io.tlbidx_in(29 downto 24)               // `PS
  w_e     := Mux(io.ecode_in === B(0x3f, 6 bits), True, !io.tlbidx_in(31)) // `NE
  w_v0    := io.tlbelo0_in(0)                          // `TLB_V
  w_d0    := io.tlbelo0_in(1)                          // `TLB_D
  w_plv0  := io.tlbelo0_in(3 downto 2)                 // `TLB_PLV
  w_mat0  := io.tlbelo0_in(5 downto 4)                 // `TLB_MAT
  w_ppn0  := io.tlbelo0_in(27 downto 8)               // `TLB_PPN_EN
  w_v1    := io.tlbelo1_in(0)
  w_d1    := io.tlbelo1_in(1)
  w_plv1  := io.tlbelo1_in(3 downto 2)
  w_mat1  := io.tlbelo1_in(5 downto 4)
  w_ppn1  := io.tlbelo1_in(27 downto 8)

  // trans read port sig
  r_index         := io.tlbidx_in(4 downto 0)          // `INDEX
  io.tlbehi_out   := r_vppn ## B(0, 13 bits)
  io.tlbelo0_out  := B(0, 4 bits) ## r_ppn0 ## B(0, 1 bits) ## r_g ## r_mat0 ## r_plv0 ## r_d0 ## r_v0
  io.tlbelo1_out  := B(0, 4 bits) ## r_ppn1 ## B(0, 1 bits) ## r_g ## r_mat1 ## r_plv1 ## r_d1 ## r_v1
  io.tlbidx_out   := (!r_e) ## B(0, 1 bits) ## r_ps ## B(0, 24 bits) // note do not write index
  io.asid_out     := r_asid

  val child = TlbEntry(tlbnum)
  // search port 0
  child.io.s0_fetch    := io.inst_fetch
  child.io.s0_vppn     := s0_vppn
  child.io.s0_odd_page := s0_odd_page
  child.io.s0_asid     := io.asid
  io.inst_tlb_found    := child.io.s0_found
  // s0_index unconnected in Verilog
  s0_ps                := child.io.s0_ps
  s0_ppn               := child.io.s0_ppn
  io.inst_tlb_v        := child.io.s0_v
  io.inst_tlb_d        := child.io.s0_d
  io.inst_tlb_mat      := child.io.s0_mat
  io.inst_tlb_plv      := child.io.s0_plv
  // search port 1
  child.io.s1_fetch    := io.data_fetch
  child.io.s1_vppn     := s1_vppn
  child.io.s1_odd_page := s1_odd_page
  child.io.s1_asid     := io.asid
  io.data_tlb_found    := child.io.s1_found
  io.data_tlb_index    := child.io.s1_index
  s1_ps                := child.io.s1_ps
  s1_ppn               := child.io.s1_ppn
  io.data_tlb_v        := child.io.s1_v
  io.data_tlb_d        := child.io.s1_d
  io.data_tlb_mat      := child.io.s1_mat
  io.data_tlb_plv      := child.io.s1_plv
  // write port
  child.io.we          := we
  child.io.w_index     := w_index
  child.io.w_vppn      := w_vppn
  child.io.w_asid      := io.asid
  child.io.w_g         := w_g
  child.io.w_ps        := w_ps
  child.io.w_e         := w_e
  child.io.w_v0        := w_v0
  child.io.w_d0        := w_d0
  child.io.w_plv0      := w_plv0
  child.io.w_mat0      := w_mat0
  child.io.w_ppn0      := w_ppn0
  child.io.w_v1        := w_v1
  child.io.w_d1        := w_d1
  child.io.w_plv1      := w_plv1
  child.io.w_mat1      := w_mat1
  child.io.w_ppn1      := w_ppn1
  // read port
  child.io.r_index     := r_index
  r_vppn := child.io.r_vppn
  r_asid := child.io.r_asid
  r_g    := child.io.r_g
  r_ps   := child.io.r_ps
  r_e    := child.io.r_e
  r_v0   := child.io.r_v0
  r_d0   := child.io.r_d0
  r_mat0 := child.io.r_mat0
  r_plv0 := child.io.r_plv0
  r_ppn0 := child.io.r_ppn0
  r_v1   := child.io.r_v1
  r_d1   := child.io.r_d1
  r_mat1 := child.io.r_mat1
  r_plv1 := child.io.r_plv1
  r_ppn1 := child.io.r_ppn1
  // invalid port
  child.io.inv_en   := io.invtlb_en
  child.io.inv_op   := io.invtlb_op
  child.io.inv_asid := io.invtlb_asid
  child.io.inv_vpn  := io.invtlb_vpn

  pg_mode := !io.csr_da && io.csr_pg
  da_mode := io.csr_da && !io.csr_pg

  inst_paddr := Mux(pg_mode && io.inst_dmw0_en, io.csr_dmw0(27 downto 25) ## inst_vaddr_buffer(28 downto 0),
                Mux(pg_mode && io.inst_dmw1_en, io.csr_dmw1(27 downto 25) ## inst_vaddr_buffer(28 downto 0),
                    inst_vaddr_buffer))

  io.inst_offset := io.inst_vaddr(3 downto 0)
  io.inst_index  := io.inst_vaddr(11 downto 4)
  io.inst_tag    := Mux(io.inst_addr_trans_en,
                        Mux(s0_ps === B(12, 6 bits), s0_ppn, s0_ppn(19 downto 10) ## inst_paddr(21 downto 12)),
                        inst_paddr(31 downto 12))

  data_paddr := Mux(pg_mode && io.data_dmw0_en && !io.cacop_op_mode_di,
                    io.csr_dmw0(27 downto 25) ## data_vaddr_buffer(28 downto 0),
                Mux(pg_mode && io.data_dmw1_en && !io.cacop_op_mode_di,
                    io.csr_dmw1(27 downto 25) ## data_vaddr_buffer(28 downto 0),
                    data_vaddr_buffer))

  io.data_offset := io.data_vaddr(3 downto 0)
  io.data_index  := io.data_vaddr(11 downto 4)
  io.data_tag    := Mux(io.data_addr_trans_en,
                        Mux(s1_ps === B(12, 6 bits), s1_ppn, s1_ppn(19 downto 10) ## data_paddr(21 downto 12)),
                        data_paddr(31 downto 12))
}
