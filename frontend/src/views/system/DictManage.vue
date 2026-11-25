<template>
  <div class="card">
    <div class="ct"><h3>数据字典</h3><span class="more">状态码与文案的统一口径</span></div>
    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="dictName" label="字典名称" min-width="130" />
      <el-table-column prop="dictType" label="类型编码" min-width="150">
        <template #default="{ row }"><span class="mono">{{ row.dictType }}</span></template>
      </el-table-column>
      <el-table-column prop="labels" label="字典项" min-width="320" show-overflow-tooltip />
      <el-table-column label="条目数" min-width="90" align="right">
        <template #default="{ row }"><span class="num">{{ row.count }}</span></template>
      </el-table-column>
      <el-table-column label="状态" min-width="90" align="center">
        <template #default>
          <span class="tag t-ok">启用</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../../api/request'

const rows = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    rows.value = await http.get('/system/dict/list')
  } finally {
    loading.value = false
  }
})
</script>
