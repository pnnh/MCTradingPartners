# Contract: .tshop

```json
{
  "schemaVersion": 2,
  "id": "market",
  "displayName": "market",
  "cashierCopper": 0,
  "cashierCapCopper": 512000000,
  "categories": [
    {
      "id": "...",
      "name": "goods",
      "icon": "",
      "offers": [
        {
          "id": "...",
          "side": "sell",
          "item": "minecraft:apple",
          "count": 1,
          "priceUnits": 10,
          "pay": []
        }
      ]
    }
  ]
}
```

禁止写出：`supply`、`stock`、`stockCap`、`quota`、`quotaMode`、`quotaCap`、`restockPerDay`、`restockDay`、`stacks`、`received`、`autoList`。
