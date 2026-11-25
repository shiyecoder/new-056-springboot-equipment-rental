<template>
  <div class="pwrap" style="padding-top: 22px; min-height: 62vh">
    <div class="card">
      <div class="ct"><h3>我的订单</h3>
        <el-radio-group v-model="status" size="small" @change="load(1)">
          <el-radio-button :value="null">全部</el-radio-button>
          <el-radio-button :value="0">待支付</el-radio-button>
          <el-radio-button :value="1">已支付</el-radio-button>
          <el-radio-button :value="2">已取装备</el-radio-button>
          <el-radio-button :value="3">已归还</el-radio-button>
          <el-radio-button :value="4">已取消</el-radio-button>
        </el-radio-group>
      </div>

      <div v-loading="loading">
        <div v-for="o in rows" :key="o.id" class="order-card">
          <div style="display: flex; justify-content: space-between; align-items: flex-start">
            <div>
              <div style="display: flex; align-items: center; gap: 9px">
                <span class="mono" style="font-size: 13px; font-weight: 600">{{ o.orderNo }}</span>
                <span class="tag" :class="orderTag(o.status)">{{ o.statusText }}</span>
              </div>
              <div class="hint" style="margin-top: 4px">
                游玩日期 {{ o.visitDate }} · {{ o.ticketTypeName }} × {{ o.quantity }}
              </div>
            </div>
            <div style="text-align: right">
              <div class="num" style="font-size: 17px; font-weight: 600; color: var(--bad)">{{ money(o.totalAmount) }}</div>
              <div class="hint" v-if="Number(o.deposit) > 0">含押金 {{ money(o.deposit) }}</div>
            </div>
          </div>

          <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 12px">
            <div class="pickup-card" style="padding: 8px 14px; text-align: left">
              <div class="lb">取件码</div>
              <div class="code" style="font-size: 16px">{{ o.pickupCode }}</div>
            </div>
            <div>
              <el-button size="small" @click="openDetail(o)">查看详情</el-button>
              <el-button v-if="o.status === 0" type="primary" size="small" @click="pay(o)">去支付</el-button>
              <el-button v-if="o.status <= 1" size="small" @click="cancel(o)">取消订单</el-button>
            </div>
          </div>

          <div v-if="o.status === 3" class="hint" style="margin-top: 10px; border-top: 1px dashed var(--line); padding-top: 8px">
            归还时间 {{ fmtDateTime(o.returnTime) }} · 损坏赔偿 {{ money(o.damageFee) }} · 已退押金 {{ money(o.depositRefund) }}
          </div>
        </div>
        <div v-if="!rows.length" class="empty">还没有订单</div>
      </div>

      <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
                     layout="total, prev, pager, next" @change="load()" />
    </div>

    <el-drawer v-model="drawer" title="订单详情" size="480px">
      <template v-if="detail">
        <div class="kv"><span>订单号</span><b class="mono">{{ detail.orderNo }}</b></div>
        <div class="kv"><span>状态</span><b>{{ detail.statusText }}</b></div>
        <div class="kv"><span>游玩日期</span><b>{{ detail.visitDate }}</b></div>
        <div class="kv"><span>票型</span><b>{{ detail.ticketTypeName }} × {{ detail.quantity }}</b></div>
        <div class="kv"><span>票款</span><b class="num">{{ money(detail.ticketAmount) }}</b></div>
        <div class="kv"><span>装备租金</span><b class="num">{{ money(detail.gearAmount) }}</b></div>
        <div class="kv"><span>押金 / 状态</span><b class="num">{{ money(detail.deposit) }} · {{ detail.depositStatusText }}</b></div>
        <div class="kv"><span>损坏赔偿</span><b class="num">{{ money(detail.damageFee) }}</b></div>
        <div class="kv"><span>已退押金</span><b class="num">{{ money(detail.depositRefund) }}</b></div>
        <div class="pickup-card" style="margin: 14px 0">
          <div class="lb">取件码</div>
          <div class="code">{{ detail.pickupCode }}</div>
        </div>
        <div style="font-weight: 600; font-size: 13px; margin-bottom: 6px">装备清单</div>
        <div v-for="r in detail.rentals" :key="r.id" class="rental-row">
          <div>
            <div style="font-size: 12.5px">{{ r.gearName }} · {{ r.size }}</div>
            <div class="hint mono">{{ r.gearCode }}</div>
          </div>
          <span class="tag" :class="r.returned === 1 ? 't-ok' : 't-warn'">{{ r.returned === 1 ? '已归还' : '未归还' }}</span>
        </div>
        <div v-if="!detail.rentals.length" class="hint">本单为纯雪票，无装备</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../api/request'
import { fmtDateTime, money, orderTag } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(5)
const status = ref(null)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)

async function load(p) {
  if (p) page.value = p
  loading.value = true
  try {
    const d = await http.get('/order/mine', {
      params: { page: page.value, size: size.value, status: status.value ?? undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

async function pay(o) {
  await ElMessageBox.confirm(`确认支付 ${money(o.totalAmount)}？支付后押金将冻结。`, '支付订单', { type: 'info' })
  await http.post(`/order/${o.id}/pay`)
  ElMessage.success('支付成功，取件码 ' + o.pickupCode)
  load()
}

async function cancel(o) {
  await ElMessageBox.confirm('确认取消该订单？票与装备库存会回退。', '取消订单', { type: 'warning' })
  await http.post(`/order/${o.id}/cancel`)
  ElMessage.success('已取消')
  load()
}

async function openDetail(o) {
  detail.value = await http.get(`/order/${o.id}`)
  drawer.value = true
}

onMounted(() => load())
</script>

<style scoped>
.order-card {
  border: 1px solid var(--line); border-radius: 10px; padding: 14px 16px; margin-bottom: 12px;
  background: #fff; transition: box-shadow 0.12s;
}
.order-card:hover { box-shadow: 0 6px 20px rgba(14, 27, 38, 0.08); }
.kv { display: flex; justify-content: space-between; padding: 5px 0; font-size: 12.5px; color: var(--t2); }
.kv b { color: var(--t1); font-weight: 500; }
.rental-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 7px 0; border-bottom: 1px solid var(--line2);
}
</style>
