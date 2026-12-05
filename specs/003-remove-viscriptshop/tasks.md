# Tasks: 移除 ViScriptShop / LDLib2

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Tests**: 编解码往返、currency→LC 映射、路径解析优先纯单测

## Phase 1: Setup

- [X] T001 从 `build.gradle` / `gradle.properties` / `mods.toml` 移除 `viscript_shop`、`ldlib2` 依赖与 extractViScriptLib 任务
- [X] T002 [P] 增加 `shops.local_root` / `shops.server_root`（或等价）配置项与默认路径文档
- [X] T003 [P] 更新 README / lang：去掉 VSS/ldlib2 路径文案，写明本地与服务端目录

## Phase 2: Foundational

- [X] T004 新增自有 `SystemShop` / `ShopCategory` / `ShopOffer` 模型（含 BUY/SELL 侧）
- [X] T005 实现 **`.tshop` JSON5** schema 读写（加载含注释）+ 单测；schema/样例文档供 MCShopEditor
- [X] T006 `ShopPaths` + 重写 `ShopFileService`（不依赖 LDLib2/VSS；仅 `.tshop`）
- [X] T007 文档声明：不支持运行时 VSS NBT；旧 `.shop` 需外部转换
- [X] T008 将 `ShopListingService` / Session / Screens / PaymentRender / SuggestedPayment 改为自有模型；去掉结算切换（纯 LC）
- [X] T009 内部价格单位语义对齐铜基准（文案与关键命名清理）

---

## Phase 3: User Story 1 — 无 VSS 可编辑 (P1)

- [X] T010 [US1] `runClient`：无 VSS/LDLib2 依赖下打开编辑器、列表、上架、本地保存
- [X] T011 [US1] 回归 002：双价、Combo、右键移除、确认框、金融货币推荐

## Phase 4: User Story 2 — 上传到服务端目录 (P1)

- [X] T012 [US2] `UploadShopPayload`（或等价）C2S：权限校验、原子写文件、热加载
- [X] T013 [US2] `ServerShopCatalog` 从服务端目录加载/reload
- [X] T014 [US2] `/mctp reloadshops` + 上传成功回执/失败状态
- [X] T015 [US2] 替换 `ShopUploadHelper` 对 `ShopEditorUploads` 的调用

## Phase 5: User Story 3 — 系统店边界与文案 (P2)

- [X] T016 [US3] 确认无玩家店入口；权限与状态文案符合「仅系统店」
- [X] T017 [US3] 旧 LDLib2 路径空目录时的迁移提示或一次性复制（可选开关）

## Phase 6: Polish

- [X] T018 [P] `gradlew test` / `build` 全绿；quickstart 清单勾选
- [X] T019 清理无用 import/死代码与 VSS 相关注释

## Dependencies

- T001–T009 阻塞 US1–US3  
- US2 依赖 T004–T006 与网络基础设施  
- US1 可在 T008 后手工验证，与 US2 并行需上传完成前仅验本地  

## Parallel

- T002∥T003；T005∥T007（模型稳定后）；T012–T014 可流水线  
