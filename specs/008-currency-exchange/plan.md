# Implementation Plan: 货币兑换页

**Branch**: `008-currency-exchange` | **Date**: 2026-12-06 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/008-currency-exchange/spec.md`

## Summary

在 006 等额付款能力之上提供生存模式免费货币兑换：命令 `/mctp exchange` 与商店交易界面入口打开兑换页；只读/改背包与已装备钱包（经 LC，含 Curios），不碰银行与任何商店文件；默认高面值优先组币（`PaymentPacker.packExact`），失败整笔回滚。

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: NeoForge 21.1.251；复用 `LcMoney`、`PaymentPacker.packExact`、`SurvivalGate`、`DenominationLadder`；不新增 Curios 硬依赖

**Storage**: N/A（兑换不读写 `.tshop` 或银行）

**Testing**: JUnit 覆盖目标组合校验、高面值打包等额、非法目标拒绝；兑换整笔与 UI 按 quickstart 手工验证

**Target Platform**: NeoForge 1.21.1，客户端兑换界面 + 服务端兑换执行

**Project Type**: Minecraft mod（BOTH）

**Performance Goals**: 单次兑换在一次网络往返内完成；不锁商店文件

**Constraints**: 仅生存；无手续费；不读写商店；不进出银行；失败整笔回滚；背包满则掉落；目标超额或价值为 0 拒绝

**Scale/Scope**: 兑换命令、兑换 UI、交易页入口、服务端兑换服务。不含自定义汇率、跨币种、商店编辑

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status |
|------|--------|
| I Spec before code | Pass — 行为来自 008 spec 与方案修订 5 兑换段 |
| II Toolchain pin | Pass — 不改 MC / NeoForge / LC 版本钉 |
| III Build green | Pass — `test` 与 `build`；兑换路径需手工 `runClient` |
| IV Soft deps | Pass — Curios 仍只经 LC MoneyAPI |
| V Prefer contracts | Pass — 见 Complexity Tracking。改玩家货币写在契约，由服务端执行；不静默改商店 |

**Post-design**: 仍通过。研究项 D1–D5 已关闭。

## Project Structure

### Documentation (this feature)

```text
specs/008-currency-exchange/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── commands.md
│   └── exchange.md
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── shop/LcMoney.java                 # 增加可用铜查询；兑换扣款/发还复用 extract/insertOrDrop
├── shop/CurrencyExchangeService.java # 服务端等额兑换编排与回滚
├── pricing/PaymentPacker.java        # 复用 packExact；可选校验目标组合
├── command/TradingPartnersCommands.java  # /mctp exchange
├── network/                          # OpenExchange / ConfirmExchange payload
└── client/screen/                    # CurrencyExchangeScreen；ShopTradeScreen 加兑换按钮

src/test/java/.../pricing|shop/       # packExact 等额；目标组合校验
```

**Structure Decision**: 不引入商店锁与 `.tshop` 编解码。兑换是独立服务 + 独立屏幕，交易页仅跳转。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 修改玩家物品栏和 LC 余额 | 规格要求等额换面值 | 只展示不执行无法完成兑换 |
| 不经商店账本直接改玩家货币 | 规格明确不写商店、无手续费 | 挂到某店账本会误伤经济并违反 FR-006 |
