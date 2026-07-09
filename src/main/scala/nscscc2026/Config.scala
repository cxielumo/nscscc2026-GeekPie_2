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
  val coreTopPath = Paths.get(Config.spinal.targetDirectory, "core_top.v")
  DifftestVerilogGuard.wrap(coreTopPath)
}

object DifftestVerilogGuard {
  private val beginMarker = raw"(?m)^  DifftestInstrCommit\s+\S+\s+\(".r
  private val endMarker   = raw"(?m)^  DifftestGRegState\s+\S+\s+\(".r
  private val guardBegin  = "`ifdef DIFFTEST_EN"
  private val guardEnd    = "`endif"

  def wrap(path: Path): Unit = {
    val text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8)

    val begin = beginMarker.findFirstMatchIn(text).map(_.start).getOrElse(-1)
    require(begin >= 0, s"Cannot find difftest instance block begin in $path")

    val lastInstance = endMarker.findFirstMatchIn(text.substring(begin)).map(begin + _.start).getOrElse(-1)
    require(lastInstance >= 0, s"Cannot find difftest instance block end in $path")

    val end = text.indexOf("\n  );", lastInstance)
    require(end >= 0, s"Cannot find difftest instance terminator in $path")

    val blockEnd = end + "\n  );".length
    val prefix = text.substring(0, begin)
    val suffix = text.substring(blockEnd)
    val block = text.substring(begin, blockEnd).replaceAll("""(?m)^(\s*)\.input_""", "$1.")
    val updated =
      if (prefix.endsWith(s"$guardBegin\n") && suffix.startsWith(s"\n$guardEnd")) {
        prefix + block + suffix
      } else {
        prefix + guardBegin + "\n" + block + "\n" + guardEnd + suffix
      }

    Files.write(path, updated.getBytes(StandardCharsets.UTF_8))
  }
}

