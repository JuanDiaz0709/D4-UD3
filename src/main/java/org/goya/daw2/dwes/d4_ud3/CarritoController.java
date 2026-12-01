package org.goya.daw2.dwes.d4_ud3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;

@Controller
public class CarritoController {

    // Catálogo fijo de la tienda. El stock se lee siempre del fichero.
    private static final LinkedHashMap<String, Double> PRECIOS = new LinkedHashMap<>();
    private static final LinkedHashMap<String, Integer> INICIAL = new LinkedHashMap<>();

    static {
        PRECIOS.put("El Quijote", 12.50);
        PRECIOS.put("1984", 9.95);
        PRECIOS.put("Patria", 15.00);
        INICIAL.put("El Quijote", 10);
        INICIAL.put("1984", 5);
        INICIAL.put("Patria", 3);
    }

    // Una sola instancia para toda la aplicación, como pide el enunciado.
    private final RepositorioStock repositorio = new RepositorioStock();

    public CarritoController() {
        // Primera vez: el fichero no existe y el mapa está vacío -> se crea.
        if (repositorio.getAll().isEmpty()) {
            for (String libro : INICIAL.keySet()) {
                repositorio.add(libro, INICIAL.get(libro));
            }
        }
    }

    // ---- PANTALLA PREVIA: NOMBRE ----

    @GetMapping("/")
    public String bienvenida(HttpSession sesion, Model modelo) {
        modelo.addAttribute("usuario", nombre(sesion));
        modelo.addAttribute("aviso", "");
        return "bienvenida";
    }

    @PostMapping("/")
    public String guardarNombre(
            @RequestParam(value = "usuario", defaultValue = "") String usuario,
            HttpSession sesion, Model modelo) {

        if (usuario.isBlank()) {
            modelo.addAttribute("aviso", "Escribe tu nombre para continuar");
            modelo.addAttribute("usuario", "");
            return "bienvenida";
        }

        sesion.setAttribute("usuario", usuario.trim());
        sesion.setAttribute("carrito", new HashMap<String, Integer>());
        return "redirect:/carrito";
    }

    // ---- CARRITO ----

    @GetMapping("/carrito")
    public String verCarrito(HttpSession sesion, Model modelo) {
        cargar(modelo, sesion, "");
        return "carrito";
    }

    @PostMapping("/carrito")
    public String actualizarCarrito(@RequestParam Map<String, String> formulario,
            HttpSession sesion, Model modelo) {

        Map<String, Integer> carrito = new HashMap<>();
        StringBuilder aviso = new StringBuilder();

        for (String libro : PRECIOS.keySet()) {
            int cantidad = entero(formulario.get(libro));
            int disponible = repositorio.getOne(libro) == null ? 0 : repositorio.getOne(libro);

            if (cantidad > disponible) {
                aviso.append("Stock insuficiente en ").append(libro)
                      .append(". Se ha ajustado a ").append(disponible).append(". ");
                cantidad = disponible;
            }
            if (cantidad < 0) {
                cantidad = 0;
            }
            if (cantidad > 0) {
                carrito.put(libro, cantidad);
            }
        }

        sesion.setAttribute("carrito", carrito);
        cargar(modelo, sesion, aviso.toString());
        return "carrito";
    }

    @PostMapping("/finalizar")
    public String finalizar(HttpSession sesion, Model modelo) {
        Map<String, Integer> carrito = carrito(sesion);
        String aviso;

        if (carrito.isEmpty()) {
            aviso = "El carrito está vacío";
        } else if (repositorio.comprar(carrito)) {
            escribirLog(nombre(sesion), carrito);
            sesion.setAttribute("carrito", new HashMap<String, Integer>());
            aviso = "Compra realizada correctamente. El carrito ya está vacío.";
        } else {
            aviso = "No se puede realizar la compra: falta stock. El carrito se ha dejado como estaba.";
        }

        cargar(modelo, sesion, aviso);
        return "carrito";
    }

    // ---- REPONEDOR ----

    @GetMapping("/reponedor")
    public String verReponedor(HttpSession sesion, Model modelo) {
        cargar(modelo, sesion, "");
        return "reponedor";
    }

    @PostMapping("/reponedor")
    public String reponer(@RequestParam Map<String, String> formulario,
            HttpSession sesion, Model modelo) {

        int i = 0;
        for (String libro : PRECIOS.keySet()) {
            int cantidad = entero(formulario.get("stock" + i));
            repositorio.modify(libro, Math.max(cantidad, 0));
            i++;
        }

        cargar(modelo, sesion, "Stock actualizado");
        return "reponedor";
    }

    // Para repetir las pruebas de concurrencia desde cero.
    @GetMapping("/inicializa")
    public String inicializa() {
        for (String libro : INICIAL.keySet()) {
            repositorio.modify(libro, INICIAL.get(libro));
        }
        return "redirect:/reponedor";
    }

    // ---- AYUDAS ----

    private void cargar(Model modelo, HttpSession sesion, String aviso) {
        modelo.addAttribute("usuario", nombre(sesion));
        modelo.addAttribute("aviso", aviso == null ? "" : aviso);
        modelo.addAttribute("filas", filas(sesion));
        modelo.addAttribute("total", String.format(Locale.US, "%.2f", total(sesion)));
    }

    private List<Fila> filas(HttpSession sesion) {
        Map<String, Integer> carrito = carrito(sesion);
        List<Fila> resultado = new ArrayList<>();

        for (String libro : PRECIOS.keySet()) {
            int cantidad = carrito.getOrDefault(libro, 0);
            int stock = repositorio.getOne(libro) == null ? 0 : repositorio.getOne(libro);
            double precio = PRECIOS.get(libro);
            resultado.add(new Fila(libro, precio, stock, cantidad, cantidad * precio));
        }
        return resultado;
    }

    private Map<String, Integer> carrito(HttpSession sesion) {
        @SuppressWarnings("unchecked")
        Map<String, Integer> carrito = (Map<String, Integer>) sesion.getAttribute("carrito");
        if (carrito == null) {
            carrito = new HashMap<String, Integer>();
            sesion.setAttribute("carrito", carrito);
        }
        return carrito;
    }

    private String nombre(HttpSession sesion) {
        Object valor = sesion.getAttribute("usuario");
        return valor == null ? "" : valor.toString();
    }

    private int entero(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private double total(HttpSession sesion) {
        double suma = 0;
        for (Fila fila : filas(sesion)) {
            suma += fila.getSubtotal();
        }
        return suma;
    }

    private void escribirLog(String usuario, Map<String, Integer> carrito) {
        StringBuilder linea = new StringBuilder();
        linea.append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        linea.append(" | ").append(usuario).append(" | ");

        boolean primero = true;
        for (String libro : PRECIOS.keySet()) {
            Integer cantidad = carrito.get(libro);
            if (cantidad != null && cantidad > 0) {
                if (!primero) {
                    linea.append(", ");
                }
                linea.append(libro).append(":").append(cantidad);
                primero = false;
            }
        }

        try {
            Files.writeString(Path.of("ventas.log"), linea + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("ERROR ESCRIBIENDO ventas.log");
        }
    }

    public static class Fila {
        private final String nombre;
        private final double precio;
        private final int stock;
        private final int cantidad;
        private final double subtotal;

        public Fila(String nombre, double precio, int stock, int cantidad, double subtotal) {
            this.nombre = nombre;
            this.precio = precio;
            this.stock = stock;
            this.cantidad = cantidad;
            this.subtotal = subtotal;
        }

        public String getNombre() { return nombre; }
        public double getPrecio() { return precio; }
        public int getStock() { return stock; }
        public int getCantidad() { return cantidad; }
        public double getSubtotal() { return subtotal; }
        public String getPrecioTexto() { return String.format(Locale.US, "%.2f", precio); }
        public String getSubtotalTexto() { return String.format(Locale.US, "%.2f", subtotal); }
    }
}
