# Implementation Plan: 系统商店供货与交易

**Branch**: `007-system-shop-trade` | **Date**: 2026-12-06 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/007-system-shop-trade/spec.md`

## Summary

在 006 个人店结算之上开放系统店。OP 为每条售卖选择无限、固定静态、游戏日补货或实物预上架；回收仅固定额度或游戏日补货。每店收银台有上限（默认且硬顶 512,000,000 铜）。补货在打开或交易时按主世界游戏日懒结算。已回收每种物品上限 25600。货币兑换页仍属 008。

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: NeoForge 21.1.251；沿用 006 的 `LcMoney`、`ShopTradeService` 模式与生存门槛；不新增 Curios 硬依赖

**Storage**: `mcstorage/mctradingpartners/system/<shopId>.tshop`；schema 2+ 增加供货策略、时间补货字段、`cashierCapCopper`；个人店文件语义保持 006

**Testing**: JUnit 覆盖策略枚举、懒结算补货公式、收银台上限拒绝、已回收 25600、实物切换守卫；系统店买卖按 quickstart 手工验证

**Target Platform**: NeoForge 1.21.1，客户端界面 + 服务端结算

**Project Type**: Minecraft mod（BOTH）

**Performance Goals**: 单店交易与懒结算在一次交互内完成；只锁被交易的那家系统店；不做全服定时扫描

**Constraints**: 整笔失败；超收银台上限拒绝售卖与超额存入；回收不可无限；改离实物前必须清空；`/mctp open system` 在本 feature 开放；个人店规则不得回退

**Scale/Scope**: 系统店交易与 OP 供货配置。不含 008 兑换页

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status |
|------|--------|
| I Spec before code | Pass — 行为来自 007 spec 与方案修订 5 系统段 |
| II Toolchain pin | Pass — 不改 MC / NeoForge / LC 版本钉 |
| III Build green | Pass — `test` 与 `build`；系统店路径需手工 `runClient` |
| IV Soft deps | Pass — Curios 仍只经 LC |
| V Prefer contracts | Pass — 见 Complexity Tracking。虚空出货与改玩家货币写在契约，由服务端执行 |

**Post-design**: 仍通过。研究项 D1–D6 已关闭。

## Project Structure

### Documentation (this feature)

```text
specs/007-system-shop-trade/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── commands.md
│   ├── trade.md
│   └── tshop-system.md
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── shop/model/                     # 供货策略、cashierCap、时间补货字段
├── shop/codec/TshopCodec.java      # 读写系统店策略字段
├── shop/SystemRestock.java         # 主世界游戏日懒结算
├── shop/ShopTradeService.java      # 扩展系统店买/卖/存取；上限校验
├── shop/ShopPriceRules.java        # 系统已回收 25600；个人仍 640
├── command/TradingPartnersCommands.java  # 开放 open system
├── network/                        # 系统店打开与交易复用/扩展 payload
└── client/screen/                  # 交易页显示无限；编辑器策略控件

src/test/java/.../shop/             # 补货、上限、策略守卫
```

**Structure Decision**: 复用 006 的店级锁与交易 UI。系统店与个人店在 `ShopScope` 分支；个人路径行为不得改变。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 系统店虚空出货（原则 V） | 规格要求无限/固定/时间补货可不扣 OP 背包 | 仅实物无法支撑服务器商店供货 |
| 修改玩家物品栏和 LC 余额 | 与 006 相同的买卖结算 | 只改商店数字无法完成等额付款 |
