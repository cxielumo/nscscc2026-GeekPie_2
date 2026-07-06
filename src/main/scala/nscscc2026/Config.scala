package nscscc2026

import spinal.core._
import spinal.core.sim._

object Config {
  val spinal = SpinalConfig(
    targetDirectory = "chiplab/IP/myCPU",
    defaultConfigForClockDomains = ClockDomainConfig(
      resetActiveLevel = HIGH
    ),
    onlyStdLogicVectorAtTopLevelIo = false,
    oneFilePerComponent = true
  )

  val sim = SimConfig.withConfig(spinal).withFstWave
}

object GenerateVerilog extends App {
  Config.spinal.generateVerilog(Top())
}
