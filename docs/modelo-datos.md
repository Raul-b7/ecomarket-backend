# Modelo de datos de EcoMarket (Anexo 2)

Base de datos **MongoDB Atlas**, base `ecomarket`. MongoDB guarda **documentos** (parecidos a objetos JSON) dentro de **colecciones**.

Las relaciones se guardan como **referencias por id**: un documento anota el `_id` del otro, igual que una boleta de papel anota "Cliente N° 123" en vez de llevar una copia de su carnet. No se usa `@DBRef`; la aplicación busca el documento relacionado cuando lo necesita.

La excepción es el **detalle de la boleta**, que va **embebido** (dentro del mismo documento de la boleta): así la compra completa se guarda en una sola operación y la boleta conserva los datos tal como estaban al momento de comprar.

## Diagrama

```mermaid
erDiagram
    CATEGORIA ||--o{ PRODUCTO : "agrupa (categoriaId)"
    USUARIO ||--o{ BOLETA : "realiza (usuarioId)"
    BOLETA ||--|{ DETALLE_BOLETA : "contiene (embebido)"
    PRODUCTO ||--o{ DETALLE_BOLETA : "aparece en (productoId)"

    CATEGORIA {
        ObjectId _id PK
        string nombre
        string slug UK "ej: cuidado-personal"
    }
    PRODUCTO {
        ObjectId _id PK
        string slug UK "ej: miel-organica-500g"
        string nombre
        string descripcion
        int precio "pesos chilenos"
        int stock
        string imagen "ruta en el frontend"
        string alt
        string categoriaId FK "→ CATEGORIA._id"
    }
    USUARIO {
        ObjectId _id PK
        string nombre
        string email UK
        string password "hash BCrypt"
        string rol "ADMIN | VENDEDOR | CLIENTE"
        boolean activo
    }
    BOLETA {
        ObjectId _id PK
        long numero UK "correlativo"
        date fecha
        string usuarioId FK "→ USUARIO._id"
        int subtotal
        int descuento
        string cupon "ej: ECO10 o null"
        int envio
        int total
        string estado "PAGADA | ANULADA"
    }
    DETALLE_BOLETA {
        string productoId FK "→ PRODUCTO._id"
        string nombreProducto "copia al comprar"
        int precioUnitario "copia al comprar"
        int cantidad
        int subtotal
    }
```

## Colecciones

### `categorias`

| Campo    | Tipo     | Descripción                                    |
| -------- | -------- | ---------------------------------------------- |
| `_id`    | ObjectId | Identificador generado por MongoDB             |
| `nombre` | String   | Nombre visible (ej. "Cuidado Personal")        |
| `slug`   | String   | Identificador para URLs; **único**             |

### `productos`

| Campo         | Tipo     | Descripción                                                     |
| ------------- | -------- | --------------------------------------------------------------- |
| `_id`         | ObjectId | Identificador generado por MongoDB                              |
| `slug`        | String   | Identificador para URLs; **único**                              |
| `nombre`      | String   | Nombre del producto                                             |
| `descripcion` | String   | Descripción (máx. 500 caracteres)                               |
| `precio`      | Integer  | Precio en pesos chilenos (≥ 0)                                  |
| `stock`       | Integer  | Unidades disponibles (≥ 0); baja con cada compra                |
| `imagen`      | String   | Ruta de la imagen en el frontend (ej. `/image/Miel orgánica 500g-1.png`) |
| `alt`         | String   | Texto alternativo de la imagen                                  |
| `categoriaId` | String   | **Referencia** al `_id` de su categoría (con índice)            |

### `usuarios`

| Campo      | Tipo     | Descripción                                          |
| ---------- | -------- | ---------------------------------------------------- |
| `_id`      | ObjectId | Identificador generado por MongoDB                   |
| `nombre`   | String   | Nombre de la persona                                 |
| `email`    | String   | Correo; **único**. Se usa para iniciar sesión        |
| `password` | String   | Contraseña cifrada con **BCrypt** (nunca en texto plano) |
| `rol`      | String   | `ADMIN`, `VENDEDOR` o `CLIENTE`                      |
| `activo`   | Boolean  | Si es `false`, el usuario no puede entrar            |

### `boletas`

| Campo       | Tipo                 | Descripción                                             |
| ----------- | -------------------- | ------------------------------------------------------- |
| `_id`       | ObjectId             | Identificador generado por MongoDB                      |
| `numero`    | Long                 | Número correlativo visible para el cliente; **único**   |
| `fecha`     | Date                 | Fecha y hora de la compra                               |
| `usuarioId` | String               | **Referencia** al `_id` del usuario que compró          |
| `subtotal`  | Integer              | Suma de los productos                                   |
| `descuento` | Integer              | Monto descontado por el cupón (10 % del subtotal con ECO10) |
| `cupon`     | String               | Cupón aplicado o `null`                                 |
| `envio`     | Integer              | Costo de envío (fijo: 2.990)                            |
| `total`     | Integer              | `subtotal − descuento + envio`                          |
| `estado`    | String               | `PAGADA` o `ANULADA`                                    |
| `detalles`  | Lista de DetalleBoleta | Líneas de la compra (**embebidas**, ver abajo)        |

### `DetalleBoleta` (embebido en `boletas.detalles`)

| Campo            | Tipo    | Descripción                                                    |
| ---------------- | ------- | -------------------------------------------------------------- |
| `productoId`     | String  | **Referencia** al `_id` del producto                           |
| `nombreProducto` | String  | Nombre del producto **al momento de la compra**                |
| `precioUnitario` | Integer | Precio **al momento de la compra**                             |
| `cantidad`       | Integer | Unidades compradas (1 a 99)                                    |
| `subtotal`       | Integer | `precioUnitario × cantidad`                                    |

`nombreProducto` y `precioUnitario` son una "foto" del producto: si mañana cambia su precio o se elimina, la boleta sigue mostrando lo que realmente se cobró.

## Relaciones

| Relación                     | Cardinalidad | Cómo se guarda                                          |
| ---------------------------- | ------------ | ------------------------------------------------------- |
| Categoría → Productos        | 1 a muchos   | `productos.categoriaId` guarda el `_id` de la categoría |
| Usuario → Boletas            | 1 a muchos   | `boletas.usuarioId` guarda el `_id` del usuario         |
| Boleta → Detalles            | 1 a muchos   | Lista `detalles` embebida dentro de la boleta           |
| Producto → Detalles de boleta | 1 a muchos  | `detalles.productoId` guarda el `_id` del producto      |

## Reglas de integridad (aplicadas por la aplicación)

- No se puede eliminar una categoría que tiene productos (responde 409).
- No se puede crear un producto con una categoría inexistente (responde 404).
- `email` de usuarios, `slug` de productos y categorías, y `numero` de boletas tienen **índice único** en MongoDB.
- No se puede comprar más unidades que el stock disponible (responde 409).

## Colecciones de respaldo

`productos_respaldo`, `productos_respaldo_paso2`, `categorias_respaldo_paso2` y `productos_respaldo_tildes` son copias que se guardaron antes de migrar los datos iniciales. La aplicación no las usa; se pueden eliminar desde Atlas cuando ya no se necesiten.
