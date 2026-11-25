<template>
  <div class="pwrap" style="padding-top: 22px">
    <div class="card" style="background: linear-gradient(120deg, #0a2338, #123a5e); color: #fff; border: none">
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 16px">
        <div>
          <div style="font-size: 18px; font-weight: 600">雪场实况 · 实时更新</div>
          <div style="color: #b9cfe0; font-size: 12.5px; margin-top: 5px">
            开放 {{ openSlopes }} / {{ slopes.length }} 条雪道 · 缆车运行中 {{ runCables }} 条
          </div>
        </div>
        <div style="display: flex; gap: 34px">
          <div><div style="font-size: 11.5px; color: #87a3ba">今日在园</div><b class="num" style="font-size: 22px">{{ inPark }}</b></div>
          <div><div style="font-size: 11.5px; color: #87a3ba">压雪作业</div><b class="num" style="font-size: 22px">{{ grooming }}</b></div>
          <div><div style="font-size: 11.5px; color: #87a3ba">拥挤雪道</div><b class="num" style="font-size: 22px">{{ crowded }}</b></div>
        </div>
      </div>
    </div>

    <div class="grid g2" style="margin-top: 14px">
      <div v-for="s in slopes" :key="s.id" class="card" style="margin-bottom: 0; padding: 0; overflow: hidden">
        <div style="position: relative">
          <img :src="s.image" style="width: 100%; height: 128px; object-fit: cover; display: block" />
          <span class="tag on-photo" :class="slopeTag(s.status)" style="position: absolute; top: 10px; right: 10px">{{ s.statusText }}</span>
        </div>
        <div style="padding: 12px 14px">
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div style="font-size: 14px; font-weight: 600">{{ s.name }}</div>
            <span class="hint">{{ s.levelText }} · {{ s.lengthM }}m</span>
          </div>
          <div class="crowd" style="margin-top: 8px">
            <div class="bars">
              <i v-for="i in 4" :key="i" :class="i <= s.crowdLevel ? 'on-' + s.crowdLevel : ''"></i>
            </div>
            <span class="txt">{{ s.crowdText }}</span>
            <span class="hint" style="margin-left: auto">估算 {{ s.estimatePeople }} 人 / 承载 {{ s.capacity }}</span>
          </div>
          <div class="hint" style="margin-top: 6px">{{ s.remark }}</div>
        </div>
      </div>
    </div>

    <div class="card" style="margin-top: 14px">
      <div class="ct"><h3>缆车排队</h3><span class="more">实时等待时间</span></div>
      <el-table :data="cables">
        <el-table-column prop="name" label="缆车" min-width="200" />
        <el-table-column label="等待" min-width="120" align="right">
          <template #default="{ row }"><b class="num">{{ row.waitMinutes }}</b> 分钟</template>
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
import { computed, onMounted, ref } from 'vue'
import http from '../../api/request'
import { cableTag, slopeTag } from '../../utils/format'

const slopes = ref([])
const cables = ref([])
const inPark = ref(0)

const openSlopes = computed(() => slopes.value.filter(s => s.status === 1).length)
const runCables = computed(() => cables.value.filter(c => c.status === 1).length)
const grooming = computed(() => slopes.value.filter(s => s.status === 3).length)
const crowded = computed(() => slopes.value.filter(s => s.crowdLevel >= 3).length)

onMounted(async () => {
  const d = await http.get('/slope/realtime')
  slopes.value = d.slopes
  cables.value = d.cables
  inPark.value = d.inPark
})
</script>
