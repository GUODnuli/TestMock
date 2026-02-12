# Mock场景扩展实现计划

## Context

当前 Java-P-System 是 TestAgent 的 Mock 项目，已实现单交易码 + 单表 + 单分支的测试场景。需要扩展两个新场景：
1. 含外呼流程的场景（外呼在流程中间，有成功/失败两种结果）
2. 单交易码进入，根据 DB 数据状态走不同分支的场景

---

## 场景一：贷款放款 (LN_LOAN_DISBURSE) — 中间外呼场景

### 业务含义
贷款审批通过后，执行放款操作：读取贷款记录 → 校验 → 计算手续费 → **外呼核心银行系统划转资金** → 根据外呼结果更新DB。

### 流程与分支

```
POST /api/loan/disburse  (loanId, targetAccount)
  │
  ├─ [DB读] loanMapper.selectById
  │    └─ 贷款不存在 → 返回错误
  │
  ├─ [校验] 状态必须为 APPROVED 或 AUTO_APPROVED
  │    └─ 状态不对 → 返回错误
  │
  ├─ [校验] 检查是否已放款（查 DISBURSEMENT_RECORD）
  │    └─ 已有成功记录 → 返回错误"不可重复放款"
  │
  ├─ [计算] 手续费
  │    ├─ amount > 100万 → 费率0.5%
  │    └─ amount ≤ 100万 → 费率0.2%
  │
  ├─ **[外呼] coreBankingService.transferFunds()** ← 流程中间
  │    ├─ 成功 → status=DISBURSED, 写入成功记录
  │    └─ 失败 → status=DISBURSE_FAILED, 写入失败记录
  │
  └─ [DB写] 更新 LOAN_APPLICATION + 插入 DISBURSEMENT_RECORD
```

外呼成功/失败的判定逻辑：金额 > 500万 → 失败，≤ 500万 → 成功。TestAgent 可通过控制 DB 中贷款金额来决定外呼结果。

### 涉及表
- **LOAN_APPLICATION**（已有，读+改）
- **DISBURSEMENT_RECORD**（新增，写）

---

## 场景二：还款处理 (LN_REPAY_PROCESS) — DB状态驱动多分支

### 业务含义
同一交易码入口，根据 DB 中贷款状态和还款计划状态，走完全不同的处理分支。

### 流程与分支

```
POST /api/loan/repay  (loanId, prepayment=false)
  │
  ├─ [DB读] loanMapper.selectById + repaymentMapper.selectCurrentPendingPeriod
  │
  ├─ 分支E: 贷款不存在 或 状态≠DISBURSED → 错误
  │
  ├─ 分支D: 无PENDING的还款计划（全部已还完）→ "无需重复还款"
  │
  ├─ 分支C: prepayment=true → 提前还款
  │    ├─ 子分支: 剩余期数 > 12 → 收1%违约金
  │    └─ 子分支: 剩余期数 ≤ 12 → 免违约金
  │
  ├─ 分支B: 当期dueDate < 今天 → 逾期还款（加罚息）
  │
  └─ 分支A: 当期dueDate ≥ 今天 → 正常还款
       └─ 子分支: 还完最后一期 → 贷款状态改为COMPLETED
```

### 分支覆盖所需的DB数据状态

| 分支 | LOAN_APPLICATION.STATUS | REPAYMENT_SCHEDULE 状态 | 其他条件 |
|------|------------------------|------------------------|---------|
| E | 非DISBURSED（如PENDING_REVIEW）| - | - |
| D | DISBURSED | 全部PAID | 无PENDING记录 |
| C(有违约金) | DISBURSED | 多条PENDING（>12条）| prepayment=true |
| C(免违约金) | DISBURSED | 少量PENDING（≤12条）| prepayment=true |
| B | DISBURSED | PENDING + dueDate为过去日期 | - |
| A | DISBURSED | PENDING + dueDate为未来日期 | - |

### 涉及表
- **LOAN_APPLICATION**（已有，读+改）
- **REPAYMENT_SCHEDULE**（新增，读+改）

---

## 新增文件清单（11个文件）

| 文件路径 | 用途 |
|---------|------|
| `external/CoreBankingService.java` | 核心银行外呼服务（模拟资金划转） |
| `entity/DisbursementRecord.java` | 放款记录实体 |
| `entity/RepaymentSchedule.java` | 还款计划实体 |
| `mapper/DisbursementMapper.java` | 放款记录DAO |
| `mapper/RepaymentMapper.java` | 还款计划DAO |
| `dto/DisburseRequest.java` | 放款请求DTO |
| `dto/DisburseResponse.java` | 放款响应DTO |
| `dto/RepayRequest.java` | 还款请求DTO |
| `dto/RepayResponse.java` | 还款响应DTO |
| `service/DisbursementService.java` | 放款业务逻辑 |
| `service/RepaymentService.java` | 还款业务逻辑 |

所有路径前缀：`src/main/java/com/bank/loan/`

## 修改文件清单（3个文件）

| 文件路径 | 修改内容 |
|---------|---------|
| `controller/LoanController.java` | 新增 `/disburse` 和 `/repay` 两个端点，注入两个新Service |
| `service/LoanService.java` | `isValidStatusTransition` 增加 DISBURSED/DISBURSE_FAILED/COMPLETED 状态流转 |
| `resources/schema.sql` | 新增 DISBURSEMENT_RECORD 和 REPAYMENT_SCHEDULE 表 + 测试数据 |

## 无需修改
- `pom.xml` — 无新依赖
- `application.yml` — 可选添加 core-banking 配置，非必须

---

## 实施顺序

1. **schema.sql** — 新增两张表 + 测试种子数据
2. **Entity** — DisbursementRecord, RepaymentSchedule
3. **Mapper** — DisbursementMapper, RepaymentMapper
4. **DTO** — DisburseRequest/Response, RepayRequest/Response
5. **External** — CoreBankingService
6. **Service** — DisbursementService, RepaymentService
7. **Controller** — LoanController 添加两个新端点
8. **LoanService** — 更新状态机

## 验证方式

项目使用 Maven 构建，执行 `mvn compile` 验证编译通过。
