<template>
  <div>
    <div class="card">
      <div class="ct"><h3>报修与报废</h3>
        <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                   @click="openReport">报修登记</el-button>
      </div>
      <div class="row" style="margin-bottom: 12px">
        <div><div class="hint">处理状态</div>
          <el-select v-model="q.status" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="待处理" :value="0" /><el-option label="维修中" :value="1" />
            <el-option label="已完成" :value="2" /><el-option label="已报废" :value="3" />
          </el-select></div>
        <div><div class="hint">类型</div>
          <el-select v-model="q.type" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="报修" :value="1" /><el-option label="报废" :value="2" />
          </el-select></div>
        <el-button @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="装备" min-width="180">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 8px">
              <img v-if="row.image" :src="row.image" style="width: 38px; height: 28px; object-fit: cover; border-radius: 4px" />
              <div>
                <div>{{ row.gearName }}</div>
                <div class="hint">{{ row.gearSku }} · {{ row.gearSize }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="typeText" label="类型" min-width="80" />
        <el-table-column prop="quantity" label="数量" min-width="70" align="center" />
        <el-table-column prop="reason" label="故障描述" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="maintTag(row.status)">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="reportByName" label="报修人" min-width="100" />
        <el-table-column label="报修时间" min-width="150">
          <template #default="{ row }">{{ fmtDateTime(row.reportTime) }}</template>
        </el-table-column>
        <el-table-column label="维修费用" min-width="100" align="right">
          <template #default="{ row }"><span class="num">{{ money(row.cost) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" min-width="110" align="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status >= 2" @click="openHandle(row)">处理</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-dialog v-model="reportDlg" title="报修 / 报废登记" width="500px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="装备">
          <el-select v-model="form.gearId" filterable placeholder="选择装备" style="width: 100%">
            <el-option v-for="g in gears" :key="g.id" :label="`${g.name} · ${g.size}（${g.skuNo}）`" :value="g.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio :value="1">报修</el-radio><el-radio :value="2">报废</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量"><el-input-number v-model="form.quantity" :min="1" :max="50" /></el-form-item>
        <el-form-item label="故障描述"><el-input v-model="form.reason" type="textarea" :rows="3" placeholder="如 板刃卷边，需重新修刃" /></el-form-item>
        <el-form-item label="现场照片"><el-input v-model="form.photo" placeholder="/uploads/seed/gear/01.jpg" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReport">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handleDlg" title="处理维护单" width="460px">
      <el-form :model="handleForm" label-width="88px">
        <el-form-item label="装备">{{ handleForm.gearName }} · {{ handleForm.gearSize }}</el-form-item>
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.status">
            <el-radio :value="1">维修中</el-radio><el-radio :value="2">维修完成</el-radio><el-radio :value="3">判报废</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="维修费用"><el-input v-model="handleForm.cost" placeholder="0.00" /></el-form-item>
        <el-form-item label="处理说明"><el-input v-model="handleForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <div class="hint" style="margin-left: 88px">判报废会把对应件数从可租库存中永久扣减</div>
      <template #footer>
        <el-button @click="handleDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doHandle">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { fmtDateTime, maintTag, money } from '../../utils/format'

const rows = ref([])
const gears = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const reportDlg = ref(false)
const handleDlg = ref(false)
const q = reactive({ page: 1, size: 10, status: null, type: null })
const form = reactive({ gearId: null, type: 1, quantity: 1, reason: '', photo: '' })
const handleForm = reactive({ id: null, gearName: '', gearSize: '', status: 2, cost: '0.00', remark: '' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/gear/maintenance/page', { params: { ...q, status: q.status ?? undefined, type: q.type ?? undefined } })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

async function loadGears() {
  const d = await http.get('/gear/page', { params: { page: 1, size: 100 } })
  gears.value = d.records
}

function openReport() {
  Object.assign(form, { gearId: null, type: 1, quantity: 1, reason: '', photo: '' })
  reportDlg.value = true
}

async function doReport() {
  if (!form.gearId) { ElMessage.warning('请选择装备'); return }
  if (!form.reason) { ElMessage.warning('请填写故障描述'); return }
  saving.value = true
  try {
    await http.post('/gear/maintenance', { ...form })
    ElMessage.success('已登记报修')
    reportDlg.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

function openHandle(row) {
  Object.assign(handleForm, { id: row.id, gearName: row.gearName, gearSize: row.gearSize, status: 2, cost: '0.00', remark: '' })
  handleDlg.value = true
}

async function doHandle() {
  saving.value = true
  try {
    await http.put(`/gear/maintenance/${handleForm.id}/handle`, {
      status: handleForm.status, cost: handleForm.cost, remark: handleForm.remark
    })
    ElMessage.success('已处理')
    handleDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(() => { loadGears(); load() })
</script>
