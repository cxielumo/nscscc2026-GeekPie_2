package nscscc2026

object CpuDefs {
  // mycpu.h bus widths
  val BR_BUS_WD            = 33
  val BTB_ENTRY_NUM        = 128
  val BTB_INDEX_WD         = 7
  val IF_TO_ID_SLOT_WD     = 111
  val IF_TO_ID_BUS_WD      = IF_TO_ID_SLOT_WD * 2 + 1
  val BRU_OP_WD            = 9
  val ISSUE_SLOT_WD        = 2
  val ISSUE_SLOT0          = 0
  val ISSUE_SLOT1          = 1
  val ISSUE_SLOT2          = 2
  val ISSUE_SLOT3          = 3
  val ID_TO_EXE_BUS_WD      = 350 + 32 + BTB_INDEX_WD + 2 + BRU_OP_WD
  val EXE_TO_MEM_BUS_WD      = 425
  val MEM_TO_WB_BUS_WD      = 493
  val SLOT1_PIPE_BUS_WD    = 103
  val WB_TO_RF_BUS_WD      = 38
  val EXE_TO_ID_FORWARD_BUS = 39
  val MEM_TO_ID_FORWARD_BUS = 39

  val TLBNUM = 32

  // csr.h exception codes (6-bit ECODE values)
  val ECODE_INT  = 0x00
  val ECODE_PIL  = 0x01
  val ECODE_PIS  = 0x02
  val ECODE_PIF  = 0x03
  val ECODE_PME  = 0x04
  val ECODE_PPI  = 0x07
  val ECODE_ADEF = 0x08
  val ECODE_ALE  = 0x09
  val ECODE_SYS  = 0x0b
  val ECODE_BRK  = 0x0c
  val ECODE_INE  = 0x0d
  val ECODE_IPE  = 0x0e
  val ECODE_FPD  = 0x0f
  val ECODE_TLBR = 0x3f

  val ESUBCODE_ADEF = 0x0
}
