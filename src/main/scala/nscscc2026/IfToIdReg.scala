package nscscc2026

import spinal.core._

case class IfToIdPayload() extends Bundle {
  val id_slot1_valid = Bool()
  val id_slot2_valid = Bool()
  val id_slot3_valid = Bool()
  val id_btb_target  = Bits(32 bits)
  val id_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id_btb_taken   = Bool()
  val id_btb_en      = Bool()
  val id_excp        = Bool()
  val id_excp_num    = Bits(4 bits)
  val id_inst        = Bits(32 bits)
  val id_pc          = Bits(32 bits)

  val id1_btb_target  = Bits(32 bits)
  val id1_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id1_btb_taken   = Bool()
  val id1_btb_en      = Bool()
  val id1_excp        = Bool()
  val id1_inst        = Bits(32 bits)
  val id1_pc          = Bits(32 bits)

  val id2_inst        = Bits(32 bits)
  val id2_pc          = Bits(32 bits)
  val id2_btb_target  = Bits(32 bits)
  val id2_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id2_btb_taken   = Bool()
  val id2_btb_en      = Bool()
  val id3_inst        = Bits(32 bits)
  val id3_pc          = Bits(32 bits)
  val id3_btb_target  = Bits(32 bits)
  val id3_btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val id3_btb_taken   = Bool()
  val id3_btb_en      = Bool()
}

case class IfToIdInstruction() extends Bundle {
  val btb_target  = Bits(32 bits)
  val btb_index   = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb_taken   = Bool()
  val btb_en      = Bool()
  val excp        = Bool()
  val excp_num    = Bits(4 bits)
  val inst        = Bits(32 bits)
  val pc          = Bits(32 bits)
}

case class IfToIdReg() extends Component {
  val io = new Bundle {
    val input = new Bundle {
      val flush          = in Bool()
      val id_pop_count   = in UInt(3 bits)
      val if_to_id_valid = in Bool()

      val id_slot1_valid = in Bool()
      val id_btb_target  = in Bits(32 bits)
      val id_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken   = in Bool()
      val id_btb_en      = in Bool()
      val id_excp        = in Bool()
      val id_excp_num    = in Bits(4 bits)
      val id_inst        = in Bits(32 bits)
      val id_pc          = in Bits(32 bits)

      val id1_btb_target  = in Bits(32 bits)
      val id1_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = in Bool()
      val id1_btb_en      = in Bool()
      val id1_excp        = in Bool()
      val id1_inst        = in Bits(32 bits)
      val id1_pc          = in Bits(32 bits)
      val id_slot2_valid  = in Bool()
      val id2_inst        = in Bits(32 bits)
      val id2_pc          = in Bits(32 bits)
      val id2_btb_target  = in Bits(32 bits)
      val id2_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id2_btb_taken   = in Bool()
      val id2_btb_en      = in Bool()
      val id_slot3_valid  = in Bool()
      val id3_inst        = in Bits(32 bits)
      val id3_pc          = in Bits(32 bits)
      val id3_btb_target  = in Bits(32 bits)
      val id3_btb_index   = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val id3_btb_taken   = in Bool()
      val id3_btb_en      = in Bool()
    }

    val output = new Bundle {
      val if_to_id_ready = out Bool()
      // Four-lane packet view. Legacy scalar outputs below remain during the
      // migration so the existing ID decoder can be reused unchanged.
      val packet = out(IssuePacket4())
      val id_valid       = out Bool()
      val id_slot1_valid = out Bool()
      val id_btb_target  = out Bits(32 bits)
      val id_btb_index   = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken   = out Bool()
      val id_btb_en      = out Bool()
      val id_excp        = out Bool()
      val id_excp_num    = out Bits(4 bits)
      val id_inst        = out Bits(32 bits)
      val id_pc          = out Bits(32 bits)

      val id1_btb_target  = out Bits(32 bits)
      val id1_btb_index   = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken   = out Bool()
      val id1_btb_en      = out Bool()
      val id1_excp        = out Bool()
      val id1_inst        = out Bits(32 bits)
      val id1_pc          = out Bits(32 bits)
      val id_slot2_valid  = out Bool()
      val id2_inst        = out Bits(32 bits)
      val id2_pc          = out Bits(32 bits)
      val id_slot3_valid  = out Bool()
      val id3_inst        = out Bits(32 bits)
      val id3_pc          = out Bits(32 bits)
    }
  }

  private val QueueDepth = 8
  private val PtrWidth = log2Up(QueueDepth)
  private val CountWidth = log2Up(QueueDepth + 1)

  val instructions = Vec.fill(QueueDepth)(Reg(IfToIdInstruction()).initZero())
  val readPtr   = Reg(UInt(PtrWidth bits)) init 0
  val writePtr  = Reg(UInt(PtrWidth bits)) init 0
  val occupancy = Reg(UInt(CountWidth bits)) init 0

  val incoming0 = IfToIdInstruction()
  incoming0.btb_target  := io.input.id_btb_target
  incoming0.btb_index   := io.input.id_btb_index
  incoming0.btb_taken   := io.input.id_btb_taken
  incoming0.btb_en      := io.input.id_btb_en
  incoming0.excp        := io.input.id_excp
  incoming0.excp_num    := io.input.id_excp_num
  incoming0.inst        := io.input.id_inst
  incoming0.pc          := io.input.id_pc

  val incoming1 = IfToIdInstruction()
  incoming1.btb_target  := io.input.id1_btb_target
  incoming1.btb_index   := io.input.id1_btb_index
  incoming1.btb_taken   := io.input.id1_btb_taken
  incoming1.btb_en      := io.input.id1_btb_en
  incoming1.excp        := io.input.id1_excp
  incoming1.excp_num    := 0
  incoming1.inst        := io.input.id1_inst
  incoming1.pc          := io.input.id1_pc

  val incoming2 = IfToIdInstruction()
  incoming2.btb_target := io.input.id2_btb_target
  incoming2.btb_index := io.input.id2_btb_index
  incoming2.btb_taken := io.input.id2_btb_taken
  incoming2.btb_en := io.input.id2_btb_en
  incoming2.excp := False
  incoming2.excp_num := B(0, 4 bits)
  incoming2.inst := io.input.id2_inst
  incoming2.pc := io.input.id2_pc

  val incoming3 = IfToIdInstruction()
  incoming3.btb_target := io.input.id3_btb_target
  incoming3.btb_index := io.input.id3_btb_index
  incoming3.btb_taken := io.input.id3_btb_taken
  incoming3.btb_en := io.input.id3_btb_en
  incoming3.excp := False
  incoming3.excp_num := B(0, 4 bits)
  incoming3.inst := io.input.id3_inst
  incoming3.pc := io.input.id3_pc

  val head0 = IfToIdInstruction()
  val head1 = IfToIdInstruction()
  val head2 = IfToIdInstruction()
  val head3 = IfToIdInstruction()
  head0 := instructions(readPtr)
  head1 := instructions((readPtr + 1).resized)
  head2 := instructions((readPtr + 2).resized)
  head3 := instructions((readPtr + 3).resized)

  val headValid = occupancy =/= 0
  val secondValid = occupancy >= U(2, CountWidth bits)
  val thirdValid = occupancy >= U(3, CountWidth bits)
  val fourthValid = occupancy >= U(4, CountWidth bits)
  val incomingCount = Mux(io.input.id_slot3_valid, U(4, CountWidth bits),
    Mux(io.input.id_slot2_valid, U(3, CountWidth bits),
      Mux(io.input.id_slot1_valid, U(2, CountWidth bits), U(1, CountWidth bits))))
  // Response width is already registered in IF, so this remains independent
  // of the downstream pop path while using all available queue entries.
  val occupancyWithIncoming = occupancy.resize(CountWidth + 1) +
    incomingCount.resize(CountWidth + 1)
  val pushReady = occupancyWithIncoming <= U(QueueDepth, CountWidth + 1 bits)
  val push = io.input.if_to_id_valid && pushReady
  val pushCount = UInt(CountWidth bits)
  pushCount := 0
  when(push) {
    pushCount := incomingCount
  }

  val requestedPopCount = io.input.id_pop_count.resize(CountWidth)
  val popCount = Mux(requestedPopCount > occupancy, occupancy, requestedPopCount)

  when(io.input.flush) {
    readPtr   := 0
    writePtr  := 0
    occupancy := 0
  } otherwise {
    when(push) {
      instructions(writePtr) := incoming0
      when(io.input.id_slot1_valid) {
        instructions((writePtr + 1).resized) := incoming1
      }
      when(io.input.id_slot2_valid) {
        instructions((writePtr + 2).resized) := incoming2
      }
      when(io.input.id_slot3_valid) {
        instructions((writePtr + 3).resized) := incoming3
      }
      writePtr := (writePtr + pushCount.resize(PtrWidth)).resized
    }

    when(popCount =/= 0) {
      readPtr := (readPtr + popCount.resize(PtrWidth)).resized
    }

    occupancy := (occupancy + pushCount - popCount).resized
  }

  io.output.if_to_id_ready := pushReady
  io.output.packet.validMask := fourthValid ## thirdValid ## secondValid ## headValid
  io.output.packet.memMask := B(0, 4 bits)
  io.output.packet.memTxnId := B(0, 2 bits)
  io.output.packet.memValid := False
  io.output.packet.memLane := B(0, 2 bits)
  io.output.packet.branchLaneValid := False
  io.output.packet.branchLane := B(0, 2 bits)
  def connectFetchLane(lane: Int, entry: IfToIdInstruction, valid: Bool): Unit = {
    io.output.packet.lanes(lane).valid := valid
    io.output.packet.lanes(lane).pc := entry.pc
    io.output.packet.lanes(lane).inst := entry.inst
    io.output.packet.lanes(lane).exception := entry.excp
    io.output.packet.lanes(lane).exceptionNum := entry.excp_num.resize(16)
    io.output.packet.lanes(lane).capability := B(0, 8 bits)
    io.output.packet.lanes(lane).issueSlot := B(0, 3 bits)
    io.output.packet.lanes(lane).issueSlotValid := False
    io.output.packet.lanes(lane).aluOp := B(0, 14 bits)
    io.output.packet.lanes(lane).src1 := B(0, 32 bits)
    io.output.packet.lanes(lane).src2 := B(0, 32 bits)
    io.output.packet.lanes(lane).rjValue := B(0, 32 bits)
    io.output.packet.lanes(lane).rkdValue := B(0, 32 bits)
    io.output.packet.lanes(lane).mulOp := B(0, 4 bits)
    io.output.packet.lanes(lane).mulSign := False
    io.output.packet.lanes(lane).grWe := False
    io.output.packet.lanes(lane).dest := B(0, 5 bits)
    io.output.packet.lanes(lane).result := B(0, 32 bits)
    io.output.packet.lanes(lane).mulResult := B(0, 64 bits)
    io.output.packet.lanes(lane).load := False
    io.output.packet.lanes(lane).store := False
    io.output.packet.lanes(lane).memSize := B(0, 2 bits)
    io.output.packet.lanes(lane).memSignExtended := False
    io.output.packet.lanes(lane).instLdEn := B(0, 8 bits)
    io.output.packet.lanes(lane).instStEn := B(0, 8 bits)
    io.output.packet.lanes(lane).memAddr := B(0, 32 bits)
    io.output.packet.lanes(lane).memData := B(0, 32 bits)
    io.output.packet.lanes(lane).memPaddr := B(0, 32 bits)
  }
  connectFetchLane(0, head0, headValid)
  connectFetchLane(1, head1, secondValid)
  connectFetchLane(2, head2, thirdValid)
  connectFetchLane(3, head3, fourthValid)
  io.output.id_valid       := headValid
  io.output.id_slot1_valid := secondValid
  io.output.id_btb_target  := head0.btb_target
  io.output.id_btb_index   := head0.btb_index
  io.output.id_btb_taken   := head0.btb_taken
  io.output.id_btb_en      := head0.btb_en
  io.output.id_excp        := head0.excp
  io.output.id_excp_num    := head0.excp_num
  io.output.id_inst        := head0.inst
  io.output.id_pc          := head0.pc

  io.output.id1_btb_target  := head1.btb_target
  io.output.id1_btb_index   := head1.btb_index
  io.output.id1_btb_taken   := head1.btb_taken
  io.output.id1_btb_en      := head1.btb_en
  io.output.id1_excp        := head1.excp
  io.output.id1_inst        := head1.inst
  io.output.id1_pc          := head1.pc
  io.output.id_slot2_valid  := thirdValid
  io.output.id2_inst        := head2.inst
  io.output.id2_pc          := head2.pc
  io.output.id_slot3_valid  := fourthValid
  io.output.id3_inst        := head3.inst
  io.output.id3_pc          := head3.pc
}
