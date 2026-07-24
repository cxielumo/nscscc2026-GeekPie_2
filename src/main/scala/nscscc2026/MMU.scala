package nscscc2026

import spinal.core._
import spinal.lib._

class MMU(tlbnum: Int = 32) extends Component {
  setDefinitionName("mmu")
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
      val inst_tlb_valid = out Bool ()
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
      val tlbfill_index = out Bits (5 bits)
      val tlbehi_out = out Bits (32 bits)
      val tlbelo0_out = out Bits (32 bits)
      val tlbelo1_out = out Bits (32 bits)
      val tlbidx_out = out Bits (32 bits)
      val asid_out = out Bits (10 bits)
    }
  }

  private val tlbIndexWidth = log2Up(tlbnum)

  val instPageSize = Bits(6 bits)
  val instPpn      = Bits(20 bits)
  val dataPageSize = Bits(6 bits)
  val dataPpn      = Bits(20 bits)

  val tlbWriteEnable = Bool()
  val tlbWriteIndex  = Bits(tlbIndexWidth bits)
  val tlbWriteVppn   = Bits(19 bits)
  val tlbWriteGlobal = Bool()
  val tlbWritePs     = Bits(6 bits)
  val tlbWriteEntryEnable = Bool()
  val tlbWriteV0     = Bool()
  val tlbWriteD0     = Bool()
  val tlbWriteMat0   = Bits(2 bits)
  val tlbWritePlv0   = Bits(2 bits)
  val tlbWritePpn0   = Bits(20 bits)
  val tlbWriteV1     = Bool()
  val tlbWriteD1     = Bool()
  val tlbWriteMat1   = Bits(2 bits)
  val tlbWritePlv1   = Bits(2 bits)
  val tlbWritePpn1   = Bits(20 bits)

  val tlbReadIndex = Bits(tlbIndexWidth bits)
  val instPaddrBuffer = Reg(Bits(32 bits))
  val instAddrTransBuffer = Reg(Bool())
  val dataVaddrBuffer = Reg(Bits(32 bits))
  val instPaddr = Bits(32 bits)
  val dataPaddr = Bits(32 bits)
  val pagingMode = Bool()
  val plru = TreePLRU(tlbnum)

  when(io.input.data_fetch) {
    dataVaddrBuffer := io.input.data_vaddr
  }

  tlbWriteEnable := io.input.tlbfill_en || io.input.tlbwr_en
  tlbWriteIndex := (
    Mux(io.input.tlbfill_en, plru.io.output.victim.asBits, B(0, 5 bits)) |
    Mux(io.input.tlbwr_en, io.input.tlbidx_in(4 downto 0), B(0, 5 bits))
  ).resize(tlbIndexWidth)
  tlbWriteVppn        := io.input.tlbehi_in(31 downto 13)
  tlbWriteGlobal      := io.input.tlbelo0_in(6) && io.input.tlbelo1_in(6)
  tlbWritePs          := io.input.tlbidx_in(29 downto 24)
  tlbWriteEntryEnable := Mux(io.input.ecode_in === B(0x3f, 6 bits), True, !io.input.tlbidx_in(31))
  tlbWriteV0          := io.input.tlbelo0_in(0)
  tlbWriteD0          := io.input.tlbelo0_in(1)
  tlbWritePlv0        := io.input.tlbelo0_in(3 downto 2)
  tlbWriteMat0        := io.input.tlbelo0_in(5 downto 4)
  tlbWritePpn0        := io.input.tlbelo0_in(27 downto 8)
  tlbWriteV1          := io.input.tlbelo1_in(0)
  tlbWriteD1          := io.input.tlbelo1_in(1)
  tlbWritePlv1        := io.input.tlbelo1_in(3 downto 2)
  tlbWriteMat1        := io.input.tlbelo1_in(5 downto 4)
  tlbWritePpn1        := io.input.tlbelo1_in(27 downto 8)
  tlbReadIndex        := io.input.tlbidx_in(4 downto 0).resize(tlbIndexWidth)

  val itlbEntry = ITLBENTRY(tlbnum)
  val dtlbEntry = DTLBENTRY(tlbnum)

  itlbEntry.io.input.fetch    := io.input.inst_fetch
  itlbEntry.io.input.vppn     := io.input.inst_vaddr(31 downto 13)
  itlbEntry.io.input.odd_page := io.input.inst_vaddr(12)
  itlbEntry.io.input.asid     := io.input.asid

  dtlbEntry.io.input.fetch    := io.input.data_fetch
  dtlbEntry.io.input.vppn     := io.input.data_vaddr(31 downto 13)
  dtlbEntry.io.input.odd_page := io.input.data_vaddr(12)
  dtlbEntry.io.input.asid     := io.input.asid

  io.output.inst_tlb_valid := itlbEntry.io.output.valid
  io.output.inst_tlb_found := itlbEntry.io.output.found
  instPageSize            := itlbEntry.io.output.ps
  instPpn                 := itlbEntry.io.output.ppn
  io.output.inst_tlb_v     := itlbEntry.io.output.v
  io.output.inst_tlb_d     := itlbEntry.io.output.d
  io.output.inst_tlb_mat   := itlbEntry.io.output.mat
  io.output.inst_tlb_plv   := itlbEntry.io.output.plv

  io.output.data_tlb_found := dtlbEntry.io.output.found
  io.output.data_tlb_index := dtlbEntry.io.output.index
  dataPageSize            := dtlbEntry.io.output.ps
  dataPpn                 := dtlbEntry.io.output.ppn
  io.output.data_tlb_v     := dtlbEntry.io.output.v
  io.output.data_tlb_d     := dtlbEntry.io.output.d
  io.output.data_tlb_mat   := dtlbEntry.io.output.mat
  io.output.data_tlb_plv   := dtlbEntry.io.output.plv
  io.output.tlbfill_index  := plru.io.output.victim.asBits.resize(5)

  plru.io.input.inst_access := instAddrTransBuffer && itlbEntry.io.output.hit
  plru.io.input.inst_index  := itlbEntry.io.output.index.asUInt.resize(tlbIndexWidth)
  plru.io.input.data_access := io.input.data_addr_trans_en && dtlbEntry.io.output.hit
  plru.io.input.data_index  := dtlbEntry.io.output.index.asUInt.resize(tlbIndexWidth)
  plru.io.input.write_access := tlbWriteEnable
  plru.io.input.write_index  := tlbWriteIndex.asUInt

  for (entry <- Seq(itlbEntry, dtlbEntry)) {
    entry.io.input.we       := tlbWriteEnable
    entry.io.input.w_index  := tlbWriteIndex
    entry.io.input.w_vppn   := tlbWriteVppn
    entry.io.input.w_asid   := io.input.asid
    entry.io.input.w_g      := tlbWriteGlobal
    entry.io.input.w_ps     := tlbWritePs
    entry.io.input.w_e      := tlbWriteEntryEnable
    entry.io.input.w_v0     := tlbWriteV0
    entry.io.input.w_d0     := tlbWriteD0
    entry.io.input.w_plv0   := tlbWritePlv0
    entry.io.input.w_mat0   := tlbWriteMat0
    entry.io.input.w_ppn0   := tlbWritePpn0
    entry.io.input.w_v1     := tlbWriteV1
    entry.io.input.w_d1     := tlbWriteD1
    entry.io.input.w_plv1   := tlbWritePlv1
    entry.io.input.w_mat1   := tlbWriteMat1
    entry.io.input.w_ppn1   := tlbWritePpn1
    entry.io.input.r_index  := tlbReadIndex
    entry.io.input.inv_en   := io.input.invtlb_en
    entry.io.input.inv_op   := io.input.invtlb_op
    entry.io.input.inv_asid := io.input.invtlb_asid
    entry.io.input.inv_vpn  := io.input.invtlb_vpn
  }

  io.output.tlbehi_out  := dtlbEntry.io.output.r_vppn ## B(0, 13 bits)
  io.output.tlbelo0_out := B(0, 4 bits) ## dtlbEntry.io.output.r_ppn0 ## B(0, 1 bits) ##
    dtlbEntry.io.output.r_g ## dtlbEntry.io.output.r_mat0 ## dtlbEntry.io.output.r_plv0 ##
    dtlbEntry.io.output.r_d0 ## dtlbEntry.io.output.r_v0
  io.output.tlbelo1_out := B(0, 4 bits) ## dtlbEntry.io.output.r_ppn1 ## B(0, 1 bits) ##
    dtlbEntry.io.output.r_g ## dtlbEntry.io.output.r_mat1 ## dtlbEntry.io.output.r_plv1 ##
    dtlbEntry.io.output.r_d1 ## dtlbEntry.io.output.r_v1
  io.output.tlbidx_out := (!dtlbEntry.io.output.r_e) ## B(0, 1 bits) ##
    dtlbEntry.io.output.r_ps ## B(0, 24 bits)
  io.output.asid_out := dtlbEntry.io.output.r_asid

  pagingMode := !io.input.csr_da && io.input.csr_pg

  val incomingInstPaddr = Mux(
    pagingMode && io.input.inst_dmw0_en,
    io.input.csr_dmw0(27 downto 25) ## io.input.inst_vaddr(28 downto 0),
    Mux(
      pagingMode && io.input.inst_dmw1_en,
      io.input.csr_dmw1(27 downto 25) ## io.input.inst_vaddr(28 downto 0),
      io.input.inst_vaddr
    )
  )

  when(io.input.inst_fetch) {
    instPaddrBuffer := incomingInstPaddr
    instAddrTransBuffer := io.input.inst_addr_trans_en
  }

  instPaddr := instPaddrBuffer

  io.output.inst_offset := io.input.inst_vaddr(3 downto 0)
  io.output.inst_index := io.input.inst_vaddr(
    CacheConfig.OffsetWidth + CacheConfig.IndexWidth - 1 downto CacheConfig.OffsetWidth
  )
  io.output.inst_tag := Mux(
    instAddrTransBuffer,
    Mux(
      instPageSize === B(12, 6 bits),
      instPpn ## instPaddr(11 downto CacheConfig.TagLsb),
      instPpn(19 downto 10) ## instPaddr(21 downto CacheConfig.TagLsb)
    ),
    instPaddr(31 downto CacheConfig.TagLsb)
  )

  dataPaddr := Mux(
    pagingMode && io.input.data_dmw0_en && !io.input.cacop_op_mode_di,
    io.input.csr_dmw0(27 downto 25) ## dataVaddrBuffer(28 downto 0),
    Mux(
      pagingMode && io.input.data_dmw1_en && !io.input.cacop_op_mode_di,
      io.input.csr_dmw1(27 downto 25) ## dataVaddrBuffer(28 downto 0),
      dataVaddrBuffer
    )
  )

  io.output.data_offset := io.input.data_vaddr(3 downto 0)
  io.output.data_index := io.input.data_vaddr(
    CacheConfig.OffsetWidth + CacheConfig.IndexWidth - 1 downto CacheConfig.OffsetWidth
  )
  io.output.data_tag := Mux(
    io.input.data_addr_trans_en,
    Mux(
      dataPageSize === B(12, 6 bits),
      dataPpn ## dataPaddr(11 downto CacheConfig.TagLsb),
      dataPpn(19 downto 10) ## dataPaddr(21 downto CacheConfig.TagLsb)
    ),
    dataPaddr(31 downto CacheConfig.TagLsb)
  )
}
