package nscscc2026

import spinal.core._

case class Alu() extends Component {
  setDefinitionName("alu")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val alu_op = in Bits (14 bits)
      val alu_src1 = in Bits (32 bits)
      val alu_src2 = in Bits (32 bits)
    }

    val output = new Bundle {
      val alu_result = out Bits (32 bits)
    }
  }

  // control code decomposition
  val op_add  = io.input.alu_op(0)
  val op_sub = io.input.alu_op(1)
  val op_slt  = io.input.alu_op(2)
  val op_sltu = io.input.alu_op(3)
  val op_and  = io.input.alu_op(4)
  val op_nor  = io.input.alu_op(5)
  val op_or   = io.input.alu_op(6)
  val op_xor  = io.input.alu_op(7)
  val op_sll  = io.input.alu_op(8)
  val op_srl  = io.input.alu_op(9)
  val op_sra  = io.input.alu_op(10)
  val op_lui  = io.input.alu_op(11)
  val op_andn = io.input.alu_op(12)
  val op_orn  = io.input.alu_op(13)

  // 32-bit adder
  val adder_a   = io.input.alu_src1
  val adder_b   = Mux(op_sub | op_slt | op_sltu, ~io.input.alu_src2, io.input.alu_src2)
  val adder_cin = (op_sub | op_slt | op_sltu)
  val adder_sum = (B(0, 1 bits) ## adder_a).asUInt + (B(0, 1 bits) ## adder_b).asUInt + adder_cin.asUInt
  val adder_result = adder_sum(31 downto 0).asBits
  val adder_cout   = adder_sum(32)

  // ADD, SUB result
  val add_sub_result = adder_result

  // SLT result
  val slt_bit = (io.input.alu_src1(31) & ~io.input.alu_src2(31)) |
                ((io.input.alu_src1(31) === io.input.alu_src2(31)) & adder_result(31))
  val slt_result = B(0, 31 bits) ## slt_bit

  // SLTU result
  val sltu_result = B(0, 31 bits) ## (!adder_cout)

  // bitwise operation
  val and_result  = io.input.alu_src1 & io.input.alu_src2
  val andn_result = io.input.alu_src1 & ~io.input.alu_src2
  val or_result   = io.input.alu_src1 | io.input.alu_src2
  val orn_result  = io.input.alu_src1 | ~io.input.alu_src2
  val nor_result  = ~or_result
  val xor_result  = io.input.alu_src1 ^ io.input.alu_src2
  val lui_result  = io.input.alu_src2

  // SLL result
  val shamt = io.input.alu_src2(4 downto 0).asUInt
  val sll_result = (io.input.alu_src1.asUInt << shamt).resize(32 bits).asBits

  // SRL, SRA result
  val sr_fill = Mux(op_sra & io.input.alu_src1(31), B(0xffffffffL, 32 bits), B(0, 32 bits))
  val sr64_result = ((sr_fill ## io.input.alu_src1).asUInt >> shamt)
  val sr_result = sr64_result(31 downto 0).asBits

  // final result mux
  io.output.alu_result :=
    Mux(op_add | op_sub, add_sub_result, B(0, 32 bits)) |
    Mux(op_slt,          slt_result,     B(0, 32 bits)) |
    Mux(op_sltu,         sltu_result,    B(0, 32 bits)) |
    Mux(op_and,          and_result,     B(0, 32 bits)) |
    Mux(op_andn,         andn_result,    B(0, 32 bits)) |
    Mux(op_nor,          nor_result,     B(0, 32 bits)) |
    Mux(op_or,           or_result,      B(0, 32 bits)) |
    Mux(op_orn,          orn_result,     B(0, 32 bits)) |
    Mux(op_xor,          xor_result,     B(0, 32 bits)) |
    Mux(op_lui,          lui_result,     B(0, 32 bits)) |
    Mux(op_sll,          sll_result,     B(0, 32 bits)) |
    Mux(op_srl | op_sra, sr_result,      B(0, 32 bits))
}

