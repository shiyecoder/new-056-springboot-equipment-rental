<template>
  <div class="grid" style="grid-template-columns: 380px minmax(0, 1fr); align-items: start">
    <div class="card">
      <div class="ct"><h3>归还检查</h3><span class="more">逐件验伤后结算押金</span></div>
      <div class="scanarea">
        <div class="scanline"></div>
        <div class="hint">扫客人取件码或输入订单号</div>
      </div>
      <div class="row" style="margin-top: 14px">
        <el-input v-model="code" placeholder="取件码 / 订单号" size="large" style="flex: 1" clearable
                  @keyup.enter="scan" />
        <el-button type="primary" size="large" :loading="loading" @click="scan">查询</el-button>
      </div>
      <div class="hint" style="margin-top: 10px">
        勾选本次实际收回的件，未勾选的继续挂账、押金不解冻；损坏赔偿必须填写说明并上传现场照片，扣除金额不得超过押金。
      </div>

      <div class="card" style="margin-top: 16px; box-shadow: none; background: #f8fbfd">
        <div class="hint" style="margin-bottom: 8px">待归还（已取装备）</div>
        <div v-for="o in pending" :key="o.id" class="pending-row" @click="code = o.pickupCode; scan()">
          <div>
            <div class="mono" style="font-size: 12.5px">{{ o.pickupCode }}</div>
            <div class="hint">{{ o.customerName }} · 押金 {{ money(o.deposit) }}</div>
          </div>
          <span class="tag t-p">{{ o.statusText }}</span>
        </div>
        <div v-if="!pending.length" class="empty" style="padding: 16px 0">暂无待归还订单</div>
      </div>
    </div>

    <div class="card">
      <div class="ct"><h3>验伤与押金结算</h3>
        <span v-if="order" class="tag" :class="orderTag(order.status)">{{ order.statusText }}</span>
      </div>

      <div v-if="!order" class="result idle" style="min-height: 300px">
        <div class="big">等待扫码</div>
        <div class="sub">查询后逐件登记损坏情况，全部归还才解冻押金</div>
      </div>

      <template v-else>
        <div class="grid g4" style="margin-bottom: 14px">
          <div><div class="hint">订单号</div><span class="mono">{{ order.orderNo }}</span></div>
          <div><div class="hint">雪友</div>{{ order.customerName }}</div>
          <div><div class="hint">押金</div><span class="num">{{ money(order.deposit) }}</span></div>
          <div><div class="hint">取件时间</div>{{ fmtDateTime(order.pickupTime) }}</div>
        </div>

        <el-table :data="order.rentals" size="small">
          <el-table-column width="46" align="center">
            <template #header><span class="hint">收回</span></template>
            <template #default="{ row }">
              <el-checkbox v-model="row._pick" :disabled="row.returned === 1" />
            </template>
          </el-table-column>
          <el-table-column label="装备" min-width="160">
            <template #default="{ row }">
              <div>{{ row.gearName }} · {{ row.size }}</div>
              <div class="hint mono">{{ row.gearCode }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" min-width="80" align="center">
            <template #default="{ row }">
              <span class="tag" :class="row.returned === 1 ? 't-ok' : 't-warn'">{{ row.returned === 1 ? '已还' : '未还' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="损坏赔偿" min-width="140">
            <template #default="{ row }">
              <el-input-number v-model="row._fee" :min="0" :max="Number(order.deposit)" :disabled="row.returned === 1"
                               size="small" style="width: 110px" />
            </template>
          </el-table-column>
          <el-table-column label="损坏说明" min-width="180">
            <template #default="{ row }">
              <el-input v-model="row._note" placeholder="如 板刃卷边" size="small" :disabled="row.returned === 1" />
            </template>
          </el-table-column>
          <el-table-column label="现场照片" min-width="120">
            <template #default="{ row }">
              <el-button size="small" :disabled="row.returned === 1" @click="assignPhoto(row)">
                {{ row._photo ? '已上传' : '上传照片' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="grid g3" style="margin-top: 14px">
          <div class="kpi"><div class="t">押金总额</div><div class="v num">{{ money(order.deposit) }}</div></div>
          <div class="kpi"><div class="t">本次扣损</div><div class="v num" style="color: var(--bad)">{{ money(totalFee) }}</div></div>
          <div class="kpi"><div class="t">应退押金</div><div class="v num" style="color: var(--ok)">{{ money(Math.max(0, Number(order.deposit) - totalFee)) }}</div></div>
        </div>

        <div style="display: flex; gap: 10px; margin-top: 16px; justify-content: flex-end">
          <el-button @click="order = null">清空</el-button>
          <el-button type="primary" :loading="saving" @click="settle">确认收回并结算</el-button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../api/request'
import { fmtDateTime, money, orderTag } from '../../utils/format'

const code = ref('')
const order = ref(null)
const pending = ref([])
const loading = ref(false)
const saving = ref(false)

const totalFee = computed(() =>
  picked.value.reduce((a, r) => a + Number(r._fee || 0), 0))

/** 本次勾选收回的件；默认全选，客人分批还时取消勾选未带回的那几件 */
const picked = computed(() => (order.value?.rentals || []).filter(r => r.returned !== 1 && r._pick))

async function scan() {
  if (!code.value) { ElMessage.warning('请输入取件码或订单号'); return }
  loading.value = true
  try {
    const d = await http.get('/gear/scan', { params: { code: code.value.trim() } })
    d.rentals.forEach(r => { r._fee = 0; r._note = ''; r._photo = ''; r._pick = r.returned !== 1 })
    order.value = d
    if (d.status !== 2) ElMessage.warning(d.tip || '该订单当前不是「已取装备」状态')
  } catch (e) {
    order.value = null
  } finally {
    loading.value = false
  }
}

/** 演示环境用一张已有现场照片代替上传，真实项目由上传组件返回 URL */
async function assignPhoto(row) {
  row._photo = '/uploads/seed/gear/01.jpg'
  if (!row._note) row._note = '板刃卷边，需重新修刃'
  ElMessage.success('已附现场照片（演示用固定图）')
}

async function settle() {
  if (!picked.value.length) { ElMessage.warning('请勾选本次实际收回的装备'); return }
  const rentalIds = picked.value.map(r => r.id)
  const damages = picked.value
    .filter(r => Number(r._fee || 0) > 0)
    .map(r => ({ rentalId: r.id, damageFee: r._fee, damageNote: r._note, damagePhoto: r._photo }))
  if (damages.some(d => !d.damagePhoto)) {
    ElMessage.warning('有损坏赔偿的件必须上传现场照片')
    return
  }
  if (damages.some(d => !d.damageNote)) {
    ElMessage.warning('有损坏赔偿的件必须填写损坏说明')
    return
  }
  await ElMessageBox.confirm(
    `本次收回 ${rentalIds.length} 件，扣损 ${money(totalFee.value)}，` +
    `应退押金 ${money(Math.max(0, Number(order.value.deposit) - totalFee.value))}`,
    '归还结算', { type: 'warning' })
  saving.value = true
  try {
    const r = await http.post('/gear/return', { orderNo: order.value.orderNo, rentalIds, damages })
    ElMessage.success(r.message)
    if (r.settled) {
      order.value = null
      code.value = ''
    } else {
      // 还有件没还，重新拉一次订单，继续挂账
      const d = await http.get('/gear/scan', { params: { code: order.value.orderNo } })
      d.rentals.forEach(x => { x._fee = 0; x._note = ''; x._photo = ''; x._pick = x.returned !== 1 })
      order.value = d
    }
    loadPending()
  } finally {
    saving.value = false
  }
}

async function loadPending() {
  const d = await http.get('/order/page', { params: { page: 1, size: 6, status: 2 } })
  pending.value = d.records
}

onMounted(loadPending)
</script>

<style scoped>
.pending-row {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8px 10px; border-radius: 7px; cursor: pointer; background: #fff;
  border: 1px solid var(--line); margin-bottom: 7px;
}
.pending-row:hover { border-color: var(--ice); box-shadow: 0 2px 10px rgba(46, 143, 192, 0.12); }
</style>
