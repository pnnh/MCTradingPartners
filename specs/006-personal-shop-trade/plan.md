# Implementation Plan: 个人商店购买与回收

**Branch**: `006-personal-shop-trade` | **Date**: 2026-12-06 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/006-personal-shop-trade/spec.md`

## Summary

生存玩家通过 `/mctp open` 买卖个人店。售卖库存必须是店主拖入的实物；回收按物品 id 收购并保留原堆叠；货款进入无玩法上限的收银台。结算按铜等额价值，经 Lightman's Currency 的玩家货币接口使用背包和已装备钱包。系统店购买、时间补货和货币兑换页不在本 feature。

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: NeoForge 21.1.251；既有 Lightman's Currency（硬依赖，版本范围不变）；不新增 Curios 硬依赖

**Storage**: 现有 `mcstorage/mctradingpartners/personal/<uuid>/<shopId>.tshop`；schema 2 增加收银台、实物堆、回收额度、已回收堆

**Testing**: JUnit 覆盖组币、价格约束、640 上限、旧文档可买数量为 0；生存流程按 quickstart 手工验证

**Target Platform**: NeoForge 1.21.1，客户端界面 + 服务端结算（单机与专用服）

**Project Type**: Minecraft mod（BOTH）

**Performance Goals**: 单店交易在一次交互内完成；只锁被交易的那家店

**Constraints**: 整笔失败；编辑保存不得覆盖账本；非生存模式拒绝全部 `/mctp` 命令；`/mctp open system` 拒绝

**Scale/Scope**: 个人店交易与店主存取。不含 007 系统店策略，不含 008 兑换页

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status |
|------|--------|
| I Spec before code | Pass — 行为来自 006 spec |
| II Toolchain pin | Pass — 不改 MC / NeoForge / LC 版本钉 |
| III Build green | Pass — `test` 与 `build`；交易路径需 `runClient` / `runServer` |
| IV Soft deps | Pass — Curios 只通过 LC 已有钱包集成，不新增强依赖 |
| V Prefer contracts | Pass — 见 Complexity Tracking。物品与货币变更写在契约里，由服务端执行 |

**Post-design**: 仍通过。研究项 D1–D7 已关闭，没有未决澄清。

## Project Structure

### Documentation (this feature)

```text
specs/006-personal-shop-trade/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── commands.md
│   ├── trade.md
│   └── tshop-ledger.md
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── pricing/DenominationLadder.java     # 去掉 VSS_GOLD；铜 = 1
├── pricing/PaymentPacker.java          # 展示组币仍高面值优先
├── shop/model/                         # 收银台、实物堆、额度、已回收
├── shop/codec/TshopCodec.java          # schema 2；v1 缺省账本
├── shop/ShopTradeService.java          # 购买、回收、存取；店级锁
├── shop/LcMoney.java                   # LC 玩家货币扣付封装
├── command/TradingPartnersCommands.java
├── network/                            # 打开购买、买卖、存取回执
└── client/screen/                      # 只读购买页；店主拖放与提取

src/test/java/.../pricing|shop/         # 组币、价格、额度、旧文档
```

**Structure Decision**: 沿用现有单模组源码树。交易只在服务端改文档和玩家；客户端不写 `mcstorage`。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 修改玩家物品栏和 LC 余额（原则 V） | 规格要求实物上架、等额付款和找零 | 只改商店数字会凭空造物，或无法使用钱包 |
