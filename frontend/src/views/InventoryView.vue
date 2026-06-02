<template>
  <div>
    <section class="panel">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-alert title="盘点任务用于核对资产是否在位、损坏或位置不符，异常会同步写入资产生命周期。" type="info" show-icon :closable="false" />
        </div>
        <el-button type="primary" :icon="Plus" @click="openCreate">创建盘点任务</el-button>
      </div>
      <el-table v-loading="loading" :data="tasks" border height="300" @row-click="selectTask">
        <el-table-column prop="title" label="任务名称" min-width="180" />
        <el-table-column prop="locationName" label="盘点位置" min-width="140" />
        <el-table-column prop="creatorName" label="创建人" width="110" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="tag(inventoryStatuses, row.status).type">{{ tag(inventoryStatuses, row.status).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="180">
          <template #default="{ row }">
            <el-progress :percentage="progress(row)" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :disabled="row.status === 'COMPLETED'" @click.stop="complete(row)">完成</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section v-if="selectedTask" class="panel">
      <div class="panel-title">盘点明细：{{ selectedTask.title }}</div>
      <el-table v-loading="itemLoading" :data="items" border height="420">
        <el-table-column prop="assetCode" label="资产编号" min-width="150" />
        <el-table-column prop="assetName" label="资产名称" min-width="160" />
        <el-table-column prop="plannedLocationName" label="账面位置" min-width="140" />
        <el-table-column prop="actualLocationName" label="实际位置" min-width="140" />
        <el-table-column prop="assetStatus" label="资产状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tag(assetStatuses, row.assetStatus).type">{{ tag(assetStatuses, row.assetStatus).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkStatus" label="盘点结果" width="120">
          <template #default="{ row }">
            <el-tag :type="tag(inventoryCheckStatuses, row.checkStatus).type">{{ tag(inventoryCheckStatuses, row.checkStatus).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openUpdate(row)">登记</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="createDialog" title="创建盘点任务" width="560px">
      <el-form ref="createRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="createForm.title" />
        </el-form-item>
        <el-form-item label="盘点位置">
          <el-select v-model="createForm.locationId" clearable placeholder="不选则盘点全部资产" style="width: 100%">
            <el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="updateDialog" title="登记盘点结果" width="560px">
      <el-form ref="updateRef" :model="updateForm" :rules="updateRules" label-width="96px">
        <el-form-item label="资产">
          <el-input :model-value="selectedItem?.assetName" disabled />
        </el-form-item>
        <el-form-item label="盘点结果" prop="checkStatus">
          <el-select v-model="updateForm.checkStatus" style="width: 100%">
            <el-option v-for="(item, key) in inventoryCheckStatuses" :key="key" :label="item.text" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="实际位置">
          <el-select v-model="updateForm.actualLocationId" clearable style="width: 100%">
            <el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="updateForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="updateDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitUpdate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { completeInventoryTask, createInventoryTask, fetchInventoryItems, fetchInventoryTasks, fetchLocations, updateInventoryItem } from '../api/modules'
import { assetStatuses, inventoryCheckStatuses, inventoryStatuses, tag } from '../utils/dictionaries'

const loading = ref(false)
const itemLoading = ref(false)
const saving = ref(false)
const tasks = ref([])
const items = ref([])
const locations = ref([])
const selectedTask = ref(null)
const selectedItem = ref(null)
const createDialog = ref(false)
const updateDialog = ref(false)
const createRef = ref()
const updateRef = ref()
const createForm = reactive({ title: '', locationId: null, remark: '' })
const updateForm = reactive({ checkStatus: 'NORMAL', actualLocationId: null, description: '' })
const createRules = { title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }] }
const updateRules = { checkStatus: [{ required: true, message: '请选择盘点结果', trigger: 'change' }] }

const progress = (row) => row.itemTotal ? Math.round(Number(row.checkedCount || 0) * 100 / Number(row.itemTotal)) : 0

const load = async () => {
  loading.value = true
  try {
    const [taskRows, locationRows] = await Promise.all([fetchInventoryTasks(), fetchLocations()])
    tasks.value = taskRows
    locations.value = locationRows
    if (!selectedTask.value && tasks.value.length) {
      await selectTask(tasks.value[0])
    }
  } finally {
    loading.value = false
  }
}

const selectTask = async (row) => {
  selectedTask.value = row
  itemLoading.value = true
  try {
    items.value = await fetchInventoryItems(row.id)
  } finally {
    itemLoading.value = false
  }
}

const openCreate = () => {
  Object.assign(createForm, { title: '', locationId: null, remark: '' })
  createDialog.value = true
}

const submitCreate = async () => {
  await createRef.value.validate()
  saving.value = true
  try {
    await createInventoryTask(createForm)
    ElMessage.success('盘点任务已创建')
    createDialog.value = false
    selectedTask.value = null
    await load()
  } finally {
    saving.value = false
  }
}

const openUpdate = (row) => {
  selectedItem.value = row
  Object.assign(updateForm, {
    checkStatus: row.checkStatus === 'UNCHECKED' ? 'NORMAL' : row.checkStatus,
    actualLocationId: row.actualLocationId || row.plannedLocationId,
    description: row.description || ''
  })
  updateDialog.value = true
}

const submitUpdate = async () => {
  await updateRef.value.validate()
  saving.value = true
  try {
    await updateInventoryItem(selectedItem.value.id, updateForm)
    ElMessage.success('盘点结果已保存')
    updateDialog.value = false
    await selectTask(selectedTask.value)
    await load()
  } finally {
    saving.value = false
  }
}

const complete = async (row) => {
  await ElMessageBox.confirm(`确认完成盘点任务 ${row.title}？`, '完成盘点', { type: 'warning' })
  await completeInventoryTask(row.id)
  ElMessage.success('盘点任务已完成')
  await load()
}

onMounted(load)
</script>
