# EcoMarket Backend

API REST de **EcoMarket**, tienda de productos ecológicos y sostenibles. Gestiona productos, categorías, usuarios y compras (boletas), con autenticación **JWT** y tres roles: **ADMIN**, **VENDEDOR** y **CLIENTE**.

Proyecto de la asignatura **DSY1104 Desarrollo Fullstack II** (DuocUC), Entrega 3. El frontend en React está en el repositorio [Ekomarket_React](https://github.com/Raul-b7/Ekomarket_React).

## Tecnologías

| Tecnología                                    | Uso                                            |
| --------------------------------------------- | ---------------------------------------------- |
| Java 21 + Spring Boot 3.5                     | Base del proyecto (Maven Wrapper incluido)     |
| Spring Web                                    | API REST versionada en `/api/v1`               |
| Spring Data MongoDB + MongoDB Atlas           | Base de datos `ecomarket`                      |
| Spring Security + JWT (jjwt 0.12)             | Autenticación sin sesiones y permisos por rol  |
| Bean Validation                               | Validación de los datos de entrada             |
| springdoc-openapi 2.8 (Swagger UI)            | Documentación interactiva de la API            |
| Lombok                                        | Menos código repetitivo en los modelos         |
| JUnit 5 + Mockito + MockMvc                   | Pruebas de servicios y de seguridad            |

## Requisitos

- **JDK 21 o superior** (probado con JDK 25).
- Una base de datos en **MongoDB Atlas** y un usuario con acceso a ella (en *Network Access* debe estar permitida tu IP).
- No hace falta instalar Maven: se usa el wrapper `mvnw` incluido.

## Configuración (`.env`)

Las credenciales **no se suben a GitHub**. Copia `.env.example` como `.env` en la raíz del proyecto y completa los valores:

| Variable                  | Para qué sirve                                                   | Ejemplo                                                |
| ------------------------- | ---------------------------------------------------------------- | ------------------------------------------------------ |
| `MONGO_URI`               | Conexión a MongoDB Atlas                                          | `mongodb+srv://USUARIO:CLAVE@cluster0.xxxxx.mongodb.net/` |
| `JWT_SECRET`              | Clave con la que se firman los tokens (mínimo 32 caracteres)     | una frase larga y aleatoria                            |
| `JWT_EXPIRACION_MINUTOS`  | Duración del token (opcional, por defecto 120)                   | `120`                                                  |
| `SEED_ADMIN_EMAIL`        | Correo del usuario ADMIN de demostración                         | `admin@ejemplo.cl`                                     |
| `SEED_ADMIN_PASSWORD`     | Contraseña del usuario ADMIN de demostración                     | —                                                      |
| `SEED_VENDEDOR_EMAIL`     | Correo del usuario VENDEDOR de demostración                      | `vendedor@ejemplo.cl`                                  |
| `SEED_VENDEDOR_PASSWORD`  | Contraseña del usuario VENDEDOR de demostración                  | —                                                      |
| `SEED_CLIENTE_EMAIL`      | Correo del usuario CLIENTE de demostración                       | `cliente@ejemplo.cl`                                   |
| `SEED_CLIENTE_PASSWORD`   | Contraseña del usuario CLIENTE de demostración                   | —                                                      |

> Si la clave de MongoDB tiene caracteres especiales (`@`, `:`, `/`, `#`…), deben ir codificados en la URI (por ejemplo `@` → `%40`).

## Cómo ejecutar

```bash
git clone https://github.com/Raul-b7/ecomarket-backend.git
cd ecomarket-backend
# crear el archivo .env (ver la sección anterior)

# Windows
.\mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

La API queda en `http://localhost:8080`. Para comprobar que funciona y que hay conexión con la base de datos:

```bash
curl http://localhost:8080/api/v1/health
# {"mensaje":"API EcoMarket funcionando","productosEnBD":6}
```

### Datos iniciales

Al arrancar, `DataInitializer` prepara la base de datos **sin duplicar nada** si se reinicia:

1. Crea las 3 categorías: Hogar Sustentable, Cuidado Personal y Alimentos Orgánicos.
2. Migra los productos de la carga inicial al formato actual (id + `slug`, `categoriaId`, stock inicial de 50, rutas de imagen y textos con tildes). Antes de modificar datos, deja un respaldo en colecciones `*_respaldo*`.
3. Crea los 3 usuarios de demostración leyendo las variables `SEED_*`.

### Usuarios de demostración

| Rol      | Nombre                   | Correo                        | Puede…                                                       |
| -------- | ------------------------ | ----------------------------- | ------------------------------------------------------------ |
| ADMIN    | Administrador EcoMarket  | el de `SEED_ADMIN_EMAIL`      | Todo: CRUD de productos, categorías, usuarios y ver órdenes  |
| VENDEDOR | Vendedor EcoMarket       | el de `SEED_VENDEDOR_EMAIL`   | Ver productos y órdenes (lista y detalle)                    |
| CLIENTE  | Cliente EcoMarket        | el de `SEED_CLIENTE_EMAIL`    | Comprar y ver sus propias boletas                            |

Las contraseñas son las definidas en `.env` (no se publican). Cualquier persona puede crear más clientes con `POST /api/v1/auth/registro`.

## Documentación de la API (Swagger)

Con la aplicación encendida: **http://localhost:8080/swagger-ui.html**

Para probar los endpoints protegidos:

1. Ejecuta `POST /api/v1/auth/login` con el correo y la contraseña de un usuario.
2. Copia el `token` de la respuesta.
3. Presiona **Authorize**, pega el token y confirma.

## Endpoints

Todas las rutas comienzan con `/api/v1`. El detalle completo (datos de entrada, respuestas y observaciones) está en [docs/endpoints.md](docs/endpoints.md).

| Método | Ruta                     | Descripción                              | Acceso                    |
| ------ | ------------------------ | ---------------------------------------- | ------------------------- |
| GET    | `/health`                | Estado de la API y de la base de datos   | Público                   |
| POST   | `/auth/registro`         | Registrar un cliente                     | Público                   |
| POST   | `/auth/login`            | Iniciar sesión (devuelve el token JWT)   | Público                   |
| GET    | `/productos`             | Listar productos (`?categoria=slug`)     | Público                   |
| GET    | `/productos/{id}`        | Detalle de un producto                   | Público                   |
| POST   | `/productos`             | Crear producto                           | ADMIN                     |
| PUT    | `/productos/{id}`        | Actualizar producto                      | ADMIN                     |
| DELETE | `/productos/{id}`        | Eliminar producto                        | ADMIN                     |
| GET    | `/categorias`            | Listar categorías                        | Público                   |
| GET    | `/categorias/{id}`       | Detalle de una categoría                 | Público                   |
| POST   | `/categorias`            | Crear categoría                          | ADMIN                     |
| PUT    | `/categorias/{id}`       | Actualizar categoría                     | ADMIN                     |
| DELETE | `/categorias/{id}`       | Eliminar categoría (si no tiene productos) | ADMIN                   |
| GET    | `/usuarios`              | Listar usuarios                          | ADMIN                     |
| GET    | `/usuarios/{id}`         | Detalle de un usuario                    | ADMIN                     |
| POST   | `/usuarios`              | Crear usuario con cualquier rol          | ADMIN                     |
| PUT    | `/usuarios/{id}`         | Actualizar usuario                       | ADMIN                     |
| DELETE | `/usuarios/{id}`         | Eliminar usuario                         | ADMIN                     |
| POST   | `/boletas`               | Crear una compra                         | CLIENTE, ADMIN            |
| GET    | `/boletas/mis-boletas`   | Compras del usuario conectado            | CLIENTE, ADMIN            |
| GET    | `/boletas`               | Listar todas las boletas                 | VENDEDOR, ADMIN           |
| GET    | `/boletas/{id}`          | Detalle de una boleta                    | VENDEDOR, ADMIN           |

### Errores

Todas las respuestas de error usan el mismo formato JSON:

```json
{
  "timestamp": "2026-11-30T18:24:40Z",
  "status": 409,
  "error": "Conflict",
  "mensaje": "Stock insuficiente para 'Miel orgánica 500g': disponible 2, solicitado 5",
  "ruta": "/api/v1/boletas"
}
```

| Código | Cuándo ocurre                                                          |
| ------ | ---------------------------------------------------------------------- |
| 400    | Datos inválidos (incluye `errores` por campo), carrito vacío, cupón inválido |
| 401    | Sin token, token inválido o vencido, o credenciales incorrectas        |
| 403    | El rol del usuario no tiene permiso                                    |
| 404    | El recurso no existe                                                   |
| 409    | Stock insuficiente, email o slug duplicado, categoría con productos    |

## Reglas de negocio principales

- **Compra (`BoletaService`)**: valida que el carrito no esté vacío y que cada producto exista y tenga stock; calcula el subtotal, aplica el cupón **ECO10** (10 % solo sobre los productos), suma el envío fijo de **$2.990**, descuenta el stock y emite la boleta con estado `PAGADA` y número correlativo. Si algo falla, no se descuenta nada.
- **Categorías**: no se puede eliminar una categoría que tiene productos.
- **Usuarios**: email único y contraseñas guardadas con **BCrypt**; ninguna respuesta incluye la contraseña.
- **Seguridad**: un usuario desactivado o eliminado pierde el acceso de inmediato, aunque su token siga vigente.

## Pruebas

```bash
.\mvnw.cmd test      # Windows
./mvnw test          # macOS / Linux
```

51 pruebas: servicios con Mockito (compras, cupón, stock, productos, usuarios, categorías y login), reglas de acceso por rol con MockMvc, datos iniciales y arranque de la aplicación. Las pruebas no modifican la base de datos.

## Estructura

```
src/main/java/com/ecomarket/backend/
├── config/       # DataInitializer, Swagger (OpenAPI) y BCrypt
├── controller/   # Controladores REST (/api/v1/...)
├── dto/          # Datos de entrada (con validaciones) y de salida
├── exception/    # Excepciones del negocio y GlobalExceptionHandler
├── model/        # Documentos de MongoDB (Categoria, Producto, Usuario, Boleta, DetalleBoleta)
├── repository/   # Repositorios MongoRepository
├── security/     # JWT (JwtService, JwtAuthFilter) y SecurityConfig con las reglas por rol
└── service/      # Lógica de negocio
```

El modelo de datos y sus relaciones están documentados en [docs/modelo-datos.md](docs/modelo-datos.md).
