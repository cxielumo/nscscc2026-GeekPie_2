package nscscc2026

import spinal.core._

/** Payload held by one entry of the ID -> EXE elastic buffer. */
class IdToExePayload extends Bundle {
  val exe_packet = IssuePacket4()
  val exe_btb_target = Bits(32 bits)
  val exe_btb_index = Bits(CpuDefs.BTB_INDEX_WD bits)
  val exe_btb_taken = Bool()
  val exe_btb_en = Bool()
  val exe_bru_op = Bits(CpuDefs.BRU_OP_WD bits)
  val exe_csr_rstat_en = Bool()
  val exe_inst_st_en = Bits(8 bits)
  val exe_inst_ld_en = Bits(8 bits)
  val exe_cnt_inst = Bool()
  val exe_timer_64 = Bits(64 bits)
  val exe_inst = Bits(32 bits)
  val exe_idle = Bool()
  val exe_preld = Bool()
  val exe_cacop = Bool()
  val exe_mem_sign_exted = Bool()
  val exe_invtlb = Bool()
  val exe_tlbrd = Bool()
  val exe_refetch = Bool()
  val exe_tlbfill = Bool()
  val exe_tlbwr = Bool()
  val exe_tlbsrch = Bool()
  val exe_sc_w = Bool()
  val exe_ll_w = Bool()
  val exe_excp_num = Bits(9 bits)
  val exe_csr_mask = Bool()
  val exe_csr_we = Bool()
  val exe_csr_idx = Bits(14 bits)
  val exe_res_from_csr = Bool()
  val exe_csr_data = Bits(32 bits)
  val exe_ertn = Bool()
  val exe_excp = Bool()
  val exe_mem_size = Bits(2 bits)
  val exe_mul_div_op = Bits(4 bits)
  val exe_mul_div_sign = Bool()
  val exe_alu_op = Bits(14 bits)
  val exe_load_op = Bool()
  val exe_src1_is_pc = Bool()
  val exe_src2_is_imm = Bool()
  val exe_src2_is_4 = Bool()
  val exe_gr_we = Bool()
  val exe_store_op = Bool()
  val exe_dest = Bits(5 bits)
  val exe_imm = Bits(32 bits)
  val exe_rj_value = Bits(32 bits)
  val exe_rkd_value = Bits(32 bits)
  val exe_pc = Bits(32 bits)
  val exe_issue_slot = Bits(CpuDefs.ISSUE_SLOT_WD bits)
  val exe_slot1_valid = Bool()
  val exe_slot1_issue_slot = Bits(CpuDefs.ISSUE_SLOT_WD bits)
  val exe_slot1_alu_op = Bits(14 bits)
  val exe_slot1_src1 = Bits(32 bits)
  val exe_slot1_src2 = Bits(32 bits)
  val exe_slot1_imm = Bits(32 bits)
  val exe_slot1_rj_value = Bits(32 bits)
  val exe_slot1_rkd_value = Bits(32 bits)
  val exe_slot1_mul_op = Bits(4 bits)
  val exe_slot1_mul_sign = Bool()
  val exe_slot1_gr_we = Bool()
  val exe_slot1_dest = Bits(5 bits)
  val exe_slot1_inst = Bits(32 bits)
  val exe_slot1_pc = Bits(32 bits)
  val exe_slot1_btb_target = Bits(32 bits)
  val exe_slot1_btb_index = Bits(CpuDefs.BTB_INDEX_WD bits)
  val exe_slot1_btb_taken = Bool()
  val exe_slot1_btb_en = Bool()
  val exe_slot1_bru_op = Bits(CpuDefs.BRU_OP_WD bits)
  val exe_slot1_mem_sign_exted = Bool()
  val exe_slot1_mem_size = Bits(2 bits)
  val exe_slot1_load_op = Bool()
  val exe_slot1_store_op = Bool()
  val exe_slot1_src1_is_pc = Bool()
  val exe_slot1_src2_is_imm = Bool()
  val exe_slot1_src2_is_4 = Bool()
  val exe_slot1_inst_ld_en = Bits(8 bits)
  val exe_slot1_inst_st_en = Bits(8 bits)
}

class IdToExeStoredPayload extends IdToExePayload {
  val exe_issue_slot_decoded = Bits(4 bits)
  val exe_slot1_issue_slot_decoded = Bits(4 bits)
}

case class IdToExeInput() extends IdToExePayload {
  val flush = Bool()
  val kill_younger = Bool()
  val output_ready = Bool()
  val id_to_exe_valid = Bool()
}

case class IdToExeOutput() extends IdToExePayload {
  val id_to_exe_ready = Bool()
  val exe_valid = Bool()
  val pending_writes = Bits(CpuDefs.ID_TO_EXE_PENDING_WRITES_WD bits)
  val exe_issue_slot_decoded = Bits(4 bits)
  val exe_slot1_issue_slot_decoded = Bits(4 bits)
}

case class IdToExeReg() extends Component {
  val io = new Bundle {
    val input = in(IdToExeInput())
    val output = out(IdToExeOutput())
  }

  private val Depth = CpuDefs.ID_TO_EXE_DEPTH
  require(Depth == 2, "IdToExeReg uses a two-bank circular queue")
  private val entries = Vec.fill(Depth)(Reg(new IdToExeStoredPayload).initZero())
  private val readBank = Reg(Bool()) init False
  private val writeBank = Reg(Bool()) init False
  private val headValid = Reg(Bool()) init False
  private val tailValid = Reg(Bool()) init False
  Seq(readBank, writeBank, headValid, tailValid).foreach(
    _.addAttribute("max_fanout", "32"))

  private def decodeIssueSlot(slot: Bits): Bits = {
    val decoded = Bits(4 bits)
    decoded := B(0, 4 bits)
    when(slot === B(CpuDefs.ISSUE_SLOT0, CpuDefs.ISSUE_SLOT_WD bits)) {
      decoded := B"4'b0001"
    } elsewhen(slot === B(CpuDefs.ISSUE_SLOT1, CpuDefs.ISSUE_SLOT_WD bits)) {
      decoded := B"4'b0010"
    } elsewhen(slot === B(CpuDefs.ISSUE_SLOT2, CpuDefs.ISSUE_SLOT_WD bits)) {
      decoded := B"4'b0100"
    } elsewhen(slot === B(CpuDefs.ISSUE_SLOT3, CpuDefs.ISSUE_SLOT_WD bits)) {
      decoded := B"4'b1000"
    }
    decoded
  }

  // Valid bits and bank pointers are the only queue state. Payloads are
  // sampled into the currently empty bank whenever the queue is not full;
  // id_to_exe_valid only commits that sample by advancing the write pointer.
  // This keeps the wide payload registers off the ID valid/forwarding cone.
  val queueEmpty = !headValid
  val queueFull  = tailValid
  val inputReady = !queueFull
  val inputFire  = io.input.id_to_exe_valid && inputReady
  val outputFire = !queueEmpty && io.input.output_ready

  when(inputReady) {
    when(writeBank) {
      capture(entries(1))
    } otherwise {
      capture(entries(0))
    }
  }

  val headEntry = new IdToExeStoredPayload
  headEntry := entries(0)
  when(readBank) {
    headEntry := entries(1)
  }

  io.output.id_to_exe_ready := inputReady
  io.output.exe_valid := headValid
  val outputPayload = new IdToExePayload
  outputPayload.assignSomeByName(headEntry)
  io.output.assignSomeByName(outputPayload)
  io.output.exe_issue_slot_decoded := headEntry.exe_issue_slot_decoded
  io.output.exe_slot1_issue_slot_decoded := headEntry.exe_slot1_issue_slot_decoded

  // With two banks, the non-head bank is the only queued younger group.
  val tailEntry = new IdToExeStoredPayload
  tailEntry := entries(1)
  when(readBank) {
    tailEntry := entries(0)
  }
  val pendingValid = queueFull
  val lane0Write = pendingValid && tailEntry.exe_gr_we &&
    (tailEntry.exe_dest =/= B(0, 5 bits))
  val lane1Write = pendingValid && tailEntry.exe_slot1_valid &&
    tailEntry.exe_slot1_gr_we && (tailEntry.exe_slot1_dest =/= B(0, 5 bits))
  val lane2Write = pendingValid && tailEntry.exe_packet.validMask(2) &&
    tailEntry.exe_packet.lanes(2).grWe &&
    (tailEntry.exe_packet.lanes(2).dest =/= B(0, 5 bits))
  val lane3Write = pendingValid && tailEntry.exe_packet.validMask(3) &&
    tailEntry.exe_packet.lanes(3).grWe &&
    (tailEntry.exe_packet.lanes(3).dest =/= B(0, 5 bits))
  io.output.pending_writes(5 downto 0) :=
    lane0Write.asBits ## tailEntry.exe_dest
  io.output.pending_writes(11 downto 6) :=
    lane1Write.asBits ## tailEntry.exe_slot1_dest
  io.output.pending_writes(17 downto 12) :=
    lane2Write.asBits ## tailEntry.exe_packet.lanes(2).dest
  io.output.pending_writes(23 downto 18) :=
    lane3Write.asBits ## tailEntry.exe_packet.lanes(3).dest

  def capture(entry: IdToExeStoredPayload): Unit = {
    entry.assignSomeByName(io.input)
    entry.exe_issue_slot_decoded := decodeIssueSlot(io.input.exe_issue_slot)
    entry.exe_slot1_issue_slot_decoded := Mux(io.input.exe_slot1_valid,
      decodeIssueSlot(io.input.exe_slot1_issue_slot), B(0, 4 bits))
  }

  // An exception flush kills the whole queue. A branch flush only kills the
  // younger entries; the branch at the head still has to reach MEM/WB (for
  // example, to commit a link result).
  when(io.input.flush) {
    readBank := False
    writeBank := False
    headValid := False
    tailValid := False
  } elsewhen(io.input.kill_younger) {
    when(outputFire) {
      readBank := False
      writeBank := False
      headValid := False
      tailValid := False
    } otherwise {
      when(queueEmpty) {
        readBank := False
        writeBank := False
        headValid := False
        tailValid := False
      } otherwise {
        writeBank := !readBank
        tailValid := False
      }
    }
  } otherwise {
    when(inputFire) {
      when(writeBank) {
        writeBank := False
      } otherwise {
        writeBank := True
      }
    }
    when(outputFire) {
      when(readBank) {
        readBank := False
      } otherwise {
        readBank := True
      }
    }
    when(inputFire && !outputFire) {
      when(queueEmpty) {
        headValid := True
      } otherwise {
        tailValid := True
      }
    } elsewhen(outputFire && !inputFire) {
      when(tailValid) {
        tailValid := False
      } otherwise {
        headValid := False
      }
    }
  }
}
