# 高并发预约与候补一致性

## 1. 目标与不变量

在任何并发交错下，以下不变量都必须成立：

1. `0 <= course_schedule.booked_count <= course_schedule.capacity`。
2. `booked_count == COUNT(course_booking WHERE status='CONFIRMED')`。
3. 同一会员在同一排期最多一条记录。
4. 同一排期候补号递增且不重复。
5. 取消确认预约时，如果候补队列非空，最早候补在同一事务中变成 `CONFIRMED`。

## 2. 为什么选择数据库行锁

本项目是单数据库的事务型业务。把 `course_schedule` 行作为同场次写操作的串行点有以下优势：

- 多实例部署天然共享锁，不依赖单机 `synchronized`。
- 不引入 Redis 锁过期、续租、主从切换导致超卖的补偿问题。
- 锁粒度是“一场课程”，不同时间的课程互不阻塞。
- 业务事务很短，仅包含数条索引命中的 SQL。

如果未来真实压测证明单场热点导致数据库锁竞争成为瓶颈，再考虑 Redis Lua 预扣减；那会引入预占令牌、异步落库、失败释放、超时回收和对账，不能为了简历关键词提前引入。

## 3. 报名事务

`BookingService.book()` 使用 `READ_COMMITTED` 事务：

1. 校验当前用户存在 `member_profile`。
2. `SELECT * FROM course_schedule WHERE id=? FOR UPDATE` 锁定排期。
3. 校验 `status=OPEN`、未超过报名截止时间、课程未开始。
4. 查询该会员已有预约：
   - `CONFIRMED` 或 `WAITLISTED`：幂等返回当前结果。
   - `CANCELLED`：允许复用原记录。
5. 若 `booked_count < capacity`：
   - 执行带条件的 `UPDATE ... SET booked_count=booked_count+1 WHERE booked_count < capacity ...`。
   - 写入或恢复 `CONFIRMED`。
6. 若已满：
   - 校验候补队列上限。
   - `waitlist_seq = waitlist_seq + 1` 分配新候补号。
   - 写入或恢复 `WAITLISTED`。
7. 记录审计日志并提交。

唯一索引 `(schedule_id, member_id)` 是第二道防线。即使未来有人绕过 Service 直接写库，也不会产生重复记录。

## 4. 取消与自动递补

`BookingService.cancel()` 同样先锁排期行：

1. 锁定当前会员的预约记录。
2. `WAITLISTED` 直接变成 `CANCELLED`，不影响名额。
3. `CONFIRMED` 检查取消截止时间后变成 `CANCELLED`。
4. 查询 `status='WAITLISTED' ORDER BY queue_no ASC LIMIT 1 FOR UPDATE`。
5. 存在候补：把队首改成 `CONFIRMED`，`booked_count` 不变。
6. 不存在候补：`booked_count = booked_count - 1`。
7. 写递补或释放名额审计记录并提交。

## 5. 锁顺序

所有写路径统一遵循：

```text
course_schedule  ──►  course_booking
```

管理员更新排期容量时也只锁排期行，并将容量与当前 `booked_count` 比较，不能把容量缩小到低于已确认人数。统一锁顺序避免报名与取消之间产生死锁。

## 6. 验证

`BookingConcurrencyTest` 通过 Spring 代理、真实事务和 MyBatis SQL 进行验证：

- 120 个会员在 `CountDownLatch` 同一时刻释放请求，争抢 5 个名额。
- 断言确认数 = 5、候补数 = 115、候补号数量 115 且包含 1..115。
- 断言 `booked_count` 与有效预约数量一致。
- 取消确认预约，断言队首候补被提升且 `booked_count` 仍为容量。
- 同一会员 20 个并发请求，断言只生成一条记录。

H2 仅用于自动化测试的 MySQL 兼容模式；真实部署使用 MySQL 8.4 的 InnoDB 行锁与事务。

## 7. 一致性巡检

`GET /api/admin/booking-consistency` 会比对每个排期的 `booked_count` 与 `CONFIRMED` 记录数，返回不一致列表。管理端工作台也会显示“名额账实一致”状态。
