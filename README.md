# D4-UD3 · Carrito de la compra (libros)

Tienda muy simple con Spring Boot. El stock se guarda en disco en `stock.txt` y se mantiene con una copia adaptada de `RepositorioStockEnTxt.java`.

## mappings

- `/` → pide el nombre y lo guarda en sesión.
- `/carrito` → formulario con una cantidad por libro, stock provisional e importe.
- `/finalizar` → comprueba stock, descuenta, escribe `ventas.log` y vacía el carrito.
- `/reponedor` → fija nuevas cantidades de stock (sin contraseña).
- `/inicializa` → vuelve a dejar el stock inicial (para repetir pruebas).

## Libros

| Libro | Precio | Stock inicial |
|---|---|---|
| El Quijote | 12.50 € | 10 |
| 1984 | 9.95 € | 5 |
| Patria | 15.00 € | 3 |

## Ejecutar

Necesitas JDK 21. Desde esta carpeta:

```bat
gradlew.bat bootRun
```

Abre `http://localhost:8080`.

Los ficheros `stock.txt` y `ventas.log` se crean en la carpeta desde la que se arranque la aplicación y están excluidos en `.gitignore`.
