package nscscc2026

import spinal.core._

case class FetchRequestPayload() extends Bundle {
  val pc       = Bits(32 bits)
  val synthetic = Bool()
  val excp     = Bool()
  val excpNum  = Bits(4 bits)
  val btbTarget = Bits(32 bits)
  val btbIndex = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btbTaken = Bool()
  val btbEn    = Bool()
  val btb1Target = Bits(32 bits)
  val btb1Index = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb1Taken = Bool()
  val btb1En    = Bool()
  val btb2Target = Bits(32 bits)
  val btb2Index = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb2Taken = Bool()
  val btb2En    = Bool()
  val btb3Target = Bits(32 bits)
  val btb3Index = Bits(CpuDefs.BTB_INDEX_WD bits)
  val btb3Taken = Bool()
  val btb3En    = Bool()
  val fetchTwo = Bool()
  val fetchCount = UInt(3 bits)
}

case class PipelinedIfStage() extends Component {
  setDefinitionName("if_stage")
  noIoPrefix()

  val io = new Bundle {
    val input = new Bundle {
      val if_to_id_ready = in Bool()
      val br_bus = in Bits(CpuDefs.BR_BUS_WD bits)
      val excp_flush = in Bool()
      val ertn_flush = in Bool()
      val refetch_flush = in Bool()
      val icacop_flush = in Bool()
      val wb_pc = in Bits(32 bits)
      val csr_eentry = in Bits(32 bits)
      val csr_era = in Bits(32 bits)
      val excp_tlbrefill = in Bool()
      val csr_tlbrentry = in Bits(32 bits)
      val has_int = in Bool()
      val idle_flush = in Bool()
      val inst_addr_ok = in Bool()
      val inst_data_ok = in Bool()
      val inst_rdata = in Bits(32 bits)
      val inst_rdata_next = in Bits(32 bits)
      val inst_rdata_next_valid = in Bool()
      val inst_rdata_next2 = in Bits(32 bits)
      val inst_rdata_next2_valid = in Bool()
      val inst_rdata_next3 = in Bits(32 bits)
      val inst_rdata_next3_valid = in Bool()
      val csr_pg = in Bool()
      val csr_da = in Bool()
      val csr_dmw0 = in Bits(32 bits)
      val csr_dmw1 = in Bits(32 bits)
      val csr_plv = in Bits(2 bits)
      val csr_datf = in Bits(2 bits)
      val disable_cache = in Bool()
      val btb_ret_pc = in Bits(32 bits)
      val btb_taken = in Bool()
      val btb_en = in Bool()
      val btb_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val btb1_ret_pc = in Bits(32 bits)
      val btb1_taken = in Bool()
      val btb1_en = in Bool()
      val btb1_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val btb2_ret_pc = in Bits(32 bits)
      val btb2_taken = in Bool()
      val btb2_en = in Bool()
      val btb2_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val btb3_ret_pc = in Bits(32 bits)
      val btb3_taken = in Bool()
      val btb3_en = in Bool()
      val btb3_index = in Bits(CpuDefs.BTB_INDEX_WD bits)
      val inst_tlb_valid = in Bool()
      val inst_tlb_found = in Bool()
      val inst_tlb_v = in Bool()
      val inst_tlb_mat = in Bits(2 bits)
      val inst_tlb_plv = in Bits(2 bits)
    }

    val output = new Bundle {
      val if_to_id_valid = out Bool()
      val id_slot1_valid = out Bool()
      val id_slot2_valid = out Bool()
      val id_slot3_valid = out Bool()
      val id_btb_target = out Bits(32 bits)
      val id_btb_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id_btb_taken = out Bool()
      val id_btb_en = out Bool()
      val id_excp = out Bool()
      val id_excp_num = out Bits(4 bits)
      val id_inst = out Bits(32 bits)
      val id_pc = out Bits(32 bits)
      val id1_btb_target = out Bits(32 bits)
      val id1_btb_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id1_btb_taken = out Bool()
      val id1_btb_en = out Bool()
      val id1_excp = out Bool()
      val id1_inst = out Bits(32 bits)
      val id1_pc = out Bits(32 bits)
      val id2_inst = out Bits(32 bits)
      val id2_pc = out Bits(32 bits)
      val id2_btb_target = out Bits(32 bits)
      val id2_btb_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id2_btb_taken = out Bool()
      val id2_btb_en = out Bool()
      val id3_inst = out Bits(32 bits)
      val id3_pc = out Bits(32 bits)
      val id3_btb_target = out Bits(32 bits)
      val id3_btb_index = out Bits(CpuDefs.BTB_INDEX_WD bits)
      val id3_btb_taken = out Bool()
      val id3_btb_en = out Bool()
      val inst_valid = out Bool()
      val inst_uncache_en = out Bool()
      val tlb_excp_cancel_req = out Bool()
      val fetch_pc = out Bits(32 bits)
      val fetch_en = out Bool()
      val inst_addr = out Bits(32 bits)
      val inst_tlb_addr = out Bits(32 bits)
      val inst_addr_trans_en = out Bool()
      val dmw0_en = out Bool()
      val dmw1_en = out Bool()
      val icache_repair_flush = out Bool()
    }
  }

  private val RequestDepth = 4
  private val RequestPtrWidth = log2Up(RequestDepth)
  private val ResponseDepth = 8
  private val ResponsePtrWidth = log2Up(ResponseDepth)

  val requests = Vec.fill(RequestDepth)(Reg(FetchRequestPayload()).initZero())
  val requestReadPtr = Reg(UInt(RequestPtrWidth bits)) init 0
  val requestWritePtr = Reg(UInt(RequestPtrWidth bits)) init 0
  val requestCount = Reg(UInt(log2Up(RequestDepth + 1) bits)) init 0

  val responses = Vec.fill(ResponseDepth)(Reg(IfToIdPayload()).initZero())
  val responseReadPtr = Reg(UInt(ResponsePtrWidth bits)) init 0
  val responseWritePtr = Reg(UInt(ResponsePtrWidth bits)) init 0
  val responseCount = Reg(UInt(log2Up(ResponseDepth + 1) bits)) init 0

  val idleLock = Reg(Bool()) init False
  val frontendLock = Reg(Bool()) init False

  // A stored candidate is used after reset, redirects, or request backpressure.
  val storedCandidatePc = Reg(Bits(32 bits)) init B(0x1c000000L, 32 bits)
  val storedCandidateValid = Reg(Bool()) init True

  // BTB and ITLB both return one cycle after cacheIssue.
  val predictionValid = Reg(Bool()) init False
  val predictionBasePc = Reg(Bits(32 bits)) init 0
  val resultWritePtr = Reg(UInt(RequestPtrWidth bits)) init 0
  val resultAddrTrans = Reg(Bool()) init False
  val resultDirectUncache = Reg(Bool()) init False

  val branchFlush = io.input.br_bus(32)
  val branchTarget = io.input.br_bus(31 downto 0)
  val pipeFlush = io.input.excp_flush || io.input.ertn_flush ||
    io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush
  val externalFlush = pipeFlush || branchFlush

  val excpEntry = Mux(io.input.excp_tlbrefill, io.input.csr_tlbrentry, io.input.csr_eentry)
  val wbPcPlus4 = (io.input.wb_pc.asUInt + U(4, 32 bits)).asBits
  val pipeEntry = Mux(io.input.ertn_flush, io.input.csr_era, wbPcPlus4)
  val redirectPc = Mux(io.input.excp_flush, excpEntry,
    Mux(io.input.ertn_flush || io.input.refetch_flush || io.input.icacop_flush || io.input.idle_flush,
      pipeEntry, branchTarget))

  // A translated MAT=0 result still marks the ICache request as uncached, but
  // it no longer controls the same-cycle next-PC choice. If that request was
  // optimistically marked fetchTwo, the existing missing-second-word repair
  // restarts at PC+4 when the uncached response arrives.
  val tlbMatUncacheForIcache = io.input.inst_tlb_mat === B(0, 2 bits)
  val resultTranslationUncacheForIcache = resultDirectUncache ||
    (predictionValid && resultAddrTrans && tlbMatUncacheForIcache)
  for (signal <- Seq(tlbMatUncacheForIcache, resultTranslationUncacheForIcache)) {
    signal.addAttribute("keep", "true")
    signal.addAttribute("max_fanout", "8")
  }
  // Direct/DMW uncache is known when the request is issued and remains a
  // conservative single-word fetch. TLB cacheability arrives later, so the
  // frontend speculates two words and repairs only a translated MAT=0 response.
  val resultLineWords = U(4, 3 bits) - predictionBasePc(3 downto 2).asUInt.resize(3)
  val resultFetchCount = Mux(predictionValid && !resultDirectUncache,
    resultLineWords, U(1, 3 bits))
  val resultFetchTwo = resultFetchCount >= U(2, 3 bits)
  val fallThroughPc4 = (predictionBasePc.asUInt + U(4, 32 bits)).asBits
  val fallThroughPc8 = (predictionBasePc.asUInt + U(8, 32 bits)).asBits
  val fallThroughWide = (predictionBasePc.asUInt +
    (resultFetchCount.resize(32) << 2).resize(32)).asBits
  fallThroughPc4.addAttribute("keep", "true")
  fallThroughPc8.addAttribute("keep", "true")
  val candidateFromStored = storedCandidateValid

  def buildPredictedPc(): Bits = {
    val predictedFallThroughPc = Mux(resultFetchCount > U(2, 3 bits),
      fallThroughWide, Mux(resultFetchTwo, fallThroughPc8, fallThroughPc4))
    Mux(io.input.btb_en && io.input.btb_taken,
      io.input.btb_ret_pc,
      Mux(resultFetchTwo && io.input.btb1_en && io.input.btb1_taken,
        io.input.btb1_ret_pc,
        Mux(resultFetchCount >= U(3, 3 bits) && io.input.btb2_en && io.input.btb2_taken,
          io.input.btb2_ret_pc,
          Mux(resultFetchCount >= U(4, 3 bits) && io.input.btb3_en && io.input.btb3_taken,
            io.input.btb3_ret_pc, predictedFallThroughPc))))
  }

  def buildCandidatePc(): Bits = Mux(candidateFromStored, storedCandidatePc, buildPredictedPc())

  val predictedPc = buildPredictedPc()
  val candidateValid = storedCandidateValid || predictionValid
  val candidatePc = Mux(candidateFromStored, storedCandidatePc, predictedPc)
  val candidatePcBtb = buildCandidatePc()
  val candidatePcTlb = buildCandidatePc()
  val candidatePcIcache = buildCandidatePc()

  candidatePcBtb.addAttribute("keep", "true")
  candidatePcBtb.addAttribute("max_fanout", "32")
  candidatePcTlb.addAttribute("keep", "true")
  candidatePcTlb.addAttribute("max_fanout", "32")
  candidatePcIcache.addAttribute("keep", "true")
  candidatePcIcache.addAttribute("max_fanout", "32")

  val pagingMode = io.input.csr_pg && !io.input.csr_da
  val directMode = io.input.csr_da && !io.input.csr_pg
  val candidateDmw0 = ((io.input.csr_dmw0(0) && io.input.csr_plv === B(0, 2 bits)) ||
    (io.input.csr_dmw0(3) && io.input.csr_plv === B(3, 2 bits))) &&
    (candidatePc(31 downto 29) === io.input.csr_dmw0(31 downto 29)) && pagingMode
  val candidateDmw1 = ((io.input.csr_dmw1(0) && io.input.csr_plv === B(0, 2 bits)) ||
    (io.input.csr_dmw1(3) && io.input.csr_plv === B(3, 2 bits))) &&
    (candidatePc(31 downto 29) === io.input.csr_dmw1(31 downto 29)) && pagingMode
  val candidateAddrTrans = pagingMode && !candidateDmw0 && !candidateDmw1
  // Predicted targets and fall-through PCs are aligned by construction. Only
  // a stored candidate can originate from an unchecked architectural redirect.
  val candidateAdef = candidateFromStored && storedCandidatePc(1 downto 0).orR

  val tlbLookupValid = predictionValid && resultAddrTrans && io.input.inst_tlb_valid
  val tlbExcpTlbr = tlbLookupValid && !io.input.inst_tlb_found
  val tlbExcpPif = tlbLookupValid && io.input.inst_tlb_found && !io.input.inst_tlb_v
  val tlbExcpPpi = tlbLookupValid && io.input.inst_tlb_found && io.input.inst_tlb_v &&
    (io.input.csr_plv.asUInt > io.input.inst_tlb_plv.asUInt)
  val resultTlbExcp = tlbExcpTlbr || tlbExcpPif || tlbExcpPpi
  val resultTlbExcpNum = tlbExcpPpi ## tlbExcpPif ## tlbExcpTlbr ## False

  val totalBuffered = requestCount.resize(5) + responseCount.resize(5)
  val hasCredit = totalBuffered < U(ResponseDepth, 5 bits)
  val fetchRepair = Bool()
  val issueResourcesReady = candidateValid && hasCredit &&
    !frontendLock && !idleLock && !resultTlbExcp && !fetchRepair
  val issueAllowed = issueResourcesReady && !externalFlush
  val cacheIssueValid = issueAllowed && !candidateAdef
  val cacheIssue = cacheIssueValid && io.input.inst_addr_ok
  val syntheticIssue = issueAllowed && candidateAdef
  val requestAllocate = cacheIssue || syntheticIssue

  val requestHead = FetchRequestPayload()
  requestHead := requests(0)
  switch(requestReadPtr) {
    is(1) { requestHead := requests(1) }
    is(2) { requestHead := requests(2) }
    is(3) { requestHead := requests(3) }
  }

  val responseSpace = responseCount =/= ResponseDepth
  val requestReady = requestCount =/= 0 &&
    (requestHead.synthetic || io.input.inst_data_ok)
  val requestPopEligible = requestReady && responseSpace
  val requestPop = requestPopEligible && !externalFlush
  val responseHasSecond = requestHead.fetchTwo && io.input.inst_rdata_next_valid &&
    !requestHead.btbTaken && !requestHead.synthetic && !requestHead.excp
  val responseHasThird = requestHead.fetchCount >= U(3, 3 bits) && responseHasSecond &&
    io.input.inst_rdata_next2_valid && !requestHead.btb1Taken
  val responseHasFourth = requestHead.fetchCount >= U(4, 3 bits) && responseHasThird &&
    io.input.inst_rdata_next3_valid && !requestHead.btb2Taken
  val responseWordCount = UInt(3 bits)
  responseWordCount := U(1, 3 bits)
  when(responseHasFourth) {
    responseWordCount := U(4, 3 bits)
  } elsewhen(responseHasThird) {
    responseWordCount := U(3, 3 bits)
  } elsewhen(responseHasSecond) {
    responseWordCount := U(2, 3 bits)
  }
  // Cache misses can acknowledge the requested beat before every requested
  // word is available. Restart at the first missing word in that rare case.
  val repairCandidate = requestPopEligible &&
    (responseWordCount < requestHead.fetchCount) && !requestHead.btbTaken &&
    !requestHead.synthetic && !requestHead.excp
  val repairPc = (requestHead.pc.asUInt +
    (responseWordCount.resize(32) << 2).resize(32)).asBits
  fetchRepair := repairCandidate && !externalFlush

  // Top already ORs every external flush into ICache. Exporting the ungated
  // candidate removes the externalFlush -> fetchRepair reconvergent timing arc.
  io.output.icache_repair_flush := repairCandidate

  val incomingResponse = IfToIdPayload()
  incomingResponse.id_slot1_valid := responseHasSecond
  incomingResponse.id_slot2_valid := responseHasThird
  incomingResponse.id_slot3_valid := responseHasFourth
  incomingResponse.id_btb_target := requestHead.btbTarget
  incomingResponse.id_btb_index := requestHead.btbIndex
  incomingResponse.id_btb_taken := requestHead.btbTaken
  incomingResponse.id_btb_en := requestHead.btbEn
  incomingResponse.id_excp := requestHead.excp
  incomingResponse.id_excp_num := requestHead.excpNum
  incomingResponse.id_inst := Mux(requestHead.synthetic, B(0, 32 bits), io.input.inst_rdata)
  incomingResponse.id_pc := requestHead.pc
  incomingResponse.id1_btb_target := requestHead.btb1Target
  incomingResponse.id1_btb_index := requestHead.btb1Index
  incomingResponse.id1_btb_taken := requestHead.btb1Taken
  incomingResponse.id1_btb_en := requestHead.btb1En
  incomingResponse.id1_excp := False
  incomingResponse.id1_inst := io.input.inst_rdata_next
  incomingResponse.id1_pc := (requestHead.pc.asUInt + U(4, 32 bits)).asBits
  incomingResponse.id2_inst := io.input.inst_rdata_next2
  incomingResponse.id2_pc := (requestHead.pc.asUInt + U(8, 32 bits)).asBits
  incomingResponse.id2_btb_target := requestHead.btb2Target
  incomingResponse.id2_btb_index := requestHead.btb2Index
  incomingResponse.id2_btb_taken := requestHead.btb2Taken
  incomingResponse.id2_btb_en := requestHead.btb2En
  incomingResponse.id3_inst := io.input.inst_rdata_next3
  incomingResponse.id3_pc := (requestHead.pc.asUInt + U(12, 32 bits)).asBits
  incomingResponse.id3_btb_target := requestHead.btb3Target
  incomingResponse.id3_btb_index := requestHead.btb3Index
  incomingResponse.id3_btb_taken := requestHead.btb3Taken
  incomingResponse.id3_btb_en := requestHead.btb3En

  val responseHead = IfToIdPayload()
  responseHead := responses(0)
  switch(responseReadPtr) {
    is(1) { responseHead := responses(1) }
    is(2) { responseHead := responses(2) }
    is(3) { responseHead := responses(3) }
    is(4) { responseHead := responses(4) }
    is(5) { responseHead := responses(5) }
    is(6) { responseHead := responses(6) }
    is(7) { responseHead := responses(7) }
  }

  val storedResponseValid = responseCount =/= 0
  val directResponseValid = requestPop && !storedResponseValid
  val visibleResponse = IfToIdPayload()
  visibleResponse := incomingResponse
  when(storedResponseValid) {
    visibleResponse := responseHead
  }

  val responsePop = storedResponseValid && io.input.if_to_id_ready
  val responseBypass = directResponseValid && io.input.if_to_id_ready
  val responseEnqueue = requestPop && !responseBypass

  // Request descriptor FIFO and one-cycle BTB/ITLB result write-back.
  when(externalFlush || fetchRepair) {
    requestReadPtr := 0
    requestWritePtr := 0
    requestCount := 0
  } otherwise {
    when(requestAllocate) {
      requests(requestWritePtr).pc := candidatePc
      requests(requestWritePtr).synthetic := syntheticIssue
      requests(requestWritePtr).excp := syntheticIssue
      requests(requestWritePtr).excpNum := Mux(syntheticIssue, B"4'b0001", B"4'b0000")
      requests(requestWritePtr).btbTarget := B(0, 32 bits)
      requests(requestWritePtr).btbIndex := B(0, CpuDefs.BTB_INDEX_WD bits)
      requests(requestWritePtr).btbTaken := False
      requests(requestWritePtr).btbEn := False
      requests(requestWritePtr).btb1Target := B(0, 32 bits)
      requests(requestWritePtr).btb1Index := B(0, CpuDefs.BTB_INDEX_WD bits)
      requests(requestWritePtr).btb1Taken := False
      requests(requestWritePtr).btb1En := False
      requests(requestWritePtr).btb2Target := B(0, 32 bits)
      requests(requestWritePtr).btb2Index := B(0, CpuDefs.BTB_INDEX_WD bits)
      requests(requestWritePtr).btb2Taken := False
      requests(requestWritePtr).btb2En := False
      requests(requestWritePtr).btb3Target := B(0, 32 bits)
      requests(requestWritePtr).btb3Index := B(0, CpuDefs.BTB_INDEX_WD bits)
      requests(requestWritePtr).btb3Taken := False
      requests(requestWritePtr).btb3En := False
      requests(requestWritePtr).fetchTwo := False
      requests(requestWritePtr).fetchCount := U(1, 3 bits)
      requestWritePtr := requestWritePtr + 1
    }

    when(predictionValid) {
      requests(resultWritePtr).btbTarget := io.input.btb_ret_pc
      requests(resultWritePtr).btbIndex := io.input.btb_index
      requests(resultWritePtr).btbTaken := io.input.btb_taken
      requests(resultWritePtr).btbEn := io.input.btb_en
      requests(resultWritePtr).btb1Target := io.input.btb1_ret_pc
      requests(resultWritePtr).btb1Index := io.input.btb1_index
      requests(resultWritePtr).btb1Taken := io.input.btb1_taken
      requests(resultWritePtr).btb1En := io.input.btb1_en
      requests(resultWritePtr).btb2Target := io.input.btb2_ret_pc
      requests(resultWritePtr).btb2Index := io.input.btb2_index
      requests(resultWritePtr).btb2Taken := io.input.btb2_taken
      requests(resultWritePtr).btb2En := io.input.btb2_en
      requests(resultWritePtr).btb3Target := io.input.btb3_ret_pc
      requests(resultWritePtr).btb3Index := io.input.btb3_index
      requests(resultWritePtr).btb3Taken := io.input.btb3_taken
      requests(resultWritePtr).btb3En := io.input.btb3_en
      val predictedFetchCount = Mux(io.input.btb_en && io.input.btb_taken,
        U(1, 3 bits), Mux(resultFetchTwo && io.input.btb1_en && io.input.btb1_taken,
          U(2, 3 bits), Mux(resultFetchCount >= U(3, 3 bits) &&
            io.input.btb2_en && io.input.btb2_taken, U(3, 3 bits), resultFetchCount)))
      requests(resultWritePtr).fetchTwo := predictedFetchCount >= U(2, 3 bits)
      requests(resultWritePtr).fetchCount := predictedFetchCount
      requests(resultWritePtr).excp := resultTlbExcp
      requests(resultWritePtr).excpNum := resultTlbExcpNum
    }

    when(requestPop) {
      requestReadPtr := requestReadPtr + 1
    }

    switch(requestPop ## requestAllocate) {
      is(B"2'b01") { requestCount := requestCount + 1 }
      is(B"2'b10") { requestCount := requestCount - 1 }
    }
  }

  // Bypass an empty response FIFO to avoid adding another cycle on the normal
  // path. The FIFO still absorbs all downstream stalls.
  when(externalFlush) {
    responseReadPtr := 0
    responseWritePtr := 0
    responseCount := 0
  } otherwise {
    when(responseEnqueue) {
      responses(responseWritePtr) := incomingResponse
      responseWritePtr := responseWritePtr + 1
    }
    when(responsePop) {
      responseReadPtr := responseReadPtr + 1
    }
    switch(responsePop ## responseEnqueue) {
      is(B"2'b01") { responseCount := responseCount + 1 }
      is(B"2'b10") { responseCount := responseCount - 1 }
    }
  }

  // PC generation and prediction pipeline.
  when(externalFlush) {
    storedCandidatePc := redirectPc
    storedCandidateValid := True
    predictionValid := False
    frontendLock := False
  } elsewhen(fetchRepair) {
    storedCandidatePc := repairPc
    storedCandidateValid := True
    predictionValid := False
    frontendLock := False
  } elsewhen(resultTlbExcp) {
    storedCandidateValid := False
    predictionValid := False
    frontendLock := True
  } otherwise {
    predictionValid := cacheIssue
    when(cacheIssue) {
      predictionBasePc := candidatePc
      resultWritePtr := requestWritePtr
      resultAddrTrans := candidateAddrTrans
      resultDirectUncache :=
        (directMode && io.input.csr_datf === B(0, 2 bits)) ||
        (candidateDmw0 && io.input.csr_dmw0(5 downto 4) === B(0, 2 bits)) ||
        (candidateDmw1 && io.input.csr_dmw1(5 downto 4) === B(0, 2 bits)) ||
        io.input.disable_cache
    }

    when(requestAllocate && candidateFromStored) {
      storedCandidateValid := False
    }
    when(predictionValid && !cacheIssue) {
      storedCandidatePc := predictedPc
      storedCandidateValid := True
    }
    when(syntheticIssue) {
      storedCandidateValid := False
      frontendLock := True
    }
  }

  when(io.input.idle_flush && !io.input.has_int) {
    idleLock := True
  } elsewhen(io.input.has_int) {
    idleLock := False
  }

  io.output.if_to_id_valid := storedResponseValid || directResponseValid
  io.output.id_slot1_valid := visibleResponse.id_slot1_valid
  io.output.id_slot2_valid := visibleResponse.id_slot2_valid
  io.output.id_slot3_valid := visibleResponse.id_slot3_valid
  io.output.id_btb_target := visibleResponse.id_btb_target
  io.output.id_btb_index := visibleResponse.id_btb_index
  io.output.id_btb_taken := visibleResponse.id_btb_taken
  io.output.id_btb_en := visibleResponse.id_btb_en
  io.output.id_excp := visibleResponse.id_excp
  io.output.id_excp_num := visibleResponse.id_excp_num
  io.output.id_inst := visibleResponse.id_inst
  io.output.id_pc := visibleResponse.id_pc
  io.output.id1_btb_target := visibleResponse.id1_btb_target
  io.output.id1_btb_index := visibleResponse.id1_btb_index
  io.output.id1_btb_taken := visibleResponse.id1_btb_taken
  io.output.id1_btb_en := visibleResponse.id1_btb_en
  io.output.id1_excp := visibleResponse.id1_excp
  io.output.id1_inst := visibleResponse.id1_inst
  io.output.id1_pc := visibleResponse.id1_pc
  io.output.id2_inst := visibleResponse.id2_inst
  io.output.id2_pc := visibleResponse.id2_pc
  io.output.id2_btb_target := visibleResponse.id2_btb_target
  io.output.id2_btb_index := visibleResponse.id2_btb_index
  io.output.id2_btb_taken := visibleResponse.id2_btb_taken
  io.output.id2_btb_en := visibleResponse.id2_btb_en
  io.output.id3_inst := visibleResponse.id3_inst
  io.output.id3_pc := visibleResponse.id3_pc
  io.output.id3_btb_target := visibleResponse.id3_btb_target
  io.output.id3_btb_index := visibleResponse.id3_btb_index
  io.output.id3_btb_taken := visibleResponse.id3_btb_taken
  io.output.id3_btb_en := visibleResponse.id3_btb_en

  io.output.inst_valid := cacheIssueValid
  io.output.inst_uncache_en := resultTranslationUncacheForIcache
  io.output.tlb_excp_cancel_req := resultTlbExcp
  io.output.fetch_pc := candidatePcBtb
  io.output.fetch_en := cacheIssue
  io.output.inst_addr := candidatePcIcache
  io.output.inst_tlb_addr := candidatePcTlb
  io.output.inst_addr_trans_en := candidateAddrTrans
  io.output.dmw0_en := candidateDmw0
  io.output.dmw1_en := candidateDmw1
}
