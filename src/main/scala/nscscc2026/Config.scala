package nscscc2026

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}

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
  DifftestVerilogGuard.wrap(Paths.get(Config.spinal.targetDirectory, "core_top.v"))
}

object DifftestVerilogGuard {
  private val beginMarker = "  DifftestInstrCommit core_difftestInstrCommit ("
  private val endMarker   = "  DifftestGRegState core_difftestGRegState ("
  private val guardBegin  = "`ifdef DIFFTEST_EN"
  private val guardEnd    = "`endif"

  def wrap(path: Path): Unit = {
    val text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8)
    if (text.contains(s"$guardBegin\n$beginMarker")) {
      return
    }

    val begin = text.indexOf(beginMarker)
    require(begin >= 0, s"Cannot find difftest instance block begin in $path")

    val lastInstance = text.indexOf(endMarker, begin)
    require(lastInstance >= 0, s"Cannot find difftest instance block end in $path")

    val end = text.indexOf("\n  );", lastInstance)
    require(end >= 0, s"Cannot find difftest instance terminator in $path")

    val insertEnd = end + "\n  );".length
    val updated =
      text.substring(0, begin) +
        guardBegin + "\n" +
        text.substring(begin, insertEnd) +
        "\n" + guardEnd +
        text.substring(insertEnd)

    Files.write(path, updated.getBytes(StandardCharsets.UTF_8))
  }
}
