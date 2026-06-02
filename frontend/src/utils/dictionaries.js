export const assetStatuses = {
  AVAILABLE: { text: '可借用', type: 'success' },
  PENDING: { text: '审批中', type: 'warning' },
  BORROWED: { text: '借用中', type: 'primary' },
  REPAIRING: { text: '维修中', type: 'warning' },
  SCRAPPED: { text: '已报废', type: 'danger' },
  LOST: { text: '已丢失', type: 'danger' }
}

export const applicationStatuses = {
  PENDING: { text: '待审批', type: 'warning' },
  APPROVED: { text: '已通过', type: 'success' },
  REJECTED: { text: '已驳回', type: 'danger' },
  CANCELLED: { text: '已取消', type: 'info' }
}

export const returnStatuses = {
  BORROWING: { text: '借用中', type: 'primary' },
  RETURN_REQUESTED: { text: '待验收', type: 'warning' },
  RETURNED: { text: '已归还', type: 'success' },
  OVERDUE_RETURNED: { text: '逾期归还', type: 'danger' }
}

export const repairStatuses = {
  PENDING: { text: '待处理', type: 'warning' },
  PROCESSING: { text: '维修中', type: 'primary' },
  COMPLETED: { text: '已完成', type: 'success' },
  UNREPAIRABLE: { text: '无法维修', type: 'danger' }
}

export const scrapStatuses = {
  PENDING: { text: '待审批', type: 'warning' },
  APPROVED: { text: '已通过', type: 'success' },
  REJECTED: { text: '已驳回', type: 'danger' }
}

export const roleNames = {
  ADMIN: '系统管理员',
  ASSET_MANAGER: '资产管理员',
  USER: '普通用户',
  REPAIRER: '维修人员'
}

export const inventoryStatuses = {
  OPEN: { text: '进行中', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' }
}

export const inventoryCheckStatuses = {
  UNCHECKED: { text: '未盘点', type: 'info' },
  NORMAL: { text: '正常', type: 'success' },
  MISSING: { text: '缺失', type: 'danger' },
  DAMAGED: { text: '损坏', type: 'warning' },
  LOCATION_MISMATCH: { text: '位置不符', type: 'danger' }
}

export const eventTypes = {
  CREATE: '资产入库',
  MANUAL_STATUS_UPDATE: '手动更新',
  BORROW_APPLY: '提交借用',
  BORROW_APPROVE: '审批通过',
  BORROW_REJECT: '审批驳回',
  BORROW_CANCEL: '取消申请',
  RETURN_REQUEST: '申请归还',
  RETURN_GOOD: '归还完好',
  RETURN_DAMAGED: '归还损坏',
  REPAIR_CREATE: '创建维修',
  REPAIR_COMPLETED: '维修完成',
  REPAIR_UNREPAIRABLE: '无法维修',
  SCRAP_REQUEST: '报废申请',
  SCRAP_APPROVE: '报废通过',
  LOST: '登记丢失',
  INVENTORY_NORMAL: '盘点正常',
  INVENTORY_MISSING: '盘点缺失',
  INVENTORY_DAMAGED: '盘点损坏',
  INVENTORY_LOCATION_MISMATCH: '位置不符',
  CSV_IMPORT: '批量导入'
}

export const tag = (dictionary, value) => dictionary[value] || { text: value || '-', type: 'info' }
