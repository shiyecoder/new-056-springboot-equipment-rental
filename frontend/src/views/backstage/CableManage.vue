<template>
  <div>
    <div class="card">
      <div class="ct"><h3>缆车与排队</h3><span class="more">每 60 秒刷新一次</span></div>
      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="name" label="缆车" min-width="200" />
        <el-table-column label="当前等待" min-width="160">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 10px">
              <b class="num" style="font-size: 16px; color: var(--p)">{{ row.waitMinutes }}</b>
              <span class="hint">分钟</span>
              <el-progress :percentage="Math.min(100, row.waitMinutes * 5)" :show-text="false" :stroke-width="6"
                           style="width: 80px" :color="row.waitMinutes > 15 ? '#c4453f' : row.waitMinutes > 8 ? '#e08a2e' : '#2c8c63'" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="排队人数" min-width="110" align="right">
          <template #default="{ row }"><span class="num">{{ row.queueCount }}</span></template>
        </el-table-column>
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="cableTag(row.status)">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="调度说明" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" min-width="110" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">调度</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" title="缆车调度" width="460px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="缆车">{{ form.name }}</el-form-item>
        <el-form-item label="等待分钟"><el-input-number v-model="form.waitMinutes" :min="0" :max="180" /></el-form-item>
        <el-form-item label="排队人数"><el-input-number v-model="form.queueCount" :min="0" :max="2000" /></el-form-item>
        <el-form-item label="运行状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">运行</el-radio><el-radio :value="2">停运</el-radio><el-radio :value="3">检修</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="调度说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'
import { cableTag } from '../../utils/format'

const rows = ref([])
const loading = ref(false)
const dlg = ref(false)
const form = reactive({ id: null, name: '', waitMinutes: 0, queueCount: 0, status: 1, remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await http.get('/slope/cable/list')
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  await http.put(`/slope/cable/${form.id}`, {
    waitMinutes: form.waitMinutes, queueCount: form.queueCount, status: form.status, remark: form.remark
  })
  ElMessage.success('已更新调度')
  dlg.value = false
  load()
}

onMounted(() => {
  load()
  setInterval(load, 60000)
})
</script>
