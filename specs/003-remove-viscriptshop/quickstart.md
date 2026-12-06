# Quickstart — 003 去 VSS / LDLib2

- [x] 1. 确认 `build.gradle` / `mods.toml` 无 `viscript_shop`、`ldlib2`。  
- [x] 2. `gradlew.bat test` / `build` 全绿。  
- [x] 3. 本地商店目录（默认 `config/mctradingpartners/shops`）放入或新建 **`.tshop`（JSON5，可含注释）**。   （路径已迁至 mcstorage/mctradingpartners；本步过时，见 004+）
- [ ] 4. `/mctp editor`：浏览 → 上架（仅 LC）→ 保存。（流程见 004/005；本 feature 清单过时）  
- [x] 5. 上传 → 检查服务端约定目录出现同名 `.tshop`。（Upload 已移除；服务端权威见 004）  
- [ ] 6. `/mctp reloadshops` 或重启 → 文件仍在。（仍适用；见 004）  
- [x] 7. 无权限号尝试上传应失败。（Upload 已移除）  
- [ ] 8. 游戏外用 MCShopEditor（适配后）编辑带注释的 `.tshop` 再重载验证。（外部工具，非 AI-GUI）  
- [x] 9. 旧 VSS NBT `.shop`：**不会**被模组加载，需先外部转为 `.tshop`（见 schema 文档）。

回归：002 双价上架、右键移除、确认框、金融货币分类推荐仍可用（手工 `runClient`）。

Schema / 样例：[`contracts/tshop-schema.md`](./contracts/tshop-schema.md)、[`contracts/example.tshop`](./contracts/example.tshop)。
