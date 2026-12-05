# Contract: 编辑器与服务端同步

## S2C — 打开编辑器

成功打开时服务端向该玩家发送：

| 字段 | 说明 |
|------|------|
| scope | `personal` / `system` |
| ownerUuid | personal 为所有者 UUID 字符串；system 可空串 |
| shopId | 规范化 id |
| tshopText | 完整 `.tshop` 文本（新建则为空店序列化结果） |

客户端：解析 → 填 Session → 打开浏览/上架 UI（与 003 相同屏幕，数据源改为 Session 正文而非本地盘）。

失败：仅命令反馈，不发包或发失败包（实现二选一，须一致）。

## C2S — 保存

| 字段 | 说明 |
|------|------|
| scope | 与打开时一致 |
| ownerUuid | personal 必填 |
| shopId | 合法 id |
| tshopText | 当前内存店全文 |

服务端：

1. 再鉴权（与打开相同规则）。
2. `TshopCodec.parse` 校验。
3. 原子写目标路径（tmp + replace）。
4. S2C 回执 `ok` + 消息。

失败：不覆盖原文件；回执失败原因（无权限 / 校验 / IO）。

## 与旧 Upload 关系

- 旧「Upload = 可选同步」废除。
- UI「保存」= 本契约 C2S 保存。
- 无本地权威文件；Reload 若保留则变为「向服务端重新请求打开当前目标」（本 feature 可简化为提示重跑命令，或发 Open 请求包）。

## 安全

- 不信任客户端声称的权限。
- personal 的 ownerUuid 以服务端解析/会话为准：普通玩家保存时强制 owner=自己，忽略客户端伪造的他人 UUID。
