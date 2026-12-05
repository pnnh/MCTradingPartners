# Implementation Plan: 商店列表增删

**Branch**: `005-shop-list-crud` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/005-shop-list-crud/spec.md`

## Summary

在 004 服务端权威存储之上，为省略 `shopId` 的 `/mctp editor` 调用提供**商店列表 UI**：按 personal（自己/代管）或 system 列出 `.tshop`；支持**新建**空店与**删除**空店（offers 总数须为 0 + 二次确认）；选中后走既有 OpenEditor 通道进入编辑器。不支持重命名。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251；004 的 ShopPaths / ShopAccess / ServerShopStore / OpenEditorPayload  
**Storage**: 同 004 `mcstorage/mctradingpartners/...`  
**Testing**: JUnit（删除守卫：offerCount>0 禁删）；`runClient` 列表/新建/删除手工  
**Target Platform**: NeoForge 1.21.1  
**Project Type**: Minecraft mod（BOTH）  
**Performance Goals**: 单玩家数十店列表可交互  
**Constraints**: 列表/增删均服务端鉴权；删除不可逆  
**Scale/Scope**: 新列表屏 + C2S/S2C 列表与删建包；命令缺省 shopId 分支

## Constitution Check

| Gate | Status |
|------|--------|
| I Spec before code | Pass |
| II Toolchain pin | Pass |
| III Build green | Pass — 须 test/build |
| IV Soft deps | Pass |
| V Prefer contracts | Pass — 列表/删建契约 |

**Post-design**: 通过。

## Project Structure

### Documentation

```text
specs/005-shop-list-crud/
├── plan.md / research.md / data-model.md / quickstart.md
├── contracts/shop-list.md
└── tasks.md
```

### Source Code

```text
src/main/java/pnnh/mctradingpartners/
├── shop/ServerShopStore.java     # + listIds / deleteIfEmpty
├── shop/ShopDeleteGuard.java     # offerCount 判定（可测）
├── network/ListShopsPayload…     # 请求/响应/创建/删除
├── client/screen/ShopListScreen.java
└── command/TradingPartnersCommands.java  # 无 shopId → 开列表
```

## Complexity Tracking

| Item | Why needed | Simpler rejected |
|------|------------|------------------|
| 独立列表屏 | 无 shopId 断点 | 仅聊天输入 shopId |
| 服务端删建 | 多人权威 | 客户端删文件 |

## Phase 0 / 1

见 research / data-model / contracts / quickstart。
