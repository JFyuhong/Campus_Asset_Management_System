<template>
  <section class="panel">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="filters.status" clearable placeholder="工单状态" style="width: 150px" @change="load">
          <el-option v-for="(item, key) in repairStatuses" :key="key" :label="item.text" :value="key" />
        </el-select>
        <el-alert v-if="auth.user?.roleCode === 'REPAIRER'" title="维修人员仅显示分配给自己的工单" type="info" show-icon :closable="false" />
      </div>
      <el-button v-if="canCreate" type="primary" :icon="Plus" @click="openCreate">新增工单</el-button>
    </div>
    <el-table v-loading="loading" :data="repairs" border height="620">
      <el-table-column prop="assetCode" label="资产编号" min-width="150" />
      <el-table-column prop="assetName" label="资产名称" min-width="160" />
      <el-table-column prop="reporterName" label="报修人" width="110" />
      <el-table-column prop="repairerName" label="维修人员" width="120" />
      <el-table-column prop="sourceType" label="来源" width="120" />
      <el-table-column prop="problemDescription" label="问题描述" min-width="240" show-overflow-tooltip />
      <el-table-column prop="repairCost" label="费用" width="100" />
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="tag(repairStatuses, row.status).type">{{ tag(repairStatuses, row.status).text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="repairResult" label="维修结果" min-width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-tooltip content="处理">
            <el-button :icon="Edit" circle type="primary" @click="openUpdate(row)" />
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createDialog" title="新增维修工单" width="640px">
      <el-form ref="createRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="资产" prop="assetId">
          <el-select v-model="createForm.assetId" filterable style="width: 100%">
            <el-option v-for="item in repairableAssets" :key="item.id" :label="`${item.assetName}（${item.assetCode}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="canAssign" label="维修人员">
          <el-select v-model="createForm.repairerId" clearable style="width: 100%">
            <el-option v-for="item in repairers" :key="item.id" :label="item.realName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述" prop="problemDescription">
          <el-input v-model="createForm.problemDescription" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="预估费用">
          <el-input-number v-model="createForm.repairCost" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="updateDialog" title="处理维修工单" width="620px">
      <el-form ref="updateRef" :model="updateForm" :rules="updateRules" label-width="96px">
        <el-form-item v-if="canAssign" label="维修人员">
          <el-select v-model="updateForm.repairerId" clearable style="width: 100%">
            <el-option v-for="item in repairers" :key="item.id" :label="item.realName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="updateForm.status" style="width: 100%">
            <el-option v-for="(item, key) in repairStatuses" :key="key" :label="item.text" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="维修费用">
          <el-input-number v-model="updateForm.repairCost" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="维修结果">
          <el-input v-model="updateForm.repairResult" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="updateDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitUpdate">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Edit, Plus } from '@element-plus/icons-vue'
import {
  createRepair,
  fetchAssets,
  fetchRepairers,
  fetchRepairs,
  updateRepair
} from '../api/modules'
import { useAuthStore } from '../store/auth'
import { repairStatuses, tag } from '../utils/dictionaries'

const loading = ref(false)
const saving = ref(false)
const repairs = ref([])
const assets = ref([])
const repairers = ref([])
const auth = useAuthStore()
const filters = reactive({ status: '' })
const createDialog = ref(false)
const updateDialog = ref(false)
const createRef = ref()
const updateRef = ref()
const selected = ref(null)
const createForm = reactive({ assetId: null, repairerId: null, sourceType: 'MANUAL', problemDescription: '', repairCost: 0 })
const updateForm = reactive({ repairerId: null, status: 'PROCESSING', repairResult: '', repairCost: 0 })

const canCreate = computed(() => ['ADMIN', 'ASSET_MANAGER'].includes(auth.user?.roleCode))
const canAssign = computed(() => ['ADMIN', 'ASSET_MANAGER'].includes(auth.user?.roleCode))
const repairableAssets = computed(() => assets.value.filter((item) => !['BORROWED', 'SCRAPPED', 'LOST'].includes(item.status)))
const createRules = {
  assetId: [{ required: true, message: '请选择资产', trigger: 'change' }],
  problemDescription: [{ required: true, message: '请输入问题描述', trigger: 'blur' }]
}
const updateRules = {
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const load = async () => {
  loading.value = true
  try {
    const [repairRows, assetRows, repairerRows] = await Promise.all([fetchRepairs(filters), fetchAssets(), canAssign.value ? fetchRepairers() : Promise.resolve([])])
    repairs.value = repairRows
    assets.value = assetRows
    repairers.value = repairerRows
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  Object.assign(createForm, { assetId: null, repairerId: null, sourceType: 'MANUAL', problemDescription: '', repairCost: 0 })
  createDialog.value = true
}

const submitCreate = async () => {
  await createRef.value.validate()
  saving.value = true
  try {
    await createRepair(createForm)
    ElMessage.success('工单已创建')
    createDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openUpdate = (row) => {
  selected.value = row
  Object.assign(updateForm, {
    repairerId: row.repairerId,
    status: row.status,
    repairResult: row.repairResult || '',
    repairCost: row.repairCost || 0
  })
  updateDialog.value = true
}

const submitUpdate = async () => {
  await updateRef.value.validate()
  saving.value = true
  try {
    await updateRepair(selected.value.id, updateForm)
    ElMessage.success('工单已更新')
    updateDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
