import http from 'k6/http'
import { check, fail } from 'k6'
import { Counter } from 'k6/metrics'

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081'
const MEMBER_COUNT = Number(__ENV.MEMBERS || 100)
const CAPACITY = Number(__ENV.CAPACITY || 5)
const PASSWORD = 'Load@123456'

const bookingStatus = new Counter('booking_result')

export const options = {
  scenarios: {
    booking_burst: {
      executor: 'per-vu-iterations',
      vus: MEMBER_COUNT,
      iterations: 1,
      maxDuration: '2m',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
}

function jsonHeaders(token) {
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}

function login(username, password) {
  const response = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ username, password }),
    { headers: { 'Content-Type': 'application/json' } },
  )
  if (response.status !== 200) {
    fail(`login failed for ${username}: ${response.status} ${response.body}`)
  }
  return response.json('data.accessToken')
}

export function setup() {
  const adminToken = login('admin', __ENV.DEMO_PASSWORD || 'Gym@123456')
  const suffix = Date.now()
  const usernames = []

  for (let i = 0; i < MEMBER_COUNT; i += 1) {
    const username = `load_${suffix}_${i}`
    const response = http.post(
      `${BASE_URL}/api/admin/users`,
      JSON.stringify({
        username,
        password: PASSWORD,
        displayName: `压测会员${i}`,
        roleCodes: ['MEMBER'],
      }),
      { headers: jsonHeaders(adminToken) },
    )
    if (response.status !== 200) {
      fail(`create load user failed: ${response.status} ${response.body}`)
    }
    usernames.push(username)
  }

  const courseResponse = http.post(
    `${BASE_URL}/api/admin/courses`,
    JSON.stringify({
      name: `并发压测课程-${suffix}`,
      category: '压测',
      description: '由 k6 自动创建',
      difficulty: '入门',
      durationMinutes: 60,
      defaultCapacity: CAPACITY,
      status: 'ACTIVE',
    }),
    { headers: jsonHeaders(adminToken) },
  )
  if (courseResponse.status !== 200) {
    fail(`create course failed: ${courseResponse.status} ${courseResponse.body}`)
  }
  const courseId = courseResponse.json('data.id')

  const coachResponse = http.get(`${BASE_URL}/api/admin/coaches`, {
    headers: jsonHeaders(adminToken),
  })
  const coaches = coachResponse.json('data')
  if (!coaches || coaches.length === 0) {
    fail('no coach found; enable demo data or create a COACH account first')
  }

  const starts = new Date(Date.now() + 2 * 24 * 60 * 60 * 1000)
  const ends = new Date(starts.getTime() + 60 * 60 * 1000)
  const bookingDeadline = new Date(starts.getTime() - 60 * 60 * 1000)
  const cancelDeadline = new Date(starts.getTime() - 2 * 60 * 60 * 1000)
  const toLocal = (date) => date.toISOString().slice(0, 19)
  const scheduleResponse = http.post(
    `${BASE_URL}/api/admin/schedules`,
    JSON.stringify({
      courseId,
      coachId: coaches[0].id,
      room: '压测教室',
      startsAt: toLocal(starts),
      endsAt: toLocal(ends),
      bookingDeadline: toLocal(bookingDeadline),
      cancelDeadline: toLocal(cancelDeadline),
      capacity: CAPACITY,
      status: 'OPEN',
    }),
    { headers: jsonHeaders(adminToken) },
  )
  if (scheduleResponse.status !== 200) {
    fail(`create schedule failed: ${scheduleResponse.status} ${scheduleResponse.body}`)
  }
  const scheduleId = scheduleResponse.json('data.id')

  const tokens = usernames.map((username) => login(username, PASSWORD))
  return { tokens, scheduleId, adminToken, capacity: CAPACITY }
}

export default function (data) {
  const token = data.tokens[__VU - 1]
  const response = http.post(
    `${BASE_URL}/api/schedules/${data.scheduleId}/book`,
    null,
    { headers: { Authorization: `Bearer ${token}` } },
  )
  const ok = check(response, {
    'booking returned 200 and code 0': (res) => res.status === 200 && res.json('code') === 0,
  })
  if (ok) {
    const status = response.json('data.status')
    bookingStatus.add(1, { status })
  }
}

export function teardown(data) {
  const response = http.get(
    `${BASE_URL}/api/admin/schedules/${data.scheduleId}/bookings`,
    { headers: jsonHeaders(data.adminToken) },
  )
  const list = response.json('data') || []
  const confirmed = list.filter((item) => item.status === 'CONFIRMED').length
  const waitlisted = list.filter((item) => item.status === 'WAITLISTED').length
  console.log(`RESULT schedule=${data.scheduleId} confirmed=${confirmed} waitlisted=${waitlisted} capacity=${data.capacity}`)
  if (confirmed !== data.capacity || waitlisted !== MEMBER_COUNT - data.capacity) {
    fail(`invariant failed: confirmed=${confirmed}, waitlisted=${waitlisted}`)
  }
}
