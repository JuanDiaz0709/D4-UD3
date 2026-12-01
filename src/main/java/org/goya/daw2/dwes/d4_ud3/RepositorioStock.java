package org.goya.daw2.dwes.d4_ud3;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

/*
 * Copiado y adaptado de RepositorioStockEnTxt.java.
 * Mantiene el stock en un fichero de texto con líneas "libro:cantidad".
 * El controlador crea UNA SOLA instancia, así que el mapa se carga una vez
 * y después solo se guarda cuando cambia.
 */
public class RepositorioStock {

    protected Map<String, Integer> stock;
    protected static final String RUTA_FICHERO = "stock.txt";

    public RepositorioStock() {
        stock = load();
    }

    public Map<String, Integer> load() {
        Map<String, Integer> res = new HashMap<String, Integer>();
        try (BufferedReader entrada = new BufferedReader(new FileReader(RUTA_FICHERO))) {
            String línea;
            while ((línea = entrada.readLine()) != null) {
                String[] campos = línea.split(":");
                if (campos.length > 1) {
                    res.put(campos[0], Integer.parseInt(campos[1]));
                }
            }
        } catch (FileNotFoundException e) {
            System.err.println("No existe " + RUTA_FICHERO + ". Se creará al añadir el primer libro.");
        } catch (IOException e) {
            System.err.println("Problema leyendo " + RUTA_FICHERO);
        }
        return res;
    }

    public boolean save() {
        try (PrintWriter salida = new PrintWriter(new FileWriter(RUTA_FICHERO))) {
            for (Map.Entry<String, Integer> valor : stock.entrySet()) {
                salida.printf("%s:%d%n", valor.getKey(), valor.getValue());
            }
        } catch (IOException e) {
            System.err.println("ERROR GUARDANDO STOCK");
            return false;
        }
        return true;
    }

    public Map<String, Integer> getAll() {
        return stock;
    }

    public Integer getOne(String producto) {
        return stock.get(producto);
    }

    public void add(String producto, Integer cantidad) {
        stock.put(producto, cantidad);
        save();
    }

    public void modify(String producto, Integer cantidad) {
        stock.put(producto, cantidad);
        save();
    }

    /* Comprueba el stock y, si alcanza, lo descuenta y lo guarda. */
    public synchronized boolean comprar(Map<String, Integer> carrito) {
        for (Map.Entry<String, Integer> linea : carrito.entrySet()) {
            Integer disponible = stock.get(linea.getKey());
            Integer pedido = linea.getValue();
            if (disponible == null || pedido == null || pedido <= 0 || pedido > disponible) {
                return false;
            }
        }
        for (Map.Entry<String, Integer> linea : carrito.entrySet()) {
            stock.put(linea.getKey(), stock.get(linea.getKey()) - linea.getValue());
        }
        save();
        return true;
    }
}
