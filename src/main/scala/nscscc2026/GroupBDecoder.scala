package nscscc2026

import spinal.core._

/**
  * Side-effect-free decoder for the third and fourth instruction positions.
  * Unsupported control/privileged instructions remain in the shared IF/ID
  * queue and are decoded later by Group A at the head.
  */
case class GroupBDecoder() extends Component {
  setDefinitionName("group_b_decoder")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val valid = in Bool()
      val inst = in Bits(32 bits)
      val pc = in Bits(32 bits)
      val rjValue = in Bits(32 bits)
      val rkdValue = in Bits(32 bits)
    }
    val output = new Bundle {
      val lane = out(IssueLane4())
      val supported = out Bool()
      val rjAddr = out Bits(5 bits)
      val rkdAddr = out Bits(5 bits)
      val needRj = out Bool()
      val needRkd = out Bool()
    }
  }

  val inst = io.input.inst
  val op3126 = Tools.decode(inst(31 downto 26))
  val op2522 = Tools.decode(inst(25 downto 22))
  val op2120 = Tools.decode(inst(21 downto 20))
  val op1915 = Tools.decode(inst(19 downto 15))
  val rd = inst(4 downto 0)
  val rj = inst(9 downto 5)
  val rk = inst(14 downto 10)

  def opReg(code: Int): Bool =
    op3126(0x00) && op2522(0x0) && op2120(0x1) && op1915(code)

  val addW = opReg(0x00)
  val subW = opReg(0x02)
  val slt = opReg(0x04)
  val sltu = opReg(0x05)
  val nor = opReg(0x08)
  val and = opReg(0x09)
  val or = opReg(0x0a)
  val xor = opReg(0x0b)
  val orn = opReg(0x0c)
  val andn = opReg(0x0d)
  val sllW = opReg(0x0e)
  val srlW = opReg(0x0f)
  val sraW = opReg(0x10)
  val mulW = opReg(0x18)
  val mulhW = opReg(0x19)
  val mulhWu = opReg(0x1a)
  val divW = op3126(0x00) && op2522(0x0) && op2120(0x2) && op1915(0x00)
  val modW = op3126(0x00) && op2522(0x0) && op2120(0x2) && op1915(0x01)
  val divWu = op3126(0x00) && op2522(0x0) && op2120(0x2) && op1915(0x02)
  val modWu = op3126(0x00) && op2522(0x0) && op2120(0x2) && op1915(0x03)
  val slliW = op3126(0x00) && op2522(0x1) && op2120(0x0) && op1915(0x01)
  val srliW = op3126(0x00) && op2522(0x1) && op2120(0x0) && op1915(0x09)
  val sraiW = op3126(0x00) && op2522(0x1) && op2120(0x0) && op1915(0x11)
  val slti = op3126(0x00) && op2522(0x8)
  val sltui = op3126(0x00) && op2522(0x9)
  val addiW = op3126(0x00) && op2522(0xa)
  val andi = op3126(0x00) && op2522(0xd)
  val ori = op3126(0x00) && op2522(0xe)
  val xori = op3126(0x00) && op2522(0xf)
  val ldB = op3126(0x0a) && op2522(0x0)
  val ldH = op3126(0x0a) && op2522(0x1)
  val ldW = op3126(0x0a) && op2522(0x2)
  val stB = op3126(0x0a) && op2522(0x4)
  val stH = op3126(0x0a) && op2522(0x5)
  val stW = op3126(0x0a) && op2522(0x6)
  val ldBu = op3126(0x0a) && op2522(0x8)
  val ldHu = op3126(0x0a) && op2522(0x9)
  val lu12iW = op3126(0x05) && !inst(25)
  val pcaddi = op3126(0x06) && !inst(25)
  val pcaddu12i = op3126(0x07) && !inst(25)

  val load = ldB || ldH || ldW || ldBu || ldHu
  val store = stB || stH || stW
  val memory = load || store
  val multiply = mulW || mulhW || mulhWu
  val divide = divW || divWu || modW || modWu
  val simpleAlu = addW || subW || slt || sltu || nor || and || or || xor ||
    orn || andn || sllW || srlW || sraW || slliW || srliW || sraiW ||
    slti || sltui || addiW || andi || ori || xori || lu12iW || pcaddi ||
    pcaddu12i
  val supported = simpleAlu || multiply || divide || memory

  val registerBinary = addW || subW || slt || sltu || nor || and || or || xor ||
    orn || andn || sllW || srlW || sraW || multiply || divide
  val needRj = registerBinary || slliW || srliW || sraiW || slti || sltui ||
    addiW || andi || ori || xori || memory
  val needRkd = registerBinary || store
  val srcRegIsRd = store
  val rkdAddr = Mux(srcRegIsRd, rd, rk)

  val i12 = inst(21 downto 10)
  val i20 = inst(24 downto 5)
  val needUi5 = slliW || srliW || sraiW
  val needSi12 = addiW || slti || sltui || memory
  val needUi12 = andi || ori || xori
  val needSi20 = lu12iW || pcaddu12i
  val needSi20Pc = pcaddi
  val imm = Mux(needUi5, B(0, 27 bits) ## rk, B(0, 32 bits)) |
    Mux(needSi12, i12.asSInt.resize(32).asBits, B(0, 32 bits)) |
    Mux(needUi12, B(0, 20 bits) ## i12, B(0, 32 bits)) |
    Mux(needSi20, i20 ## B(0, 12 bits), B(0, 32 bits)) |
    Mux(needSi20Pc, (i20 ## B(0, 2 bits)).asSInt.resize(32).asBits,
      B(0, 32 bits))
  val src1IsPc = pcaddi || pcaddu12i
  val src2IsImm = needUi5 || needSi12 || needUi12 || needSi20 || needSi20Pc
  val src1 = Mux(src1IsPc, io.input.pc, io.input.rjValue)
  val src2 = Mux(src2IsImm, imm, io.input.rkdValue)

  val aluOp = Bits(14 bits)
  aluOp := B(0, 14 bits)
  aluOp(0) := addW || addiW || memory || pcaddi || pcaddu12i
  aluOp(1) := subW
  aluOp(2) := slt || slti
  aluOp(3) := sltu || sltui
  aluOp(4) := and || andi
  aluOp(5) := nor
  aluOp(6) := or || ori
  aluOp(7) := xor || xori
  aluOp(8) := sllW || slliW
  aluOp(9) := srlW || srliW
  aluOp(10) := sraW || sraiW
  aluOp(11) := lu12iW
  aluOp(12) := andn
  aluOp(13) := orn

  val mulOp = Bits(4 bits)
  mulOp(0) := mulW
  mulOp(1) := mulhW || mulhWu
  mulOp(2) := divW || divWu
  mulOp(3) := modW || modWu
  val mulSign = mulW || mulhW || divW || modW
  val memByte = ldB || ldBu || stB
  val memHalf = ldH || ldHu || stH

  val capability = Bits(8 bits)
  capability := B(0, 8 bits)
  when(simpleAlu) {
    capability := B(0x30, 8 bits) // Group B slot0/slot1
  } elsewhen(multiply) {
    capability := B(0xa0, 8 bits) // Group B slot1/slot3
  } elsewhen(divide) {
    capability := B(0x40, 8 bits) // Group B slot2
  } elsewhen(memory) {
    capability := B(0x90, 8 bits) // Group B slot0/slot3
  }

  io.output.supported := supported
  io.output.rjAddr := rj
  io.output.rkdAddr := rkdAddr
  io.output.needRj := needRj
  io.output.needRkd := needRkd

  val lane = io.output.lane
  lane.valid := io.input.valid && supported
  lane.pc := io.input.pc
  lane.inst := inst
  lane.exception := False
  lane.exceptionNum := B(0, 16 bits)
  lane.capability := capability
  lane.issueSlot := B(0, 3 bits)
  lane.issueSlotValid := False
  lane.aluOp := aluOp
  lane.src1 := src1
  lane.src2 := src2
  lane.rjValue := io.input.rjValue
  lane.rkdValue := io.input.rkdValue
  lane.mulOp := mulOp
  lane.mulSign := mulSign
  lane.grWe := !store
  lane.dest := rd
  lane.result := B(0, 32 bits)
  lane.mulResult := B(0, 64 bits)
  lane.load := load
  lane.store := store
  lane.memSize := memHalf ## memByte
  lane.memSignExtended := ldB || ldH
  lane.instLdEn := B(0, 3 bits) ## ldW ## ldHu ## ldH ## ldBu ## ldB
  lane.instStEn := B(0, 5 bits) ## stW ## stH ## stB
  lane.memAddr := (src1.asUInt + src2.asUInt).asBits
  lane.memData := io.input.rkdValue
  lane.memPaddr := B(0, 32 bits)
}
