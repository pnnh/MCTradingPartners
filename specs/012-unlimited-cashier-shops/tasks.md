# Tasks: 无限库存与收银台节流精简

**Input**: `/specs/012-unlimited-cashier-shops/`

## Phase 1: Setup

- [X] T001 确认本目录与 `.specify/feature.json`

## Phase 2: Foundational — 模型与规则

- [X] T002 删除 SupplyMode/QuotaMode 及 offer/shop 库存补货字段；更新 TshopCodec
- [X] T003 简化 ShopTradeRules/Service：仅收银台门禁；删除 SystemRestock 路径
- [X] T004 ServerShopStore：缺失店 draft 不写盘；delete 任意非空；调整 Save 首存

## Phase 3: US3 命令与列表移除

- [X] T005 [US3] 命令树：仅 open/editor/delete/reloadshops（带参）；delete 确认流
- [X] T006 [US3] 移除 ShopListScreen 与列表 CRUD 网络路径

## Phase 4: US4 编辑器

- [X] T007 [US4] 去掉切换供货与库存字段 UI；分类去 [LC]
- [X] T008 [US4] 清空分类后删除分类项（含已空）

## Phase 5: US1/US2 购买页

- [X] T009 [US1] 购买页去掉库存展示；保留收银台余额
- [X] T010 [US2] 预估金额、—、收银台失败提示与按钮禁用

## Phase 6: 收尾

- [X] T011 更新 README、lang、ai-gui 冒烟
- [X] T012 [P] 更新单测并 `./gradlew test`

## Dependencies

T002–T004 先于 UI/命令。T005 与 T007 可并行。T010 依赖交易屏结构。
