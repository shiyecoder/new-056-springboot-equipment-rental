<template>
  <div>
    <div class="card">
      <div class="ct"><h3>雪道状态与拥挤度</h3>
        <div>
          <span class="hint" style="margin-right: 10px">今日在园 {{ inPark }} 人</span>
          <el-button @click="refresh">按客流重算拥挤度</el-button>
        </div>
      </div>
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="雪道实景" width="96">
          <template #default="{ row }">
            <img :src="row.image" style="width: 72px; height: 46px; object-fit: cover; border-radius: 5px" />
          </template>
        </el-table-column>
        <el-table-column prop="name" label="雪道" min-width="120" />
        <el-table-column prop="levelText" label="难度" min-width="80" />
        <el-table-column label="长度" min-width="90" align="right">
          <template #default="{ row }"><span class="num">{{ row.lengthM }} m</span></template>
        </el-table-column>
        <el-table-column label="承载" min-width="90" align="right">
          <template #default="{ row }"><span class="num">{{ row.capacity }} 人</span></template>
        </el-table-column>
        <el-table-column label="估算人数" min-width="100" align="right">
          <template #default="{ row }"><span class="num">{{ row.estimatePeople }}</span></template>
        </el-table-column>
        <el-table-column label="拥挤度" min-width="150">
          <template #default="{ row }">
            <div class="crowd">
              <div class="bars">
                <i v-for="i in 4" :key="i" :class="i <= row.crowdLevel ? 'on-' + row.crowdLevel : ''"></i>
              </div>
              <span class="txt">{{ row.crowdText }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="slopeTag(row.status)">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="120" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">调整</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" title="调整雪道状态" width="480px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="雪道">{{ form.name }} · {{ form.levelText }}</el-form-item>
        <el-form-item label="开放状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">开放</el-radio><el-radio :value="2">关闭</el-radio><el-radio :value="3">压雪中</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="拥挤度">
          <el-select v-model="form.crowdLevel" style="width: 100%">
            <el-option label="畅通" :value="1" /><el-option label="适中" :value="2" />
            <el-option label="拥挤" :value="3" /><el-option label="爆满" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="承载人数"><el-input-number v-model="form.capacity" :min="0" :max="2000" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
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
import { slopeTag } from '../../utils/format'

const rows = ref([])
const inPark = ref(0)
const loading = ref(false)
const dlg = ref(false)
const form = reactive({ id: null, name: '', levelText: '', status: 1, crowdLevel: 1, capacity: 0, remark: '' })

async function load() {
  loading.value = true
  try {
    const d = await http.get('/slope/realtime')
    rows.value = d.slopes
    inPark.value = d.inPark
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  await http.put(`/slope/${form.id}`, {
    status: form.status, crowdLevel: form.crowdLevel, capacity: form.capacity, remark: form.remark
  })
  ElMessage.success('已更新')
  dlg.value = false
  load()
}

async function refresh() {
  const r = await http.post('/slope/refresh-crowd')
  ElMessage.success(r.message)
  load()
}

onMounted(load)
</script>
