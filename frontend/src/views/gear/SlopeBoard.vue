<template>
  <div>
    <div class="card">
      <div class="ct"><h3>雪道与拥挤度</h3><span class="more">今日在园 {{ inPark }} 人 · 开放 {{ rows.filter(r => r.status === 1).length }} 条</span></div>
      <div class="grid g2">
        <div v-for="s in rows" :key="s.id" class="slope-item">
          <img :src="s.image" class="cover" />
          <div class="bd">
            <div style="display: flex; justify-content: space-between; align-items: center">
              <div style="font-weight: 600">{{ s.name }}</div>
              <span class="tag" :class="slopeTag(s.status)">{{ s.statusText }}</span>
            </div>
            <div class="hint">{{ s.levelText }} · {{ s.lengthM }}m · 承载 {{ s.capacity }} 人</div>
            <div class="crowd" style="margin-top: 6px">
              <div class="bars">
                <i v-for="i in 4" :key="i" :class="i <= s.crowdLevel ? 'on-' + s.crowdLevel : ''"></i>
              </div>
              <span class="txt">{{ s.crowdText }} · 估算 {{ s.estimatePeople }} 人</span>
            </div>
            <div class="hint" style="margin-top: 4px">{{ s.remark }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="ct"><h3>缆车排队</h3></div>
      <el-table :data="cables">
        <el-table-column prop="name" label="缆车" min-width="200" />
        <el-table-column label="等待" min-width="120" align="right">
          <template #default="{ row }"><span class="num">{{ row.waitMinutes }} 分钟</span></template>
        </el-table-column>
        <el-table-column label="排队人数" min-width="110" align="right">
          <template #default="{ row }"><span class="num">{{ row.queueCount }}</span></template>
        </el-table-column>
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="cableTag(row.status)">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="240" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../../api/request'
import { cableTag, slopeTag } from '../../utils/format'

const rows = ref([])
const cables = ref([])
const inPark = ref(0)

onMounted(async () => {
  const d = await http.get('/slope/realtime')
  rows.value = d.slopes
  cables.value = d.cables
  inPark.value = d.inPark
})
</script>

<style scoped>
.slope-item {
  display: flex; gap: 12px; border: 1px solid var(--line); border-radius: 10px;
  overflow: hidden; background: #fff;
}
.slope-item .cover { width: 132px; height: 96px; object-fit: cover; flex: 0 0 132px; }
.slope-item .bd { padding: 9px 12px 9px 0; flex: 1; min-width: 0; }
</style>
