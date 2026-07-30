package nscscc2026

import spinal.core._

case class ExeSlot1() extends Component {
  setDefinitionName("exe_slot1")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val exe_advance = in Bool()
      val exe_slot1_alu_op = in Bits(14 bits)
      val exe_slot1_src1 = in Bits(32 bits)
      val exe_slot1_src2 = in Bits(32 bits)
      val exe_mul_div_op = in Bits(4 bits)
      val exe_mul_div_sign = in Bool()
      val exe_rj_value = in Bits(32 bits)
      val exe_rkd_value = in Bits(32 bits)
    }

    val output = new Bundle {
      val exe_slot1_result = out Bits(32 bits)
      val exe_mul_enable = out Bool()
      val exe_mul_div_sign = out Bool()
      val mul_result = out Bits(64 bits)
    }
  }

  val u_alu = Alu()
  u_alu.io.input.alu_op   := io.input.exe_slot1_alu_op
  u_alu.io.input.alu_src1 := io.input.exe_slot1_src1
  u_alu.io.input.alu_src2 := io.input.exe_slot1_src2

  val u_mul = Mul()
  u_mul.io.input.enable     := io.input.exe_advance
  u_mul.io.input.mul_signed := io.input.exe_mul_div_sign
  u_mul.io.input.x          := io.input.exe_rj_value
  u_mul.io.input.y          := io.input.exe_rkd_value

  io.output.exe_slot1_result :=
    Mux(io.input.exe_mul_div_op(0), u_mul.io.output.result(31 downto 0), B(0, 32 bits)) |
    Mux(io.input.exe_mul_div_op(1), u_mul.io.output.result(63 downto 32), B(0, 32 bits)) |
    Mux(!io.input.exe_mul_div_op(0) && !io.input.exe_mul_div_op(1), u_alu.io.output.alu_result, B(0, 32 bits))
  io.output.exe_mul_enable := io.input.exe_mul_div_op(0) | io.input.exe_mul_div_op(1)
  io.output.exe_mul_div_sign := io.input.exe_mul_div_sign
  io.output.mul_result := u_mul.io.output.result
}
