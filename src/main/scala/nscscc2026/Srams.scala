package nscscc2026

import spinal.core._

case class DataBankSram() extends Component {
  setDefinitionName("data_bank_sram")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val addra = in Bits (CacheConfig.IndexWidth bits)
      val dina = in Bits (32 bits)
      val ena = in Bool ()
      val wea = in Bits (4 bits)
    }

    val output = new Bundle {
      val douta = out Bits (32 bits)
    }
  }
  val mem = Mem(Bits(32 bits), CacheConfig.Sets)
  mem.addAttribute("ram_style", "block")
  mem.write(
    address = io.input.addra.asUInt,
    data    = io.input.dina,
    enable  = io.input.ena && io.input.wea.orR,
    mask    = io.input.wea
  )
  io.output.douta := mem.readSync(io.input.addra.asUInt, enable = io.input.ena && !io.input.wea.orR)
}

case class TagvSram() extends Component {
  setDefinitionName("tagv_sram")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
      val addra = in Bits (CacheConfig.IndexWidth bits)
      val dina = in Bits (CacheConfig.TagvWidth bits)
      val ena = in Bool ()
      val wea = in Bool ()
    }

    val output = new Bundle {
      val douta = out Bits (CacheConfig.TagvWidth bits)
    }
  }
  val mem = Mem(Bits(CacheConfig.TagvWidth bits), CacheConfig.Sets)
  mem.addAttribute("ram_style", "block")
  mem.write(
    address = io.input.addra.asUInt,
    data    = io.input.dina,
    enable  = io.input.ena && io.input.wea
  )
  io.output.douta := mem.readSync(io.input.addra.asUInt, enable = io.input.ena && !io.input.wea)
}

/** 8-bit LFSR from dcache.v/icache.v, random_val = top two bits. */
case class Lfsr() extends Component {
  setDefinitionName("lfsr")
  noIoPrefix()
  val io = new Bundle {
    val input = new Bundle {
    }

    val output = new Bundle {
      val random_val = out Bits (2 bits)
    }
  }
  val r = Reg(Bits(8 bits)) init 1
  r(0) := r(7)
  r(1) := r(0)
  r(2) := r(1)
  r(3) := r(2)
  r(4) := r(3) ^ r(7)
  r(5) := r(4) ^ r(7)
  r(6) := r(5) ^ r(7)
  r(7) := r(6)
  io.output.random_val := r(7 downto 6)
}

