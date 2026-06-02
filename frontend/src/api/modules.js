import request from './request'

export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const logout = () => request.post('/auth/logout')
export const me = () => request.get('/auth/me')

export const fetchDashboard = () => request.get('/statistics/dashboard')

export const fetchAssets = (params) => request.get('/assets', { params })
export const fetchAssetByQr = (qrCode) => request.get(`/assets/qr/${encodeURIComponent(qrCode)}`)
export const fetchAssetDetail = (id) => request.get(`/assets/${id}`)
export const createAsset = (data) => request.post('/assets', data)
export const updateAsset = (id, data) => request.put(`/assets/${id}`, data)
export const deleteAsset = (id) => request.delete(`/assets/${id}`)
export const markAssetLost = (id) => request.post(`/assets/${id}/lost`)
export const exportAssets = (params) => request.get('/assets/export', { params, responseType: 'blob' })
export const importAssets = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/assets/import', form, { headers: { 'Content-Type': 'multipart/form-data' } })
}

export const fetchCategories = () => request.get('/categories')
export const createCategory = (data) => request.post('/categories', data)
export const updateCategory = (id, data) => request.put(`/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/categories/${id}`)

export const fetchLocations = () => request.get('/locations')
export const createLocation = (data) => request.post('/locations', data)
export const updateLocation = (id, data) => request.put(`/locations/${id}`, data)
export const deleteLocation = (id) => request.delete(`/locations/${id}`)

export const fetchApplications = () => request.get('/borrow-applications')
export const applyBorrow = (data) => request.post('/borrow-applications', data)
export const approveBorrow = (id, data) => request.post(`/borrow-applications/${id}/approval`, data)
export const cancelBorrow = (id) => request.post(`/borrow-applications/${id}/cancel`)
export const fetchBorrowRecords = () => request.get('/borrow-records')
export const requestReturn = (id) => request.post(`/borrow-records/${id}/return-request`)
export const returnCheck = (id, data) => request.post(`/borrow-records/${id}/return-check`, data)

export const fetchRepairs = (params) => request.get('/repair-orders', { params })
export const createRepair = (data) => request.post('/repair-orders', data)
export const updateRepair = (id, data) => request.put(`/repair-orders/${id}`, data)

export const fetchScraps = () => request.get('/scrap-records')
export const createScrap = (data) => request.post('/scrap-records', data)
export const approveScrap = (id, data) => request.post(`/scrap-records/${id}/approval`, data)

export const fetchNotifications = (params) => request.get('/notifications', { params })
export const fetchUnreadCount = () => request.get('/notifications/unread-count')
export const markNotificationRead = (id) => request.post(`/notifications/${id}/read`)
export const markAllNotificationsRead = () => request.post('/notifications/read-all')

export const fetchInventoryTasks = () => request.get('/inventory/tasks')
export const createInventoryTask = (data) => request.post('/inventory/tasks', data)
export const fetchInventoryItems = (id) => request.get(`/inventory/tasks/${id}/items`)
export const updateInventoryItem = (id, data) => request.put(`/inventory/items/${id}`, data)
export const completeInventoryTask = (id) => request.post(`/inventory/tasks/${id}/complete`)

export const fetchUsers = () => request.get('/users')
export const fetchRoles = () => request.get('/users/roles')
export const fetchRepairers = () => request.get('/users/repairers')
export const updateUser = (id, data) => request.put(`/users/${id}`, data)
