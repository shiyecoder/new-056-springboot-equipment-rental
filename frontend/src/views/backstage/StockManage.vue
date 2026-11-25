<template>
  <div>
    <div class="card">
      <div class="ct"><h3>按日放票</h3>
        <div>
          <el-button @click="refreshCrowd">刷新余量</el-button>
          <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                     @click="genOpen = true">批量放票</el-button>
        </div>
      </div>

      <div class="row" style="margin-bottom: 12px">
        <div>
          <div class="hint">游玩日期</div>
          <el-date-picker v-model="q.date" type="date" value-format="YYYY-MM-DD" placeholder="全部日期"
                          style="width: 220px" @change="load(1)" />
        </div>
        <div>
          <div class="hint">票型</div>
          <el-select v-model="q.ticketTypeId" placeholder="全部票型" style="width: 220px" clearable @change="load(1)">
            <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </div>
        <el-button @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="visitDate" label="游玩日期" min-width="120" />
        <el-table-column prop="typeName" label="票型" min-width="150" />
        <el-table-column prop="period" label="时段" min-width="80" />
        <el-table-column label="放票量" min-width="90" align="right">
          <template #default="{ row }"><span class="num">{{ row.stock }}</span></template>
        </el-table-column>
        <el-table-column label="已售" min-width="80" align="right">
          <template #default="{ row }"><span class="num">{{ row.sold }}</span></template>
        </el-table-column>
        <el-table-column label="余票" min-width="80" align="right">
          <template #default="{ row }">
            <b class="num" :style="{ color: row.remain === 0 ? 'var(--bad)' : row.remain < 30 ? 'var(--amber)' : 'var(--ok)' }">
              {{ row.remain }}
            </b>
          </template>
        </el-table-column>
        <el-table-column label="售罄进度" min-width="150">
          <template #default="{ row }">
            <el-progress :percentage="Math.min(100, Number(row.sellRate))" :stroke-width="8"
                         :color="row.sellRate > 90 ? '#c4453f' : row.sellRate > 70 ? '#e08a2e' : '#2c8c63'" />
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="90" align="center">
          <template #default="{ row }">
            <span class="tag" :class="row.expired ? 't-gray' : row.remain === 0 ? 't-bad' : 't-ok'">
              {{ row.expired ? '已过期' : row.remain === 0 ? '售罄' : '在售' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100" align="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.expired" @click="openAdjust(row)">调整放票量</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-dialog v-model="genOpen" title="批量放票" width="480px">
      <el-form :model="gen" label-width="96px">
        <el-form-item label="起止日期">
          <el-date-picker v-model="gen.range" type="daterange" value-format="YYYY-MM-DD" style="width: 100%"
                          start-placeholder="开始日期" end-placeholder="结束日期" />
        </el-form-item>
        <el-form-item label="每日放票量">
          <el-input-number v-model="gen.stock" :min="10" :max="2000" :step="50" />
          <div class="hint">每个在售票型每天各放这么多张；已存在的日期自动跳过</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="genOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doGenerate">开始放票</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adjOpen" title="调整放票量" width="420px">
      <el-form label-width="96px">
        <el-form-item label="票型">{{ cur.typeName }} · {{ cur.visitDate }}</el-form-item>
        <el-form-item label="已售">{{ cur.sold }} 张</el-form-item>
        <el-form-item label="放票量"><el-input-number v-model="adjStock" :min="1" :max="5000" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAdjust">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { dayOffset } from '../../utils/format'

const rows = ref([])
const types = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const genOpen = ref(false)
const adjOpen = ref(false)
const adjStock = ref(200)
const cur = ref({})
const q = reactive({ page: 1, size: 10, date: '', ticketTypeId: null })
const gen = reactive({ range: [dayOffset(1), dayOffset(7)], stock: 200 })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/ticket/stock/page', { params: { ...q, date: q.date || undefined, ticketTypeId: q.ticketTypeId ?? undefined } })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

async function loadTypes() {
  const d = await http.get('/ticket/type/page', { params: { page: 1, size: 100 } })
  types.value = d.records
}

async function doGenerate() {
  if (!gen.range || gen.range.length !== 2) { ElMessage.warning('请选择起止日期'); return }
  saving.value = true
  try {
    const r = await http.post('/ticket/stock/generate', { startDate: gen.range[0], endDate: gen.range[1], stock: gen.stock })
    ElMessage.success(`已放票 ${r.created} 条，跳过 ${r.skipped} 条（${r.days} 天 × ${r.types} 个票型）`)
    genOpen.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

function openAdjust(row) {
  cur.value = row
  adjStock.value = row.stock
  adjOpen.value = true
}

async function saveAdjust() {
  saving.value = true
  try {
    await http.put(`/ticket/stock/${cur.value.id}`, { stock: adjStock.value })
    ElMessage.success('已调整')
    adjOpen.value = false
    load()
  } finally {
    saving.value = false
  }
}

function refreshCrowd() {
  load()
  ElMessage.success('已刷新余量')
}

onMounted(() => { loadTypes(); load() })
</script>
