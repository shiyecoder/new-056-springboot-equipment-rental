<template>
  <div>
    <div class="card">
      <div class="ct"><h3>租用记录</h3><span class="more">逐件记录，便于定责</span></div>
      <div class="row" style="margin-bottom: 12px">
        <div><div class="hint">归还情况</div>
          <el-select v-model="q.returned" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="未归还" :value="0" /><el-option label="已归还" :value="1" />
          </el-select></div>
        <el-button @click="load(1)">查询</el-button>
      </div>
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="件编号" min-width="120">
          <template #default="{ row }"><span class="mono">{{ row.gearCode }}</span></template>
        </el-table-column>
        <el-table-column label="订单号" min-width="150">
          <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="customerName" label="雪友" min-width="90" />
        <el-table-column label="装备" min-width="170">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 8px">
              <img :src="row.image" style="width: 36px; height: 26px; object-fit: cover; border-radius: 4px" />
              <div>
                <div>{{ row.gearName }}</div>
                <div class="hint">{{ row.categoryText }} · {{ row.size }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="visitDate" label="游玩日期" min-width="105" />
        <el-table-column label="归还" min-width="76" align="center">
          <template #default="{ row }">
            <span class="tag" :class="row.returned === 1 ? 't-ok' : 't-warn'">{{ row.returned === 1 ? '已还' : '未还' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="损坏赔偿" min-width="100" align="right">
          <template #default="{ row }">
            <span class="num" :style="{ color: Number(row.damageFee) > 0 ? 'var(--bad)' : '' }">{{ money(row.damageFee) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="damageNote" label="损坏说明" min-width="140" show-overflow-tooltip />
        <el-table-column label="归还时间" min-width="140">
          <template #default="{ row }">{{ fmtDateTime(row.returnTime) }}</template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import http from '../../api/request'
import { fmtDateTime, money } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const q = reactive({ page: 1, size: 10, returned: null })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/gear/rental/page', { params: { ...q, returned: q.returned ?? undefined } })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

onMounted(() => load())
</script>
