package nscscc2026

import spinal.core._

case class Bru() extends Component {
  setDefinitionName("bru")
  noIoPrefix()

  val io = new Bundle {
    val valid        = in  Bool()
    val op           = in  Bits(CpuDefs.BRU_OP_WD bits)
    val pc           = in  Bits(32 bits)
    val imm          = in  Bits(32 bits)
    val rj_value     = in  Bits(32 bits)
    val rkd_value    = in  Bits(32 bits)
    val pred_en      = in  Bool()
    val pred_taken   = in  Bool()
    val pred_target  = in  Bits(32 bits)
    val pred_index   = in  Bits(CpuDefs.BTB_INDEX_WD bits)

    val br_inst      = out Bool()
    val taken        = out Bool()
    val target       = out Bits(32 bits)
    val flush        = out Bool()
    val flush_target = out Bits(32 bits)

    val btb_operate_en    = out Bool()
    val btb_operate_pc    = out Bits(32 bits)
    val btb_operate_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
    val btb_pop_ras       = out Bool()
    val btb_push_ras      = out Bool()
    val btb_add_entry     = out Bool()
    val btb_delete_entry  = out Bool()
    val btb_pre_error     = out Bool()
    val btb_pre_right     = out Bool()
    val btb_target_error  = out Bool()
    val btb_right_orien   = out Bool()
    val btb_right_target  = out Bits(32 bits)
  }

  val opBeq  = io.op(0)
  val opBne  = io.op(1)
  val opBlt  = io.op(2)
  val opBge  = io.op(3)
  val opBltu = io.op(4)
  val opBgeu = io.op(5)
  val opJirl = io.op(6)
  val opBl   = io.op(7)
  val opB    = io.op(8)

  val brInst = io.op.orR

  val rjEqRkd = io.rj_value === io.rkd_value
  val rjLtRkdUnsign = io.rj_value.asUInt < io.rkd_value.asUInt
  val rjLtRkdSign = Mux(io.rj_value(31) && !io.rkd_value(31), True,
                    Mux(!io.rj_value(31) && io.rkd_value(31), False, rjLtRkdUnsign))

  val taken = (opBeq && rjEqRkd) ||
              (opBne && !rjEqRkd) ||
              (opBlt && rjLtRkdSign) ||
              (opBge && !rjLtRkdSign) ||
              (opBltu && rjLtRkdUnsign) ||
              (opBgeu && !rjLtRkdUnsign) ||
              opJirl ||
              opBl ||
              opB

  val pcTarget = (io.pc.asUInt + io.imm.asUInt).asBits
  val jirlTarget = (io.rj_value.asUInt + io.imm.asUInt).asBits
  val target = Mux(opJirl, jirlTarget, pcTarget)
  val seqTarget = (io.pc.asUInt + U(4, 32 bits)).asBits

  val addEntry = brInst && !io.pred_en && taken
  val deleteEntry = !brInst && io.pred_en
  val preError = brInst && io.pred_en && (io.pred_taken ^ taken)
  val targetError = brInst && io.pred_en && io.pred_taken && taken && (io.pred_target =/= target)
  val preRight = brInst && io.pred_en && !(io.pred_taken ^ taken)
  val flush = addEntry || deleteEntry || preError || targetError

  io.br_inst      := brInst
  io.taken        := taken
  io.target       := target
  io.flush        := io.valid && flush
  io.flush_target := Mux(taken, target, seqTarget)

  io.btb_operate_en    := io.valid
  io.btb_operate_pc    := io.pc
  io.btb_operate_index := io.pred_index
  io.btb_pop_ras       := opJirl
  io.btb_push_ras      := opBl
  io.btb_add_entry     := addEntry
  io.btb_delete_entry  := deleteEntry
  io.btb_pre_error     := preError
  io.btb_pre_right     := preRight
  io.btb_target_error  := targetError
  io.btb_right_orien   := taken
  io.btb_right_target  := target
}
