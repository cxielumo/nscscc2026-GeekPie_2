package nscscc2026

import spinal.core._

/** Two-stage (pipelined) multiplier.
  *
  * The Verilog computes Booth partial products combinationally, registers them
  * (plus the Booth carries) in the single pipeline stage `SecStage*`, then runs
  * a Wallace tree + final CPA combinationally to produce `result`. That is
  * exactly ONE register stage between input and output (1-cycle latency), and
  * the register only loads while `reset` is deasserted (`if (~reset)`).
  *
  * Per the task note, the internal compressor tree is replaced by a plain signed
  * multiply while preserving the identical register placement / latency: the
  * (sign-extended) operands are captured in the single pipeline register, and the
  * 64-bit product is formed combinationally afterwards.
  */
case class Mul() extends Component {
  setDefinitionName("mul")
  noIoPrefix()
  val io = new Bundle {
    val mul_signed = in  Bool ()
    val x          = in  Bits (32 bits)
    val y          = in  Bits (32 bits)
    val result     = out Bits (64 bits)
  }

  // Stage-0 (combinational): sign-extend operands by mul_signed, exactly like
  // CalX/CalY in the Verilog.
  val xExt = ((io.mul_signed & io.x(31)) ## io.x).asSInt // 33 bits
  val yExt = ((io.mul_signed & io.y(31)) ## io.y).asSInt // 33 bits

  // Single pipeline register stage (loads only while ~reset), mirroring the
  // SecStageBoothRes / SecStageCarry registers.
  val secX = Reg(SInt(33 bits))
  val secY = Reg(SInt(33 bits))
  when(!clockDomain.isResetActive) {
    secX := xExt
    secY := yExt
  }

  // Stage-1 (combinational): full product, take low 64 bits.
  val product = secX * secY // 66 bits
  io.result := product(63 downto 0).asBits
}
