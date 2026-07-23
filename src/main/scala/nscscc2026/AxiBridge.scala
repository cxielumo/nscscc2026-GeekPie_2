package nscscc2026

import spinal.core._

case class AxiBridge() extends Component {
  setDefinitionName("axi_bridge")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val arready = in Bool()
      val rid = in Bits (4 bits)
      val rdata = in Bits (32 bits)
      val rresp = in Bits (2 bits)
      val rlast = in Bool()
      val rvalid = in Bool()
      val awready = in Bool()
      val wready = in Bool()
      val bid = in Bits (4 bits)
      val bresp = in Bits (2 bits)
      val bvalid = in Bool()
      val inst_rd_req = in Bool()
      val inst_rd_type = in Bits (3 bits)
      val inst_rd_addr = in Bits (32 bits)
      val inst_wr_req = in Bool()
      val inst_wr_type = in Bits (3 bits)
      val inst_wr_addr = in Bits (32 bits)
      val inst_wr_wstrb = in Bits (4 bits)
      val inst_wr_data = in Bits (128 bits)
      val data_rd_req = in Bool()
      val data_rd_type = in Bits (3 bits)
      val data_rd_addr = in Bits (32 bits)
      val data_rd_preld = in Bool()
      val data_wr_req = in Bool()
      val data_wr_type = in Bits (3 bits)
      val data_wr_addr = in Bits (32 bits)
      val data_wr_wstrb = in Bits (4 bits)
      val data_wr_data = in Bits (128 bits)
    }

    val output = new Bundle {
      val arid = out Bits (4 bits)
      val araddr = out Bits (32 bits)
      val arlen = out Bits (8 bits)
      val arsize = out Bits (3 bits)
      val arburst = out Bits (2 bits)
      val arlock = out Bits (2 bits)
      val arcache = out Bits (4 bits)
      val arprot = out Bits (3 bits)
      val arvalid = out Bool()
      val rready = out Bool()
      val awid = out Bits (4 bits)
      val awaddr = out Bits (32 bits)
      val awlen = out Bits (8 bits)
      val awsize = out Bits (3 bits)
      val awburst = out Bits (2 bits)
      val awlock = out Bits (2 bits)
      val awcache = out Bits (4 bits)
      val awprot = out Bits (3 bits)
      val awvalid = out Bool()
      val wid = out Bits (4 bits)
      val wdata = out Bits (32 bits)
      val wstrb = out Bits (4 bits)
      val wlast = out Bool()
      val wvalid = out Bool()
      val bready = out Bool()
      val inst_rd_rdy = out Bool()
      val inst_ret_valid = out Bool()
      val inst_ret_last = out Bool()
      val inst_ret_data = out Bits (32 bits)
      val inst_wr_rdy = out Bool()
      val data_rd_rdy = out Bool()
      val data_ret_valid = out Bool()
      val data_ret_last = out Bool()
      val data_ret_data = out Bits (32 bits)
      val data_wr_rdy = out Bool()
      val write_buffer_empty = out Bool()
    }
  }

  // output registers (reset only where the Verilog resets them)
  val arid    = Reg(Bits(4 bits))
  val araddr  = Reg(Bits(32 bits))
  val arlen   = Reg(Bits(8 bits))
  val arsize  = Reg(Bits(3 bits))
  val arvalid = Reg(Bool()) init (False)
  val rready  = Reg(Bool()) init (True)
  val awaddr  = Reg(Bits(32 bits))
  val awlen   = Reg(Bits(8 bits))
  val awsize  = Reg(Bits(3 bits))
  val awvalid = Reg(Bool()) init (False)
  val wdata   = Reg(Bits(32 bits))
  val wstrb   = Reg(Bits(4 bits))
  val wlast   = Reg(Bool()) init (False)
  val wvalid  = Reg(Bool()) init (False)
  val bready  = Reg(Bool()) init (False)

  // AXI read data channel is always ready after reset.
  rready.allowUnsetRegToAvoidLatch

  io.output.arid    := arid
  io.output.araddr  := araddr
  io.output.arlen   := arlen
  io.output.arsize  := arsize
  io.output.arvalid := arvalid
  io.output.rready  := rready
  io.output.awaddr  := awaddr
  io.output.awlen   := awlen
  io.output.awsize  := awsize
  io.output.awvalid := awvalid
  io.output.wdata   := wdata
  io.output.wstrb   := wstrb
  io.output.wlast   := wlast
  io.output.wvalid  := wvalid
  io.output.bready  := bready

  // fixed signal
  io.output.arburst := B(1, 2 bits)
  io.output.arlock  := B(0, 2 bits)
  io.output.arcache := B(0, 4 bits)
  io.output.arprot  := B(0, 3 bits)
  io.output.awid    := B(1, 4 bits)
  io.output.awburst := B(1, 2 bits)
  io.output.awlock  := B(0, 2 bits)
  io.output.awcache := B(0, 4 bits)
  io.output.awprot  := B(0, 3 bits)
  io.output.wid     := B(1, 4 bits)

  io.output.inst_wr_rdy := True

  // state encodings (literal, as in the Verilog)
  val read_requst_empty     = B(0, 1 bits)
  val read_requst_ready     = B(1, 1 bits)
  val read_respond_empty    = B(0, 1 bits)
  val read_respond_transfer = B(1, 1 bits)
  val write_request_empty   = B"3'b000"
  val write_addr_ready      = B"3'b001"
  val write_data_ready      = B"3'b010"
  val write_all_ready       = B"3'b011"
  val write_data_transform  = B"3'b100"
  val write_data_wait       = B"3'b101"
  val write_wait_b          = B"3'b110"

  val read_requst_state  = Reg(Bits(1 bits)) init (read_requst_empty)
  val read_respond_state = Reg(Bits(1 bits)) init (read_respond_empty)
  val write_requst_state = Reg(Bits(3 bits)) init (write_request_empty)

  val write_buffer_data = Reg(Bits(128 bits)) init (B(0, 128 bits))
  val write_buffer_num  = Reg(Bits(3 bits)) init (B(0, 3 bits))

  val write_wait_enable = !(write_requst_state === write_request_empty)

  val rd_requst_state_is_empty = read_requst_state === read_requst_empty
  val rd_requst_can_receive =
    rd_requst_state_is_empty && !(write_wait_enable && !(io.input.bvalid && bready))

  val data_rd_wins = io.input.data_rd_req && (!io.input.data_rd_preld || !io.input.inst_rd_req)
  val inst_rd_wins = io.input.inst_rd_req && (!io.input.data_rd_req || io.input.data_rd_preld)

  io.output.write_buffer_empty := (write_buffer_num === B(0, 3 bits)) && !write_wait_enable

  io.output.data_rd_rdy := rd_requst_can_receive && (!io.input.data_rd_preld || !io.input.inst_rd_req)
  io.output.inst_rd_rdy := rd_requst_can_receive && (!io.input.data_rd_req || io.input.data_rd_preld)

  // read type must be cache line
  val data_rd_cache_line = io.input.data_rd_type === B"3'b100"
  val data_real_rd_size  = Mux(data_rd_cache_line, B"3'b010", io.input.data_rd_type)
  val data_real_rd_len   = Mux(data_rd_cache_line, B(3, 8 bits), B(0, 8 bits))

  val inst_rd_cache_line = io.input.inst_rd_type === B"3'b100"
  val inst_real_rd_size  = Mux(inst_rd_cache_line, B"3'b010", io.input.inst_rd_type)
  val inst_real_rd_len   = Mux(inst_rd_cache_line, B(3, 8 bits), B(0, 8 bits))

  // write size can be special
  val data_wr_cache_line = io.input.data_wr_type === B"3'b100"
  val data_real_wr_size  = Mux(data_wr_cache_line, B"3'b010", io.input.data_wr_type)
  val data_real_wr_len   = Mux(data_wr_cache_line, B(3, 8 bits), B(0, 8 bits))

  io.output.inst_ret_valid := !io.input.rid(0) && io.input.rvalid
  io.output.inst_ret_last  := !io.input.rid(0) && io.input.rlast
  io.output.inst_ret_data  := io.input.rdata // this signal needed buffer???
  io.output.data_ret_valid := io.input.rid(0) && io.input.rvalid
  io.output.data_ret_last  := io.input.rid(0) && io.input.rlast
  io.output.data_ret_data  := io.input.rdata

  io.output.data_wr_rdy := write_requst_state === write_request_empty

  val write_buffer_last = write_buffer_num === B(1, 3 bits)

  // read request state machine
  switch(read_requst_state) {
    is(read_requst_empty) {
      when(data_rd_wins) {
        when(write_wait_enable) {
          when(io.input.bvalid && bready) { // when wait write back, stop send read request. easiest way.
            read_requst_state := read_requst_ready
            arid    := B(1, 4 bits)
            araddr  := io.input.data_rd_addr
            arsize  := data_real_rd_size
            arlen   := data_real_rd_len
            arvalid := True
          }
        } otherwise {
          read_requst_state := read_requst_ready
          arid    := B(1, 4 bits)
          araddr  := io.input.data_rd_addr
          arsize  := data_real_rd_size
          arlen   := data_real_rd_len
          arvalid := True
        }
      }.elsewhen(inst_rd_wins) {
        when(write_wait_enable) {
          when(io.input.bvalid && bready) {
            read_requst_state := read_requst_ready
            arid    := B(0, 4 bits)
            araddr  := io.input.inst_rd_addr
            arsize  := inst_real_rd_size
            arlen   := inst_real_rd_len
            arvalid := True
          }
        } otherwise {
          read_requst_state := read_requst_ready
          arid    := B(0, 4 bits)
          araddr  := io.input.inst_rd_addr
          arsize  := inst_real_rd_size
          arlen   := inst_real_rd_len
          arvalid := True
        }
      }
    }
    is(read_requst_ready) {
      when(io.input.arready && arid(0)) {
        read_requst_state := read_requst_empty
        arvalid := False
      }.elsewhen(io.input.arready && !arid(0)) {
        read_requst_state := read_requst_empty
        arvalid := False
      }
    }
  }

  // read respond state machine
  switch(read_respond_state) {
    is(read_respond_empty) {
      when(io.input.rvalid && rready) {
        read_respond_state := read_respond_transfer
      }
    }
    is(read_respond_transfer) {
      when(io.input.rlast && io.input.rvalid) {
        read_respond_state := read_respond_empty
      }
    }
  }

  // write request state machine
  switch(write_requst_state) {
    is(write_request_empty) {
      when(io.input.data_wr_req) {
        write_requst_state := write_data_wait
        awaddr  := io.input.data_wr_addr
        awsize  := data_real_wr_size
        awlen   := data_real_wr_len
        awvalid := True
        wdata   := io.input.data_wr_data(31 downto 0) // from write 128 bit buffer
        wstrb   := io.input.data_wr_wstrb

        write_buffer_data := B(0, 32 bits) ## io.input.data_wr_data(127 downto 32)

        when(io.input.data_wr_type === B"3'b100") {
          write_buffer_num := B"3'b011"
        } otherwise {
          write_buffer_num := B(0, 3 bits)
          wlast := True
        }
      }
    }
    is(write_data_wait) {
      when(io.input.awready) {
        write_requst_state := write_data_transform
        awvalid := False
        wvalid  := True
      }
    }
    is(write_data_transform) {
      when(io.input.wready) {
        when(wlast) {
          write_requst_state := write_wait_b
          wvalid := False
          wlast  := False
          bready := True
        } otherwise {
          when(write_buffer_last) {
            wlast := True
          }

          write_requst_state := write_data_transform

          wdata  := write_buffer_data(31 downto 0)
          wvalid := True
          write_buffer_data := B(0, 32 bits) ## write_buffer_data(127 downto 32)
          write_buffer_num  := (write_buffer_num.asUInt - 1).asBits
        }
      }
    }
    is(write_wait_b) {
      when(io.input.bvalid && bready) {
        write_requst_state := write_request_empty
        bready := False
      }
    }
    default {
      write_requst_state := write_request_empty
    }
  }
}
