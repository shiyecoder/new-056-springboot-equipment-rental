<template>
  <div>
    <div class="card">
      <div class="ct"><h3>订单管理</h3><span class="more">共 {{ total }} 笔</span></div>
      <div class="row" style="margin-bottom: 12px">
        <div><div class="hint">订单号 / 取件码</div>
          <el-input v-model="q.keyword" placeholder="输入订单号或取件码" style="width: 220px" clearable @keyup.enter="load(1)" /></div>
        <div><div class="hint">订单状态</div>
          <el-select v-model="q.status" placeholder="全部状态" style="width: 200px" clearable @change="load(1)">
            <el-option v-for="(t, i) in statusText" :key="i" :label="t" :value="i" />
          </el-select></div>
        <div><div class="hint">押金状态</div>
          <el-select v-model="q.depositStatus" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="未冻结" :value="0" /><el-option label="已冻结" :value="1" />
            <el-option label="已退还" :value="2" /><el-option label="部分扣除" :value="3" />
          </el-select></div>
        <div><div class="hint">游玩日期</div>
          <el-date-picker v-model="q.visitDate" type="date" value-format="YYYY-MM-DD" placeholder="全部日期"
                          style="width: 200px" @change="load(1)" /></div>
        <el-button @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" min-width="180">
          <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column label="雪友" min-width="130">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 7px">
              <div class="avatar" style="width: 24px; height: 24px">
                <img v-if="row.customerAvatar" :src="row.customerAvatar" />
                <span v-else>{{ (row.customerName || '雪')[0] }}</span>
              </div>
              <span>{{ row.customerName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="visitDate" label="游玩日期" min-width="110" />
        <el-table-column label="票型" min-width="150">
          <template #default="{ row }">{{ row.ticketTypeName }} <span class="hint">×{{ row.quantity }}</span></template>
        </el-table-column>
        <el-table-column label="票款 / 租金" min-width="130" align="right">
          <template #default="{ row }">
            <div class="num">{{ money(row.ticketAmount) }}</div>
            <div class="hint num">租金 {{ money(row.gearAmount) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="押金" min-width="120" align="right">
          <template #default="{ row }">
            <div class="num">{{ money(row.deposit) }}</div>
            <span class="tag" :class="depositTag(row.depositStatus)">{{ row.depositStatusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="orderTag(row.status)">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="取件码" min-width="110" align="center">
          <template #default="{ row }"><span class="mono">{{ row.pickupCode || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="操作" min-width="150" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status <= 1" link type="danger" @click="cancel(row)">取消</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-drawer v-model="drawer" title="订单详情" size="560px">
      <template v-if="detail">
        <div class="card" style="box-shadow: none">
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <div class="mono" style="font-size: 15px; font-weight: 600">{{ detail.orderNo }}</div>
              <div class="hint">下单 {{ fmtDateTime(detail.createTime) }}</div>
            </div>
            <span class="tag" :class="orderTag(detail.status)">{{ detail.statusText }}</span>
          </div>
          <div class="grid g3" style="margin-top: 14px">
            <div><div class="hint">雪友</div>{{ detail.customerName }}</div>
            <div><div class="hint">游玩日期</div>{{ detail.visitDate }}</div>
            <div><div class="hint">票型</div>{{ detail.ticketTypeName }} × {{ detail.quantity }}</div>
            <div><div class="hint">票款</div><span class="num">{{ money(detail.ticketAmount) }}</span></div>
            <div><div class="hint">装备租金</div><span class="num">{{ money(detail.gearAmount) }}</span></div>
            <div><div class="hint">押金</div><span class="num">{{ money(detail.deposit) }}</span></div>
            <div><div class="hint">损坏赔偿</div><span class="num">{{ money(detail.damageFee) }}</span></div>
            <div><div class="hint">退还押金</div><span class="num">{{ money(detail.depositRefund) }}</span></div>
            <div><div class="hint">押金状态</div>{{ detail.depositStatusText }}</div>
          </div>
          <div class="pickup-card" style="margin-top: 14px">
            <div class="lb">取件码</div>
            <div class="code">{{ detail.pickupCode }}</div>
            <div class="hint">到场报取件码，雪具房核对尺码后发放</div>
          </div>
        </div>

        <div style="font-size: 13px; font-weight: 600; margin: 16px 0 8px">装备清单</div>
        <el-table :data="detail.rentals" size="small">
          <el-table-column label="编号" min-width="130">
            <template #default="{ row }"><span class="mono">{{ row.gearCode }}</span></template>
          </el-table-column>
          <el-table-column label="装备" min-width="150">
            <template #default="{ row }">{{ row.gearName }} · {{ row.size }}</template>
          </el-table-column>
          <el-table-column prop="category" label="品类" min-width="80" />
          <el-table-column label="归还" min-width="80" align="center">
            <template #default="{ row }">
              <span class="tag" :class="row.returned === 1 ? 't-ok' : 't-warn'">{{ row.returned === 1 ? '已还' : '未还' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="赔偿" min-width="90" align="right">
            <template #default="{ row }"><span class="num">{{ money(row.damageFee) }}</span></template>
          </el-table-column>
        </el-table>
        <div v-if="detail.remark" class="hint" style="margin-top: 10px">备注：{{ detail.remark }}</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../api/request'
import { depositTag, fmtDateTime, money, orderTag } from '../../utils/format'

const statusText = ['待支付', '已支付', '已取装备', '已归还', '已取消']
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)
const q = reactive({ page: 1, size: 10, keyword: '', status: null, depositStatus: null, visitDate: '' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/order/page', {
      params: { ...q, keyword: q.keyword || undefined, status: q.status ?? undefined,
        depositStatus: q.depositStatus ?? undefined, visitDate: q.visitDate || undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.status = null; q.depositStatus = null; q.visitDate = ''
  load(1)
}

async function openDetail(row) {
  detail.value = await http.get(`/order/${row.id}`)
  drawer.value = true
}

async function cancel(row) {
  await ElMessageBox.confirm(`确认取消订单 ${row.orderNo}？取消后票与装备库存会回退。`, '取消订单', { type: 'warning' })
  await http.post(`/order/${row.id}/cancel`)
  ElMessage.success('已取消')
  load()
}

onMounted(() => load())
</script>
