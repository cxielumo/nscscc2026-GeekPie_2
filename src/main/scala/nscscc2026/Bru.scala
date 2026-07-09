package nscscc2026

import spinal.core._

case class Bru() extends Component {
  setDefinitionName("bru")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool()
      val op = in Bits(CpuDefs.BRU_OP_WD bits)
      val pc = in Bits(32 bits)
      val imm = in Bits(32 bits)
      val rj_value = in Bits(32 bits)
      val rkd_value = in Bits(32 bits)
      val pred_en = in Bool()
      val pred_taken = in Bool()
      val pred_target = in Bits(32 bits)
      val pred_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
    }

    val output = new Bundle {
      val br_inst = out Bool()
      val taken = out Bool()
      val target = out Bits(32 bits)
      val flush = out Bool()
      val flush_target = out Bits(32 bits)
      val btb_operate_en = out Bool()
      val btb_operate_pc = out Bits(32 bits)
      val btb_operate_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val btb_pop_ras = out Bool()
      val btb_push_ras = out Bool()
      val btb_add_entry = out Bool()
      val btb_delete_entry = out Bool()
      val btb_pre_error = out Bool()
      val btb_pre_right = out Bool()
      val btb_target_error = out Bool()
      val btb_right_orien = out Bool()
      val btb_right_target = out Bits(32 bits)
    }
  }

  val opBeq  = io.input.op(0)
  val opBne  = io.input.op(1)
  val opBlt  = io.input.op(2)
  val opBge  = io.input.op(3)
  val opBltu = io.input.op(4)
  val opBgeu = io.input.op(5)
  val opJirl = io.input.op(6)
  val opBl   = io.input.op(7)
  val opB    = io.input.op(8)

  val brInst = io.input.op.orR

  val rjEqRkd = io.input.rj_value === io.input.rkd_value
  val rjLtRkdUnsign = io.input.rj_value.asUInt < io.input.rkd_value.asUInt
  val rjLtRkdSign = Mux(io.input.rj_value(31) && !io.input.rkd_value(31), True,
                    Mux(!io.input.rj_value(31) && io.input.rkd_value(31), False, rjLtRkdUnsign))

  val taken = (opBeq && rjEqRkd) ||
              (opBne && !rjEqRkd) ||
              (opBlt && rjLtRkdSign) ||
              (opBge && !rjLtRkdSign) ||
              (opBltu && rjLtRkdUnsign) ||
              (opBgeu && !rjLtRkdUnsign) ||
              opJirl ||
              opBl ||
              opB

  val pcTarget = (io.input.pc.asUInt + io.input.imm.asUInt).asBits
  val jirlTarget = (io.input.rj_value.asUInt + io.input.imm.asUInt).asBits
  val target = Mux(opJirl, jirlTarget, pcTarget)
  val seqTarget = (io.input.pc.asUInt + U(4, 32 bits)).asBits

  val addEntry = brInst && !io.input.pred_en && taken
  val deleteEntry = !brInst && io.input.pred_en
  val preError = brInst && io.input.pred_en && (io.input.pred_taken ^ taken)
  val targetError = brInst && io.input.pred_en && io.input.pred_taken && taken && (io.input.pred_target =/= target)
  val preRight = brInst && io.input.pred_en && !(io.input.pred_taken ^ taken)
  val flush = addEntry || deleteEntry || preError || targetError

  io.output.br_inst      := brInst
  io.output.taken        := taken
  io.output.target       := target
  io.output.flush        := io.input.valid && flush
  io.output.flush_target := Mux(taken, target, seqTarget)

  io.output.btb_operate_en    := io.input.valid
  io.output.btb_operate_pc    := io.input.pc
  io.output.btb_operate_index := io.input.pred_index
  io.output.btb_pop_ras       := opJirl
  io.output.btb_push_ras      := opBl
  io.output.btb_add_entry     := addEntry
  io.output.btb_delete_entry  := deleteEntry
  io.output.btb_pre_error     := preError
  io.output.btb_pre_right     := preRight
  io.output.btb_target_error  := targetError
  io.output.btb_right_orien   := taken
  io.output.btb_right_target  := target
}

