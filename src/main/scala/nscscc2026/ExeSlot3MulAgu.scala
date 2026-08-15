package nscscc2026

import spinal.core._

/** Group B slot3: selectable multiply or address-generation capability. */
case class ExeSlot3MulAgu() extends Component {
  setDefinitionName("exe_slot3_mul_agu")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool()
      val mulEnable = in Bool()
      val mulSign = in Bool()
      val rjValue = in Bits(32 bits)
      val rkdValue = in Bits(32 bits)
      val addrSrc1 = in Bits(32 bits)
      val addrSrc2 = in Bits(32 bits)
      val storeData = in Bits(32 bits)
      val memSize = in Bits(2 bits)
      val loadOp = in Bool()
      val storeOp = in Bool()
      val reqEn = in Bool()
      val tlbsrch = in Bool()
      val csrVppn = in Bits(19 bits)
    }
    val output = new Bundle {
      val mulResult = out Bits(64 bits)
      val accessMem = out Bool()
      val dataAddr = out Bits(32 bits)
      val errorVa = out Bits(32 bits)
      val excpAle = out Bool()
      val dataValid = out Bool()
      val dataSize = out Bits(3 bits)
      val dataWstrb = out Bits(4 bits)
      val dataWdata = out Bits(32 bits)
    }
  }

  val mul = Mul()
  mul.io.input.enable := io.input.valid && io.input.mulEnable
  mul.io.input.mul_signed := io.input.mulSign
  mul.io.input.x := io.input.rjValue
  mul.io.input.y := io.input.rkdValue

  val agu = Agu()
  agu.io.input.addr_src1 := io.input.addrSrc1
  agu.io.input.addr_src2 := io.input.addrSrc2
  agu.io.input.store_data := io.input.storeData
  agu.io.input.mem_size := io.input.memSize
  agu.io.input.load_op := io.input.loadOp
  agu.io.input.store_op := io.input.storeOp
  agu.io.input.tlbsrch := io.input.tlbsrch
  agu.io.input.csr_vppn := io.input.csrVppn
  agu.io.input.req_en := io.input.valid && io.input.reqEn

  io.output.mulResult := mul.io.output.result
  io.output.accessMem := agu.io.output.access_mem
  io.output.dataAddr := agu.io.output.addr
  io.output.errorVa := agu.io.output.error_va
  io.output.excpAle := agu.io.output.excp_ale
  io.output.dataValid := agu.io.output.data_valid
  io.output.dataSize := agu.io.output.data_size
  io.output.dataWstrb := agu.io.output.data_wstrb
  io.output.dataWdata := agu.io.output.data_wdata
}

/** Group B executes only packet lanes 2 and 3. */
case class ExecutionClusterB() extends Component {
  setDefinitionName("execution_cluster_b")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val packet = in(IssuePacket4())
      val validMask = in Bits(4 bits)
      val advance = in Bool()
      val flush = in Bool()
      val csrVppn = in Bits(19 bits)
    }
    val output = new Bundle {
      val laneResult = out Vec(Bits(32 bits), 2)
      val laneMulResult = out Vec(Bits(64 bits), 2)
      val laneExcpAle = out Bits(2 bits)
      val lane1ExcpAle = out Bool()
      val mulWait = out Bool()
      val divWait = out Bool()
      val dataValid = out Bool()
      val dataLane = out Bits(2 bits)
      val dataOp = out Bool()
      val dataAddr = out Bits(32 bits)
      val dataSize = out Bits(3 bits)
      val dataWstrb = out Bits(4 bits)
      val dataWdata = out Bits(32 bits)
      val errorVa = out Bits(32 bits)
    }
  }

  val lane1 = io.input.packet.lanes(1)
  val lane2 = io.input.packet.lanes(2)
  val lane3 = io.input.packet.lanes(3)
  def selected(lane: Int, slot: Int): Bool = io.input.validMask(lane) &&
    io.input.packet.lanes(lane).issueSlotValid &&
    (io.input.packet.lanes(lane).issueSlot === B(slot, 3 bits))

  val lane1Slot0 = selected(1, 4)
  val lane1Slot3 = selected(1, 7)
  val lane2Slot0 = selected(2, 4)
  val lane3Slot0 = selected(3, 4)
  val lane2Slot1 = selected(2, 5)
  val lane3Slot1 = selected(3, 5)
  val lane2Slot2 = selected(2, 6)
  val lane3Slot2 = selected(3, 6)
  val lane2Slot3 = selected(2, 7)
  val lane3Slot3 = selected(3, 7)

  def owner(lane3Owns: Bool, field2: Bits, field3: Bits): Bits =
    Mux(lane3Owns, field3, field2)
  def memoryOwner(lane1Owns: Bool, lane3Owns: Bool, field1: Bits,
                  field2: Bits, field3: Bits): Bits =
    Mux(lane1Owns, field1, Mux(lane3Owns, field3, field2))

  val slot0Owner1 = lane1Slot0
  val slot0Owner3 = lane3Slot0
  val slot0 = ExeSlot0()
  slot0.io.input.exe_alu_op := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.aluOp, lane2.aluOp, lane3.aluOp)
  slot0.io.input.exe_src1_is_pc := False
  slot0.io.input.exe_src2_is_imm := True
  slot0.io.input.exe_src2_is_4 := False
  slot0.io.input.exe_res_from_csr := False
  slot0.io.input.exe_csr_mask := False
  slot0.io.input.exe_csr_data := B(0, 32 bits)
  slot0.io.input.exe_imm := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.src2, lane2.src2, lane3.src2)
  slot0.io.input.exe_rj_value := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.src1, lane2.src1, lane3.src1)
  slot0.io.input.exe_rkd_value := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.rkdValue, lane2.rkdValue, lane3.rkdValue)
  slot0.io.input.exe_pc := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.pc, lane2.pc, lane3.pc)
  slot0.io.input.exe_mem_size := memoryOwner(slot0Owner1, slot0Owner3,
    lane1.memSize, lane2.memSize, lane3.memSize)
  slot0.io.input.exe_load_op := Mux(slot0Owner1, lane1.load,
    Mux(slot0Owner3, lane3.load, lane2.load))
  slot0.io.input.exe_store_op := Mux(slot0Owner1, lane1.store,
    Mux(slot0Owner3, lane3.store, lane2.store))
  slot0.io.input.exe_tlbsrch := False
  slot0.io.input.csr_vppn := io.input.csrVppn
  slot0.io.input.agu_req_en := lane1Slot0 || lane2Slot0 || lane3Slot0

  val slot1Owner3 = lane3Slot1
  val slot1 = ExeSlot1()
  val slot1MulSelected = (lane2Slot1 && lane2.mulOp(1 downto 0).orR) ||
    (lane3Slot1 && lane3.mulOp(1 downto 0).orR)
  val slot1MulIssued = Reg(Bool()) init False
  val slot1MulStart = slot1MulSelected && !slot1MulIssued
  slot1.io.input.exe_advance := slot1MulStart
  slot1.io.input.exe_slot1_alu_op := owner(slot1Owner3, lane2.aluOp, lane3.aluOp)
  slot1.io.input.exe_slot1_src1 := owner(slot1Owner3, lane2.src1, lane3.src1)
  slot1.io.input.exe_slot1_src2 := owner(slot1Owner3, lane2.src2, lane3.src2)
  slot1.io.input.exe_mul_div_sign := Mux(slot1Owner3, lane3.mulSign, lane2.mulSign)
  slot1.io.input.exe_rj_value := owner(slot1Owner3, lane2.rjValue, lane3.rjValue)
  slot1.io.input.exe_rkd_value := owner(slot1Owner3, lane2.rkdValue, lane3.rkdValue)

  val slot2Owner3 = lane3Slot2
  val slot2 = ExeSlot2()
  val divIssued = Reg(Bool()) init False
  val divDone = Reg(Bool()) init False
  val divResultHold = Reg(Bits(32 bits)) init 0
  val modResultHold = Reg(Bits(32 bits)) init 0
  val divSelected = lane2Slot2 || lane3Slot2
  slot2.io.input.flush := io.input.flush
  slot2.io.input.exe_valid := divSelected && !divIssued && !divDone
  slot2.io.input.exe_mul_div_op := owner(slot2Owner3, lane2.mulOp, lane3.mulOp)
  slot2.io.input.exe_mul_div_sign := Mux(slot2Owner3, lane3.mulSign, lane2.mulSign)
  slot2.io.input.exe_rj_value := owner(slot2Owner3, lane2.rjValue, lane3.rjValue)
  slot2.io.input.exe_rkd_value := owner(slot2Owner3, lane2.rkdValue, lane3.rkdValue)
  when(io.input.flush || io.input.advance) {
    divIssued := False
    divDone := False
  } otherwise {
    when(slot2.io.output.div_accept) {
      divIssued := True
    }
    when(slot2.io.output.div_complete) {
      divDone := True
      divResultHold := slot2.io.output.div_result
      modResultHold := slot2.io.output.mod_result
    }
  }
  val divResult = Mux(divDone, divResultHold, slot2.io.output.div_result)
  val modResult = Mux(divDone, modResultHold, slot2.io.output.mod_result)
  io.output.divWait := divSelected && !divDone && !slot2.io.output.div_complete

  val slot3Owner1 = lane1Slot3
  val slot3Owner3 = lane3Slot3
  val slot3 = ExeSlot3MulAgu()
  val slot3MulSelected = (lane2Slot3 && lane2.mulOp(1 downto 0).orR) ||
    (lane3Slot3 && lane3.mulOp(1 downto 0).orR)
  val slot3MulIssued = Reg(Bool()) init False
  val slot3MulStart = slot3MulSelected && !slot3MulIssued
  slot3.io.input.valid := lane1Slot3 || lane2Slot3 || lane3Slot3
  slot3.io.input.mulEnable := slot3MulStart
  slot3.io.input.mulSign := Mux(slot3Owner3, lane3.mulSign, lane2.mulSign)
  slot3.io.input.rjValue := owner(slot3Owner3, lane2.rjValue, lane3.rjValue)
  slot3.io.input.rkdValue := owner(slot3Owner3, lane2.rkdValue, lane3.rkdValue)
  slot3.io.input.addrSrc1 := memoryOwner(slot3Owner1, slot3Owner3,
    lane1.src1, lane2.src1, lane3.src1)
  slot3.io.input.addrSrc2 := memoryOwner(slot3Owner1, slot3Owner3,
    lane1.src2, lane2.src2, lane3.src2)
  slot3.io.input.storeData := memoryOwner(slot3Owner1, slot3Owner3,
    lane1.rkdValue, lane2.rkdValue, lane3.rkdValue)
  slot3.io.input.memSize := memoryOwner(slot3Owner1, slot3Owner3,
    lane1.memSize, lane2.memSize, lane3.memSize)
  slot3.io.input.loadOp := Mux(slot3Owner1, lane1.load,
    Mux(slot3Owner3, lane3.load, lane2.load))
  slot3.io.input.storeOp := Mux(slot3Owner1, lane1.store,
    Mux(slot3Owner3, lane3.store, lane2.store))
  slot3.io.input.reqEn := True
  slot3.io.input.tlbsrch := False
  slot3.io.input.csrVppn := io.input.csrVppn

  when(io.input.flush || io.input.advance) {
    slot1MulIssued := False
    slot3MulIssued := False
  } otherwise {
    when(slot1MulStart) {
      slot1MulIssued := True
    }
    when(slot3MulStart) {
      slot3MulIssued := True
    }
  }
  io.output.mulWait := (slot1MulSelected && !slot1MulIssued) ||
    (slot3MulSelected && !slot3MulIssued)

  val lane2DivResult = Mux(lane2.mulOp(2), divResult, modResult)
  val lane3DivResult = Mux(lane3.mulOp(2), divResult, modResult)
  io.output.laneResult(0) := Mux(lane2Slot0, slot0.io.output.exe_result,
    Mux(lane2Slot1, slot1.io.output.alu_result,
      Mux(lane2Slot2, lane2DivResult, B(0, 32 bits))))
  io.output.laneResult(1) := Mux(lane3Slot0, slot0.io.output.exe_result,
    Mux(lane3Slot1, slot1.io.output.alu_result,
      Mux(lane3Slot2, lane3DivResult, B(0, 32 bits))))
  io.output.laneMulResult(0) := Mux(lane2Slot1, slot1.io.output.mul_result,
    Mux(lane2Slot3, slot3.io.output.mulResult, B(0, 64 bits)))
  io.output.laneMulResult(1) := Mux(lane3Slot1, slot1.io.output.mul_result,
    Mux(lane3Slot3, slot3.io.output.mulResult, B(0, 64 bits)))
  io.output.laneExcpAle(0) := lane2Slot0 && slot0.io.output.excp_ale ||
    lane2Slot3 && slot3.io.output.excpAle
  io.output.laneExcpAle(1) := lane3Slot0 && slot0.io.output.excp_ale ||
    lane3Slot3 && slot3.io.output.excpAle
  io.output.lane1ExcpAle := lane1Slot0 && slot0.io.output.excp_ale ||
    lane1Slot3 && slot3.io.output.excpAle

  val slot0Mem = (lane1Slot0 || lane2Slot0 || lane3Slot0) && slot0.io.output.access_mem
  val slot3Mem = (lane1Slot3 || lane2Slot3 || lane3Slot3) && slot3.io.output.accessMem
  io.output.dataValid := Mux(slot0Mem, slot0.io.output.data_valid,
    Mux(slot3Mem, slot3.io.output.dataValid, False))
  io.output.dataLane := Mux(slot0Mem,
    Mux(lane1Slot0, B(1, 2 bits), Mux(lane3Slot0, B(3, 2 bits), B(2, 2 bits))),
    Mux(lane1Slot3, B(1, 2 bits), Mux(lane3Slot3, B(3, 2 bits), B(2, 2 bits))))
  io.output.dataOp := Mux(slot0Mem,
    Mux(slot0Owner1, lane1.store, Mux(slot0Owner3, lane3.store, lane2.store)),
    Mux(slot3Owner1, lane1.store, Mux(slot3Owner3, lane3.store, lane2.store)))
  io.output.dataAddr := Mux(slot0Mem, slot0.io.output.data_addr, slot3.io.output.dataAddr)
  io.output.dataSize := Mux(slot0Mem, slot0.io.output.data_size, slot3.io.output.dataSize)
  io.output.dataWstrb := Mux(slot0Mem, slot0.io.output.data_wstrb, slot3.io.output.dataWstrb)
  io.output.dataWdata := Mux(slot0Mem, slot0.io.output.data_wdata, slot3.io.output.dataWdata)
  io.output.errorVa := Mux(slot0Mem, slot0.io.output.error_va, slot3.io.output.errorVa)
}
