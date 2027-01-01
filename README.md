# yachay-churay

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:

* [Ktor Documentation](https://ktor.io/docs/home.html)
* [Ktor GitHub page](https://github.com/ktorio/ktor)
* [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). [Request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up).

## Features

Here's a list of features included in this project:

| Name                                                                                  | Description                                                                        |
|---------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| [Content Negotiation](https://start.ktor.io/p/io.ktor/server-content-negotiation)     | Provides automatic content conversion according to Content-Type and Accept headers |
| [kotlinx.serialization](https://start.ktor.io/p/io.ktor/server-kotlinx-serialization) | Handles JSON serialization using kotlinx.serialization library                     |
| [Static Content](https://start.ktor.io/p/io.ktor/server-static-content)               | Serves static files from defined locations                                         |
| [Status Pages](https://start.ktor.io/p/io.ktor/server-status-pages)                   | Provides exception handling for routes                                             |
| [Dependency Injection](https://start.ktor.io/p/io.ktor/server-di)                     | Enables dependency injection for your server                                       |
| [Exposed](https://start.ktor.io/p/org.jetbrains/server-exposed)                       | Adds Exposed database to your application                                          |
| [PostgreSQL](https://start.ktor.io/p/org.jetbrains/server-postgres)                   | Adds Postgres database support                                                     |

## Building & Running

To build or run the project, use one of the following tasks:

| Task              | Description       |
|-------------------|-------------------|
| `./gradlew test`  | Run the tests     |
| `./gradlew build` | Build the project |
| `./gradlew run`   | Run the server    |

If the server starts successfully, you'll see the following output:

```
2024-12-04 14:32:45.584 [main] INFO  Application - Application started in 0.303 seconds.
2024-12-04 14:32:45.682 [main] INFO  Application - Responding at http://0.0.0.0:8080
```

## Imágenes de productos

Los administradores pueden subir una imagen WebP con `POST /products/{id}/image`
usando `multipart/form-data` y el campo `image` (máximo 5 MB). Las imágenes se
consultan en `GET /products/{id}/image`. El almacenamiento está abstraído por
`ProductImageStorage`; por defecto usa el sistema de archivos. En Docker Compose,
el volumen nombrado `product_images` conserva las imágenes entre reinicios.

## Dirección de envío de pedidos

`POST /orders` requiere `items` y una `shippingLocation`. El nombre del
destinatario es opcional; si se omite, se usa el nombre del usuario autenticado.
La dirección, barrio, ciudad y departamento son obligatorios. El backend guarda
las coordenadas del pin de Google Maps, el `place_id` opcional y la precisión
GPS opcional; la selección/autocompletado de lugares se realiza en el cliente.
Latitud y longitud deben enviarse juntas.

```json
{
  "items": [{ "productId": 12, "quantity": 1 }],
  "shippingLocation": {
    "address_line": "Calle 10 # 20-30",
    "neighborhood": "La Candelaria",
    "city": "Bogotá",
    "department": "Cundinamarca",
    "latitude": 4.711,
    "longitude": -74.0721,
    "place_id": "ChIJ..."
  }
}
```
