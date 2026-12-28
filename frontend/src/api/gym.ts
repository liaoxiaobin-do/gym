import { api, guestClient } from './http'
import type {
  AdminDashboard,
  AuditLog,
  BookingResult,
  BookingView,
  CancelResult,
  CoachOption,
  ConsistencyReport,
  Course,
  MemberDashboard,
  MemberProfile,
  PermissionItem,
  RoleView,
  ScheduleView,
  TokenResponse,
  UserInfo,
  UserView,
} from '@/types'

export const authApi = {
  login: (payload: { username: string; password: string }) =>
    api.post<TokenResponse>('/api/auth/login', payload),
  me: () => api.get<UserInfo>('/api/auth/me'),
  logout: async () => {
    await guestClient.post('/api/auth/logout')
  },
}

export const rbacApi = {
  users: () => api.get<UserView[]>('/api/admin/users'),
  createUser: (payload: unknown) => api.post<UserView>('/api/admin/users', payload),
  updateUserRoles: (id: number, roleCodes: string[]) =>
    api.put<UserView>(`/api/admin/users/${id}/roles`, { roleCodes }),
  updateUserStatus: (id: number, status: number) =>
    api.put<UserView>(`/api/admin/users/${id}/status`, { status }),
  roles: () => api.get<RoleView[]>('/api/admin/roles'),
  permissions: () => api.get<PermissionItem[]>('/api/admin/permissions'),
  updateRolePermissions: (id: number, permissionIds: number[]) =>
    api.put<RoleView>(`/api/admin/roles/${id}/permissions`, { permissionIds }),
  coaches: () => api.get<CoachOption[]>('/api/admin/coaches'),
}

export const courseApi = {
  list: () => api.get<Course[]>('/api/courses'),
  create: (payload: unknown) => api.post<Course>('/api/admin/courses', payload),
  update: (id: number, payload: unknown) => api.put<Course>(`/api/admin/courses/${id}`, payload),
  remove: (id: number) => api.delete<void>(`/api/admin/courses/${id}`),
}

export const scheduleApi = {
  adminList: (params?: Record<string, unknown>) =>
    api.get<ScheduleView[]>('/api/admin/schedules', params),
  create: (payload: unknown) => api.post<ScheduleView>('/api/admin/schedules', payload),
  update: (id: number, payload: unknown) =>
    api.put<ScheduleView>(`/api/admin/schedules/${id}`, payload),
  adminRoster: (id: number, status?: string) =>
    api.get<BookingView[]>(`/api/admin/schedules/${id}/bookings`, status ? { status } : undefined),
  consistency: () => api.get<ConsistencyReport[]>('/api/admin/booking-consistency'),
  coachSchedules: () => api.get<ScheduleView[]>('/api/coach/schedules'),
  coachRoster: (id: number) => api.get<BookingView[]>(`/api/coach/schedules/${id}/bookings`),
}

export const bookingApi = {
  memberSchedules: (params?: Record<string, unknown>) =>
    api.get<ScheduleView[]>('/api/schedules', params),
  book: (id: number) => api.post<BookingResult>(`/api/schedules/${id}/book`),
  cancel: (id: number) => api.post<CancelResult>(`/api/schedules/${id}/cancel`),
  myBookings: () => api.get<BookingView[]>('/api/my/bookings'),
}

export const dashboardApi = {
  admin: () => api.get<AdminDashboard>('/api/dashboard/admin'),
  member: () => api.get<MemberDashboard>('/api/dashboard/member'),
}

export const memberApi = {
  profile: () => api.get<MemberProfile>('/api/member/profile'),
  updateProfile: (payload: unknown) => api.put<MemberProfile>('/api/member/profile', payload),
}

export const auditApi = {
  recent: (limit = 200) => api.get<AuditLog[]>('/api/admin/audit-logs', { limit }),
}
