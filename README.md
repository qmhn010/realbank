# RealBank — Spigot 1.12.2 银行插件

在 GUI 里模拟真实银行的存钱 / 取钱 / 借钱 / 还钱，经济数据直接落在 **EssentialsX** 的余额上（通过 Vault）。

- 存款按 **小时** 计息，利率小（默认 `0.05%/小时`）
- 借款按 **小时** 计息（默认 `0.1%/小时`），到期自动扣款
- 到期余额不够时 **允许扣成负数**（`papi %vault_eco_balance%` 会是负数）
- 界面全部是箱子 GUI，不需要输入命令也能玩

## 版本与依赖

| 项目 | 要求 |
| --- | --- |
| 服务端 | Spigot / Paper **1.12.2**（已在 Paper git-Paper-1620 实测） |
| Java | 8+ |
| EssentialsX | 必需（经济提供者，建议 2.15.x） |
| Vault | 必需 |
| PlaceholderAPI | 可选（提供 `%bank_*%` 变量） |

## 重要：让余额可以被扣成负数

Essentials 默认 `min-money: 0`，会把余额强行卡在 0 —— 这样「到期自动扣负」就只会扣到 0。
要实现真正的负数余额，请修改 **`plugins/Essentials/config.yml`**：

```yaml
min-money: -10000000000000
```

然后重启服务器。插件启动时会在控制台检查并提示，例如：

```
[RealBank] Essentials 允许负余额（min-money=-10000000000000）。
```

如果仍是 0，会打印警告提醒你去改。

## 安装

1. 把 `RealBank-1.0.0.jar` 放进 `plugins/`；
2. 确保 `EssentialsX`、`Vault` 已装好；
3. 重启服务器，会生成 `plugins/RealBank/config.yml`；
4. 打开游戏，输入 `/bank`。

## 玩法

| 操作 | 说明 |
| --- | --- |
| 存款 | 把你的钱包余额转入银行，按小时复利计息（单利，`存款 × 小时利率 × 小时数`） |
| 取款 | 从银行取回钱包，随时可取 |
| 借款 | 选择金额与期限（1 天 / 3 天 / 7 天），利息借款时一次性算清 |
| 还款 | 随时提前还清（本金 + 剩余利息） |
| 我的贷款 | 查看每笔贷款的状态、到期时间、剩余 |
| 交易记录 | 最近 120 条存款 / 取款 / 借款 / 还款 / 利息流水 |

**到期自动扣款**：贷款到期时，结算任务（每分钟检查一次）会自动从你的 Essentials 余额里扣走「本金 + 利息」。
余额不足也照扣 → 余额变成负数（需要上面的 `min-money` 设置）。扣款成功后贷款自动结清。

可借额度 = `loan.base-limit + 存款 × loan.per-deposit`，上限 `loan.max-amount`；
同时最多 `loan.max-active` 笔未还清贷款。

## 命令

| 命令 | 说明 | 权限 |
| --- | --- | --- |
| `/bank` | 打开银行 GUI | `realbank.use` |
| `/bank deposit <金额>` | 存款（支持 `all`） | `realbank.use` |
| `/bank withdraw <金额>` | 取款（支持 `all`） | `realbank.use` |
| `/bank loan <金额> [小时]` | 借款 | `realbank.use` |
| `/bank repay [贷款ID]` | 还清 | `realbank.use` |
| `/bank loans` | 我的贷款 | `realbank.use` |
| `/bank history` | 交易记录 | `realbank.use` |
| `/bank info` | 账户信息 | `realbank.use` |
| `/bank rules` | 规则 | `realbank.use` |
| `/bank help` | 帮助 | `realbank.use` |
| `/bank reload` | 重载配置 | `realbank.admin` |
| `/bank admin give\|take <玩家> <金额>` | 调整某人的银行存款 | `realbank.admin` |
| `/bank admin testcharge <玩家> <金额>` | 测试「强制扣款 / 扣成负数」是否生效（控制台也可执行） | `realbank.admin` |

金额支持：`1000`、`1k`、`2.5w`、`1m`、`all`、`max`、`全部`。

## 配置（`plugins/RealBank/config.yml`）

```yaml
currency-symbol: '＄'

deposit:
  hourly-rate: 0.0005      # 存款小时利率 = 0.05%/小时（很小）
  max-balance: 10000000    # 单账户存款上限

loan:
  hourly-rate: 0.001       # 借款小时利率 = 0.1%/小时
  min-amount: 500
  max-amount: 500000
  terms-hours: [24, 72, 168]   # 1 天 / 3 天 / 7 天
  base-limit: 2000         # 基础额度
  per-deposit: 0.5         # 每 1 元存款增加的额度
  max-active: 2            # 同时最多几笔未还贷款

economy:
  allow-negative-deposit: true   # 允许透支存款（把余额扣成负）

settle:
  check-seconds: 60        # 结算检查间隔
  max-catchup-hours: 72    # 离线最多补算多少小时的利息

gui:
  refresh-seconds: 5

limits:
  tx-history: 120
```

## 数据文件（`plugins/RealBank/`）

- `accounts.yml`：玩家银行账户（存款、上次结息小时、统计、流水）
- `loans.yml`：贷款记录

删除这两个文件不会影响 Essentials 余额，只会清空银行数据。

## 实测记录（Paper 1.12.2）

- 插件加载、读取账户、连接 Vault 经济：正常
- `Essentials min-money: -10000000000000` 后，`/bank admin testcharge` 超额扣款：
  `99,997,003,179.50 → -2,900,002,996,820.50`（余额文件同步为负数）
- 手工写入一笔已到期贷款后，结算任务 60 秒内触发：
  `[RealBank] 贷款 TEST0001 到期，自动扣款 1,024.00（TSJZ001）`，余额精确减少 1,024，贷款标记为已结清

## 兼容性说明

代码只用 1.8 / 1.12 都存在的 Bukkit API（材质名有回退，如 `CLOCK→WATCH`），理论上也能在 1.8.8 跑，但 1.8.8 环境未实测。
`PlaceholderAPI` 若加载失败（例如缺 LuckPerms 依赖），插件会自动跳过变量注册，不影响银行功能。

## 占位符

安装并启用 PlaceholderAPI 后可用：

| 变量 | 说明 |
| --- | --- |
| `%bank_deposit%` | 银行存款 |
| `%bank_wallet%` | 钱包余额（Essentials） |
| `%bank_limit%` | 可借上限 |
| `%bank_available%` | 当前还能借多少 |
| `%bank_debt%` | 未还贷款总额 |
| `%bank_loans%` | 未还贷款笔数 |
| `%bank_rate%` | 存款小时利率 |
| `%bank_next_due%` | 最近一笔到期时间 |
| `%bank_next_due_amount%` | 最近一笔应还金额 |
| `%bank_next_due_left%` | 最近一笔剩余时间 |
