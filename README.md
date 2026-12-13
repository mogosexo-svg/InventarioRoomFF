# Inventario FF con Room y Jetpack Compose

App Android para controlar los bienes donados a la Fundación Familia de Familias (Quito). Guarda bienes, categorías, donantes y movimientos en una base local Room.

Autor: Bryan Baquero · Desarrollo de Aplicaciones Móviles · Universidad Tecnológica Indoamérica · 2026

## Qué hace

- CRUD de bienes, categorías y donantes (`@Insert`, `@Query`, `@Update`, `@Delete`).
- Relación bien–categoría–donante con `@Relation` y totales por categoría con `LEFT JOIN`.
- Donación en una sola transacción: donante, bien y movimiento de entrada.
- Entradas y salidas con historial; no deja stock negativo ni mayor a 9999.
- Claves foráneas: RESTRICT (categoría), SET_NULL (donante), CASCADE (movimientos).
- Último usuario guardado con DataStore Preferences.

## Arquitectura

Pantallas Compose → `InventarioViewModel` (StateFlow) → `InventarioRepository` (validaciones y transacciones) → DAO → Room (`inventario.db`).

## Ejecutar

1. Abrir la carpeta en Android Studio y pulsar Run.
2. Pruebas de Room en un emulador: `./gradlew connectedDebugAndroidTest` (14 pruebas).

## Tecnologías

Kotlin 2.2, Jetpack Compose (Material 3), Room 2.8 con KSP, DataStore 1.3, Navigation Compose.
