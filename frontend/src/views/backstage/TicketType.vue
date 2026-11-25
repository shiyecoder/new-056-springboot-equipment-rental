<template>
  <div>
    <div class="card">
      <div class="ct"><h3>票型与价格</h3>
        <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                   @click="openNew">新增票型</el-button>
      </div>
      <div class="row" style="margin-bottom: 12px">
        <div>
          <div class="hint">票名</div>
          <el-input v-model="q.keyword" placeholder="按票名搜索" style="width: 220px" clearable @keyup.enter="load(1)" />
        </div>
        <div>
          <div class="hint">时段</div>
          <el-select v-model="q.period" placeholder="全部时段" style="width: 200px" clearable @change="load(1)">
            <el-option label="全天" :value="1" /><el-option label="半天" :value="2" /><el-option label="夜场" :value="3" />
          </el-select>
        </div>
        <div>
          <div class="hint">状态</div>
          <el-select v-model="q.status" placeholder="全部状态" style="width: 200px" clearable @change="load(1)">
            <el-option label="在售" :value="1" /><el-option label="停售" :value="0" />
          </el-select>
        </div>
        <el-button @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="配图" width="86">
          <template #default="{ row }">
            <img :src="row.coverImage" style="width: 62px; height: 42px; object-fit: cover; border-radius: 5px" />
          </template>
        </el-table-column>
        <el-table-column prop="name" label="票名" min-width="150" />
        <el-table-column prop="periodText" label="时段" min-width="80" />
        <el-table-column label="价格" min-width="100" align="right">
          <template #default="{ row }"><b class="num" style="color: var(--bad)">{{ money(row.price) }}</b></template>
        </el-table-column>
        <el-table-column label="可用时间" min-width="130">
          <template #default="{ row }">{{ row.startTime }} — {{ row.endTime }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" min-width="70" align="center" />
        <el-table-column label="状态" min-width="90" align="center">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 't-ok' : 't-gray'">{{ row.status === 1 ? '在售' : '停售' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="170" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="toggle(row)">{{ row.status === 1 ? '停售' : '上架' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑票型' : '新增票型'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="票名"><el-input v-model="form.name" placeholder="如 全天畅滑票" /></el-form-item>
        <el-form-item label="时段">
          <el-select v-model="form.period" style="width: 100%">
            <el-option label="全天" :value="1" /><el-option label="半天" :value="2" /><el-option label="夜场" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="价格"><el-input v-model="form.price" placeholder="如 328.00" /></el-form-item>
        <el-form-item label="生效时间">
          <el-time-picker v-model="form.startTime" format="HH:mm" value-format="HH:mm:ss" placeholder="08:30" style="width: 48%" />
          <span style="margin: 0 6px">—</span>
          <el-time-picker v-model="form.endTime" format="HH:mm" value-format="HH:mm:ss" placeholder="17:00" style="width: 48%" />
        </el-form-item>
        <el-form-item label="配图">
          <el-input v-model="form.coverImage" placeholder="/uploads/seed/ticket/01.jpg" />
          <div class="hint">图片一律走本地 uploads，禁止外链</div>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" :max="999" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">在售</el-radio><el-radio :value="0">停售</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { money } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', period: null, status: null })
const form = reactive({ id: null, name: '', period: 1, price: '', startTime: '', endTime: '', coverImage: '', sort: 100, status: 1 })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/ticket/type/page', { params: { ...q, keyword: q.keyword || undefined, period: q.period ?? undefined, status: q.status ?? undefined } })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.period = null; q.status = null
  load(1)
}

function openNew() {
  Object.assign(form, { id: null, name: '', period: 1, price: '', startTime: '08:30:00', endTime: '17:00:00', coverImage: '/uploads/seed/ticket/01.jpg', sort: 100, status: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row, { price: String(row.price) })
  dlg.value = true
}

async function save() {
  if (!form.name) { ElMessage.warning('请填写票名'); return }
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) await http.put(`/ticket/type/${form.id}`, payload)
    else await http.post('/ticket/type', payload)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await http.put(`/ticket/type/${row.id}/status`, { status: row.status === 1 ? 0 : 1 })
  ElMessage.success(row.status === 1 ? '已停售' : '已上架')
  load()
}

onMounted(() => load())
</script>
