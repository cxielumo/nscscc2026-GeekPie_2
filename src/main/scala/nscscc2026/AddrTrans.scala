package nscscc2026

import spinal.core._
import spinal.lib._


case class AddrTrans(tlbnum: Int = 32) extends Component {
  setDefinitionName("addr_trans")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val asid = in Bits (10 bits)
      val inst_addr_trans_en = in Bool ()
      val data_addr_trans_en = in Bool ()
      val inst_fetch = in Bool ()
      val inst_vaddr = in Bits (32 bits)
      val inst_dmw0_en = in Bool ()
      val inst_dmw1_en = in Bool ()
      val data_fetch = in Bool ()
      val data_vaddr = in Bits (32 bits)
      val data_dmw0_en = in Bool ()
      val data_dmw1_en = in Bool ()
      val cacop_op_mode_di = in Bool ()
      val tlbfill_en = in Bool ()
      val tlbwr_en = in Bool ()
      val rand_index = in Bits (5 bits)
      val tlbehi_in = in Bits (32 bits)
      val tlbelo0_in = in Bits (32 bits)
      val tlbelo1_in = in Bits (32 bits)
      val tlbidx_in = in Bits (32 bits)
      val ecode_in = in Bits (6 bits)
      val invtlb_en = in Bool ()
      val invtlb_asid = in Bits (10 bits)
      val invtlb_vpn = in Bits (19 bits)
      val invtlb_op = in Bits (5 bits)
      val csr_dmw0 = in Bits (32 bits)
      val csr_dmw1 = in Bits (32 bits)
      val csr_da = in Bool ()
      val csr_pg = in Bool ()
    }

    val output = new Bundle {
      val inst_index = out Bits (CacheConfig.IndexWidth bits)
      val inst_tag = out Bits (CacheConfig.TagWidth bits)
      val inst_offset = out Bits (4 bits)
      val inst_tlb_found = out Bool ()
      val inst_tlb_v = out Bool ()
      val inst_tlb_d = out Bool ()
      val inst_tlb_mat = out Bits (2 bits)
      val inst_tlb_plv = out Bits (2 bits)
      val data_index = out Bits (CacheConfig.IndexWidth bits)
      val data_tag = out Bits (CacheConfig.TagWidth bits)
      val data_offset = out Bits (4 bits)
      val data_tlb_found = out Bool ()
      val data_tlb_index = out Bits (5 bits)
      val data_tlb_v = out Bool ()
      val data_tlb_d = out Bool ()
      val data_tlb_mat = out Bits (2 bits)
      val data_tlb_plv = out Bits (2 bits)
      val tlbehi_out = out Bits (32 bits)
      val tlbelo0_out = out Bits (32 bits)
      val tlbelo1_out = out Bits (32 bits)
      val tlbidx_out = out Bits (32 bits)
      val asid_out = out Bits (10 bits)
    }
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

  when(io.input.inst_fetch) {
    inst_vaddr_buffer := io.input.inst_vaddr
  }
  when(io.input.data_fetch) {
    data_vaddr_buffer := io.input.data_vaddr
  }

  // trans search port sig
  s0_vppn     := io.input.inst_vaddr(31 downto 13)
  s0_odd_page := io.input.inst_vaddr(12)

  s1_vppn     := io.input.data_vaddr(31 downto 13)
  s1_odd_page := io.input.data_vaddr(12)

  // trans write port sig
  we      := io.input.tlbfill_en || io.input.tlbwr_en
  w_index := (Mux(io.input.tlbfill_en, io.input.rand_index, B(0, 5 bits)) |
              Mux(io.input.tlbwr_en, io.input.tlbidx_in(4 downto 0), B(0, 5 bits)))
  w_vppn  := io.input.tlbehi_in(31 downto 13)               // `VPPN
  w_g     := io.input.tlbelo0_in(6) && io.input.tlbelo1_in(6)     // `TLB_G
  w_ps    := io.input.tlbidx_in(29 downto 24)               // `PS
  w_e     := Mux(io.input.ecode_in === B(0x3f, 6 bits), True, !io.input.tlbidx_in(31)) // `NE
  w_v0    := io.input.tlbelo0_in(0)                          // `TLB_V
  w_d0    := io.input.tlbelo0_in(1)                          // `TLB_D
  w_plv0  := io.input.tlbelo0_in(3 downto 2)                 // `TLB_PLV
  w_mat0  := io.input.tlbelo0_in(5 downto 4)                 // `TLB_MAT
  w_ppn0  := io.input.tlbelo0_in(27 downto 8)               // `TLB_PPN_EN
  w_v1    := io.input.tlbelo1_in(0)
  w_d1    := io.input.tlbelo1_in(1)
  w_plv1  := io.input.tlbelo1_in(3 downto 2)
  w_mat1  := io.input.tlbelo1_in(5 downto 4)
  w_ppn1  := io.input.tlbelo1_in(27 downto 8)

  // trans read port sig
  r_index         := io.input.tlbidx_in(4 downto 0)          // `INDEX
  io.output.tlbehi_out   := r_vppn ## B(0, 13 bits)
  io.output.tlbelo0_out  := B(0, 4 bits) ## r_ppn0 ## B(0, 1 bits) ## r_g ## r_mat0 ## r_plv0 ## r_d0 ## r_v0
  io.output.tlbelo1_out  := B(0, 4 bits) ## r_ppn1 ## B(0, 1 bits) ## r_g ## r_mat1 ## r_plv1 ## r_d1 ## r_v1
  io.output.tlbidx_out   := (!r_e) ## B(0, 1 bits) ## r_ps ## B(0, 24 bits) // note do not write index
  io.output.asid_out     := r_asid

  val child = TlbEntry(tlbnum)
  // search port 0
  child.io.input.s0_fetch    := io.input.inst_fetch
  child.io.input.s0_vppn     := s0_vppn
  child.io.input.s0_odd_page := s0_odd_page
  child.io.input.s0_asid     := io.input.asid
  io.output.inst_tlb_found    := child.io.output.s0_found
  // s0_index unconnected in Verilog
  s0_ps                := child.io.output.s0_ps
  s0_ppn               := child.io.output.s0_ppn
  io.output.inst_tlb_v        := child.io.output.s0_v
  io.output.inst_tlb_d        := child.io.output.s0_d
  io.output.inst_tlb_mat      := child.io.output.s0_mat
  io.output.inst_tlb_plv      := child.io.output.s0_plv
  // search port 1
  child.io.input.s1_fetch    := io.input.data_fetch
  child.io.input.s1_vppn     := s1_vppn
  child.io.input.s1_odd_page := s1_odd_page
  child.io.input.s1_asid     := io.input.asid
  io.output.data_tlb_found    := child.io.output.s1_found
  io.output.data_tlb_index    := child.io.output.s1_index
  s1_ps                := child.io.output.s1_ps
  s1_ppn               := child.io.output.s1_ppn
  io.output.data_tlb_v        := child.io.output.s1_v
  io.output.data_tlb_d        := child.io.output.s1_d
  io.output.data_tlb_mat      := child.io.output.s1_mat
  io.output.data_tlb_plv      := child.io.output.s1_plv
  // write port
  child.io.input.we          := we
  child.io.input.w_index     := w_index
  child.io.input.w_vppn      := w_vppn
  child.io.input.w_asid      := io.input.asid
  child.io.input.w_g         := w_g
  child.io.input.w_ps        := w_ps
  child.io.input.w_e         := w_e
  child.io.input.w_v0        := w_v0
  child.io.input.w_d0        := w_d0
  child.io.input.w_plv0      := w_plv0
  child.io.input.w_mat0      := w_mat0
  child.io.input.w_ppn0      := w_ppn0
  child.io.input.w_v1        := w_v1
  child.io.input.w_d1        := w_d1
  child.io.input.w_plv1      := w_plv1
  child.io.input.w_mat1      := w_mat1
  child.io.input.w_ppn1      := w_ppn1
  // read port
  child.io.input.r_index     := r_index
  r_vppn := child.io.output.r_vppn
  r_asid := child.io.output.r_asid
  r_g    := child.io.output.r_g
  r_ps   := child.io.output.r_ps
  r_e    := child.io.output.r_e
  r_v0   := child.io.output.r_v0
  r_d0   := child.io.output.r_d0
  r_mat0 := child.io.output.r_mat0
  r_plv0 := child.io.output.r_plv0
  r_ppn0 := child.io.output.r_ppn0
  r_v1   := child.io.output.r_v1
  r_d1   := child.io.output.r_d1
  r_mat1 := child.io.output.r_mat1
  r_plv1 := child.io.output.r_plv1
  r_ppn1 := child.io.output.r_ppn1
  // invalid port
  child.io.input.inv_en   := io.input.invtlb_en
  child.io.input.inv_op   := io.input.invtlb_op
  child.io.input.inv_asid := io.input.invtlb_asid
  child.io.input.inv_vpn  := io.input.invtlb_vpn

  pg_mode := !io.input.csr_da && io.input.csr_pg
  da_mode := io.input.csr_da && !io.input.csr_pg

  inst_paddr := Mux(pg_mode && io.input.inst_dmw0_en, io.input.csr_dmw0(27 downto 25) ## inst_vaddr_buffer(28 downto 0),
                Mux(pg_mode && io.input.inst_dmw1_en, io.input.csr_dmw1(27 downto 25) ## inst_vaddr_buffer(28 downto 0),
                    inst_vaddr_buffer))

  io.output.inst_offset := io.input.inst_vaddr(3 downto 0)
  io.output.inst_index  := io.input.inst_vaddr(CacheConfig.OffsetWidth + CacheConfig.IndexWidth - 1 downto CacheConfig.OffsetWidth)
  io.output.inst_tag    := Mux(io.input.inst_addr_trans_en,
                        Mux(s0_ps === B(12, 6 bits),
                          s0_ppn ## inst_paddr(11 downto CacheConfig.TagLsb),
                          s0_ppn(19 downto 10) ## inst_paddr(21 downto CacheConfig.TagLsb)),
                        inst_paddr(31 downto CacheConfig.TagLsb))

  data_paddr := Mux(pg_mode && io.input.data_dmw0_en && !io.input.cacop_op_mode_di,
                    io.input.csr_dmw0(27 downto 25) ## data_vaddr_buffer(28 downto 0),
                Mux(pg_mode && io.input.data_dmw1_en && !io.input.cacop_op_mode_di,
                    io.input.csr_dmw1(27 downto 25) ## data_vaddr_buffer(28 downto 0),
                    data_vaddr_buffer))

  io.output.data_offset := io.input.data_vaddr(3 downto 0)
  io.output.data_index  := io.input.data_vaddr(CacheConfig.OffsetWidth + CacheConfig.IndexWidth - 1 downto CacheConfig.OffsetWidth)
  io.output.data_tag    := Mux(io.input.data_addr_trans_en,
                        Mux(s1_ps === B(12, 6 bits),
                          s1_ppn ## data_paddr(11 downto CacheConfig.TagLsb),
                          s1_ppn(19 downto 10) ## data_paddr(21 downto CacheConfig.TagLsb)),
                        data_paddr(31 downto CacheConfig.TagLsb))
}

