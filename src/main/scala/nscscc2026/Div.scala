package nscscc2026

import spinal.core._

/** Single-issue divider with registered result hold.
  *
  * The external interface stays compatible with the old iterative divider:
  * EX drives `div` while the operands are valid, MEM reads `s`/`r` one cycle
  * later through the existing global result wires. `complete` is asserted in
  * the request cycle, so EX no longer stalls on divide.
  */
case class Div() extends Component {
  setDefinitionName("div")
  noIoPrefix()

  val io = new Bundle {
    val div        = in  Bool()
    val div_signed = in  Bool()
    val x          = in  Bits(32 bits)
    val y          = in  Bits(32 bits)
    val s          = out Bits(32 bits)
    val r          = out Bits(32 bits)
    val complete   = out Bool()
  }

  val quotientResult  = Reg(Bits(32 bits)) init 0
  val remainderResult = Reg(Bits(32 bits)) init 0

  val xAbs = Mux(io.div_signed && io.x(31), (~io.x).asUInt + 1, io.x.asUInt).resize(32)
  val yAbs = Mux(io.div_signed && io.y(31), (~io.y).asUInt + 1, io.y.asUInt).resize(32)

  val yIsZero = yAbs === 0
  val quotientAbs  = Mux(yIsZero, U(0xffffffffL, 32 bits), (xAbs / yAbs).resize(32))
  val remainderAbs = Mux(yIsZero, xAbs, (xAbs % yAbs).resize(32))

  val quotientSigned = Mux(
    io.div_signed && (io.x(31) ^ io.y(31)),
    ((~quotientAbs.asBits).asUInt + 1).resize(32),
    quotientAbs
  ).asBits

  val remainderSigned = Mux(
    io.div_signed && io.x(31),
    ((~remainderAbs.asBits).asUInt + 1).resize(32),
    remainderAbs
  ).asBits

  when(io.div) {
    quotientResult  := quotientSigned
    remainderResult := remainderSigned
  }

  io.s        := quotientResult
  io.r        := remainderResult
  io.complete := io.div
}
