<template>
  <div class="grid" style="grid-template-columns: 380px minmax(0, 1fr); align-items: start">
    <div class="card">
      <div class="ct"><h3>扫码取件</h3><span class="more">取件码 / 订单号均可</span></div>
      <div class="scanarea">
        <div class="scanline"></div>
        <div class="hint">请客人出示订单页取件码</div>
      </div>
      <div class="row" style="margin-top: 14px">
        <el-input v-model="code" placeholder="输入 8 位取件码或 SK 开头订单号" size="large"
                  style="flex: 1" clearable @keyup.enter="scan" />
        <el-button type="primary" size="large" :loading="loading" @click="scan">查询</el-button>
      </div>
      <div class="hint" style="margin-top: 10px">
        核对尺码与件数无误后再点「确认发放」；纯雪票订单直接核销。
      </div>

      <div class="card" style="margin-top: 16px; box-shadow: none; background: #f8fbfd">
        <div class="hint" style="margin-bottom: 8px">今日待取（已支付）</div>
        <div v-for="o in pending" :key="o.id" class="pending-row" @click="code = o.pickupCode; scan()">
          <div>
            <div class="mono" style="font-size: 12.5px">{{ o.pickupCode }}</div>
            <div class="hint">{{ o.customerName }} · {{ o.visitDate }}</div>
          </div>
          <span class="tag t-ice">{{ o.ticketTypeName }}</span>
        </div>
        <div v-if="!pending.length" class="empty" style="padding: 16px 0">暂无待取订单</div>
      </div>
    </div>

    <div class="card">
      <div class="ct"><h3>订单核对</h3>
        <span v-if="order" class="tag" :class="orderTag(order.status)">{{ order.statusText }}</span>
      </div>

      <div v-if="!order" class="result idle" style="min-height: 300px">
        <div class="big">等待扫码</div>
        <div class="sub">输入取件码后显示订单、装备清单与尺码</div>
      </div>

      <template v-else>
        <div v-if="order.tip" class="result" :class="order.canPickup ? 'warn' : 'bad'" style="min-height: auto; padding: 12px">
          <div class="sub">{{ order.tip }}</div>
        </div>

        <div class="grid g4" style="margin: 14px 0">
          <div><div class="hint">订单号</div><span class="mono">{{ order.orderNo }}</span></div>
          <div><div class="hint">雪友</div>{{ order.customerName }}</div>
          <div><div class="hint">游玩日期</div>{{ order.visitDate }}</div>
          <div><div class="hint">票型 / 票数</div>{{ order.ticketTypeName }} × {{ order.quantity }}</div>
          <div><div class="hint">押金</div><span class="num">{{ money(order.deposit) }}</span></div>
          <div><div class="hint">押金状态</div>{{ order.depositStatusText }}</div>
          <div><div class="hint">取件码</div><span class="mono">{{ order.pickupCode }}</span></div>
          <div><div class="hint">下单时间</div>{{ fmtDateTime(order.createTime) }}</div>
        </div>

        <div style="font-size: 13px; font-weight: 600; margin: 4px 0 8px">装备清单（逐件核对尺码）</div>
        <el-table :data="order.rentals" size="small" empty-text="纯雪票订单，无装备需发放">
          <el-table-column label="装备" min-width="170">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 8px">
                <img :src="row.image" style="width: 38px; height: 28px; object-fit: cover; border-radius: 4px" />
                <div>
                  <div>{{ row.gearName }}</div>
                  <div class="hint">{{ row.category }} · {{ row.skuNo }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="size" label="尺码" min-width="90" />
          <el-table-column prop="gearCode" label="件编号" min-width="140">
            <template #default="{ row }"><span class="mono">{{ row.gearCode }}</span></template>
          </el-table-column>
          <el-table-column label="押金/件" min-width="90" align="right">
            <template #default="{ row }"><span class="num">{{ money(row.deposit) }}</span></template>
          </el-table-column>
        </el-table>

        <div style="display: flex; gap: 10px; margin-top: 16px; justify-content: flex-end">
          <el-button @click="order = null">清空</el-button>
          <el-button type="primary" :disabled="!order.canPickup" :loading="saving" @click="confirm">
            确认发放
          </el-button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { fmtDateTime, money, orderTag } from '../../utils/format'

const code = ref('')
const order = ref(null)
const pending = ref([])
const loading = ref(false)
const saving = ref(false)

async function scan() {
  if (!code.value) { ElMessage.warning('请输入取件码或订单号'); return }
  loading.value = true
  try {
    order.value = await http.get('/gear/scan', { params: { code: code.value.trim() } })
    if (!order.value.canPickup) {
      ElMessage.warning(order.value.tip || '该订单当前不可发放')
    }
  } catch (e) {
    order.value = null
  } finally {
    loading.value = false
  }
}

async function confirm() {
  saving.value = true
  try {
    const r = await http.post('/gear/pickup', { orderNo: order.value.orderNo })
    ElMessage.success(r.message)
    order.value = null
    code.value = ''
    loadPending()
  } finally {
    saving.value = false
  }
}

async function loadPending() {
  const d = await http.get('/order/page', { params: { page: 1, size: 6, status: 1 } })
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
