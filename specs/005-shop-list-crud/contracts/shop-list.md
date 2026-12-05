# Contract: 商店列表 / 新建 / 删除

## 命令（相对 004 增量）

| 调用 | 行为 |
|------|------|
| `/mctp editor` | 自己的 personal **列表** |
| `/mctp editor personal` | 同上 |
| `/mctp editor personal <shopId>` | 004：打开自己的店 |
| `/mctp editor personal <player>` | OP：该玩家 personal **列表**（若第二参无法同时是合法 shopId 与可解析玩家：优先已解析玩家且无第三参 → 列表；有第三参 → 004 打开） |
| `/mctp editor personal <player> <shopId>` | 004：代管打开 |
| `/mctp editor system` | OP：system **列表** |
| `/mctp editor system <shopId>` | 004：打开系统店 |

**消歧**：`personal <token>` 无第三参时：若 token 是合法 shopId **且** 解析不到在线玩家/UUID，则按**自己的店打开**（004）；若可解析为玩家，则开**该玩家列表**；若既是合法 shopId 又恰好是在线玩家名，优先 **代管列表**（OP）/ 拒绝（非 OP）——实现时文档写明；推荐 OP 用 UUID 避免撞名。

## 网络（示意）

### S2C OpenShopList

`scope`, `ownerUuid`, `entries[]{ shopId, offerCount }`

### C2S CreateShop

`scope`, `ownerUuid`, `shopId` → 鉴权 + 不存在则创建 → 成功则 OpenEditor；已存在失败。

### C2S DeleteShop

`scope`, `ownerUuid`, `shopId` → 鉴权 + offerCount==0 → 删文件 → 刷新列表包。

### C2S RefreshShopList

可选；或删建后服务端主动再发 OpenShopList。
