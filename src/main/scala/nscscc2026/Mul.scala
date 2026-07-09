package nscscc2026

import spinal.core._


case class Mul() extends Component {
  setDefinitionName("mul")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val mul_signed = in Bool ()
      val x = in Bits (32 bits)
      val y = in Bits (32 bits)
    }

    val output = new Bundle {
      val result = out Bits (64 bits)
    }
  }

  // Stage-0 (combinational): sign-extend operands by mul_signed, exactly like
  // CalX/CalY in the Verilog.
  val xExt = ((io.input.mul_signed & io.input.x(31)) ## io.input.x).asSInt // 33 bits
  val yExt = ((io.input.mul_signed & io.input.y(31)) ## io.input.y).asSInt // 33 bits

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
  io.output.result := product(63 downto 0).asBits
}

