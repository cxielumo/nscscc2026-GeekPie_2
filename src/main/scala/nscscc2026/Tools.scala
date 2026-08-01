package nscscc2026

import spinal.core._
import spinal.lib._

/** Combinational helpers ported from tools.v (decoder_*, encoder_*, one_valid_*). */
object Tools {
  def balancedBitsOr(values: Seq[Bits]): Bits = {
    require(values.nonEmpty)
    if (values.length == 1) values.head
    else {
      val (left, right) = values.splitAt(values.length / 2)
      balancedBitsOr(left) | balancedBitsOr(right)
    }
  }

  def balancedBoolOr(values: Seq[Bool]): Bool = {
    require(values.nonEmpty)
    if (values.length == 1) values.head
    else {
      val (left, right) = values.splitAt(values.length / 2)
      balancedBoolOr(left) | balancedBoolOr(right)
    }
  }

  /** decoder_2_4 / 4_16 / 5_32 / 6_64 : out(i) = (in == i), out width = 2^in.width */
  def decode(in: Bits): Bits = UIntToOh(in.asUInt).asBits

  /** encoder_4_2 / 16_4 / 32_5 : or-based encoder, expects (at most) one-hot input */
  def encode(in: Bits): Bits = OHToUInt(in).asBits

  /** one_valid_n : keep only the lowest set bit (one-hot), plus |out */
  def firstOne(in: Bits): Bits = OHMasking.first(in)

  def firstOneNozero(in: Bits): Bool = in.orR

  /** one_valid_16 / one_valid_32 : index of the lowest set bit */
  def firstOneIndex(in: Bits): Bits = OHToUInt(OHMasking.first(in)).asBits
}
