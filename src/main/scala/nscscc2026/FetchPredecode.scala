package nscscc2026

import spinal.core._

object FetchPredecode {
  final val Width = 23

  private def anyEqual(value: Bits, width: Int, choices: Seq[Int]): Bool =
    choices.map(choice => value === B(choice, width bits)).reduce(_ | _)

  def apply(inst: Bits): Bits = {
    val op31To26 = inst(31 downto 26)
    val op25To22 = inst(25 downto 22)
    val op21To20 = inst(21 downto 20)
    val op19To15 = inst(19 downto 15)

    val op31Zero = op31To26 === B(0, 6 bits)
    val regAluGroup = op31Zero && (op25To22 === B(0, 4 bits)) && (op21To20 === B(1, 2 bits))
    val divGroup = op31Zero && (op25To22 === B(0, 4 bits)) && (op21To20 === B(2, 2 bits))
    val shiftGroup = op31Zero && (op25To22 === B(1, 4 bits)) && (op21To20 === B(0, 2 bits))

    val simpleReg = regAluGroup && anyEqual(
      op19To15,
      5,
      Seq(0x00, 0x02, 0x04, 0x05, 0x08, 0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f, 0x10)
    )
    val simpleShift = shiftGroup && anyEqual(op19To15, 5, Seq(0x01, 0x09, 0x11))
    val simpleImmediate = op31Zero && anyEqual(op25To22, 4, Seq(0x8, 0x9, 0xa, 0xd, 0xe, 0xf))
    val simpleUpper = anyEqual(op31To26, 6, Seq(0x05, 0x06, 0x07)) && !inst(25)
    val simpleAlu = simpleReg || simpleShift || simpleImmediate || simpleUpper

    val mul = regAluGroup && anyEqual(op19To15, 5, Seq(0x18, 0x19, 0x1a))
    val div = divGroup && anyEqual(op19To15, 5, Seq(0x00, 0x01, 0x02, 0x03))
    val bru = anyEqual(op31To26, 6, 0x13 to 0x1b)
    val bl = op31To26 === B(0x15, 6 bits)
    val jirl = op31To26 === B(0x13, 6 bits)
    val conditionalBru = anyEqual(op31To26, 6, 0x16 to 0x1b)

    val aguGroup = op31To26 === B(0x0a, 6 bits)
    val agu = aguGroup && anyEqual(op25To22, 4, Seq(0x0, 0x1, 0x2, 0x4, 0x5, 0x6, 0x8, 0x9))
    val load = aguGroup && anyEqual(op25To22, 4, Seq(0x0, 0x1, 0x2, 0x8, 0x9))
    val store = aguGroup && anyEqual(op25To22, 4, Seq(0x4, 0x5, 0x6))

    val writesDest = simpleAlu || mul || div || bl || jirl || load
    val dest = Mux(bl, B(1, 5 bits), inst(4 downto 0))
    val destValid = writesDest && (dest =/= B(0, 5 bits))
    val rj = inst(9 downto 5)
    val rkd = Mux(conditionalBru || store, inst(4 downto 0), inst(14 downto 10))
    val needRj = simpleReg || mul || div || simpleImmediate || simpleShift || agu || conditionalBru || jirl
    val needRkd = simpleReg || mul || div || conditionalBru || store

    needRkd ## needRj ## rkd ## rj ## dest ## destValid ## agu ## bru ## div ## mul ## simpleAlu
  }

  def isBru(meta: Bits): Bool = meta(3)

  def pairValid(first: Bits, second: Bits, secondValid: Bool): Bool = {
    val firstSimpleAlu = first(0)
    val firstMul = first(1)
    val firstDiv = first(2)
    val firstBru = first(3)
    val firstAgu = first(4)
    val firstDestValid = first(5)
    val firstDest = first(10 downto 6)

    val secondSimpleAlu = second(0)
    val secondMul = second(1)
    val secondDiv = second(2)
    val secondBru = second(3)
    val secondAgu = second(4)
    val secondDestValid = second(5)
    val secondDest = second(10 downto 6)
    val secondRj = second(15 downto 11)
    val secondRkd = second(20 downto 16)
    val secondNeedRj = second(21)
    val secondNeedRkd = second(22)

    val resourcePair =
      (firstSimpleAlu && (secondSimpleAlu || secondMul || secondDiv || secondBru || secondAgu)) ||
      (firstMul && (secondSimpleAlu || secondDiv || secondBru || secondAgu)) ||
      (firstDiv && (secondSimpleAlu || secondMul || secondBru || secondAgu)) ||
      (firstBru && (secondSimpleAlu || secondMul || secondDiv || secondAgu)) ||
      (firstAgu && (secondSimpleAlu || secondMul || secondDiv))

    secondValid && resourcePair &&
      !(firstDestValid && secondNeedRj && (secondRj === firstDest)) &&
      !(firstDestValid && secondNeedRkd && (secondRkd === firstDest)) &&
      !(firstDestValid && secondDestValid && (secondDest === firstDest))
  }
}
