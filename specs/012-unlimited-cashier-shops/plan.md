# Implementation Plan: 无限库存与收银台节流精简

**Branch**: `012-unlimited-cashier-shops` | **Date**: 2026-12-18 | **Spec**: [spec.md](./spec.md)

## Summary

系统店买卖统一为无限供给，仅用收银台余额/上限节流；删除 static/timed、列表页与供货编辑 UI；editor 打开缺失店改为内存草稿至 Save；新增带确认的 `/mctp delete`；购买页增加预估金额与收银台失败前置禁用。未发布，直接删模型字段。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251、Minecraft 1.21.1  
**Storage**: `mcstorage/mctradingpartners/system/<shopId>.tshop`  
**Testing**: JUnit 5  
**Target Platform**: NeoForge 客户端与服务器  
**Project Type**: Minecraft mod  
**Constraints**: 协议版本递增；无历史兼容  
**Scale/Scope**: 规则、模型、命令、列表删除、编辑/交易 UI

## Constitution Check

- Spec Before Code：本目录先行。通过。
- Green build：更新/删除单测后 `./gradlew test`。通过。
- Silent mutation：delete 需确认；editor 草稿不提前写盘。通过。

## Project Structure

```text
specs/012-unlimited-cashier-shops/
src/main/java/.../{command,shop,network,client/screen}
src/test/java/...
```

## Complexity Tracking

无违宪项。
