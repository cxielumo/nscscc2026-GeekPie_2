package nscscc2026

import spinal.core.log2Up

object CacheConfig {
  final val Sets        = 256
  final val Ways        = 8
  final val Banks       = 4
  final val LineBytes   = 16
  final val OffsetWidth = log2Up(LineBytes)
  final val IndexWidth  = log2Up(Sets)
  final val WayIndexWidth = log2Up(Ways)
  final val TagLsb      = OffsetWidth + IndexWidth
  final val TagWidth    = 32 - IndexWidth - OffsetWidth
  final val TagvWidth   = TagWidth + 1
}
