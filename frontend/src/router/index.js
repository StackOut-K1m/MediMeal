import { createRouter, createWebHistory } from 'vue-router'

import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import ProfileView from '../views/ProfileView.vue'
import ProfileEditView from '../views/ProfileEditView.vue'
import ForgotPasswordView from '../views/ForgotPasswordView.vue'
import ResetPasswordView from '../views/ResetPasswordView.vue'
import MedicationTestView from '../views/MedicationTestView.vue'
import DietView from '../views/DietView.vue'
import CommunityView from '../views/CommunityView.vue'
import PostDetailView from '../views/PostDetailView.vue'
import PostEditView from '../views/PostEditView.vue'
import { currentUser } from '../composables/useAuth.js'

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView,
  },
  {
    path: '/login',
    name: 'login',
    component: LoginView,
  },
  {
    path: '/forgot-password',
    name: 'forgot-password',
    component: ForgotPasswordView,
  },
  {
    path: '/reset-password',
    name: 'reset-password',
    component: ResetPasswordView,
  },
  {
    path: '/profile',
    name: 'profile',
    component: ProfileView,
    beforeEnter: (_to, _from, next) => {
      currentUser.value ? next() : next('/login')
    },
  },
  {
    path: '/profile/edit',
    name: 'profile-edit',
    component: ProfileEditView,
    beforeEnter: (_to, _from, next) => {
      currentUser.value ? next() : next('/login')
    },
  },
  {
    path: '/medications',
    name: 'medications',
    component: MedicationTestView,
  },
  {
    path: '/diet',
    name: 'diet',
    component: DietView,
    beforeEnter: (_to, _from, next) => {
      currentUser.value ? next() : next('/login')
    },
  },
  {
    path: '/community',
    name: 'community',
    component: CommunityView,
  },
  {
    path: '/community/write',
    name: 'post-write',
    component: PostEditView,
    beforeEnter: (_to, _from, next) => {
      currentUser.value ? next() : next('/login')
    },
  },
  {
    path: '/community/:id',
    name: 'post-detail',
    component: PostDetailView,
  },
  {
    path: '/community/:id/edit',
    name: 'post-edit',
    component: PostEditView,
    beforeEnter: (_to, _from, next) => {
      currentUser.value ? next() : next('/login')
    },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
