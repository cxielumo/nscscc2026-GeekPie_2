package nscscc2026

import spinal.core._
import spinal.lib._

/** LA32R control/status registers, 1:1 port of chiplab/IP/myCPU/csr.v (openLA500).
  *
  * Implicit clock domain is synchronous active-high reset (matches
  * `always @(posedge clk) if (reset) ...`). Bit-field ranges are inlined from
  * csr.h (field name noted in comments). DIFFTEST_EN ports/logic are omitted.
  */
case class Csr(tlbnum: Int = 32) extends Component {
  setDefinitionName("csr")
  noIoPrefix()

  val io = new Bundle {
    // from/to id
    val rd_addr        = in  Bits (14 bits)
    val rd_data        = out Bits (32 bits)
    // timer 64
    val timer_64_out   = out Bits (64 bits)
    val tid_out        = out Bits (32 bits)
    // from wb
    val csr_wr_en      = in  Bool ()
    val wr_addr        = in  Bits (14 bits)
    val wr_data        = in  Bits (32 bits)
    // interrupt
    val interrupt      = in  Bits (8 bits)
    val has_int        = out Bool ()
    // from wb
    val excp_flush     = in  Bool ()
    val ertn_flush     = in  Bool ()
    val era_in         = in  Bits (32 bits)
    val esubcode_in    = in  Bits (9 bits)
    val ecode_in       = in  Bits (6 bits)
    val va_error_in    = in  Bool ()
    val bad_va_in      = in  Bits (32 bits)
    val tlbsrch_en     = in  Bool ()
    val tlbsrch_found  = in  Bool ()
    val tlbsrch_index  = in  Bits (5 bits)
    val excp_tlbrefill = in  Bool ()
    val excp_tlb       = in  Bool ()
    val excp_tlb_vppn  = in  Bits (19 bits)
    // from wb llbit
    val llbit_in       = in  Bool ()
    val llbit_set_in   = in  Bool ()
    val lladdr_in      = in  Bits (28 bits)
    val lladdr_set_in  = in  Bool ()
    // to exe
    val llbit_out      = out Bool ()
    val vppn_out       = out Bits (19 bits)
    // to mem
    val lladdr_out     = out Bits (28 bits)
    // to if
    val eentry_out     = out Bits (32 bits)
    val era_out        = out Bits (32 bits)
    val tlbrentry_out  = out Bits (32 bits)
    val disable_cache_out = out Bool ()
    // to addr trans
    val asid_out       = out Bits (10 bits)
    val rand_index     = out Bits (5 bits)
    val tlbehi_out     = out Bits (32 bits)
    val tlbelo0_out    = out Bits (32 bits)
    val tlbelo1_out    = out Bits (32 bits)
    val tlbidx_out     = out Bits (32 bits)
    val pg_out         = out Bool ()
    val da_out         = out Bool ()
    val dmw0_out       = out Bits (32 bits)
    val dmw1_out       = out Bits (32 bits)
    val datf_out       = out Bits (2 bits)
    val datm_out       = out Bits (2 bits)
    val ecode_out      = out Bits (6 bits)
    // from addr trans
    val tlbrd_en       = in  Bool ()
    val tlbehi_in      = in  Bits (32 bits)
    val tlbelo0_in     = in  Bits (32 bits)
    val tlbelo1_in     = in  Bits (32 bits)
    val tlbidx_in      = in  Bits (32 bits)
    val asid_in        = in  Bits (10 bits)
    // general use
    val plv_out        = out Bits (2 bits)
    // csr regs for difftest
    val csr_crmd_diff      = out Bits (32 bits)
    val csr_prmd_diff      = out Bits (32 bits)
    val csr_ectl_diff      = out Bits (32 bits)
    val csr_estat_diff     = out Bits (32 bits)
    val csr_era_diff       = out Bits (32 bits)
    val csr_badv_diff      = out Bits (32 bits)
    val csr_eentry_diff    = out Bits (32 bits)
    val csr_tlbidx_diff    = out Bits (32 bits)
    val csr_tlbehi_diff    = out Bits (32 bits)
    val csr_tlbelo0_diff   = out Bits (32 bits)
    val csr_tlbelo1_diff   = out Bits (32 bits)
    val csr_asid_diff      = out Bits (32 bits)
    val csr_save0_diff     = out Bits (32 bits)
    val csr_save1_diff     = out Bits (32 bits)
    val csr_save2_diff     = out Bits (32 bits)
    val csr_save3_diff     = out Bits (32 bits)
    val csr_tid_diff       = out Bits (32 bits)
    val csr_tcfg_diff      = out Bits (32 bits)
    val csr_tval_diff      = out Bits (32 bits)
    val csr_ticlr_diff     = out Bits (32 bits)
    val csr_llbctl_diff    = out Bits (32 bits)
    val csr_tlbrentry_diff = out Bits (32 bits)
    val csr_dmw0_diff      = out Bits (32 bits)
    val csr_dmw1_diff      = out Bits (32 bits)
    val csr_pgdl_diff      = out Bits (32 bits)
    val csr_pgdh_diff      = out Bits (32 bits)
  }

  // localparam addresses (14-bit)
  val CRMD          = B(0x0,   14 bits)
  val PRMD          = B(0x1,   14 bits)
  val ECTL          = B(0x4,   14 bits)
  val ESTAT         = B(0x5,   14 bits)
  val ERA           = B(0x6,   14 bits)
  val BADV          = B(0x7,   14 bits)
  val EENTRY        = B(0xc,   14 bits)
  val TLBIDX        = B(0x10,  14 bits)
  val TLBEHI        = B(0x11,  14 bits)
  val TLBELO0       = B(0x12,  14 bits)
  val TLBELO1       = B(0x13,  14 bits)
  val ASID          = B(0x18,  14 bits)
  val PGDL          = B(0x19,  14 bits)
  val PGDH          = B(0x1a,  14 bits)
  val PGD           = B(0x1b,  14 bits)
  val CPUID         = B(0x20,  14 bits)
  val SAVE0         = B(0x30,  14 bits)
  val SAVE1         = B(0x31,  14 bits)
  val SAVE2         = B(0x32,  14 bits)
  val SAVE3         = B(0x33,  14 bits)
  val TID           = B(0x40,  14 bits)
  val TCFG          = B(0x41,  14 bits)
  val TVAL          = B(0x42,  14 bits)
  val CNTC          = B(0x43,  14 bits)
  val TICLR         = B(0x44,  14 bits)
  val LLBCTL        = B(0x60,  14 bits)
  val TLBRENTRY     = B(0x88,  14 bits)
  val DMW0          = B(0x180, 14 bits)
  val DMW1          = B(0x181, 14 bits)
  val BRK           = B(0x100, 14 bits)
  val DISABLE_CACHE = B(0x101, 14 bits)
  val CPUCFG_1      = B(0xb1,  14 bits)
  val CPUCFG_2      = B(0xb2,  14 bits)
  val CPUCFG_10     = B(0xc0,  14 bits)
  val CPUCFG_11     = B(0xc1,  14 bits)
  val CPUCFG_12     = B(0xc2,  14 bits)
  val CPUCFG_13     = B(0xc3,  14 bits)

  // ---- registers ----
  // crmd reset: PLV=0,IE=0,DA=1,PG=0,DATF=0,DATM=0,[31:9]=0 -> 0x8 (DA=bit3)
  val csr_crmd    = Reg(Bits(32 bits)) init (B(0x8, 32 bits))
  val csr_prmd    = Reg(Bits(32 bits)) init (0) // Verilog resets only [31:3]; [2:0] init to 0 (see notes)
  val csr_ectl    = Reg(Bits(32 bits)) init (0)
  val csr_estat   = Reg(Bits(32 bits)) init (0) // Verilog resets a subset of bits; others init to 0
  val csr_era     = Reg(Bits(32 bits))          // no reset branch
  val csr_badv    = Reg(Bits(32 bits))          // no reset branch
  val csr_eentry  = Reg(Bits(32 bits)) init (0)
  val csr_tlbidx  = Reg(Bits(32 bits)) init (0)
  val csr_tlbehi  = Reg(Bits(32 bits)) init (0)
  val csr_tlbelo0 = Reg(Bits(32 bits)) init (0)
  val csr_tlbelo1 = Reg(Bits(32 bits)) init (0)
  val csr_asid    = Reg(Bits(32 bits)) init (B(0x280 << 10, 32 bits)) // [31:10]=22'h280 (ASIDBITS=10)
  val csr_cpuid   = Reg(Bits(32 bits)) init (0)
  val csr_save0   = Reg(Bits(32 bits))          // no reset branch
  val csr_save1   = Reg(Bits(32 bits))          // no reset branch
  val csr_save2   = Reg(Bits(32 bits))          // no reset branch
  val csr_save3   = Reg(Bits(32 bits))          // no reset branch
  val csr_tid     = Reg(Bits(32 bits)) init (0)
  val csr_tcfg    = Reg(Bits(32 bits)) init (0) // Verilog resets only EN bit; others init 0
  val csr_tval    = Reg(Bits(32 bits))          // no reset branch
  val csr_cntc    = Reg(Bits(32 bits)) init (0)
  val csr_ticlr   = Reg(Bits(32 bits)) init (0)
  val csr_llbctl  = Reg(Bits(32 bits)) init (0)
  val csr_tlbrentry = Reg(Bits(32 bits)) init (0)
  val csr_dmw0    = Reg(Bits(32 bits)) init (0)
  val csr_dmw1    = Reg(Bits(32 bits)) init (0)
  val csr_pgdl    = Reg(Bits(32 bits))          // no reset branch
  val csr_pgdh    = Reg(Bits(32 bits))          // no reset branch
  val csr_brk     = Reg(Bits(32 bits)) init (0)
  val csr_disable_cache = Reg(Bits(32 bits)) init (0)
  val csr_cpucfg1  = Reg(Bits(32 bits)) init (B(0x1f1f4,    32 bits))
  val csr_cpucfg2  = Reg(Bits(32 bits)) init (B(0x0,        32 bits))
  val csr_cpucfg10 = Reg(Bits(32 bits)) init (B(0x5,        32 bits))
  val csr_cpucfg11 = Reg(Bits(32 bits)) init (B(0x04080001, 32 bits))
  val csr_cpucfg12 = Reg(Bits(32 bits)) init (B(0x04080001, 32 bits))
  val csr_cpucfg13 = Reg(Bits(32 bits)) init (B(0x0,        32 bits))

  // Reset-only constant CSRs; keep them as registers to match the original reset model.
  csr_cpuid.allowUnsetRegToAvoidLatch
  csr_ticlr.allowUnsetRegToAvoidLatch
  csr_cpucfg1.allowUnsetRegToAvoidLatch
  csr_cpucfg2.allowUnsetRegToAvoidLatch
  csr_cpucfg10.allowUnsetRegToAvoidLatch
  csr_cpucfg11.allowUnsetRegToAvoidLatch
  csr_cpucfg12.allowUnsetRegToAvoidLatch
  csr_cpucfg13.allowUnsetRegToAvoidLatch

  val timer_en = Reg(Bool()) init (False)
  val timer_64 = Reg(Bits(64 bits)) init (0)

  val llbit  = Reg(Bool()) init (False)
  val lladdr = Reg(Bits(28 bits)) init (0)

  // ---- combinational helpers ----
  val crmd_wen          = io.csr_wr_en & (io.wr_addr === CRMD)
  val prmd_wen          = io.csr_wr_en & (io.wr_addr === PRMD)
  val ectl_wen          = io.csr_wr_en & (io.wr_addr === ECTL)
  val estat_wen         = io.csr_wr_en & (io.wr_addr === ESTAT)
  val era_wen           = io.csr_wr_en & (io.wr_addr === ERA)
  val badv_wen          = io.csr_wr_en & (io.wr_addr === BADV)
  val eentry_wen        = io.csr_wr_en & (io.wr_addr === EENTRY)
  val tlbidx_wen        = io.csr_wr_en & (io.wr_addr === TLBIDX)
  val tlbehi_wen        = io.csr_wr_en & (io.wr_addr === TLBEHI)
  val tlbelo0_wen       = io.csr_wr_en & (io.wr_addr === TLBELO0)
  val tlbelo1_wen       = io.csr_wr_en & (io.wr_addr === TLBELO1)
  val asid_wen          = io.csr_wr_en & (io.wr_addr === ASID)
  val pgdl_wen          = io.csr_wr_en & (io.wr_addr === PGDL)
  val pgdh_wen          = io.csr_wr_en & (io.wr_addr === PGDH)
  val pgd_wen           = io.csr_wr_en & (io.wr_addr === PGD)
  val cpuid_wen         = io.csr_wr_en & (io.wr_addr === CPUID)
  val save0_wen         = io.csr_wr_en & (io.wr_addr === SAVE0)
  val save1_wen         = io.csr_wr_en & (io.wr_addr === SAVE1)
  val save2_wen         = io.csr_wr_en & (io.wr_addr === SAVE2)
  val save3_wen         = io.csr_wr_en & (io.wr_addr === SAVE3)
  val tid_wen           = io.csr_wr_en & (io.wr_addr === TID)
  val tcfg_wen          = io.csr_wr_en & (io.wr_addr === TCFG)
  val tval_wen          = io.csr_wr_en & (io.wr_addr === TVAL)
  val cntc_wen          = io.csr_wr_en & (io.wr_addr === CNTC)
  val ticlr_wen         = io.csr_wr_en & (io.wr_addr === TICLR)
  val llbctl_wen        = io.csr_wr_en & (io.wr_addr === LLBCTL)
  val tlbrentry_wen     = io.csr_wr_en & (io.wr_addr === TLBRENTRY)
  val DMW0_wen          = io.csr_wr_en & (io.wr_addr === DMW0)
  val DMW1_wen          = io.csr_wr_en & (io.wr_addr === DMW1)
  val BRK_wen           = io.csr_wr_en & (io.wr_addr === BRK)
  val disable_cache_wen = io.csr_wr_en & (io.wr_addr === DISABLE_CACHE)

  // csr_pgd = csr_badv[31] ? csr_pgdh : csr_pgdl
  val csr_pgd = Mux(csr_badv(31), csr_pgdh, csr_pgdl)

  // ECODE=21:16
  val eret_tlbrefill_excp = csr_estat(21 downto 16) === B(CpuDefs.ECODE_TLBR, 6 bits)

  // NE=31
  val tlbrd_valid_wr_en   = io.tlbrd_en && !io.tlbidx_in(31)
  val tlbrd_invalid_wr_en = io.tlbrd_en &&  io.tlbidx_in(31)

  // no_forward
  val no_forward = !io.excp_tlbrefill && !(eret_tlbrefill_excp && io.ertn_flush) && !crmd_wen

  // ---- register update logic (Verilog order preserved) ----

  // crmd : excp_flush > ertn_flush > crmd_wen
  when(io.excp_flush) {
    csr_crmd(1 downto 0) := B(0, 2 bits) // PLV
    csr_crmd(2)          := False        // IE
    when(io.excp_tlbrefill) {
      csr_crmd(3) := True   // DA
      csr_crmd(4) := False  // PG
    }
  }.elsewhen(io.ertn_flush) {
    csr_crmd(1 downto 0) := csr_prmd(1 downto 0) // PPLV -> PLV
    csr_crmd(2)          := csr_prmd(2)          // PIE  -> IE
    when(eret_tlbrefill_excp) {
      csr_crmd(3) := False // DA
      csr_crmd(4) := True  // PG
    }
  }.elsewhen(crmd_wen) {
    csr_crmd(1 downto 0) := io.wr_data(1 downto 0) // PLV
    csr_crmd(2)          := io.wr_data(2)          // IE
    csr_crmd(3)          := io.wr_data(3)          // DA
    csr_crmd(4)          := io.wr_data(4)          // PG
    csr_crmd(6 downto 5) := io.wr_data(6 downto 5) // DATF
    csr_crmd(8 downto 7) := io.wr_data(8 downto 7) // DATM
  }

  // prmd
  when(io.excp_flush) {
    csr_prmd(1 downto 0) := csr_crmd(1 downto 0) // PLV -> PPLV
    csr_prmd(2)          := csr_crmd(2)          // IE  -> PIE
  }.elsewhen(prmd_wen) {
    csr_prmd(1 downto 0) := io.wr_data(1 downto 0) // PPLV
    csr_prmd(2)          := io.wr_data(2)          // PIE
  }

  // ectl
  when(ectl_wen) {
    csr_ectl(9 downto 0)   := io.wr_data(9 downto 0)   // LIE_1
    csr_ectl(12 downto 11) := io.wr_data(12 downto 11) // LIE_2
  }

  // estat (reset handled by init; else-body always runs)
  when(ticlr_wen && io.wr_data(0)) { // CLR=0
    csr_estat(11) := False
  }.elsewhen(tcfg_wen) {
    timer_en := io.wr_data(0) // EN=0
  }.elsewhen(timer_en && (csr_tval === B(0, 32 bits))) {
    csr_estat(11) := True
    timer_en      := csr_tcfg(1) // PERIODIC=1
  }
  csr_estat(9 downto 2) := io.interrupt // IS bits driven by external interrupts
  when(io.excp_flush) {
    csr_estat(21 downto 16) := io.ecode_in     // ECODE
    csr_estat(30 downto 22) := io.esubcode_in  // ESUBCODE
  }.elsewhen(estat_wen) {
    csr_estat(1 downto 0) := io.wr_data(1 downto 0)
  }

  // era
  when(io.excp_flush) {
    csr_era := io.era_in
  }.elsewhen(era_wen) {
    csr_era := io.wr_data
  }

  // badv
  when(badv_wen) {
    csr_badv := io.wr_data
  }.elsewhen(io.va_error_in) {
    csr_badv := io.bad_va_in
  }

  // eentry
  when(eentry_wen) {
    csr_eentry(31 downto 6) := io.wr_data(31 downto 6)
  }

  // tlbidx
  when(tlbidx_wen) {
    csr_tlbidx(log2Up(tlbnum) - 1 downto 0) := io.wr_data(log2Up(tlbnum) - 1 downto 0) // INDEX
    csr_tlbidx(29 downto 24) := io.wr_data(29 downto 24) // PS
    csr_tlbidx(31)           := io.wr_data(31)           // NE
  }.elsewhen(io.tlbsrch_en) {
    when(io.tlbsrch_found) {
      csr_tlbidx(4 downto 0) := io.tlbsrch_index // INDEX
      csr_tlbidx(31)         := False            // NE
    }.otherwise {
      csr_tlbidx(31) := True // NE
    }
  }.elsewhen(tlbrd_valid_wr_en) {
    csr_tlbidx(29 downto 24) := io.tlbidx_in(29 downto 24) // PS
    csr_tlbidx(31)           := io.tlbidx_in(31)           // NE
  }.elsewhen(tlbrd_invalid_wr_en) {
    csr_tlbidx(29 downto 24) := B(0, 6 bits) // PS
    csr_tlbidx(31)           := io.tlbidx_in(31) // NE
  }

  // tlbehi
  when(tlbehi_wen) {
    csr_tlbehi(31 downto 13) := io.wr_data(31 downto 13) // VPPN
  }.elsewhen(tlbrd_valid_wr_en) {
    csr_tlbehi(31 downto 13) := io.tlbehi_in(31 downto 13)
  }.elsewhen(tlbrd_invalid_wr_en) {
    csr_tlbehi(31 downto 13) := B(0, 19 bits)
  }.elsewhen(io.excp_tlb) {
    csr_tlbehi(31 downto 13) := io.excp_tlb_vppn
  }

  // tlbelo0
  when(tlbelo0_wen) {
    csr_tlbelo0(0)          := io.wr_data(0)          // TLB_V
    csr_tlbelo0(1)          := io.wr_data(1)          // TLB_D
    csr_tlbelo0(3 downto 2) := io.wr_data(3 downto 2) // TLB_PLV
    csr_tlbelo0(5 downto 4) := io.wr_data(5 downto 4) // TLB_MAT
    csr_tlbelo0(6)          := io.wr_data(6)          // TLB_G
    csr_tlbelo0(27 downto 8) := io.wr_data(27 downto 8) // TLB_PPN_EN
  }.elsewhen(tlbrd_valid_wr_en) {
    csr_tlbelo0(0)          := io.tlbelo0_in(0)
    csr_tlbelo0(1)          := io.tlbelo0_in(1)
    csr_tlbelo0(3 downto 2) := io.tlbelo0_in(3 downto 2)
    csr_tlbelo0(5 downto 4) := io.tlbelo0_in(5 downto 4)
    csr_tlbelo0(6)          := io.tlbelo0_in(6)
    csr_tlbelo0(27 downto 8) := io.tlbelo0_in(27 downto 8)
  }.elsewhen(tlbrd_invalid_wr_en) {
    csr_tlbelo0(0)          := False
    csr_tlbelo0(1)          := False
    csr_tlbelo0(3 downto 2) := B(0, 2 bits)
    csr_tlbelo0(5 downto 4) := B(0, 2 bits)
    csr_tlbelo0(6)          := False
    csr_tlbelo0(27 downto 8) := B(0, 20 bits)
  }

  // tlbelo1
  when(tlbelo1_wen) {
    csr_tlbelo1(0)          := io.wr_data(0)          // TLB_V
    csr_tlbelo1(1)          := io.wr_data(1)          // TLB_D
    csr_tlbelo1(3 downto 2) := io.wr_data(3 downto 2) // TLB_PLV
    csr_tlbelo1(5 downto 4) := io.wr_data(5 downto 4) // TLB_MAT
    csr_tlbelo1(6)          := io.wr_data(6)          // TLB_G
    csr_tlbelo1(27 downto 8) := io.wr_data(27 downto 8) // TLB_PPN_EN
  }.elsewhen(tlbrd_valid_wr_en) {
    csr_tlbelo1(0)          := io.tlbelo1_in(0)
    csr_tlbelo1(1)          := io.tlbelo1_in(1)
    csr_tlbelo1(3 downto 2) := io.tlbelo1_in(3 downto 2)
    csr_tlbelo1(5 downto 4) := io.tlbelo1_in(5 downto 4)
    csr_tlbelo1(6)          := io.tlbelo1_in(6)
    csr_tlbelo1(27 downto 8) := io.tlbelo1_in(27 downto 8)
  }.elsewhen(tlbrd_invalid_wr_en) {
    csr_tlbelo1(0)          := False
    csr_tlbelo1(1)          := False
    csr_tlbelo1(3 downto 2) := B(0, 2 bits)
    csr_tlbelo1(5 downto 4) := B(0, 2 bits)
    csr_tlbelo1(6)          := False
    csr_tlbelo1(27 downto 8) := B(0, 20 bits)
  }

  // asid
  when(asid_wen) {
    csr_asid(9 downto 0) := io.wr_data(9 downto 0) // TLB_ASID
  }.elsewhen(tlbrd_valid_wr_en) {
    csr_asid(9 downto 0) := io.asid_in
  }.elsewhen(tlbrd_invalid_wr_en) {
    csr_asid(9 downto 0) := B(0, 10 bits)
  }

  // TLBRENTRY
  when(tlbrentry_wen) {
    csr_tlbrentry(31 downto 6) := io.wr_data(31 downto 6) // TLBRENTRY_PA
  }

  // dmw0
  when(DMW0_wen) {
    csr_dmw0(0)            := io.wr_data(0)            // PLV0
    csr_dmw0(3)            := io.wr_data(3)            // PLV3
    csr_dmw0(5 downto 4)   := io.wr_data(5 downto 4)   // DMW_MAT
    csr_dmw0(27 downto 25) := io.wr_data(27 downto 25) // PSEG
    csr_dmw0(31 downto 29) := io.wr_data(31 downto 29) // VSEG
  }

  // dmw1
  when(DMW1_wen) {
    csr_dmw1(0)            := io.wr_data(0)            // PLV0
    csr_dmw1(3)            := io.wr_data(3)            // PLV3
    csr_dmw1(5 downto 4)   := io.wr_data(5 downto 4)   // DMW_MAT
    csr_dmw1(27 downto 25) := io.wr_data(27 downto 25) // PSEG
    csr_dmw1(31 downto 29) := io.wr_data(31 downto 29) // VSEG
  }

  // cpuid : constant (init only)

  // save0..3
  when(save0_wen) { csr_save0 := io.wr_data }
  when(save1_wen) { csr_save1 := io.wr_data }
  when(save2_wen) { csr_save2 := io.wr_data }
  when(save3_wen) { csr_save3 := io.wr_data }

  // tid
  when(tid_wen) {
    csr_tid := io.wr_data
  }

  // tcfg
  when(tcfg_wen) {
    csr_tcfg(0)            := io.wr_data(0)            // EN
    csr_tcfg(1)            := io.wr_data(1)            // PERIODIC
    csr_tcfg(31 downto 2)  := io.wr_data(31 downto 2)  // INITVAL
  }

  // cntc
  when(cntc_wen) {
    csr_cntc := io.wr_data
  }

  // tval (no reset branch)
  when(tcfg_wen) {
    csr_tval := io.wr_data(31 downto 2) ## B(0, 2 bits) // {INITVAL,2'b0}
  }.elsewhen(timer_en) {
    when(csr_tval =/= B(0, 32 bits)) {
      csr_tval := (csr_tval.asUInt - 1).asBits
    }.elsewhen(csr_tval === B(0, 32 bits)) {
      csr_tval := Mux(csr_tcfg(1), csr_tcfg(31 downto 2) ## B(0, 2 bits), B(0xffffffffL, 32 bits))
    }
  }

  // ticlr : constant zero (init only)

  // llbctl / llbit
  when(io.ertn_flush) {
    when(csr_llbctl(2)) { // KLO
      csr_llbctl(2) := False
    }.otherwise {
      llbit := False
    }
  }.elsewhen(llbctl_wen) {
    csr_llbctl(2) := io.wr_data(2) // KLO
    when(io.wr_data(1)) {          // WCLLB
      llbit := False
    }
  }.elsewhen(io.llbit_set_in) {
    llbit := io.llbit_in
  }

  // lladdr
  when(io.lladdr_set_in) {
    lladdr := io.lladdr_in
  }

  // timer_64
  timer_64 := (timer_64.asUInt + 1).asBits

  // pgdl (no reset branch; low 12 bits are never written in the Verilog 鈥?tie to 0)
  csr_pgdl(11 downto 0) := 0
  when(pgdl_wen) {
    csr_pgdl(31 downto 12) := io.wr_data(31 downto 12) // BASE
  }

  // pgdh (no reset branch; low 12 bits are never written in the Verilog 鈥?tie to 0)
  csr_pgdh(11 downto 0) := 0
  when(pgdh_wen) {
    csr_pgdh(31 downto 12) := io.wr_data(31 downto 12) // BASE
  }

  // brk
  when(BRK_wen) {
    csr_brk := io.wr_data
  }

  // disable_cache
  when(disable_cache_wen) {
    csr_disable_cache := io.wr_data
  }

  // cpucfg1/2/10/11/12/13 : constants (init only)

  // ---- outputs ----
  io.has_int := ((csr_ectl(12 downto 0) & csr_estat(12 downto 0)).orR) & csr_crmd(2) // LIE & IS, IE

  io.eentry_out   := csr_eentry
  io.era_out      := csr_era
  // timer_64 + {{32{cntc[31]}}, cntc}
  io.timer_64_out := (timer_64.asUInt + csr_cntc.asSInt.resize(64 bits).asUInt).asBits
  io.tid_out      := csr_tid
  io.llbit_out    := llbit
  io.lladdr_out   := lladdr
  io.asid_out     := csr_asid(9 downto 0) // TLB_ASID
  io.vppn_out     := Mux(io.csr_wr_en && (io.wr_addr === TLBEHI), io.wr_data(31 downto 13), csr_tlbehi(31 downto 13)) // VPPN
  io.tlbehi_out   := csr_tlbehi
  io.tlbelo0_out  := csr_tlbelo0
  io.tlbelo1_out  := csr_tlbelo1
  io.tlbidx_out   := csr_tlbidx
  io.rand_index   := timer_64(4 downto 0)
  io.disable_cache_out := csr_disable_cache(0)

  // pg_out : first term (excp_tlbrefill & 0) is always 0, omitted
  io.pg_out := (eret_tlbrefill_excp && io.ertn_flush) |
               (crmd_wen && io.wr_data(4)) |   // PG
               (no_forward && csr_crmd(4))     // PG
  // da_out : (eret & ertn) & 0 term is always 0, omitted
  io.da_out := io.excp_tlbrefill |
               (crmd_wen && io.wr_data(3)) |   // DA
               (no_forward && csr_crmd(3))     // DA

  io.dmw0_out := Mux(DMW0_wen, io.wr_data, csr_dmw0)
  io.dmw1_out := Mux(DMW1_wen, io.wr_data, csr_dmw1)

  // plv_out : first term {2{excp_flush}}&2'b0 is always 0, omitted
  io.plv_out := Mux(io.ertn_flush, csr_prmd(1 downto 0), B(0, 2 bits)) |               // PPLV
                Mux(crmd_wen, io.wr_data(1 downto 0), B(0, 2 bits)) |                   // PLV
                Mux(!io.excp_flush && !io.ertn_flush && !crmd_wen, csr_crmd(1 downto 0), B(0, 2 bits)) // PLV

  io.tlbrentry_out := csr_tlbrentry
  io.datf_out      := csr_crmd(6 downto 5) // DATF
  io.datm_out      := csr_crmd(8 downto 7) // DATM
  io.ecode_out     := csr_estat(21 downto 16) // ECODE

  // rd_data : one-hot address mux (default 0 == Verilog OR of {32{addr==X}} & reg)
  io.rd_data := B(0, 32 bits)
  switch(io.rd_addr) {
    is(CRMD)    { io.rd_data := csr_crmd }
    is(PRMD)    { io.rd_data := csr_prmd }
    is(ECTL)    { io.rd_data := csr_ectl }
    is(ESTAT)   { io.rd_data := csr_estat }
    is(ERA)     { io.rd_data := csr_era }
    is(BADV)    { io.rd_data := csr_badv }
    is(EENTRY)  { io.rd_data := csr_eentry }
    is(TLBIDX)  { io.rd_data := csr_tlbidx }
    is(TLBEHI)  { io.rd_data := csr_tlbehi }
    is(TLBELO0) { io.rd_data := csr_tlbelo0 }
    is(TLBELO1) { io.rd_data := csr_tlbelo1 }
    is(ASID)    { io.rd_data := csr_asid }
    is(PGDL)    { io.rd_data := csr_pgdl }
    is(PGDH)    { io.rd_data := csr_pgdh }
    is(PGD)     { io.rd_data := csr_pgd }
    is(CPUID)   { io.rd_data := csr_cpuid }
    is(SAVE0)   { io.rd_data := csr_save0 }
    is(SAVE1)   { io.rd_data := csr_save1 }
    is(SAVE2)   { io.rd_data := csr_save2 }
    is(SAVE3)   { io.rd_data := csr_save3 }
    is(TID)     { io.rd_data := csr_tid }
    is(TCFG)    { io.rd_data := csr_tcfg }
    is(CNTC)    { io.rd_data := csr_cntc }
    is(TICLR)   { io.rd_data := csr_ticlr }
    is(LLBCTL)  { io.rd_data := csr_llbctl(31 downto 1) ## llbit }
    is(TVAL)    { io.rd_data := csr_tval }
    is(TLBRENTRY) { io.rd_data := csr_tlbrentry }
    is(DMW0)    { io.rd_data := csr_dmw0 }
    is(DMW1)    { io.rd_data := csr_dmw1 }
    is(CPUCFG_1)  { io.rd_data := csr_cpucfg1 }
    is(CPUCFG_2)  { io.rd_data := csr_cpucfg2 }
    is(CPUCFG_10) { io.rd_data := csr_cpucfg10 }
    is(CPUCFG_11) { io.rd_data := csr_cpucfg11 }
    is(CPUCFG_12) { io.rd_data := csr_cpucfg12 }
    is(CPUCFG_13) { io.rd_data := csr_cpucfg13 }
  }

  io.csr_crmd_diff      := csr_crmd
  io.csr_prmd_diff      := csr_prmd
  io.csr_ectl_diff      := csr_ectl
  io.csr_estat_diff     := csr_estat
  io.csr_era_diff       := csr_era
  io.csr_badv_diff      := csr_badv
  io.csr_eentry_diff    := csr_eentry
  io.csr_tlbidx_diff    := csr_tlbidx
  io.csr_tlbehi_diff    := csr_tlbehi
  io.csr_tlbelo0_diff   := csr_tlbelo0
  io.csr_tlbelo1_diff   := csr_tlbelo1
  io.csr_asid_diff      := csr_asid
  io.csr_save0_diff     := csr_save0
  io.csr_save1_diff     := csr_save1
  io.csr_save2_diff     := csr_save2
  io.csr_save3_diff     := csr_save3
  io.csr_tid_diff       := csr_tid
  io.csr_tcfg_diff      := csr_tcfg
  io.csr_tval_diff      := csr_tval
  io.csr_ticlr_diff     := csr_ticlr
  io.csr_llbctl_diff    := csr_llbctl(31 downto 1) ## llbit
  io.csr_tlbrentry_diff := csr_tlbrentry
  io.csr_dmw0_diff      := csr_dmw0
  io.csr_dmw1_diff      := csr_dmw1
  io.csr_pgdl_diff      := csr_pgdl
  io.csr_pgdh_diff      := csr_pgdh
}
