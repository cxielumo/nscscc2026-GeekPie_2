package nscscc2026

import spinal.core._

case class Div() extends Component {
  setDefinitionName("div")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val flush = in Bool()
      val div = in Bool()
      val div_signed = in Bool()
      val x = in Bits(32 bits)
      val y = in Bits(32 bits)
    }

    val output = new Bundle {
      val s = out Bits(32 bits)
      val r = out Bits(32 bits)
      val complete = out Bool()
      val busy = out Bool()
    }
  }

  def neg32(value: Bits): Bits = ((~value).asUInt + 1).resize(32).asBits

  val busy = Reg(Bool()) init False
  val complete = Reg(Bool()) init False
  val quotientResult = Reg(Bits(32 bits)) init 0
  val remainderResult = Reg(Bits(32 bits)) init 0

  val dividend = Reg(Bits(32 bits)) init 0
  val divisor = Reg(UInt(34 bits)) init 0
  val quotient = Reg(Bits(32 bits)) init 0
  val remainder = Reg(UInt(34 bits)) init 0
  val iter = Reg(UInt(4 bits)) init 0
  val quotientNeg = Reg(Bool()) init False
  val remainderNeg = Reg(Bool()) init False
  val finishPending = Reg(Bool()) init False

  val xNeg = io.input.div_signed && io.input.x(31)
  val yNeg = io.input.div_signed && io.input.y(31)
  val xAbs = Mux(xNeg, neg32(io.input.x), io.input.x).asUInt
  val yAbs = Mux(yNeg, neg32(io.input.y), io.input.y).asUInt
  val yIsZero = yAbs === 0

  val trial = (remainder(31 downto 0).asBits ## dividend(31 downto 30)).asUInt
  val divisor1 = divisor
  val divisor2 = (divisor |<< 1).resize(34)
  val divisor3 = divisor2 + divisor
  val digit = UInt(2 bits)
  val nextRemainder = UInt(34 bits)

  digit := 0
  nextRemainder := trial
  when(trial >= divisor3) {
    digit := 3
    nextRemainder := trial - divisor3
  } elsewhen(trial >= divisor2) {
    digit := 2
    nextRemainder := trial - divisor2
  } elsewhen(trial >= divisor1) {
    digit := 1
    nextRemainder := trial - divisor1
  }

  val nextQuotient = quotient(29 downto 0) ## digit.asBits
  val nextDividend = dividend(29 downto 0) ## B(0, 2 bits)
  val signedQuotient = Mux(quotientNeg, neg32(nextQuotient), nextQuotient)
  val unsignedRemainder = nextRemainder.resize(32).asBits
  val signedRemainder = Mux(remainderNeg, neg32(unsignedRemainder), unsignedRemainder)

  complete := False

  when(io.input.flush) {
    busy := False
    complete := False
    finishPending := False
  } elsewhen(io.input.div && !busy) {
    when(yIsZero) {
      val zeroQuotientAbs = B(0xffffffffL, 32 bits)
      val zeroRemainderAbs = xAbs.asBits
      quotientResult := Mux(xNeg ^ yNeg, neg32(zeroQuotientAbs), zeroQuotientAbs)
      remainderResult := Mux(xNeg, neg32(zeroRemainderAbs), zeroRemainderAbs)
      finishPending := True
      busy := True
    } otherwise {
      busy := True
      dividend := xAbs.asBits
      divisor := yAbs.resize(34)
      quotient := 0
      remainder := 0
      iter := 0
      quotientNeg := xNeg ^ yNeg
      remainderNeg := xNeg
      finishPending := False
    }
  } elsewhen(busy) {
    when(finishPending) {
      complete := True
      busy := False
      finishPending := False
    } otherwise {
      dividend := nextDividend
      quotient := nextQuotient
      remainder := nextRemainder
      iter := iter + 1

      when(iter === 15) {
        quotientResult := signedQuotient
        remainderResult := signedRemainder
        finishPending := True
      }
    }
  }

  io.output.s := quotientResult
  io.output.r := remainderResult
  io.output.complete := complete
  io.output.busy := busy
}
