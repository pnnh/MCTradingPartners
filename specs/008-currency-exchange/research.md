# Research: 008 货币兑换页

**Date**: 2026-12-06

## D1 — 可用余额来源

- **Decision**: 与 006 交易相同，使用 `MoneyAPI.getApi()` 的玩家钱包 handler 与物品栏 handler 合并后的铜价值。银行账户不参与。新增 `LcMoney.availableCopper(ServerPlayer)`：对合并 handler 做只读查询（优先 `getStoredMoney` / 等价 API；若无直接总额则对已知阶梯面值模拟 extract 求和，实现时以 LC 1.21 API 为准）。
- **Rationale**: FR-002；与买卖付款一致，避免双轨余额。
- **Alternatives considered**: 只扫背包硬币物品。会漏掉装备钱包（含 Curios）。读银行。规格禁止。

## D2 — 等额兑换执行顺序

- **Decision**: 服务端：生存校验 → 计算 `available` → 解析目标组合（默认 `PaymentPacker.packExact(available)`，或客户端提交的面值→数量映射）→ 目标铜价值必须等于 `available` 且 `available > 0` → `LcMoney.extract(player, available)` → 成功则按目标逐档 `insertOrDrop`（或一次打包发放）→ 任一步失败则尽量补回已扣铜并返回失败。成功后抽查可用价值应仍等于兑换前。
- **Rationale**: FR-003/004/005/008；复用已有扣款与掉落路径。
- **Alternatives considered**: 先发后扣。短时双倍货币，崩溃窗口更大。逐枚硬币替换。与 LC handler 抽象冲突且难回滚。

## D3 — 目标组合表示

- **Decision**: 网络 payload 使用「硬币物品 id → 非负数量」映射；服务端用 `DenominationLadder.LC_ITEMS` 校验 id 与价值。空映射表示「服务端高面值优先」。未知 id 或负数 → 拒绝。
- **Rationale**: UI 可做默认一键兑换，也可做指定张数；契约简单。
- **Alternatives considered**: 只允许默认打包。规格要求可指定组合。自由字符串表达式。解析成本高且易错。

## D4 — UI 与入口

- **Decision**: `/mctp exchange` 打开兑换屏；`ShopTradeScreen` 增加「兑换」按钮，发同一打开 payload。非生存拒绝命令与打开。兑换屏不展示商店数据、不做买卖。
- **Rationale**: FR-001/006/007。
- **Alternatives considered**: 仅命令入口。规格要求交易界面也可进。挂在 LC 自带兑换。会引入额外依赖与不一致门槛。

## D5 — 本 feature 不做什么

- **Decision**: 不写 `.tshop`；不存取银行；无手续费；无自定义汇率；不改 006/007 商店规则；不新增 Curios 硬依赖。
- **Rationale**: 拆分表 008 边界与 Assumptions。
