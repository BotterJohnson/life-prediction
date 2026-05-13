import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

// 组件映射表：根据路由路径匹配组件
// key 是去掉 /app/ 前缀后的路径
const componentMap: Record<string, () => Promise<any>> = {
  'dashboard': () => import('@/views/app/DashboardPage.vue'),
  'personal-health': () => import('@/views/app/PersonalHealthPage.vue'),
  'prediction': () => import('@/views/app/PredictionPage.vue'),
  'ai-chat': () => import('@/views/app/AIChatPage.vue'),
  'country-data': () => import('@/views/app/CountryDataPage.vue'),
  'checkup-report': () => import('@/views/app/CheckupReportPage.vue'),
  'settings': () => import('@/views/app/SettingsPage.vue'),
  'system/user': () => import('@/views/app/system/UserManagePage.vue'),
  'system/role': () => import('@/views/app/system/RoleManagePage.vue'),
  'system/menu': () => import('@/views/app/system/MenuManagePage.vue'),
  'system/permission': () => import('@/views/app/system/PermissionManagePage.vue'),
  'system/predict-model': () => import('@/views/app/system/PredictModelManagePage.vue'),
  'system/log': () => import('@/views/app/system/OperationLogPage.vue'),
  'system/questionnaire': () => import('@/views/app/system/QuestionnaireManagePage.vue'),
}

const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/home/HomePage.vue'),
    meta: { title: '首页', requiresAuth: false }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginPage.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/RegisterPage.vue'),
    meta: { title: '注册', requiresAuth: false }
  },
  {
    path: '/app',
    name: 'AppLayout',
    component: () => import('@/layouts/AppLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'AppRoot',
        redirect: '/app/dashboard'
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/app/DashboardPage.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'personal-health',
        name: 'PersonalHealth',
        component: () => import('@/views/app/PersonalHealthPage.vue'),
        meta: { title: '个人健康数据' }
      },
      {
        path: 'prediction',
        name: 'Prediction',
        component: () => import('@/views/app/PredictionPage.vue'),
        meta: { title: '寿命预测' }
      },
      {
        path: 'ai-chat',
        name: 'AIChat',
        component: () => import('@/views/app/AIChatPage.vue'),
        meta: { title: 'AI健康助手' }
      },
      {
        path: 'country-data',
        name: 'CountryData',
        component: () => import('@/views/app/CountryDataPage.vue'),
        meta: { title: '国家数据' }
      },
      {
        path: 'checkup-report',
        name: 'CheckupReport',
        component: () => import('@/views/app/CheckupReportPage.vue'),
        meta: { title: '体检报告' }
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('@/views/app/SettingsPage.vue'),
        meta: { title: '设置' }
      },
      {
        path: 'system',
        name: 'SystemRoot',
        redirect: '/app/system/user'
      },
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/app/system/UserManagePage.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'system/role',
        name: 'SystemRole',
        component: () => import('@/views/app/system/RoleManagePage.vue'),
        meta: { title: '角色管理' }
      },
      {
        path: 'system/menu',
        name: 'SystemMenu',
        component: () => import('@/views/app/system/MenuManagePage.vue'),
        meta: { title: '菜单管理' }
      },
      {
        path: 'system/permission',
        name: 'SystemPermission',
        component: () => import('@/views/app/system/PermissionManagePage.vue'),
        meta: { title: '权限管理' }
      },
      {
        path: 'system/predict-model',
        name: 'SystemPredictModel',
        component: () => import('@/views/app/system/PredictModelManagePage.vue'),
        meta: { title: '预测模型管理' }
      },
      {
        path: 'system/log',
        name: 'SystemLog',
        component: () => import('@/views/app/system/OperationLogPage.vue'),
        meta: { title: '操作日志' }
      },
      {
        path: 'system/questionnaire',
        name: 'SystemQuestionnaire',
        component: () => import('@/views/app/system/QuestionnaireManagePage.vue'),
        meta: { title: '题目管理' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: staticRoutes,
  scrollBehavior() {
    return { top: 0 }
  }
})

let dynamicRoutesAdded = false

export function generateRoutes(menus: any[]): RouteRecordRaw[] {
  const routes: RouteRecordRaw[] = []

  const processMenu = (menu: any) => {
    const routePath = menu.path?.replace('/app/', '') || ''

    if (routePath && componentMap[routePath]) {
      routes.push({
        path: routePath,
        name: menu.menuCode || routePath.replace(/\//g, '-'),
        component: componentMap[routePath],
        meta: { title: menu.menuName, dynamic: true }
      })
    }

    if (menu.children?.length) {
      menu.children.forEach(processMenu)
    }
  }

  menus.forEach(processMenu)
  return routes
}

export function addDynamicRoutes(menus: any[]) {
  if (dynamicRoutesAdded) return

  const dynamicRoutes = generateRoutes(menus)
  const existingRoutes = router.getRoutes()
  const existingPaths = new Set(existingRoutes.map(r => r.path))

  dynamicRoutes.forEach(route => {
    const fullPath = `/app/${route.path}`
    if (!existingPaths.has(fullPath)) {
      try {
        router.addRoute('AppLayout', route)
        console.log('添加动态路由', fullPath)
      } catch (error) {
        console.error('添加路由失败:', fullPath, error)
      }
    }
  })

  dynamicRoutesAdded = true
}

export function resetRouter() {
  dynamicRoutesAdded = false
  router.getRoutes().forEach(route => {
    if (route.meta?.dynamic) {
      router.removeRoute(route.name as string)
    }
  })
}

router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore()

  document.title = `${to.meta.title || '寿命预测系统'} - Life Prediction`

  if (userStore.token && !userStore.userInfo) {
    await userStore.init()
  }

  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else if ((to.name === 'Login' || to.name === 'Register') && userStore.isLoggedIn) {
    next({ name: 'Dashboard' })
  } else {
    next()
  }
})

export default router
