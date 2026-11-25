/**
 * 全局时间/金额格式化工具（需求：全系统统一调用，不在页面里各写一套）。
 * 后端统一输出 yyyy-MM-dd HH:mm:ss 与金额字符串，这里只做展示态裁剪。
 */

const pad = (n) => (n < 10 ? '0' + n : '' + n)

function toDate(v) {
  if (!v) return null
  if (v instanceof Date) return v
  if (typeof v === 'number') return new Date(v)
  const s = String(v).replace(/-/g, '/').replace('T', ' ').replace(/\.\d+Z?$/, '')
  const d = new Date(s)
  return isNaN(d.getTime()) ? null : d
}

/** 2026-11-02 19:30:00 → 2026-11-02 19:30 */
export function fmtDateTime(v) {
  const d = toDate(v)
  if (!d) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 2026-11-02 → 11-02 */
export function fmtDate(v) {
  const d = toDate(v)
  if (!d) return '—'
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 只取时间 19:30 */
export function fmtTime(v, withSecond = false) {
  const d = toDate(v)
  if (!d) return '—'
  return withSecond
    ? `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
    : `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 2026-11-02 → 周日 */
export function fmtWeekday(v) {
  const d = toDate(v)
  if (!d) return ''
  return '周' + '日一二三四五六'[d.getDay()]
}

/** 今天 +N 天的日期字符串，购票页默认日期用 */
export function dayOffset(n) {
  const d = new Date()
  d.setDate(d.getDate() + (n || 0))
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 金额：13080 → ¥13,080.00 */
export function money(v) {
  if (v === null || v === undefined || v === '') return '¥0.00'
  return '¥' + Number(v).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

/** 订单状态标签样式：0 待付 1 已付 2 已取 3 已还 4 已取消 */
export function orderTag(status) {
  return ['t-warn', 't-ice', 't-p', 't-ok', 't-gray'][status] || 't-gray'
}

/** 押金状态标签样式：0 未冻结 1 已冻结 2 已退还 3 部分扣除 */
export function depositTag(status) {
  return ['t-gray', 't-amber', 't-ok', 't-bad'][status] || 't-gray'
}

/** 雪道状态：1 开放 2 关闭 3 压雪中 */
export function slopeTag(status) {
  return { 1: 't-ok', 2: 't-bad', 3: 't-warn' }[status] || 't-gray'
}

/** 缆车状态：1 运行 2 停运 3 检修 */
export function cableTag(status) {
  return { 1: 't-ok', 2: 't-bad', 3: 't-warn' }[status] || 't-gray'
}

/** 维护单状态：0 待处理 1 维修中 2 已完成 3 已报废 */
export function maintTag(status) {
  return ['t-warn', 't-ice', 't-ok', 't-bad'][status] || 't-gray'
}

/** 拥挤度四级色（与 design-system 一致） */
export const CROWD_COLORS = ['#8496a4', '#2c8c63', '#2e8fc0', '#e08a2e', '#c4453f']
