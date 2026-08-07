package nscscc2026

import spinal.core._

case class DCacheRequestPayload() extends Bundle {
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

case class DCacheRequestQueue() extends Component {
  setDefinitionName("dcache_request_queue")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool()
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
  val readPointer = Reg(UInt(PointerWidth bits)) init 0
  val writePointer = Reg(UInt(PointerWidth bits)) init 0
  val count = Reg(UInt(CountWidth bits)) init 0

  // DTLB/MMU metadata returns one cycle after enqueue. Remember exactly which
  // slot owns that result so back-to-back requests remain aligned.
  val translationCaptureValid = Reg(Bool()) init False
  val translationCaptureSlot = Reg(UInt(PointerWidth bits)) init 0

  val head = DCacheRequestPayload()
  head := entries(0)
  when(readPointer === 1) {
    head := entries(1)
  }

  val inputFire = io.input.valid && io.output.enqueueReady
  val translationHeadBypass = translationCaptureValid && (translationCaptureSlot === readPointer)
  val queuedDequeueValid = (count =/= 0) && (head.translationValid || translationHeadBypass)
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

  io.output.op := Mux(directBypass, io.input.op, head.op)
  io.output.size := Mux(directBypass, io.input.size, head.size)
  io.output.index := Mux(directBypass, io.input.index, head.index)
  io.output.tag := Mux(directBypass, io.input.translationTag,
    Mux(translationHeadBypass, io.input.translationTag, head.tag))
  io.output.offset := Mux(directBypass, io.input.offset, head.offset)
  io.output.vaddr := Mux(directBypass, io.input.vaddr, head.vaddr)
  io.output.wstrb := Mux(directBypass, io.input.wstrb, head.wstrb)
  io.output.wdata := Mux(directBypass, io.input.wdata, head.wdata)
  io.output.uncache := Mux(directBypass, io.input.translationUncache,
    Mux(translationHeadBypass, io.input.translationUncache, head.uncache))
  io.output.dcacop := Mux(directBypass, io.input.dcacop, head.dcacop)
  io.output.cacopMode := Mux(directBypass, io.input.cacopMode, head.cacopMode)
  io.output.preld := Mux(directBypass, io.input.preld, head.preld)
  io.output.tlbCancel := Mux(directBypass, io.input.translationTlbCancel,
    Mux(translationHeadBypass, io.input.translationTlbCancel, head.tlbCancel))
  io.output.scCancel := Mux(directBypass, io.input.translationScCancel,
    Mux(translationHeadBypass, io.input.translationScCancel, head.scCancel))

  for (slot <- 0 until Depth) {
    when(enqueueFire && (writePointer === slot)) {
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

    when(translationCaptureValid && (translationCaptureSlot === slot)) {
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
    readPointer := readPointer + 1
  }

  switch(queuedDequeueFire ## enqueueFire) {
    is(B"2'b01") { count := count + 1 }
    is(B"2'b10") { count := count - 1 }
  }
}
