package nscscc2026

import spinal.core._

/** Iterative (restoring) 33-bit divider. Structural 1:1 translation preserving
  * the exact 34-cycle latency and the single-cycle `complete` handshake.
  *
  * count sequence: 32,31,...,1,0 (33 iterations), then 0xff (complete asserted,
  * UnsignR latched), then 0xf0 (complete_delay, reload). Reset branches are
  * modeled as Reg init values in the synchronous active-high reset domain.
  */
case class Div() extends Component {
  setDefinitionName("div")
  noIoPrefix()
  val io = new Bundle {
    val div        = in  Bool ()
    val div_signed = in  Bool ()
    val x          = in  Bits (32 bits)
    val y          = in  Bits (32 bits)
    val s          = out Bits (32 bits)
    val r          = out Bits (32 bits)
    val complete   = out Bool ()
  }

  val UnsignS = Reg(Bits(33 bits)) init 0
  val UnsignR = Reg(Bits(33 bits)) init 0
  val tmp_r   = Reg(Bits(33 bits)) init 0
  val count   = Reg(UInt(8 bits)) init 32

  val div_signed_buffer = Reg(Bool()) init False
  val x_31_buffer       = Reg(Bool()) init False
  val y_31_buffer       = Reg(Bool()) init False

  val complete_delay = count === 0xf0
  val complete       = count === 0xff
  val real_complete  = complete_delay || complete

  // buffer div_signed / x[31] / y[31] when a div instruction enters
  when(io.div) {
    div_signed_buffer := io.div_signed
    x_31_buffer       := io.x(31)
    y_31_buffer       := io.y(31)
  }

  val real_div_signed = Mux(real_complete, div_signed_buffer, io.div_signed)
  val real_x_31       = Mux(real_complete, x_31_buffer, io.x(31))
  val real_y_31       = Mux(real_complete, y_31_buffer, io.y(31))

  // absolute values, extended to 33 bits
  val absX = Mux(io.x(31), (~io.x).asUInt + 1, io.x.asUInt).asBits
  val absY = Mux(io.y(31), (~io.y).asUInt + 1, io.y.asUInt).asBits
  val UnsignX = B(0, 1 bits) ## Mux(real_div_signed, absX, io.x) // 33 bits
  val UnsignY = B(0, 1 bits) ## Mux(real_div_signed, absY, io.y) // 33 bits

  // iteration datapath
  val result_r = tmp_r(31 downto 0) ## UnsignX(count(5 downto 0)) // 33 bits; count in 0..32 while iterating
  val tmp_d    = (result_r.asUInt - UnsignY.asUInt).asBits // 33 bits

  when(!io.div || complete_delay) {
    count := 32
    tmp_r := 0
  } elsewhen (!count(7)) {
    when(tmp_d(32)) { // tmp_d negative
      UnsignS := UnsignS(31 downto 0) ## False
      tmp_r   := result_r
    } otherwise {
      UnsignS := UnsignS(31 downto 0) ## True
      tmp_r   := tmp_d
    }
    count := count - 1
  } otherwise {
    UnsignR := tmp_r
    count   := 0xf0 // complete signal only maintain one clock
  }

  io.complete := complete

  val TmpS = Mux(real_div_signed,
                 Mux(real_x_31 === real_y_31, UnsignS, (~((UnsignS.asUInt - 1))).asBits),
                 UnsignS)
  val TmpR = Mux(real_div_signed,
                 Mux(real_x_31, (~((UnsignR.asUInt - 1))).asBits, UnsignR),
                 UnsignR)

  io.s := TmpS(31 downto 0)
  io.r := TmpR(31 downto 0)
}
