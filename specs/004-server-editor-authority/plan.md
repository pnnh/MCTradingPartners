# Implementation Plan: 服务端权威商店编辑存储

**Branch**: `004-server-editor-authority` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/004-server-editor-authority/spec.md`

## Summary

将商店权威从「本地草稿 + Upload」改为**仅服务端模组数据目录**：`<实例>/mcstorage/mctradingpartners/{system|personal/<uuid>}/{shopId}.tshop`。打开编辑器时服务端加载（或建空店）并下发；客户端手动 Save 经 C2S 由服务端原子写盘。命令改为 `/mctp editor <personal|system> [player] [shopId]`：普通玩家可编辑自己的 personal；system 与代管他人仅管理权限（permission level / OP）。移除 `/mctp_client` 与 Upload UI。购买/`/mctp open`、商店列表增删另 feature。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251；既有 JEI / CA / LC；既有 `.tshop` codec（003）  
**Storage**: 游戏实例根下硬编码 `mcstorage/mctradingpartners/`；system 与 personal UUID 子目录；`.tshop` JSON5  
**Testing**: JUnit（路径/shopId 校验、权限判定纯函数）；`runClient`/`runServer` 手工：打开、保存、无权限拒绝  
**Target Platform**: NeoForge 1.21.1（客户端编辑 UI + 专用服/单机集成服写盘）  
**Project Type**: Minecraft mod（BOTH）  
**Performance Goals**: 单次打开/保存单店可交互；目录 walk 仅后续列表 feature 需要  
**Constraints**: 写权限只信服务端；不写半文件；shopId 字符集严格；无本地权威副本  
**Scale/Scope**: 替换 ShopPaths/ShopFileService/Upload 链路；命令与网络；Session/Browse Save；文档

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status |
|------|--------|
| I Spec before code | Pass — 004 spec 已澄清路径与权限 |
| II Toolchain pin | Pass — 不改 MC/NeoForge 版本 |
| III Build green | Pass — 须 `test`/`build` 绿；runServer 验写盘 |
| IV Soft deps | Pass — 不新增硬依赖 |
| V Prefer contracts | Pass — 命令/网络/路径契约文档化；服务端鉴权 |

**Post-design**: 仍通过。客户端不再直写权威文件属明确安全决策。

## Project Structure

### Documentation (this feature)

```text
specs/004-server-editor-authority/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── commands-and-permissions.md
│   └── editor-sync.md
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── shop/
│   ├── ShopPaths.java              # → mcstorage/mctradingpartners + system/personal
│   ├── ShopFileService.java        # 服务端侧 load/save/create（或拆 ServerShopStore）
│   ├── ServerShopCatalog.java      # 对齐新根；reloadshops
│   ├── ShopAccess.java             # scope + owner + permission 判定（纯逻辑可测）
│   ├── ShopIdRules.java            # shopId 字符校验
│   └── ShopUploadHelper.java       # 删除或改为 Save 发送封装
├── network/
│   ├── OpenEditorPayload.java      # 扩展：scope、ownerUuid、shopId、tshop 正文或空
│   ├── SaveShopPayload.java        # C2S 保存（替换 UploadShopPayload 语义）
│   └── SaveShopResultPayload.java  # S2C 回执
├── command/TradingPartnersCommands.java  # 新参数树；普通玩家可 editor personal
├── client/
│   ├── ClientModEvents.java        # 移除 mctp_client
│   └── screen/                     # Save→C2S；去 Upload；Session 带 scope/owner
└── config/TradingConfig.java       # 去掉 local/server_root 或改为只读说明；权限 level 保留

src/test/java/.../shop/             # ShopPaths / ShopIdRules / ShopAccess
```

**Structure Decision**: 单模组源树；权威 IO 仅服务端；客户端只持内存 Session。

## Complexity Tracking

| Item | Why needed | Simpler alternative rejected |
|------|------------|------------------------------|
| C2S Save + S2C Open 带正文 | 多人客户端不能写服磁盘 | 仅单机直写文件 |
| ShopAccess 集中鉴权 | 打开与保存必须同一规则 | 只在命令里检查一次 |
| mcstorage 硬编码前缀 | 与其它模组运维约定一致 | 继续 config/ 相对路径 |

## Phase 0 / Phase 1

见 [research.md](./research.md)、[data-model.md](./data-model.md)、[contracts/](./contracts/)、[quickstart.md](./quickstart.md)。
