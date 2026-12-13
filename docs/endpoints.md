# Endpoints de la API EcoMarket (Anexo 3)

- **URL base:** `http://localhost:8080/api/v1`
- **Autenticación:** encabezado `Authorization: Bearer <token>`. El token se obtiene en `POST /auth/login` y dura 2 horas (configurable con `JWT_EXPIRACION_MINUTOS`).
- **Documentación interactiva:** `http://localhost:8080/swagger-ui.html`
- **Errores:** todos responden `{ timestamp, status, error, mensaje, ruta }`. Los errores de validación (400) agregan `errores` con el mensaje de cada campo.

Respuestas comunes a todos los endpoints privados: **401** si no hay token o es inválido/vencido, y **403** si el rol no tiene permiso.

## Estado

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| GET | `/health` | Indica si la API funciona y cuántos productos hay en la base de datos | — | 200 `{ mensaje, productosEnBD }` | Pública | No | Todos | Sirve para comprobar la conexión con MongoDB Atlas |

## Autenticación

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| POST | `/auth/registro` | Registra un nuevo cliente | Body JSON: `run`, `nombre` (máx. 50), `apellidos` (máx. 100), `fechaNacimiento` (opcional), `region`, `comuna`, `direccion` (máx. 300), `email` (máx. 100; dominios `duoc.cl`, `profesor.duoc.cl` o `gmail.com`), `password` (4 a 10 caracteres) | 201 usuario creado (sin contraseña) · 400 datos inválidos · 409 email ya registrado | Pública | No | Todos | Siempre crea el rol CLIENTE |
| POST | `/auth/login` | Inicia sesión | Body JSON: `email`, `password` | 200 `{ token, nombre, apellidos, email, rol, direccion }` · 400 datos inválidos · 401 credenciales incorrectas o cuenta desactivada | Pública | No | Todos | El mensaje 401 es el mismo si el email no existe o la clave es incorrecta (no revela qué emails están registrados) |
| POST | `/auth/refresh` | Renueva la sesión antes del vencimiento | Encabezado `Authorization: Bearer <token>` vigente · sin cuerpo | 200 `{ token, nombre, apellidos, email, rol, direccion }` · 401 token ausente, inválido o vencido | Privada | Sí | Todos los roles activos | El frontend solicita el token nuevo un minuto antes del vencimiento configurado |

## Productos

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| GET | `/productos` | Lista los productos | Query opcional: `categoria` (slug, ej. `cuidado-personal`) | 200 lista de productos · 404 la categoría no existe | Pública | No | Todos | Cada producto incluye `categoriaSlug` y `categoriaNombre` |
| GET | `/productos/{id}` | Detalle de un producto | Path: `id` | 200 producto · 404 no existe | Pública | No | Todos | — |
| POST | `/productos` | Crea un producto | Body JSON: `slug` (minúsculas, números y guiones), `codigo` (mín. 3 caracteres), `nombre`, `descripcion` (máx. 500), `precio` (≥ 0, hasta 2 decimales), `stock` (entero ≥ 0), `stockCritico` (entero ≥ 0, opcional), `imagen`, `alt`, `categoriaId` | 201 producto creado · 400 datos inválidos · 404 la categoría no existe · 409 slug duplicado | Privada | Sí | ADMIN | Responde con el encabezado `Location` del nuevo recurso |
| PUT | `/productos/{id}` | Actualiza un producto | Path: `id` · Body JSON igual a POST | 200 producto actualizado · 400 · 404 producto o categoría no existe · 409 slug usado por otro producto | Privada | Sí | ADMIN | Reemplaza todos los campos |
| DELETE | `/productos/{id}` | Elimina un producto | Path: `id` | 204 sin contenido · 404 no existe | Privada | Sí | ADMIN | Las boletas antiguas conservan el nombre y precio del producto |

## Categorías

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| GET | `/categorias` | Lista las categorías | — | 200 lista `{ id, nombre, slug }` | Pública | No | Todos | — |
| GET | `/categorias/{id}` | Detalle de una categoría | Path: `id` | 200 categoría · 404 no existe | Pública | No | Todos | — |
| POST | `/categorias` | Crea una categoría | Body JSON: `nombre` (máx. 60), `slug` | 201 categoría creada · 400 datos inválidos · 409 slug duplicado | Privada | Sí | ADMIN | — |
| PUT | `/categorias/{id}` | Actualiza una categoría | Path: `id` · Body JSON: `nombre`, `slug` | 200 categoría actualizada · 400 · 404 · 409 slug usado por otra categoría | Privada | Sí | ADMIN | Cambiar el slug cambia el ancla del catálogo en el frontend |
| DELETE | `/categorias/{id}` | Elimina una categoría | Path: `id` | 204 sin contenido · 404 no existe · 409 tiene productos | Privada | Sí | ADMIN | Primero hay que mover o eliminar sus productos |

## Usuarios

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| GET | `/usuarios` | Lista los usuarios | — | 200 lista `{ id, nombre, email, rol, activo }` | Privada | Sí | ADMIN | Nunca incluye la contraseña |
| GET | `/usuarios/{id}` | Detalle de un usuario | Path: `id` | 200 usuario · 404 no existe | Privada | Sí | ADMIN | — |
| POST | `/usuarios` | Crea un usuario con cualquier rol | Body JSON: `nombre`, `email`, `password` (8 a 72), `rol` (`ADMIN`, `VENDEDOR` o `CLIENTE`), `activo` (opcional, por defecto `true`) | 201 usuario creado · 400 datos inválidos · 409 email ya registrado | Privada | Sí | ADMIN | La contraseña se guarda cifrada con BCrypt |
| PUT | `/usuarios/{id}` | Actualiza un usuario | Path: `id` · Body JSON: `nombre`, `email`, `password` (opcional), `rol`, `activo` | 200 usuario actualizado · 400 · 404 · 409 email usado por otro usuario | Privada | Sí | ADMIN | Si `password` viene vacío se mantiene la actual. Un usuario desactivado pierde el acceso de inmediato |
| DELETE | `/usuarios/{id}` | Elimina un usuario | Path: `id` | 204 sin contenido · 404 no existe | Privada | Sí | ADMIN | Sus boletas se conservan (se muestran como "Usuario eliminado") |

## Boletas (órdenes)

| Método | Ruta | Descripción | Datos de entrada | Respuestas | Pública/Privada | Requiere autenticación | Roles permitidos | Observaciones |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| POST | `/boletas` | Crea una compra | Body JSON: `items` (lista de `{ productoId, cantidad }`, cantidad de 1 a 99), `cupon` (opcional, ej. `ECO10`) y `direccionEnvio` (opcional, máx. 300; por defecto la dirección del usuario) | 201 boleta creada · 400 carrito vacío, cupón inválido o datos inválidos · 404 producto no existe · 409 stock insuficiente | Privada | Sí | CLIENTE, ADMIN | El usuario se toma del token. La boleta conserva la dirección de envío. Cupón ECO10 = 10 % sobre los productos; envío fijo $2.990; montos con hasta 2 decimales; descuenta stock; estado `PAGADA`; número correlativo. Si algo falla no se descuenta stock |
| GET | `/boletas/mis-boletas` | Compras del usuario conectado | — | 200 lista de boletas (de la más reciente a la más antigua) | Privada | Sí | CLIENTE, ADMIN | — |
| GET | `/boletas` | Lista todas las boletas | — | 200 lista de boletas con `usuarioNombre` y `usuarioEmail` | Privada | Sí | VENDEDOR, ADMIN | Ordenadas de la más reciente a la más antigua |
| GET | `/boletas/{id}` | Detalle de una boleta | Path: `id` | 200 boleta con sus `detalles` · 404 no existe | Privada | Sí | VENDEDOR, ADMIN | Incluye subtotal, descuento, cupón, envío y total |

## Ejemplo: crear una compra

```http
POST /api/v1/boletas
Authorization: Bearer <token de un CLIENTE>
Content-Type: application/json

{
  "items": [
    { "productoId": "6b0dbdeaa20b46fa17b7f740", "cantidad": 2 },
    { "productoId": "6b0dbdeaa20b46fa17b7f73f", "cantidad": 1 }
  ],
  "cupon": "ECO10"
}
```

Respuesta **201**:

```json
{
  "id": "6b0dbf67869018863200a16c",
  "numero": 1,
  "fecha": "2026-11-30T18:24:39.780Z",
  "usuarioId": "6b0dbdeba20b46fa17b7f744",
  "usuarioNombre": "Cliente EcoMarket",
  "usuarioEmail": "cliente@ejemplo.cl",
  "subtotal": 19470.00,
  "descuento": 1947.00,
  "cupon": "ECO10",
  "envio": 2990.00,
  "total": 20513.00,
  "estado": "PAGADA",
  "detalles": [
    { "productoId": "6b0dbdeaa20b46fa17b7f740", "nombreProducto": "Miel orgánica 500g", "precioUnitario": 7990.00, "cantidad": 2, "subtotal": 15980.00 },
    { "productoId": "6b0dbdeaa20b46fa17b7f73f", "nombreProducto": "Jabón artesanal de avena", "precioUnitario": 3490.00, "cantidad": 1, "subtotal": 3490.00 }
  ]
}
```
