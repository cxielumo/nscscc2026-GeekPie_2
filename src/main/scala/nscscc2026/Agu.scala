package nscscc2026

import spinal.core._

case class Agu() extends Component {
  setDefinitionName("agu")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val addr_src1 = in Bits(32 bits)
      val addr_src2 = in Bits(32 bits)
      val store_data = in Bits(32 bits)
      val mem_size = in Bits(2 bits)
      val load_op = in Bool()
      val store_op = in Bool()
      val tlbsrch = in Bool()
      val csr_vppn = in Bits(19 bits)
      val req_en = in Bool()
    }

    val output = new Bundle {
      val access_mem = out Bool()
      val addr = out Bits(32 bits)
      val error_va = out Bits(32 bits)
      val excp_ale = out Bool()
      val data_valid = out Bool()
      val data_size = out Bits(3 bits)
      val data_wstrb = out Bits(4 bits)
      val data_wdata = out Bits(32 bits)
    }
  }

  val access_mem = io.input.load_op || io.input.store_op
  val addr_result = (io.input.addr_src1.asUInt + io.input.addr_src2.asUInt).resize(32 bits).asBits

  val low2u = (addr_result(1) ## addr_result(0)).asUInt

  val stb_wen = (low2u === 3).asBits ## (low2u === 2).asBits ## (low2u === 1).asBits ## (low2u === 0).asBits
  val sth_wen = (low2u === 2).asBits ## (low2u === 2).asBits ## (low2u === 0).asBits ## (low2u === 0).asBits

  val stb_cont = Mux(stb_wen(3), io.input.store_data(7 downto 0), B(0, 8 bits)) ##
                 Mux(stb_wen(2), io.input.store_data(7 downto 0), B(0, 8 bits)) ##
                 Mux(stb_wen(1), io.input.store_data(7 downto 0), B(0, 8 bits)) ##
                 Mux(stb_wen(0), io.input.store_data(7 downto 0), B(0, 8 bits))

  val sth_cont = Mux(sth_wen(3), io.input.store_data(15 downto 0), B(0, 16 bits)) ##
                 Mux(sth_wen(0), io.input.store_data(15 downto 0), B(0, 16 bits))

  val wr_byte_data_size = Mux(io.input.mem_size(0), stb_wen ## B"3'b000", B(0, 7 bits)) |
                          Mux(io.input.mem_size(1), sth_wen ## B"3'b001", B(0, 7 bits)) |
                          Mux(io.input.mem_size.asUInt === 0, B"4'b1111" ## B"3'b010", B(0, 7 bits))

  val data_wdata = Mux(io.input.mem_size(0), stb_cont, B(0, 32 bits)) |
                   Mux(io.input.mem_size(1), sth_cont, B(0, 32 bits)) |
                   Mux(io.input.mem_size.asUInt === 0, io.input.store_data, B(0, 32 bits))

  io.output.access_mem := access_mem
  io.output.addr       := Mux(io.input.tlbsrch, io.input.csr_vppn ## B(0, 13 bits), addr_result)
  io.output.error_va   := addr_result
  io.output.excp_ale   := access_mem & ((io.input.mem_size(0) & False) |
                                  (io.input.mem_size(1) & addr_result(0)) |
                                  ((io.input.mem_size.asUInt === 0) & (addr_result(0) | addr_result(1))))
  io.output.data_valid := access_mem && io.input.req_en
  io.output.data_size  := wr_byte_data_size(2 downto 0)
  io.output.data_wstrb := wr_byte_data_size(6 downto 3)
  io.output.data_wdata := data_wdata
}

