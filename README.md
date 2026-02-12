# TestMock - 贷款系统测试项目

基于 UCC + BS + DAO 三层架构的 Java 贷款系统，用于测试代码分析和分支测试功能。

## 技术栈

- **Java 8**
- **Spring Boot 2.7.x**
- **MyBatis**
- **MySQL 8.0**
- **Maven**

## 架构设计

```
┌─────────────────────────────────────────────────────────┐
│                        UCC层                             │
│                   (User Controller Component)            │
│  LoanController.java                                     │
│  - @TransCode("LN_LOAN_APPLY") 贷款申请                  │
│  - @TransCode("LN_LOAN_QUERY") 贷款查询                  │
│  - @TransCode("LN_LOAN_UPDATE") 状态更新                 │
│  - @TransCode("LN_LOAN_APPROVE") 贷款审批                │
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│                        BS层                              │
│                   (Business Service)                     │
│  LoanService.java                                        │
│  - submitApplication() 提交申请                          │
│    ├── 信用评分查询                                      │
│    ├── 风险等级判断（分支1）                             │
│    ├── 利率计算（分支2：优惠券判断）                     │
│    ├── 金额阈值判断（分支3：>100万？）                   │
│    ├── 贷款类型判断（分支4：抵押/企业/个人）             │
│    └── 状态流转校验（分支5）                             │
│  - queryLoanDetail() 查询详情                            │
│  - updateLoanStatus() 更新状态                           │
│  - approveLoan() 审批贷款                                │
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│                        DAO层                             │
│                   (Data Access Object)                   │
│  LoanMapper.java (MyBatis)                               │
│  - selectById()                                          │
│  - insert()                                              │
│  - update()                                              │
│  - selectByCustomerId()                                  │
└─────────────────────────────────────────────────────────┘
```

## 核心分支逻辑

### 1. 信用评分判断（LoanService.java）
```java
if (creditScore >= 750) {
    riskLevel = "LOW";
} else if (creditScore >= 600) {
    riskLevel = "MEDIUM";
} else {
    riskLevel = "HIGH";  // 会被拒绝
}
```

### 2. 金额阈值判断（核心分支）
```java
if (request.getAmount().compareTo(RISK_AMOUNT_THRESHOLD) > 0) {
    // 金额超过100万，需要风控审核
    needReview = true;
    status = "PENDING_REVIEW";
} else {
    // 自动审批
    status = "AUTO_APPROVED";
}
```

### 3. 优惠券利率计算（含兜底机制）
```java
if (useCoupon) {
    rate = rate.multiply(new BigDecimal("0.2"));  // 2折
}
// 利率兜底
if (rate.compareTo(FLOOR_INTEREST_RATE) < 0) {
    rate = FLOOR_INTEREST_RATE;  // 最低2.0%
}
```

### 4. 贷款类型判断
```java
switch (loanType) {
    case "MORTGAGE":
        // 验证抵押物价值
        // 抵押率 <= 70%
        break;
    case "ENTERPRISE":
        // 验证注册资本
        // 注册资本 >= 100万
        break;
    case "PERSONAL":
        // 个人贷款逻辑
        break;
}
```

## API接口

| 交易代码 | 接口 | 方法 | 描述 |
|---------|------|------|------|
| LN_LOAN_APPLY | /api/loan/apply | POST | 贷款申请 |
| LN_LOAN_QUERY | /api/loan/query/{loanId} | GET | 贷款查询 |
| LN_LOAN_UPDATE | /api/loan/update/{loanId} | POST | 状态更新 |
| LN_LOAN_LIST | /api/loan/list | GET | 列表查询 |
| LN_LOAN_APPROVE | /api/loan/approve/{loanId} | POST | 贷款审批 |

## 快速开始

### 环境要求

- **JDK 8+**
- **Maven 3.6+**
- **MySQL 8.0** (或兼容的数据库)

---

### Windows 部署流程

#### 1. 环境准备

```powershell
# 检查 Java 版本
java -version

# 检查 Maven 版本
mvn -v

# 检查 MySQL 版本
mysql --version
```

#### 2. 数据库初始化

```powershell
# 方式1：使用 PowerShell
Get-Content src/main/resources/schema.sql | mysql -u root -p

# 方式2：使用 CMD
mysql -u root -p < src/main/resources/schema.sql

# 方式3：登录 MySQL 后执行
mysql -u root -p
source src/main/resources/schema.sql
```

#### 3. 编译运行

```powershell
# 进入项目目录
cd TestMock

# 清理并编译
mvn clean package

# 运行项目
mvn spring-boot:run
```

#### 4. 验证启动

打开浏览器访问：`http://localhost:8080`

---

### Linux 部署流程

#### 1. 环境准备

```bash
# 检查 Java 版本
java -version

# 检查 Maven 版本
mvn -v

# 检查 MySQL 版本
mysql --version
```

#### 2. 复制项目到目标位置 (可选)

```bash
# 如果从 Windows WSL 复制到 Linux 子系统
mkdir -p ~/projects
cp -r /mnt/c/Users/62411/Project/LLMProjects/TestMock ~/projects/MockProject
cd ~/projects/MockProject
```

#### 3. 数据库初始化

```bash
# 方式1：直接导入
mysql -u root -p < src/main/resources/schema.sql

# 方式2：登录 MySQL 后执行
mysql -u root -p -e "source src/main/resources/schema.sql"
```

#### 4. 编译运行

```bash
# 进入项目目录
cd TestMock  # 或 ~/projects/MockProject

# 清理并编译
mvn clean package

# 运行项目（前台运行）
mvn spring-boot:run

# 或使用打包后的 JAR 运行
java -jar target/loan-system-1.0.0-SNAPSHOT.jar
```

#### 5. 后台运行 (Linux)

```bash
# 方式1：使用 nohup
nohup java -jar target/loan-system-1.0.0-SNAPSHOT.jar > app.log 2>&1 &

# 方式2：使用 screen
screen -S loan-app
java -jar target/loan-system-1.0.0-SNAPSHOT.jar
# Ctrl+A, D 退出 screen

# 查看日志
tail -f app.log
```

#### 6. 停止服务

```bash
# 查找进程并停止
ps aux | grep loan-system
kill <PID>
```

---

### Docker 部署 (可选)

```bash
# 构建镜像
docker build -t loan-system:1.0.0 .

# 运行容器
docker run -d -p 8080:8080 --name loan-system loan-system:1.0.0
```

---

## 测试接口

```bash
# 贷款申请（小额自动审批）
curl -X POST http://localhost:8080/api/loan/apply \
  -H "Content-Type: application/json" \
  -d '{
    "loanId": "TEST001",
    "customerId": "CUST001",
    "amount": 500000,
    "loanType": "PERSONAL",
    "term": 24,
    "repaymentMethod": "EQUAL_PRINCIPAL_INTEREST",
    "applicantName": "测试用户",
    "idNo": "110101199001011234",
    "mobile": "13800138000"
  }'

# 贷款申请（大额需审核）
curl -X POST http://localhost:8080/api/loan/apply \
  -H "Content-Type: application/json" \
  -d '{
    "loanId": "TEST002",
    "customerId": "CUST001",
    "amount": 1500000,
    "loanType": "MORTGAGE",
    "term": 360,
    "repaymentMethod": "EQUAL_PRINCIPAL_INTEREST",
    "applicantName": "测试用户",
    "idNo": "110101199001011234",
    "mobile": "13800138000"
  }'
```

## 分支测试场景

### 场景1：小额自动审批
- 金额：50万元
- 预期状态：AUTO_APPROVED
- 触发分支：`amount <= 1000000`

### 场景2：大额风控审核
- 金额：150万元
- 预期状态：PENDING_REVIEW
- 触发分支：`amount > 1000000`

### 场景3：优惠券利率兜底
- 使用优惠券 + 低风险
- 计算利率：`8.64 * 0.2 = 1.728`
- 触发兜底：`rate = max(1.728, 2.0) = 2.0`

### 场景4：高风险拒绝
- 信用评分：400分
- 预期结果：REJECTED
- 触发分支：`creditScore < 550`

## 项目结构

```
TestMock/
├── src/main/java/com/bank/loan/
│   ├── annotation/
│   │   └── TransCode.java          # 交易代码注解
│   ├── config/
│   ├── controller/
│   │   └── LoanController.java     # UCC层
│   ├── dto/
│   │   ├── LoanRequest.java        # 请求DTO
│   │   └── LoanResponse.java       # 响应DTO
│   ├── entity/
│   │   └── LoanApplication.java    # 实体类
│   ├── external/
│   │   └── CreditService.java      # 外部服务
│   ├── mapper/
│   │   └── LoanMapper.java         # DAO层
│   └── service/
│       └── LoanService.java        # BS层
├── src/main/resources/
│   ├── application.yml             # 配置文件
│   ├── schema.sql                  # 数据库脚本
│   └── mapper/
├── pom.xml                         # Maven配置
└── README.md                       # 本文件
```

## 测试要点

1. **入口定位**：验证 `@TransCode` 注解是否正确识别
2. **调用链追踪**：UCC → BS → DAO 的完整链路
3. **分支覆盖**：
   - 金额阈值分支（>100万 / <=100万）
   - 信用评分分支（高/中/低）
   - 贷款类型分支（抵押/企业/个人）
   - 优惠券利率计算分支
4. **SQL生成**：测试数据覆盖不同分支场景
5. **响应验证**：验证不同分支的预期响应

## 注意事项

- 本项目仅用于测试代码分析功能，不包含生产级功能
- 外部服务调用使用 Mock 实现
- 数据库使用内存或本地 MySQL
- 交易代码格式：`LN_`（贷款）、`CR_`（征信）等前缀
