package nscscc2026

import spinal.core._

case class DCacheRequestPayload() extends Bundle {
  val lane = Bits(2 bits)
  val packetId = Bits(2 bits)
  val op = Bool()
  val size = Bits(3 bits)
  val index = Bits(CacheConfig.IndexWidth bits)
  val tag = Bits(CacheConfig.TagWidth bits)
  val offset = Bits(4 bits)
  val vaddr = Bits(32 bits)
  val wstrb = Bits(4 bits)
  val wdata = Bits(32 bits)
  val uncache = Bool()
  val dcacop = Bool()
  val cacopMode = Bits(2 bits)
  val preld = Bool()
  val tlbCancel = Bool()
  val scCancel = Bool()
  val translationValid = Bool()
}

case class DCacheL0Request() extends Bundle {
  val lane = Bits(2 bits)
  val packetId = Bits(2 bits)
  val hasOlder = Bool()
  val op = Bool()
  val size = Bits(3 bits)
  val vaddr = Bits(32 bits)
  val wstrb = Bits(4 bits)
  val wdata = Bits(32 bits)
  val dcacop = Bool()
  val cacopMode = Bits(2 bits)
  val preld = Bool()
}

/** Packet-facing L0: atomically accepts up to two ordered requests and emits
  * one request per cycle to the single data translation/cache path. */
case class DCacheL0RequestQueue() extends Component {
  setDefinitionName("dcache_l0_request_queue")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val flush = in Bool()
      val packetValid = in Bool()
      val validMask = in Bits(2 bits)
      val requests = in Vec(DCacheL0Request(), 2)
      val dequeueReady = in Bool()
    }
    val output = new Bundle {
      val enqueueReady = out Bool()
      val dequeueValid = out Bool()
      val request = out(DCacheL0Request())
      val empty = out Bool()
    }
  }

  private val Depth = 4
  private val PointerWidth = log2Up(Depth)
  private val CountWidth = log2Up(Depth + 1)
  val entries = Vec.fill(Depth)(Reg(DCacheL0Request()).initZero())
  val readPointer = Reg(UInt(PointerWidth bits)) init 0
  val writePointer = Reg(UInt(PointerWidth bits)) init 0
  val count = Reg(UInt(CountWidth bits)) init 0

  val requestedCount = UInt(2 bits)
  requestedCount := io.input.validMask(0).asUInt.resize(2) +
    io.input.validMask(1).asUInt.resize(2)
  val queueNonEmpty = count =/= 0
  val queuedDequeueFire = queueNonEmpty && io.input.dequeueReady
  val bypassValid = !queueNonEmpty && io.input.packetValid && requestedCount.orR
  val bypassFire = bypassValid && io.input.dequeueReady
  val storedRequestCount = requestedCount - bypassFire.asUInt.resize(2)
  val availableCount = U(Depth, CountWidth bits) - count +
    queuedDequeueFire.asUInt.resize(CountWidth)
  io.output.enqueueReady := availableCount >= storedRequestCount.resize(CountWidth)
  val enqueueFire = io.input.packetValid && io.output.enqueueReady && requestedCount.orR

  // Preserve the old single-request latency: on an empty L0, request 0 goes
  // directly to translation/DCache and only a second request is retained.
  io.output.dequeueValid := queueNonEmpty || bypassValid
  io.output.request := entries(readPointer)
  when(!queueNonEmpty) {
    io.output.request := io.input.requests(1)
    when(io.input.validMask(0)) {
      io.output.request := io.input.requests(0)
    }
  }
  io.output.empty := !queueNonEmpty

  when(io.input.flush) {
    readPointer := 0
    writePointer := 0
    count := 0
  } otherwise {
    when(enqueueFire) {
      when(bypassFire) {
        when(requestedCount === 2) {
          entries(writePointer) := io.input.requests(1)
        }
      } otherwise {
        when(io.input.validMask(0)) {
          entries(writePointer) := io.input.requests(0)
        }
        when(io.input.validMask(1)) {
          entries((writePointer + io.input.validMask(0).asUInt.resize(PointerWidth)).resized) :=
            io.input.requests(1)
        }
      }
      writePointer := (writePointer + storedRequestCount.resize(PointerWidth)).resized
    }
    when(queuedDequeueFire) {
      readPointer := (readPointer + 1).resized
    }
    count := (count + Mux(enqueueFire, storedRequestCount.resize(CountWidth),
      U(0, CountWidth bits)) - queuedDequeueFire.asUInt.resize(CountWidth)).resized
  }
}

/** Keeps the lane/packet identity aligned with the in-order DCache response. */
case class DCacheResponseTagQueue() extends Component {
  setDefinitionName("dcache_response_tag_queue")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val enqueue = in Bool()
      val lane = in Bits(2 bits)
      val packetId = in Bits(2 bits)
      val dequeue = in Bool()
    }
    val output = new Bundle {
      val valid = out Bool()
      val lane = out Bits(2 bits)
      val packetId = out Bits(2 bits)
    }
  }

  private val Depth = 4
  private val PointerWidth = log2Up(Depth)
  private val CountWidth = log2Up(Depth + 1)
  val lanes = Vec.fill(Depth)(Reg(Bits(2 bits)) init 0)
  val packetIds = Vec.fill(Depth)(Reg(Bits(2 bits)) init 0)
  val readPointer = Reg(UInt(PointerWidth bits)) init 0
  val writePointer = Reg(UInt(PointerWidth bits)) init 0
  val count = Reg(UInt(CountWidth bits)) init 0
  val dequeueFire = io.input.dequeue && (count =/= 0)

  when(io.input.enqueue) {
    lanes(writePointer) := io.input.lane
    packetIds(writePointer) := io.input.packetId
    writePointer := (writePointer + 1).resized
  }
  when(dequeueFire) {
    readPointer := (readPointer + 1).resized
  }
  switch(dequeueFire ## io.input.enqueue) {
    is(B"2'b01") { count := count + 1 }
    is(B"2'b10") { count := count - 1 }
  }

  io.output.valid := count =/= 0
  io.output.lane := lanes(readPointer)
  io.output.packetId := packetIds(readPointer)
}

case class DCacheRequestQueue() extends Component {
  setDefinitionName("dcache_request_queue")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool()
      val lane = in Bits(2 bits)
      val packetId = in Bits(2 bits)
      val op = in Bool()
      val size = in Bits (3 bits)
      val index = in Bits (CacheConfig.IndexWidth bits)
      val offset = in Bits (4 bits)
      val vaddr = in Bits (32 bits)
      val wstrb = in Bits (4 bits)
      val wdata = in Bits (32 bits)
      val dcacop = in Bool()
      val cacopMode = in Bits (2 bits)
      val preld = in Bool()

      // The registered DTLB result belongs to the request accepted one cycle ago.
      val translationTag = in Bits (CacheConfig.TagWidth bits)
      val translationUncache = in Bool()
      val translationTlbCancel = in Bool()
      val translationScCancel = in Bool()

      val dequeueReady = in Bool()
    }

    val output = new Bundle {
      val enqueueReady = out Bool()
      val dequeueValid = out Bool()
      val empty = out Bool()
      val translationStored = out Bool()
      val lane = out Bits(2 bits)
      val packetId = out Bits(2 bits)

      val op = out Bool()
      val size = out Bits (3 bits)
      val index = out Bits (CacheConfig.IndexWidth bits)
      val tag = out Bits (CacheConfig.TagWidth bits)
      val offset = out Bits (4 bits)
      val vaddr = out Bits (32 bits)
      val wstrb = out Bits (4 bits)
      val wdata = out Bits (32 bits)
      val uncache = out Bool()
      val dcacop = out Bool()
      val cacopMode = out Bits (2 bits)
      val preld = out Bool()
      val tlbCancel = out Bool()
      val scCancel = out Bool()
    }
  }

  private val Depth = 2
  private val PointerWidth = log2Up(Depth)
  private val CountWidth = log2Up(Depth + 1)

  val entries = Vec.fill(Depth)(Reg(DCacheRequestPayload()).initZero())
  val readPointerLookup = Reg(UInt(PointerWidth bits)) init 0
  val readPointerPayload = Reg(UInt(PointerWidth bits)) init 0
  val readPointerBypass = Reg(UInt(PointerWidth bits)) init 0
  val writePointer = Reg(UInt(PointerWidth bits)) init 0
  val count = Reg(UInt(CountWidth bits)) init 0
  Seq(readPointerLookup, readPointerPayload, readPointerBypass).foreach(
    _.addAttribute("max_fanout", "32"))

  // DTLB/MMU metadata returns one cycle after enqueue. Remember exactly which
  // slot owns that result so back-to-back requests remain aligned.
  val translationCaptureValid = Reg(Bool()) init False
  val translationCaptureSlot = Reg(UInt(PointerWidth bits)) init 0

  // Keep the queue-update and head-bypass consumers on separate local nets.
  // This preserves the one-cycle translation bypass while giving Vivado two
  // bounded-fanout physical drivers instead of routing one control net through
  // both the metadata and DCache request cones.
  val translationCaptureValidEntries = Bool()
  val translationCaptureValidBypass = Bool()
  val translationCaptureSlotEntries = UInt(PointerWidth bits)
  val translationCaptureSlotBypass = UInt(PointerWidth bits)
  translationCaptureValidEntries := translationCaptureValid
  translationCaptureValidBypass := translationCaptureValid
  translationCaptureSlotEntries := translationCaptureSlot
  translationCaptureSlotBypass := translationCaptureSlot
  Seq(translationCaptureValidEntries, translationCaptureValidBypass,
    translationCaptureSlotEntries, translationCaptureSlotBypass).foreach { signal =>
    signal.addAttribute("keep", "true")
    signal.addAttribute("max_fanout", "16")
  }

  val lookupIndex = Bits(CacheConfig.IndexWidth bits)
  val lookupTag = Bits(CacheConfig.TagWidth bits)
  val lookupOffset = Bits(4 bits)
  val lookupVaddr = Bits(32 bits)
  val lookupUncache = Bool()
  val lookupTlbCancel = Bool()
  val lookupScCancel = Bool()
  val lookupTranslationValid = Bool()
  lookupIndex := entries(0).index
  lookupTag := entries(0).tag
  lookupOffset := entries(0).offset
  lookupVaddr := entries(0).vaddr
  lookupUncache := entries(0).uncache
  lookupTlbCancel := entries(0).tlbCancel
  lookupScCancel := entries(0).scCancel
  lookupTranslationValid := entries(0).translationValid
  when(readPointerLookup === 1) {
    lookupIndex := entries(1).index
    lookupTag := entries(1).tag
    lookupOffset := entries(1).offset
    lookupVaddr := entries(1).vaddr
    lookupUncache := entries(1).uncache
    lookupTlbCancel := entries(1).tlbCancel
    lookupScCancel := entries(1).scCancel
    lookupTranslationValid := entries(1).translationValid
  }

  val payloadOp = Bool()
  val payloadLane = Bits(2 bits)
  val payloadPacketId = Bits(2 bits)
  val payloadSize = Bits(3 bits)
  val payloadWstrb = Bits(4 bits)
  val payloadWdata = Bits(32 bits)
  val payloadDcacop = Bool()
  val payloadCacopMode = Bits(2 bits)
  val payloadPreld = Bool()
  payloadOp := entries(0).op
  payloadLane := entries(0).lane
  payloadPacketId := entries(0).packetId
  payloadSize := entries(0).size
  payloadWstrb := entries(0).wstrb
  payloadWdata := entries(0).wdata
  payloadDcacop := entries(0).dcacop
  payloadCacopMode := entries(0).cacopMode
  payloadPreld := entries(0).preld
  when(readPointerPayload === 1) {
    payloadOp := entries(1).op
    payloadLane := entries(1).lane
    payloadPacketId := entries(1).packetId
    payloadSize := entries(1).size
    payloadWstrb := entries(1).wstrb
    payloadWdata := entries(1).wdata
    payloadDcacop := entries(1).dcacop
    payloadCacopMode := entries(1).cacopMode
    payloadPreld := entries(1).preld
  }

  val inputFire = io.input.valid && io.output.enqueueReady
  val translationHeadBypass = translationCaptureValidBypass &&
    (translationCaptureSlotBypass === readPointerBypass)
  val queuedDequeueValid = (count =/= 0) && (lookupTranslationValid || translationHeadBypass)
  val queuedDequeueFire = queuedDequeueValid && io.input.dequeueReady
  val directBypass = count === 0
  val directBypassFire = directBypass && inputFire && io.input.dequeueReady
  val enqueueFire = inputFire && !directBypassFire

  io.output.enqueueReady := count =/= U(Depth, CountWidth bits)
  // An empty queue is fall-through: DCache starts its SRAM lookup in the same
  // cycle as EXE issues the request, then consumes the live MMU result next
  // cycle. Requests retained in the FIFO carry their stored translation.
  io.output.dequeueValid := queuedDequeueValid || (directBypass && io.input.valid)
  io.output.empty := count === 0
  io.output.translationStored := !directBypass

  io.output.op := Mux(directBypass, io.input.op, payloadOp)
  io.output.lane := Mux(directBypass, io.input.lane, payloadLane)
  io.output.packetId := Mux(directBypass, io.input.packetId, payloadPacketId)
  io.output.size := Mux(directBypass, io.input.size, payloadSize)
  io.output.index := Mux(directBypass, io.input.index, lookupIndex)
  io.output.tag := Mux(directBypass, io.input.translationTag,
    Mux(translationHeadBypass, io.input.translationTag, lookupTag))
  io.output.offset := Mux(directBypass, io.input.offset, lookupOffset)
  io.output.vaddr := Mux(directBypass, io.input.vaddr, lookupVaddr)
  io.output.wstrb := Mux(directBypass, io.input.wstrb, payloadWstrb)
  io.output.wdata := Mux(directBypass, io.input.wdata, payloadWdata)
  io.output.uncache := Mux(directBypass, io.input.translationUncache,
    Mux(translationHeadBypass, io.input.translationUncache, lookupUncache))
  io.output.dcacop := Mux(directBypass, io.input.dcacop, payloadDcacop)
  io.output.cacopMode := Mux(directBypass, io.input.cacopMode, payloadCacopMode)
  io.output.preld := Mux(directBypass, io.input.preld, payloadPreld)
  io.output.tlbCancel := Mux(directBypass, io.input.translationTlbCancel,
    Mux(translationHeadBypass, io.input.translationTlbCancel, lookupTlbCancel))
  io.output.scCancel := Mux(directBypass, io.input.translationScCancel,
    Mux(translationHeadBypass, io.input.translationScCancel, lookupScCancel))

  for (slot <- 0 until Depth) {
    when(enqueueFire && (writePointer === slot)) {
      entries(slot).lane := io.input.lane
      entries(slot).packetId := io.input.packetId
      entries(slot).op := io.input.op
      entries(slot).size := io.input.size
      entries(slot).index := io.input.index
      entries(slot).tag := 0
      entries(slot).offset := io.input.offset
      entries(slot).vaddr := io.input.vaddr
      entries(slot).wstrb := io.input.wstrb
      entries(slot).wdata := io.input.wdata
      entries(slot).uncache := False
      entries(slot).dcacop := io.input.dcacop
      entries(slot).cacopMode := io.input.cacopMode
      entries(slot).preld := io.input.preld
      entries(slot).tlbCancel := False
      entries(slot).scCancel := False
      entries(slot).translationValid := False
    }

    when(translationCaptureValidEntries && (translationCaptureSlotEntries === slot)) {
      entries(slot).tag := io.input.translationTag
      entries(slot).uncache := io.input.translationUncache
      entries(slot).tlbCancel := io.input.translationTlbCancel
      entries(slot).scCancel := io.input.translationScCancel
      entries(slot).translationValid := True
    }
  }

  translationCaptureValid := enqueueFire
  when(enqueueFire) {
    translationCaptureSlot := writePointer
    writePointer := writePointer + 1
  }

  when(queuedDequeueFire) {
    readPointerLookup := readPointerLookup + 1
    readPointerPayload := readPointerPayload + 1
    readPointerBypass := readPointerBypass + 1
  }

  switch(queuedDequeueFire ## enqueueFire) {
    is(B"2'b01") { count := count + 1 }
    is(B"2'b10") { count := count - 1 }
  }
}
