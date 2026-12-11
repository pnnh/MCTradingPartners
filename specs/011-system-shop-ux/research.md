# Research: 011 UX

## 编辑器：切换按钮 vs 显式字段

**Decision**: 保留一键循环策略，但绑定「当前选中行」；选中后显示可读策略标签，并为 static/timed 提供 EditBox（stock/stockCap/restock 或 quota/quotaCap/restock）。  
**Rationale**: 完全改成下拉在原版 Screen 成本高；痛点是无选中态与无数字编辑。  
**Alternatives**: 独立详情子屏——多一次跳转，本期不做。

## 购买页：分区 vs Tab

**Decision**: 同一列表内分「在售」「回收」两段（带小标题），操作区按选中 side 启用 Buy 或 Sell。  
**Rationale**: 无需新状态机；比 Tab 少控件、窄屏友好。  
**Alternatives**: 顶部筛选按钮——可后续加。

## 文案

**Decision**: 去掉 status 里硬编码 `"system"` 范围参数；列表/加载文案改为系统商店专用键。  
**Rationale**: 010 后只有一种店。
