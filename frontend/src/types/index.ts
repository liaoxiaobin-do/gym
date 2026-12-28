export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
  traceId?: string
}

export interface UserInfo {
  id: number
  username: string
  displayName: string
  phone?: string
  roles: string[]
  permissions: string[]
}

export interface TokenResponse {
  accessToken: string
  expiresIn: number
  user: UserInfo
}

export interface UserView {
  id: number
  username: string
  displayName: string
  phone?: string
  status: number
  createdAt: string
  roles: string[]
  roleDetails: Array<{ id: number; code: string; name: string; description?: string }>
}

export interface RoleView {
  id: number
  code: string
  name: string
  description?: string
  permissionIds: number[]
  permissionCodes: string[]
}

export interface PermissionItem {
  id: number
  code: string
  name: string
  type: string
  description?: string
}

export interface Course {
  id: number
  name: string
  category?: string
  description?: string
  difficulty?: string
  durationMinutes: number
  defaultCapacity: number
  status: string
  createdAt?: string
  updatedAt?: string
}

export interface CoachOption {
  id: number
  userId: number
  username: string
  name: string
  specialty?: string
}

export interface ScheduleView {
  id: number
  courseId: number
  courseName: string
  category?: string
  difficulty?: string
  durationMinutes: number
  coachId: number
  coachUserId: number
  coachName: string
  room: string
  startsAt: string
  endsAt: string
  bookingDeadline: string
  cancelDeadline: string
  capacity: number
  bookedCount: number
  remainingSeats: number
  waitlistCount: number
  status: string
  createdAt?: string
  myBookingStatus?: string
  myQueueNo?: number
  cancellable?: boolean
}

export interface BookingView {
  id: number
  scheduleId: number
  memberId: number
  memberUsername?: string
  memberName?: string
  courseId: number
  courseName: string
  category?: string
  coachName: string
  room: string
  startsAt: string
  endsAt: string
  cancelDeadline: string
  status: string
  queueNo?: number
  createdAt: string
  cancelledAt?: string
  cancellable?: boolean
}

export interface BookingResult {
  bookingId: number
  scheduleId: number
  status: string
  queueNo?: number
  message: string
}

export interface CancelResult {
  bookingId: number
  scheduleId: number
  status: string
  promotedNext: boolean
  message: string
}

export interface AdminDashboard {
  memberCount: number
  courseCount: number
  scheduleCount: number
  confirmedBookingCount: number
  waitlistCount: number
}

export interface MemberDashboard {
  confirmedCount: number
  waitlistCount: number
  availableScheduleCount: number
  totalScheduleCount: number
}

export interface MemberProfile {
  userId: number
  username: string
  displayName: string
  phone?: string
  gender?: string
  birthday?: string
  heightCm?: number
  weightKg?: number
  membershipLevel: number
  membershipExpireAt?: string
  emergencyContact?: string
}

export interface AuditLog {
  id: number
  actorUserId?: number
  action: string
  resourceType: string
  resourceId?: string
  detail?: string
  ip?: string
  traceId?: string
  createdAt: string
}

export interface ConsistencyReport {
  scheduleId: number
  bookedCount: number
  confirmedRecords: number
  consistent: boolean
}
