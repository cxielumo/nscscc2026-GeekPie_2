package nscscc2026

import spinal.core._

case class ExeSlot2() extends Component {
  setDefinitionName("exe_slot2")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val flush = in Bool()
      val exe_valid = in Bool()
      val exe_mul_div_op = in Bits(4 bits)
      val exe_mul_div_sign = in Bool()
      val exe_rj_value = in Bits(32 bits)
      val exe_rkd_value = in Bits(32 bits)
    }

    val output = new Bundle {
      val exe_div_enable = out Bool()
      val exe_mul_div_sign = out Bool()
      val div_accept = out Bool()
      val div_busy = out Bool()
      val div_complete = out Bool()
      val div_result = out Bits(32 bits)
      val mod_result = out Bits(32 bits)
    }
  }

  val u_div = Div()
  val exe_div_enable = (io.input.exe_mul_div_op(2) | io.input.exe_mul_div_op(3)) & io.input.exe_valid
  val div_accept = exe_div_enable && !u_div.io.output.busy

  u_div.io.input.flush      := io.input.flush
  u_div.io.input.div        := div_accept
  u_div.io.input.div_signed := io.input.exe_mul_div_sign
  u_div.io.input.x          := io.input.exe_rj_value
  u_div.io.input.y          := io.input.exe_rkd_value

  io.output.exe_div_enable := exe_div_enable
  io.output.exe_mul_div_sign := io.input.exe_mul_div_sign
  io.output.div_accept := div_accept
  io.output.div_busy := u_div.io.output.busy
  io.output.div_complete := u_div.io.output.complete
  io.output.div_result := u_div.io.output.s
  io.output.mod_result := u_div.io.output.r
}
