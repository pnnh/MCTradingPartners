# Implementation Plan: 移除个人商店范围

**Branch**: `010-remove-personal-shops` | **Date**: 2026-12-11 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/010-remove-personal-shops/spec.md`

## Summary

删除个人店第二条 `ShopScope` 路径：命令只服务系统店；存储只扫 `system/`；协议与界面去掉 `ownerUuid`/`ownerView` 店主账本语义；schema 不再读写 `received`/`stacks`/`autoList`/`physical`；删除 stock 菜单与个人店专用规则分支。系统店 009 行为保持不变。不做编辑/购买 UX 重设计。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251、Minecraft 1.21.1  
**Storage**: 仅 `mcstorage/mctradingpartners/system/<shopId>.tshop`  
**Testing**: JUnit 5  
**Target Platform**: NeoForge 客户端与专用服务器  
**Project Type**: Minecraft mod  
**Constraints**: 协议版本升至 8；未发布不做兼容层  
**Scale/Scope**: 大范围删减与 API 收窄，不新增玩家流程

## Constitution Check

- Spec Before Code：本目录先行。通过。
- Toolchain：不改版本针。通过。
- Green build：单元测试覆盖路径/规则/codec。通过。
- Soft deps：不改变 LC 软依赖姿态。通过。
- Silent mutation：删除读写 personal 属产品决定；遗留目录不自动删。通过。

## Project Structure

```text
specs/010-remove-personal-shops/
├── plan.md, research.md, data-model.md, quickstart.md
├── contracts/commands.md, contracts/tshop-schema.md
└── tasks.md

src/main/java/.../{command,shop,network,client}
src/test/java/.../shop/
```

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 一次删多文件 | 个人店与系统店共享 API，半删会留下 PERSONAL 默认陷阱 | 分多期只藏 UI 会长期双路径 |
