import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../store/auth'
import DashboardView from '../views/DashboardView.vue'
import LoginView from '../views/LoginView.vue'
import AssetsView from '../views/AssetsView.vue'
import CatalogView from '../views/CatalogView.vue'
import BorrowView from '../views/BorrowView.vue'
import RepairView from '../views/RepairView.vue'
import ScrapView from '../views/ScrapView.vue'
import UsersView from '../views/UsersView.vue'
import StatisticsView from '../views/StatisticsView.vue'
import NotificationsView from '../views/NotificationsView.vue'
import InventoryView from '../views/InventoryView.vue'

const routes = [
  { path: '/login', component: LoginView, meta: { public: true } },
  { path: '/', component: DashboardView },
  { path: '/assets', component: AssetsView },
  { path: '/catalogs', component: CatalogView, meta: { roles: ['ADMIN', 'ASSET_MANAGER'] } },
  { path: '/borrows', component: BorrowView },
  { path: '/repairs', component: RepairView, meta: { roles: ['ADMIN', 'ASSET_MANAGER', 'REPAIRER'] } },
  { path: '/scraps', component: ScrapView, meta: { roles: ['ADMIN', 'ASSET_MANAGER'] } },
  { path: '/inventory', component: InventoryView, meta: { roles: ['ADMIN', 'ASSET_MANAGER'] } },
  { path: '/users', component: UsersView, meta: { roles: ['ADMIN'] } },
  { path: '/statistics', component: StatisticsView, meta: { roles: ['ADMIN', 'ASSET_MANAGER'] } },
  { path: '/notifications', component: NotificationsView }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.token) {
    return '/login'
  }
  if (to.path === '/login' && auth.token) {
    return '/'
  }
  if (to.meta.roles?.length && !to.meta.roles.includes(auth.user?.roleCode)) {
    return '/'
  }
  return true
})

export default router
