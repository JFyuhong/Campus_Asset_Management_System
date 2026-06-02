<template>
  <section class="panel">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-alert title="报废审批通过后资产将不再参与借用流程，审批和驳回都会产生通知与生命周期记录。" type="warning" show-icon :closable="false" />
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">提交报废</el-button>
    </div>
    <el-table v-loading="loading" :data="scraps" border height="620">
      <el-table-column prop="assetCode" label="资产编号" min-width="150" />
      <el-table-column prop="assetName" label="资产名称" min-width="160" />
      <el-table-column prop="applicantName" label="申请人" width="120" />
      <el-table-column prop="reason" label="报废原因" min-width="260" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="tag(scrapStatuses, row.status).type">{{ tag(scrapStatuses, row.status).text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="resultComment" label="审批意见" min-width="180" show-overflow-tooltip />
      <el-table-column prop="approvedAt" label="审批时间" width="180" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <el-button :icon="Check" circle type="success" :disabled="row.status !== 'PENDING'" @click="openApproval(row, 'APPROVE')" />
            <el-button :icon="Close" circle type="danger" :disabled="row.status !== 'PENDING'" @click="openApproval(row, 'REJECT')" />
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createDialog" title="提交报废申请" width="560px">
      <el-form ref="createRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="资产" prop="assetId">
          <el-select v-model="createForm.assetId" filterable style="width: 100%">
            <el-option v-for="item in scrapableAssets" :key="item.id" :label="`${item.assetName}（${item.assetCode}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="报废原因" prop="reason">
          <el-input v-model="createForm.reason" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approvalDialog" :title="approvalForm.action === 'APPROVE' ? '报废通过' : '报废驳回'" width="520px">
      <el-form :model="approvalForm" label-width="86px">
        <el-form-item label="资产">
          <el-input :model-value="selected?.assetName" disabled />
        </el-form-item>
        <el-form-item label="意见">
          <el-input v-model="approvalForm.comment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitApproval">确定</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Close, Plus } from '@element-plus/icons-vue'
import { approveScrap, createScrap, fetchAssets, fetchScraps } from '../api/modules'
import { scrapStatuses, tag } from '../utils/dictionaries'

const loading = ref(false)
const saving = ref(false)
const scraps = ref([])
const assets = ref([])
const createDialog = ref(false)
const approvalDialog = ref(false)
const createRef = ref()
const selected = ref(null)
const createForm = reactive({ assetId: null, reason: '' })
const approvalForm = reactive({ action: 'APPROVE', comment: '' })
const createRules = {
  assetId: [{ required: true, message: '请选择资产', trigger: 'change' }],
  reason: [{ required: true, message: '请输入报废原因', trigger: 'blur' }]
}

const scrapableAssets = computed(() => assets.value.filter((item) => !['BORROWED', 'PENDING', 'SCRAPPED'].includes(item.status)))

const load = async () => {
  loading.value = true
  try {
    const [scrapRows, assetRows] = await Promise.all([fetchScraps(), fetchAssets()])
    scraps.value = scrapRows
    assets.value = assetRows
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  Object.assign(createForm, { assetId: null, reason: '' })
  createDialog.value = true
}

const submitCreate = async () => {
  await createRef.value.validate()
  saving.value = true
  try {
    await createScrap(createForm)
    ElMessage.success('报废申请已提交')
    createDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openApproval = (row, action) => {
  selected.value = row
  Object.assign(approvalForm, { action, comment: action === 'APPROVE' ? '同意报废' : '' })
  approvalDialog.value = true
}

const submitApproval = async () => {
  saving.value = true
  try {
    await approveScrap(selected.value.id, approvalForm)
    ElMessage.success('审批完成')
    approvalDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
