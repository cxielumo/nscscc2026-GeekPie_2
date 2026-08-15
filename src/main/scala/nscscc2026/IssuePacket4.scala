package nscscc2026

import spinal.core._

/**
  * Common, lane-oriented representation used at the four-wide boundaries.
  * The existing pipeline buses remain available while the migration is in
  * progress; packet users should consume validMask instead of individual
  * lane-valid signals.
  */
case class IssueLane4() extends Bundle {
  val valid = Bool()
  val pc = Bits(32 bits)
  val inst = Bits(32 bits)
  val exception = Bool()
  val exceptionNum = Bits(16 bits)
  val capability = Bits(8 bits)
  val issueSlot = Bits(3 bits)
  val issueSlotValid = Bool()
  val aluOp = Bits(14 bits)
  val src1 = Bits(32 bits)
  val src2 = Bits(32 bits)
  val rjValue = Bits(32 bits)
  val rkdValue = Bits(32 bits)
  val mulOp = Bits(4 bits)
  val mulSign = Bool()
  val grWe = Bool()
  val dest = Bits(5 bits)
  val result = Bits(32 bits)
  val mulResult = Bits(64 bits)
  val load = Bool()
  val store = Bool()
  val memSize = Bits(2 bits)
  val memSignExtended = Bool()
  val instLdEn = Bits(8 bits)
  val instStEn = Bits(8 bits)
  val memAddr = Bits(32 bits)
  val memData = Bits(32 bits)
  val memPaddr = Bits(32 bits)
}

case class IssuePacket4() extends Bundle {
  val validMask = Bits(4 bits)
  val lanes = Vec(IssueLane4(), 4)
  // memMask is authoritative. The scalar fields remain as compatibility
  // views for legacy users while the memory pipeline migrates to per-lane
  // completion tracking.
  val memMask = Bits(4 bits)
  val memTxnId = Bits(2 bits)
  val memValid = Bool()
  val memLane = Bits(2 bits)
  val branchLaneValid = Bool()
  val branchLane = Bits(2 bits)
}

/** Field-wise packet helpers.  SpinalHDL deliberately rejects a whole-bundle
  * assignment followed by a field override, so result-producing stages use
  * this helper to make each destination field have one driver. */
object IssuePacket4Util {
  def copyLane(dst: IssueLane4, src: IssueLane4, result: Bits,
               mulResult: Bits, exception: Bool, exceptionNum: Bits,
               memData: Bits, memPaddr: Bits): Unit = {
    dst.valid := src.valid
    dst.pc := src.pc
    dst.inst := src.inst
    dst.exception := exception
    dst.exceptionNum := exceptionNum
    dst.capability := src.capability
    dst.issueSlot := src.issueSlot
    dst.issueSlotValid := src.issueSlotValid
    dst.aluOp := src.aluOp
    dst.src1 := src.src1
    dst.src2 := src.src2
    dst.rjValue := src.rjValue
    dst.rkdValue := src.rkdValue
    dst.mulOp := src.mulOp
    dst.mulSign := src.mulSign
    dst.grWe := src.grWe
    dst.dest := src.dest
    dst.result := result
    dst.mulResult := mulResult
    dst.load := src.load
    dst.store := src.store
    dst.memSize := src.memSize
    dst.memSignExtended := src.memSignExtended
    dst.instLdEn := src.instLdEn
    dst.instStEn := src.instStEn
    dst.memAddr := src.memAddr
    dst.memData := memData
    dst.memPaddr := memPaddr
  }
}

/**
  * Four-lane oldest-first allocator. Slots 0..3 belong to Group A and slots
  * 4..7 belong to Group B. The allocator always emits a prefix mask, so a
  * blocked older instruction cannot be bypassed by a younger one.
  */
case class IssueScheduler4() extends Component {
  setDefinitionName("issue_scheduler4")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val candidateValid = in Bits(4 bits)
      val capability = in Vec(Bits(8 bits), 4)
      val memory = in Bits(4 bits)
      val serializing = in Bits(4 bits)
      val branch = in Bits(4 bits)
      // Prefix termination is a scheduling policy, independent of branch
      // metadata. Group A can speculatively carry one successor after a lane0
      // branch because EXE already cancels that successor on a misprediction.
      val prefixStop = in Bits(4 bits)
      val slotReady = in Bits(8 bits)
      val groupAEnable = in Bool()
      val groupBEnable = in Bool()
    }
    val output = new Bundle {
      val validMask = out Bits(4 bits)
      val issueSlot = out Vec(Bits(3 bits), 4)
      val issueSlotOnehot = out Vec(Bits(8 bits), 4)
      val memValid = out Bool()
      val memLane = out Bits(2 bits)
      val memMask = out Bits(4 bits)
      val branchLaneValid = out Bool()
      val branchLane = out Bits(2 bits)
    }
  }

  var usedSlots: Bits = B(0, 8 bits)
  var prefixBlocked: Bool = False
  var groupAMemIssued: Bool = False
  var groupBMemIssued: Bool = False
  var memValidOut: Bool = False
  var memLaneOut: Bits = B(0, 2 bits)
  var memMaskOut: Bits = B(0, 4 bits)
  var branchValidOut: Bool = False
  var branchLaneOut: Bits = B(0, 2 bits)

  io.output.validMask := B(0, 4 bits)

  for (lane <- 0 until 4) {
    val enabledGroupMask = Mux(io.input.groupAEnable, B(0x0f, 8 bits), B(0, 8 bits)) |
      Mux(io.input.groupBEnable, B(0xf0, 8 bits), B(0, 8 bits))
    val candidate = io.input.candidateValid(lane)
    val baseAvailable = io.input.capability(lane) & io.input.slotReady &
      ~usedSlots & enabledGroupMask
    val memoryGroupMask = Mux(groupBMemIssued, B(0, 4 bits), B(0xf, 4 bits)) ##
      Mux(groupAMemIssued, B(0, 4 bits), B(0xf, 4 bits))
    val available = Mux(io.input.memory(lane), baseAvailable & memoryGroupMask,
      baseAvailable)
    val hasSlot = available.orR
    val fire = candidate && !prefixBlocked && hasSlot
    val selected = Bits(8 bits)
    // Keep a lane1 memory operation in Group A when slot0 is free. If an
    // older memory operation already occupies Group A, prefer Group B's
    // dedicated MUL+AGU slot3 over its general ALU+AGU slot0. This leaves
    // slot0 available for a younger simple ALU instruction in the packet.
    val preferGroupBSlot3 = io.input.memory(lane) &&
      !available(3 downto 0).orR && available(7)
    selected := Mux(preferGroupBSlot3, B(0x80, 8 bits), Tools.firstOne(available))

    io.output.validMask(lane) := fire
    io.output.issueSlotOnehot(lane) := Mux(fire, selected, B(0, 8 bits))
    io.output.issueSlot(lane) := Mux(fire, Tools.encode(selected).asBits, B(0, 3 bits))

    val selectedFire = Mux(fire, selected, B(0, 8 bits))
    val memoryFire = fire && io.input.memory(lane)
    val groupAMemoryFire = memoryFire && selectedFire(3 downto 0).orR
    val groupBMemoryFire = memoryFire && selectedFire(7 downto 4).orR
    val branchFire = fire && io.input.branch(lane)
    usedSlots = usedSlots | selectedFire
    groupAMemIssued = groupAMemIssued | groupAMemoryFire
    groupBMemIssued = groupBMemIssued | groupBMemoryFire
    memValidOut = memValidOut | memoryFire
    memLaneOut = Mux(memoryFire, B(lane, 2 bits), memLaneOut)
    memMaskOut = memMaskOut | Mux(memoryFire, B(1 << lane, 4 bits), B(0, 4 bits))
    branchValidOut = branchValidOut | branchFire
    branchLaneOut = Mux(branchFire, B(lane, 2 bits), branchLaneOut)

    // A serializing instruction, an explicit policy stop, a resource conflict,
    // or a missing candidate terminates the prefix. The next lane cannot pass it.
    prefixBlocked = prefixBlocked | !candidate | (candidate && (!fire ||
      io.input.serializing(lane) || io.input.prefixStop(lane)))
  }

  io.output.memValid := memValidOut
  io.output.memLane := memLaneOut
  io.output.memMask := memMaskOut
  io.output.branchLaneValid := branchValidOut
  io.output.branchLane := branchLaneOut
}

/** One-entry packet register used as the migration boundary for each stage. */
class PacketStage4(definitionName: String) extends Component {
  setDefinitionName(definitionName)
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val flush = in Bool()
      val valid = in Bool()
      val packet = in(IssuePacket4())
      val outputReady = in Bool()
    }
    val output = new Bundle {
      val ready = out Bool()
      val valid = out Bool()
      val packet = out(IssuePacket4())
    }
  }

  val occupied = Reg(Bool()) init False
  val stored = Reg(IssuePacket4()).initZero()
  val ready = !occupied || io.input.outputReady

  when(io.input.flush) {
    occupied := False
  } elsewhen (ready) {
    occupied := io.input.valid
    when(io.input.valid) {
      stored := io.input.packet
    }
  }

  io.output.ready := ready
  io.output.valid := occupied
  io.output.packet := stored
}

case class IfIdPacket4() extends PacketStage4("if_id_packet4")
case class IdExePacket4() extends PacketStage4("id_exe_packet4")
case class MemWbPacket4() extends PacketStage4("mem_wb_packet4")
