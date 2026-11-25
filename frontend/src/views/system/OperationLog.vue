<template>
  <div class="card">
    <div class="ct"><h3>操作日志</h3><span class="more">后台写操作统一经 AOP 记录</span></div>
    <div class="row" style="margin-bottom: 12px">
      <div><div class="hint">模块</div>
        <el-select v-model="q.module" placeholder="全部模块" style="width: 200px" clearable @change="load(1)">
          <el-option label="票务中心" value="票务中心" /><el-option label="订单" value="订单" />
          <el-option label="雪具房" value="雪具房" /><el-option label="雪场运营" value="雪场运营" />
          <el-option label="系统" value="系统" /><el-option label="公告管理" value="公告管理" />
        </el-select></div>
      <div><div class="hint">操作描述</div>
        <el-input v-model="q.keyword" placeholder="如 放票 / 取件" style="width: 220px" clearable @keyup.enter="load(1)" /></div>
      <el-button @click="load(1)">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="operatorName" label="操作人" min-width="110" />
      <el-table-column prop="module" label="模块" min-width="110" />
      <el-table-column prop="action" label="操作" min-width="150" />
      <el-table-column label="请求" min-width="260">
        <template #default="{ row }">
          <span class="mono" style="font-size: 12px">{{ row.requestMethod }} {{ row.requestUri }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" min-width="120" />
      <el-table-column label="耗时" min-width="90" align="right">
        <template #default="{ row }"><span class="num">{{ row.costMs }} ms</span></template>
      </el-table-column>
      <el-table-column label="时间" min-width="150">
        <template #default="{ row }">{{ fmtDateTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                   :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import http from '../../api/request'
import { fmtDateTime } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const q = reactive({ page: 1, size: 10, module: '', keyword: '' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/system/log/page', {
      params: { ...q, module: q.module || undefined, keyword: q.keyword || undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

onMounted(() => load())
</script>
