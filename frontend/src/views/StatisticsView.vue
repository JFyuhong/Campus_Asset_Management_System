<template>
  <div v-loading="loading">
    <section class="panel value-panel">
      <div>
        <div class="metric-label">资产总价值</div>
        <div class="metric-value">{{ Number(overview.totalValue || 0).toLocaleString() }}</div>
      </div>
      <div>
        <div class="metric-label">待审批申请</div>
        <div class="metric-value">{{ overview.pendingApplications || 0 }}</div>
      </div>
      <div>
        <div class="metric-label">逾期未还</div>
        <div class="metric-value danger">{{ overview.overdue || 0 }}</div>
      </div>
    </section>

    <section class="chart-grid stats-grid">
      <div class="panel">
        <div class="panel-title">资产状态</div>
        <BaseChart :option="statusOption" />
      </div>
      <div class="panel">
        <div class="panel-title">分类分布</div>
        <BaseChart :option="categoryOption" />
      </div>
      <div class="panel">
        <div class="panel-title">借用趋势</div>
        <BaseChart :option="trendOption" />
      </div>
      <div class="panel">
        <div class="panel-title">热门借用排行</div>
        <el-table :data="dashboard.popularAssets || []" height="320">
          <el-table-column type="index" width="60" />
          <el-table-column prop="name" label="资产" min-width="160" />
          <el-table-column prop="assetCode" label="编号" min-width="150" />
          <el-table-column prop="value" label="次数" width="90" />
        </el-table>
      </div>
      <div class="panel">
        <div class="panel-title">分类资产价值</div>
        <BaseChart :option="categoryValueOption" />
      </div>
      <div class="panel">
        <div class="panel-title">维修费用趋势</div>
        <BaseChart :option="repairCostOption" />
      </div>
      <div class="panel">
        <div class="panel-title">高风险资产 TOP 10</div>
        <el-table :data="dashboard.riskAssets || []" height="320">
          <el-table-column type="index" width="60" />
          <el-table-column prop="name" label="资产" min-width="160" />
          <el-table-column prop="assetCode" label="编号" min-width="150" />
          <el-table-column prop="value" label="健康度" width="120">
            <template #default="{ row }">
              <el-progress :percentage="Number(row.value || 0)" :stroke-width="8" :status="Number(row.value || 0) < 60 ? 'exception' : undefined" />
            </template>
          </el-table-column>
          <el-table-column prop="repairCount" label="维修次数" width="100" />
        </el-table>
      </div>
      <div class="panel">
        <div class="panel-title">资产周转率排行</div>
        <el-table :data="dashboard.turnoverRanking || []" height="320">
          <el-table-column type="index" width="60" />
          <el-table-column prop="name" label="资产" min-width="160" />
          <el-table-column prop="assetCode" label="编号" min-width="150" />
          <el-table-column prop="value" label="日均借用" width="110" />
          <el-table-column prop="borrowCount" label="总次数" width="90" />
        </el-table>
      </div>
      <div class="panel">
        <div class="panel-title">逾期用户排行</div>
        <el-table :data="dashboard.overdueRanking || []" height="320">
          <el-table-column type="index" width="60" />
          <el-table-column prop="name" label="用户" min-width="140" />
          <el-table-column prop="username" label="账号" min-width="140" />
          <el-table-column prop="value" label="逾期次数" width="120" />
        </el-table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { fetchDashboard } from '../api/modules'
import BaseChart from '../components/BaseChart.vue'
import { assetStatuses } from '../utils/dictionaries'

const loading = ref(false)
const dashboard = ref({})
const overview = computed(() => dashboard.value.overview || {})
const palette = ['#2a7f62', '#2563eb', '#f59e0b', '#dc2626', '#64748b', '#0f766e']

const load = async () => {
  loading.value = true
  try {
    dashboard.value = await fetchDashboard()
  } finally {
    loading.value = false
  }
}

const statusData = computed(() => (dashboard.value.assetStatus || []).map((item) => ({
  ...item,
  name: assetStatuses[item.name]?.text || item.name
})))

const statusOption = computed(() => ({
  color: palette,
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: ['40%', '68%'], data: statusData.value }]
}))

const categoryOption = computed(() => ({
  color: ['#2a7f62'],
  tooltip: {},
  grid: { left: 48, right: 20, top: 20, bottom: 36 },
  xAxis: { type: 'category', data: (dashboard.value.categoryAssets || []).map((item) => item.name) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{ type: 'bar', data: (dashboard.value.categoryAssets || []).map((item) => item.value), barWidth: 28 }]
}))

const trendOption = computed(() => ({
  color: ['#2563eb'],
  tooltip: { trigger: 'axis' },
  grid: { left: 48, right: 20, top: 20, bottom: 36 },
  xAxis: { type: 'category', data: (dashboard.value.borrowTrend || []).map((item) => String(item.name).slice(5)) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{ type: 'line', smooth: true, areaStyle: { opacity: 0.12 }, data: (dashboard.value.borrowTrend || []).map((item) => item.value) }]
}))

const categoryValueOption = computed(() => ({
  color: ['#2563eb', '#2a7f62', '#f59e0b', '#dc2626', '#64748b'],
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: ['38%', '66%'], data: dashboard.value.categoryValue || [] }]
}))

const repairCostOption = computed(() => ({
  color: ['#dc2626'],
  tooltip: { trigger: 'axis' },
  grid: { left: 58, right: 20, top: 20, bottom: 36 },
  xAxis: { type: 'category', data: (dashboard.value.repairCostTrend || []).map((item) => String(item.name).slice(5)) },
  yAxis: { type: 'value' },
  series: [{ type: 'line', smooth: true, areaStyle: { opacity: 0.1 }, data: (dashboard.value.repairCostTrend || []).map((item) => item.value) }]
}))

onMounted(load)
</script>

<style scoped>
.value-panel {
  display: grid;
  grid-template-columns: repeat(3, minmax(180px, 1fr));
  gap: 18px;
  margin-bottom: 16px;
}

.danger {
  color: #dc2626;
}

.stats-grid {
  align-items: stretch;
}

@media (max-width: 760px) {
  .value-panel {
    grid-template-columns: 1fr;
  }
}
</style>
