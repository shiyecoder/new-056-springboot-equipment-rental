<template>
  <div>
    <div class="card">
      <div class="ct"><h3>装备库存</h3>
        <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                   @click="openNew">新增装备</el-button>
      </div>
      <div class="row" style="margin-bottom: 12px">
        <div><div class="hint">关键词</div>
          <el-input v-model="q.keyword" placeholder="名称 / 编号 / 尺码" style="width: 220px" clearable @keyup.enter="load(1)" /></div>
        <div><div class="hint">品类</div>
          <el-select v-model="q.category" placeholder="全部品类" style="width: 200px" clearable @change="load(1)">
            <el-option label="雪板" :value="1" /><el-option label="雪鞋" :value="2" />
            <el-option label="雪服" :value="3" /><el-option label="头盔" :value="4" />
          </el-select></div>
        <div><div class="hint">状态</div>
          <el-select v-model="q.status" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="可租" :value="1" /><el-option label="停用" :value="0" />
          </el-select></div>
        <el-button @click="load(1)">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="图片" width="86">
          <template #default="{ row }">
            <img :src="row.image" style="width: 62px; height: 42px; object-fit: cover; border-radius: 5px" />
          </template>
        </el-table-column>
        <el-table-column prop="skuNo" label="编号" min-width="100">
          <template #default="{ row }"><span class="mono">{{ row.skuNo }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="装备名" min-width="170" />
        <el-table-column prop="categoryText" label="品类" min-width="80" />
        <el-table-column prop="size" label="尺码" min-width="90" />
        <el-table-column label="押金" min-width="95" align="right">
          <template #default="{ row }"><span class="num">{{ money(row.deposit) }}</span></template>
        </el-table-column>
        <el-table-column label="日租金" min-width="95" align="right">
          <template #default="{ row }"><span class="num">{{ money(row.rentPrice) }}</span></template>
        </el-table-column>
        <el-table-column label="可租库存" min-width="100" align="right">
          <template #default="{ row }">
            <b class="num" :style="{ color: row.stock === 0 ? 'var(--bad)' : row.stock < 8 ? 'var(--amber)' : 'var(--p)' }">
              {{ row.stock }}
            </b>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="90" align="center">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 't-ok' : 't-gray'">{{ row.status === 1 ? '可租' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="190" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openStock(row)">出入库</el-button>
            <el-button link type="primary" @click="toggle(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑装备' : '新增装备'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="装备编号"><el-input v-model="form.skuNo" placeholder="如 SB-101" /></el-form-item>
        <el-form-item label="装备名"><el-input v-model="form.name" placeholder="如 双板套装 · 进阶" /></el-form-item>
        <el-form-item label="品类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option label="雪板" :value="1" /><el-option label="雪鞋" :value="2" />
            <el-option label="雪服" :value="3" /><el-option label="头盔" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="尺码"><el-input v-model="form.size" placeholder="如 170cm / 42 码 / L" /></el-form-item>
        <el-form-item label="押金"><el-input v-model="form.deposit" placeholder="500.00" /></el-form-item>
        <el-form-item label="日租金"><el-input v-model="form.rentPrice" placeholder="60.00" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="form.stock" :min="0" :max="200" /></el-form-item>
        <el-form-item label="图片"><el-input v-model="form.image" placeholder="/uploads/seed/gear/01.jpg" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="stockDlg" title="装备出入库" width="420px">
      <el-form label-width="96px">
        <el-form-item label="装备">{{ cur.name }} · {{ cur.size }}</el-form-item>
        <el-form-item label="当前库存">{{ cur.stock }} 件</el-form-item>
        <el-form-item label="调整数量">
          <el-input-number v-model="delta" :min="-999" :max="999" />
          <div class="hint">正数入库，负数出库</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stockDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doStock">确认</el-button>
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
const stockDlg = ref(false)
const delta = ref(1)
const cur = ref({})
const q = reactive({ page: 1, size: 10, keyword: '', category: null, status: null })
const form = reactive({ id: null, skuNo: '', name: '', category: 1, size: '', deposit: '', rentPrice: '', stock: 0, image: '/uploads/seed/gear/01.jpg', status: 1 })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/gear/page', {
      params: { ...q, keyword: q.keyword || undefined, category: q.category ?? undefined, status: q.status ?? undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.category = null; q.status = null
  load(1)
}

function openNew() {
  Object.assign(form, { id: null, skuNo: '', name: '', category: 1, size: '', deposit: '500.00', rentPrice: '60.00', stock: 10, image: '/uploads/seed/gear/01.jpg', status: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row, { deposit: String(row.deposit), rentPrice: String(row.rentPrice) })
  dlg.value = true
}

async function save() {
  if (!form.name || !form.skuNo) { ElMessage.warning('编号与装备名不能为空'); return }
  saving.value = true
  try {
    if (form.id) await http.put(`/gear/${form.id}`, { ...form })
    else await http.post('/gear', { ...form })
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openStock(row) {
  cur.value = row
  delta.value = 1
  stockDlg.value = true
}

async function doStock() {
  saving.value = true
  try {
    const r = await http.put(`/gear/${cur.value.id}/stock`, { delta: delta.value })
    ElMessage.success(`已调整，当前库存 ${r.stock} 件`)
    stockDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await http.put(`/gear/${row.id}/status`, { status: row.status === 1 ? 0 : 1 })
  ElMessage.success(row.status === 1 ? '已停用' : '已启用')
  load()
}

onMounted(() => load())
</script>
