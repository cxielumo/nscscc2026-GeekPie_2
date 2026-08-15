package nscscc2026

object CpuDefs {
  // mycpu.h bus widths
  val BR_BUS_WD            = 33
  val BTB_ENTRY_NUM        = 128
  val BTB_INDEX_WD         = 9
  val IF_TO_ID_SLOT_WD     = 111
  val BRU_OP_WD            = 9
  val ISSUE_SLOT_WD        = 2
  val ISSUE_SLOT0          = 0
  val ISSUE_SLOT1          = 1
  val ISSUE_SLOT2          = 2
  val ISSUE_SLOT3          = 3
  // Four-wide migration constants. The legacy two-bit issue_slot bus stays
  // intact until the old execute path is fully replaced by IssuePacket4.
  val ISSUE_LANES           = 4
  val ISSUE_GROUPS          = 2
  val ISSUE_CLUSTER_SLOTS  = 4
  val ISSUE_TOTAL_SLOTS    = ISSUE_GROUPS * ISSUE_CLUSTER_SLOTS
  val ISSUE_SLOT4_WD       = 3
  val ISSUE_VALID_MASK_WD  = ISSUE_LANES
  val ID_TO_EXE_DEPTH      = 2
  // Non-head queue entries, each with four {write-valid, destination} records.
  val ID_TO_EXE_PENDING_WRITES_WD = (ID_TO_EXE_DEPTH - 1) * ISSUE_LANES * 6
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
  val ECODE_TLBR = 0x3f

  val ESUBCODE_ADEF = 0x0
}
