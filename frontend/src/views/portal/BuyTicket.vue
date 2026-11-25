<template>
  <div class="pwrap" style="padding-top: 22px">
    <div class="grid" style="grid-template-columns: minmax(0, 1fr) 330px; align-items: start">
      <div>
        <div class="card">
          <div class="ct"><h3>第一步 · 选择游玩日期</h3><span class="more">雪票按日期限用，过期作废</span></div>
          <div class="date-strip">
            <div v-for="d in days" :key="d.date" class="dcell" :class="{ on: d.date === visitDate }" @click="pickDate(d.date)">
              <div class="wk">{{ d.week }}</div>
              <div class="dd num">{{ d.day }}</div>
              <div class="mm">{{ d.month }}月</div>
            </div>
          </div>
          <el-date-picker v-model="visitDate" type="date" value-format="YYYY-MM-DD" placeholder="选择更远日期"
                          style="width: 220px; margin-top: 12px" :disabled-date="disabledDate" @change="loadStock" />
        </div>

        <div class="card">
          <div class="ct"><h3>第二步 · 选择票型</h3><span class="more">{{ visitDate }} 余票</span></div>
          <div v-loading="loadingStock">
            <div v-for="t in stocks" :key="t.id" class="ticket-row" :class="{ on: ticketId === t.id, sold: t.remain === 0 }"
                 @click="t.remain > 0 && (ticketId = t.id)">
              <img :src="t.coverImage" class="cover" />
              <div style="flex: 1; min-width: 0">
                <div style="font-size: 14px; font-weight: 600">{{ t.name }}</div>
                <div class="hint">{{ t.periodText }} · {{ t.startTime?.slice(0, 5) }}–{{ t.endTime?.slice(0, 5) }}</div>
                <div class="hint">余票 <b :style="{ color: t.remain < 20 ? 'var(--bad)' : 'var(--ok)' }">{{ t.remain }}</b> 张</div>
              </div>
              <div style="text-align: right">
                <div class="num" style="font-size: 19px; font-weight: 600; color: var(--bad)">¥{{ t.price }}</div>
                <span v-if="t.remain === 0" class="tag t-bad">已售罄</span>
                <span v-else-if="ticketId === t.id" class="tag t-ok">已选</span>
              </div>
            </div>
            <div v-if="!stocks.length" class="empty">该日期暂未放票，请换一天</div>
          </div>
          <div style="display: flex; align-items: center; gap: 12px; margin-top: 14px">
            <span class="hint">购票张数</span>
            <el-input-number v-model="quantity" :min="1" :max="10" />
            <span class="hint">单笔最多 10 张</span>
          </div>
        </div>

        <div class="card">
          <div class="ct"><h3>第三步 · 加租装备（可选）</h3><span class="more">按尺码锁定，到场核对后发放</span></div>
          <el-tabs v-model="cat">
            <el-tab-pane v-for="c in categories" :key="c.value" :label="c.label" :name="String(c.value)" />
          </el-tabs>
          <div class="grid g3">
            <div v-for="g in filteredGear" :key="g.id" class="gear-card">
              <img :src="g.image" class="gcover" />
              <div style="padding: 8px 2px 0">
                <div style="font-size: 12.5px; font-weight: 500">{{ g.name }}</div>
                <div class="hint">尺码 {{ g.size }} · 余 {{ g.stock }} 件</div>
                <div style="display: flex; align-items: center; justify-content: space-between; margin-top: 6px">
                  <div>
                    <div class="num" style="font-size: 13px; color: var(--bad)">¥{{ g.rentPrice }}/天</div>
                    <div class="hint num">押金 ¥{{ g.deposit }}</div>
                  </div>
                  <el-input-number v-model="gearPick[g.id]" :min="0" :max="Math.min(4, g.stock)" size="small"
                                   style="width: 92px" />
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="card" style="position: sticky; top: 84px">
        <div class="ct"><h3>订单确认</h3></div>
        <div class="kv"><span>游玩日期</span><b>{{ visitDate || '未选择' }}</b></div>
        <div class="kv"><span>票型</span><b>{{ selected?.name || '未选择' }}</b></div>
        <div class="kv"><span>票数</span><b>{{ quantity }} 张</b></div>
        <div class="kv"><span>票款</span><b class="num">{{ money(ticketAmount) }}</b></div>
        <div class="kv"><span>装备租金</span><b class="num">{{ money(gearAmount) }}</b></div>
        <div class="kv"><span>押金（冻结）</span><b class="num">{{ money(deposit) }}</b></div>
        <div style="border-top: 1px dashed var(--line); margin: 10px 0; padding-top: 10px"></div>
        <div class="kv"><span>合计支付</span><b class="num" style="font-size: 18px; color: var(--bad)">{{ money(total) }}</b></div>
        <div class="hint" style="margin: 6px 0 12px">押金在归还检查通过后原路解冻</div>
        <el-button type="primary" size="large" style="width: 100%" :loading="submitting" :disabled="!canSubmit" @click="submit">
          提交订单
        </el-button>
        <div v-if="pickedGears.length" style="margin-top: 12px">
          <div class="hint" style="margin-bottom: 5px">已选装备（{{ pickedGears.length }} 件）</div>
          <div v-for="p in pickedGears" :key="p.id" class="hint" style="display: flex; justify-content: space-between">
            <span>{{ p.name }} · {{ p.size }}</span><span>×{{ p.qty }}</span>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="payDlg" title="确认支付" width="420px" :close-on-click-modal="false">
      <div style="text-align: center; padding: 6px 0 14px">
        <div class="hint">应付金额（含押金）</div>
        <div class="num" style="font-size: 30px; font-weight: 600; color: var(--bad)">{{ money(createdTotal) }}</div>
        <div class="hint" style="margin-top: 4px">
          含票款 {{ money(created?.ticketAmount) }} · 装备 {{ money(created?.gearAmount) }} · 押金 {{ money(created?.deposit) }}
        </div>
      </div>
      <div class="pickup-card">
        <div class="lb">取件码（支付后凭此领装备）</div>
        <div class="code">{{ created?.pickupCode }}</div>
      </div>
      <template #footer>
        <el-button @click="payDlg = false">稍后支付</el-button>
        <el-button type="primary" :loading="paying" @click="doPay">立即支付</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="okDlg" title="购票成功" width="420px">
      <div style="text-align: center">
        <div style="font-size: 34px; color: var(--ok); margin-bottom: 6px">✓</div>
        <div style="font-size: 15px; font-weight: 600">订单已支付，押金已冻结</div>
        <div class="pickup-card" style="margin-top: 14px">
          <div class="lb">到场取件码</div>
          <div class="code">{{ created?.pickupCode }}</div>
        </div>
        <div class="hint" style="margin-top: 10px">到雪具房报取件码，管理员核对尺码后发放装备</div>
      </div>
      <template #footer>
        <el-button @click="okDlg = false; $router.push('/portal/orders')">查看我的订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { dayOffset, money } from '../../utils/format'

const days = ref([])
const visitDate = ref(dayOffset(1))
const stocks = ref([])
const ticketId = ref(null)
const quantity = ref(2)
const gearList = ref([])
const gearPick = ref({})
const cat = ref('1')
const loadingStock = ref(false)
const submitting = ref(false)
const paying = ref(false)
const payDlg = ref(false)
const okDlg = ref(false)
const created = ref(null)
const createdTotal = ref('0')

const categories = [
  { label: '雪板', value: 1 }, { label: '雪鞋', value: 2 },
  { label: '雪服', value: 3 }, { label: '头盔', value: 4 }
]

const selected = computed(() => stocks.value.find(t => t.id === ticketId.value))
const filteredGear = computed(() => gearList.value.filter(g => String(g.category) === cat.value))
const pickedGears = computed(() => gearList.value
  .filter(g => Number(gearPick.value[g.id] || 0) > 0)
  .map(g => ({ ...g, qty: gearPick.value[g.id] })))
const ticketAmount = computed(() => (selected.value ? Number(selected.value.price) * quantity.value : 0))
const gearAmount = computed(() => pickedGears.value.reduce((a, g) => a + Number(g.rentPrice) * g.qty, 0))
const deposit = computed(() => pickedGears.value.reduce((a, g) => a + Number(g.deposit) * g.qty, 0))
const total = computed(() => ticketAmount.value + gearAmount.value + deposit.value)
const canSubmit = computed(() => !!ticketId.value && !!visitDate.value && (selected.value?.remain || 0) >= quantity.value)

function buildDays() {
  const wk = '日一二三四五六'
  const arr = []
  for (let i = 0; i < 7; i++) {
    const d = new Date()
    d.setDate(d.getDate() + i)
    arr.push({
      date: `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`,
      week: '周' + wk[d.getDay()],
      day: d.getDate(),
      month: d.getMonth() + 1
    })
  }
  days.value = arr
}

function pickDate(d) {
  visitDate.value = d
  loadStock()
}

function disabledDate(d) {
  return d.getTime() < Date.now() - 86400000
}

async function loadStock() {
  if (!visitDate.value) return
  loadingStock.value = true
  try {
    stocks.value = await http.get('/ticket/stock', { params: { date: visitDate.value } })
    const first = stocks.value.find(t => t.remain > 0)
    ticketId.value = first ? first.id : null
    if (!stocks.value.length) ElMessage.warning('该日期暂未放票')
  } finally {
    loadingStock.value = false
  }
}

async function submit() {
  if (!canSubmit.value) { ElMessage.warning('请选择日期与票型'); return }
  const gears = pickedGears.value.map(g => ({ gearId: g.id, quantity: g.qty }))
  submitting.value = true
  try {
    const r = await http.post('/order', {
      ticketTypeId: ticketId.value, visitDate: visitDate.value, quantity: quantity.value, gears
    })
    created.value = r
    createdTotal.value = r.totalAmount
    payDlg.value = true
  } finally {
    submitting.value = false
  }
}

async function doPay() {
  paying.value = true
  try {
    await http.post(`/order/${created.value.id}/pay`)
    payDlg.value = false
    okDlg.value = true
    loadStock()
    gearPick.value = {}
  } finally {
    paying.value = false
  }
}

onMounted(async () => {
  buildDays()
  await loadStock()
  gearList.value = await http.get('/gear/rentable')
})
</script>

<style scoped>
.date-strip { display: flex; gap: 8px; flex-wrap: wrap; }
.dcell {
  width: 74px; padding: 8px 0; text-align: center; border: 1px solid var(--line);
  border-radius: 9px; cursor: pointer; background: #fff;
}
.dcell .wk { font-size: 11px; color: var(--t3); }
.dcell .dd { font-size: 18px; font-weight: 600; line-height: 1.3; }
.dcell .mm { font-size: 10.5px; color: var(--t3); }
.dcell.on { border-color: var(--p); background: var(--pl); }
.dcell.on .dd { color: var(--p); }
.dcell:hover { border-color: var(--ice); }

.ticket-row {
  display: flex; align-items: center; gap: 12px; padding: 10px; border: 1px solid var(--line);
  border-radius: 10px; margin-bottom: 9px; cursor: pointer;
}
.ticket-row .cover { width: 92px; height: 60px; object-fit: cover; border-radius: 6px; flex: 0 0 92px; }
.ticket-row.on { border-color: var(--p); background: #f7fbfd; box-shadow: 0 2px 10px rgba(18, 58, 94, 0.08); }
.ticket-row.sold { opacity: 0.55; cursor: not-allowed; }

.gear-card { border: 1px solid var(--line); border-radius: 9px; overflow: hidden; background: #fff; }
.gear-card .gcover { width: 100%; height: 78px; object-fit: cover; display: block; }
.kv { display: flex; justify-content: space-between; padding: 6px 0; font-size: 12.5px; color: var(--t2); }
.kv b { color: var(--t1); font-weight: 500; }
</style>
