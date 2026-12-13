package com.ecomarket.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ecomarket.backend.dto.ProductoDtos.ProductoRequest;
import com.ecomarket.backend.dto.ProductoDtos.ProductoResponse;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.exception.RecursoNoEncontradoException;
import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.model.Producto;
import com.ecomarket.backend.repository.CategoriaRepository;
import com.ecomarket.backend.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    /**
     * Lista los productos. Si se indica el slug de una categoría, devuelve solo los de esa
     * categoría (404 si la categoría no existe).
     */
    public List<ProductoResponse> listar(String categoriaSlug) {
        Map<String, Categoria> categorias = categoriaRepository.findAll().stream()
                .collect(Collectors.toMap(Categoria::getId, Function.identity()));
        List<Producto> productos;
        if (categoriaSlug == null || categoriaSlug.isBlank()) {
            productos = productoRepository.findAll();
        } else {
            Categoria categoria = categoriaRepository.findBySlug(categoriaSlug)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", categoriaSlug));
            productos = productoRepository.findByCategoriaId(categoria.getId());
        }
        return productos.stream()
                .map(p -> ProductoResponse.de(p, categorias.get(p.getCategoriaId())))
                .toList();
    }

    public ProductoResponse obtener(String id) {
        Producto producto = buscar(id);
        return ProductoResponse.de(producto, categoriaRepository.findById(producto.getCategoriaId()).orElse(null));
    }

    public ProductoResponse crear(ProductoRequest request) {
        if (productoRepository.existsBySlug(request.slug())) {
            throw new ConflictoException("Ya existe un producto con el slug '" + request.slug() + "'");
        }
        Categoria categoria = buscarCategoria(request.categoriaId());
        Producto producto = new Producto();
        copiarDatos(request, producto);
        return ProductoResponse.de(productoRepository.save(producto), categoria);
    }

    public ProductoResponse actualizar(String id, ProductoRequest request) {
        Producto producto = buscar(id);
        productoRepository.findBySlug(request.slug())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("Ya existe un producto con el slug '" + request.slug() + "'");
                });
        Categoria categoria = buscarCategoria(request.categoriaId());
        copiarDatos(request, producto);
        return ProductoResponse.de(productoRepository.save(producto), categoria);
    }

    public void eliminar(String id) {
        productoRepository.delete(buscar(id));
    }

    private void copiarDatos(ProductoRequest request, Producto producto) {
        producto.setSlug(request.slug());
        producto.setCodigo(request.codigo());
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion());
        producto.setPrecio(request.precio().setScale(2, RoundingMode.HALF_UP));
        producto.setStock(request.stock());
        producto.setStockCritico(request.stockCritico());
        producto.setImagen(request.imagen());
        producto.setAlt(request.alt());
        producto.setCategoriaId(request.categoriaId());
    }

    private Producto buscar(String id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }

    private Categoria buscarCategoria(String id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", id));
    }
}
