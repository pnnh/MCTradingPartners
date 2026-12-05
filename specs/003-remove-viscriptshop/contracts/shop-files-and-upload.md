# Contract: 商店文件与上传

## 本地文件

- **根目录**: 可配置；默认 `config/mctradingpartners/shops`。
- **格式**: **`.tshop`**，内容为 **JSON5**（允许注释；schema 文档化；与 MCShopEditor 对齐）。
- **操作**: list / load / save；Save 只写本地，不自动上传。
- **注释**: 加载必须接受注释；保存可不保留注释（可写规范 JSON 文本，扩展名仍为 `.tshop`）。

## 服务端文件

- **根目录**: 可配置服务端约定目录。
- **权威**: 该目录中的 **`.tshop`** = 已生效系统店（与本地同 schema）。
- **重载**: 上传成功后自动重载；`/mctp reloadshops` 手动重载。
- **非目标**: 不加载 VSS NBT `.shop`。

## 上传（C2S）

| 项 | 约定 |
|----|------|
| 权限 | 玩家权限等级 ≥ 2（可配置） |
| 载荷 | shopId + 完整 `.tshop` 文本（UTF-8） |
| 成功 | 写入 `{serverRoot}/…/{id}.tshop`，reload，回执成功 |
| 失败 | 无权限 / JSON5 校验失败 / IO 错误；不写半文件（先写临时再替换） |

## 结算（编辑器）

- 仅 LC；铜为最小面值。
- 上架售卖/回收仍写两档 tradeSide；支付 A/B 来自 `PaymentPacker`（铜基准 `priceUnits`）。

## 文案

- 禁止再提示「请用 VSS 编辑器重新打开」或「ldlib2 assets/viscript_shop」作为唯一路径。
