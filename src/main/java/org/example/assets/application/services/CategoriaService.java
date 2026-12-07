package org.example.assets.application.services;

import org.example.assets.application.ports.in.CategoriaUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.domain.exception.CategoriaNoEncontradaException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Categoria;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class CategoriaService implements CategoriaUseCase {
    private final CategoriaRepositoryPort categorias;
    private final ActivoRepositoryPort activos;

    public CategoriaService(CategoriaRepositoryPort categorias, ActivoRepositoryPort activos) {
        this.categorias = categorias;
        this.activos = activos;
    }

    @Override
    public Categoria registrar(Categoria categoria) {
        validar(categoria);
        validarUnicos(categoria, null);
        return categorias.guardar(categoria);
    }

    @Override
    public Categoria actualizar(Long id, Categoria cambios) {
        Categoria anterior = buscarPorId(id);
        validar(cambios);
        validarUnicos(cambios, id);
        cambios.setId(id);
        cambios.setCreado(anterior.getCreado());
        return categorias.guardar(cambios);
    }

    private void validar(Categoria categoria) {
        if (categoria == null || categoria.getCodigo() == null || categoria.getCodigo().isBlank()
                || categoria.getNombre() == null || categoria.getNombre().isBlank()
                || categoria.getVidaUtilAnios() == null || categoria.getVidaUtilAnios() < 1
                || categoria.getTasaDepreciacionAnual() == null
                || categoria.getStockMinimo() == null || categoria.getStockMinimo() < 0) {
            throw new DatoInvalidoException("Codigo, nombre, vida util, depreciacion y stock minimo deben ser validos");
        }
    }

    private void validarUnicos(Categoria categoria, Long id) {
        categorias.buscarPorCodigo(categoria.getCodigo().trim())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new ReglaNegocioException("El codigo de categoria ya esta registrado"); });
        categorias.buscarPorNombre(categoria.getNombre().trim())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new ReglaNegocioException("El nombre de categoria ya esta registrado"); });
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        buscarPorId(id);
        if (activos.existePorCategoriaId(id)) {
            throw new ReglaNegocioException("No se puede eliminar una categoria asociada a activos");
        }
        categorias.eliminar(id);
    }

    @Override
    public Categoria buscarPorId(Long id) {
        if (id == null) throw new DatoInvalidoException("El id de la categoria es obligatorio");
        return categorias.buscarPorId(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException("Categoria con id " + id + " no encontrada"));
    }

    @Override
    public List<Categoria> listarTodas() {
        return categorias.listarTodas();
    }
}
