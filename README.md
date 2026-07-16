# shop-order-service

Simple Spring Boot service quan ly order cho shop.

Khong dung database. Du lieu duoc luu tam trong memory bang `ConcurrentHashMap`, nen restart app la mat du lieu.

## Chay app

```bash
mvn spring-boot:run
```

App chay o port `8081`.

## API

### Tao order

```bash
curl -X POST http://localhost:8081/orders \
  -H 'Content-Type: application/json' \
  -d '{
    "customerName": "Dat",
    "items": [
      {
        "sku": "SKU-001",
        "name": "Keyboard",
        "quantity": 2,
        "unitPrice": 150000
      }
    ]
  }'
```

### Lay danh sach order

```bash
curl http://localhost:8081/orders
```

### Lay chi tiet order

```bash
curl http://localhost:8081/orders/1
```

### Doi trang thai order

```bash
curl -X PATCH http://localhost:8081/orders/1/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"PAID"}'
```

Status hop le: `CREATED`, `PAID`, `SHIPPED`, `CANCELLED`.

## Test

```bash
mvn test
```
