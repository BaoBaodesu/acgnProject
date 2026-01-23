export const toIdString = (v) => {
  if (v === null || v === undefined) return ''
  if (typeof v === 'bigint') return v.toString()
  return String(v)
}
