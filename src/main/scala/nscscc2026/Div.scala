package nscscc2026

import spinal.core._


case class Div() extends Component {
  setDefinitionName("div")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val div = in Bool()
      val div_signed = in Bool()
      val x = in Bits(32 bits)
      val y = in Bits(32 bits)
    }

    val output = new Bundle {
      val s = out Bits(32 bits)
      val r = out Bits(32 bits)
      val complete = out Bool()
    }
  }

  val quotientResult  = Reg(Bits(32 bits)) init 0
  val remainderResult = Reg(Bits(32 bits)) init 0

  val xAbs = Mux(io.input.div_signed && io.input.x(31), (~io.input.x).asUInt + 1, io.input.x.asUInt).resize(32)
  val yAbs = Mux(io.input.div_signed && io.input.y(31), (~io.input.y).asUInt + 1, io.input.y.asUInt).resize(32)

  val yIsZero = yAbs === 0
  val quotientAbs  = Mux(yIsZero, U(0xffffffffL, 32 bits), (xAbs / yAbs).resize(32))
  val remainderAbs = Mux(yIsZero, xAbs, (xAbs % yAbs).resize(32))

  val quotientSigned = Mux(
    io.input.div_signed && (io.input.x(31) ^ io.input.y(31)),
    ((~quotientAbs.asBits).asUInt + 1).resize(32),
    quotientAbs
  ).asBits

  val remainderSigned = Mux(
    io.input.div_signed && io.input.x(31),
    ((~remainderAbs.asBits).asUInt + 1).resize(32),
    remainderAbs
  ).asBits

  when(io.input.div) {
    quotientResult  := quotientSigned
    remainderResult := remainderSigned
  }

  io.output.s        := quotientResult
  io.output.r        := remainderResult
  io.output.complete := io.input.div
}

