package nscscc2026

import spinal.core._
import spinal.lib._

case class TreePLRU(entryCount: Int = 32) extends Component {
  require(entryCount >= 2 && (entryCount & (entryCount - 1)) == 0)

  private val indexWidth = log2Up(entryCount)

  val io = new Bundle {
    val input = new Bundle {
      val inst_access = in Bool ()
      val inst_index = in UInt (indexWidth bits)
      val data_access = in Bool ()
      val data_index = in UInt (indexWidth bits)
      val write_access = in Bool ()
      val write_index = in UInt (indexWidth bits)
    }
    val output = new Bundle {
      val victim = out UInt (indexWidth bits)
    }
  }

  val state = Reg(Bits(entryCount - 1 bits)) init 0
  val nextState = Bits(entryCount - 1 bits)
  nextState := state

  private def victimIndex(node: Int, firstEntry: Int, entries: Int): UInt = {
    if (entries == 1) {
      U(firstEntry, indexWidth bits)
    } else {
      val leftEntries = entries / 2
      Mux(
        state(node),
        victimIndex(node * 2 + 2, firstEntry + leftEntries, leftEntries),
        victimIndex(node * 2 + 1, firstEntry, leftEntries)
      )
    }
  }

  io.output.victim := victimIndex(0, 0, entryCount)

  private def updateState(valid: Bool, index: UInt): Unit = {
    for (level <- 0 until indexWidth) {
      val nodesAtLevel = 1 << level
      val direction = index(indexWidth - 1 - level)
      for (nodeAtLevel <- 0 until nodesAtLevel) {
        val node = (1 << level) - 1 + nodeAtLevel
        val isAncestor = if (level == 0) {
          True
        } else {
          index(indexWidth - 1 downto indexWidth - level) === U(nodeAtLevel, level bits)
        }
        when(valid && isAncestor) {
          nextState(node) := !direction
        }
      }
    }
  }

  updateState(io.input.inst_access, io.input.inst_index)
  updateState(io.input.data_access, io.input.data_index)
  updateState(io.input.write_access, io.input.write_index)

  state := nextState
}
