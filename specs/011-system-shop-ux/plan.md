# Implementation Plan: 系统店编辑与购买 UX

**Branch**: `011-system-shop-ux` | **Date**: 2026-12-11 | **Spec**: [spec.md](./spec.md)

## Summary

在 010 单范围基础上重排系统店客户端交互：编辑器为选中报价提供策略切换与数量/上限编辑；交易页区分在售与回收并绑定正确成交按钮；列表与语言键去掉双范围表述。服务端交易规则与 `.tshop` 语义不变。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251、Minecraft 1.21.1  
**Testing**: JUnit 5（布局/文案辅助若可测则测；以客户端逻辑小函数优先）  
**Target Platform**: NeoForge 客户端为主，服务端无规则变更  
**Project Type**: Minecraft mod  
**Constraints**: 不升协议版本除非 payload 变更；本 feature 预计不改 payload  
**Scale/Scope**: `ShopBrowseScreen`、`ShopTradeScreen`、`ShopListScreen`、lang、少量 README

## Constitution Check

- Spec Before Code：本目录先行。通过。
- Soft deps / Silent mutation：不涉及。通过。
- Green build：改完跑 `./gradlew test`。通过。

## Project Structure

```text
specs/011-system-shop-ux/
src/main/java/.../client/screen/{ShopBrowseScreen,ShopTradeScreen,ShopListScreen}.java
src/main/resources/assets/mctradingpartners/lang/{en_us,zh_cn}.json
```

## Complexity Tracking

无违宪项。
