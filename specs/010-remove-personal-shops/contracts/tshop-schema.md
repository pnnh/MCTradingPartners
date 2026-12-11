# Contract: .tshop（系统店）

写出示例关键字段：

```json
{
  "schemaVersion": 2,
  "id": "market",
  "displayName": "market",
  "cashierCopper": 0,
  "cashierCapCopper": 512000000,
  "restockDay": 0,
  "categories": [
    {
      "name": "goods",
      "offers": [
        {
          "id": "...",
          "side": "sell",
          "item": "minecraft:apple",
          "priceUnits": 10,
          "stock": 64,
          "supply": "static"
        }
      ]
    }
  ]
}
```

禁止写出：`received`、`stacks`、`autoList`、`"supply":"physical"`。  
读入遇到上述字段：忽略，不报错。
