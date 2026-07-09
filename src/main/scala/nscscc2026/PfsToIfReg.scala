package nscscc2026

import spinal.core._

case class PfsToIfReg() extends Component {
  val io = new Bundle {
    val input = new Bundle {
      val flush_inst_delay   = in Bool()
      val if_allowin         = in Bool()
      val flush_inst_go_dirt = in Bool()
      val to_fs_valid        = in Bool()
      val nextpc             = in Bits(32 bits)
      val pfs_excp           = in Bool()
      val pfs_excp_num       = in Bool()
    }

    val output = new Bundle {
      val if_valid    = out Bool()
      val if_pc       = out Bits(32 bits)
      val if_excp     = out Bool()
      val if_excp_num = out Bool()
    }
  }

  val if_valid    = Reg(Bool()) init False
  val if_pc       = Reg(Bits(32 bits)) init B(0x1bfffffc, 32 bits)
  val if_excp     = Reg(Bool()) init False
  val if_excp_num = Reg(Bool()) init False

  when(io.input.flush_inst_delay) {
    if_valid := False
  } .elsewhen(io.input.if_allowin) {
    if_valid := io.input.to_fs_valid
  }

  when(io.input.to_fs_valid && (io.input.if_allowin || io.input.flush_inst_go_dirt)) {
    if_pc       := io.input.nextpc
    if_excp     := io.input.pfs_excp
    if_excp_num := io.input.pfs_excp_num
  }

  io.output.if_valid    := if_valid
  io.output.if_pc       := if_pc
  io.output.if_excp     := if_excp
  io.output.if_excp_num := if_excp_num
}

